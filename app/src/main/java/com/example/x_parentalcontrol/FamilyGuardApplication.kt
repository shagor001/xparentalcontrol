package com.example.x_parentalcontrol

import android.app.Application
import android.util.Log
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.worker.LogPruningWorker
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FamilyGuardApplication : Application() {

    companion object {
        private const val TAG = "FamilyGuardApp"
        var isFirebaseInitialized: Boolean = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                isFirebaseInitialized = true
                Log.i(TAG, "Firebase initialized successfully")
            } else {
                val app = FirebaseApp.initializeApp(this)
                isFirebaseInitialized = app != null
                Log.i(TAG, "Firebase initializeApp result: $isFirebaseInitialized")
            }
        } catch (e: Exception) {
            isFirebaseInitialized = false
            Log.w(TAG, "Firebase initialization skipped (google-services.json not configured yet): ${e.message}")
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val intervalMinutes = PreferencesManager(this@FamilyGuardApplication)
                    .pruneIntervalMinutesFlow
                    .first()
                LogPruningWorker.schedule(this@FamilyGuardApplication, intervalMinutes, replaceExisting = false)
            } catch (e: Exception) {
                Log.w(TAG, "Failed scheduling LogPruningWorker on startup: ${e.message}")
            }
        }
    }
}
