package com.example.nova

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Text-to-speech using the phone's own TTS engine (offline voices work without internet). */
class Speaker(context: Context, private val prefs: Prefs) {
    private val ready = CountDownLatch(1)

    @Volatile
    private var ok = false
    private var configured = false

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ok = status == TextToSpeech.SUCCESS
        ready.countDown()
    }

    @Synchronized
    private fun configure() {
        if (configured || !ok) return
        val r = tts.setLanguage(Locale("en", "IN"))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US)
        }
        configured = true
    }

    /** Speaks and blocks until done (or [maxWaitSec] passes). Call from a background thread. */
    fun speak(text: String, maxWaitSec: Long = 60) {
        if (text.isBlank()) return
        ready.await(5, TimeUnit.SECONDS)
        if (!ok) return
        configure()
        tts.setSpeechRate(prefs.speechRate)
        val id = UUID.randomUUID().toString()
        val done = CountDownLatch(1)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { done.countDown() }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { done.countDown() }
            override fun onError(utteranceId: String?, errorCode: Int) { done.countDown() }
            override fun onStop(utteranceId: String?, interrupted: Boolean) { done.countDown() }
        })
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        done.await(maxWaitSec, TimeUnit.SECONDS)
    }

    fun stop() {
        if (ok) tts.stop()
    }

    fun shutdown() {
        try {
            tts.stop()
            tts.shutdown()
        } catch (e: Exception) {
            // already gone
        }
    }
}
