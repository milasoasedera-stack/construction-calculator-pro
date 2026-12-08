package com.constructioncalculator.pro

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.text.Html
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ReplacementSpan
import android.text.style.URLSpan
import android.view.View
import android.widget.TextView
import org.xml.sax.XMLReader

/**
 * Small HTML for the guide and the About box: <strong>, <br>, <a>, and the
 * styles of the page: <kbd> (key), <code>, <dot> (numbered orange dot).
 */
object Rich {

    private class Mark(val tag: String)

    fun parse(context: Context, html: String, theme: ThemeSpec, onLink: ((String) -> Unit)? = null): Spanned {
        val handler = Html.TagHandler { opening, tag, output, _: XMLReader ->
            val t = tag.lowercase()
            if (t != "kbd" && t != "code" && t != "dot") return@TagHandler
            if (opening) {
                output.setSpan(Mark(t), output.length, output.length, Spannable.SPAN_MARK_MARK)
            } else {
                val marks = output.getSpans(0, output.length, Mark::class.java).filter { it.tag == t }
                val mark = marks.lastOrNull() ?: return@TagHandler
                val start = output.getSpanStart(mark)
                output.removeSpan(mark)
                if (start == output.length) return@TagHandler
                val span = when (t) {
                    "kbd" -> KbdSpan(context, theme)
                    "code" -> CodeSpan(context)
                    else -> DotSpan(context)
                }
                output.setSpan(span, start, output.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        @Suppress("DEPRECATION")
        val spanned = Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY, null, handler)
        val out = SpannableStringBuilder(spanned)
        // Trailing new lines added by <p>
        while (out.isNotEmpty() && out[out.length - 1] == '\n') out.delete(out.length - 1, out.length)

        for (u in out.getSpans(0, out.length, URLSpan::class.java)) {
            val s = out.getSpanStart(u)
            val e = out.getSpanEnd(u)
            val url = u.url
            out.removeSpan(u)
            out.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) {
                    if (onLink != null) onLink(url)
                }
                override fun updateDrawState(ds: TextPaint) {
                    ds.color = theme.link
                    ds.isFakeBoldText = true
                    ds.isUnderlineText = url.startsWith("#")
                }
            }, s, e, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return out
    }

    /** Sets rich text on a TextView and makes its links clickable. */
    fun TextView.setRich(context: Context, html: String, theme: ThemeSpec, onLink: ((String) -> Unit)? = null) {
        text = parse(context, html, theme, onLink)
        if (html.contains("<a ")) {
            movementMethod = LinkMovementMethod.getInstance()
            highlightColor = Color.TRANSPARENT
        }
    }

    /** .help-document kbd : a small key, border-bottom 3px. */
    private class KbdSpan(context: Context, private val theme: ThemeSpec) : ReplacementSpan() {
        private val d = context.resources.displayMetrics.density
        private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = rem(.8f) * d
            typeface = BOLD
        }
        private val box = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()
        private val padX = 6 * d
        private val margin = 1 * d
        private val boxH = rem(.8f) * 1.5f * d + 2 * d + 4 * d

        private fun inner(text: CharSequence, start: Int, end: Int) =
            Math.max(paint.measureText(text, start, end) + 2 * padX + 2 * d, rem(.8f) * 1.6f * d + 2 * padX)

        override fun getSize(p: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            if (fm != null) {
                val pfm = p.fontMetricsInt
                val center = (pfm.ascent + pfm.descent) / 2
                fm.ascent = Math.min(pfm.ascent, (center - boxH / 2 - margin).toInt())
                fm.descent = Math.max(pfm.descent, (center + boxH / 2 + margin).toInt())
                fm.top = Math.min(pfm.top, fm.ascent)
                fm.bottom = Math.max(pfm.bottom, fm.descent)
            }
            return (inner(text, start, end) + 2 * margin).toInt()
        }

        override fun draw(c: Canvas, text: CharSequence, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, p: Paint) {
            val w = inner(text, start, end)
            val pfm = p.fontMetrics
            val center = y + (pfm.ascent + pfm.descent) / 2
            r.set(x + margin, center - boxH / 2, x + margin + w, center + boxH / 2)
            box.color = theme.kbdBorder
            c.drawRoundRect(r, 6 * d, 6 * d, box)
            box.color = theme.kbdBg
            r.set(r.left + d, r.top + d, r.right - d, r.bottom - 3 * d)
            c.drawRoundRect(r, 5 * d, 5 * d, box)
            paint.color = theme.kbdFg
            val tw = paint.measureText(text, start, end)
            val fm = paint.fontMetrics
            val baseline = r.centerY() - (fm.ascent + fm.descent) / 2
            c.drawText(text, start, end, r.centerX() - tw / 2, baseline, paint)
        }
    }

    /** .help-document code */
    private class CodeSpan(context: Context) : ReplacementSpan() {
        private val d = context.resources.displayMetrics.density
        private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = rem(.85f) * d }
        private val box = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(51, 127, 127, 127) }
        private val r = RectF()

        override fun getSize(p: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            if (fm != null) p.getFontMetricsInt(fm)
            return (paint.measureText(text, start, end) + 8 * d).toInt()
        }

        override fun draw(c: Canvas, text: CharSequence, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, p: Paint) {
            paint.color = p.color
            val fm = paint.fontMetrics
            r.set(x, y + fm.ascent, x + paint.measureText(text, start, end) + 8 * d, y + fm.descent)
            c.drawRoundRect(r, 4 * d, 4 * d, box)
            c.drawText(text, start, end, x + 4 * d, y.toFloat(), paint)
        }
    }

    /** .step-dot : number in an orange circle. */
    private class DotSpan(context: Context) : ReplacementSpan() {
        private val d = context.resources.displayMetrics.density
        private val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = rem(.75f) * d
            typeface = BOLD
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
        }
        private val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#ff5722") }
        private val size = rem(.75f) * 1.4f * d

        override fun getSize(p: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            if (fm != null) p.getFontMetricsInt(fm)
            return size.toInt()
        }

        override fun draw(c: Canvas, text: CharSequence, start: Int, end: Int, x: Float, top: Int, y: Int, bottom: Int, p: Paint) {
            val pfm = p.fontMetrics
            val cy = y + (pfm.ascent + pfm.descent) / 2
            c.drawCircle(x + size / 2, cy, size / 2, circle)
            val fm = paint.fontMetrics
            c.drawText(text, start, end, x + size / 2, cy - (fm.ascent + fm.descent) / 2, paint)
        }
    }
}
