package com.example.x_parentalcontrol.core.device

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
                MediaStore.Images.Media.DATA
            )

            cursor = context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )

            if (cursor != null && cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Images.Media.SIZE)
                val dateIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val dataIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATA)

                var count = 0
                do {
                    val name = if (nameIdx != -1) cursor.getString(nameIdx) ?: "Photo" else "Photo"
                    val size = if (sizeIdx != -1) cursor.getLong(sizeIdx) else 0L
                    val dateAdded = if (dateIdx != -1) cursor.getLong(dateIdx) * 1000L else System.currentTimeMillis()
                    val path = if (dataIdx != -1) cursor.getString(dataIdx) ?: "" else ""

                    if (path.isNotBlank()) {
                        val base64Thumbnail = createCompressedThumbnailBase64(path)
                        if (base64Thumbnail != null) {
                            val sourceTag = when {
                                path.contains("Camera", ignoreCase = true) || path.contains("DCIM", ignoreCase = true) -> "CAMERA"
                                path.contains("Screenshots", ignoreCase = true) -> "SCREENSHOT"
                                path.contains("Download", ignoreCase = true) -> "DOWNLOAD"
                                else -> "PICTURES"
                            }

                            list.add(
                                PhotoLogItem(
                                    photoId = "${dateAdded}_${name.hashCode()}",
                                    photoBase64 = base64Thumbnail,
                                    fileName = name,
                                    sizeBytes = size,
                                    source = sourceTag,
                                    timestamp = dateAdded
                                )
                            )
                            count++
                        }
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

    private fun createCompressedThumbnailBase64(imagePath: String): String? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(imagePath, options)

            val maxTargetDim = 380
            val maxDim = maxOf(options.outWidth, options.outHeight)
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
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            bitmap.compress(format, 45, outputStream)
            val byteArray = outputStream.toByteArray()
            bitmap.recycle()

            "data:image/webp;base64," + Base64.encodeToString(byteArray, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Thumbnail creation error: ${e.message}")
            null
        }
    }
}
