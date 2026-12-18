package com.example.nova.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import com.example.nova.Palette
import com.example.nova.Phase
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Dark dragon-scale wallpaper. The scale pattern is drawn once into a tiny bitmap and tiled by the GPU,
 * and the view never redraws by itself, so it costs almost nothing.
 */
class DragonBackgroundView(ctx: Context) : View(ctx) {
    private val density = resources.displayMetrics.density
    private val tilePaint = Paint()
    private val shade = Paint()

    init {
        tilePaint.shader = BitmapShader(makeTile(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    /** Overlapping circles, each row half a circle lower and shifted: fish-scale / dragon-scale. */
    private fun makeTile(): Bitmap {
        val r = (14f * density).roundToInt().toFloat()
        val size = (2 * r).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Palette.BG)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0xFF0E1015.toInt()
        }
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * density
            color = 0xFF2A1612.toInt()
        }
        val ridge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = density
            color = 0xFF1B1210.toInt()
        }
        for (k in 0..2) {
            val cy = k * r
            val xs = if (k % 2 == 0) floatArrayOf(0f, 2 * r) else floatArrayOf(r)
            for (cx in xs) {
                c.drawCircle(cx, cy, r, fill)
                c.drawCircle(cx, cy, r, edge)
                c.drawCircle(cx, cy, r * 0.62f, ridge)
            }
        }
        return bmp
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        shade.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xB0000000.toInt(), 0x00000000, 0x00000000, 0xA0000000.toInt()),
            floatArrayOf(0f, 0.3f, 0.6f, 1f), Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPaint(tilePaint)
        canvas.drawPaint(shade)
    }
}

/** A soft ember glow rising from the bottom. Only its alpha is animated, which is nearly free. */
class EmberGlowView(ctx: Context) : View(ctx) {
    private val paint = Paint()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        paint.shader = RadialGradient(
            w / 2f, h.toFloat(), h * 0.62f,
            intArrayOf(0x70FF6A1F, 0x00FF6A1F), null, Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPaint(paint)
    }
}

/**
 * The dragon's eye. It is Nova's button: tap to talk. The slit pupil widens when Nova is listening,
 * narrows while it thinks, and the glow pulses while Nova is awake. Idle it is perfectly still.
 */
class DragonEyeView(ctx: Context) : View(ctx) {
    private val density = resources.displayMetrics.density

    var lite = false
        set(value) {
            field = value
            sync()
            invalidate()
        }

    private var phase = Phase.IDLE
    private var pupil = 0.14f
    private var pulse = 0f
    private var pulseAnim: ValueAnimator? = null
    private var pupilAnim: ValueAnimator? = null
    private var shownNow = false

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val irisPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pupilPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF120404.toInt() }
    private val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCFFFFFF.toInt() }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        color = Palette.EMBER
    }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        color = Palette.GOLD
    }
    private val lens = Path()
    private val oval = RectF()
    private var irisR = 0f

    init {
        isClickable = true
        contentDescription = "Talk to Nova"
    }

    private fun targetPupil(p: Phase) = when (p) {
        Phase.IDLE -> 0.14f
        Phase.WAKE -> 0.18f
        Phase.LISTENING -> 0.42f
        Phase.THINKING -> 0.10f
        Phase.SPEAKING -> 0.28f
    }

    fun setPhase(p: Phase) {
        if (p == phase) return
        phase = p
        val to = targetPupil(p)
        pupilAnim?.cancel()
        if (lite || !isAttachedToWindow) {
            pupil = to
        } else {
            val from = pupil
            pupilAnim = ValueAnimator.ofFloat(from, to).apply {
                duration = 220
                addUpdateListener {
                    pupil = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
        sync()
        invalidate()
    }

    private fun sync() {
        val want = !lite && shownNow && isAttachedToWindow && phase != Phase.IDLE
        if (want && pulseAnim == null) {
            pulseAnim = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 1000
                repeatMode = ValueAnimator.REVERSE
                repeatCount = ValueAnimator.INFINITE
                addUpdateListener {
                    pulse = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else if (!want && pulseAnim != null) {
            pulseAnim?.cancel()
            pulseAnim = null
            pulse = 0f
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        shownNow = windowVisibility == VISIBLE
        sync()
    }

    override fun onDetachedFromWindow() {
        shownNow = false
        sync()
        pupilAnim?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        shownNow = visibility == VISIBLE
        sync()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) / 2f
        val ew = r * 0.82f
        val eh = r * 0.40f
        irisR = eh * 1.02f

        lens.reset()
        lens.moveTo(cx - ew, cy)
        lens.cubicTo(cx - ew * 0.45f, cy - eh * 1.45f, cx + ew * 0.45f, cy - eh * 1.45f, cx + ew, cy)
        lens.cubicTo(cx + ew * 0.45f, cy + eh * 1.45f, cx - ew * 0.45f, cy + eh * 1.45f, cx - ew, cy)
        lens.close()

        glowPaint.shader = RadialGradient(cx, cy, r, intArrayOf(0xFFFF6A1F.toInt(), 0x00FF6A1F), null, Shader.TileMode.CLAMP)
        irisPaint.shader = RadialGradient(
            cx, cy, irisR,
            intArrayOf(0xFFFFE08A.toInt(), 0xFFFF9F1C.toInt(), 0xFFB3261E.toInt(), 0xFF3A0A0A.toInt()),
            floatArrayOf(0f, 0.35f, 0.75f, 1f), Shader.TileMode.CLAMP
        )
    }

    private fun glowLevel(): Float = when (phase) {
        Phase.IDLE -> 0.22f
        Phase.WAKE -> 0.32f + 0.12f * pulse
        Phase.LISTENING -> 0.70f + 0.30f * pulse
        Phase.THINKING -> 0.45f + 0.40f * pulse
        Phase.SPEAKING -> 0.50f + 0.30f * pulse
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f

        glowPaint.alpha = (255 * glowLevel()).toInt().coerceIn(0, 255)
        canvas.drawCircle(cx, cy, r, glowPaint)

        canvas.save()
        canvas.clipPath(lens)
        canvas.drawCircle(cx, cy, irisR, irisPaint)
        oval.set(cx - irisR * pupil, cy - irisR * 1.1f, cx + irisR * pupil, cy + irisR * 1.1f)
        canvas.drawOval(oval, pupilPaint)
        canvas.drawCircle(cx - irisR * 0.28f, cy - irisR * 0.34f, irisR * 0.12f, shinePaint)
        canvas.restore()

        canvas.drawPath(lens, outline)
        if (phase == Phase.LISTENING) {
            ring.alpha = (90 + 150 * pulse).toInt()
            canvas.drawCircle(cx, cy, r * 0.94f, ring)
        }
    }
}
