package com.example.x_parentalcontrol.core.device

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

object ProtectedPackages {

    /**
     * Packages that must NEVER be suspended under any circumstances
     * to prevent bricking device, locking out emergency calls, or disabling FamilyGuard.
     */
    private val HARDCODED_PROTECTED_PACKAGES = setOf(
        "com.example.x_parentalcontrol", // FamilyGuard itself
        "android",
        "com.android.systemui",
        "com.android.phone",
        "com.android.providers.telephony",
        "com.android.settings",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending" // Play Store for updates/recovery
    )

    fun getProtectedPackages(context: Context): Set<String> {
        val protectedList = mutableSetOf<String>()
        protectedList.addAll(HARDCODED_PROTECTED_PACKAGES)

        val pm = context.packageManager

        // Protect default home/launcher package
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val homeResolve = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        homeResolve?.activityInfo?.packageName?.let { protectedList.add(it) }

        // Protect default dialer / emergency package
        val dialerIntent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:112")
        }
        val dialerResolve = pm.resolveActivity(dialerIntent, PackageManager.MATCH_DEFAULT_ONLY)
        dialerResolve?.activityInfo?.packageName?.let { protectedList.add(it) }

        return protectedList
    }

    fun isProtected(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return true
        return getProtectedPackages(context).contains(packageName)
    }
}
