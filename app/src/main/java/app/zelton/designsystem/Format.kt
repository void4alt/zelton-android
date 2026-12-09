package app.zelton.designsystem

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

fun formatSize(bytes: Long): String {
    if (bytes < 1024) return bytes.toString() + " B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes / 1024.0
    var unit = 0
    while (value >= 1024 && unit < units.size - 1) {
        value /= 1024
        unit++
    }
    return String.format(java.util.Locale.US, "%.1f %s", value, units[unit])
}

fun formatRelativeTime(timestamp: Long): String {
    val delta = System.currentTimeMillis() - timestamp
    val abs = abs(delta)
    return when {
        abs < 60_000 -> "just now"
        abs < 3_600_000 -> (abs / 60_000).toString() + "m ago"
        abs < 86_400_000 -> (abs / 3_600_000).toString() + "h ago"
        abs < 604_800_000 -> (abs / 86_400_000).toString() + "d ago"
        else -> Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
    }
}
