package com.expenses.presentation.state

import androidx.work.Data
import androidx.work.WorkInfo

/**
 * What the UI can tell the user about the most recent sync run.
 *
 * Derived from the WorkManager [WorkInfo] of the immediate sync request, so
 * the list screen can show progress while a sync runs and the outcome after.
 */
sealed interface SyncUiState {
    /** No sync has run yet (or the last one was cancelled). */
    data object Idle : SyncUiState

    /** A sync is executing right now. */
    data object Running : SyncUiState

    /** The last run failed transiently and WorkManager will retry it. */
    data class Retrying(val attempt: Int) : SyncUiState

    /** The last run finished; [failed] expenses still need attention. */
    data class Completed(val synced: Int, val failed: Int) : SyncUiState

    /** The sync cannot proceed until its configuration or data is fixed. */
    data class Failed(val message: String) : SyncUiState
}

/**
 * Pure mapping from a WorkManager state to [SyncUiState], kept free of
 * [WorkInfo] so it can be unit tested with plain values.
 */
fun toSyncUiState(
    state: WorkInfo.State?,
    runAttemptCount: Int = 0,
    outputData: Data = Data.EMPTY,
): SyncUiState = when (state) {
    null -> SyncUiState.Idle
    WorkInfo.State.BLOCKED,
    WorkInfo.State.ENQUEUED ->
        if (runAttemptCount > 0) SyncUiState.Retrying(runAttemptCount) else SyncUiState.Idle
    WorkInfo.State.RUNNING -> SyncUiState.Running
    WorkInfo.State.SUCCEEDED -> {
        // The worker reports configuration problems as a successful run with
        // an error payload: nothing synced and nothing will be until fixed.
        val error = outputData.getString(SyncKeys.ERROR)
        val synced = outputData.getInt(SyncKeys.SUCCESS, 0)
        if (error != null && synced == 0) {
            SyncUiState.Failed(error)
        } else {
            SyncUiState.Completed(
                synced = synced,
                failed = outputData.getInt(SyncKeys.FAILURE, 0),
            )
        }
    }
    WorkInfo.State.FAILED -> SyncUiState.Failed(
        outputData.getString(SyncKeys.ERROR) ?: "Sync failed"
    )
    WorkInfo.State.CANCELLED -> SyncUiState.Idle
}

fun WorkInfo?.toSyncUiState(): SyncUiState = toSyncUiState(
    state = this?.state,
    runAttemptCount = this?.runAttemptCount ?: 0,
    outputData = this?.outputData ?: Data.EMPTY,
)

/** Maps a unique work's history to the state of its most recent run. */
fun List<WorkInfo>.latestSyncUiState(): SyncUiState =
    (lastOrNull { it.state != WorkInfo.State.CANCELLED } ?: lastOrNull()).toSyncUiState()

/**
 * Combines the states of the immediate (manual) and periodic sync work,
 * preferring whichever most needs the user's attention: an active run first,
 * then an active retry, then a terminal failure, then a finished run.
 */
fun mergeSyncUiStates(immediate: SyncUiState, periodic: SyncUiState): SyncUiState {
    val states = listOf(immediate, periodic)
    states.firstOrNull { it is SyncUiState.Running }?.let { return it }
    states.filterIsInstance<SyncUiState.Retrying>().maxByOrNull { it.attempt }?.let { return it }
    states.firstOrNull { it is SyncUiState.Failed }?.let { return it }
    states.filterIsInstance<SyncUiState.Completed>().maxByOrNull { it.failed }?.let { return it }
    return SyncUiState.Idle
}

/** Keys shared between [com.expenses.worker.SyncWorker]'s output data and the UI. */
object SyncKeys {
    const val SUCCESS = "success_count"
    const val FAILURE = "failure_count"
    const val TOTAL = "total"
    const val ERROR = "error"
}
