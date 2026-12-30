package com.expenses.data.local.dao

import androidx.room.*
import com.expenses.data.local.entity.Expense
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Query("SELECT * FROM expenses ORDER BY timestamp DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getExpenseById(id: String): Expense?

    @Query("SELECT * FROM expenses WHERE isSynced = 0 ORDER BY createdAt ASC")
    suspend fun getUnsyncedExpenses(): List<Expense>

    @Query("SELECT COUNT(*) FROM expenses WHERE isSynced = 0")
    fun getUnsyncedCount(): Flow<Int>

    @Query("SELECT MAX(syncedAt) FROM expenses WHERE isSynced = 1")
    fun getLastSyncedAt(): Flow<Long?>

    /**
     * Previously used descriptions, most used first (ties: most recent).
     * Feeds the description autocomplete so recurring entries stay consistent.
     */
    @Query(
        "SELECT description FROM expenses " +
            "WHERE description IS NOT NULL AND TRIM(description) != '' " +
            "GROUP BY description ORDER BY COUNT(*) DESC, MAX(timestamp) DESC"
    )
    fun observePreviousDescriptions(): Flow<List<String>>

    @Query("SELECT * FROM expenses WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    fun getExpensesByDateRange(startTime: Long, endTime: Long): Flow<List<Expense>>

    @Query("SELECT * FROM expenses WHERE category = :category ORDER BY timestamp DESC")
    fun getExpensesByCategory(category: String): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<Expense>)

    @Update
    suspend fun updateExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    @Query("UPDATE expenses SET isSynced = 1, syncedAt = :syncedAt WHERE id = :id")
    suspend fun markAsSynced(id: String, syncedAt: Long = System.currentTimeMillis())

    @Query("UPDATE expenses SET syncAttempts = syncAttempts + 1, lastSyncError = :error WHERE id = :id")
    suspend fun incrementSyncAttempts(id: String, error: String?)

    @Query("DELETE FROM expenses WHERE isSynced = 1 AND syncedAt < :beforeTimestamp")
    suspend fun deleteSyncedExpensesOlderThan(beforeTimestamp: Long)


    @Query("SELECT * FROM expenses WHERE merchant = :merchant ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastExpenseForMerchant(merchant: String): Expense?
}
