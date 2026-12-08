package com.example.x_parentalcontrol.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import com.example.x_parentalcontrol.MainActivity
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.ContactRepository
import com.example.x_parentalcontrol.core.device.DeviceOwnerManager
import com.example.x_parentalcontrol.core.device.PhotoRepository
import com.example.x_parentalcontrol.core.device.UsageStatsRepository
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.worker.ScreenTimeEnforcerWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppLockService : Service() {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var policySyncJob: Job? = null
    private var currentBlockedPackages: Set<String> = emptySet()
    private var photoRepo: PhotoRepository? = null
    private var contactRepo: ContactRepository? = null
    private var commandExecutor: com.example.x_parentalcontrol.core.device.RemoteCommandExecutor? = null
    private var dynamicPhoneStateReceiver: BroadcastReceiver? = null

    companion object {
        private const val TAG = "AppLockService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "familyguard_applock_channel"

        @Volatile
        var activeInstance: AppLockService? = null
            private set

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

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, AppLockService::class.java))
            } catch (e: Exception) {
                Log.w(TAG, "Failed stopping AppLockService: ${e.message}")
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
        activeInstance = this
        Log.i(TAG, "AppLockService created")
        createNotificationChannel()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    createNotification(),
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, createNotification())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling startForeground: ${e.message}")
        }
        registerDynamicPhoneStateReceiver()
        startPolicyListener()
    }

    private fun registerDynamicPhoneStateReceiver() {
        if (dynamicPhoneStateReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
                val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
                @Suppress("DEPRECATION")
                val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                when (state) {
                    TelephonyManager.EXTRA_STATE_RINGING -> CallRecordingManager.onCallRinging(number)
                    TelephonyManager.EXTRA_STATE_OFFHOOK -> CallRecordingManager.onCallConnected(applicationContext, number)
                    TelephonyManager.EXTRA_STATE_IDLE -> CallRecordingManager.onCallEnded(applicationContext)
                }
            }
        }
        try {
            ContextCompat.registerReceiver(
                this,
                receiver,
                IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED),
                ContextCompat.RECEIVER_EXPORTED
            )
            dynamicPhoneStateReceiver = receiver
            Log.i(TAG, "Registered dynamic PHONE_STATE receiver in AppLockService")
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register dynamic PHONE_STATE receiver: ${e.message}")
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "AppLockService start command received")
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    createNotification(),
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, createNotification())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling startForeground in onStartCommand: ${e.message}")
        }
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
            CallRecordingManager.syncRecentOemRecordings(applicationContext)

            // Register real-time MediaStore ContentObserver for immediate photo uploads on Camera click
            photoRepo?.registerMediaObserver {
                scope.launch(Dispatchers.IO) {
                    try {
                        val role = prefsManager.roleFlow.first()
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        if (role == "CHILD" && familyId.isNotBlank() && deviceId.isNotBlank()) {
                            authRepo.ensureChildAnonymousAuth()
                            val latestPhotos = (photoRepo?.fetchLatestPhotos(5) ?: emptyList()).sortedBy { it.timestamp }
                            var uploaded = 0
                            for (photo in latestPhotos) {
                                if (com.example.x_parentalcontrol.core.device.ChildSyncCache.tryClaimPhotoForUpload(applicationContext, photo.photoId)) {
                                    val fullPhoto = photo.copy(deviceId = deviceId)
                                    val res = firestoreRepo.uploadPhotoLog(familyId, fullPhoto)
                                    if (res.isFailure) {
                                        com.example.x_parentalcontrol.core.device.ChildSyncCache.releasePhotoClaim(applicationContext, photo.photoId)
                                    } else {
                                        com.example.x_parentalcontrol.core.device.ChildSyncCache.markPhotoUploaded(applicationContext, photo.photoId)
                                        uploaded++
                                    }
                                }
                            }
                            if (uploaded > 0) {
                                Log.i(TAG, "Uploaded $uploaded newly captured photo(s) to Firestore.")
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed syncing newly captured photo: ${e.message}")
                    }
                }
            }

            // Register debounced Contacts ContentObserver (diff-only sync to avoid 200-write storms)
            contactRepo?.registerContactObserver {
                scope.launch(Dispatchers.IO) {
                    try {
                        val role = prefsManager.roleFlow.first()
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        if (role == "CHILD" && familyId.isNotBlank() && deviceId.isNotBlank()) {
                            val contacts = contactRepo?.fetchDeviceContacts(200) ?: emptyList()
                            val changed = com.example.x_parentalcontrol.core.device.ChildSyncCache
                                .filterChangedContacts(applicationContext, contacts)
                            if (changed.isNotEmpty()) {
                                authRepo.ensureChildAnonymousAuth()
                                val res = firestoreRepo.uploadContacts(familyId, deviceId, changed)
                                if (res.isSuccess) {
                                    com.example.x_parentalcontrol.core.device.ChildSyncCache
                                        .markContactsSynced(applicationContext, changed)
                                    Log.i(TAG, "Synced ${changed.size} changed contact(s) to Firestore (out of ${contacts.size}).")
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed syncing updated contacts: ${e.message}")
                    }
                }
            }

            // Stop service automatically if device switches to PARENT role
            launch {
                prefsManager.roleFlow.collect { role ->
                    if (role == "PARENT") {
                        Log.i(TAG, "Device role is PARENT; stopping child AppLockService.")
                        stopSelf()
                    }
                }
            }

            // Real-Time Remote Command Execution Listener
            launch {
                val executor = com.example.x_parentalcontrol.core.device.RemoteCommandExecutor(applicationContext)
                commandExecutor = executor
                combine(
                    prefsManager.roleFlow,
                    prefsManager.familyIdFlow,
                    prefsManager.deviceIdFlow
                ) { role, fId, dId ->
                    Triple(role, fId, dId)
                }.collectLatest { (role, fId, dId) ->
                    if (role == "CHILD" && fId.isNotBlank() && dId.isNotBlank()) {
                        try {
                            authRepo.ensureChildAnonymousAuth()
                            firestoreRepo.getRemoteCommandsFlow(fId, dId).collect { commands ->
                                val pendingCommands = commands.filter { it.status == "PENDING" }
                                for (cmd in pendingCommands) {
                                    executor.executeCommand(fId, cmd)
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Error listening to Remote Commands: ${e.message}")
                        }
                    }
                }
            }

            // Detect child device unlinking/revocation by parent and clean up local state
            launch {
                combine(
                    prefsManager.roleFlow,
                    prefsManager.familyIdFlow,
                    prefsManager.deviceIdFlow
                ) { role, fId, dId ->
                    Triple(role, fId, dId)
                }.collectLatest { (role, fId, dId) ->
                    if (role == "CHILD" && fId.isNotBlank() && dId.isNotBlank()) {
                        try {
                            val authRes = authRepo.ensureChildAnonymousAuth()
                            val currentUser = authRes.getOrNull()
                            if (currentUser != null && currentUser.isAnonymous) {
                                firestoreRepo.observeChildDeviceExistsFlow(fId, dId).collect { exists ->
                                    if (!exists) {
                                        Log.w(TAG, "Child device $dId unlinked from family $fId; clearing pairing and unsuspending.")
                                        if (deviceOwnerManager.isDeviceOwner()) {
                                            val toUnsuspend = (prefsManager.lastSuspendedPackagesFlow.first() + prefsManager.blockedPackagesFlow.first()).toList()
                                            if (toUnsuspend.isNotEmpty()) {
                                                deviceOwnerManager.unsuspendApplications(toUnsuspend)
                                            }
                                        }
                                        currentBlockedPackages = emptySet()
                                        prefsManager.clearChildPairing()
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Error observing child device validity: ${e.message}")
                        }
                    }
                }
            }

            // Listen to local cached DataStore blocked packages
            launch {
                prefsManager.blockedPackagesFlow.collect { localBlocked ->
                    currentBlockedPackages = localBlocked
                    val actualApps = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                        .actualBlockedApps(localBlocked.toList())
                    Log.i(TAG, "Updated blocked packages from local prefs: $localBlocked")
                    if (deviceOwnerManager.isDeviceOwner() && actualApps.isNotEmpty()) {
                        deviceOwnerManager.suspendApplications(actualApps)
                    }
                }
            }

            // Live Battery & Device Status Sync Loop (15-min Spark-friendly heartbeat; immediate only on permission change or >=5% battery delta)
            launch {
                var lastBattery = -1
                var lastDeviceOwner: Boolean? = null
                var lastUsageAccess: Boolean? = null
                var lastNotifAccess: Boolean? = null
                var lastLocationAccess: Boolean? = null
                var lastSyncMs = 0L

                while (isActive) {
                    try {
                        val role = prefsManager.roleFlow.first()
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        val deviceName = prefsManager.deviceNameFlow.first()

                        if (role == "CHILD" && familyId.isNotBlank() && deviceId.isNotBlank()) {
                            val batteryPct = getBatteryPercentage(applicationContext)
                            val isOwner = deviceOwnerManager.isDeviceOwner()
                            val hasUsage = usageStatsRepo.hasUsageAccess()
                            val hasNotif = FamilyGuardNotificationService.isNotificationListenerEnabled(applicationContext)
                            val hasLocation = androidx.core.content.ContextCompat.checkSelfPermission(
                                applicationContext,
                                android.Manifest.permission.ACCESS_FINE_LOCATION
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                                androidx.core.content.ContextCompat.checkSelfPermission(
                                    applicationContext,
                                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                            val revoked = mutableListOf<String>()
                            if (lastUsageAccess == true && !hasUsage) revoked.add("Usage Access")
                            if (lastNotifAccess == true && !hasNotif) revoked.add("Notification Access")
                            if (lastLocationAccess == true && !hasLocation) revoked.add("Location Access")

                            val now = System.currentTimeMillis()
                            val batteryChangedSignificantly = lastBattery < 0 || kotlin.math.abs(batteryPct - lastBattery) >= 5
                            val stateChanged = batteryChangedSignificantly ||
                                isOwner != lastDeviceOwner ||
                                hasUsage != lastUsageAccess ||
                                hasNotif != lastNotifAccess ||
                                hasLocation != lastLocationAccess

                            val shouldSync = com.example.x_parentalcontrol.core.device.ChildSyncCache.shouldSyncDeviceStatus(
                                context = applicationContext,
                                batteryPct = batteryPct,
                                isOwner = isOwner,
                                hasUsage = hasUsage,
                                hasNotif = hasNotif,
                                hasLocation = hasLocation,
                                minIntervalMs = 900_000L
                            )

                            if (stateChanged || shouldSync || (now - lastSyncMs) >= 900_000L) {
                                authRepo.ensureChildAnonymousAuth()
                                val updatedDevice = ChildDevice(
                                    deviceId = deviceId,
                                    familyId = familyId,
                                    deviceName = deviceName,
                                    model = Build.MODEL,
                                    androidVersion = Build.VERSION.RELEASE,
                                    isOnline = true,
                                    isEnrolled = true,
                                    isDeviceOwner = isOwner,
                                    hasUsageAccess = hasUsage,
                                    hasNotificationAccess = hasNotif,
                                    hasLocationAccess = hasLocation,
                                    batteryLevel = batteryPct,
                                    lastSyncTimestamp = now
                                )
                                firestoreRepo.updateChildDeviceStatus(updatedDevice)
                                com.example.x_parentalcontrol.core.device.ChildSyncCache.recordDeviceStatusSynced(
                                    context = applicationContext,
                                    batteryPct = batteryPct,
                                    isOwner = isOwner,
                                    hasUsage = hasUsage,
                                    hasNotif = hasNotif,
                                    hasLocation = hasLocation
                                )
                                if (revoked.isNotEmpty()) {
                                    firestoreRepo.recordEnforcementEvent(
                                        familyId,
                                        com.example.x_parentalcontrol.core.model.EnforcementEvent(
                                            deviceId = deviceId,
                                            timestamp = now,
                                            action = "PERMISSION_REVOKED",
                                            success = false,
                                            message = "Revoked on child phone: ${revoked.joinToString(", ")}"
                                        )
                                    )
                                }
                                lastBattery = batteryPct
                                lastDeviceOwner = isOwner
                                lastUsageAccess = hasUsage
                                lastNotifAccess = hasNotif
                                lastLocationAccess = hasLocation
                                lastSyncMs = now
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Error syncing live battery status: ${e.message}")
                    }
                    delay(60_000L)
                }
            }

            // Listen to Firestore device policy stream
            launch {
                combine(
                    prefsManager.roleFlow,
                    prefsManager.familyIdFlow,
                    prefsManager.deviceIdFlow
                ) { role, fId, dId ->
                    Triple(role, fId, dId)
                }.collectLatest { (role, fId, dId) ->
                    if (role == "CHILD" && fId.isNotBlank() && dId.isNotBlank()) {
                        try {
                            authRepo.ensureChildAnonymousAuth()
                            var lastPolicyVersion: Long? = null
                            firestoreRepo.getDevicePolicyFlow(fId, dId).collect { policy ->
                                val resolvedPolicy = policy ?: com.example.x_parentalcontrol.core.model.DevicePolicy(deviceId = dId)
                                val blocked = resolvedPolicy.blockedPackages.toSet()
                                currentBlockedPackages = blocked
                                prefsManager.updateCachedPolicy(resolvedPolicy)
                                Log.i(TAG, "Updated full cached policy from Firestore (v${resolvedPolicy.version}): $blocked")

                                val currentVersion = policy?.version
                                if (deviceOwnerManager.isDeviceOwner() && currentVersion != lastPolicyVersion) {
                                    lastPolicyVersion = currentVersion
                                    ScreenTimeEnforcerWorker.runNow(applicationContext)
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Error listening to Firestore policy: ${e.message}")
                        }
                    }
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
        if (activeInstance === this) {
            activeInstance = null
        }
        dynamicPhoneStateReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {}
        }
        dynamicPhoneStateReceiver = null
        super.onDestroy()
        photoRepo?.unregisterMediaObserver()
        contactRepo?.unregisterContactObserver()
        commandExecutor?.shutdown()
        commandExecutor = null
        policySyncJob?.cancel()
        Log.w(TAG, "AppLockService destroyed")
    }
}
