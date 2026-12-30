package com.expenses

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.expenses.data.repository.CategoryRepository
import com.expenses.data.repository.PaymentMethodRepository
import com.expenses.worker.ImageUploadWorker
import com.expenses.worker.SyncWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class ExpenseApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var paymentMethodRepository: PaymentMethodRepository

    @Inject
    lateinit var categoryRepository: CategoryRepository

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Initialize default payment methods and categories
        applicationScope.launch {
            paymentMethodRepository.initializeDefaults()
            categoryRepository.initializeDefaults()
        }

        // Schedule periodic sync
        SyncWorker.schedulePeriodicSync(this)

        // Schedule periodic image upload
        ImageUploadWorker.schedulePeriodicUpload(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
