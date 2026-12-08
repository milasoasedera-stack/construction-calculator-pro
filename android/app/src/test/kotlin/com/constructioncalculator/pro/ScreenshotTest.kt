package com.constructioncalculator.pro

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * Draws the real views (native graphics) and saves PNG captures in
 * build/screenshots: portrait, landscape, themes, guide, history.
 * Run: ./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'
 */
@RunWith(org.robolectric.RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ScreenshotTest {

    private val outDir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }

    private fun keys(root: View): List<KeyButton> {
        val out = ArrayList<KeyButton>()
        fun walk(v: View) {
            if (v is KeyButton) out.add(v)
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
        }
        walk(root)
        return out
    }

    private fun shot(activity: MainActivity, name: String) {
        ShadowLooper.idleMainLooper()
        val root = activity.window.decorView
        val w = root.width
        val h = root.height
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bmp))
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun press(activity: MainActivity, seq: String) {
        val all = keys(activity.window.decorView)
        for (label in seq.split(" ")) {
            all.first { it.key.label == label }.performClick()
        }
        ShadowLooper.idleMainLooper()
    }

    private fun start(qualifiers: String, accepted: Boolean = true, theme: Int = 0): MainActivity {
        RuntimeEnvironment.setQualifiers(qualifiers)
        val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("cmp", 0)
        prefs.edit().clear().putBoolean("cmp_terms_accepted", accepted).putInt("cmp_theme_index_v2", theme).commit()
        return Robolectric.buildActivity(MainActivity::class.java).setup().get()
    }

    @Test
    fun portraitThemes() {
        for (t in ThemeSpec.ALL.indices) {
            val a = start("w392dp-h850dp-port-xxhdpi", theme = t)
            press(a, "5 Feet 6 Inch + 3 Feet 8 Inch =")
            shot(a, "portrait-${ThemeSpec.ALL[t].id}")
        }
    }

    @Test
    fun portraitScreens() {
        var a = start("w392dp-h850dp-port-xxhdpi", accepted = false, theme = 1)
        shot(a, "welcome")

        a = start("w392dp-h850dp-port-xxhdpi", theme = 1)
        press(a, "4 Inch 1 / 8 + 2 Inch 3 /")
        shot(a, "typing")
        press(a, "C 6 Pitch 1 2 Feet Run")
        shot(a, "roof")
        press(a, "C 3 Feet 9 Inch Rise 5 Feet 2 Inch Run Stair")
        shot(a, "stair-roof")
        press(a, "SHIFT")
        shot(a, "shift")
        press(a, "Run")
        shot(a, "precision32")
        press(a, "SHIFT C")
        shot(a, "help")
    }

    @Test
    fun landscape() {
        val a = start("w850dp-h392dp-land-xxhdpi", theme = 1)
        press(a, "1 2 Feet × 8 Feet × 4 Inch =")
        shot(a, "landscape")
    }

    @Test
    fun tablet() {
        val a = start("w800dp-h1280dp-port-xhdpi", theme = 0)
        press(a, "3 m Conv Feet")
        shot(a, "tablet")
    }
}
