package com.expenses.data.repository

import com.expenses.data.local.dao.PaymentMethodDao
import com.expenses.data.local.entity.PaymentMethod
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentMethodRepository @Inject constructor(
    private val paymentMethodDao: PaymentMethodDao
) {

    fun getAllActive(): Flow<List<PaymentMethod>> = paymentMethodDao.getAllActive()

    fun getAll(): Flow<List<PaymentMethod>> = paymentMethodDao.getAll()

    suspend fun getById(id: String): PaymentMethod? = paymentMethodDao.getById(id)

    suspend fun insert(paymentMethod: PaymentMethod) {
        paymentMethodDao.insert(paymentMethod)
    }

    suspend fun insertAll(paymentMethods: List<PaymentMethod>) {
        paymentMethodDao.insertAll(paymentMethods)
    }

    suspend fun update(paymentMethod: PaymentMethod) {
        paymentMethodDao.update(paymentMethod)
    }

    suspend fun delete(paymentMethod: PaymentMethod) {
        paymentMethodDao.delete(paymentMethod)
    }

    suspend fun updateSortOrder(id: String, newOrder: Int) {
        paymentMethodDao.updateSortOrder(id, newOrder)
    }

    suspend fun reorderAll(paymentMethods: List<PaymentMethod>) {
        paymentMethods.forEachIndexed { index, paymentMethod ->
            paymentMethodDao.updateSortOrder(paymentMethod.id, index)
        }
    }

    suspend fun getCount(): Int = paymentMethodDao.getCount()

    suspend fun initializeDefaults() {
        if (getCount() == 0) {
            val defaults = listOf(
                PaymentMethod(name = "Cash THB", sortOrder = 0),
                PaymentMethod(name = "Lightning", sortOrder = 1),
                PaymentMethod(name = "PromptPay", sortOrder = 2),
                PaymentMethod(name = "TrueWallet", sortOrder = 3),
                PaymentMethod(name = "Card", sortOrder = 4),
                PaymentMethod(name = "Bank Transfer", sortOrder = 5),
                PaymentMethod(name = "Other", sortOrder = 6)
            )
            insertAll(defaults)
        }
    }

    suspend fun exportPaymentMethods(): List<PaymentMethod> {
        return paymentMethodDao.getAllSnapshot()
    }

    suspend fun importPaymentMethods(paymentMethods: List<PaymentMethod>) {
        // Clear and re-insert atomically so a failure cannot leave an empty table
        paymentMethodDao.replaceAll(paymentMethods)
    }
}
