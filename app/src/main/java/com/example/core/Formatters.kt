package com.example.core

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    fun formatCompactCount(count: Long?): String {
        if (count == null) return "—"
        val absVal = abs(count)
        return when {
            absVal >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
            absVal >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            absVal >= 10_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> NumberFormat.getNumberInstance(Locale.US).format(count)
        }
    }

    fun formatExactCount(count: Long?): String {
        if (count == null) return "—"
        return NumberFormat.getNumberInstance(Locale.US).format(count)
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("MMM dd", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatIsoDateShort(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        return iso.take(10)
    }

    fun formatDurationIso(iso: String?): String {
        if (iso.isNullOrBlank()) return "—"
        val regex = Regex("^PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?$")
        val match = regex.matchEntire(iso) ?: return iso
        val h = match.groupValues[1].toIntOrNull() ?: 0
        val m = match.groupValues[2].toIntOrNull() ?: 0
        val s = match.groupValues[3].toIntOrNull() ?: 0
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun dayBucketStart(now: Long = System.currentTimeMillis()): Long {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayStr = sdf.format(Date(now))
        return sdf.parse(dayStr)?.time ?: now
    }

    fun formatCurrencyLkr(amount: Long): String =
        "LKR ${NumberFormat.getNumberInstance(Locale.US).format(amount)}"

    fun formatCurrencyUsd(amount: Double): String =
        String.format(Locale.US, "$%.2f", amount)
}
