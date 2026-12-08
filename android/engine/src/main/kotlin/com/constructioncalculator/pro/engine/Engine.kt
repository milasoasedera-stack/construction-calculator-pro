package com.constructioncalculator.pro.engine

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryItem(val exp: String, val res: String, val date: String)

/**
 * The calculator: a direct port of app.js (blocks 1 to 6) without the page.
 * The screen reads [formula], [currentInput] / [cursorIndex] and [sub]
 * after each [press].
 */
class Engine {

    interface Listener {
        fun onOpenHelp() {}
        fun onHistoryChanged() {}
    }

    var listener: Listener? = null

    /** Date shown in the history, like toLocaleString("fr-CA"). */
    var clock: () -> String = {
        SimpleDateFormat("yyyy-MM-dd HH 'h' mm 'min' ss 's'", Locale.CANADA_FRENCH).format(Date())
    }

    // ---- State (same names as app.js) ----
    var currentInput = "0"
        private set
    var cursorIndex = 1
        private set
    var backupInputOnCrash = ""
    var isCalculated = false
    var fractionPrecision = 16
        private set
    var isShiftActive = false
        private set
    var isConvActive = false
        private set
    var lastResultValue = 0.0
    var lastResultDimensions = 0

    var formula = "0"
    var sub = "Prêt"

    var pitch: Double? = null
    var rise: Double? = null
    var run: Double? = null
    var diagonal: Double? = null

    val history = ArrayList<HistoryItem>()

    /** Same test as updateDisplay(): a long result is shown smaller, on several lines. */
    val isLongResult get() = isCalculated && currentInput.length > 16

    /** Text before / after the cursor, as updateDisplay() splits it. */
    val beforeCursor get() = if (isCalculated) currentInput else slice(currentInput, 0, cursorIndex)
    val afterCursor get() = if (isCalculated) "" else slice(currentInput, cursorIndex)

    fun restore(input: String, cursor: Int, lastValue: Double, lastDims: Int, precision: Int) {
        currentInput = input
        cursorIndex = cursor.coerceIn(0, input.length)
        lastResultValue = lastValue
        lastResultDimensions = lastDims
        fractionPrecision = if (precision == 8 || precision == 16 || precision == 32) precision else 16
    }

    // =========================================================
    //  Bloc 1/6 — affichage
    // =========================================================

    /** String.prototype.slice for non-negative indexes (clamped like JS). */
    private fun slice(s: String, start: Int, end: Int = s.length): String {
        val a = start.coerceIn(0, s.length)
        val b = end.coerceIn(a, s.length)
        return s.substring(a, b)
    }

    private fun formatNumber(value: Double, decimals: Int = 2) = JsNumber.formatNumber(value, decimals)

    private fun applyFractionPrecision(den: Int) {
        fractionPrecision = den
        if (isCalculated && lastResultDimensions == 1 && parseToInches(currentInput) != null) {
            currentInput = decimalToImperial(lastResultValue)
            cursorIndex = currentInput.length
        }
        sub = "Arrondi des fractions : 1/$den\""
    }

    private fun setShift(active: Boolean) { isShiftActive = active }
    private fun setConv(active: Boolean) { isConvActive = active }

    private fun isErrorText(text: String) = text == "Erreur" || text == "Syntaxe invalide"

    private fun showError(message: String) {
        if (!isErrorText(currentInput)) backupInputOnCrash = currentInput
        currentInput = "Erreur"
        sub = message
        isCalculated = true
    }

    // =========================================================
    //  Bloc 2/6 — touches, SHIFT, Conv, curseur, saisie
    // =========================================================

    private fun insertAtCursor(textToInsert: String) {
        if (currentInput == "0" && textToInsert != ".") {
            currentInput = textToInsert
            cursorIndex = textToInsert.length
        } else {
            val left = slice(currentInput, 0, cursorIndex)
            val right = slice(currentInput, cursorIndex)
            currentInput = left + textToInsert + right
            cursorIndex = left.length + textToInsert.length
        }
        isCalculated = false
    }

    private fun clearAll() {
        currentInput = "0"
        backupInputOnCrash = ""
        cursorIndex = 1
        isCalculated = false
        setShift(false)
        setConv(false)
        pitch = null; rise = null; run = null; diagonal = null
        sub = "Prêt"
        formula = "0"
    }

    private val tokens = listOf(
        " ( ", " ) ",
        "feet²", "feet³", "inch²", "inch³",
        "cm²", "cm³", "m²", "m³", "yd²", "yd³",
        "Ans", "mm", "cm", "yd"
    )

    private fun tokenLengthBefore(text: String, pos: Int): Int {
        val left = slice(text, 0, pos)
        for (token in tokens) {
            if (left.endsWith(token)) {
                var len = token.length
                while (token.trim() == token && pos - len - 1 in left.indices && left[pos - len - 1] == ' ') len++
                return len
            }
        }
        return if (pos > 0) 1 else 0
    }

    private fun tokenLengthAfter(text: String, pos: Int): Int {
        var start = pos
        while (start < text.length && text[start] == ' ' &&
            !text.startsWith(" ( ", start) && !text.startsWith(" ) ", start)) start++
        for (token in tokens) {
            if (text.startsWith(token, start)) return start - pos + token.length
        }
        return if (pos < text.length) 1 else 0
    }

    private val reOpenFractionEnd = Regex("\u00A0\\d+/$")
    private val reFeetZeroFraction = Regex("'0\u00A0(\\d+)/$")
    private val reFractionEnd = Regex("\u00A0(\\d+)/$")

    private fun backspace() {
        var left = slice(currentInput, 0, cursorIndex)
        val right = slice(currentInput, cursorIndex)

        if (reOpenFractionEnd.containsMatchIn(left)) {
            // 4 1/  =>  4"1
            left = left.replaceFirst(reFeetZeroFraction, "'\$1")
                .replaceFirst(reFractionEnd, "\"\$1")
        } else {
            left = left.substring(0, left.length - tokenLengthBefore(left, left.length))
        }

        currentInput = left + right
        cursorIndex = left.length
        if (currentInput == "") {
            currentInput = "0"
            cursorIndex = 1
        }
        isCalculated = false
    }

    private fun moveCursorLeft() {
        cursorIndex -= tokenLengthBefore(currentInput, cursorIndex)
        if (cursorIndex < 0) cursorIndex = 0
        isCalculated = false
    }

    private fun moveCursorRight() {
        cursorIndex += tokenLengthAfter(currentInput, cursorIndex)
        if (cursorIndex > currentInput.length) cursorIndex = currentInput.length
        isCalculated = false
    }

    private val reClosableFraction = Regex("\u00A0\\d+/\\d+$")

    private fun closeOpenFraction() {
        val left = slice(currentInput, 0, cursorIndex)
        if (reClosableFraction.containsMatchIn(left)) {
            currentInput = left + "\"" + slice(currentInput, cursorIndex)
            cursorIndex++
        }
    }

    private fun insertUnit(unit: String) {
        val mapped = when (unit) {
            "ft", "feet" -> "'"
            "in", "inch" -> "\""
            "m" -> "m"
            "cm" -> "cm"
            "mm" -> "mm"
            "yds" -> "yd"
            "cm3" -> "cm³"
            "inch2", "po2" -> "inch²"
            else -> unit
        }
        insertAtCursor(mapped)
    }

    private val reInchThenDigits = Regex("(\\d+)\"(\\d+)$")
    private val reFeetThenDigits = Regex("'(\\d+)$")
    private val reDigitsEnd = Regex("(\\d+)$")

    private fun insertFractionSymbol() {
        var left = slice(currentInput, 0, cursorIndex)
        val right = slice(currentInput, cursorIndex)

        left = when {
            reInchThenDigits.containsMatchIn(left) -> left.replaceFirst(reInchThenDigits, "\$1\u00A0\$2/")
            reFeetThenDigits.containsMatchIn(left) -> left.replaceFirst(reFeetThenDigits, "'0\u00A0\$1/")
            reDigitsEnd.containsMatchIn(left) -> left.replaceFirst(reDigitsEnd, "\$1/")
            else -> "$left/"
        }

        currentInput = left + right
        cursorIndex = left.length
        isCalculated = false
    }

    /** handleButton() */
    fun press(key: Key) {
        val action = key.action
        val value = key.value
        val unit = key.unit
        val shiftFunc = key.shift

        if (action == "shift") {
            setShift(!isShiftActive)
            return
        }

        if (isErrorText(currentInput) && (action == "left" || action == "right" || action == "backspace")) {
            currentInput = backupInputOnCrash.ifEmpty { "0" }
            cursorIndex = currentInput.length
            isCalculated = false
            return
        }

        if (isConvActive && (unit != null || action == "fraction")) {
            var targetUnit = unit ?: "fraction"
            if (isShiftActive && key.shift != null) targetUnit = key.shift
            executeUnitConversion(targetUnit)
            return
        }

        if (isShiftActive && shiftFunc != null) {
            executeMathShift(shiftFunc)
            return
        }

        if (isCalculated && value in listOf("+", "-", "×", "÷") && parseToInches(currentInput) != null) {
            // Continuer le calcul à partir du résultat : 9'2" puis + 1' => Ans + 1'
            currentInput = "Ans"
            cursorIndex = currentInput.length
            isCalculated = false
            insertAtCursor(value!!)
            return
        }

        if (isCalculated && (!value.isNullOrEmpty() || !unit.isNullOrEmpty() || action == "fraction" || action == "ans") && !isConvActive) {
            currentInput = "0"
            cursorIndex = 1
            isCalculated = false
        }

        when (action) {
            "left" -> { moveCursorLeft(); return }
            "right" -> { moveCursorRight(); return }
            "clear" -> {
                if (isShiftActive) {
                    listener?.onOpenHelp()
                    setShift(false)
                    return
                }
                clearAll(); return
            }
            "backspace" -> { backspace(); return }
            "conv" -> { setConv(!isConvActive); return }
        }

        if (value in listOf("+", "-", "×", "÷", ")") || action == "calculate" || action == "stair") {
            closeOpenFraction()
        }

        if (action == "calculate") {
            if (isShiftActive) {
                insertAtCursor("Ans")
                setShift(false)
                return
            }
            backupInputOnCrash = currentInput
            executeGlobalCalculation()
            return
        }

        if (action == "stair") {
            if (currentInput.startsWith("Rise:") && truthy(rise) && truthy(run)) {
                calculateStairFromRoofData()
            } else {
                executeGlobalCalculation()
                calculateStairMaster()
            }
            return
        }

        when (action) {
            "pitch" -> { handleTrigCalculations("pitch"); return }
            "rise" -> { handleTrigCalculations("rise"); return }
            "run" -> { handleTrigCalculations("run"); return }
            "diag" -> { handleTrigCalculations("diagonal"); return }
            "hip" -> { handleTrigCalculations("hipv"); return }
            "sqrt" -> { executeDirectMath("sqrt"); return }
            "ans" -> { insertAtCursor("Ans"); return }
            "fraction" -> { insertFractionSymbol(); return }
        }

        if (value != null) {
            if (value == "(" || value == ")") insertAtCursor(" $value ") else insertAtCursor(value)
            return
        }

        if (unit != null) {
            insertUnit(unit)
            return
        }
    }

    private fun truthy(v: Double?) = v != null && v != 0.0

    // =========================================================
    //  Bloc 3/6 — fractions, conversions, unités
    // =========================================================

    private fun normalizeUnitName(unit: String) = when (unit) {
        "ft", "feet" -> "feet"
        "in", "inch" -> "inch"
        "yds" -> "yds"
        "feet2", "pi2" -> "feet2"
        "feet3", "pi3" -> "feet3"
        "po2", "inch2" -> "inch2"
        "po3", "inch3" -> "inch3"
        "m2" -> "m2"
        "cm2" -> "cm2"
        "m3" -> "m3"
        "cm3" -> "cm3"
        else -> unit
    }

    private val reArea = Regex("feet²|feet2|pi²|pi2|inch²|inch2|po²|po2|m²|m2|cm²|cm2|yd²|yd2", RegexOption.IGNORE_CASE)
    private val reVolume = Regex("feet³|feet3|pi³|pi3|inch³|inch3|po³|po3|m³|m3|cm³|cm3|yd³|yd3", RegexOption.IGNORE_CASE)

    private fun isArea(text: String) = reArea.containsMatchIn(text)
    private fun isVolume(text: String) = reVolume.containsMatchIn(text)

    private val reWhitelist = Regex("^[0-9+\\-*/().\\s\u00A0]+$")

    fun parseToInches(inputStr: String): Double? {
        val text = inputStr.trim()
        if (text.isEmpty()) return 0.0
        val expr = convertExpressionUnits(text)
        if (!reWhitelist.matches(expr)) return null
        val result = Evaluator.evaluate(expr) ?: return null
        return if (result.isFinite()) result else null
    }

    fun decimalToImperial(totalInchesIn: Double, forceFeet: Boolean = false): String {
        if (totalInchesIn.isNaN() || totalInchesIn.isInfinite()) return "0\""

        val sign = if (totalInchesIn < 0) "-" else ""
        val totalInches = Math.abs(totalInchesIn)

        var feet = Math.floor(totalInches / 12).toLong()
        val remainingInches = totalInches % 12
        var wholeInches = Math.floor(remainingInches).toLong()
        val den16 = fractionPrecision
        var sixteenths = JsNumber.round((remainingInches - wholeInches) * den16).toLong()

        if (sixteenths == den16.toLong()) {
            wholeInches += 1
            sixteenths = 0
        }
        if (wholeInches == 12L) {
            feet += 1
            wholeInches = 0
        }

        val feetStr = if (feet > 0 || forceFeet) "$feet'" else ""

        if (sixteenths == 0L) {
            if (feet == 0L && wholeInches == 0L && !forceFeet) return "${sign}0\""
            return "$sign$feetStr$wholeInches\"".trim()
        }

        val common = gcd(sixteenths, den16.toLong())
        val num = sixteenths / common
        val den = den16 / common

        if (wholeInches == 0L && (feet > 0 || forceFeet)) return "$sign${feetStr}0\u00A0$num/$den\""
        if (wholeInches == 0L) return "$sign$num/$den\""
        return "$sign$feetStr$wholeInches\u00A0$num/$den\""
    }

    private tailrec fun gcd(a: Long, b: Long): Long = if (b != 0L) gcd(b, a % b) else a

    private fun executeUnitConversion(targetUnit: String) {
        val rawInput = currentInput.trim()
        if (rawInput.isEmpty()) return

        val canonicalTarget = normalizeUnitName(targetUnit)
        val targetLabel = when (canonicalTarget) {
            "feet" -> "pieds"; "inch" -> "pouces"; "yds" -> "yd"; "m" -> "m"; "cm" -> "cm"; "mm" -> "mm"
            "feet2" -> "feet²"; "inch2" -> "inch²"; "m2" -> "m²"; "cm2" -> "cm²"
            "feet3" -> "feet³"; "inch3" -> "inch³"; "m3" -> "m³"; "cm3" -> "cm³"
            "fraction" -> "fraction"
            else -> canonicalTarget
        }

        formula = "$rawInput → $targetLabel"

        if (canonicalTarget == "fraction") {
            val totalInches = parseToInches(rawInput)
            if (totalInches != null) {
                currentInput = decimalToImperial(totalInches)
                lastResultValue = totalInches
                lastResultDimensions = 1
                sub = "${formatNumber(totalInches * 2.54)} cm"
            }
            setConv(false)
            setShift(false)
            isCalculated = true
            cursorIndex = currentInput.length
            return
        }

        var converted = ""
        var metricEquivalent = ""

        if (canonicalTarget in listOf("feet3", "cm3", "m3", "inch3") || isVolume(rawInput)) {
            val v = parseToInches(rawInput)
            if (v == null) { showError("Erreur conversion volume"); return }
            lastResultValue = v
            lastResultDimensions = 3
            when (canonicalTarget) {
                "feet3" -> { converted = formatNumber(v / 1728) + " feet³"; metricEquivalent = formatNumber(v / 61023.744) + " m³" }
                "m3" -> { converted = formatNumber(v / 61023.744) + " m³"; metricEquivalent = formatNumber(v / 1728) + " feet³" }
                "cm3" -> { converted = formatNumber(v * 16.387064) + " cm³"; metricEquivalent = formatNumber(v / 1728) + " feet³" }
                "inch3" -> { converted = formatNumber(v) + " inch³"; metricEquivalent = formatNumber(v / 1728) + " feet³" }
            }
        } else if (canonicalTarget in listOf("feet2", "m2", "cm2", "inch2") || isArea(rawInput)) {
            val v = parseToInches(rawInput)
            if (v == null) { showError("Erreur conversion surface"); return }
            lastResultValue = v
            lastResultDimensions = 2
            when (canonicalTarget) {
                "feet2" -> { converted = formatNumber(v / 144) + " feet²"; metricEquivalent = formatNumber(v / 1550.0031) + " m²" }
                "m2" -> { converted = formatNumber(v / 1550.0031) + " m²"; metricEquivalent = formatNumber(v / 144) + " feet²" }
                "cm2" -> { converted = formatNumber(v * 6.4516) + " cm²"; metricEquivalent = formatNumber(v / 144) + " feet²" }
                "inch2" -> { converted = formatNumber(v) + " inch²"; metricEquivalent = formatNumber(v / 144) + " feet²" }
            }
        } else {
            val v = parseToInches(rawInput)
            if (v == null) { showError("Erreur conversion longueur"); return }
            lastResultValue = v
            lastResultDimensions = 1
            when (canonicalTarget) {
                "m" -> { converted = formatNumber(v * 0.0254) + "m"; metricEquivalent = converted }
                "cm" -> { converted = formatNumber(v * 2.54) + "cm"; metricEquivalent = converted }
                "mm" -> { converted = JsNumber.toFixed(v * 25.4, 0) + "mm"; metricEquivalent = converted }
                "feet" -> { converted = decimalToImperial(v, true); metricEquivalent = formatNumber(v * 2.54) + " cm" }
                "inch" -> { converted = formatNumber(v) + "\""; metricEquivalent = formatNumber(v * 2.54) + " cm" }
                "yds" -> { converted = formatNumber(v / 36) + " yd"; metricEquivalent = formatNumber(v * 2.54) + " cm" }
            }
        }

        if (converted.isEmpty()) {
            showError("Conversion non disponible")
            return
        }

        currentInput = converted
        sub = metricEquivalent
        setConv(false)
        setShift(false)
        isCalculated = true
        cursorIndex = currentInput.length
    }

    // =========================================================
    //  Bloc 4/6 — moteur de calcul principal
    // =========================================================

    private val reDimVolume = Regex("feet³|feet3|inch³|inch3|m³|m3|cm³|cm3|yd³|yd3", RegexOption.IGNORE_CASE)
    private val reDimArea = Regex("feet²|feet2|inch²|inch2|m²|m2|cm²|cm2|yd²|yd2", RegexOption.IGNORE_CASE)
    private val reDimAns = Regex("Ans", RegexOption.IGNORE_CASE)
    private val reDimLength = Regex("[m'\"\u2011\u00A0]|yd", RegexOption.IGNORE_CASE)

    private fun getTokenDimension(token: String): Int = when {
        reDimVolume.containsMatchIn(token) -> 3
        reDimArea.containsMatchIn(token) -> 2
        reDimAns.containsMatchIn(token) -> lastResultDimensions
        reDimLength.containsMatchIn(token) -> 1
        else -> 0
    }

    private class DimensionError : Exception()

    /** 0 (nombre), 1 (longueur), 2 (surface) ou 3 (volume). */
    private fun computeDimensions(text: String): Int {
        val parts = ArrayList<String>()
        val sb = StringBuilder()
        for (c in text) {
            if (c == '×' || c == '÷' || c == '+' || c == '-' || c == '(' || c == ')') {
                parts.add(sb.toString()); sb.setLength(0)
                parts.add(c.toString())
            } else sb.append(c)
        }
        parts.add(sb.toString())
        val toks = parts.map { it.trim() }.filter { it.isNotEmpty() }

        var i = 0
        fun at(k: Int) = if (k < toks.size) toks[k] else null

        lateinit var expr: () -> Int

        fun factor(): Int {
            val token = at(i) ?: return 0
            if (token == "-" || token == "+") { i++; return factor() }
            if (token == "(") {
                i++
                val dim = expr()
                if (at(i) == ")") i++
                return dim
            }
            i++
            return if (token == ")") 0 else getTokenDimension(token)
        }

        fun term(): Int {
            var dim = factor()
            while (at(i) == "×" || at(i) == "÷") {
                val op = toks[i++]
                val right = factor()
                dim = if (op == "×") dim + right else Math.max(0, dim - right)
            }
            return dim
        }

        expr = {
            var dim = term()
            while (at(i) == "+" || at(i) == "-") {
                i++
                val right = term()
                if (dim != 0 && right != 0 && dim != right) throw DimensionError()
                dim = if (dim != 0) dim else right
            }
            dim
        }

        return Math.min(expr(), 3)
    }

    private fun executeGlobalCalculation() {
        if (currentInput.isEmpty() || currentInput == "0") return

        val originalInput = currentInput
            .replace(Regex("x", RegexOption.IGNORE_CASE), "×")
            .replace("*", "×")
            .replace(Regex("pi²", RegexOption.IGNORE_CASE), "feet²")
            .replace(Regex("pi³", RegexOption.IGNORE_CASE), "feet³")
            .replace(Regex("po²", RegexOption.IGNORE_CASE), "inch²")
            .replace(Regex("po³", RegexOption.IGNORE_CASE), "inch³")

        formula = originalInput

        val totalDimensions = try {
            computeDimensions(originalInput)
        } catch (e: DimensionError) {
            null
        }

        if (totalDimensions == null) {
            currentInput = "Erreur"
            sub = "Dimensions incompatibles"
            isCalculated = true
            return
        }

        val parsedExpr = convertExpressionUnits(originalInput)
        val resultInInches = if (reWhitelist.matches(parsedExpr)) Evaluator.evaluate(parsedExpr) else null

        if (resultInInches == null || !resultInInches.isFinite()) {
            currentInput = "Syntaxe invalide"
            sub = "◄ ou ► pour éditer"
            isCalculated = true
            return
        }

        lastResultValue = resultInInches
        lastResultDimensions = totalDimensions

        if (totalDimensions == 0) {
            currentInput = formatNumber(resultInInches)
            sub = ""
            addHistoryItem(originalInput, currentInput)
            finishCalculation()
            return
        }

        val finalMain: String
        val finalSub: String
        when {
            totalDimensions >= 3 -> {
                finalMain = formatNumber(resultInInches / 1728) + " feet³"
                finalSub = formatNumber(resultInInches / 61023.744) + " m³"
                lastResultDimensions = 3
            }
            totalDimensions == 2 -> {
                finalMain = formatNumber(resultInInches / 144) + " feet²"
                finalSub = formatNumber(resultInInches / 1550.0031) + " m²"
                lastResultDimensions = 2
            }
            else -> {
                finalMain = decimalToImperial(resultInInches)
                finalSub = formatNumber(resultInInches * 2.54) + " cm"
                lastResultDimensions = 1
            }
        }

        currentInput = finalMain
        sub = finalSub
        addHistoryItem(originalInput, "$finalMain [$finalSub]")
        finishCalculation()
    }

    private val ic = RegexOption.IGNORE_CASE
    private val reAnsUnit = Regex("Ans\\s*(feet²|feet2|pi²|pi2|inch²|inch2|po²|po2|m²|cm²|feet³|feet3|pi³|pi3|inch³|inch3|po³|po3|m³|cm³)", ic)
    private val unitReplacements = listOf(
        Regex("feet³|feet3|pi³|pi3", ic) to "*1728",
        Regex("inch³|inch3|po³|po3", ic) to "",
        Regex("cm³|cm3", ic) to "*0.061023744",
        Regex("m³|m3", ic) to "*61023.744",
        Regex("feet²|feet2|pi²|pi2", ic) to "*144",
        Regex("inch²|inch2|po²|po2", ic) to "",
        Regex("cm²|cm2", ic) to "*0.15500031",
        Regex("m²|m2", ic) to "*1550.0031",
        Regex("yd²|yd2", ic) to "*1296",
        Regex("yd³|yd3", ic) to "*46656"
    )
    private val metricReplacements = listOf(
        Regex("(\\d+(?:\\.\\d+)?)\\s*mm", ic) to "(\$1/25.4)",
        Regex("(\\d+(?:\\.\\d+)?)\\s*cm(?!²|³)", ic) to "(\$1/2.54)",
        Regex("(\\d+(?:\\.\\d+)?)\\s*m(?!m|²|³)", ic) to "(\$1*39.3700787)",
        Regex("(\\d+(?:\\.\\d+)?)\\s*yd", ic) to "(\$1*36)"
    )
    private val num = "(\\d+(?:\\.\\d+)?)"
    private val imperialReplacements = listOf(
        // Fractions : 4 1/8"  5'2 1/2"  5'0 3/8"  (le " final est facultatif)
        Regex("(\\d+)'0\u00A0(\\d+)/(\\d+)\"?") to "(\$1*12+\$2/\$3)",
        Regex("(\\d+)'(\\d+)\u00A0(\\d+)/(\\d+)\"?") to "(\$1*12+\$2+\$3/\$4)",
        Regex("(\\d+)\u00A0(\\d+)/(\\d+)\"?") to "(\$1+\$2/\$3)",
        // Anciens formats (historique) : 4\u20111/8 et 4-1/8"
        Regex("(\\d+)'0\"\u2011(\\d+)/(\\d+)\"?") to "(\$1*12+\$2/\$3)",
        Regex("(\\d+)'(\\d+)\u2011(\\d+)/(\\d+)\"?") to "(\$1*12+\$2+\$3/\$4)",
        Regex("(\\d+)\u2011(\\d+)/(\\d+)\"?") to "(\$1+\$2/\$3)",
        Regex("(\\d+)'0\"-(\\d+)/(\\d+)\"") to "(\$1*12+\$2/\$3)",
        Regex("(\\d+)'(\\d+)-(\\d+)/(\\d+)\"") to "(\$1*12+\$2+\$3/\$4)",
        Regex("(\\d+)-(\\d+)/(\\d+)\"") to "(\$1+\$2/\$3)",
        Regex("(\\d+)/(\\d+)\"") to "(\$1/\$2)",
        Regex("$num'\\s*$num\"") to "(\$1*12+\$2)",
        Regex("$num'") to "(\$1*12)",
        Regex("$num\"") to "\$1"
    )

    fun convertExpressionUnits(expression: String): String {
        val ansValue = "(" + JsNumber.toFixed(lastResultValue, 10) + ")"

        var expr = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace(reAnsUnit, "Ans")
            .replace("Ans", ansValue)

        for ((re, rep) in unitReplacements) expr = expr.replace(re, rep)
        for ((re, rep) in metricReplacements) expr = expr.replace(re, rep)
        for ((re, rep) in imperialReplacements) expr = expr.replace(re, rep)
        return expr
    }

    private fun finishCalculation() {
        isCalculated = true
        cursorIndex = currentInput.length
    }

    private val reHasUnits = Regex("[m'\"’]|feet²|feet3|inch²|inch3|cm³|m³", ic)

    private fun executeDirectMath(type: String) {
        val v = parseToInches(currentInput)
        val oldDisplay = currentInput
        val hasUnits = reHasUnits.containsMatchIn(oldDisplay)

        if (v == null) {
            showError("Valeur invalide")
            return
        }

        if (type == "sqrt") {
            formula = "√($oldDisplay)"
            if (v < 0) {
                showError("Racine impossible")
                return
            }

            val original = currentInput.lowercase().replace("³", "3").replace("²", "2")

            // Volume -> surface équivalente (64 feet³ -> 16 feet²)
            if (original.contains("feet³") || original.contains("feet3") || original.contains("inch³") ||
                original.contains("inch3") || original.contains("m³") || original.contains("m3") ||
                original.contains("cm3")
            ) {
                val area = Math.pow(v, 2.0 / 3.0)
                if (!original.contains("cm3") && original.contains("m3")) {
                    currentInput = formatNumber(area / 1550.0031) + " m²"
                    sub = formatNumber(area / 144) + " feet²"
                } else if (original.contains("cm3")) {
                    val cm3Value = v * 16.387064
                    val cm2Result = Math.pow(cm3Value, 2.0 / 3.0)
                    currentInput = formatNumber(cm2Result) + " cm²"
                    sub = formatNumber(cm2Result / 6.4516) + " inch²"
                    lastResultValue = cm2Result / 6.4516
                    lastResultDimensions = 2
                    finishCalculation()
                    return
                } else if (original.contains("inch³") || original.contains("inch3")) {
                    currentInput = formatNumber(area) + " inch²"
                    sub = formatNumber(area / 144) + " feet²"
                } else {
                    currentInput = formatNumber(area / 144) + " feet²"
                    sub = formatNumber(area / 1550.0031) + " m²"
                }
                lastResultValue = area
                lastResultDimensions = 2
                finishCalculation()
                return
            }

            // Surface -> longueur
            if (original.contains("feet²") || original.contains("feet2") || original.contains("inch²") ||
                original.contains("inch2") || original.contains("m²") || original.contains("m2") ||
                original.contains("cm²") || original.contains("cm2")
            ) {
                val res = Math.sqrt(v)
                currentInput = decimalToImperial(res)
                sub = formatNumber(res * 2.54) + " cm"
                lastResultValue = res
                lastResultDimensions = 1
                finishCalculation()
                return
            }

            val res = Math.sqrt(v)
            currentInput = if (hasUnits) decimalToImperial(res) else formatNumber(res)
            sub = "√($oldDisplay)"
            lastResultValue = res
            lastResultDimensions = if (hasUnits) 1 else 0
            finishCalculation()
            return
        }

        if (type == "cbrt") {
            formula = "³√($oldDisplay)"
            if (isVolume(currentInput)) {
                val res = Math.cbrt(v)
                currentInput = decimalToImperial(res)
                sub = formatNumber(res * 2.54) + " cm"
                lastResultValue = res
                lastResultDimensions = 1
            } else {
                val res = Math.cbrt(v)
                currentInput = if (hasUnits) decimalToImperial(res) else formatNumber(res)
                sub = "³√($oldDisplay)"
                lastResultValue = res
                lastResultDimensions = if (hasUnits) 1 else 0
            }
            finishCalculation()
        }
    }

    private fun executeMathShift(func: String) {
        val v = parseToInches(currentInput)
        val insertsUnit = func in listOf("m2", "cm2", "m3", "feet2", "pi2", "feet3", "pi3", "inch3", "po3")

        if (insertsUnit && isCalculated) {
            currentInput = "0"
            cursorIndex = 1
            isCalculated = false
        }

        when (func) {
            "cbrt" -> executeDirectMath("cbrt")
            "m2" -> insertAtCursor("m²")
            "cm2" -> insertAtCursor("cm²")
            "m3" -> insertAtCursor("m³")
            "feet2", "pi2" -> insertAtCursor("feet²")
            "feet3", "pi3" -> insertAtCursor("feet³")
            "inch3", "po3" -> insertAtCursor("inch³")
            "prec8", "prec16", "prec32" -> applyFractionPrecision(func.substring(4).toInt())
            "help" -> listener?.onOpenHelp()
            "pow2" -> if (v != null) {
                val res = v * v
                currentInput = formatNumber(res / 144) + " feet²"
                sub = formatNumber(res / 1550.0031) + " m²"
                lastResultValue = res
                lastResultDimensions = 2
                finishCalculation()
            }
        }

        setShift(false)
    }

    // =========================================================
    //  Bloc 5/6 — Stair Master, Roof Master, Hip/V
    // =========================================================

    private fun calculateStairMaster() {
        val totalHeightInches = parseToInches(currentInput)

        if (totalHeightInches == null || totalHeightInches == 0.0 || totalHeightInches <= 0) {
            currentInput = "H. Totale ?"
            return
        }

        val targetRiser = 7.25
        val risers = JsNumber.round(totalHeightInches / targetRiser).toLong().let { if (it == 0L) 1L else it }
        val riserHt = totalHeightInches / risers
        val treads = risers - 1

        var treadW = 24.5 - 2 * riserHt
        if (treadW < 9.5) treadW = 9.5

        val run = treads * treadW
        val limon = Math.sqrt(Math.pow(run, 2.0) + Math.pow(totalHeightInches - riserHt, 2.0))

        val originalFormulaReport = "Stair H.Totale: ${decimalToImperial(totalHeightInches)}"
        formula = "Stair · Hauteur ${decimalToImperial(totalHeightInches)}"

        currentInput = "${risers}R à ${decimalToImperial(riserHt)} | G: ${decimalToImperial(treadW)}"
        sub = "Limon: ${decimalToImperial(limon)} | Recul Tot: ${decimalToImperial(run)}"

        addHistoryItem(originalFormulaReport, "$currentInput [$sub]")

        isCalculated = true
        cursorIndex = currentInput.length
    }

    private class StairOption(
        val risers: Int, val riserHt: Double, val treadW: Double,
        val totalRun: Double, val comfort: Double, val score: Double
    ) {
        var notIdeal = false
    }

    private fun calculateStairFromRoofData() {
        val totalHeightInches = rise
        val maxRunInches = run

        if (!truthy(totalHeightInches) || !truthy(maxRunInches)) {
            showError("Rise et Run requis")
            return
        }
        totalHeightInches!!; maxRunInches!!

        val mm = 25.4
        // Escalier privé résidentiel Québec / CNB
        val riserMin = 125 / mm
        val riserMax = 200 / mm
        val treadMin = 210 / mm
        val treadMax = 355 / mm
        val comfortMin = 23.5
        val comfortMax = 25.5

        if (totalHeightInches < riserMin) {
            currentInput = "Données incohérentes"
            sub = "Hauteur totale trop faible : ${decimalToImperial(totalHeightInches)} < contremarche min ${decimalToImperial(riserMin)}"
            isCalculated = true
            return
        }

        if (maxRunInches < treadMin) {
            currentInput = "Course insuffisante"
            sub = "Run disponible ${decimalToImperial(maxRunInches)} < giron min ${decimalToImperial(treadMin)}"
            isCalculated = true
            return
        }

        var best: StairOption? = null

        val minRisers = Math.ceil(totalHeightInches / riserMax).toInt()
        val maxRisers = Math.floor(totalHeightInches / riserMin).toInt()

        if (minRisers > maxRisers) {
            currentInput = "Aucune solution"
            sub = "Impossible de respecter les hauteurs de contremarche permises."
            isCalculated = true
            return
        }

        for (risers in minRisers..maxRisers) {
            val riserHt = totalHeightInches / risers
            val treads = risers - 1
            if (treads <= 0) continue
            if (maxRunInches / treads < treadMin) continue

            val treadW = maxRunInches / treads
            val totalRun = maxRunInches
            val comfort = 2 * riserHt + treadW

            val isCodeOk = riserHt >= riserMin && riserHt <= riserMax &&
                treadW >= treadMin && treadW <= treadMax && totalRun <= maxRunInches
            if (!isCodeOk) continue

            val comfortPenalty = when {
                comfort < comfortMin -> comfortMin - comfort
                comfort > comfortMax -> comfort - comfortMax
                else -> 0.0
            }

            val score = Math.abs(riserHt - 7.25) * 2 + Math.abs(treadW - 10.5) +
                comfortPenalty * 3 + Math.abs(maxRunInches - totalRun) * 0.02

            if (best == null || score < best.score) {
                best = StairOption(risers, riserHt, treadW, totalRun, comfort, score)
            }
        }

        if (best == null) {
            var closest: StairOption? = null
            for (risers in 3..25) {
                val riserHt = totalHeightInches / risers
                val treads = risers - 1
                val treadW = maxRunInches / treads
                val comfort = 2 * riserHt + treadW
                val score = Math.abs(riserHt - 7.25) + Math.abs(treadW - 10.5)
                if (closest == null || score < closest.score) {
                    closest = StairOption(risers, riserHt, treadW, maxRunInches, comfort, score)
                }
            }
            best = closest!!
            best.notIdeal = true
        }

        val limon = Math.sqrt(Math.pow(best.totalRun, 2.0) + Math.pow(totalHeightInches, 2.0))
        val comfortOk = best.comfort >= comfortMin && best.comfort <= comfortMax

        val normText = when {
            best.notIdeal -> "⚠️ Escalier réalisable mais hors recommandations idéales"
            comfortOk -> "✅ Conforme CNB/QC privé"
            else -> "✅ Conforme dimensions | ⚠️ confort à vérifier"
        }

        formula = "Stair · Rise ${decimalToImperial(totalHeightInches)} · Run ${decimalToImperial(maxRunInches)}"

        currentInput = "${best.risers}R à ${decimalToImperial(best.riserHt)} | G: ${decimalToImperial(best.treadW)}"
        sub = "Rise: ${decimalToImperial(totalHeightInches)} | Run: ${decimalToImperial(best.totalRun)} | " +
            "Limon: ${decimalToImperial(limon)} | $normText"

        addHistoryItem(
            "Stair depuis toiture | Rise: ${decimalToImperial(totalHeightInches)} | Run max: ${decimalToImperial(maxRunInches)}",
            "$currentInput [$sub]"
        )

        lastResultValue = limon
        lastResultDimensions = 1
        isCalculated = true
        cursorIndex = currentInput.length
    }

    private fun handleTrigCalculations(type: String) {
        val v = parseToInches(currentInput)

        if (type == "hipv") {
            val r = run
            val p = pitch
            if (truthy(r) && truthy(p)) {
                r!!; p!!
                val diagStandard = Math.sqrt(Math.pow(r, 2.0) + Math.pow((p / 12) * r, 2.0))
                val lengthHip = Math.sqrt(Math.pow(diagStandard, 2.0) + Math.pow(r, 2.0))

                val oldInputLog = "Calcul Hip/V (Pitch: ${JsNumber.toJsString(p)}, Run: ${decimalToImperial(r)})"

                currentInput = decimalToImperial(lengthHip)
                formula = "Hip/V · Pitch ${formatNumber(p, 2)} · Run ${decimalToImperial(r)}"
                sub = "Arêtier/Noue | Métrique: ${formatNumber(lengthHip * 2.54)} cm"

                addHistoryItem(oldInputLog, "$currentInput [$sub]")

                isCalculated = true
                cursorIndex = currentInput.length
                lastResultValue = lengthHip
                lastResultDimensions = 1
                return
            }
            sub = "Manque Pitch & Run"
            return
        }

        val triangleSolved = pitch != null && rise != null && run != null && diagonal != null
        if (triangleSolved) {
            // Un triangle est déjà résolu : on recommence avec la nouvelle valeur
            // (on garde la pente si on entre une nouvelle longueur)
            if (type == "pitch") pitch = null
            rise = null; run = null; diagonal = null
        }

        if (type != "pitch" && (v == null || v <= 0)) {
            sub = "Entrez une longueur avant ${type.uppercase()}"
            return
        }

        if (type == "pitch") {
            pitch = if (v == null || v <= 0) 4.0 else v
            sub = "Pitch enregistré: ${JsNumber.toJsString(pitch!!)}\" / 12\""
        } else {
            when (type) {
                "rise" -> rise = v
                "run" -> run = v
                "diagonal" -> diagonal = v
            }
            sub = "${type.uppercase()} enregistré: ${decimalToImperial(v!!)}"
        }

        solveRafterTriangle()

        if (!isCalculated) {
            currentInput = "0"
            cursorIndex = 1
        }
    }

    private fun solveRafterTriangle() {
        val p = pitch
        val riseV = rise
        val runV = run
        val diag = diagonal

        if (runV != null && riseV != null && diag == null && p == null) {
            diagonal = Math.sqrt(runV * runV + riseV * riseV)
            pitch = (riseV / runV) * 12
            printTrigResult("Run:${decimalToImperial(runV)}|Rise:${decimalToImperial(riseV)}")
        } else if (riseV != null && p != null && runV == null && diag == null) {
            val r = (riseV / p) * 12
            run = r
            diagonal = Math.sqrt(riseV * riseV + r * r)
            printTrigResult("Pitch:${JsNumber.toJsString(p)}\"|Rise:${decimalToImperial(riseV)}")
        } else if (riseV != null && diag != null && runV == null && p == null) {
            if (diag > riseV) {
                val r = Math.sqrt(diag * diag - riseV * riseV)
                run = r
                pitch = (riseV / r) * 12
                printTrigResult("Rise:${decimalToImperial(riseV)}|Diag:${decimalToImperial(diag)}")
            } else {
                sub = "Erreur: Diag doit être > Rise"
            }
        } else if (runV != null && diag != null && riseV == null && p == null) {
            if (diag > runV) {
                val r = Math.sqrt(diag * diag - runV * runV)
                rise = r
                pitch = (r / runV) * 12
                printTrigResult("Run:${decimalToImperial(runV)}|Diag:${decimalToImperial(diag)}")
            } else {
                sub = "Erreur: Diag doit être > Run"
            }
        } else if (runV != null && p != null && riseV == null && diag == null) {
            val r = (p / 12) * runV
            rise = r
            diagonal = Math.sqrt(r * r + runV * runV)
            printTrigResult("Pitch:${JsNumber.toJsString(p)}\"|Run:${decimalToImperial(runV)}")
        } else if (p != null && diag != null && runV == null && riseV == null) {
            val pitchFactor = 1 + Math.pow(p / 12, 2.0)
            val r = Math.sqrt(diag * diag / pitchFactor)
            run = r
            rise = (p / 12) * r
            printTrigResult("Pitch:${JsNumber.toJsString(p)}\"|Diag:${decimalToImperial(diag)}")
        }
    }

    private fun printTrigResult(mathContext: String) {
        val r = rise ?: 0.0
        val ru = run ?: 0.0
        val d = diagonal ?: 0.0
        val p = pitch ?: 0.0

        currentInput = "Rise: ${decimalToImperial(r)} | Run: ${decimalToImperial(ru)} | " +
            "Diag: ${decimalToImperial(d)} | Pitch: ${formatNumber(p)}"
        sub = "R: ${formatNumber(r * 2.54)} cm | Run: ${formatNumber(ru * 2.54)} cm | Diag: ${formatNumber(d * 2.54)} cm"
        formula = mathContext.replace("|", " · ")

        addHistoryItem("Trig ($mathContext)", "$currentInput [$sub]")

        isCalculated = true
        cursorIndex = currentInput.length
        lastResultValue = d
        lastResultDimensions = 1
    }

    // =========================================================
    //  Bloc 6/6 — historique
    // =========================================================

    private fun addHistoryItem(exp: String, res: String) {
        history.add(0, HistoryItem(exp, res, clock()))
        while (history.size > 100) history.removeAt(history.size - 1)
        listener?.onHistoryChanged()
    }

    fun clearHistory() {
        history.clear()
        listener?.onHistoryChanged()
    }

    /** Text of the exported file, like exportHistoryFile(). */
    fun exportText(): String =
        history.joinToString("\n") { "${it.date}\n${it.exp}\n${it.res}\n" }
}
