package com.expenses.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class WebDAVClient @Inject constructor(
    private val config: WebDAVConfig,
    private val okHttpClient: OkHttpClient
) {
    private fun mediaTypeFor(name: String) = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "heic", "heif" -> "image/heic"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        else -> "image/jpeg"
    }.toMediaType()

    private fun encodePathSegment(segment: String): String =
        java.net.URLEncoder.encode(segment, Charsets.UTF_8.name()).replace("+", "%20")

    private fun buildUrl(path: String): String {
        val baseUrl = config.url.trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$baseUrl$cleanPath"
    }

    suspend fun uploadFile(file: File, expenseId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fileName = "${UUID.randomUUID()}-${file.name}"
            val url = buildUrl("/receipts/${encodePathSegment(expenseId)}/${encodePathSegment(fileName)}")
            val mediaType = mediaTypeFor(file.name)

            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", Credentials.basic(config.username, config.password))
                .addHeader("Content-Type", mediaType.toString())
                .put(file.readBytes().toRequestBody(mediaType))
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(url)
                } else {
                    Result.failure(IOException("HTTP ${response.code}: ${response.message}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun close() {
    }

    companion object {
        fun createClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build()
        }
    }
}
