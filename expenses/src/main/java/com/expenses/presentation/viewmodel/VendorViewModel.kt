package com.expenses.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expenses.data.local.CommonVendorsDataStore
import com.expenses.data.model.VendorDirectoryEntry
import com.expenses.data.repository.VendorDirectoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VendorViewModel @Inject constructor(
    private val commonVendorsDataStore: CommonVendorsDataStore,
    private val vendorDirectoryRepository: VendorDirectoryRepository
) : ViewModel() {

    val commonVendors: StateFlow<List<String>> = commonVendorsDataStore.commonVendors
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val directory: StateFlow<List<VendorDirectoryEntry>> = vendorDirectoryRepository.vendors
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addVendor(vendorName: String) {
        if (vendorName.isNotBlank()) {
            viewModelScope.launch {
                commonVendorsDataStore.addVendor(vendorName.trim())
            }
        }
    }

    /** Sync the vendor directory from Odoo; safe to call on every app start. */
    fun syncVendorDirectory() {
        viewModelScope.launch {
            vendorDirectoryRepository.sync()
        }
    }

    /** Nearest known vendors for a location, nearest first. */
    suspend fun nearbyVendors(
        latitude: Double,
        longitude: Double,
        radiusMeters: Double = 200.0
    ): List<Pair<VendorDirectoryEntry, Double>> =
        vendorDirectoryRepository.nearest(latitude, longitude, radiusMeters)
}
