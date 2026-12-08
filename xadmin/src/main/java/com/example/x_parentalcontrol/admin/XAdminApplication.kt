package com.example.x_parentalcontrol.admin

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

class XAdminApplication : Application() {

    companion object {
        private const val TAG = "XAdminApp"
    }

    override fun onCreate() {
        super.onCreate()
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setProjectId("x-parentalcontrol")
                    .setApplicationId("1:131219772824:android:a2b140a29118a502ea07ed")
                    .setApiKey("AIzaSyD5ypJhhZP9DtKKHewucfpsIg3GJSdPjaU")
                    .setStorageBucket("x-parentalcontrol.firebasestorage.app")
                    .setGcmSenderId("131219772824")
                    .build()
                FirebaseApp.initializeApp(this, options)
                Log.i(TAG, "Firebase initialized for X-Admin")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed initializing Firebase for X-Admin: ${e.message}", e)
        }
    }
}
