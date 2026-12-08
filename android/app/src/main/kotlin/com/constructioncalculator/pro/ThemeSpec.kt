package com.constructioncalculator.pro

import android.graphics.Color

/** Background of one kind of key: one colour, or a gradient (135° or 180°). */
class KeyStyle(val colors: IntArray, val diagonal: Boolean, val fg: Int) {
    constructor(bg: Int, fg: Int) : this(intArrayOf(bg), false, fg)
}

/** The colours of one theme, taken from style.css. */
class ThemeSpec(
    val id: String,
    val panel: Int,
    val panelLight: Int,
    val accent: Int,
    val display: Int,
    val text: Int,
    val keys: Map<String, KeyStyle>,
    val keyBorder: Int = 0,
    val shadowBlur: Float = 16f,
    val shadowDy: Float = 6f,
    val shadowColor: Int = rgba(0, 0, 0, .35f),
    val logoColor: Int = accent,
    val mainColor: Int = Color.BLACK,
    val formulaColor: Int = 0xFF333333.toInt(),
    val subColor: Int = 0xFF444444.toInt(),
    val modalBg: Int = 0xFF222222.toInt(),
    val modalText: Int = text,
    val modalBorder: Int = 0,
    val historyBg: Int = panel,
    val helpTitle: Int = modalText,
    val sectionBg: Int = 0xFF1E272E.toInt(),
    val sectionText: Int = modalText,
    val sectionBorder: Int = 0xFFFFB300.toInt(),
    val sectionH3: Int = 0xFFFFB300.toInt(),
    val sectionP: Int = 0xFFDDDDDD.toInt(),
    val intro: Int = 0xFFDDDDDD.toInt(),
    val exampleBg: Int = 0xFF2F3640.toInt(),
    val exampleFg: Int = 0xFF00D2D3.toInt(),
    val exampleBorder: Int = 0xFF00D2D3.toInt(),
    val kbdBg: Int = 0xFF3A4652.toInt(),
    val kbdFg: Int = Color.WHITE,
    val kbdBorder: Int = rgba(255, 255, 255, .25f),
    val link: Int = 0xFF4FC3F7.toInt(),
    val coffeeFg: Int = 0xFFFFB300.toInt(),
    val coffeeBg: Int = rgba(255, 179, 0, .08f),
    val hr: Int = 0xFF444444.toInt(),
    val supportBg: Int = 0xFF2B2B2B.toInt(),
    val supportBorder: Int = 0xFFFF6B6B.toInt(),
    val legalBg: Int = 0xFF1B1B1B.toInt(),
    val legalText: Int = 0xFFDDDDDD.toInt(),
    val legalSummary: Int = 0xFFFFB300.toInt(),
    val horrorLogo: Boolean = false,
    val roundLogo: Boolean = false
) {
    val isLight get() = id == "light" || id == "rose"

    companion object {
        fun rgba(r: Int, g: Int, b: Int, a: Float) = Color.argb((a * 255 + .5f).toInt(), r, g, b)
        private fun c(hex: String) = Color.parseColor(hex)

        private fun keys(
            num: KeyStyle, op: KeyStyle, roof: KeyStyle, tool: KeyStyle, unit: KeyStyle,
            nav: KeyStyle, equal: KeyStyle, danger: KeyStyle,
            shift: KeyStyle = KeyStyle(c("#f1c40f"), Color.BLACK)
        ) = mapOf(
            "num" to num, "op" to op, "roof" to roof, "tool" to tool, "unit" to unit,
            "nav" to nav, "equal" to equal, "danger" to danger, "shift" to shift,
            "shiftActive" to KeyStyle(c("#e74c3c"), Color.WHITE)
        )

        private fun g(a: String, b: String, fg: Int) = KeyStyle(intArrayOf(c(a), c(b)), true, fg)
        private fun v(a: String, b: String, fg: Int) = KeyStyle(intArrayOf(c(a), c(b)), false, fg)
        private fun s(bg: String, fg: Int) = KeyStyle(c(bg), fg)
        private val W = Color.WHITE

        /** Same order as app.js: light, default, emerald, nature, horror, rose. */
        val ALL: List<ThemeSpec> by lazy {
            listOf(
                ThemeSpec(
                    "light", panel = W, panelLight = c("#eef2f6"), accent = c("#06829b"),
                    display = W, text = c("#111111"),
                    keys = keys(
                        num = s("#f7f8fa", c("#111111")), op = s("#4a4a4a", W), roof = s("#263238", W),
                        tool = s("#607d8b", W), unit = s("#dbeaf7", c("#112233")), nav = s("#3498db", W),
                        equal = s("#4db8ff", W), danger = s("#e53935", W)
                    ),
                    shadowBlur = 8f, shadowDy = 3f, shadowColor = rgba(0, 0, 0, .08f),
                    modalBg = W, modalText = c("#1e2a33"), historyBg = W,
                    sectionBg = c("#f1f5f8"), sectionText = c("#1e2a33"), sectionH3 = c("#b36b00"),
                    sectionP = c("#33424d"), intro = c("#33424d"),
                    exampleBg = W, exampleFg = c("#0b5f73"), exampleBorder = c("#06829b"),
                    kbdBg = W, kbdFg = c("#1e2a33"), kbdBorder = c("#b8c4ce"),
                    link = c("#0b6aa8"), coffeeFg = c("#8a5a00"), coffeeBg = rgba(255, 179, 0, .14f),
                    hr = c("#d5dde3"), supportBg = c("#f1f5f8"), legalBg = c("#f1f5f8"), legalText = c("#33424d")
                ),
                ThemeSpec(
                    "default", panel = c("#1e1e1e"), panelLight = c("#2b2b2b"), accent = c("#ffb300"),
                    display = c("#d4e4d0"), text = W,
                    keys = keys(
                        num = s("#eceff1", Color.BLACK), op = s("#424242", W), roof = s("#263238", W),
                        tool = s("#546e7a", W), unit = s("#37474f", W), nav = s("#2980b9", W),
                        equal = s("#ffb300", Color.BLACK), danger = s("#d32f2f", W)
                    )
                ),
                ThemeSpec(
                    "emerald", panel = rgba(17, 40, 36, .82f), panelLight = rgba(30, 55, 50, .88f),
                    accent = c("#00e08a"), display = c("#dffbf0"), text = c("#f3fff9"),
                    keys = keys(
                        num = s("#eefaf5", c("#071b17")), op = s("#2d2d2d", W), roof = s("#173630", c("#dffbf0")),
                        tool = s("#355e56", W), unit = s("#1e4b44", c("#c8fff0")), nav = s("#0ea67a", W),
                        equal = s("#00e08a", c("#071b17")), danger = s("#ff4d4d", W),
                        shift = s("#00d084", c("#071b17"))
                    ),
                    keyBorder = rgba(255, 255, 255, .04f), shadowBlur = 14f, shadowDy = 5f,
                    shadowColor = rgba(0, 0, 0, .25f),
                    modalBg = rgba(17, 40, 36, .95f), historyBg = rgba(17, 40, 36, .95f)
                ),
                ThemeSpec(
                    "nature", panel = rgba(20, 72, 84, .88f), panelLight = rgba(38, 104, 94, .90f),
                    accent = c("#49dcb1"), display = c("#dffaf2"), text = c("#f5fffd"),
                    keys = keys(
                        num = v("#eefdf8", "#d6f5ec", c("#15312a")), op = v("#445a64", "#2c3e46", W),
                        roof = g("#1c5b4d", "#2c786c", c("#f3fffd")), tool = g("#5fa9c9", "#3b8f8f", W),
                        unit = g("#8ee3cf", "#56c6d8", c("#073640")), nav = g("#3aaed8", "#4bcffa", W),
                        equal = g("#4de2b1", "#24c4a3", c("#08352d")), danger = s("#ff5e5e", W),
                        shift = g("#b7ff65", "#66e35b", c("#173b1f"))
                    ),
                    keyBorder = rgba(255, 255, 255, .08f), shadowBlur = 15f, shadowDy = 5f,
                    shadowColor = rgba(0, 0, 0, .22f),
                    modalBg = rgba(18, 70, 78, .95f), historyBg = rgba(18, 70, 78, .95f)
                ),
                ThemeSpec(
                    "horror", panel = c("#111111"), panelLight = c("#1a1a1a"), accent = c("#8b0000"),
                    display = c("#d8d8d0"), text = c("#f5f5f5"),
                    keys = keys(
                        num = s("#d7d7d7", Color.BLACK), op = s("#2a0000", W), roof = s("#141414", c("#f5f5f5")),
                        tool = s("#546e7a", W), unit = s("#1b1b1b", c("#d8d8d8")), nav = s("#2980b9", W),
                        equal = s("#a80000", W), danger = s("#ff0000", W),
                        shift = s("#5c0000", W)
                    ),
                    keyBorder = rgba(139, 0, 0, .25f), shadowBlur = 25f, shadowDy = 0f,
                    shadowColor = rgba(139, 0, 0, .35f),
                    logoColor = c("#ff2a2a"), horrorLogo = true
                ),
                ThemeSpec(
                    "rose", panel = rgba(255, 255, 255, .86f), panelLight = c("#ffe1ef"), accent = c("#e75480"),
                    display = c("#fff8fb"), text = c("#4a2334"),
                    keys = keys(
                        num = s("#ffffff", c("#4a2334")), op = s("#8e4565", W),
                        roof = g("#ba68c8", "#ec407a", W), tool = g("#f48fb1", "#ce93d8", W),
                        unit = g("#ffe0ef", "#f2d9ff", c("#6a1b45")), nav = g("#f06292", "#b388ff", W),
                        equal = g("#ff5c93", "#c77dff", W), danger = s("#d94b6a", W),
                        shift = g("#ffd166", "#ff8fab", c("#4a2334"))
                    ),
                    keyBorder = rgba(255, 255, 255, .55f), shadowBlur = 16f, shadowDy = 6f,
                    shadowColor = rgba(231, 84, 128, .18f),
                    logoColor = c("#c2185b"), mainColor = c("#4a2334"),
                    formulaColor = c("#8a5a6b"), subColor = c("#8a5a6b"),
                    modalBg = rgba(255, 248, 251, .96f), modalText = c("#4a2334"),
                    modalBorder = rgba(231, 84, 128, .25f), historyBg = rgba(255, 248, 251, .96f),
                    helpTitle = c("#c2185b"),
                    sectionBg = c("#fff0f6"), sectionText = c("#4a2334"), sectionBorder = c("#e75480"),
                    sectionH3 = c("#c2185b"), sectionP = c("#5c3245"), intro = c("#5c3245"),
                    exampleBg = c("#fff8fb"), exampleFg = c("#9c2756"), exampleBorder = c("#e75480"),
                    kbdBg = W, kbdFg = c("#1e2a33"), kbdBorder = c("#b8c4ce"),
                    supportBg = c("#fff0f6"), supportBorder = c("#e75480"),
                    legalBg = c("#fff0f6"), legalText = c("#5c3245"), legalSummary = c("#c2185b"),
                    roundLogo = true
                )
            )
        }
    }
}
