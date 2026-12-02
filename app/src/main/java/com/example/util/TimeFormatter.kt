package com.example.util

import java.util.Locale

object TimeFormatter {
    /**
     * Formata a duração do treino:
     * - Se >= 60 minutos (3600 segundos), formata no padrão "hh:mm:ss" (ex: "01:14:30")
     * - Se < 60 minutos, formata no padrão "mm:ss" (ex: "45:30")
     */
    fun formatWorkoutDuration(seconds: Long): String {
        val safeSeconds = seconds.coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val mins = (safeSeconds % 3600L) / 60L
        val secs = safeSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    /**
     * Formata para exibição em texto descritivo (ex: "1h 14m" ou "45m")
     */
    fun formatDurationDescriptive(seconds: Long): String {
        val safeSeconds = seconds.coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val mins = (safeSeconds % 3600L) / 60L
        val secs = safeSeconds % 60L
        return when {
            hours > 0L -> String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
            mins > 0L -> "${mins}min ${secs}s"
            else -> "${secs}s"
        }
    }

    /**
     * Formata segundos para o padrão "mm:ss" (ex: 90 -> "01:30")
     */
    fun formatMmSs(totalSeconds: Int): String {
        if (totalSeconds <= 0) return ""
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    /**
     * Converte entrada "mm:ss" ou segundos numéricos para total de segundos inteiros
     */
    fun parseMmSsToSeconds(input: String): Int {
        val clean = input.trim()
        if (clean.isBlank()) return 0
        if (clean.contains(":")) {
            val parts = clean.split(":")
            if (parts.size == 2) {
                val mins = parts[0].toIntOrNull() ?: 0
                val secs = parts[1].toIntOrNull() ?: 0
                return mins * 60 + secs
            }
        }
        return clean.toIntOrNull() ?: 0
    }
}
