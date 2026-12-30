package com.expenses.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.expenses.data.model.VendorDirectoryEntry
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vendorDirectoryStore: DataStore<Preferences> by
    preferencesDataStore(name = "vendor_directory")

/** Local cache of the vendor directory synced from Odoo. */
class VendorDirectoryDataStore(private val context: Context) {

    companion object {
        private val VENDORS_JSON = stringPreferencesKey("vendors_json")
        private val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
    }

    private val gson = Gson()
    private val listType = object : TypeToken<List<VendorDirectoryEntry>>() {}.type

    val vendors: Flow<List<VendorDirectoryEntry>> = context.vendorDirectoryStore.data.map { prefs ->
        val json = prefs[VENDORS_JSON] ?: return@map emptyList()
        runCatching { gson.fromJson<List<VendorDirectoryEntry>>(json, listType) }
            .getOrDefault(emptyList())
    }

    val lastSyncedAt: Flow<Long?> = context.vendorDirectoryStore.data.map { prefs ->
        prefs[LAST_SYNCED_AT]
    }

    suspend fun save(vendors: List<VendorDirectoryEntry>, syncedAt: Long) {
        context.vendorDirectoryStore.edit { prefs ->
            prefs[VENDORS_JSON] = gson.toJson(vendors)
            prefs[LAST_SYNCED_AT] = syncedAt
        }
    }

    suspend fun current(): List<VendorDirectoryEntry> = vendors.first()
}
