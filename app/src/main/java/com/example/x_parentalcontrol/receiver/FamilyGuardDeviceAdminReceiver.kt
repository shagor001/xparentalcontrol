package com.example.x_parentalcontrol.receiver

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

class FamilyGuardDeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        private const val TAG = "FamilyGuardAdminReceiver"
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i(TAG, "Device Admin enabled")
        Toast.makeText(context, "FamilyGuard Device Admin Enabled", Toast.LENGTH_SHORT).show()
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.w(TAG, "Device Admin disabled")
        Toast.makeText(context, "FamilyGuard Device Admin Disabled", Toast.LENGTH_SHORT).show()
    }

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        Log.i(TAG, "Profile provisioning complete")
    }

    override fun onReadyForUserInitialization(context: Context, intent: Intent) {
        super.onReadyForUserInitialization(context, intent)
        Log.i(TAG, "Ready for user initialization")
    }
}
