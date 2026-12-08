package com.example.x_parentalcontrol.core.subscription

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import java.net.URLEncoder

object WhatsAppOrderHelper {

    private const val TAG = "WhatsAppOrderHelper"
    const val DEFAULT_BUSINESS_LINK = "https://wa.me/message/7VR6NIZOVSE4C1"

    fun openWhatsAppOrder(
        context: Context,
        businessLink: String = DEFAULT_BUSINESS_LINK,
        familyId: String,
        parentEmail: String,
        planName: String = "PRO PLAN"
    ) {
        val defaultMsg = "Hello System Owner!\n\nI want to purchase/upgrade my X-Parental Control subscription to $planName.\n\n📌 Family ID: $familyId\n✉️ Parent Email: ${parentEmail.ifBlank { "Not provided" }}\n\nPlease share the payment instructions. Thank you!"

        try {
            val encodedMessage = URLEncoder.encode(defaultMsg, "UTF-8")
            val targetUrl = if (businessLink.contains("?")) {
                "$businessLink&text=$encodedMessage"
            } else {
                "$businessLink?text=$encodedMessage"
            }

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening WhatsApp business link: ${e.message}")
            try {
                // Direct browser fallback
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(businessLink)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            } catch (err: Exception) {
                Toast.makeText(context, "Could not open WhatsApp: $businessLink", Toast.LENGTH_LONG).show()
            }
        }
    }
}
