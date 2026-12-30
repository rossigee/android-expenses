package com.expenses.data.local.dao

import androidx.room.*
import com.expenses.data.local.entity.PaymentMethod
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentMethodDao {
    @Query("SELECT * FROM payment_methods WHERE isActive = 1 ORDER BY sortOrder ASC")
    fun getAllActive(): Flow<List<PaymentMethod>>

    @Query("SELECT * FROM payment_methods ORDER BY sortOrder ASC")
    fun getAll(): Flow<List<PaymentMethod>>

    @Query("SELECT * FROM payment_methods WHERE id = :id")
    suspend fun getById(id: String): PaymentMethod?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(paymentMethod: PaymentMethod)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(paymentMethods: List<PaymentMethod>)

    @Update
    suspend fun update(paymentMethod: PaymentMethod)

    @Delete
    suspend fun delete(paymentMethod: PaymentMethod)

    @Query("UPDATE payment_methods SET sortOrder = :newOrder WHERE id = :id")
    suspend fun updateSortOrder(id: String, newOrder: Int)

    @Transaction
    suspend fun replaceAll(paymentMethods: List<PaymentMethod>) {
        deleteAll()
        insertAll(paymentMethods)
    }

    @Query("DELETE FROM payment_methods")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM payment_methods")
    suspend fun getCount(): Int

    @Query("SELECT * FROM payment_methods ORDER BY sortOrder ASC")
    suspend fun getAllSnapshot(): List<PaymentMethod>
}
