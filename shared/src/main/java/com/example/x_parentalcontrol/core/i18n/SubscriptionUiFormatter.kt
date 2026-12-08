package com.example.x_parentalcontrol.core.i18n

import android.content.Context
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.shared.R

object SubscriptionUiFormatter {

    fun formatIntervalLabel(context: Context, minutes: Int): String {
        return when (minutes) {
            5 -> context.getString(R.string.interval_5m)
            15 -> context.getString(R.string.interval_15m)
            30 -> context.getString(R.string.interval_30m)
            60 -> context.getString(R.string.interval_1h)
            120 -> context.getString(R.string.interval_2h)
            240 -> context.getString(R.string.interval_4h)
            480 -> context.getString(R.string.interval_8h)
            720 -> context.getString(R.string.interval_12h)
            else -> if (minutes < 60) {
                context.getString(R.string.interval_minutes_fmt, minutes)
            } else {
                val hours = minutes / 60
                if (hours == 1) context.getString(R.string.interval_1h)
                else context.getString(R.string.interval_hours_fmt, hours)
            }
        }
    }

    fun localizedPlanName(context: Context, planId: String, fallbackName: String): String {
        return when (planId.uppercase()) {
            SubscriptionConfig.PLAN_FREE -> context.getString(R.string.plan_name_free)
            SubscriptionConfig.PLAN_PRO -> context.getString(R.string.plan_name_pro)
            SubscriptionConfig.PLAN_VIP -> context.getString(R.string.plan_name_vip)
            "CUSTOM" -> context.getString(R.string.plan_name_custom)
            else -> fallbackName
        }
    }

    fun localizedSubscriptionStatus(context: Context, status: String): String {
        return when (status.uppercase()) {
            "ACTIVE" -> context.getString(R.string.status_active)
            "EXPIRED" -> context.getString(R.string.status_expired)
            "SUSPENDED" -> context.getString(R.string.status_suspended)
            "PENDING_APPROVAL" -> context.getString(R.string.status_pending_approval)
            else -> status
        }
    }
}
