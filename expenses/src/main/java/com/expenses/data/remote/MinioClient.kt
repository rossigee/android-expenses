package com.expenses.data.remote

import io.minio.MinioClient as MinioSdkClient
import io.minio.PutObjectArgs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

class MinioClient @Inject constructor(
    private val config: MinioConfig
) {
    private var client: MinioSdkClient? = null

    private fun getClient(): MinioSdkClient {
        if (client == null) {
            client = MinioSdkClient.builder()
                .endpoint(
                    if (config.useSsl) "https://${config.endpoint}"
                    else "http://${config.endpoint}"
                )
                .region(config.region)
                .credentials(config.accessKey, config.secretKey)
                .build()
        }
        return client!!
    }

    suspend fun uploadFile(file: File, expenseId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val objectName = "receipts/${expenseId}/${UUID.randomUUID()}-${file.name}"

            getClient().putObject(
                PutObjectArgs.builder()
                    .bucket(config.bucket)
                    .`object`(objectName)
                    .stream(file.inputStream(), file.length(), -1)
                    .contentType("image/jpeg")
                    .build()
            )

            val url = if (config.useSsl) {
                "https://${config.endpoint}/${config.bucket}/${objectName}"
            } else {
                "http://${config.endpoint}/${config.bucket}/${objectName}"
            }

            Result.success(url)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun close() {
        client = null
    }
}
