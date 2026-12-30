package com.expenses.data.repository

import com.expenses.data.local.dao.ExpenseDao
import com.expenses.data.local.entity.Expense
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepository @Inject constructor(
    private val expenseDao: ExpenseDao
) {

    fun getAllExpenses(): Flow<List<Expense>> = expenseDao.getAllExpenses()

    fun getUnsyncedCount(): Flow<Int> = expenseDao.getUnsyncedCount()

    fun getLastSyncedAt(): Flow<Long?> = expenseDao.getLastSyncedAt()

    fun observePreviousDescriptions(): Flow<List<String>> =
        expenseDao.observePreviousDescriptions()

    suspend fun getExpenseById(id: String): Expense? = expenseDao.getExpenseById(id)

    suspend fun getUnsyncedExpenses(): List<Expense> = expenseDao.getUnsyncedExpenses()

    suspend fun getLastExpenseForMerchant(merchant: String): Expense? =
        expenseDao.getLastExpenseForMerchant(merchant)

    fun getExpensesByDateRange(startTime: Long, endTime: Long): Flow<List<Expense>> =
        expenseDao.getExpensesByDateRange(startTime, endTime)

    fun getExpensesByCategory(category: String): Flow<List<Expense>> =
        expenseDao.getExpensesByCategory(category)

    suspend fun addExpense(expense: Expense): Long = expenseDao.insertExpense(expense)

    suspend fun updateExpense(expense: Expense) = expenseDao.updateExpense(expense)

    suspend fun deleteExpense(expense: Expense) = expenseDao.deleteExpense(expense)

    suspend fun deleteExpenseById(id: String) = expenseDao.deleteExpenseById(id)

    suspend fun markAsSynced(id: String, syncedAt: Long = System.currentTimeMillis()) =
        expenseDao.markAsSynced(id, syncedAt)

    suspend fun incrementSyncAttempts(id: String, error: String?) =
        expenseDao.incrementSyncAttempts(id, error)

    suspend fun deleteSyncedExpensesOlderThan(beforeTimestamp: Long) =
        expenseDao.deleteSyncedExpensesOlderThan(beforeTimestamp)

}
