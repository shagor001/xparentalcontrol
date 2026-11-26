package com.example.x_parentalcontrol.core.device

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Base64
import android.util.Log
import com.example.x_parentalcontrol.core.model.AppInventoryItem
import java.io.ByteArrayOutputStream

class AppInventoryRepository(private val context: Context) {

    companion object {
        private const val TAG = "AppInventoryRepo"
    }

    /**
     * Scans all installed packages on the device and returns a list of AppInventoryItems.
     */
    fun getInstalledAppInventory(): List<AppInventoryItem> {
        val pm = context.packageManager
        val installedApps = mutableListOf<AppInventoryItem>()
        val protectedApps = ProtectedPackages.getProtectedPackages(context)

        // Query launcher activities to find launchable apps
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val launchablePackageNames = try {
            pm.queryIntentActivities(mainIntent, 0)
                .map { it.activityInfo.packageName }
                .toSet()
        } catch (e: Exception) {
            Log.e(TAG, "Failed querying launcher activities", e)
            emptySet()
        }

        val flags = PackageManager.GET_META_DATA
        val packages = try {
            pm.getInstalledApplications(flags)
        } catch (e: Exception) {
            Log.e(TAG, "Failed getting installed applications", e)
            emptyList()
        }

        for (appInfo in packages) {
            val pkg = appInfo.packageName
            val appName = try {
                appInfo.loadLabel(pm).toString()
            } catch (e: Exception) {
                pkg
            }

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isLaunchable = launchablePackageNames.contains(pkg)
            val isProtected = protectedApps.contains(pkg)

            // Only include user installed apps or launchable system apps to avoid bloating inventory
            if (isLaunchable || !isSystem) {
                installedApps.add(
                    AppInventoryItem(
                        packageName = pkg,
                        appName = appName,
                        isSystemApp = isSystem,
                        isLaunchable = isLaunchable,
                        category = getCategoryName(appInfo),
                        isBlocked = false,
                        isProtected = isProtected,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }

        return installedApps.sortedBy { it.appName.lowercase() }
    }

    private fun getCategoryName(appInfo: ApplicationInfo): String {
        return when (appInfo.category) {
            ApplicationInfo.CATEGORY_GAME -> "Games"
            ApplicationInfo.CATEGORY_AUDIO -> "Audio & Music"
            ApplicationInfo.CATEGORY_VIDEO -> "Video & Movies"
            ApplicationInfo.CATEGORY_IMAGE -> "Photos & Design"
            ApplicationInfo.CATEGORY_SOCIAL -> "Social & Chat"
            ApplicationInfo.CATEGORY_NEWS -> "News & Information"
            ApplicationInfo.CATEGORY_MAPS -> "Navigation"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
            else -> "General"
        }
    }

    /**
     * Converts a Drawable app icon to a compact Base64 PNG string for thumbnail caching.
     */
    fun drawableToBase64(drawable: Drawable): String {
        return try {
            val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                val b = Bitmap.createBitmap(
                    drawable.intrinsicWidth.coerceAtLeast(1),
                    drawable.intrinsicHeight.coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(b)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                b
            }
            val scaled = Bitmap.createScaledBitmap(bitmap, 64, 64, true)
            val outputStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 80, outputStream)
            Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Failed encoding icon to base64", e)
            ""
        }
    }
}
