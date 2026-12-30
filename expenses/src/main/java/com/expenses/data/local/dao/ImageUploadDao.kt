package com.expenses.data.local.dao

import androidx.room.*
import com.expenses.data.local.entity.ImageUpload
import com.expenses.data.local.entity.UploadStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ImageUploadDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(imageUpload: ImageUpload)

    @Update
    suspend fun update(imageUpload: ImageUpload)

    @Delete
    suspend fun delete(imageUpload: ImageUpload)

    @Query("SELECT * FROM image_upload_queue WHERE uploadStatus = :status ORDER BY createdAt ASC")
    suspend fun getByStatus(status: UploadStatus): List<ImageUpload>

    @Query("SELECT * FROM image_upload_queue WHERE uploadStatus IN (:statuses) ORDER BY createdAt ASC")
    suspend fun getByStatuses(statuses: List<UploadStatus>): List<ImageUpload>

    @Query("SELECT * FROM image_upload_queue WHERE expenseId = :expenseId")
    suspend fun getByExpenseId(expenseId: String): List<ImageUpload>

    @Query("SELECT * FROM image_upload_queue WHERE id = :id")
    suspend fun getById(id: String): ImageUpload?

    @Query("SELECT * FROM image_upload_queue WHERE uploadStatus = :status ORDER BY createdAt ASC")
    fun observeByStatus(status: UploadStatus): Flow<List<ImageUpload>>

    @Query("SELECT COUNT(*) FROM image_upload_queue WHERE uploadStatus IN (:statuses)")
    fun observePendingCount(statuses: List<UploadStatus> = listOf(UploadStatus.PENDING, UploadStatus.FAILED)): Flow<Int>

    @Query("UPDATE image_upload_queue SET uploadStatus = :status, objectStoreUri = :uri, uploadedAt = :uploadedAt WHERE id = :id")
    suspend fun markAsUploaded(id: String, status: UploadStatus, uri: String, uploadedAt: Long = System.currentTimeMillis())

    @Query("UPDATE image_upload_queue SET uploadStatus = :status, uploadAttempts = uploadAttempts + 1, lastUploadError = :error WHERE id = :id")
    suspend fun markAsFailed(id: String, status: UploadStatus, error: String)

    @Query("UPDATE image_upload_queue SET uploadStatus = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: UploadStatus)

    @Query("UPDATE image_upload_queue SET uploadStatus = 'PENDING' WHERE uploadStatus = 'UPLOADING'")
    suspend fun resetUploadingToPending()

    @Query("DELETE FROM image_upload_queue WHERE expenseId = :expenseId")
    suspend fun deleteByExpenseId(expenseId: String)

    @Query("DELETE FROM image_upload_queue WHERE uploadStatus = :status AND uploadedAt < :olderThan")
    suspend fun deleteOldUploaded(status: UploadStatus = UploadStatus.UPLOADED, olderThan: Long)
}
