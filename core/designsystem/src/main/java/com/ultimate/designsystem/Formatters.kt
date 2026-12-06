package com.ultimate.designsystem

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

fun formatBytes(bytes: Long, decimals: Int = 1): String {
    if (bytes < 0) return "—"
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    val digitGroups = (ln(bytes.toDouble()) / ln(1024.0)).toInt()
    val value = bytes / 1024.0.pow(digitGroups.toDouble())
    return String.format(Locale.US, "%." + decimals + "f %s", value, units[digitGroups - 1])
}

fun formatRate(bytesPerSecond: Long): String = "${formatBytes(bytesPerSecond)}/s"

fun formatUptime(ms: Long): String {
    val days = TimeUnit.MILLISECONDS.toDays(ms)
    val hours = TimeUnit.MILLISECONDS.toHours(ms) % 24
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
}

fun formatDuration(ms: Long): String = when {
    ms < 1_000 -> "${ms} ms"
    ms < 60_000 -> String.format(Locale.US, "%.1f s", ms / 1000.0)
    else -> "${ms / 60_000} min"
}

fun formatDate(timestamp: Long, includeTime: Boolean = true): String {
    val pattern = if (includeTime) "d MMM yyyy · HH:mm" else "d MMM yyyy"
    return try {
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))
    } catch (_: Throwable) {
        "—"
    }
}

fun relativeTime(timestamp: Long): String {
    val delta = System.currentTimeMillis() - timestamp
    if (delta < 0) return "Just now"
    return when {
        delta < 60_000 -> "Just now"
        delta < 3_600_000 -> "${delta / 60_000} min ago"
        delta < 86_400_000 -> "${delta / 3_600_000} h ago"
        delta < 172_800_000 -> "Yesterday"
        else -> formatDate(timestamp, includeTime = false)
    }
}

fun percentage(value: Long, total: Long): Float =
    if (total <= 0) 0f else (value.toFloat() / total.toFloat()).coerceIn(0f, 1f)

fun shorten(value: String, max: Int = 14): String =
    if (value.length <= max) value else value.take(max - 1) + "…"

fun parseLongOrNull(value: String?): Long? = value?.trim()?.toLongOrNull()

fun formatSigned(value: Long): String = if (value >= 0) "+$value" else "$value"
