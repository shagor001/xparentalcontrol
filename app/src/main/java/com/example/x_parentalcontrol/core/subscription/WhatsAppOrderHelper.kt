package com.example.x_parentalcontrol.core.subscription

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import java.net.URLEncoder
import java.util.Locale

object WhatsAppOrderHelper {

    private const val TAG = "WhatsAppOrderHelper"
    const val DEFAULT_BUSINESS_WHATSAPP = "+8801303638727"

    fun openWhatsAppOrder(
        context: Context,
        whatsappNumber: String = DEFAULT_BUSINESS_WHATSAPP,
        familyId: String,
        parentEmail: String,
        planName: String = "PRO PLAN"
    ) {
        val cleanNumber = whatsappNumber.replace("+", "").replace(" ", "").replace("-", "")
        val defaultMsg = "Hello System Owner!\n\nI want to purchase/upgrade my X-Parental Control subscription to $planName.\n\n📌 Family ID: $familyId\n✉️ Parent Email: ${parentEmail.ifBlank { "Not provided" }}\n\nPlease share the payment instructions. Thank you!"

        try {
            val encodedMessage = URLEncoder.encode(defaultMsg, "UTF-8")
            val whatsappUri = Uri.parse("https://api.whatsapp.com/send?phone=$cleanNumber&text=$encodedMessage")

            val intent = Intent(Intent.ACTION_VIEW, whatsappUri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }

            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening WhatsApp: ${e.message}")
            try {
                // Fallback: Web browser WhatsApp link
                val encodedMessage = URLEncoder.encode(defaultMsg, "UTF-8")
                val webUri = Uri.parse("https://wa.me/$cleanNumber?text=$encodedMessage")
                val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            } catch (err: Exception) {
                Toast.makeText(context, "WhatsApp is not installed. Please contact $whatsappNumber", Toast.LENGTH_LONG).show()
            }
        }
    }
}
