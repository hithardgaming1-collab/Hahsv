package com.example.nova

import android.content.Context
import android.util.Log
import com.example.nova.shield.ShieldEngine
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Keeps Nova's footprint on the phone small, by itself.
 *
 * Nova never saves recordings or transcripts: audio goes from the microphone into memory and straight to
 * the speech engine, and what it heard exists only in memory until the assistant stops. So there is
 * nothing like that to delete. What can pile up is a short list of leftovers, and this sweeps them:
 *  - the half-finished voice-model zip that a failed or interrupted download leaves in the cache,
 *  - reminders that never rang (the phone was off) and are now more than a day overdue,
 *  - Dragon Shield's downloaded APKs older than a day (Shield only cleared these when it was opened).
 *
 * It never touches the voice model itself, your notes, your lists, or reminders that are still to come.
 * The rules live in [CleanupRules]; this class applies them to the phone's storage.
 */
object VoiceCleanup {
    /** Automatic runs are spaced at least this far apart. */
    private const val MIN_GAP_MS = 6L * 60 * 60 * 1000

    /** A reminder overdue by more than this never rang. */
    private const val STALE_REMINDER_MS = 24L * 60 * 60 * 1000

    /** A voice-model zip nobody has written to for this long is a leftover, not a download in progress. */
    private const val STALE_DOWNLOAD_MS = 15L * 60 * 1000

    private val busy = AtomicBoolean(false)

    /**
     * Starts a tidy-up in the background if the switch is on and the last one was long enough ago.
     * Cheap, so it is fine to call whenever Nova starts. Safe to call from any thread.
     */
    fun tidyIfDue(ctx: Context) {
        val app = ctx.applicationContext
        val prefs = Prefs(app)
        if (!prefs.autoCleanup) return
        if (!CleanupRules.isDue(prefs.lastCleanup, System.currentTimeMillis(), MIN_GAP_MS)) return
        if (!busy.compareAndSet(false, true)) return
        Thread({
            try {
                tidyNow(app)
            } catch (e: Exception) {
                Log.w("Nova", "Tidy-up failed", e)
            } finally {
                busy.set(false)
            }
        }, "nova-tidy").apply { isDaemon = true }.start()
    }

    /** Tidies up right now, on the calling thread, so call it from a background thread. */
    fun tidyNow(ctx: Context): TidyReport {
        val app = ctx.applicationContext
        val now = System.currentTimeMillis()
        var files = 0
        var bytes = 0L
        var reminders = 0

        // 1. Voice-model download leftovers (never while a download is running).
        step("voice-model zip") {
            if (!ModelManager.downloading) {
                val freed = CleanupRules.deleteIfIdle(ModelManager.tempZip(app), now, STALE_DOWNLOAD_MS)
                if (freed >= 0) {
                    files++
                    bytes += freed
                }
            }
        }

        // 2. Reminders that never rang.
        step("overdue reminders") {
            val store = ReminderStore(app)
            val stale = store.all().filter { CleanupRules.isStaleReminder(it.at, now, STALE_REMINDER_MS) }
            stale.forEach { store.remove(it.id) }
            reminders += stale.size
        }

        // 3. Dragon Shield's staged downloads. Shield decides which of its own files are old.
        step("Dragon Shield downloads") {
            val shield = ShieldEngine(app)
            val before = CleanupRules.tally(shield.dir())
            shield.cleanOld()
            val after = CleanupRules.tally(shield.dir())
            files += (before.files - after.files).coerceAtLeast(0)
            bytes += (before.bytes - after.bytes).coerceAtLeast(0L)
        }

        Prefs(app).lastCleanup = System.currentTimeMillis()
        return TidyReport(files, bytes, reminders)
    }

    /** One failing step (say, a damaged reminders file) must not stop the others. */
    private inline fun step(what: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.w("Nova", "Tidy-up could not do: $what", e)
        }
    }
}
