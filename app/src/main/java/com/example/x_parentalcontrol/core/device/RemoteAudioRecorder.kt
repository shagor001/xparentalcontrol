package com.example.x_parentalcontrol.core.device

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.util.Log
import java.io.File
import java.io.FileInputStream

class RemoteAudioRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    companion object {
        private const val TAG = "RemoteAudioRecorder"
    }

    fun hasRecordPermission(): Boolean {
        return androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun recordAudioForDuration(seconds: Long, onAudioReady: (String?) -> Unit) {
        if (!hasRecordPermission()) {
            Log.w(TAG, "RECORD_AUDIO permission missing!")
            onAudioReady(null)
            return
        }

        try {
            outputFile = File(context.cacheDir, "remote_audio_${System.currentTimeMillis()}.m4a")

            recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioEncodingBitRate(8_000)
                setAudioSamplingRate(8_000)
                setMaxFileSize(250_000L)
                setOutputFile(outputFile!!.absolutePath)
                prepare()
                start()
            }

            Log.i(TAG, "Recording ambient audio for $seconds seconds...")

            val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
            mainHandler.postDelayed({
                try {
                    recorder?.stop()
                    recorder?.release()
                    recorder = null

                    val base64 = encodeAudioFileToBase64(outputFile)
                    outputFile?.delete()
                    onAudioReady(base64)
                } catch (e: Exception) {
                    Log.e(TAG, "Error stopping audio recording: ${e.message}")
                    onAudioReady(null)
                }
            }, seconds * 1000L)

        } catch (e: Exception) {
            Log.e(TAG, "Failed starting MediaRecorder: ${e.message}")
            recorder?.release()
            recorder = null
            onAudioReady(null)
        }
    }

    private fun encodeAudioFileToBase64(file: File?): String? {
        if (file == null || !file.exists() || file.length() == 0L) return null
        return try {
            val bytes = FileInputStream(file).use { it.readBytes() }
            if (bytes.isEmpty()) return null
            "data:audio/m4a;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Error encoding audio file: ${e.message}")
            null
        }
    }
}
