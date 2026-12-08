package com.constructioncalculator.pro

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.view.ViewGroup

/** Wrapping row of chips (.help-toc : flex-wrap with a gap). */
class FlowLayout(context: Context, private val gap: Int) : ViewGroup(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec)
        var x = 0
        var y = 0
        var rowH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            c.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            if (x > 0 && x + c.measuredWidth > maxW) {
                x = 0; y += rowH + gap; rowH = 0
            }
            x += c.measuredWidth + gap
            rowH = Math.max(rowH, c.measuredHeight)
        }
        setMeasuredDimension(maxW, y + rowH)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxW = r - l
        var x = 0
        var y = 0
        var rowH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            if (x > 0 && x + c.measuredWidth > maxW) {
                x = 0; y += rowH + gap; rowH = 0
            }
            c.layout(x, y, x + c.measuredWidth, y + c.measuredHeight)
            x += c.measuredWidth + gap
            rowH = Math.max(rowH, c.measuredHeight)
        }
    }
}

/**
 * Box of a modal (.modal-content): width 90 % up to 420 dp, height up to a
 * share of the screen. The first child scrolls; the second (Fermer) stays
 * at the bottom, like the sticky button of the page.
 */
class CardLayout(context: Context, private val maxHeightShare: Float) : ViewGroup(context) {
    var footerGap = 0

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val parentW = MeasureSpec.getSize(widthMeasureSpec)
        val parentH = MeasureSpec.getSize(heightMeasureSpec)
        val w = Math.min((parentW * .9f).toInt(), dpi(420f))
        val maxH = (parentH * maxHeightShare).toInt()
        val innerW = w - paddingLeft - paddingRight
        var used = paddingTop + paddingBottom
        val footer = if (childCount > 1) getChildAt(1) else null
        if (footer != null) {
            footer.measure(MeasureSpec.makeMeasureSpec(innerW, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            used += footer.measuredHeight + footerGap
        }
        val body = getChildAt(0)
        body.measure(MeasureSpec.makeMeasureSpec(innerW, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec((maxH - used).coerceAtLeast(0), MeasureSpec.AT_MOST))
        setMeasuredDimension(w, used + body.measuredHeight)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val body = getChildAt(0)
        body.layout(paddingLeft, paddingTop, paddingLeft + body.measuredWidth, paddingTop + body.measuredHeight)
        if (childCount > 1) {
            val f = getChildAt(1)
            val y = paddingTop + body.measuredHeight + footerGap
            f.layout(paddingLeft, y, paddingLeft + f.measuredWidth, y + f.measuredHeight)
        }
    }
}

/** The two drawings of the guide (roof triangle and stair), from the page's SVG. */
@SuppressLint("ViewConstructor")
class DiagramView(context: Context, private val stair: Boolean, private val labelColor: Int) : View(context) {
    private val vw = 320f
    private val vh = if (stair) 160f else 150f
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = BOLD }
    private val path = Path()

    private val run = 0xFF2E9E4F.toInt()
    private val rise = 0xFFE53935.toInt()
    private val diag = 0xFF1E88E5.toInt()
    private val angle = 0xFFFFB300.toInt()
    private val stairC = 0xFFB07A3C.toInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = Math.min(MeasureSpec.getSize(widthMeasureSpec), dpi(340f))
        setMeasuredDimension(w, (w * vh / vw).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val s = width / vw
        canvas.save()
        canvas.scale(s, s)
        line.strokeWidth = 3f
        text.textSize = 11f

        fun ln(x1: Float, y1: Float, x2: Float, y2: Float, color: Int, dashed: Boolean = false) {
            line.color = color
            line.pathEffect = if (dashed) DashPathEffect(floatArrayOf(6f, 4f), 0f) else null
            canvas.drawLine(x1, y1, x2, y2, line)
        }
        fun label(t: String, x: Float, y: Float, color: Int = labelColor) {
            text.color = color
            canvas.drawText(t, x, y, text)
        }

        if (!stair) {
            ln(30f, 120f, 280f, 120f, run)
            ln(280f, 120f, 280f, 25f, rise)
            ln(30f, 120f, 280f, 25f, diag, true)
            line.color = angle
            line.pathEffect = null
            // Arc of the pitch angle: M70 120 A40 40 0 0 0 67 106
            val sweep = Math.toDegrees(Math.atan2(14.0, 37.0)).toFloat()
            canvas.drawArc(-10f, 80f, 70f, 160f, 0f, -sweep, false, line)
            label("RUN (course horizontale)", 150f, 140f, run)
            label("RISE", 288f, 78f, rise)
            label("DIAG (chevron)", 60f, 52f, diag)
            label("PITCH", 78f, 113f)
        } else {
            path.reset()
            path.moveTo(40f, 125f)
            var x = 40f
            var y = 125f
            for (i in 0 until 5) {
                x += 40f; path.lineTo(x, y)
                y -= 20f; path.lineTo(x, y)
            }
            path.lineTo(280f, 25f)
            line.color = stairC
            line.strokeWidth = 4f
            line.pathEffect = null
            canvas.drawPath(path, line)
            line.strokeWidth = 3f
            ln(25f, 125f, 25f, 25f, rise)
            ln(40f, 138f, 240f, 138f, run)
            ln(40f, 125f, 280f, 25f, diag, true)
            label("H", 4f, 80f, rise)
            label("RECUL TOTAL", 95f, 155f, run)
            label("LIMON", 112f, 62f, diag)
            label("G", 84f, 100f)
            label("R", 122f, 99f)
        }
        canvas.restore()
    }
}
