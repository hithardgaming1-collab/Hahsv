package com.example.nova.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import com.example.nova.Palette

/**
 * One app icon with its name, drawn directly on the canvas (no nested views), so scrolling stays smooth.
 * Inside the app grid it is not clickable itself; the grid handles taps. In the dock it is clickable.
 */
class AppCellView(ctx: Context) : View(ctx) {
    private val density = resources.displayMetrics.density
    private var icon: Bitmap? = null
    private var label = ""
    private var shown = ""
    private var showLabel = true

    private val iconPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Palette.TEXT
        textAlign = Paint.Align.CENTER
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f, resources.displayMetrics)
    }
    private val pressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x28FFFFFF }
    private val dst = Rect()
    private val box = RectF()

    private fun dp(v: Int): Float = v * density

    fun bind(entry: AppEntry, labels: Boolean) {
        icon = entry.icon
        label = entry.label
        showLabel = labels
        shown = ""
        contentDescription = entry.label
        invalidate()
    }

    fun clear() {
        icon = null
        label = ""
        shown = ""
        contentDescription = null
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        shown = ""
    }

    override fun onDraw(canvas: Canvas) {
        val bmp = icon ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (isPressed) {
            box.set(dp(4), dp(4), w - dp(4), h - dp(4))
            canvas.drawRoundRect(box, dp(14), dp(14), pressPaint)
        }
        val size = bmp.width
        val left = ((w - size) / 2f).toInt()
        val top = if (showLabel) dp(8).toInt() else ((h - size) / 2f).toInt()
        dst.set(left, top, left + size, top + size)
        canvas.drawBitmap(bmp, null, dst, iconPaint)
        if (showLabel) {
            if (shown.isEmpty()) {
                shown = TextUtils.ellipsize(label, textPaint, w - dp(8), TextUtils.TruncateAt.END).toString()
            }
            canvas.drawText(shown, w / 2f, top + size + dp(17), textPaint)
        }
    }
}

class AppAdapter(private val ctx: Context) : BaseAdapter() {
    var items: List<AppEntry> = emptyList()
    var labels = true

    private val density = ctx.resources.displayMetrics.density
    private fun cellHeight() = ((if (labels) 90 else 72) * density).toInt()

    override fun getCount() = items.size
    override fun getItem(position: Int): Any = items[position]
    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val cell = (convertView as? AppCellView) ?: AppCellView(ctx)
        val height = cellHeight()
        val lp = cell.layoutParams
        if (lp == null) {
            cell.layoutParams = AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height)
        } else if (lp.height != height) {
            lp.height = height
        }
        cell.bind(items[position], labels)
        return cell
    }
}
