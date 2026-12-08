package com.constructioncalculator.pro.engine

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Replays key sequences recorded from the web app (web_cases.json,
 * made by clicking the keys of the real page in Chromium) and checks that
 * the native engine shows exactly the same three lines.
 */
class WebParityTest {

    @Test
    fun sameDisplayAsWebApp() {
        val json = javaClass.classLoader!!.getResource("web_cases.json")!!.readText()
        val cases = JSONArray(json)
        val engine = Engine()
        val failures = ArrayList<String>()

        for (i in 0 until cases.length()) {
            val c = cases.getJSONObject(i)
            val seq = c.getString("seq")

            engine.press(Keys.byLabel("C"))
            if (engine.isShiftActive) engine.press(Keys.SHIFT)
            for (label in seq.split(" ")) engine.press(Keys.byLabel(label))

            val actual = listOf(
                engine.formula.trim(),
                engine.beforeCursor + "|" + engine.afterCursor,
                engine.sub.trim(),
                engine.isShiftActive.toString(),
                engine.isConvActive.toString(),
                engine.fractionPrecision.toString(),
                engine.isLongResult.toString()
            )
            val expected = listOf(
                c.getString("formula"),
                c.getString("main"),
                c.getString("sub"),
                c.getBoolean("shift").toString(),
                c.getBoolean("conv").toString(),
                c.getInt("precision").toString(),
                c.getBoolean("long").toString()
            )
            if (actual != expected) {
                failures.add("[$seq]\n  web:    $expected\n  native: $actual")
            }
        }

        assertEquals(
            "${failures.size} / ${cases.length()} differences:\n" + failures.take(15).joinToString("\n"),
            0, failures.size
        )
    }

    @Test
    fun knownResults() {
        val e = Engine()
        fun run(seq: String): String {
            e.press(Keys.byLabel("C"))
            seq.split(" ").forEach { e.press(Keys.byLabel(it)) }
            return e.currentInput
        }
        assertEquals("9'2\"", run("5 Feet 6 Inch + 3 Feet 8 Inch ="))
        assertEquals("6 7/8\"", run("4 Inch 1 / 8 + 2 Inch 3 / 4 ="))
        assertEquals("14R à 7\" | G: 10 1/2\"", run("8 Feet 2 Inch Stair"))
    }

    @Test
    fun formatting() {
        assertEquals("0.3", JsNumber.formatNumber(0.1 + 0.2))
        assertEquals("0", JsNumber.formatNumber(-0.001))
        assertEquals("1.01", JsNumber.formatNumber(1.005 + 0.0000001))
        assertEquals("-0", JsNumber.toFixed(-0.3, 0))
        assertEquals("0.30000000000000004", JsNumber.toJsString(0.1 + 0.2))
        assertEquals("1e-7", JsNumber.toJsString(1e-7))
        assertEquals(25.0, Evaluator.evaluate("5**2")!!, 0.0)
        assertEquals(null, Evaluator.evaluate("5--3"))
        assertEquals(null, Evaluator.evaluate("07"))
    }
}
