package com.example.nova

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

/** Registers Nova as a selectable "Digital assistant app" (power-button hold / assist gesture). */
class NovaInteractionService : VoiceInteractionService()

class NovaSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession = NovaSession(this)
}

/**
 * Android requires an assistant to declare a recognition service. Nova does its own listening
 * inside AssistantService, so this one just tells other apps it can't be used for dictation.
 */
class NovaRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        listener?.error(SpeechRecognizer.ERROR_CLIENT)
    }

    override fun onCancel(listener: Callback?) {}
    override fun onStopListening(listener: Callback?) {}
}

/** The small card that slides up when you hold the power button (or use the assist gesture). */
class NovaSession(private val ctx: Context) : VoiceInteractionSession(ctx) {
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var heard: TextView
    private lateinit var reply: TextView
    private var sawActive = false

    private val listener: (AssistantState) -> Unit = { s -> ui.post { render(s) } }

    override fun onCreateContentView(): View {
        val d = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(24), dp(20), dp(24), dp(32))
            val r = dp(24).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F2101820"))
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            setOnClickListener { hide() }
        }
        status = TextView(ctx).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#7FD6C2"))
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            gravity = Gravity.START
        }
        heard = TextView(ctx).apply {
            textSize = 22f
            setTextColor(Color.WHITE)
            setPadding(0, dp(10), 0, 0)
        }
        reply = TextView(ctx).apply {
            textSize = 16f
            setTextColor(Color.parseColor("#C9D3DC"))
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(status)
        root.addView(heard)
        root.addView(reply)
        return root
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        sawActive = false
        StateHub.add(listener)
        AssistantService.start(ctx, AssistantService.ACTION_LISTEN)
    }

    override fun onHide() {
        StateHub.remove(listener)
        ui.removeCallbacksAndMessages(null)
        super.onHide()
    }

    private fun render(s: AssistantState) {
        status.text = when (s.phase) {
            Phase.LISTENING -> "LISTENING…"
            Phase.THINKING -> "THINKING…"
            Phase.SPEAKING -> "NOVA"
            else -> "READY"
        }
        heard.text = s.heard
        reply.text = s.reply
        val active = s.phase == Phase.LISTENING || s.phase == Phase.THINKING || s.phase == Phase.SPEAKING
        if (active) {
            sawActive = true
        } else if (sawActive) {
            sawActive = false
            ui.postDelayed({ hide() }, 1500)
        }
    }
}
