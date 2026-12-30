package com.expenses.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "payment_methods")
data class PaymentMethod(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sortOrder: Int,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
