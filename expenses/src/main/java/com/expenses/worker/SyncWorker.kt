package com.expenses.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.expenses.data.local.SettingsDataStore
import com.expenses.data.remote.AmqpClient
import com.expenses.data.remote.WebhookClient
import com.expenses.data.local.entity.Expense
import com.expenses.data.repository.ExpenseRepository
import com.expenses.presentation.state.SyncKeys
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: ExpenseRepository,
    private val amqpClient: AmqpClient,
    private val webhookClient: WebhookClient,
    private val settingsDataStore: SettingsDataStore
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val unsyncedExpenses = repository.getUnsyncedExpenses()
            android.util.Log.i(TAG, "Sync run started: ${unsyncedExpenses.size} unsynced expense(s)")

            if (unsyncedExpenses.isEmpty()) {
                return@withContext Result.success()
            }

            // Give up on expenses the user has not fixed after N attempts; they
            // stay visible as unsynced and re-arm when the expense is edited.
            val maxAttempts = settingsDataStore.webhookRetryCount.first().coerceIn(1, 1000)
            val eligible = unsyncedExpenses.filter { it.syncAttempts < maxAttempts }
            val skipped = unsyncedExpenses.size - eligible.size
            if (skipped > 0) {
                android.util.Log.w(TAG, "Skipping $skipped expense(s) that exceeded $maxAttempts sync attempts")
            }
            if (eligible.isEmpty()) {
                return@withContext Result.success(
                    workDataOf(
                        SyncKeys.SUCCESS to 0,
                        SyncKeys.FAILURE to 0,
                        SyncKeys.TOTAL to unsyncedExpenses.size,
                        SyncKeys.ERROR to "$skipped expense(s) not synced after $maxAttempts attempts - edit them to retry"
                    )
                )
            }

            val syncBackend = settingsDataStore.syncBackend.first()
            android.util.Log.i(TAG, "Syncing ${eligible.size} expense(s) via $syncBackend")

            // A misconfigured backend is not a transient failure: retrying the
            // same request every 15 minutes can never succeed. Report it (the
            // UI shows the message) and leave the work in a successful state
            // so the periodic schedule keeps checking for a configuration fix.
            val configurationError = configurationError(syncBackend)
            if (configurationError != null) {
                android.util.Log.w(TAG, "Sync not attempted: $configurationError")
                return@withContext Result.success(
                    workDataOf(
                        SyncKeys.SUCCESS to 0,
                        SyncKeys.FAILURE to 0,
                        SyncKeys.TOTAL to eligible.size,
                        SyncKeys.ERROR to configurationError
                    )
                )
            }

            val result = if (syncBackend == "webhook") {
                syncViaWebhook(eligible)
            } else {
                syncViaAmqp(eligible)
            }
            android.util.Log.i(TAG, "Sync run finished: $result")
            result
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Sync run failed", e)
            Result.retry()
        }
    }

    /** Returns a user-facing message when the selected backend lacks configuration. */
    private suspend fun configurationError(syncBackend: String): String? {
        return if (syncBackend == "webhook") {
            val url = settingsDataStore.webhookUrl.first()
            if (url.isBlank()) "Webhook URL is not configured - set it in Settings" else null
        } else {
            val host = settingsDataStore.amqpHost.first()
            when {
                host.isBlank() -> "AMQP host is not configured - set it in Settings"
                // The stored default is localhost, which on a phone/tablet can
                // never be the real broker.
                host == "localhost" -> "AMQP host is still the localhost default - set the real broker in Settings"
                else -> null
            }
        }
    }

    private suspend fun syncViaAmqp(unsyncedExpenses: List<Expense>): Result {
        val connectionResult = amqpClient.connect()
        if (connectionResult.isFailure) {
            return Result.retry()
        }

        var successCount = 0
        var failureCount = 0
        var firstError: String? = null

        unsyncedExpenses.forEach { expense ->
            val publishResult = amqpClient.publishExpense(expense)

            if (publishResult.isSuccess) {
                repository.markAsSynced(expense.id)
                successCount++
            } else {
                val message = publishResult.exceptionOrNull()?.message
                if (firstError == null) firstError = message
                repository.incrementSyncAttempts(expense.id, message)
                failureCount++
            }
        }

        amqpClient.disconnect()

        return syncResult(successCount, failureCount, unsyncedExpenses.size, firstError)
    }

    private suspend fun syncViaWebhook(unsyncedExpenses: List<Expense>): Result {
        var successCount = 0
        var failureCount = 0
        var firstError: String? = null

        unsyncedExpenses.forEach { expense ->
            val postResult = webhookClient.postExpense(expense)

            if (postResult.isSuccess) {
                repository.markAsSynced(expense.id)
                successCount++
            } else {
                val message = postResult.exceptionOrNull()?.message
                if (firstError == null) firstError = message
                repository.incrementSyncAttempts(expense.id, message)
                failureCount++
            }
        }

        return syncResult(successCount, failureCount, unsyncedExpenses.size, firstError)
    }

    private fun syncResult(
        successCount: Int,
        failureCount: Int,
        total: Int,
        firstError: String?
    ): Result {
        val builder = Data.Builder()
            .putInt(SyncKeys.SUCCESS, successCount)
            .putInt(SyncKeys.FAILURE, failureCount)
            .putInt(SyncKeys.TOTAL, total)
        firstError?.let { builder.putString(SyncKeys.ERROR, it) }
        val outputData = builder.build()

        return if (failureCount > 0 && successCount == 0) {
            Result.retry()
        } else {
            Result.success(outputData)
        }
    }

    companion object {
        private const val TAG = "SyncWorker"
        const val WORK_NAME = "expense_sync_work"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
        }

        fun scheduleImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "${WORK_NAME}_immediate",
                // REPLACE, not KEEP: a manual sync tapped while an earlier
                // request is waiting out its retry backoff must actually run.
                ExistingWorkPolicy.REPLACE,
                syncRequest
            )
        }

        fun cancelPeriodicSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
