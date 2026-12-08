package com.example.x_parentalcontrol.core.device

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.receiver.FamilyGuardDeviceAdminReceiver

class DeviceOwnerManager(private val context: Context) {

    private val dpm: DevicePolicyManager =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    val adminComponent: ComponentName =
        ComponentName(context.applicationContext, FamilyGuardDeviceAdminReceiver::class.java)

    companion object {
        private const val TAG = "DeviceOwnerManager"
    }

    /**
     * Accurately checks whether FamilyGuard is enrolled as Device Owner.
     */
    fun isDeviceOwner(): Boolean {
        val packageName = context.packageName
        val isOwner = dpm.isDeviceOwnerApp(packageName)
        Log.d(TAG, "Device Owner status for $packageName: $isOwner")
        return isOwner
    }

    /**
     * Returns detailed management status text.
     */
    fun getDeviceManagementStatus(): String {
        return when {
            isDeviceOwner() -> "ENROLLED_DEVICE_OWNER"
            dpm.isAdminActive(adminComponent) -> "DEVICE_ADMIN_ONLY"
            else -> "UNMANAGED"
        }
    }

    /**
     * Suspends specified packages if supported.
     * Protected packages are automatically filtered out.
     * @return List of packages that failed to suspend (or were protected/unsupported).
     */
    fun suspendApplications(packages: List<String>): List<String> {
        if (!isDeviceOwner()) {
            Log.w(TAG, "Cannot suspend apps: FamilyGuard is not Device Owner")
            return packages
        }

        val protected = ProtectedPackages.getProtectedPackages(context)
        val (safeToSuspend, protectedRequested) = packages.partition { !protected.contains(it) }

        if (protectedRequested.isNotEmpty()) {
            Log.i(TAG, "Skipping suspension of protected packages: $protectedRequested")
        }

        if (safeToSuspend.isEmpty()) {
            return protectedRequested
        }

        return try {
            val failedArray = dpm.setPackagesSuspended(
                adminComponent,
                safeToSuspend.toTypedArray(),
                true
            )
            val failedList = failedArray.toList() + protectedRequested
            Log.i(TAG, "Suspended ${safeToSuspend.size - failedArray.size} apps. Failed/Protected: $failedList")
            failedList
        } catch (e: Exception) {
            Log.e(TAG, "Error suspending applications", e)
            packages
        }
    }

    /**
     * Unsuspends specified packages.
     * @return List of packages that failed to unsuspend.
     */
    fun unsuspendApplications(packages: List<String>): List<String> {
        if (!isDeviceOwner()) {
            Log.w(TAG, "Cannot unsuspend apps: FamilyGuard is not Device Owner")
            return packages
        }

        if (packages.isEmpty()) return emptyList()

        return try {
            val failedArray = dpm.setPackagesSuspended(
                adminComponent,
                packages.toTypedArray(),
                false
            )
            Log.i(TAG, "Unsuspended ${packages.size - failedArray.size} apps. Failed: ${failedArray.toList()}")
            failedArray.toList()
        } catch (e: Exception) {
            Log.e(TAG, "Error unsuspending applications", e)
            packages
        }
    }

    fun getSuspendedPackages(packages: List<String>): List<String> {
        if (!isDeviceOwner() || packages.isEmpty()) return emptyList()
        return packages.filter { pkg ->
            try {
                dpm.isPackageSuspended(adminComponent, pkg)
            } catch (_: Exception) {
                false
            }
        }
    }

    /**
     * Applies full device restrictions from policy (blocking suspended packages).
     */
    fun applyDeviceRestrictions(policy: DevicePolicy): RestrictionResult {
        val actualApps = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
            .actualBlockedApps(policy.blockedPackages)
        if (!isDeviceOwner()) {
            return RestrictionResult(
                appliedSuccessfully = false,
                failedPackages = actualApps,
                unsupportedOperations = listOf("Device Owner privilege required")
            )
        }

        val failed = suspendApplications(actualApps)
        return RestrictionResult(
            appliedSuccessfully = failed.isEmpty(),
            failedPackages = failed,
            unsupportedOperations = if (failed.isNotEmpty()) listOf("Some packages cannot be suspended on this device/OS") else emptyList()
        )
    }

    fun getUnsupportedOperations(): List<String> {
        val unsupported = mutableListOf<String>()
        if (!isDeviceOwner()) {
            unsupported.add("Device Owner mode not provisioned")
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            unsupported.add("Minimum Android 10 (API 29) required")
        }
        return unsupported
    }

    data class RestrictionResult(
        val appliedSuccessfully: Boolean,
        val failedPackages: List<String>,
        val unsupportedOperations: List<String>
    )
}
