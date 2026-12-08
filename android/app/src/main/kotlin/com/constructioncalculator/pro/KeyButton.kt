package com.constructioncalculator.pro

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import com.constructioncalculator.pro.engine.Key

/**
 * One key of the calculator, drawn by hand (no Button, no background
 * drawable): rounded box, shadow, label, and the small SHIFT label
 * (data-sub) at the top.
 */
@SuppressLint("ViewConstructor")
class KeyButton(context: Context, val key: Key, private val onPress: (Key) -> Unit) : View(context) {

    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#06829b")
        typeface = BOLD
    }
    private val rect = RectF()

    private var style: KeyStyle = KeyStyle(Color.GRAY, Color.WHITE)
    private var borderColor = 0
    private var shadowBlur = 0f
    private var shadowDy = 0f
    private var shadowColor = 0
    private var glow = false

    /** Text size of the label and of the small label, and top of the small label (dp). */
    var labelSize = 16f
    var subSize = 14.4f
    var subTop = 2f

    /** Small label underlined: active fraction precision. */
    var precisionActive = false
        set(v) { field = v; invalidate() }

    /** SHIFT key lit. */
    var active = false
        set(v) { field = v; invalidate() }

    /** .shift-btn has border-radius 8px and its own relief shadow (0 3px 0 #8a6d00). */
    private val radius get() = dp(if (key.cls == "shift") 8f else 12f)
    private var shiftRelief = false

    init {
        isClickable = true
        isFocusable = true
        contentDescription = key.label
    }

    fun applyTheme(theme: ThemeSpec) {
        style = theme.keys[key.cls] ?: theme.keys.getValue("op")
        borderColor = theme.keyBorder
        shadowBlur = theme.shadowBlur
        shadowDy = theme.shadowDy
        shadowColor = theme.shadowColor
        glow = theme.id == "horror" && key.cls == "equal"
        // Themes that restyle .key's shadow also replace the SHIFT relief
        shiftRelief = key.cls == "shift" && (theme.id == "default" || theme.id == "horror")
        updateShader()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = updateShader()

    private fun currentStyle(): KeyStyle =
        if (key.cls == "shift" && active) KeyStyle(Color.parseColor("#e74c3c"), Color.WHITE) else style

    private fun updateShader() {
        val s = currentStyle()
        boxPaint.shader = if (s.colors.size > 1 && width > 0) {
            if (s.diagonal) LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), s.colors, null, Shader.TileMode.CLAMP)
            else LinearGradient(0f, 0f, 0f, height.toFloat(), s.colors, null, Shader.TileMode.CLAMP)
        } else null
        boxPaint.color = s.colors[0]
    }

    override fun onDraw(canvas: Canvas) {
        updateShader()
        val s = currentStyle()
        rect.set(0f, 0f, width.toFloat(), height.toFloat())

        if (shiftRelief) {
            borderPaint.style = Paint.Style.FILL
            borderPaint.color = Color.parseColor("#8a6d00")
            rect.offset(0f, dp(3f))
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
            rect.offset(0f, -dp(3f))
        } else if (Build.VERSION.SDK_INT >= 28 && shadowColor != 0) {
            // Shadow (box-shadow), drawn by the GPU from Android 9
            boxPaint.setShadowLayer(dp(shadowBlur) / 2f, 0f, dp(shadowDy), shadowColor)
        }
        if (glow && Build.VERSION.SDK_INT >= 28) {
            boxPaint.setShadowLayer(dp(15f) / 2f, 0f, 0f, Color.argb(89, 255, 0, 0))
        }
        canvas.drawRoundRect(rect, radius, radius, boxPaint)
        boxPaint.clearShadowLayer()

        if (borderColor != 0) {
            borderPaint.style = Paint.Style.STROKE
            borderPaint.strokeWidth = dp(1f)
            borderPaint.color = borderColor
            val h = dp(.5f)
            rect.inset(h, h)
            canvas.drawRoundRect(rect, radius - h, radius - h, borderPaint)
        }

        // Label
        textPaint.color = s.fg
        textPaint.textSize = dp(labelSize)
        textPaint.typeface = if (key.cls == "shift") BLACK_WEIGHT else BOLD
        val fm = textPaint.fontMetrics
        val baseline = height / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(key.label, width / 2f, baseline, textPaint)

        // SHIFT label (::before { content: attr(data-sub) })
        val sub = key.sub ?: return
        subPaint.textSize = dp(subSize)
        subPaint.isUnderlineText = key.subRight && precisionActive
        subPaint.alpha = if (key.subRight && !precisionActive) 191 else 255
        val sfm = subPaint.fontMetrics
        val lineHeight = sfm.descent - sfm.ascent
        val subBaseline = dp(subTop) + (subPaint.fontSpacing - lineHeight) / 2f - sfm.ascent
        if (key.subRight) {
            subPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(sub, width - dp(7f), subBaseline, subPaint)
        } else {
            subPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(sub, width / 2f, subBaseline, subPaint)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                animate().scaleX(.95f).scaleY(.95f).setDuration(150).start()
                return true
            }
            MotionEvent.ACTION_UP -> {
                animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                if (event.x in 0f..width.toFloat() && event.y in 0f..height.toFloat()) performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                animate().scaleX(1f).scaleY(1f).setDuration(150).start()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        onPress(key)
        return true
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.Button"
    }
}
