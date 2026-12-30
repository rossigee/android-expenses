package com.expenses.domain.usecase

import com.expenses.data.local.entity.Expense
import com.expenses.data.repository.ExpenseRepository
import com.expenses.worker.SyncWorker
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AddExpenseUseCase @Inject constructor(
    private val repository: ExpenseRepository,
    @ApplicationContext private val context: Context
) {
    suspend operator fun invoke(expense: Expense): Result<Long> {
        return try {
            val id = repository.addExpense(expense)

            // Trigger immediate sync attempt
            SyncWorker.scheduleImmediateSync(context)

            Result.success(id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
