package com.expenses.presentation.state

import androidx.work.Data
import androidx.work.WorkInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncUiStateTest {

    @Test
    fun `no work info maps to idle`() {
        assertEquals(SyncUiState.Idle, toSyncUiState(state = null))
    }

    @Test
    fun `fresh enqueued work maps to idle`() {
        assertEquals(SyncUiState.Idle, toSyncUiState(WorkInfo.State.ENQUEUED, runAttemptCount = 0))
    }

    @Test
    fun `enqueued after a failure maps to retrying`() {
        assertEquals(
            SyncUiState.Retrying(2),
            toSyncUiState(WorkInfo.State.ENQUEUED, runAttemptCount = 2)
        )
    }

    @Test
    fun `running maps to running`() {
        assertEquals(SyncUiState.Running, toSyncUiState(WorkInfo.State.RUNNING))
    }

    @Test
    fun `succeeded exposes the worker counts`() {
        val output = Data.Builder()
            .putInt(SyncKeys.SUCCESS, 3)
            .putInt(SyncKeys.FAILURE, 1)
            .putInt(SyncKeys.TOTAL, 4)
            .build()

        assertEquals(
            SyncUiState.Completed(synced = 3, failed = 1),
            toSyncUiState(WorkInfo.State.SUCCEEDED, outputData = output)
        )
    }

    @Test
    fun `succeeded without counts maps to zero`() {
        assertEquals(
            SyncUiState.Completed(synced = 0, failed = 0),
            toSyncUiState(WorkInfo.State.SUCCEEDED)
        )
    }

    @Test
    fun `succeeded with an error and nothing synced maps to failed`() {
        val output = Data.Builder()
            .putInt(SyncKeys.SUCCESS, 0)
            .putInt(SyncKeys.FAILURE, 0)
            .putString(SyncKeys.ERROR, "Webhook URL is not configured")
            .build()

        assertEquals(
            SyncUiState.Failed("Webhook URL is not configured"),
            toSyncUiState(WorkInfo.State.SUCCEEDED, outputData = output)
        )
    }

    @Test
    fun `succeeded with an error but some synced keeps the counts`() {
        val output = Data.Builder()
            .putInt(SyncKeys.SUCCESS, 2)
            .putInt(SyncKeys.FAILURE, 1)
            .putString(SyncKeys.ERROR, "HTTP 500")
            .build()

        assertEquals(
            SyncUiState.Completed(synced = 2, failed = 1),
            toSyncUiState(WorkInfo.State.SUCCEEDED, outputData = output)
        )
    }

    @Test
    fun `failed exposes the error message`() {
        val output = Data.Builder().putString(SyncKeys.ERROR, "Webhook URL is not configured").build()

        assertEquals(
            SyncUiState.Failed("Webhook URL is not configured"),
            toSyncUiState(WorkInfo.State.FAILED, outputData = output)
        )
    }

    @Test
    fun `failed without a message has a fallback`() {
        assertEquals(
            SyncUiState.Failed("Sync failed"),
            toSyncUiState(WorkInfo.State.FAILED)
        )
    }

    @Test
    fun `cancelled maps to idle`() {
        assertEquals(SyncUiState.Idle, toSyncUiState(WorkInfo.State.CANCELLED))
    }

    @Test
    fun `merge prefers a running sync over anything else`() {
        assertEquals(
            SyncUiState.Running,
            mergeSyncUiStates(SyncUiState.Failed("boom"), SyncUiState.Running)
        )
        assertEquals(
            SyncUiState.Running,
            mergeSyncUiStates(SyncUiState.Running, SyncUiState.Completed(3, 1))
        )
    }

    @Test
    fun `merge prefers an active retry over a terminal state`() {
        assertEquals(
            SyncUiState.Retrying(4),
            mergeSyncUiStates(SyncUiState.Failed("boom"), SyncUiState.Retrying(4))
        )
    }

    @Test
    fun `merge keeps the highest retry attempt`() {
        assertEquals(
            SyncUiState.Retrying(5),
            mergeSyncUiStates(SyncUiState.Retrying(2), SyncUiState.Retrying(5))
        )
    }

    @Test
    fun `merge prefers a failure over a completed run`() {
        assertEquals(
            SyncUiState.Failed("boom"),
            mergeSyncUiStates(SyncUiState.Completed(2, 0), SyncUiState.Failed("boom"))
        )
    }

    @Test
    fun `merge keeps the completed run with more failures`() {
        assertEquals(
            SyncUiState.Completed(1, 3),
            mergeSyncUiStates(SyncUiState.Completed(4, 0), SyncUiState.Completed(1, 3))
        )
    }

    @Test
    fun `merge of two idle states is idle`() {
        assertEquals(SyncUiState.Idle, mergeSyncUiStates(SyncUiState.Idle, SyncUiState.Idle))
    }
}
