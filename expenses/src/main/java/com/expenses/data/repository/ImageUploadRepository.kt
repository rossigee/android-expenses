package com.expenses.data.repository

import com.expenses.data.local.dao.ImageUploadDao
import com.expenses.data.local.entity.ImageUpload
import com.expenses.data.local.entity.UploadStatus
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageUploadRepository @Inject constructor(
    private val imageUploadDao: ImageUploadDao
) {

    suspend fun queueImageForUpload(expenseId: String, localFilePath: String) {
        val imageUpload = ImageUpload(
            expenseId = expenseId,
            localFilePath = localFilePath,
            uploadStatus = UploadStatus.PENDING
        )
        imageUploadDao.insert(imageUpload)
    }

    suspend fun getPendingUploads(): List<ImageUpload> {
        return imageUploadDao.getByStatuses(listOf(UploadStatus.PENDING, UploadStatus.FAILED))
    }

    suspend fun getUploadsByExpenseId(expenseId: String): List<ImageUpload> {
        return imageUploadDao.getByExpenseId(expenseId)
    }

    fun observePendingCount(): Flow<Int> {
        return imageUploadDao.observePendingCount()
    }

    suspend fun updateUploadStatus(uploadId: String, status: UploadStatus) {
        imageUploadDao.updateStatus(uploadId, status)
    }

    suspend fun markAsUploaded(uploadId: String, objectStoreUri: String) {
        imageUploadDao.markAsUploaded(uploadId, UploadStatus.UPLOADED, objectStoreUri)
    }

    suspend fun markAsFailed(uploadId: String, error: String) {
        imageUploadDao.markAsFailed(uploadId, UploadStatus.FAILED, error)
    }

    suspend fun deleteUploadsForExpense(expenseId: String) {
        imageUploadDao.deleteByExpenseId(expenseId)
    }

    suspend fun deleteOldUploaded(olderThanMillis: Long) {
        imageUploadDao.deleteOldUploaded(UploadStatus.UPLOADED, olderThanMillis)
    }
}
