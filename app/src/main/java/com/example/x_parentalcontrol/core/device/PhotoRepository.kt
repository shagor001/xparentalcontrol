package com.example.x_parentalcontrol.core.device

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import java.io.ByteArrayOutputStream

class PhotoRepository(private val context: Context) {

    private var contentObserver: ContentObserver? = null

    companion object {
        private const val TAG = "PhotoRepository"
    }

    fun hasPhotoPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_MEDIA_IMAGES
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
    }

    fun registerMediaObserver(onPhotoAdded: () -> Unit) {
        if (contentObserver != null || !hasPhotoPermission()) return

        try {
            contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    super.onChange(selfChange, uri)
                    Log.i(TAG, "MediaStore image content changed! URI: $uri")
                    onPhotoAdded()
                }
            }

            context.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                contentObserver!!
            )
            Log.i(TAG, "Registered MediaStore ContentObserver for real-time photo detection.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed registering MediaStore ContentObserver: ${e.message}")
        }
    }

    fun unregisterMediaObserver() {
        contentObserver?.let {
            try {
                context.contentResolver.unregisterContentObserver(it)
                Log.i(TAG, "Unregistered MediaStore ContentObserver.")
            } catch (e: Exception) {
                // Unregister fallback
            }
        }
        contentObserver = null
    }

    fun fetchLatestPhotos(limit: Int = 10): List<PhotoLogItem> {
        if (!hasPhotoPermission()) return emptyList()

        val list = mutableListOf<PhotoLogItem>()
        var cursor: Cursor? = null

        try {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.DATA
            )

            cursor = context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC, ${MediaStore.Images.Media._ID} DESC"
            )

            if (cursor != null && cursor.moveToFirst()) {
                val idIdx = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                val nameIdx = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val dateIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val modIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                val dataIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATA)

                var count = 0
                do {
                    val id = if (idIdx != -1) cursor.getLong(idIdx) else -1L
                    if (id == -1L) continue

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id
                    )

                    val name = if (nameIdx != -1) cursor.getString(nameIdx) ?: "Photo" else "Photo"
                    val size = if (sizeIdx != -1) cursor.getLong(sizeIdx) else 0L
                    val dateAdded = if (dateIdx != -1) cursor.getLong(dateIdx) * 1000L else System.currentTimeMillis()
                    val dateMod = if (modIdx != -1) cursor.getLong(modIdx) * 1000L else dateAdded
                    val path = if (dataIdx != -1) cursor.getString(dataIdx) ?: "" else ""

                    val timestamp = maxOf(dateAdded, dateMod)

                    val base64Thumbnail = createCompressedThumbnailBase64FromUri(contentUri)
                        ?: if (path.isNotBlank()) createCompressedThumbnailBase64FromPath(path) else null

                    if (base64Thumbnail != null) {
                        val sourceTag = when {
                            path.contains("Camera", ignoreCase = true) || path.contains("DCIM", ignoreCase = true) -> "CAMERA"
                            path.contains("Screenshots", ignoreCase = true) -> "SCREENSHOT"
                            path.contains("Download", ignoreCase = true) || path.contains("Downloads", ignoreCase = true) -> "DOWNLOAD"
                            else -> "PICTURES"
                        }

                        list.add(
                            PhotoLogItem(
                                photoId = "${id}_${timestamp}_${name.hashCode()}",
                                photoBase64 = base64Thumbnail,
                                fileName = name,
                                sizeBytes = size,
                                source = sourceTag,
                                timestamp = timestamp
                            )
                        )
                        count++
                    }
                } while (cursor.moveToNext() && count < limit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error querying MediaStore photos: ${e.message}")
        } finally {
            cursor?.close()
        }

        return list
    }

    private fun createCompressedThumbnailBase64FromUri(contentUri: Uri): String? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(contentUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            val maxTargetDim = 380
            val maxDim = maxOf(options.outWidth, options.outHeight)
            if (maxDim <= 0) return null

            var sampleSize = 1
            while (maxDim / (sampleSize * 2) >= maxTargetDim) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }

            var bitmap = context.contentResolver.openInputStream(contentUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val decodedMax = maxOf(bitmap.width, bitmap.height)
            if (decodedMax > maxTargetDim) {
                val scale = maxTargetDim.toFloat() / decodedMax.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                bitmap.recycle()
                bitmap = scaled
            }

            val outputStream = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.JPEG
            }
            bitmap.compress(format, 70, outputStream)
            bitmap.recycle()

            val bytes = outputStream.toByteArray()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.w(TAG, "Error creating thumbnail from Uri $contentUri: ${e.message}")
            null
        }
    }

    private fun createCompressedThumbnailBase64FromPath(imagePath: String): String? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imagePath, options)

            val maxTargetDim = 380
            val maxDim = maxOf(options.outWidth, options.outHeight)
            if (maxDim <= 0) return null

            var sampleSize = 1
            while (maxDim / (sampleSize * 2) >= maxTargetDim) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }

            var bitmap = BitmapFactory.decodeFile(imagePath, decodeOptions) ?: return null
            val decodedMax = maxOf(bitmap.width, bitmap.height)
            if (decodedMax > maxTargetDim) {
                val scale = maxTargetDim.toFloat() / decodedMax.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                bitmap.recycle()
                bitmap = scaled
            }

            val outputStream = ByteArrayOutputStream()
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.JPEG
            }
            bitmap.compress(format, 70, outputStream)
            bitmap.recycle()

            val bytes = outputStream.toByteArray()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.w(TAG, "Error creating thumbnail from path $imagePath: ${e.message}")
            null
        }
    }
}
