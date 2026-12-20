package com.example.nova

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors

/**
 * The one place that touches the microphone. It:
 *  - listens for the wake phrase (optional, on-device),
 *  - records one command with the offline recogniser,
 *  - runs it through the skills and speaks the answer,
 *  - supports short follow-up questions ("Send it?" -> "yes").
 */
class AssistantService : Service() {

    companion object {
        const val ACTION_WAKE_ON = "com.example.nova.WAKE_ON"
        const val ACTION_LISTEN = "com.example.nova.LISTEN"
        const val ACTION_TEXT = "com.example.nova.TEXT"
        const val ACTION_STOP = "com.example.nova.STOP"
        private const val EXTRA_TEXT = "text"
        private const val NOTIF_ID = 1
        private const val SAMPLE_RATE = 16000

        fun start(ctx: Context, action: String, text: String? = null) {
            val i = Intent(ctx, AssistantService::class.java).setAction(action)
            if (text != null) i.putExtra(EXTRA_TEXT, text)
            try {
                ContextCompat.startForegroundService(ctx, i)
            } catch (e: Exception) {
                Log.w("Nova", "Could not start service", e)
            }
        }
    }

    private sealed class Request {
        object Listen : Request()
        class Text(val text: String) : Request()
    }

    private lateinit var prefs: Prefs
    private lateinit var speaker: Speaker
    private lateinit var router: Router
    private val worker = Executors.newSingleThreadExecutor()
    private val requests = ConcurrentLinkedQueue<Request>()

    @Volatile
    private var running = false
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        speaker = Speaker(this, prefs)
        router = Router(AssistantContext(applicationContext))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!enterForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        VoiceCleanup.tidyIfDue(applicationContext) // background, and at most every few hours
        when (intent?.action) {
            ACTION_WAKE_ON -> prefs.wakeEnabled = true
            ACTION_LISTEN -> requests.add(Request.Listen)
            ACTION_TEXT -> intent?.getStringExtra(EXTRA_TEXT)?.let { requests.add(Request.Text(it)) }
            ACTION_STOP -> {
                prefs.wakeEnabled = false
                speaker.stop()
            }
        }
        ensureLoop()
        val canRestart = prefs.wakeEnabled && (Build.VERSION.SDK_INT < 30 || Settings.canDrawOverlays(this))
        return if (canRestart) START_STICKY else START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        speaker.shutdown()
        releaseWakeLock()
        StateHub.update { AssistantState() }
        super.onDestroy()
    }

    // ---------------------------------------------------------------- foreground notification

    private fun enterForeground(): Boolean = try {
        Notifier.channels(this)
        val stop = PendingIntent.getForegroundService(
            this, 1,
            Intent(this, AssistantService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(this, Notifier.CH_SERVICE)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Nova")
            .setContentText(
                if (prefs.wakeEnabled) "Listening for \"${prefs.wakePhrase}\" (on this phone only)"
                else "Working…"
            )
            .setContentIntent(Notifier.openApp(this))
            .addAction(0, "Stop", stop)
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(
            this, NOTIF_ID, n,
            if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        )
        true
    } catch (e: Exception) {
        Log.w("Nova", "startForeground failed", e)
        false
    }

    // ---------------------------------------------------------------- main loop

    @Synchronized
    private fun ensureLoop() {
        if (running) return
        running = true
        worker.execute {
            try {
                mainLoop()
            } catch (e: Exception) {
                Log.e("Nova", "Assistant loop crashed", e)
            } finally {
                releaseWakeLock()
                running = false
                StateHub.update { it.copy(phase = Phase.IDLE) }
                stopSelf()
            }
        }
    }

    private fun mainLoop() {
        if (requests.isEmpty() && !prefs.wakeEnabled) return

        // Typed commands (from the launcher search or the app) work without the voice model.
        // Listening needs it.
        val model = AssistantCore.model(this)
        if (model == null) {
            val onlyTyped = !prefs.wakeEnabled && requests.all { it is Request.Text }
            if (!onlyTyped) {
                prefs.wakeEnabled = false
                speaker.speak("My voice model isn't installed yet. Please open the Nova app and download it.")
                return
            }
        }

        while (running) {
            if (prefs.wakeEnabled) acquireWakeLock()

            val req = requests.poll()
            if (req != null) {
                when (req) {
                    is Request.Listen -> if (model != null) session(model, null)
                    is Request.Text -> session(model, req.text)
                }
                continue
            }
            if (!prefs.wakeEnabled || model == null) break

            StateHub.update { it.copy(phase = Phase.WAKE) }
            if (waitForWake(model)) {
                session(model, null)
            } else if (requests.isEmpty() && prefs.wakeEnabled) {
                Thread.sleep(1000) // mic error: don't spin
            }
        }
    }

    // ---------------------------------------------------------------- one conversation turn

    private fun session(model: Model?, typed: String?) {
        val heard: String
        if (typed != null) {
            heard = typed
        } else {
            if (model == null) return
            beep()
            StateHub.update { it.copy(phase = Phase.LISTENING, heard = "", reply = "") }
            val c = capture(model)
            if (c == null) {
                StateHub.update { it.copy(phase = Phase.IDLE) }
                return
            }
            heard = c
        }

        StateHub.update { it.copy(phase = Phase.THINKING, heard = heard, reply = "") }
        var reply = router.route(heard)
        say(reply)

        var turns = 0
        while (turns++ < 3) {
            val follow = reply.followUp ?: break
            if (model == null) {
                speaker.speak("I need my voice model to hear your answer. Please download it in the Nova app.")
                break
            }
            beep()
            StateHub.update { it.copy(phase = Phase.LISTENING) }
            val ans = capture(model)
            if (ans == null) {
                speaker.speak("Okay, never mind.")
                break
            }
            StateHub.update { it.copy(phase = Phase.THINKING, heard = ans) }
            reply = follow(Router.clean(ans))
            say(reply)
        }
        StateHub.update { it.copy(phase = if (prefs.wakeEnabled) Phase.WAKE else Phase.IDLE) }
    }

    private fun say(r: Reply) {
        StateHub.update { it.copy(phase = Phase.SPEAKING, reply = r.text) }
        speaker.speak(r.text.take(600))
    }

    // ---------------------------------------------------------------- audio

    private fun openMic(): AudioRecord? {
        return try {
            val min = AudioRecord.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            val rec = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION, SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, SAMPLE_RATE)
            )
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release()
                null
            } else {
                rec.startRecording()
                rec
            }
        } catch (e: Exception) {
            null
        }
    }

    /** Listens for the wake phrase. Returns true when heard, false if stopped or the mic failed. */
    private fun waitForWake(model: Model): Boolean {
        val phrase = prefs.wakePhrase.lowercase().trim()
        val rec = openMic()
        if (rec == null) {
            prefs.wakeEnabled = false
            speaker.speak("I can't use the microphone. Please allow microphone access in the Nova app.")
            return false
        }
        val grammar = JSONArray(listOf(phrase, "[unk]")).toString()
        val recognizer = Recognizer(model, SAMPLE_RATE.toFloat(), grammar)
        val buf = ShortArray(2000) // ~125 ms
        try {
            while (running && requests.isEmpty() && prefs.wakeEnabled) {
                val n = rec.read(buf, 0, buf.size)
                if (n < 0) return false
                if (n == 0) continue
                val json = JSONObject(
                    if (recognizer.acceptWaveForm(buf, n)) recognizer.result else recognizer.partialResult
                )
                val heard = json.optString("text").ifEmpty { json.optString("partial") }
                if (heard.contains(phrase)) return true
            }
            return false
        } finally {
            rec.stop()
            rec.release()
            recognizer.close()
        }
    }

    /** Records one spoken command. Returns the text, or null if nothing was said. */
    private fun capture(model: Model, maxMs: Long = 12_000, noSpeechMs: Long = 5_000): String? {
        val rec = openMic()
        if (rec == null) {
            speaker.speak("I can't use the microphone. Please allow microphone access in the Nova app.")
            return null
        }
        val recognizer = Recognizer(model, SAMPLE_RATE.toFloat())
        val buf = ShortArray(2000)
        val start = SystemClock.elapsedRealtime()
        var spoke = false
        try {
            while (running) {
                val elapsed = SystemClock.elapsedRealtime() - start
                if (elapsed > maxMs) break
                if (!spoke && elapsed > noSpeechMs) return null
                val n = rec.read(buf, 0, buf.size)
                if (n < 0) break
                if (n == 0) continue
                if (recognizer.acceptWaveForm(buf, n)) {
                    val t = JSONObject(recognizer.result).optString("text").trim()
                    if (t.isNotEmpty()) return t
                } else {
                    val p = JSONObject(recognizer.partialResult).optString("partial")
                    if (p.isNotEmpty()) {
                        spoke = true
                        StateHub.update { it.copy(heard = p) }
                    }
                }
            }
            return JSONObject(recognizer.finalResult).optString("text").trim().ifEmpty { null }
        } finally {
            rec.stop()
            rec.release()
            recognizer.close()
        }
    }

    private fun beep() {
        if (!prefs.beep) return
        try {
            val t = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            t.startTone(ToneGenerator.TONE_PROP_ACK, 150)
            Thread.sleep(220)
            t.release()
        } catch (e: Exception) {
            // no beep, no problem
        }
    }

    // ---------------------------------------------------------------- wake lock

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "nova:listen").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (e: Exception) {
            // already released
        }
        wakeLock = null
    }
}
