package com.expenses.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.vendorsDataStore: DataStore<Preferences> by preferencesDataStore(name = "vendors")

class CommonVendorsDataStore(private val context: Context) {

    private val gson = Gson()

    companion object {
        val COMMON_VENDORS = stringPreferencesKey("common_vendors")
    }

    val commonVendors: Flow<List<String>> = context.vendorsDataStore.data.map { preferences ->
        val json = preferences[COMMON_VENDORS] ?: "[]"
        val type = object : TypeToken<List<String>>() {}.type
        gson.fromJson(json, type) ?: emptyList()
    }

    suspend fun updateCommonVendors(vendors: List<String>) {
        context.vendorsDataStore.edit { preferences ->
            preferences[COMMON_VENDORS] = gson.toJson(vendors)
        }
    }

    suspend fun addVendor(vendor: String) {
        val currentVendors = commonVendors.map { it }.first().toMutableList()
        if (!currentVendors.contains(vendor)) {
            currentVendors.add(vendor)
            updateCommonVendors(currentVendors.sorted())
        }
    }

    suspend fun getAllVendors(): List<String> {
        return commonVendors.map { it }.first()
    }

    suspend fun importVendors(vendors: List<String>) {
        updateCommonVendors(vendors.distinct().sorted())
    }

    suspend fun exportVendors(): List<String> {
        return getAllVendors()
    }
}
