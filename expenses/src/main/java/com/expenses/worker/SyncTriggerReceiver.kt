package com.expenses.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Headless trigger for the sync worker, usable from adb or automation:
 *
 *   adb shell am broadcast -a com.expenses.action.SYNC_NOW -p org.golder.expenses
 */
class SyncTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SYNC_NOW) {
            Log.i(TAG, "Sync requested by broadcast")
            SyncWorker.scheduleImmediateSync(context)
        }
    }

    companion object {
        const val ACTION_SYNC_NOW = "com.expenses.action.SYNC_NOW"
        private const val TAG = "SyncTriggerReceiver"
    }
}
