package com.example.x_parentalcontrol.core.device

import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.util.Log
import com.example.x_parentalcontrol.core.model.ContactItem

class ContactRepository(private val context: Context) {

    private var contentObserver: ContentObserver? = null
    private val observerHandler = Handler(Looper.getMainLooper())
    private var pendingDebounceRunnable: Runnable? = null

    companion object {
        private const val TAG = "ContactRepository"
        private const val OBSERVER_DEBOUNCE_MS = 30_000L
    }

    fun hasContactPermission(): Boolean {
        return androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun registerContactObserver(onContactChanged: () -> Unit) {
        if (contentObserver != null || !hasContactPermission()) return

        try {
            contentObserver = object : ContentObserver(observerHandler) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    super.onChange(selfChange, uri)
                    Log.d(TAG, "Contacts database changed (debouncing 30s). URI: $uri")
                    pendingDebounceRunnable?.let { observerHandler.removeCallbacks(it) }
                    val runnable = Runnable { onContactChanged() }
                    pendingDebounceRunnable = runnable
                    observerHandler.postDelayed(runnable, OBSERVER_DEBOUNCE_MS)
                }
            }

            context.contentResolver.registerContentObserver(
                ContactsContract.Contacts.CONTENT_URI,
                true,
                contentObserver!!
            )
            Log.i(TAG, "Registered debounced ContactsContract ContentObserver.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed registering Contacts ContentObserver: ${e.message}")
        }
    }

    fun unregisterContactObserver() {
        pendingDebounceRunnable?.let { observerHandler.removeCallbacks(it) }
        pendingDebounceRunnable = null
        contentObserver?.let {
            try {
                context.contentResolver.unregisterContentObserver(it)
                Log.i(TAG, "Unregistered Contacts ContentObserver.")
            } catch (e: Exception) {
                // Unregister fallback
            }
        }
        contentObserver = null
    }

    fun fetchDeviceContacts(limit: Int = 200): List<ContactItem> {
        if (!hasContactPermission()) return emptyList()

        val list = mutableListOf<ContactItem>()
        var cursor: Cursor? = null

        try {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )

            cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )

            if (cursor != null && cursor.moveToFirst()) {
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                var count = 0
                val seenNumbers = mutableSetOf<String>()

                do {
                    val id = if (idIdx != -1) cursor.getString(idIdx) ?: "" else ""
                    val name = if (nameIdx != -1) cursor.getString(nameIdx) ?: "Unknown Contact" else "Unknown Contact"
                    val number = if (numberIdx != -1) cursor.getString(numberIdx) ?: "" else ""

                    val cleanNumber = number.replace(" ", "").replace("-", "")

                    if (cleanNumber.isNotBlank() && !seenNumbers.contains(cleanNumber)) {
                        seenNumbers.add(cleanNumber)
                        list.add(
                            ContactItem(
                                contactId = "${id}_${cleanNumber.hashCode()}",
                                displayName = name,
                                phoneNumber = number,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                        count++
                    }
                } while (cursor.moveToNext() && count < limit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching contacts: ${e.message}")
        } finally {
            cursor?.close()
        }

        return list
    }
}
