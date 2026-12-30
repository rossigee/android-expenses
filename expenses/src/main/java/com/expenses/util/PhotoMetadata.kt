package com.expenses.util

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File

/** Best-effort capture timestamps for receipt photos and shared media. */
object PhotoMetadata {

    /**
     * Capture time of [uri] in epoch millis, or null when unknown.
     *
     * Content URIs from the gallery/other apps are looked up in MediaStore
     * (DATE_TAKEN, then DATE_ADDED); file URIs fall back to the file's
     * modification time, which is accurate for photos the app just captured.
     */
    fun takenAt(context: Context, uri: Uri): Long? {
        if (uri.scheme == "content") {
            queryMediaStore(context, uri)?.let { return it }
        }
        val path = uri.path ?: return null
        val file = File(path)
        return if (file.exists()) file.lastModified() else null
    }

    private fun queryMediaStore(context: Context, uri: Uri): Long? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DATE_TAKEN, MediaStore.MediaColumns.DATE_ADDED),
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val taken = cursor.getLong(0)
                    if (taken > 0) taken else cursor.getLong(1) * 1000
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}
