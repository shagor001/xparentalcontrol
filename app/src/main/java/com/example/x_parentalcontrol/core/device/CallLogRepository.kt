package com.example.x_parentalcontrol.core.device

import android.content.Context
import android.database.Cursor
import android.provider.CallLog
import android.util.Log
import com.example.x_parentalcontrol.core.model.CallLogItem

class CallLogRepository(private val context: Context) {

    companion object {
        private const val TAG = "CallLogRepository"
    }

    fun hasCallLogAccess(): Boolean {
        return androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CALL_LOG
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    fun fetchLatestCallLogs(limit: Int = 20): List<CallLogItem> {
        if (!hasCallLogAccess()) return emptyList()

        val list = mutableListOf<CallLogItem>()
        var cursor: Cursor? = null

        try {
            val projection = arrayOf(
                CallLog.Calls._ID,
                CallLog.Calls.NUMBER,
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE,
                CallLog.Calls.DURATION,
                CallLog.Calls.DATE
            )

            cursor = context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )

            if (cursor != null && cursor.moveToFirst()) {
                val numberIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)
                val durationIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
                val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)

                var count = 0
                do {
                    val number = if (numberIdx != -1) cursor.getString(numberIdx) ?: "Unknown" else "Unknown"
                    val name = if (nameIdx != -1) cursor.getString(nameIdx) ?: number else number
                    val rawType = if (typeIdx != -1) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
                    val duration = if (durationIdx != -1) cursor.getLong(durationIdx) else 0L
                    val date = if (dateIdx != -1) cursor.getLong(dateIdx) else System.currentTimeMillis()

                    val callTypeStr = when (rawType) {
                        CallLog.Calls.INCOMING_TYPE -> "INCOMING"
                        CallLog.Calls.OUTGOING_TYPE -> "OUTGOING"
                        CallLog.Calls.MISSED_TYPE -> "MISSED"
                        CallLog.Calls.REJECTED_TYPE -> "REJECTED"
                        else -> "INCOMING"
                    }

                    list.add(
                        CallLogItem(
                            logId = "${date}_${number.hashCode()}",
                            callerName = name.ifBlank { number },
                            phoneNumber = number,
                            callType = callTypeStr,
                            durationSeconds = duration,
                            timestamp = date
                        )
                    )
                    count++
                } while (cursor.moveToNext() && count < limit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching call logs: ${e.message}")
        } finally {
            cursor?.close()
        }

        return list
    }
}
