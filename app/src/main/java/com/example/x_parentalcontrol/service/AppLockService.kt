package com.example.x_parentalcontrol.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.x_parentalcontrol.MainActivity
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.ContactRepository
import com.example.x_parentalcontrol.core.device.DeviceOwnerManager
import com.example.x_parentalcontrol.core.device.PhotoRepository
import com.example.x_parentalcontrol.core.device.UsageStatsRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.ChildDevice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppLockService : Service() {

    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var policySyncJob: Job? = null
    private var currentBlockedPackages: Set<String> = emptySet()
    private var photoRepo: PhotoRepository? = null
    private var contactRepo: ContactRepository? = null

    companion object {
        private const val TAG = "AppLockService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "familyguard_applock_channel"

        fun start(context: Context) {
            try {
                val intent = Intent(context, AppLockService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed starting AppLockService: ${e.message}")
            }
        }

        fun getBatteryPercentage(context: Context): Int {
            return try {
                val batteryStatus: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (level >= 0 && scale > 0) {
                    (level * 100 / scale.toFloat()).toInt()
                } else {
                    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
                    val cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    if (cap in 1..100) cap else 80
                }
            } catch (e: Exception) {
                80
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "AppLockService created")
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        startPolicyListener()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "AppLockService start command received")
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        Log.w(TAG, "Task removed; auto-restarting AppLockService watchdog")
        try {
            val restartIntent = Intent(applicationContext, AppLockService::class.java)
            val pendingIntent = PendingIntent.getService(
                applicationContext, 1, restartIntent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            alarmManager.set(
                android.app.AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + 1000,
                pendingIntent
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed auto-restarting AppLockService: ${e.message}")
        }
    }

    private fun startPolicyListener() {
        policySyncJob?.cancel()
        policySyncJob = scope.launch {
            val prefsManager = PreferencesManager(applicationContext)
            val deviceOwnerManager = DeviceOwnerManager(applicationContext)
            val usageStatsRepo = UsageStatsRepository(applicationContext)
            photoRepo = PhotoRepository(applicationContext)
            contactRepo = ContactRepository(applicationContext)

            // Register real-time MediaStore ContentObserver for immediate photo uploads on Camera click
            photoRepo?.registerMediaObserver {
                scope.launch(Dispatchers.IO) {
                    try {
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        if (familyId.isNotBlank() && deviceId.isNotBlank()) {
                            val latestPhotos = photoRepo?.fetchLatestPhotos(5) ?: emptyList()
                            for (photo in latestPhotos) {
                                val fullPhoto = photo.copy(deviceId = deviceId)
                                firestoreRepo.uploadPhotoLog(familyId, fullPhoto)
                            }
                            Log.i(TAG, "Uploaded ${latestPhotos.size} newly captured photos to Firestore.")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed syncing newly captured photo: ${e.message}")
                    }
                }
            }

            // Register real-time Contacts ContentObserver for immediate contact sync when saved!
            contactRepo?.registerContactObserver {
                scope.launch(Dispatchers.IO) {
                    try {
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        if (familyId.isNotBlank() && deviceId.isNotBlank()) {
                            val contacts = contactRepo?.fetchDeviceContacts(200) ?: emptyList()
                            if (contacts.isNotEmpty()) {
                                firestoreRepo.uploadContacts(familyId, deviceId, contacts)
                                Log.i(TAG, "Synced ${contacts.size} contacts to Firestore on contact change.")
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed syncing updated contacts: ${e.message}")
                    }
                }
            }

            // Real-Time Remote Command Execution Listener
            launch {
                val commandExecutor = com.example.x_parentalcontrol.core.device.RemoteCommandExecutor(applicationContext)
                kotlinx.coroutines.flow.combine(prefsManager.familyIdFlow, prefsManager.deviceIdFlow) { fId, dId ->
                    fId to dId
                }.collect { (fId, dId) ->
                    if (fId.isNotBlank() && dId.isNotBlank()) {
                        try {
                            firestoreRepo.getRemoteCommandsFlow(fId, dId).collect { commands ->
                                val pendingCommands = commands.filter { it.status == "PENDING" }
                                for (cmd in pendingCommands) {
                                    commandExecutor.executeCommand(fId, cmd)
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Error listening to Remote Commands: ${e.message}")
                        }
                    }
                }
            }

            // Listen to local cached DataStore blocked packages
            launch {
                prefsManager.blockedPackagesFlow.collect { localBlocked ->
                    if (localBlocked.isNotEmpty()) {
                        currentBlockedPackages = localBlocked
                        Log.i(TAG, "Updated blocked packages from local prefs: $localBlocked")
                        if (deviceOwnerManager.isDeviceOwner()) {
                            deviceOwnerManager.suspendApplications(localBlocked.toList())
                        }
                    }
                }
            }

            // Live Battery & Device Status Sync Loop (Syncs real-time battery level every 20 seconds)
            launch {
                while (isActive) {
                    try {
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        val deviceName = prefsManager.deviceNameFlow.first()

                        if (familyId.isNotBlank() && deviceId.isNotBlank()) {
                            val batteryPct = getBatteryPercentage(applicationContext)
                            val updatedDevice = ChildDevice(
                                deviceId = deviceId,
                                familyId = familyId,
                                deviceName = deviceName,
                                model = Build.MODEL,
                                androidVersion = Build.VERSION.RELEASE,
                                isOnline = true,
                                isEnrolled = true,
                                isDeviceOwner = deviceOwnerManager.isDeviceOwner(),
                                hasUsageAccess = usageStatsRepo.hasUsageAccess(),
                                batteryLevel = batteryPct,
                                lastSyncTimestamp = System.currentTimeMillis()
                            )
                            firestoreRepo.updateChildDeviceStatus(updatedDevice)
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Error syncing live battery status: ${e.message}")
                    }
                    delay(20000)
                }
            }

            // Listen to Firestore device policy stream
            launch {
                while (isActive) {
                    try {
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()

                        if (familyId.isNotBlank() && deviceId.isNotBlank()) {
                            firestoreRepo.getDevicePolicyFlow(familyId, deviceId).collect { policy ->
                                val blocked = policy?.blockedPackages?.toSet() ?: emptySet()
                                currentBlockedPackages = blocked
                                prefsManager.updateBlockedPackages(blocked)
                                Log.i(TAG, "Updated blocked packages from Firestore policy: $blocked")

                                if (deviceOwnerManager.isDeviceOwner() && blocked.isNotEmpty()) {
                                    deviceOwnerManager.suspendApplications(blocked.toList())
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Error listening to Firestore policy: ${e.message}")
                    }
                    delay(3000)
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "FamilyGuard Safety Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps parental controls and device safety active in background"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): android.app.Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("X-Parental Control Active Protection")
            .setContentText("Parental controls and application limits active")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        photoRepo?.unregisterMediaObserver()
        contactRepo?.unregisterContactObserver()
        policySyncJob?.cancel()
        Log.w(TAG, "AppLockService destroyed")
    }
}
