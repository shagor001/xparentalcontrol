package com.example.x_parentalcontrol.core.device

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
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
import com.example.x_parentalcontrol.MainActivity
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.RemoteCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class RemoteCommandExecutor(private val context: Context) {

    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var tts: TextToSpeech? = null

    companion object {
        private const val TAG = "RemoteCommandExecutor"
    }

    fun executeCommand(familyId: String, command: RemoteCommand) {
        if (command.status != "PENDING" || command.commandId.isBlank()) return

        Log.i(TAG, "Executing Remote Command '${command.action}' (ID: ${command.commandId})")

        scope.launch {
            var isSuccess = true
            var msg = "Executed successfully"
            val extraParams = mutableMapOf<String, String>()

            try {
                when (command.action.uppercase()) {
                    "RING_PHONE" -> {
                        val durationSecs = command.params["seconds"]?.toLongOrNull() ?: 5L
                        ringPhoneLoudly(durationSecs)
                        msg = "Rung phone loudly for $durationSecs seconds"
                    }
                    "VIBRATE" -> {
                        val durationSecs = command.params["seconds"]?.toLongOrNull() ?: 5L
                        vibratePhone(durationSecs)
                        msg = "Vibrated phone for $durationSecs seconds"
                    }
                    "RECORD_AUDIO" -> {
                        val durationMins = command.params["minutes"]?.toLongOrNull() ?: 1L
                        val durationSecs = (durationMins * 60L).coerceAtMost(30L)
                        val audioRecorder = RemoteAudioRecorder(context)

                        val completer = java.util.concurrent.CompletableFuture<String?>()
                        audioRecorder.recordAudioForDuration(durationSecs) { base64Audio ->
                            completer.complete(base64Audio)
                        }

                        val capturedAudio = try {
                            completer.get(durationSecs + 5L, java.util.concurrent.TimeUnit.SECONDS)
                        } catch (e: Exception) {
                            null
                        }

                        if (!capturedAudio.isNullOrBlank()) {
                            extraParams["capturedAudioBase64"] = capturedAudio
                            msg = "Recorded $durationSecs seconds ambient room audio"
                        } else {
                            isSuccess = false
                            msg = "Failed recording audio or microphone permission missing"
                        }
                    }
                    "SHOW_POPUP" -> {
                        val title = command.params["title"] ?: "Parent Notice"
                        val message = command.params["message"] ?: ""
                        val useVoice = command.params["voice"] == "true"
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
                            msg = "No contacts found or permission missing"
                        }
                    }
                    "TAKE_PICTURE" -> {
                        val useFront = command.params["facing"]?.equals("FRONT", ignoreCase = true) == true
                        val useFlash = command.params["flash"] == "true"

                        val cameraManager = RemoteCameraManager(context)
                        val completer = java.util.concurrent.CompletableFuture<String?>()

                        cameraManager.capturePhotoInBackground(useFront, useFlash) { capturedBase64 ->
                            completer.complete(capturedBase64)
                        }

                        val capturedBase64 = try {
                            completer.get(10, java.util.concurrent.TimeUnit.SECONDS)
                        } catch (e: Exception) {
                            null
                        }

                        if (!capturedBase64.isNullOrBlank()) {
                            val photoLog = com.example.x_parentalcontrol.core.model.PhotoLogItem(
                                photoId = java.util.UUID.randomUUID().toString(),
                                deviceId = command.deviceId,
                                photoBase64 = capturedBase64,
                                fileName = "RemoteCamera_${System.currentTimeMillis()}.jpg",
                                sizeBytes = (capturedBase64.length * 3L / 4L),
                                source = if (useFront) "FRONT_CAMERA" else "REAR_CAMERA",
                                timestamp = System.currentTimeMillis()
                            )
                            firestoreRepo.uploadPhotoLog(familyId, photoLog)
                            extraParams["capturedPhotoBase64"] = capturedBase64
                            msg = "Captured fresh photo (${if (useFront) "Front" else "Rear"}, Flash: ${if (useFlash) "ON" else "OFF"})"
                        } else {
                            isSuccess = false
                            msg = "Failed taking camera photo or camera permission missing"
                        }
                    }
                    else -> {
                        msg = "Executed action ${command.action}"
                    }
                }
            } catch (e: Exception) {
                isSuccess = false
                msg = "Execution failed: ${e.message}"
                Log.e(TAG, "Error executing command '${command.action}': ${e.message}")
            }

            val finalStatus = if (isSuccess) "EXECUTED" else "FAILED"
            firestoreRepo.updateCommandStatus(familyId, command.deviceId, command.commandId, finalStatus, msg, extraParams)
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
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "ParentVoiceNotice")
                }
            }
        }
    }

    private fun sendSmsRemotely(number: String, message: String) {
        val cleanNumber = number.trim().replace(" ", "").replace("-", "")
        if (cleanNumber.isBlank() || message.isBlank()) {
            throw IllegalArgumentException("Target phone number or message text is empty")
        }

        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.SEND_SMS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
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
                // Enable SettingsAlias (App becomes "Settings" ⚙️ in App Drawer and System App Info page!)
                pm.setComponentEnabledSetting(
                    settingsComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
                pm.setComponentEnabledSetting(
                    launcherComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            } else {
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
            Log.i(TAG, "Toggled Settings ⚙️ Camouflage Mode: hide=$hide")
        } catch (e: Exception) {
            Log.e(TAG, "Toggle app icon error: ${e.message}")
        }
    }
}
