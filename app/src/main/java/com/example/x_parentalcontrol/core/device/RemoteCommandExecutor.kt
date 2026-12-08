package com.example.x_parentalcontrol.core.device

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.telephony.SmsManager
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.worker.LogPruningWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class RemoteCommandExecutor(private val context: Context) {

    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var tts: TextToSpeech? = null
    private val inFlightCommandIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    companion object {
        private const val TAG = "RemoteCommandExecutor"
        private const val INDICATOR_CHANNEL_ID = "familyguard_active_sensor_channel"
        private const val CAMERA_INDICATOR_ID = 2001
        private const val MIC_INDICATOR_ID = 2002
        private const val MAX_FIRESTORE_BASE64_LEN = 900_000
    }

    fun executeCommand(familyId: String, command: RemoteCommand) {
        if (command.status != "PENDING" || command.commandId.isBlank()) return
        if (!inFlightCommandIds.add(command.commandId)) return

        Log.i(TAG, "Executing Remote Command '${command.action}' (ID: ${command.commandId})")

        scope.launch {
            var isSuccess = true
            var msg = "Executed successfully"
            val extraParams = mutableMapOf<String, String>()

            try {
                when (command.action.uppercase()) {
                    "RING_PHONE" -> {
                        val durationSecs = (command.params["seconds"]?.toLongOrNull() ?: 5L).coerceIn(1L, 60L)
                        ringPhoneLoudly(durationSecs)
                        msg = "Rung phone loudly for $durationSecs seconds"
                    }
                    "VIBRATE" -> {
                        val durationSecs = (command.params["seconds"]?.toLongOrNull() ?: 5L).coerceIn(1L, 60L)
                        vibratePhone(durationSecs)
                        msg = "Vibrated phone for $durationSecs seconds"
                    }
                    "GET_LOCATION" -> {
                        val location = fetchCurrentLocation()
                        if (location != null) {
                            val latStr = String.format(Locale.US, "%.6f", location.latitude)
                            val lngStr = String.format(Locale.US, "%.6f", location.longitude)
                            val accStr = location.accuracy.toInt().toString()
                            extraParams["latitude"] = latStr
                            extraParams["longitude"] = lngStr
                            extraParams["accuracyMeters"] = accStr
                            extraParams["provider"] = location.provider ?: "gps"
                            extraParams["locationTimestamp"] = location.time.toString()
                            extraParams["mapsUrl"] = "https://maps.google.com/?q=$latStr,$lngStr"
                            msg = "Location fetched ($latStr, $lngStr, ±${accStr}m via ${location.provider ?: "gps"})"
                        } else {
                            isSuccess = false
                            val hasFine = ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            msg = if (!hasFine && !hasCoarse) {
                                "Location permission is missing on child device. Enable Location Access in Child Dashboard."
                            } else {
                                "Could not obtain GPS/Network location fix. Ensure Location Services are turned ON."
                            }
                        }
                    }
                    "RECORD_AUDIO" -> {
                        val policy = firestoreRepo.getEffectivePolicyOnce(familyId)
                        val audioRecorder = RemoteAudioRecorder(context)
                        if (!policy.ambientAudioEnabled || policy.maxAmbientAudioSeconds <= 0) {
                            isSuccess = false
                            msg = "Ambient audio recording is not enabled for ${policy.planName} plan."
                        } else if (!audioRecorder.hasRecordPermission()) {
                            isSuccess = false
                            msg = "Microphone permission is missing on child device. Enable Microphone & Audio Monitor on Child Dashboard."
                        } else {
                            val requestedSecs = command.params["seconds"]?.toLongOrNull()
                                ?: command.params["minutes"]?.toLongOrNull()?.times(60L)
                                ?: policy.maxAmbientAudioSeconds.toLong()
                            val durationSecs = requestedSecs.coerceIn(5L, policy.maxAmbientAudioSeconds.toLong())

                            showSensorIndicatorNotification(
                                notificationId = MIC_INDICATOR_ID,
                                title = "Microphone Safety Check Active",
                                text = "Parent requested a ${durationSecs}s ambient audio check (${policy.planName} limit)."
                            )

                            val capturedAudio = try {
                                val completer = CompletableFuture<String?>()
                                audioRecorder.recordAudioForDuration(durationSecs) { base64Audio ->
                                    completer.complete(base64Audio)
                                }
                                completer.get(durationSecs + 6L, TimeUnit.SECONDS)
                            } catch (e: Exception) {
                                null
                            } finally {
                                clearSensorIndicatorNotification(MIC_INDICATOR_ID)
                            }

                            if (!capturedAudio.isNullOrBlank()) {
                                if (capturedAudio.length > MAX_FIRESTORE_BASE64_LEN) {
                                    isSuccess = false
                                    msg = "Recorded audio exceeds cloud document size cap (${capturedAudio.length} chars). Try a shorter duration."
                                } else {
                                    extraParams["capturedAudioBase64"] = capturedAudio
                                    extraParams["durationSeconds"] = durationSecs.toString()
                                    msg = "Recorded ${durationSecs}s ambient audio (max ${policy.maxAmbientAudioSeconds}s on ${policy.planName})"
                                }
                            } else {
                                isSuccess = false
                                msg = "Failed recording audio or microphone access blocked in background"
                            }
                        }
                    }
                    "SHOW_POPUP" -> {
                        val title = command.params["title"] ?: "Parent Notice"
                        val message = command.params["message"] ?: ""
                        val useVoice = command.params["voice"] == "true" || command.params["useVoice"] == "true"
                        showParentPopUp(title, message, useVoice)
                        msg = "Displayed parent message: '$message'"
                    }
                    "SEND_SMS" -> {
                        val targetNum = command.params["number"] ?: ""
                        val messageText = command.params["message"] ?: ""
                        if (targetNum.isNotBlank() && messageText.isNotBlank()) {
                            sendSmsRemotely(targetNum, messageText)
                            msg = "Sent SMS to $targetNum"
                        } else {
                            isSuccess = false
                            msg = "Missing phone number or message text"
                        }
                    }
                    "HIDE_ICON" -> {
                        toggleAppIcon(hide = true)
                        msg = "App launcher icon hidden"
                    }
                    "SHOW_ICON" -> {
                        toggleAppIcon(hide = false)
                        msg = "App launcher icon visible"
                    }
                    "SYNC_CONTACTS" -> {
                        val contactRepo = ContactRepository(context)
                        val contacts = contactRepo.fetchDeviceContacts(200)
                        if (contacts.isNotEmpty()) {
                            firestoreRepo.uploadContacts(familyId, command.deviceId, contacts)
                            msg = "Synced ${contacts.size} contacts"
                        } else {
                            isSuccess = false
                            msg = "No contacts found or Contacts permission missing"
                        }
                    }
                    "TAKE_PICTURE" -> {
                        val useFront = command.params["facing"]?.equals("FRONT", ignoreCase = true) == true
                        val useFlash = command.params["flash"] == "true"

                        showSensorIndicatorNotification(
                            notificationId = CAMERA_INDICATOR_ID,
                            title = "Remote Camera Check Active",
                            text = "Parent requested a ${if (useFront) "front" else "rear"} safety photo."
                        )

                        val capturedBase64 = try {
                            val cameraManager = RemoteCameraManager(context)
                            val completer = CompletableFuture<String?>()
                            cameraManager.capturePhotoInBackground(useFront, useFlash) { base64 ->
                                completer.complete(base64)
                            }
                            completer.get(12, TimeUnit.SECONDS)
                        } catch (e: Exception) {
                            null
                        } finally {
                            clearSensorIndicatorNotification(CAMERA_INDICATOR_ID)
                        }

                        if (!capturedBase64.isNullOrBlank()) {
                            val photoLog = PhotoLogItem(
                                photoId = UUID.randomUUID().toString(),
                                deviceId = command.deviceId,
                                photoBase64 = capturedBase64,
                                fileName = "RemoteCamera_${System.currentTimeMillis()}.jpg",
                                sizeBytes = (capturedBase64.length * 3L / 4L),
                                source = if (useFront) "FRONT_CAMERA" else "REAR_CAMERA",
                                timestamp = System.currentTimeMillis()
                            )
                            val uploadRes = firestoreRepo.uploadPhotoLog(familyId, photoLog)
                            if (uploadRes.isSuccess) {
                                extraParams["capturedPhotoBase64"] = capturedBase64
                                msg = "Captured & uploaded safety photo (${if (useFront) "Front" else "Rear"}, Flash: ${if (useFlash) "ON" else "OFF"})"
                            } else {
                                isSuccess = false
                                msg = "Photo captured but failed gallery upload: ${uploadRes.exceptionOrNull()?.message ?: "unknown error"}"
                            }
                        } else {
                            isSuccess = false
                            msg = "Failed taking camera photo or camera permission missing"
                        }
                    }
                    "SET_PRUNE_INTERVAL" -> {
                        val policy = firestoreRepo.getEffectivePolicyOnce(familyId)
                        val requested = command.params["intervalMinutes"]?.toIntOrNull()
                            ?: policy.defaultSyncIntervalMinutes
                        val applied = SubscriptionConfig.sanitizeSyncInterval(requested, policy)
                        PreferencesManager(context).setPruneIntervalMinutes(applied)
                        LogPruningWorker.schedule(context, applied, replaceExisting = true)
                        msg = "Sync/prune interval set to ${LogPruningWorker.formatIntervalLabel(applied)} (${policy.planName} plan)"
                    }
                    else -> {
                        isSuccess = false
                        msg = "Unsupported command action: ${command.action}"
                    }
                }
            } catch (e: Exception) {
                isSuccess = false
                msg = "Execution failed: ${e.message}"
                Log.e(TAG, "Error executing command '${command.action}': ${e.message}")
            } finally {
                try {
                    val finalStatus = if (isSuccess) "EXECUTED" else "FAILED"
                    val res = firestoreRepo.updateCommandStatus(
                        familyId = familyId,
                        deviceId = command.deviceId,
                        commandId = command.commandId,
                        status = finalStatus,
                        resultMessage = msg.take(980),
                        extraParams = extraParams
                    )
                    if (res.isFailure) {
                        Log.e(TAG, "Failed updating status for command ${command.commandId}: ${res.exceptionOrNull()?.message}")
                    }
                } finally {
                    inFlightCommandIds.remove(command.commandId)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation(): Location? {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            return null
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val locationEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
        if (!locationEnabled) return null

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.allProviders.contains(LocationManager.FUSED_PROVIDER)) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (hasFine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            for (provider in providers) {
                try {
                    val future = CompletableFuture<Location?>()
                    val signal = CancellationSignal()
                    lm.getCurrentLocation(
                        provider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        future.complete(loc)
                    }
                    val fresh = try {
                        future.get(7, TimeUnit.SECONDS)
                    } catch (_: Exception) {
                        signal.cancel()
                        null
                    }
                    if (fresh != null) return fresh
                } catch (e: Exception) {
                    Log.w(TAG, "getCurrentLocation($provider) failed: ${e.message}")
                }
            }
        }

        // Fallback to freshest last-known location across providers
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).mapNotNull { provider ->
            try {
                lm.getLastKnownLocation(provider)
            } catch (_: Exception) {
                null
            }
        }
        return candidates.maxByOrNull { it.time }
    }

    private fun showSensorIndicatorNotification(
        notificationId: Int,
        title: String,
        text: String
    ) {
        try {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                return
            }
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    INDICATOR_CHANNEL_ID,
                    "Safety Sensor Activity",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Indicator when parent triggers remote camera or ambient audio check"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
            val notification = NotificationCompat.Builder(context, INDICATOR_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setSilent(true)
                .setOngoing(true)
                .build()
            manager.notify(notificationId, notification)
        } catch (e: Exception) {
            Log.w(TAG, "Could not show sensor indicator notification: ${e.message}")
        }
    }

    private fun clearSensorIndicatorNotification(notificationId: Int) {
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.cancel(notificationId)
        } catch (_: Exception) {
        }
    }

    private fun ringPhoneLoudly(seconds: Long) {
        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringtone = RingtoneManager.getRingtone(context, alarmUri)
            ringtone?.play()

            scope.launch {
                delay(seconds * 1000L)
                ringtone?.stop()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Ring phone error: ${e.message}")
        }
    }

    private fun vibratePhone(seconds: Long) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (vibrator.hasVibrator()) {
                val pattern = longArrayOf(0, 400, 200, 400, 200, 400, 200, 400, 200, 400)
                val repeatIndex = if (seconds > 1) 0 else -1

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attributes = VibrationAttributes.createForUsage(
                        VibrationAttributes.USAGE_ALARM
                    )
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(pattern, repeatIndex),
                        attributes
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val attributes = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(pattern, repeatIndex),
                        attributes
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, repeatIndex)
                }

                scope.launch {
                    delay(seconds * 1000L)
                    vibrator.cancel()
                }
                Log.i(TAG, "Triggered physical ALARM-level vibration for $seconds seconds.")
            } else {
                Log.w(TAG, "Hardware vibrator not present on this device.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Vibrate error: ${e.message}", e)
        }
    }

    private fun showParentPopUp(title: String, message: String, useVoice: Boolean) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, "📢 $title: $message", Toast.LENGTH_LONG).show()
        }

        if (useVoice) {
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {}
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "ParentVoiceNotice")
                }
            }
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
    }

    private fun sendSmsRemotely(number: String, message: String) {
        val cleanNumber = number.trim().replace(" ", "").replace("-", "")
        if (cleanNumber.isBlank() || message.isBlank()) {
            throw IllegalArgumentException("Target phone number or message text is empty")
        }

        if (ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("SEND_SMS permission not granted on child device. Please tap 'Enable' next to SMS Messages Monitor on the Child Dashboard.")
        }

        try {
            val smsManager = try {
                val subId = SmsManager.getDefaultSmsSubscriptionId()
                if (subId >= 0) {
                    SmsManager.getSmsManagerForSubscriptionId(subId)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java) ?: SmsManager.getDefault()
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
            } catch (e: Exception) {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            if (message.length > 160) {
                val parts = smsManager.divideMessage(message)
                smsManager.sendMultipartTextMessage(cleanNumber, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(cleanNumber, null, message, null, null)
            }
            Log.i(TAG, "Successfully sent remote SMS to $cleanNumber: $message")
        } catch (e: Exception) {
            Log.e(TAG, "Send SMS error: ${e.message}", e)
            throw e
        }
    }

    fun toggleAppIcon(hide: Boolean) {
        try {
            val launcherComponent = ComponentName(context, "${context.packageName}.LauncherAlias")
            val settingsComponent = ComponentName(context, "${context.packageName}.SettingsAlias")

            val pm = context.packageManager

            if (hide) {
                // Completely hide app icon from App Drawer
                pm.setComponentEnabledSetting(
                    launcherComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    settingsComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            } else {
                // Restore X-Parental Control app icon in App Drawer
                pm.setComponentEnabledSetting(
                    launcherComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    settingsComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
            Log.i(TAG, "Toggled App Drawer Stealth Mode: hide=$hide")
        } catch (e: Exception) {
            Log.e(TAG, "Toggle app icon error: ${e.message}")
        }
    }
}
