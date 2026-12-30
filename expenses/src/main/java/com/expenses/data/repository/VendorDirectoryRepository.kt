package com.expenses.data.repository

import android.util.Log
import com.expenses.data.local.SettingsDataStore
import com.expenses.data.local.VendorDirectoryDataStore
import com.expenses.data.model.VendorDirectoryEntry
import com.expenses.data.remote.VendorDirectoryClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Synchronises and queries the vendor directory synced from Odoo. */
@Singleton
class VendorDirectoryRepository @Inject constructor(
    private val dataStore: VendorDirectoryDataStore,
    private val client: VendorDirectoryClient,
    private val settings: SettingsDataStore
) {
    val vendors: Flow<List<VendorDirectoryEntry>> = dataStore.vendors

    /**
     * Pull the vendor directory from the configured mobile expenses endpoint.
     * Returns the number of synced vendors, or a failure when the app is not
     * paired yet or the request fails.
     */
    suspend fun sync(): Result<Int> {
        return try {
            val webhookUrl = settings.webhookUrl.first()
            val authHeader = settings.webhookAuthHeader.first()
            if (webhookUrl.isBlank() || authHeader.isBlank()) {
                Log.i(TAG, "Vendor sync skipped: mobile expenses endpoint not configured")
                return Result.failure(IllegalStateException("Mobile expenses endpoint not configured"))
            }
            val baseUrl = webhookUrl.substringBefore("/mobile_expenses")
            val vendors = client.fetch(baseUrl, authHeader)
            dataStore.save(vendors, System.currentTimeMillis())
            Log.i(TAG, "Vendor sync finished: ${vendors.size} vendor(s)")
            Result.success(vendors.size)
        } catch (e: Exception) {
            Log.w(TAG, "Vendor sync failed", e)
            Result.failure(e)
        }
    }

    /** Vendors within [radiusMeters] of the given position, nearest first. */
    suspend fun nearest(
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = 200.0,
        limit: Int = 3
    ): List<Pair<VendorDirectoryEntry, Double>> =
        VendorMatcher.nearest(dataStore.current(), latitude, longitude, radiusMeters, limit)

    companion object {
        private const val TAG = "VendorDirectory"
    }
}
