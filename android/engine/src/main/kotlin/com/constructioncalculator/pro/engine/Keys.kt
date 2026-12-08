package com.constructioncalculator.pro.engine

/**
 * One key, with the same attributes as the buttons of index.html
 * (class, data-action, data-value, data-unit, data-shift, data-sub).
 */
data class Key(
    val label: String,
    val cls: String,
    val action: String = "",
    val value: String? = null,
    val unit: String? = null,
    val shift: String? = null,
    val sub: String? = null,
    val subRight: Boolean = false
)

object Keys {
    val SHIFT = Key("SHIFT", "shift", action = "shift")

    /** Roof row: SHIFT then the five roof keys. */
    val ROOF = listOf(
        SHIFT,
        Key("Pitch", "roof", action = "pitch", shift = "prec8", sub = "1/8", subRight = true),
        Key("Rise", "roof", action = "rise", shift = "prec16", sub = "1/16", subRight = true),
        Key("Run", "roof", action = "run", shift = "prec32", sub = "1/32", subRight = true),
        Key("Diag", "roof", action = "diag"),
        Key("Hip/V", "roof", action = "hip")
    )

    /** Keypad: 7 rows of 5 keys. */
    val KEYPAD = listOf(
        Key("Stair", "tool", action = "stair"),
        Key("(", "op", value = "("),
        Key(")", "op", value = ")"),
        Key("⌫", "tool", action = "backspace"),
        Key("C", "danger", action = "clear", shift = "help", sub = "Aide"),

        Key("m", "unit", unit = "m", shift = "m2", sub = "m²"),
        Key("cm", "unit", unit = "cm", shift = "cm2", sub = "cm²"),
        Key("mm", "unit", unit = "mm", shift = "m3", sub = "m³"),
        Key("◄", "nav", action = "left"),
        Key("►", "nav", action = "right"),

        Key("Yds", "unit", unit = "yds"),
        Key("Feet", "unit", unit = "ft", shift = "feet2", sub = "feet²"),
        Key("Inch", "unit", unit = "in", shift = "feet3", sub = "feet³"),
        Key("/", "op", action = "fraction"),
        Key("Conv", "tool", action = "conv"),

        Key("cm³", "op", unit = "cm3"),
        Key("7", "num", value = "7"),
        Key("8", "num", value = "8"),
        Key("9", "num", value = "9"),
        Key("÷", "op", value = "÷"),

        Key("√x", "op", action = "sqrt", shift = "cbrt", sub = "³√x"),
        Key("4", "num", value = "4"),
        Key("5", "num", value = "5"),
        Key("6", "num", value = "6"),
        Key("×", "op", value = "×"),

        Key("inch²", "op", unit = "inch2", shift = "inch3", sub = "inch³"),
        Key("1", "num", value = "1"),
        Key("2", "num", value = "2"),
        Key("3", "num", value = "3"),
        Key("-", "op", value = "-"),

        Key("Ans", "tool", action = "ans"),
        Key("0", "num", value = "0"),
        Key(".", "num", value = "."),
        Key("=", "equal", action = "calculate"),
        Key("+", "op", value = "+")
    )

    /** Finds a key by its label (used by the tests). */
    fun byLabel(label: String): Key =
        (ROOF + KEYPAD).firstOrNull { it.label == label }
            ?: throw IllegalArgumentException("No key $label")
}
