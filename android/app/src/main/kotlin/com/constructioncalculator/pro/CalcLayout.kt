package com.constructioncalculator.pro

import android.content.Context
import android.view.View
import android.view.ViewGroup

/** Equal cells, like the CSS grids .roof-row and .keypad. */
class GridBox(context: Context, private val cols: Int, private val rows: Int) : ViewGroup(context) {
    var gapX = 0
    var gapY = 0
    /** Fixed key height (desktop layout); 0 = share the height given. */
    var cellHeight = 0

    init {
        clipChildren = false
        clipToPadding = false
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = if (cellHeight > 0) rows * cellHeight + (rows - 1) * gapY else MeasureSpec.getSize(heightMeasureSpec)
        val cw = cellW(w)
        val ch = cellH(h)
        for (i in 0 until childCount) {
            getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY)
            )
        }
        setMeasuredDimension(w, h)
    }

    private fun cellW(w: Int) = ((w - (cols - 1) * gapX) / cols).coerceAtLeast(0)
    private fun cellH(h: Int) = ((h - (rows - 1) * gapY) / rows).coerceAtLeast(0)

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val w = r - l
        val h = b - t
        val cw = cellW(w)
        val ch = cellH(h)
        // Spread the remainder so the last column/row reaches the edge
        val extraX = w - (cols * cw + (cols - 1) * gapX)
        val extraY = h - (rows * ch + (rows - 1) * gapY)
        for (i in 0 until childCount) {
            val col = i % cols
            val row = i / cols
            val x = col * (cw + gapX) + col * extraX / cols
            val y = row * (ch + gapY) + row * extraY / rows
            getChildAt(i).layout(x, y, x + cw, y + ch)
        }
    }
}

/**
 * Places the four blocks of #app the way style.css does:
 *  - phone portrait: top bar, screen (at most 34 %), roof row, keypad filling the rest;
 *  - phone landscape: top bar / screen / roof row on the left, keypad on the right;
 *  - tablet: the 500 dp column of the desktop page, keys 62 dp high.
 */
class CalcLayout(
    context: Context,
    private val topbar: View,
    private val screen: View,
    private val roofRow: GridBox,
    private val keypad: GridBox
) : ViewGroup(context) {

    enum class Mode { PORTRAIT, LANDSCAPE, DESKTOP }

    var mode = Mode.PORTRAIT
        private set

    var onModeChanged: ((Mode, Boolean) -> Unit)? = null
    private var narrow = true
    private var applied = false

    /** Extra padding for the display cutout. */
    var insetL = 0; var insetT = 0; var insetR = 0; var insetB = 0

    init {
        clipChildren = false
        clipToPadding = false
        addView(topbar)
        addView(screen)
        addView(roofRow)
        addView(keypad)
    }

    private fun exactly(v: Int) = MeasureSpec.makeMeasureSpec(v.coerceAtLeast(0), MeasureSpec.EXACTLY)
    private fun atMost(v: Int) = MeasureSpec.makeMeasureSpec(v.coerceAtLeast(0), MeasureSpec.AT_MOST)
    private val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

    private fun pickMode(w: Int, h: Int) {
        val d = resources.displayMetrics.density
        val wDp = w / d
        val hDp = h / d
        val newMode = when {
            w > h && hDp <= 600 -> Mode.LANDSCAPE
            w <= h && wDp <= 600 -> Mode.PORTRAIT
            else -> Mode.DESKTOP
        }
        val newNarrow = wDp <= 480
        if (!applied || newMode != mode || newNarrow != narrow) {
            applied = true
            mode = newMode
            narrow = newNarrow
            onModeChanged?.invoke(mode, narrow)
        }
    }

    /** Tells the blocks their sizes for the mode (called before the first measure). */
    fun prepare(w: Int, h: Int) = pickMode(w, h)

    private val rects = Array(4) { IntArray(4) }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val W = MeasureSpec.getSize(widthMeasureSpec)
        val H = MeasureSpec.getSize(heightMeasureSpec)
        pickMode(W, H)

        when (mode) {
            Mode.PORTRAIT -> measurePortrait(W, H)
            Mode.LANDSCAPE -> measureLandscape(W, H)
            Mode.DESKTOP -> measureDesktop(W, H)
        }
        setMeasuredDimension(W, H)
    }

    private fun set(i: Int, l: Int, t: Int, w: Int, h: Int) {
        rects[i][0] = l; rects[i][1] = t; rects[i][2] = l + w; rects[i][3] = t + h
    }

    private fun measurePortrait(W: Int, H: Int) {
        val pad = dpi(6f)
        val gap = dpi(6f)
        val left = insetL + pad
        val top = insetT + pad
        val w = W - insetL - insetR - 2 * pad
        val h = H - insetT - insetB - 2 * pad

        topbar.measure(exactly(w), unspecified)
        val tbH = topbar.measuredHeight

        // .roof-row .key { height: clamp(36px, 6.2dvh, 56px) }
        val roofH = (H * .062f).toInt().coerceIn(dpi(36f), dpi(56f))

        screen.measure(exactly(w), atMost((h * .34f).toInt()))
        val scH = screen.measuredHeight

        val keypadH = h - tbH - scH - roofH - 3 * gap
        roofRow.measure(exactly(w), exactly(roofH))
        keypad.measure(exactly(w), exactly(keypadH))

        var y = top
        set(0, left, y, w, tbH); y += tbH + gap
        set(1, left, y, w, scH); y += scH + gap
        set(2, left, y, w, roofH); y += roofH + gap
        set(3, left, y, w, keypadH)
    }

    private fun measureLandscape(W: Int, H: Int) {
        val pad = dpi(6f)
        val gapX = dpi(10f)
        val gapY = dpi(6f)
        val left = insetL + pad
        val top = insetT + pad
        val w = W - insetL - insetR - 2 * pad
        val h = H - insetT - insetB - 2 * pad

        // grid-template-columns: minmax(0, 1fr) minmax(0, 1.3fr)
        val leftW = ((w - gapX) / 2.3f).toInt()
        val rightW = w - gapX - leftW

        topbar.measure(exactly(leftW), unspecified)
        val tbH = topbar.measuredHeight
        // .roof-row .key { height: clamp(30px, 11dvh, 46px) }
        val roofH = (H * .11f).toInt().coerceIn(dpi(30f), dpi(46f))
        val scH = h - tbH - roofH - 2 * gapY

        screen.measure(exactly(leftW), exactly(scH))
        roofRow.measure(exactly(leftW), exactly(roofH))
        keypad.measure(exactly(rightW), exactly(h))

        set(0, left, top, leftW, tbH)
        set(1, left, top + tbH + gapY, leftW, scH)
        set(2, left, top + tbH + gapY + scH + gapY, leftW, roofH)
        set(3, left + leftW + gapX, top, rightW, h)
    }

    private fun measureDesktop(W: Int, H: Int) {
        val pad = dpi(10f)
        val gap = dpi(12f)
        val avail = W - insetL - insetR - 2 * pad
        val w = Math.min(avail, dpi(500f))
        val left = insetL + pad + (avail - w) / 2
        var y = insetT + pad

        topbar.measure(exactly(w), unspecified)
        screen.measure(exactly(w), unspecified)

        // Keys are 62 px high; smaller if the column would not fit the screen
        val fixed = 2 * pad + insetT + insetB + topbar.measuredHeight + screen.measuredHeight +
            3 * gap + dpi(10f) + 6 * keypad.gapY
        val keyH = Math.min(dpi(62f), (H - fixed) / 8).coerceAtLeast(dpi(40f))
        roofRow.cellHeight = keyH
        keypad.cellHeight = keyH

        roofRow.measure(exactly(w), unspecified)
        keypad.measure(exactly(w), unspecified)

        set(0, left, y, w, topbar.measuredHeight); y += topbar.measuredHeight + gap
        set(1, left, y, w, screen.measuredHeight); y += screen.measuredHeight + gap
        // .roof-row { margin-bottom: 10px }
        set(2, left, y, w, roofRow.measuredHeight); y += roofRow.measuredHeight + dpi(10f) + gap
        set(3, left, y, w, keypad.measuredHeight)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val views = arrayOf(topbar, screen, roofRow, keypad)
        for (i in 0..3) views[i].layout(rects[i][0], rects[i][1], rects[i][2], rects[i][3])
    }
}
