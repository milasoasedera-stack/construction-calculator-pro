package com.constructioncalculator.pro

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * The main line of the screen (#mainDisplay): text before the cursor,
 * the blinking 3px cursor, text after it. Right-aligned; when the text is
 * wider than the screen the cursor is kept in view (scrollIntoView center),
 * and it can be dragged sideways. Long results (.long-result) are shown
 * smaller, on several lines.
 */
class MainDisplayView(context: Context) : View(context) {

    private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = MONO_BOLD }
    private val cursorPaint = Paint().apply { color = Color.BLACK }

    private var before = "0"
    private var after = ""
    private var long = false
    private var layout: StaticLayout? = null
    private var layoutWidth = -1

    /** font-size of .main-display and of .main-display.long-result (dp). */
    var normalSize = rem(1.8f)
    var longSize = rem(1.2f)
    var textColor = Color.BLACK
        set(v) { field = v; invalidate() }

    private val cursorW get() = dp(3f)
    private val cursorH get() = dp(rem(2.1f))
    private val cursorMargin get() = dp(2f)

    private var scrollX0 = 0f
    private var userScroll: Float? = null
    private var cursorAlpha = 1f

    private val blink = ValueAnimator.ofFloat(1f, 0f).apply {
        duration = 400
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { cursorAlpha = it.animatedValue as Float; invalidate() }
    }

    fun set(beforeText: String, afterText: String, longResult: Boolean) {
        if (beforeText == before && afterText == after && longResult == long) return
        before = beforeText
        after = afterText
        long = longResult
        userScroll = null
        layout = null
        requestLayout()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        blink.start()
    }

    override fun onDetachedFromWindow() {
        blink.cancel()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) { if (!blink.isStarted) blink.start() } else blink.cancel()
    }

    private fun longLayout(width: Int): StaticLayout {
        val l = layout
        if (l != null && layoutWidth == width) return l
        paint.textSize = dp(longSize)
        val avail = (width - (cursorW + 2 * cursorMargin).toInt()).coerceAtLeast(1)
        val text = before + after
        @Suppress("DEPRECATION")
        val built = if (android.os.Build.VERSION.SDK_INT >= 23) {
            StaticLayout.Builder.obtain(text, 0, text.length, paint, avail)
                .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                .setLineSpacing(0f, 1f)
                .setIncludePad(false)
                .build()
        } else {
            StaticLayout(text, paint, avail, Layout.Alignment.ALIGN_OPPOSITE, 1f, 0f, false)
        }
        layout = built
        layoutWidth = width
        return built
    }

    private fun longLineHeight() = dp(longSize) * 1.4f

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val h: Float = if (long) {
            val l = longLayout(width)
            val lh = longLineHeight()
            l.lineCount * lh + Math.max(0f, cursorH - lh)
        } else {
            paint.textSize = dp(normalSize)
            Math.max(paint.fontSpacing, cursorH)
        }
        setMeasuredDimension(width, resolveSize(Math.ceil(h.toDouble()).toInt(), heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        paint.color = textColor
        cursorPaint.alpha = (cursorAlpha * 255).toInt()

        if (long) {
            drawLong(canvas)
            return
        }

        paint.textSize = dp(normalSize)
        val wBefore = paint.measureText(before)
        val wAfter = paint.measureText(after)
        val cursorBox = cursorW + 2 * cursorMargin
        val content = wBefore + cursorBox + wAfter
        val w = width.toFloat()

        val x0 = if (content <= w) {
            w - content
        } else {
            val auto = (w / 2 - (wBefore + cursorBox / 2)).coerceIn(w - content, 0f)
            (userScroll ?: auto).coerceIn(w - content, 0f)
        }
        scrollX0 = x0

        val fm = paint.fontMetrics
        val mid = height / 2f
        val baseline = mid - (fm.ascent + fm.descent) / 2f
        canvas.drawText(before, x0, baseline, paint)
        val cx = x0 + wBefore + cursorMargin
        canvas.drawRect(cx, mid - cursorH / 2, cx + cursorW, mid + cursorH / 2, cursorPaint)
        canvas.drawText(after, cx + cursorW + cursorMargin, baseline, paint)
    }

    private fun drawLong(canvas: Canvas) {
        val l = longLayout(width)
        paint.textSize = dp(longSize)
        val lh = longLineHeight()
        val fm = paint.fontMetrics
        val extra = Math.max(0f, cursorH - lh)
        val cursorBox = cursorW + 2 * cursorMargin
        for (i in 0 until l.lineCount) {
            val top = i * lh + if (i == l.lineCount - 1) extra / 2 else 0f
            val baseline = top + lh / 2 - (fm.ascent + fm.descent) / 2
            val start = l.getLineStart(i)
            var end = l.getLineEnd(i)
            val text = l.text
            while (end > start && text[end - 1] == ' ') end--
            val line = text.subSequence(start, end).toString()
            val lw = paint.measureText(line)
            val isLast = i == l.lineCount - 1
            val right = width - if (isLast) cursorBox else 0f
            canvas.drawText(line, right - lw, baseline, paint)
            if (isLast) {
                val mid = top + lh / 2
                val cx = width - cursorBox + cursorMargin
                canvas.drawRect(cx, mid - cursorH / 2, cx + cursorW, mid + cursorH / 2, cursorPaint)
            }
        }
    }

    // Sideways drag when the line is wider than the screen (overflow-x: auto)
    private var lastX = 0f

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (long) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { lastX = event.x; parent?.requestDisallowInterceptTouchEvent(true); return true }
            MotionEvent.ACTION_MOVE -> {
                userScroll = scrollX0 + (event.x - lastX)
                lastX = event.x
                invalidate()
                return true
            }
        }
        return true
    }
}
