package com.expenses.data.remote

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Base64

/**
 * Classifies a receipt image into a vendor/type and extracts structured fields.
 * Heuristic-first approach: source hint + filename/path patterns.
 * OCR/vision extraction is pluggable (future: LocalAI vision endpoint).
 */
object ReceiptClassifier {

    /** Result of classifying a receipt. */
    data class Result(
        val vendor: String,
        val documentKind: String,
        val targetSite: String,
        val targetWorkflow: String,
        val fields: Map<String, String>,
        val overallConfidence: Float,
        val evidence: String,
        val sourceHint: String
    )

    /** Heuristic classification based on source hint and simple text patterns. */
    suspend fun classify(
        contentResolver: ContentResolver,
        imageUri: Uri,
        sourceHint: String = "unknown"
    ): Result = withContext(Dispatchers.Default) {
        val nameAndPath = try {
            val cursor = contentResolver.query(
                imageUri,
                arrayOf(
                    android.provider.OpenableColumns.DISPLAY_NAME
                ),
                null, null, null
            )
            val name = if (cursor != null && cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) ?: "" else ""
            } else ""
            cursor?.close()
            name
        } catch (_: Exception) {
            imageUri.lastPathSegment ?: ""
        }

        val textLower = (nameAndPath + " " + (imageUri.path ?: "")).lowercase()

        when (sourceHint) {
            "camera" -> classifyCamera(textLower)
            "scans" -> classifyScan(textLower)
            else -> classifyUnknown(textLower, sourceHint)
        }
    }

    private fun classifyCamera(textLower: String): Result {
        return when {
            textLower.contains("7-eleven") || textLower.contains("cp all") || textLower.contains("7_11") || textLower.contains("711") -> Result(
                vendor = "7-eleven",
                documentKind = "convenience",
                targetSite = "family",
                targetWorkflow = "standard_expense",
                fields = mapOf("vendor" to "7-eleven", "documentKind" to "convenience", "source" to "camera"),
                overallConfidence = 0.75f,
                evidence = "7-ELEVEN / CP ALL pattern in camera photo",
                sourceHint = "camera"
            )
            textLower.contains("cj more") || textLower.contains("cj_express") || textLower.contains("cjmore") -> Result(
                vendor = "cj-more",
                documentKind = "convenience",
                targetSite = "family",
                targetWorkflow = "standard_expense",
                fields = mapOf("vendor" to "cj-more", "documentKind" to "convenience", "source" to "camera"),
                overallConfidence = 0.75f,
                evidence = "CJ MORE pattern in camera photo",
                sourceHint = "camera"
            )
            textLower.contains("amazon") && textLower.contains("coffee") -> Result(
                vendor = "amazon-coffee",
                documentKind = "coffee",
                targetSite = "family",
                targetWorkflow = "standard_expense",
                fields = mapOf("vendor" to "amazon-coffee", "documentKind" to "coffee", "source" to "camera"),
                overallConfidence = 0.70f,
                evidence = "Amazon coffee pattern in camera photo",
                sourceHint = "camera"
            )
            else -> Result(
                vendor = "unknown",
                documentKind = "other",
                targetSite = "family",
                targetWorkflow = "review",
                fields = mapOf("source" to "camera"),
                overallConfidence = 0.30f,
                evidence = "camera photo, no known vendor pattern matched",
                sourceHint = "camera"
            )
        }
    }

    private fun classifyScan(textLower: String): Result {
        return when {
            textLower.contains("ptt") || textLower.contains("petrol") || textLower.contains("station") -> Result(
                vendor = "ptt",
                documentKind = "fuel",
                targetSite = "family",
                targetWorkflow = "cross_entity",
                fields = mapOf("vendor" to "ptt", "documentKind" to "fuel", "source" to "scans", "crossEntity" to "family->rossgolderltd"),
                overallConfidence = 0.65f,
                evidence = "PTT petrol receipt (scanned); family pays -> rossgolderltd recharge",
                sourceHint = "scans"
            )
            textLower.contains("ais") || textLower.contains("advanced info service") -> Result(
                vendor = "ais",
                documentKind = "telco",
                targetSite = "family",
                targetWorkflow = "vendor_bill",
                fields = mapOf("vendor" to "ais", "documentKind" to "telco", "source" to "scans"),
                overallConfidence = 0.60f,
                evidence = "AIS telecom bill (scanned)",
                sourceHint = "scans"
            )
            textLower.contains("true") -> Result(
                vendor = "true",
                documentKind = "telco",
                targetSite = "family",
                targetWorkflow = "vendor_bill",
                fields = mapOf("vendor" to "true", "documentKind" to "telco", "source" to "scans"),
                overallConfidence = 0.60f,
                evidence = "True telecom bill (scanned)",
                sourceHint = "scans"
            )
            textLower.contains("tot") || textLower.contains(" nt ") || textLower.contains("nt_") -> Result(
                vendor = "tot-nt",
                documentKind = "telco",
                targetSite = "family",
                targetWorkflow = "vendor_bill",
                fields = mapOf("vendor" to "tot-nt", "documentKind" to "telco", "source" to "scans"),
                overallConfidence = 0.60f,
                evidence = "TOT/NT telecom bill (scanned)",
                sourceHint = "scans"
            )
            else -> Result(
                vendor = "unknown",
                documentKind = "other",
                targetSite = "family",
                targetWorkflow = "review",
                fields = mapOf("source" to "scans"),
                overallConfidence = 0.40f,
                evidence = "scanned document, no known vendor pattern matched",
                sourceHint = "scans"
            )
        }
    }

    private fun classifyUnknown(textLower: String, sourceHint: String): Result {
        // Try both heuristics when source is unknown
        val camera = classifyCamera(textLower)
        if (camera.vendor != "unknown") return camera.copy(sourceHint = sourceHint)
        val scan = classifyScan(textLower)
        if (scan.vendor != "unknown") return scan.copy(sourceHint = sourceHint)
        return Result(
            vendor = "unknown",
            documentKind = "other",
            targetSite = "family",
            targetWorkflow = "review",
            fields = emptyMap(),
            overallConfidence = 0.20f,
            evidence = "no source hint and no known vendor pattern matched",
            sourceHint = sourceHint
        )
    }

    /** Compute a content hash for idempotent dedupe. */
    suspend fun computeHash(contentResolver: ContentResolver, uri: Uri): String = withContext(Dispatchers.IO) {
        try {
            val inputStream = contentResolver.openInputStream(uri) ?: return@withContext "error:no-stream"
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            var read: Int
            while (inputStream.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
            inputStream.close()
            Base64.getEncoder().encodeToString(digest.digest())
        } catch (e: Exception) {
            "error:${e.message}"
        }
    }
}
