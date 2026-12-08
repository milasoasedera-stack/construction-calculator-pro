package com.constructioncalculator.pro.engine

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Number formatting that behaves like JavaScript. The web app relies on
 * toFixed(), parseFloat() and String(number), so the native app gives the
 * same text.
 */
object JsNumber {

    /** Number.prototype.toFixed(digits) */
    fun toFixed(x: Double, digits: Int): String {
        if (x.isNaN()) return "NaN"
        if (x.isInfinite()) return if (x > 0) "Infinity" else "-Infinity"
        if (Math.abs(x) >= 1e21) return toJsString(x)
        if (x < 0) return "-" + toFixed(-x, digits)
        return BigDecimal(x).setScale(digits, RoundingMode.HALF_UP).toPlainString()
    }

    /** parseFloat(Number(value).toFixed(decimals)).toString() */
    fun formatNumber(value: Double, decimals: Int = 2): String {
        val fixed = toFixed(value, decimals)
        val parsed = fixed.toDoubleOrNull() ?: return fixed
        return toJsString(parsed)
    }

    /** String(number) */
    fun toJsString(x: Double): String {
        if (x.isNaN()) return "NaN"
        if (x.isInfinite()) return if (x > 0) "Infinity" else "-Infinity"
        if (x == 0.0) return "0"
        val abs = Math.abs(x)
        if (abs < 1e21 && x == Math.floor(x)) {
            return BigDecimal(x).toPlainString()
        }
        val shortest = BigDecimal(java.lang.Double.toString(x))
        if (abs >= 1e-6 && abs < 1e21) {
            return shortest.stripTrailingZeros().toPlainString()
        }
        // Exponent form: 1e-7, 1.5e+21
        val stripped = shortest.stripTrailingZeros()
        val digits = stripped.unscaledValue().abs().toString()
        val exponent = digits.length - 1 - stripped.scale()
        val mantissa = if (digits.length == 1) digits else digits[0] + "." + digits.substring(1)
        val sign = if (x < 0) "-" else ""
        val expSign = if (exponent >= 0) "+" else "-"
        return sign + mantissa + "e" + expSign + Math.abs(exponent)
    }

    /** Math.round() */
    fun round(x: Double): Double = Math.floor(x + 0.5)
}
