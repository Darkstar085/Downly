package com.sipun.downly.core.update

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object UpdateVersioning {
    fun isNewerVersion(current: String, latest: String): Boolean {
        val (currentParts, currentPre) = parseVersion(current)
        val (latestParts, latestPre) = parseVersion(latest)
        val count = maxOf(currentParts.size, latestParts.size)
        for (index in 0 until count) {
            val currentPart = currentParts.getOrElse(index) { 0 }
            val latestPart = latestParts.getOrElse(index) { 0 }
            if (latestPart != currentPart) return latestPart > currentPart
        }
        return when {
            currentPre != null && latestPre == null -> true
            currentPre == null && latestPre != null -> false
            currentPre != null && latestPre != null -> latestPre.compareTo(currentPre, ignoreCase = true) > 0
            else -> false
        }
    }

    private fun parseVersion(value: String): Pair<List<Int>, String?> {
        val clean = value.trim().removePrefix("v").removePrefix("V")
        val dashIdx = clean.indexOf('-')
        val core = if (dashIdx >= 0) clean.substring(0, dashIdx) else clean
        val pre = if (dashIdx >= 0) clean.substring(dashIdx + 1).ifBlank { null } else null
        val parts = core.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        return parts to pre
    }

    fun formatReleaseDate(value: String): String? = runCatching {
        Instant.parse(value)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }.getOrNull()
}

fun String.toReleaseNotes(): String = lineSequence()
    .map { it.trim() }
    .filter { it.startsWith("-") }
    .map { it.removePrefix("-").trim().replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1") }
    .joinToString("\n")
