package com.merenotes.app.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateFormatter {
    fun formatRelative(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
            diff < 172_800_000L -> "Yesterday"
            else -> {
                val calNow = Calendar.getInstance()
                val calThen = Calendar.getInstance().apply { timeInMillis = timestamp }
                val pattern = if (calNow.get(Calendar.YEAR) == calThen.get(Calendar.YEAR)) {
                    "MMM d"
                } else {
                    "MMM d, yyyy"
                }
                SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))
            }
        }
    }

    fun formatFull(timestamp: Long): String =
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(timestamp))

    fun greeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night notes"
        }
    }
}
