package com.example.nova

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Fires when a reminder is due: shows a notification and says it out loud. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra("id", 0)
        val text = intent.getStringExtra("text") ?: "Reminder"
        ReminderStore(ctx).remove(id)

        Notifier.channels(ctx)
        val n = NotificationCompat.Builder(ctx, Notifier.CH_REMIND)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Reminder")
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(Notifier.openApp(ctx))
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(1000 + id, n)
        } catch (e: SecurityException) {
            // notification permission not granted
        }

        // Say it out loud (short-lived TTS, finishes within the broadcast window).
        val pending = goAsync()
        Thread {
            try {
                val speaker = Speaker(ctx, Prefs(ctx))
                speaker.speak("Reminder. " + text.replace(Regex("\\bmy\\b"), "your"), maxWaitSec = 12)
                speaker.shutdown()
            } finally {
                pending.finish()
            }
        }.start()
    }
}

/** After a reboot: put reminders back and (if you enabled it) bring the wake phrase back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        ReminderStore(ctx).rescheduleAll()

        val prefs = Prefs(ctx)
        if (!prefs.wakeEnabled || !prefs.startOnBoot) return

        // On Android 11+ a microphone service can only start from the background if the app has the
        // "display over other apps" permission. Without it, ask the user to tap instead of crashing.
        val canStart = Build.VERSION.SDK_INT < 30 || Settings.canDrawOverlays(ctx)
        if (canStart) {
            try {
                ContextCompat.startForegroundService(
                    ctx,
                    Intent(ctx, AssistantService::class.java).setAction(AssistantService.ACTION_WAKE_ON)
                )
                return
            } catch (e: Exception) {
                // fall through to the notification
            }
        }
        Notifier.channels(ctx)
        val n = NotificationCompat.Builder(ctx, Notifier.CH_REMIND)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Nova isn't listening yet")
            .setContentText("Tap to turn the wake phrase back on.")
            .setAutoCancel(true)
            .setContentIntent(Notifier.openApp(ctx))
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(2, n)
        } catch (e: SecurityException) {
            // notification permission not granted
        }
    }
}
