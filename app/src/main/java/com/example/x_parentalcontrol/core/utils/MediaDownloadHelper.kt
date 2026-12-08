package com.example.x_parentalcontrol.core.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaDownloadHelper {
    private const val TAG = "MediaDownloadHelper"

    /**
     * Downloads and saves an image to the device's public Pictures/XParentalControl directory via MediaStore.
     */
    fun downloadImage(
        context: Context,
        base64Data: String,
        suggestedFileName: String = ""
    ): Result<Uri> {
        if (base64Data.isBlank()) {
            Toast.makeText(context, "No image data available to download", Toast.LENGTH_SHORT).show()
            return Result.failure(IllegalArgumentException("Base64 image data is empty"))
        }

        return try {
            val header = if (base64Data.contains(",")) base64Data.substringBefore(",") else ""
            val clean = if (base64Data.contains(",")) base64Data.substringAfter(",") else base64Data
            val bytes = Base64.decode(clean.trim(), Base64.DEFAULT)
            if (bytes == null || bytes.isEmpty()) {
                throw IllegalArgumentException("Failed to decode image bytes")
            }

            val isWebp = header.contains("image/webp", ignoreCase = true)
            val isPng = header.contains("image/png", ignoreCase = true)
            val defaultExt = when {
                isWebp -> ".webp"
                isPng -> ".png"
                else -> ".jpg"
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val rawName = suggestedFileName.ifBlank { "Photo_$timestamp$defaultExt" }
            val sanitized = sanitizeFileName(rawName)
            val baseName = sanitized
                .removeSuffix(".jpg").removeSuffix(".JPG")
                .removeSuffix(".jpeg").removeSuffix(".JPEG")
                .removeSuffix(".png").removeSuffix(".PNG")
                .removeSuffix(".webp").removeSuffix(".WEBP")
            val finalFileName = "$baseName$defaultExt"
            val mimeType = when {
                isWebp -> "image/webp"
                isPng -> "image/png"
                else -> "image/jpeg"
            }

            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, finalFileName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/XParentalControl")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("Could not create image entry in MediaStore")

            resolver.openOutputStream(uri)?.use { os ->
                os.write(bytes)
                os.flush()
            } ?: throw IllegalStateException("Could not write image to storage stream")

            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)

            Toast.makeText(context, "Photo saved to Pictures/XParentalControl", Toast.LENGTH_SHORT).show()
            Result.success(uri)
        } catch (e: Exception) {
            Log.e(TAG, "downloadImage error: ${e.message}", e)
            Toast.makeText(context, "Failed to save photo: ${e.message}", Toast.LENGTH_SHORT).show()
            Result.failure(e)
        }
    }

    /**
     * Downloads and saves an audio recording to the device's public Downloads/XParentalControl directory via MediaStore.
     */
    fun downloadAudio(
        context: Context,
        base64Data: String,
        suggestedFileName: String = ""
    ): Result<Uri> {
        if (base64Data.isBlank()) {
            Toast.makeText(context, "No audio recording available to download", Toast.LENGTH_SHORT).show()
            return Result.failure(IllegalArgumentException("Base64 audio data is empty"))
        }

        return try {
            val clean = if (base64Data.contains(",")) base64Data.substringAfter(",") else base64Data
            val bytes = Base64.decode(clean.trim(), Base64.DEFAULT)
            if (bytes == null || bytes.isEmpty()) {
                throw IllegalArgumentException("Failed to decode audio bytes")
            }

            val detected = detectAudioFormat(base64Data, bytes)
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val rawName = suggestedFileName.ifBlank { "Recording_$timestamp.${detected.first}" }
            val sanitized = sanitizeFileName(rawName)
            val baseName = sanitized.replace(
                Regex("\\.(m4a|mp3|aac|amr|3gp|3gpp|ogg|wav|opus|mp4)$", RegexOption.IGNORE_CASE),
                ""
            )
            val finalFileName = "$baseName.${detected.first}"
            val mimeType = detected.second

            val contentValues = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, finalFileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/XParentalControl")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("Could not create audio download entry in MediaStore")

            resolver.openOutputStream(uri)?.use { os ->
                os.write(bytes)
                os.flush()
            } ?: throw IllegalStateException("Could not write audio to storage stream")

            contentValues.clear()
            contentValues.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)

            Toast.makeText(context, "Recording saved to Downloads/XParentalControl", Toast.LENGTH_SHORT).show()
            Result.success(uri)
        } catch (e: Exception) {
            Log.e(TAG, "downloadAudio error: ${e.message}", e)
            Toast.makeText(context, "Failed to save audio: ${e.message}", Toast.LENGTH_SHORT).show()
            Result.failure(e)
        }
    }

    private fun detectAudioFormat(base64Data: String, bytes: ByteArray): Pair<String, String> {
        val header = if (base64Data.contains(",")) {
            base64Data.substringBefore(",").lowercase(Locale.US)
        } else {
            ""
        }
        when {
            header.contains("audio/mp3") || header.contains("audio/mpeg") -> return "mp3" to "audio/mpeg"
            header.contains("audio/aac") -> return "aac" to "audio/aac"
            header.contains("audio/amr") -> return "amr" to "audio/amr"
            header.contains("audio/3gpp") || header.contains("audio/3gp") -> return "3gp" to "audio/3gpp"
            header.contains("audio/ogg") || header.contains("audio/opus") -> return "ogg" to "audio/ogg"
            header.contains("audio/wav") -> return "wav" to "audio/wav"
            header.contains("audio/m4a") || header.contains("audio/mp4") -> return "m4a" to "audio/mp4"
        }

        if (bytes.size >= 12) {
            val prefixAscii = String(bytes.copyOfRange(0, minOf(bytes.size, 12)), Charsets.US_ASCII)
            when {
                prefixAscii.startsWith("ID3") -> return "mp3" to "audio/mpeg"
                prefixAscii.startsWith("#!AMR") -> return "amr" to "audio/amr"
                prefixAscii.startsWith("OggS") -> return "ogg" to "audio/ogg"
                prefixAscii.startsWith("RIFF") -> return "wav" to "audio/wav"
                prefixAscii.contains("ftyp3gp") -> return "3gp" to "audio/3gpp"
                prefixAscii.contains("ftyp") -> return "m4a" to "audio/mp4"
            }
        }
        if (bytes.size >= 2 && (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xE0) == 0xE0) {
            return "mp3" to "audio/mpeg"
        }
        return "m4a" to "audio/mp4"
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_").trim('_')
    }
}
