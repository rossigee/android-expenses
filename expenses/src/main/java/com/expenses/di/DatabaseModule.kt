package com.expenses.di

import android.content.Context
import androidx.room.Room
import com.expenses.data.local.ExpenseDatabase
import com.expenses.data.local.SettingsDataStore
import com.expenses.data.local.dao.ExpenseDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideExpenseDatabase(
        @ApplicationContext context: Context
    ): ExpenseDatabase {
        return Room.databaseBuilder(
            context,
            ExpenseDatabase::class.java,
            ExpenseDatabase.DATABASE_NAME
        )
            // Devices upgrading from pre-4 schema versions may have unknown
            // legacy schemas; keep a destructive path for those only. For
            // version 4+, missing migrations will fail loudly instead of
            // silently wiping unsynced expenses.
            .fallbackToDestructiveMigrationFrom(1, 2, 3)
            .build()
    }

    @Provides
    @Singleton
    fun provideExpenseDao(database: ExpenseDatabase): ExpenseDao {
        return database.expenseDao()
    }

    @Provides
    @Singleton
    fun provideImageUploadDao(database: ExpenseDatabase): com.expenses.data.local.dao.ImageUploadDao {
        return database.imageUploadDao()
    }

    @Provides
    @Singleton
    fun providePaymentMethodDao(database: ExpenseDatabase): com.expenses.data.local.dao.PaymentMethodDao {
        return database.paymentMethodDao()
    }

    @Provides
    @Singleton
    fun provideCategoryDao(database: ExpenseDatabase): com.expenses.data.local.dao.CategoryDao {
        return database.categoryDao()
    }

    @Provides
    @Singleton
    fun provideSettingsDataStore(
        @ApplicationContext context: Context
    ): SettingsDataStore {
        return SettingsDataStore(context)
    }

    @Provides
    @Singleton
    fun provideCommonVendorsDataStore(
        @ApplicationContext context: Context
    ): com.expenses.data.local.CommonVendorsDataStore {
        return com.expenses.data.local.CommonVendorsDataStore(context)
    }

    @Provides
    @Singleton
    fun provideVendorDirectoryDataStore(
        @ApplicationContext context: Context
    ): com.expenses.data.local.VendorDirectoryDataStore {
        return com.expenses.data.local.VendorDirectoryDataStore(context)
    }
}
