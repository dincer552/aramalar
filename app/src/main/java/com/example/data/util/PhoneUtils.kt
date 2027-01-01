package com.example.data.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PhoneUtils {
    fun normalize(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    fun sanitizeForDial(raw: String): String {
        return raw.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
    }

    fun formatDisplayNumber(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (trimmed.contains('*') || trimmed.contains('#')) return trimmed
        if (digits.length == 11 && digits.startsWith("0")) {
            return "${digits.substring(0, 4)} ${digits.substring(4, 7)} ${digits.substring(7, 9)} ${digits.substring(9)}"
        }
        if (digits.length == 10 && digits.startsWith("5")) {
            return "0${digits.substring(0, 3)} ${digits.substring(3, 6)} ${digits.substring(6, 8)} ${digits.substring(8)}"
        }
        if (hasPlus && digits.length == 12 && digits.startsWith("90")) {
            val local = digits.substring(2)
            return "+90 ${local.substring(0, 3)} ${local.substring(3, 6)} ${local.substring(6, 8)} ${local.substring(8)}"
        }
        return if (digits.length >= 7) {
            (if (hasPlus) "+" else "") + digits.chunked(3).joinToString(" ")
        } else {
            trimmed
        }
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(2).uppercase(Locale("tr", "TR"))
            else -> (parts[0].take(1) + parts.last().take(1)).uppercase(Locale("tr", "TR"))
        }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatDurationMs(ms: Int): String = formatDuration((ms / 1000).coerceAtLeast(0))

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale("tr", "TR"), "%.0f KB", kb)
        } else {
            String.format(Locale("tr", "TR"), "%.1f MB", kb / 1024.0)
        }
    }

    fun formatRelativeTimestamp(timestampMs: Long): String {
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val tr = Locale("tr", "TR")
        val timeFmt = SimpleDateFormat("HH:mm", tr)
        val dateFmt = SimpleDateFormat("d MMM HH:mm", tr)

        return when {
            now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR) ->
                "Bugün ${timeFmt.format(Date(timestampMs))}"
            now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR) == 1 ->
                "Dün ${timeFmt.format(Date(timestampMs))}"
            else -> dateFmt.format(Date(timestampMs))
        }
    }
}
