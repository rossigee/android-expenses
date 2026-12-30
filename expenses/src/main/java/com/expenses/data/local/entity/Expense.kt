package com.expenses.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    val amount: Double,
    val currency: String = "USD",
    val timestamp: Long = System.currentTimeMillis(),

    val category: String? = null,
    val merchant: String? = null,
    val paymentMethod: String, // CASH, CARD, DIGITAL_WALLET, BANK_TRANSFER, OTHER
    val description: String? = null,

    // Optional location data
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationAddress: String? = null,

    // Optional receipt reference
    val receiptPhotoPath: String? = null,
    val receiptObjectStoreUri: String? = null,

    // Sync tracking
    val isSynced: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null,
    val syncAttempts: Int = 0,
    val lastSyncError: String? = null
)
