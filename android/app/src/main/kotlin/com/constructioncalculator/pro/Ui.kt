package com.constructioncalculator.pro

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.View
import android.widget.TextView

/** 1 CSS px = 1 dp; 1 rem = 16 dp. */
fun Context.dp(v: Float): Float = v * resources.displayMetrics.density
fun Context.dpi(v: Float): Int = (v * resources.displayMetrics.density + .5f).toInt()
fun View.dp(v: Float): Float = context.dp(v)
fun View.dpi(v: Float): Int = context.dpi(v)
fun rem(v: Float) = v * 16f

fun TextView.sizeDp(v: Float) = setTextSize(TypedValue.COMPLEX_UNIT_DIP, v)

val BOLD: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
val BLACK_WEIGHT: Typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
val MONO_BOLD: Typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)

/**
 * Rounded box like the CSS boxes of the app: fill, optional 1px border,
 * optional left border (solid or dashed, like .help-section and .example-box).
 */
class BoxDrawable(
    private val fill: Int,
    private val radius: Float,
    private val border: Int = 0,
    private val borderWidth: Float = 0f,
    private val leftColor: Int = 0,
    private val leftWidth: Float = 0f,
    private val leftDashed: Boolean = false,
    private val dash: Float = 0f
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        rect.set(b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat())
        paint.style = Paint.Style.FILL
        paint.pathEffect = null
        paint.color = fill
        canvas.drawRoundRect(rect, radius, radius, paint)

        if (leftWidth > 0 && leftColor != 0) {
            path.reset()
            path.addRoundRect(rect, radius, radius, Path.Direction.CW)
            canvas.save()
            canvas.clipPath(path)
            paint.color = leftColor
            if (leftDashed) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = leftWidth
                paint.pathEffect = DashPathEffect(floatArrayOf(dash, dash), 0f)
                val x = rect.left + leftWidth / 2
                canvas.drawLine(x, rect.top, x, rect.bottom, paint)
            } else {
                canvas.drawRect(rect.left, rect.top, rect.left + leftWidth, rect.bottom, paint)
            }
            canvas.restore()
        }

        if (borderWidth > 0 && border != 0) {
            paint.style = Paint.Style.STROKE
            paint.pathEffect = null
            paint.strokeWidth = borderWidth
            paint.color = border
            val h = borderWidth / 2
            rect.inset(h, h)
            canvas.drawRoundRect(rect, radius - h, radius - h, paint)
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

/** The page background of each theme (body background in style.css). */
class ThemeBackground(private val themeId: String) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var shaders: List<Shader> = emptyList()
    private var solid = 0

    override fun onBoundsChange(b: android.graphics.Rect) {
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        val diag = Math.hypot(w.toDouble(), h.toDouble()).toFloat().coerceAtLeast(1f)
        fun c(s: String) = Color.parseColor(s)
        solid = 0
        shaders = when (themeId) {
            "light" -> { solid = c("#f3f5f7"); emptyList() }
            "emerald" -> listOf(
                RadialGradient(0f, 0f, diag, intArrayOf(c("#0d332c"), c("#071b17"), c("#071b17")),
                    floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
            )
            "nature" -> listOf(
                LinearGradient(0f, 0f, 0f, h,
                    intArrayOf(c("#6dcff6"), c("#4bb6d6"), c("#237a57"), c("#163d2e")),
                    floatArrayOf(0f, .2f, .58f, 1f), Shader.TileMode.CLAMP)
            )
            "horror" -> listOf(
                RadialGradient(w / 2, h / 2, diag / 2, intArrayOf(c("#240000"), c("#090909"), c("#000000")),
                    floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
            )
            "rose" -> listOf(
                LinearGradient(0f, 0f, 0f, h, intArrayOf(c("#fff6fa"), c("#ffe9f3"), c("#f4e9ff")),
                    floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP),
                RadialGradient(w, h, diag * .35f, intArrayOf(c("#d9c6ff"), 0x00d9c6ff),
                    null, Shader.TileMode.CLAMP),
                RadialGradient(0f, 0f, diag * .35f, intArrayOf(c("#ffd6e8"), 0x00ffd6e8),
                    null, Shader.TileMode.CLAMP)
            )
            else -> { solid = c("#121212"); emptyList() }
        }
    }

    override fun draw(canvas: Canvas) {
        if (solid != 0) {
            canvas.drawColor(solid)
            return
        }
        for (s in shaders) {
            paint.shader = s
            canvas.drawRect(bounds, paint)
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}
