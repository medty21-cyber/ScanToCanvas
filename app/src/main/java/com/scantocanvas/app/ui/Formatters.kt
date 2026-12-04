package com.scantocanvas.app.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dueFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a", Locale.getDefault())

fun formatDue(iso: String?): String {
    if (iso.isNullOrBlank()) return "No due date"
    return try {
        val zoned = Instant.parse(iso).atZone(ZoneId.systemDefault())
        "Due ${dueFormatter.format(zoned)}"
    } catch (_: Exception) {
        "Due $iso"
    }
}

fun formatSubmitted(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val zoned = Instant.parse(iso).atZone(ZoneId.systemDefault())
        "Submitted ${dueFormatter.format(zoned)}"
    } catch (_: Exception) {
        null
    }
}

fun formatPoints(points: Double?): String? {
    points ?: return null
    val text = if (points % 1.0 == 0.0) points.toInt().toString() else points.toString()
    return "$text pts"
}

fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
}
