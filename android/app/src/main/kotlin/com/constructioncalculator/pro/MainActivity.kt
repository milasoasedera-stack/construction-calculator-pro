package com.constructioncalculator.pro

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Outline
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.constructioncalculator.pro.engine.Engine
import com.constructioncalculator.pro.engine.HistoryItem
import com.constructioncalculator.pro.engine.Key
import com.constructioncalculator.pro.engine.Keys
import org.json.JSONArray
import org.json.JSONObject

/**
 * The whole app in one plain Activity (no AndroidX, no WebView): the page
 * of index.html rebuilt with native views, and app.js in [Engine].
 */
class MainActivity : Activity(), Engine.Listener {

    private val engine = Engine()
    private lateinit var prefs: SharedPreferences
    private lateinit var root: FrameLayout
    private lateinit var calc: CalcLayout
    private lateinit var overlays: Overlays

    private lateinit var topbar: LinearLayout
    private lateinit var logoIcon: ImageView
    private lateinit var logoText: TextView
    private val topButtons = ArrayList<TextView>()
    private lateinit var screen: ScrollView
    private lateinit var screenInner: LinearLayout
    private lateinit var formulaScroll: HorizontalScrollView
    private lateinit var formulaView: TextView
    private lateinit var mainView: MainDisplayView
    private lateinit var subView: TextView
    private lateinit var roofRow: GridBox
    private lateinit var keypad: GridBox
    private val keyViews = ArrayList<KeyButton>()

    private var themeIndex = 0
    private val theme get() = ThemeSpec.ALL[themeIndex]

    private var backCallback: Any? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("cmp", MODE_PRIVATE)

        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        loadState()
        engine.listener = this

        buildViews()
        applyTheme()
        render()
        setContentView(root)

        if (!prefs.getBoolean("cmp_terms_accepted", false)) {
            overlays.showWelcome(
                onAccept = { prefs.edit().putBoolean("cmp_terms_accepted", true).apply() },
                onQuit = { finishAndRemoveTask() }
            )
        }
    }

    // ------------------------------------------------------------------
    //  Plein écran (comme la page qui passe en plein écran sur téléphone)
    // ------------------------------------------------------------------

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN)
        }
    }

    // ------------------------------------------------------------------
    //  Construction de l'écran
    // ------------------------------------------------------------------

    private fun buildViews() {
        root = FrameLayout(this)

        // Top bar: logo + 🎨 ℹ️ 📜
        topbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        logoIcon = ImageView(this).apply { setImageResource(R.mipmap.ic_launcher) }
        logoText = TextView(this).apply {
            typeface = BOLD
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            includeFontPadding = false
        }
        logo.addView(logoIcon)
        logo.addView(logoText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dpi(4f) })
        topbar.addView(logo, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        for ((label, action) in listOf<Pair<String, () -> Unit>>(
            "🎨" to ::nextTheme,
            "ℹ️" to { overlays.showAbout() },
            "📜" to ::openHistory
        )) {
            val b = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                sizeDp(rem(1.1f))
                isClickable = true
                setOnClickListener { action() }
                contentDescription = when (label) { "🎨" -> "Thème"; "ℹ️" -> "À propos"; else -> "Historique" }
            }
            topButtons.add(b)
            topbar.addView(b)
        }

        // Screen: formula / main line with cursor / sub line
        formulaView = TextView(this).apply {
            maxLines = 1
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            sizeDp(rem(.9f))
            includeFontPadding = false
        }
        formulaScroll = HorizontalScrollView(this).apply {
            isFillViewport = true
            isHorizontalScrollBarEnabled = false
            addView(formulaView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        mainView = MainDisplayView(this)
        subView = TextView(this).apply {
            gravity = Gravity.END
            sizeDp(rem(.95f))
            includeFontPadding = false
        }
        screenInner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
        }
        screenInner.addView(formulaScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dpi(22f)))
        screenInner.addView(mainView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        screenInner.addView(subView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        screen = object : ScrollView(this) {
            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                super.onSizeChanged(w, h, oldw, oldh)
                post { fullScroll(View.FOCUS_DOWN) }
            }
        }.apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(screenInner, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(14f))
                }
            }
            clipToOutline = true
        }

        // Keys
        roofRow = GridBox(this, 6, 1)
        for (k in Keys.ROOF) roofRow.addView(KeyButton(this, k, ::onKey).also { keyViews.add(it) })
        keypad = GridBox(this, 5, 7)
        for (k in Keys.KEYPAD) keypad.addView(KeyButton(this, k, ::onKey).also { keyViews.add(it) })

        calc = CalcLayout(this, topbar, screen, roofRow, keypad)
        calc.onModeChanged = { mode, narrow -> applyMode(mode, narrow) }
        val m = resources.displayMetrics
        calc.prepare(m.widthPixels, m.heightPixels)
        root.addView(calc, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        overlays = Overlays(this, root) { updateBackCallback() }

        // Display cutout (notch): keep the app out of it
        root.setOnApplyWindowInsetsListener { _, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val c = insets.getInsets(WindowInsets.Type.displayCutout())
                calc.insetL = c.left; calc.insetT = c.top; calc.insetR = c.right; calc.insetB = c.bottom
            } else if (Build.VERSION.SDK_INT >= 28) {
                val c = insets.displayCutout
                calc.insetL = c?.safeInsetLeft ?: 0; calc.insetT = c?.safeInsetTop ?: 0
                calc.insetR = c?.safeInsetRight ?: 0; calc.insetB = c?.safeInsetBottom ?: 0
            }
            calc.requestLayout()
            insets
        }
    }

    /** Sizes of style.css for each layout (phone portrait, phone landscape, desktop column). */
    private fun applyMode(mode: CalcLayout.Mode, narrow: Boolean) {
        val land = mode == CalcLayout.Mode.LANDSCAPE
        val desk = mode == CalcLayout.Mode.DESKTOP

        val tbPadV = dpi(if (desk) 10f else if (land) 4f else 6f)
        val tbPadH = dpi(if (desk) 10f else 8f)
        topbar.setPadding(tbPadH, tbPadV, tbPadH, tbPadV)
        val btn = dpi(if (land) 34f else 42f)
        for (b in topButtons) {
            b.layoutParams = LinearLayout.LayoutParams(btn, btn).apply { leftMargin = dpi(8f) }
        }

        val scPadV = dpi(if (desk) 18f else if (land) 8f else 10f)
        val scPadH = dpi(if (desk) 18f else if (land) 12f else 14f)
        screenInner.setPadding(scPadH, scPadV, scPadH, scPadV)
        screenInner.minimumHeight = if (desk) dpi(140f) else 0
        mainView.normalSize = rem(if (land) 1.6f else if (narrow && !desk) 1.8f else 2.2f)
        mainView.longSize = rem(if (land) 1f else 1.2f)
        (mainView.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dpi(6f)
        subView.sizeDp(rem(if (land) .8f else .95f))
        (subView.layoutParams as? LinearLayout.LayoutParams)?.topMargin = dpi(if (land) 4f else 8f)

        val gap = dpi(if (desk) 10f else if (land) 5f else 6f)
        roofRow.gapX = gap; roofRow.gapY = gap
        keypad.gapX = gap; keypad.gapY = gap
        if (!desk) { roofRow.cellHeight = 0; keypad.cellHeight = 0 }

        val base = if (narrow && !desk) rem(1f) else rem(1.05f)
        for (k in keyViews) {
            val inRoof = k.key in Keys.ROOF
            k.labelSize = when {
                land && inRoof -> rem(.85f)
                land -> rem(.9f)
                k.key.cls == "shift" -> rem(.85f)
                k.key.cls == "nav" -> rem(1.3f)
                k.key.cls == "equal" && !(narrow && !desk) -> rem(1.3f)
                else -> base
            }
            k.subSize = if (k.key.subRight) rem(.72f) else if (land) rem(.65f) else rem(.9f)
            k.subTop = if (land) 0f else 2f
            k.invalidate()
        }
        applyLogo()
    }

    private fun applyTheme() {
        val t = theme
        overlays.theme = t
        root.background = ThemeBackground(t.id)

        val radius = dp(14f)
        topbar.background = BoxDrawable(t.panel, radius,
            if (t.id == "rose") Color.argb(64, 231, 84, 128) else 0, if (t.id == "rose") dp(1f) else 0f)
        for (b in topButtons) b.background = BoxDrawable(t.panelLight, dp(10f))

        screen.background = BoxDrawable(t.display, radius,
            if (t.id == "rose") Color.argb(46, 231, 84, 128) else 0, if (t.id == "rose") dp(1f) else 0f)
        formulaView.setTextColor(t.formulaColor)
        subView.setTextColor(t.subColor)
        mainView.textColor = t.mainColor

        for (k in keyViews) k.applyTheme(t)
        applyLogo()
        updateKeys()
    }

    private fun applyLogo() {
        val t = theme
        if (t.horrorLogo) {
            logoText.text = "☠ Not Death CC Pro☠"
            logoText.sizeDp(rem(1.25f))
            logoText.typeface = BLACK_WEIGHT
            logoText.letterSpacing = 1f / rem(1.25f)
            logoText.setShadowLayer(dp(7f), 0f, 0f, Color.argb(153, 255, 0, 0))
            logoIcon.visibility = View.GONE
        } else {
            logoText.text = "Construction Calculator Pro"
            logoText.sizeDp(rem(.9f))
            logoText.typeface = BOLD
            logoText.letterSpacing = 0f
            logoText.setShadowLayer(0f, 0f, 0f, 0)
            logoIcon.visibility = View.VISIBLE
        }
        logoText.setTextColor(t.logoColor)
        val s = dpi(rem(.9f) * 1.2f)
        logoIcon.layoutParams = LinearLayout.LayoutParams(s, s)
        if (t.roundLogo) {
            logoIcon.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) = outline.setOval(0, 0, view.width, view.height)
            }
            logoIcon.clipToOutline = true
        } else {
            logoIcon.clipToOutline = false
        }
    }

    private fun nextTheme() {
        themeIndex = (themeIndex + 1) % ThemeSpec.ALL.size
        prefs.edit().putInt("cmp_theme_index_v2", themeIndex).apply()
        applyTheme()
    }

    // ------------------------------------------------------------------
    //  Touches
    // ------------------------------------------------------------------

    private fun onKey(key: Key) {
        engine.press(key)
        render()
        saveState()
    }

    private fun render() {
        formulaView.text = engine.formula
        formulaScroll.post { formulaScroll.scrollTo(0, 0) }
        mainView.set(engine.beforeCursor, engine.afterCursor, engine.isLongResult)
        subView.text = engine.sub
        updateKeys()
        screen.post { screen.fullScroll(View.FOCUS_DOWN) }
    }

    private fun updateKeys() {
        for (k in keyViews) {
            if (k.key.cls == "shift") k.active = engine.isShiftActive
            if (k.key.subRight) k.precisionActive = k.key.shift == "prec${engine.fractionPrecision}"
        }
    }

    override fun onOpenHelp() {
        overlays.showHelp()
    }

    override fun onHistoryChanged() {
        saveHistory()
        overlays.renderHistory()
    }

    private fun openHistory() {
        overlays.showHistory(
            items = { engine.history },
            onExport = ::exportHistory,
            onClear = { engine.clearHistory() }
        )
    }

    // ------------------------------------------------------------------
    //  Export de l'historique (fichier texte choisi par l'utilisateur)
    // ------------------------------------------------------------------

    private val exportRequest = 42

    private fun exportHistory() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, "historique-construction-master.txt")
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, exportRequest)
        } catch (_: Exception) {
            // No file picker: share the text instead
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, engine.exportText())
            }, "Exporter"))
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode == exportRequest && resultCode == RESULT_OK && uri != null) {
            try {
                contentResolver.openOutputStream(uri)?.use { it.write(engine.exportText().toByteArray(Charsets.UTF_8)) }
            } catch (_: Exception) {
            }
        }
    }

    // ------------------------------------------------------------------
    //  Retour : ferme d'abord la fenêtre ouverte
    // ------------------------------------------------------------------

    private fun updateBackCallback() {
        if (Build.VERSION.SDK_INT < 33) return
        val dispatcher = onBackInvokedDispatcher
        if (overlays.isOpen && backCallback == null) {
            val cb = OnBackInvokedCallback { overlays.closeTop() }
            dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
            backCallback = cb
        } else if (!overlays.isOpen && backCallback != null) {
            dispatcher.unregisterOnBackInvokedCallback(backCallback as OnBackInvokedCallback)
            backCallback = null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (overlays.closeTop()) return
        @Suppress("DEPRECATION")
        super.onBackPressed()
    }

    // ------------------------------------------------------------------
    //  Sauvegarde (mêmes clés que localStorage)
    // ------------------------------------------------------------------

    private fun loadState() {
        themeIndex = prefs.getInt("cmp_theme_index_v2", 0).let { if (it in ThemeSpec.ALL.indices) it else 0 }
        val input = prefs.getString("cmp_current_input", "0") ?: "0"
        engine.restore(
            input,
            prefs.getInt("cmp_cursor_index", input.length),
            prefs.getString("cmp_last_result_value", "0")?.toDoubleOrNull() ?: 0.0,
            prefs.getInt("cmp_last_result_dimensions", 0),
            prefs.getInt("cmp_fraction_precision", 16)
        )
        try {
            val arr = JSONArray(prefs.getString("cmp_history", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                engine.history.add(HistoryItem(o.optString("exp"), o.optString("res"), o.optString("date")))
            }
        } catch (_: Exception) {
        }
    }

    private fun saveState() {
        prefs.edit()
            .putString("cmp_current_input", engine.currentInput)
            .putInt("cmp_cursor_index", engine.cursorIndex)
            .putString("cmp_last_result_value", engine.lastResultValue.toString())
            .putInt("cmp_last_result_dimensions", engine.lastResultDimensions)
            .putInt("cmp_fraction_precision", engine.fractionPrecision)
            .apply()
    }

    private fun saveHistory() {
        val arr = JSONArray()
        for (h in engine.history) arr.put(JSONObject().put("exp", h.exp).put("res", h.res).put("date", h.date))
        prefs.edit().putString("cmp_history", arr.toString()).apply()
    }
}
