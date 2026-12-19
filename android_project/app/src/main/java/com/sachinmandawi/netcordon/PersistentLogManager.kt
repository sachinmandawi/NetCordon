package com.sachinmandawi.netcordon

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PersistentLogManager {
    private const val FILE_NAME = "netcordon_logs.txt"
    const val MAX_ENTRIES = 500
    private val lock = Any()

    internal fun formatLogLine(level: String, message: String, timestampText: String? = null): String {
        val ts = timestampText ?: SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
        val safeLevel = level.trim().uppercase(Locale.US).take(1).ifEmpty { "I" }
        val cleanMessage = message.replace('\n', ' ').replace('\r', ' ').trim()
        return "$ts  $safeLevel  $cleanMessage"
    }

    internal fun trimNewestFirst(lines: List<String>, maxEntries: Int = MAX_ENTRIES): List<String> {
        val limit = maxEntries.coerceAtLeast(1)
        return if (lines.size <= limit) lines else lines.take(limit)
    }

    private fun logFile(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    fun load(context: Context): List<String> = synchronized(lock) {
        try {
            val file = logFile(context)
            if (!file.exists()) return emptyList()
            val lines = file.readLines(Charsets.UTF_8)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            trimNewestFirst(lines, MAX_ENTRIES)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun appendRaw(context: Context, rawLine: String) = synchronized(lock) {
        val clean = rawLine.replace('\n', ' ').replace('\r', ' ').trim()
        if (clean.isEmpty()) return
        try {
            val file = logFile(context)
            val existing = if (file.exists()) {
                file.readLines(Charsets.UTF_8).map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            }
            val updated = trimNewestFirst(listOf(clean) + existing, MAX_ENTRIES)
            file.writeText(updated.joinToString("\n"), Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    fun append(context: Context, level: String, message: String) {
        appendRaw(context, formatLogLine(level, message))
    }

    fun clear(context: Context) = synchronized(lock) {
        try {
            val file = logFile(context)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }
}
