package com.expenses.data.remote

import com.expenses.data.model.VendorDirectoryEntry
import com.expenses.data.model.VendorUsualItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject

/** Fetches the curated vendor directory from the Odoo mobile expenses API. */
class VendorDirectoryClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    suspend fun fetch(baseUrl: String, authHeader: String): List<VendorDirectoryEntry> =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/mobile_expenses/vendors")
                .addHeader("Authorization", authHeader)
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Vendor sync failed: HTTP ${response.code}")
                }
                val body = response.body.string()
                val array = JSONObject(body).optJSONArray("vendors")
                    ?: return@withContext emptyList()

                (0 until array.length()).mapNotNull { i ->
                    val item = array.optJSONObject(i) ?: return@mapNotNull null
                    val itemsArray = item.optJSONArray("items")
                    val usualItems = (0 until (itemsArray?.length() ?: 0)).mapNotNull { j ->
                        val quick = itemsArray?.optJSONObject(j) ?: return@mapNotNull null
                        VendorUsualItem(
                            name = quick.optString("name"),
                            amount = quick.optDouble("amount"),
                            category = quick.optString("category").takeIf {
                                it.isNotBlank() && it != "null"
                            }
                        )
                    }
                    VendorDirectoryEntry(
                        id = item.optLong("id"),
                        name = item.optString("name"),
                        latitude = item.optDouble("latitude"),
                        longitude = item.optDouble("longitude"),
                        category = item.optString("category").takeIf {
                            it.isNotBlank() && it != "null"
                        },
                        items = usualItems
                    )
                }
            }
        }
}
