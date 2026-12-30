package com.expenses.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "image_upload_queue")
data class ImageUpload(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val expenseId: String,
    val localFilePath: String,
    val objectStoreUri: String? = null,
    val uploadStatus: UploadStatus = UploadStatus.PENDING,
    val uploadAttempts: Int = 0,
    val lastUploadError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val uploadedAt: Long? = null
)

enum class UploadStatus {
    PENDING,
    UPLOADING,
    UPLOADED,
    FAILED
}
