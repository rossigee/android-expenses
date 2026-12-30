package com.expenses.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.expenses.data.local.dao.CategoryDao
import com.expenses.data.local.dao.ExpenseDao
import com.expenses.data.local.dao.ImageUploadDao
import com.expenses.data.local.dao.PaymentMethodDao
import com.expenses.data.local.entity.Category
import com.expenses.data.local.entity.Expense
import com.expenses.data.local.entity.ImageUpload
import com.expenses.data.local.entity.PaymentMethod

@Database(
    entities = [Expense::class, ImageUpload::class, PaymentMethod::class, Category::class],
    version = 4,
    exportSchema = true
)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun imageUploadDao(): ImageUploadDao
    abstract fun paymentMethodDao(): PaymentMethodDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        const val DATABASE_NAME = "expense_database"
    }
}
