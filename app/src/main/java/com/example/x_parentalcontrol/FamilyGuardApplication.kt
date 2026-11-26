package com.example.x_parentalcontrol

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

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
    }
}
