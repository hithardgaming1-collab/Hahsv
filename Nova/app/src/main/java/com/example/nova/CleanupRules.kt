package com.example.nova

import java.io.File
import java.util.Locale

/** What one tidy-up removed. */
class TidyReport(val files: Int, val bytes: Long, val reminders: Int) {
    val nothing: Boolean get() = files == 0 && reminders == 0

    /** A plain-words line for the settings screen. */
    fun summary(): String {
        if (nothing) return "Nothing to tidy up. Nova isn't holding any leftovers."
        val parts = ArrayList<String>()
        if (files > 0) parts.add("removed ${plural(files, "leftover file")} (${CleanupRules.size(bytes)})")
        if (reminders > 0) parts.add("cleared ${plural(reminders, "overdue reminder")}")
        return "Done: " + parts.joinToString(" and ") + "."
    }

    private fun plural(n: Int, word: String) = "$n $word" + if (n == 1) "" else "s"
}

/**
 * The decisions behind Nova's tidy-up (see [VoiceCleanup]): when to run, what counts as stale, and how
 * to delete and count files safely. Kept free of Android so it can be unit-tested.
 */
object CleanupRules {

    /** How many files, and how many bytes they add up to. */
    class Tally(val files: Int, val bytes: Long)

    /** True if an automatic run should happen now. A clock that moved backwards counts as due. */
    fun isDue(lastRun: Long, now: Long, gapMs: Long): Boolean =
        lastRun <= 0L || now < lastRun || now - lastRun >= gapMs

    /** A reminder overdue by more than [graceMs] never rang (the phone was off), so it is stale. */
    fun isStaleReminder(at: Long, now: Long, graceMs: Long): Boolean = at < now - graceMs

    /**
     * Deletes [f] if it is a file nobody has written to for at least [minAgeMs]. A file that is still
     * being written (a download in progress) is always fresh, so it is kept. Returns the bytes freed,
     * or -1 if the file was kept (missing, a folder, too fresh, or could not be deleted).
     */
    fun deleteIfIdle(f: File, now: Long, minAgeMs: Long): Long {
        if (!f.isFile) return -1L
        if (now - f.lastModified() < minAgeMs) return -1L
        val size = f.length()
        return if (f.delete()) size else -1L
    }

    /** Counts the files under [f] (a file or a folder, nested folders included) and adds up their sizes. */
    fun tally(f: File): Tally {
        if (f.isFile) return Tally(1, f.length())
        var files = 0
        var bytes = 0L
        f.listFiles()?.forEach {
            val t = tally(it)
            files += t.files
            bytes += t.bytes
        }
        return Tally(files, bytes)
    }

    /** "512 bytes", "40 KB", "38.1 MB", "1.5 GB" */
    fun size(bytes: Long): String = when {
        bytes < 1024L -> "$bytes bytes"
        bytes < 1024L * 1024 -> "${bytes / 1024} KB"
        bytes < 1024L * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / 1048576.0)
        else -> String.format(Locale.US, "%.1f GB", bytes / 1073741824.0)
    }
}
