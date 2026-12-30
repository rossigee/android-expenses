package com.expenses.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.expenses.data.local.SettingsDataStore
import com.expenses.data.local.dao.ImageUploadDao
import com.expenses.data.local.entity.UploadStatus
import com.expenses.data.remote.MinioClient
import com.expenses.data.remote.WebDAVClient
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import android.net.Uri
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.concurrent.TimeUnit

@HiltWorker
class ImageUploadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val imageUploadDao: ImageUploadDao,
    private val minioClient: MinioClient,
    private val webdavClient: WebDAVClient,
    private val settingsDataStore: SettingsDataStore
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "Starting image upload worker")

        // Requeue uploads that were interrupted mid-flight (process death etc.)
        imageUploadDao.resetUploadingToPending()

        val pendingUploads = imageUploadDao.getByStatuses(
            listOf(UploadStatus.PENDING, UploadStatus.FAILED)
        )

        if (pendingUploads.isEmpty()) {
            Log.d(TAG, "No pending uploads found")
            return Result.success()
        }

        Log.d(TAG, "Found ${pendingUploads.size} images to upload")

        val syncBackend = settingsDataStore.syncBackend.first()

        return if (syncBackend == "webhook") {
            uploadViaWebDAV(pendingUploads)
        } else {
            uploadViaMinio(pendingUploads)
        }
    }

    /**
     * Resolve a stored receipt reference to a readable [File].
     * Handles both legacy filesystem paths and content:// URIs (which is what
     * the camera/gallery flows store in [ImageUpload.localFilePath]).
     * Returns the file and whether it is a temp copy the caller must delete.
     */
    private fun resolveUploadFile(localPath: String): Pair<File, Boolean>? {
        if (localPath.startsWith("content://")) {
            return try {
                val uri = Uri.parse(localPath)
                val temp = File.createTempFile("receipt_upload_", ".tmp", applicationContext.cacheDir)
                applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                    temp.outputStream().use { output -> input.copyTo(output) }
                } ?: run {
                    temp.delete()
                    return null
                }
                Pair(temp, true)
            } catch (e: Exception) {
                Log.e(TAG, "Could not read content URI: ${e.message}", e)
                null
            }
        }
        val file = File(localPath)
        return if (file.exists()) Pair(file, false) else null
    }

    private suspend fun uploadViaMinio(pendingUploads: List<com.expenses.data.local.entity.ImageUpload>): Result {
        var successCount = 0
        var failureCount = 0

        for (upload in pendingUploads) {
            if (upload.uploadAttempts >= MAX_RETRIES) {
                Log.w(TAG, "Max retries reached for upload ${upload.id}, skipping")
                continue
            }

            val resolved = resolveUploadFile(upload.localFilePath)
            if (resolved == null) {
                Log.e(TAG, "File not readable: ${upload.localFilePath}")
                imageUploadDao.markAsFailed(
                    id = upload.id,
                    status = UploadStatus.FAILED,
                    error = "File not readable"
                )
                failureCount++
                continue
            }
            val (file, isTemp) = resolved

            imageUploadDao.updateStatus(upload.id, UploadStatus.UPLOADING)

            val result = minioClient.uploadFile(file, upload.expenseId)
            if (isTemp) file.delete()

            result.fold(
                onSuccess = { objectStoreUri ->
                    Log.d(TAG, "Successfully uploaded ${upload.id} to $objectStoreUri")
                    imageUploadDao.markAsUploaded(
                        id = upload.id,
                        status = UploadStatus.UPLOADED,
                        uri = objectStoreUri
                    )
                    successCount++
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to upload ${upload.id}: ${error.message}", error)
                    imageUploadDao.markAsFailed(
                        id = upload.id,
                        status = UploadStatus.FAILED,
                        error = error.message ?: "Unknown error"
                    )
                    failureCount++
                }
            )
        }

        Log.d(TAG, "Upload worker completed: $successCount succeeded, $failureCount failed")

        val outputData = workDataOf(
            "success_count" to successCount,
            "failure_count" to failureCount
        )

        return if (failureCount > 0 && successCount == 0) {
            Result.retry()
        } else {
            Result.success(outputData)
        }
    }

    private suspend fun uploadViaWebDAV(pendingUploads: List<com.expenses.data.local.entity.ImageUpload>): Result {
        var successCount = 0
        var failureCount = 0

        for (upload in pendingUploads) {
            if (upload.uploadAttempts >= MAX_RETRIES) {
                Log.w(TAG, "Max retries reached for upload ${upload.id}, skipping")
                continue
            }

            val resolved = resolveUploadFile(upload.localFilePath)
            if (resolved == null) {
                Log.e(TAG, "File not readable: ${upload.localFilePath}")
                imageUploadDao.markAsFailed(
                    id = upload.id,
                    status = UploadStatus.FAILED,
                    error = "File not readable"
                )
                failureCount++
                continue
            }
            val (file, isTemp) = resolved

            imageUploadDao.updateStatus(upload.id, UploadStatus.UPLOADING)

            val result = webdavClient.uploadFile(file, upload.expenseId)
            if (isTemp) file.delete()

            result.fold(
                onSuccess = { uri ->
                    Log.d(TAG, "Successfully uploaded ${upload.id} to $uri")
                    imageUploadDao.markAsUploaded(
                        id = upload.id,
                        status = UploadStatus.UPLOADED,
                        uri = uri
                    )
                    successCount++
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to upload ${upload.id}: ${error.message}", error)
                    imageUploadDao.markAsFailed(
                        id = upload.id,
                        status = UploadStatus.FAILED,
                        error = error.message ?: "Unknown error"
                    )
                    failureCount++
                }
            )
        }

        Log.d(TAG, "WebDAV upload worker completed: $successCount succeeded, $failureCount failed")

        val outputData = workDataOf(
            "success_count" to successCount,
            "failure_count" to failureCount
        )

        return if (failureCount > 0 && successCount == 0) {
            Result.retry()
        } else {
            Result.success(outputData)
        }
    }

    companion object {
        const val TAG = "ImageUploadWorker"
        const val MAX_RETRIES = 3
        const val WORK_NAME = "image_upload_work"

        fun schedulePeriodicUpload(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val uploadRequest = PeriodicWorkRequestBuilder<ImageUploadWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                uploadRequest
            )
        }

        fun scheduleImmediateUpload(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val uploadRequest = OneTimeWorkRequestBuilder<ImageUploadWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "${WORK_NAME}_immediate",
                ExistingWorkPolicy.KEEP,
                uploadRequest
            )
        }

        fun cancelPeriodicUpload(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
