package com.example.x_parentalcontrol.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.service.AppLockService
import com.example.x_parentalcontrol.worker.LogPruningWorker
import com.example.x_parentalcontrol.worker.ScreenTimeEnforcerWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootCompletedReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            Log.i(TAG, "Boot completed event received. Checking device role for background workers...")
            val appContext = context.applicationContext
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefsManager = PreferencesManager(appContext)
                    val role = prefsManager.roleFlow.first()
                    if (role == "CHILD") {
                        ScreenTimeEnforcerWorker.schedule(appContext)
                        try {
                            AppLockService.start(appContext)
                        } catch (e: Exception) {
                            Log.w(TAG, "Could not start AppLockService on boot: ${e.message}")
                        }
                    }
                    if (role == "CHILD" || role == "PARENT") {
                        val intervalMinutes = prefsManager.pruneIntervalMinutesFlow.first()
                        LogPruningWorker.schedule(appContext, intervalMinutes)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed scheduling background services on boot: ${e.message}")
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
