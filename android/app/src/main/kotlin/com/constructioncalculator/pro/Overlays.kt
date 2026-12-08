package com.constructioncalculator.pro

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.constructioncalculator.pro.Rich.setRich
import com.constructioncalculator.pro.engine.HistoryItem

/**
 * The windows of the page, drawn over the calculator: welcome, À propos,
 * guide, history panel and the image viewer.
 */
class Overlays(internal val ctx: Context, private val root: FrameLayout, private val onChange: () -> Unit) {

    var theme: ThemeSpec = ThemeSpec.ALL[0]
    private val open = ArrayList<View>()
    val isOpen get() = open.isNotEmpty()

    internal val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    internal val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    private fun dp(v: Float) = ctx.dp(v)
    private fun dpi(v: Float) = ctx.dpi(v)

    fun closeTop(): Boolean {
        val v = open.lastOrNull() ?: return false
        close(v)
        return true
    }

    private fun close(v: View) {
        if (!open.remove(v)) return
        if (v === historyPanel) {
            val panel = (v as ViewGroup).getChildAt(0)
            panel.animate().translationX(panel.width.toFloat()).setDuration(300).withEndAction { root.removeView(v) }.start()
            historyPanel = null
            historyList = null
        } else {
            root.removeView(v)
        }
        onChange()
    }

    private fun add(v: View) {
        root.addView(v, FrameLayout.LayoutParams(MATCH, MATCH))
        open.add(v)
        onChange()
    }

    // ---------- small builders ----------

    internal fun lp(w: Int = MATCH, h: Int = WRAP, top: Float = 0f, bottom: Float = 0f, gravity: Int = -1) =
        LinearLayout.LayoutParams(w, h).apply {
            topMargin = dpi(top); bottomMargin = dpi(bottom)
            if (gravity != -1) this.gravity = gravity
        }

    internal fun text(
        s: CharSequence, size: Float = rem(1f), color: Int = theme.modalText, bold: Boolean = false,
        center: Boolean = false, lineHeight: Float = 0f, typeface: Typeface? = null
    ) = TextView(ctx).apply {
        text = s
        sizeDp(size)
        setTextColor(color)
        if (typeface != null) this.typeface = typeface else if (bold) this.typeface = BOLD
        gravity = if (center) Gravity.CENTER_HORIZONTAL else Gravity.START
        includeFontPadding = false
        if (lineHeight > 0f) setLineSpacing(dp(size) * lineHeight - paint.fontSpacing, 1f)
    }

    internal fun rich(
        html: String, size: Float = rem(1f), color: Int = theme.modalText, center: Boolean = false,
        lineHeight: Float = 0f, typeface: Typeface? = null, onLink: ((String) -> Unit)? = null
    ) = text("", size, color, center = center, lineHeight = lineHeight, typeface = typeface).apply {
        setRich(ctx, html, theme, onLink ?: { url -> openUrl(url) })
    }

    private fun openUrl(url: String) {
        if (!url.startsWith("http")) return
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    private fun hr() = View(ctx).apply { setBackgroundColor(theme.hr) }

    /** .modal-content button */
    private fun modalButton(label: String, bg: Int, onClick: () -> Unit) = TextView(ctx).apply {
        text = label
        sizeDp(13.33f)
        typeface = BOLD
        setTextColor(Color.BLACK)
        gravity = Gravity.CENTER
        background = BoxDrawable(bg, dp(10f))
        setPadding(dpi(20f), dpi(10f), dpi(20f), dpi(10f))
        isClickable = true
        setOnClickListener { onClick() }
    }

    private fun logoText(size: Float, label: String, color: Int): TextView {
        val tv = text(label, size, color, bold = true, center = true)
        val icon = ctx.resources.getDrawable(R.mipmap.ic_launcher, null)
        val s = (dp(size) * 1.2f).toInt()
        icon.setBounds(0, 0, s, s)
        tv.setCompoundDrawables(icon, null, null, null)
        tv.compoundDrawablePadding = dpi(4f)
        return tv
    }

    /** .modal + .modal-content */
    private fun modal(
        maxShare: Float, closeOnBackdrop: Boolean, center: Boolean, footer: String?,
        build: (LinearLayout, ScrollView) -> Unit
    ): FrameLayout {
        val frame = FrameLayout(ctx).apply {
            setBackgroundColor(Color.argb(191, 0, 0, 0))
            isClickable = true
        }
        val card = CardLayout(ctx, maxShare).apply {
            background = BoxDrawable(theme.modalBg, dp(18f), theme.modalBorder, if (theme.modalBorder != 0) dp(1f) else 0f)
            val p = dpi(25f)
            setPadding(p, p, p, p)
            footerGap = dpi(20f)
            isClickable = true
        }
        val scroll = ScrollView(ctx).apply { isFillViewport = false; overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS }
        val content = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (center) Gravity.CENTER_HORIZONTAL else Gravity.START
        }
        scroll.addView(content, FrameLayout.LayoutParams(MATCH, WRAP))
        card.addView(scroll)
        if (footer != null) {
            card.addView(TextView(ctx).apply {
                text = footer
                sizeDp(13.33f)
                typeface = BOLD
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
                background = BoxDrawable(Color.parseColor("#ffb300"), dp(10f))
                setPadding(dpi(12f), dpi(12f), dpi(12f), dpi(12f))
                setOnClickListener { close(frame) }
            })
        }
        frame.addView(card, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))
        if (closeOnBackdrop) frame.setOnClickListener { close(frame) }
        build(content, scroll)
        add(frame)
        return frame
    }

    // ---------- Bienvenue ----------

    fun showWelcome(onAccept: () -> Unit, onQuit: () -> Unit) {
        var frame: View? = null
        frame = modal(.85f, closeOnBackdrop = false, center = true, footer = null) { c, _ ->
            c.addView(logoText(rem(1.5f), "Bienvenue", theme.helpTitle), lp(WRAP))
            c.addView(rich("<b>Construction calculator Pro</b>", center = true), lp())

            val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            for (line in listOf(
                "✅ 100 % gratuite", "✅ Sans publicité", "✅ Sans collecte de données",
                "✅ Calculs effectués localement sur votre appareil"
            )) box.addView(text(line), lp(top = 6f, bottom = 6f))
            c.addView(box, lp(WRAP, top = 15f, bottom = 15f))

            c.addView(rich(
                "En utilisant cette application, vous acceptez les conditions d'utilisation, " +
                    "la limitation de responsabilité et la politique de confidentialité disponibles " +
                    "dans la section <b>« À propos »</b>.", center = true
            ), lp())
            c.addView(rich("☕ Me soutenir volontairement dans <b>« À propos »</b>.", color = theme.coffeeFg, center = true).apply {
                typeface = BOLD
                background = BoxDrawable(theme.coffeeBg, dp(10f), Color.argb(77, 255, 179, 0), dp(1f))
                setPadding(dpi(10f), dpi(10f), dpi(10f), dpi(10f))
            }, lp(top = 15f))
            c.addView(text("Merci et bon chantier !", center = true), lp())

            val actions = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            actions.addView(modalButton("J'accepte", theme.accent) {
                onAccept()
                frame?.let { close(it) }
            })
            actions.addView(modalButton("Quitter", theme.accent) { onQuit() },
                LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dpi(4f) })
            c.addView(actions, lp(WRAP, top = 20f))
        }
    }

    // ---------- À propos ----------

    fun showAbout() {
        modal(.85f, closeOnBackdrop = true, center = true, footer = "Fermer") { c, _ ->
            c.addView(logoText(rem(1.17f), "Construction calculator Pro", theme.accent), lp(WRAP, bottom = 10f))
            c.addView(text(
                "Calculatrice professionnelle pour la construction, la charpente, les toitures, " +
                    "les escaliers et les conversions impériales / métriques.", center = true
            ), lp())
            c.addView(hr(), lp(h = dpi(1f), top = 15f, bottom = 15f))

            // ❤️ Me payer un café
            c.addView(text("❤️ Me payer un café ☕ ", rem(1.17f), Color.parseColor("#ff6b6b"), bold = true, center = true),
                lp(WRAP, top = 15f, bottom = 10f))
            c.addView(text("Si vous aimez l'application et vouloir me soutenir", center = true), lp())
            c.addView(rich(
                "<b>Virement Interac :</b><br>📱 +1 (514) 233-1802<br>✉️ milasoasederafanom@gmail.com<br><br>" +
                    "Si une réponse est demandée,<br>utilisez le mot : <b>\"calculatrice\"</b><br><br>" +
                    "<b>PayPal (anonyme) :</b><br>" +
                    "<a href=\"https://www.paypal.com/paypalme/volamaika\">paypal.me/volamaika</a>",
                size = rem(.9f), center = true, lineHeight = 1.6f
            ).apply {
                background = BoxDrawable(theme.supportBg, dp(10f), leftColor = theme.supportBorder, leftWidth = dp(4f))
                setPadding(dpi(12f), dpi(12f), dpi(12f), dpi(12f))
            }, lp(top = 10f))
            val thanks = text("❤️ Un gros merci pour votre soutien !", color = Color.parseColor("#ff6b6b"), bold = true, center = true)
            c.addView(thanks, lp(WRAP, top = 12f))
            heartbeat(thanks)

            c.addView(hr(), lp(h = dpi(1f), top = 15f, bottom = 15f))
            c.addView(rich("<b>Développé par :</b><br>Fanomezanjanahary Milasoa Sedera", center = true), lp())
            c.addView(rich("<b>Version :</b><br>1.0 Stable", center = true), lp())
            c.addView(rich(
                "<b>Fonctionnalités :</b><br>✔ Calculs impériaux et métriques<br>✔ Surfaces et volumes<br>" +
                    "✔ Conversions automatiques<br>✔ Roof Master<br>✔ Hip / Valley<br>✔ Stair Master<br>" +
                    "✔ Historique des calculs<br>✔ Fonctions SHIFT<br>✔ Gestion des dimensions", center = true
            ), lp())
            c.addView(text("© 2026 Construction calculator Pro\nTous droits réservés.", rem(.85f), center = true).apply { alpha = .7f },
                lp(top = 15f))
            c.addView(hr(), lp(h = dpi(1f), top = 15f, bottom = 15f))
            c.addView(legal(), lp(top = 20f))
        }
    }

    private fun heartbeat(v: View) {
        ObjectAnimator.ofPropertyValuesHolder(
            v,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.08f, 1f, 1.08f, 1f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.08f, 1f, 1.08f, 1f)
        ).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    /** <details class="legal-collapse"> */
    private fun legal(): View {
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = BoxDrawable(theme.legalBg, dp(12f), Color.argb(38, 255, 255, 255), dp(1f))
        }
        val summary = text(
            "⚖️ Conditions d'utilisation, confidentialité et limitation de responsabilité",
            color = theme.legalSummary, bold = true, center = true
        ).apply { setPadding(dpi(14f), dpi(14f), dpi(14f), dpi(14f)) }
        val content = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(14f), 0, dpi(14f), dpi(14f))
            visibility = View.GONE
        }
        fun h3(s: String) = content.addView(
            text(s, rem(1.17f), Color.parseColor("#ffb300"), bold = true, center = true),
            lp(top = 18f, bottom = 8f)
        )
        fun p(s: String) = content.addView(text(s, rem(.9f), theme.legalText, center = true, lineHeight = 1.6f), lp())

        h3("Acceptation des conditions")
        p("En utilisant Construction calculator Pro, l'utilisateur reconnaît avoir lu, compris et accepté les présentes conditions d'utilisation.")
        h3("Limitation de responsabilité")
        p("Construction calculator Pro est un outil d'aide au calcul destiné aux domaines de la construction, de la charpente, de la toiture, des escaliers, des conversions de mesures, des surfaces et des volumes.")
        p("Malgré tous les efforts apportés à son développement, aucune garantie n'est offerte quant à l'exactitude, l'exhaustivité ou l'adéquation des résultats obtenus.")
        p("L'utilisateur demeure seul responsable de la vérification des calculs, des dimensions, des matériaux, des quantités, des plans, des devis, des normes applicables et de la conformité aux règlements en vigueur.")
        p("Les résultats fournis par l'application doivent être considérés comme une aide à la décision et non comme un avis professionnel.")
        p("Le développeur ne pourra être tenu responsable de toute erreur, omission, perte financière, dommage matériel, blessure, retard de chantier, non-conformité ou conséquence directe ou indirecte résultant de l'utilisation de l'application.")
        h3("Absence de garantie")
        p("L'application est fournie gratuitement « telle quelle », sans aucune garantie expresse ou implicite.")
        p("Le développeur ne garantit pas que l'application répondra à tous les besoins de l'utilisateur, qu'elle sera exempte d'erreurs ou qu'elle conviendra à une utilisation particulière.")
        h3("Confidentialité et protection des données")
        p("Le respect de la vie privée des utilisateurs est une priorité.")
        for (li in listOf(
            "Aucune donnée personnelle n'est collectée.",
            "Aucune information n'est transmise à des serveurs externes.",
            "Aucune donnée n'est partagée avec des tiers.",
            "Aucun système de suivi publicitaire n'est utilisé.",
            "Aucun profilage des utilisateurs n'est effectué.",
            "Tous les calculs sont exécutés localement sur l'appareil de l'utilisateur."
        )) content.addView(text("• $li", rem(.9f), theme.legalText, center = true, lineHeight = 1.6f), lp(bottom = 6f))
        p("Aucune donnée personnelle n'est vendue, louée ou transmise à qui que ce soit.")
        h3("Gratuité")
        p("Construction calculator Pro est offert gratuitement.")
        p("L'application ne contient aucun achat obligatoire, aucun abonnement et aucune publicité intrusive.")
        p("Les contributions volontaires sont entièrement facultatives et servent uniquement à soutenir le développement futur du projet.")
        h3("Modifications futures")
        p("Le développeur se réserve le droit de corriger, modifier, améliorer ou retirer certaines fonctionnalités de l'application à tout moment et sans préavis.")
        h3("Remerciements")
        p("Merci d'utiliser Construction calculator Pro.")
        p("Votre soutien, vos commentaires et vos suggestions contribuent directement à l'amélioration du projet.")
        p("Bon chantier et travaillez toujours de façon sécuritaire.")

        summary.setOnClickListener {
            content.visibility = if (content.visibility == View.GONE) View.VISIBLE else View.GONE
        }
        box.addView(summary, lp())
        box.addView(content, lp())
        return box
    }

    // ---------- Guide d'utilisation ----------

    fun showHelp() {
        if (open.any { it.tag == "help" }) return
        val frame = modal(.9f, closeOnBackdrop = true, center = false, footer = "Fermer") { c, scroll ->
            HelpContent(this).build(c, scroll)
        }
        frame.tag = "help"
    }

    // ---------- Visionneuse d'image ----------

    internal fun showImage(asset: String) {
        var scale = 1f
        val frame = FrameLayout(ctx).apply {
            setBackgroundColor(Color.argb(242, 0, 0, 0))
            isClickable = true
        }
        val bitmap = ctx.assets.open(asset).use { BitmapFactory.decodeStream(it) }
        val image = ImageView(ctx).apply {
            setImageBitmap(bitmap)
            scaleType = ImageView.ScaleType.FIT_XY
        }
        val hScroll = HorizontalScrollView(ctx).apply { isFillViewport = true }
        val vScroll = ScrollView(ctx)
        val holder = FrameLayout(ctx).apply { setPadding(dpi(20f), dpi(70f), dpi(20f), dpi(30f)) }
        holder.addView(image)
        hScroll.addView(holder)
        vScroll.addView(hScroll)
        frame.addView(vScroll, FrameLayout.LayoutParams(MATCH, MATCH))

        fun apply() {
            val baseW = root.width - dpi(40f)
            val w = (baseW * scale).toInt()
            val h = (w.toFloat() * bitmap.height / bitmap.width).toInt()
            image.layoutParams = FrameLayout.LayoutParams(w, h)
        }

        val bar = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        fun tool(label: String, onClick: () -> Unit) = TextView(ctx).apply {
            text = label
            sizeDp(rem(1.1f))
            setTextColor(Color.WHITE)
            background = BoxDrawable(Color.parseColor("#d32f2f"), dp(8f))
            setPadding(dpi(12f), dpi(8f), dpi(12f), dpi(8f))
            setOnClickListener { onClick() }
        }
        bar.addView(tool("−") { scale = Math.max(scale - .25f, 1f); apply() })
        bar.addView(tool("100%") { scale = 1f; apply() }, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dpi(8f) })
        bar.addView(tool("+") { scale = Math.min(scale + .25f, 4f); apply() }, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dpi(8f) })
        bar.addView(tool("✕") { close(frame) }, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dpi(8f) })
        frame.addView(bar, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END).apply {
            topMargin = dpi(14f); rightMargin = dpi(14f)
        })
        apply()
        add(frame)
    }

    // ---------- Historique ----------

    private var historyPanel: FrameLayout? = null
    private var historyList: LinearLayout? = null
    private var historyItems: () -> List<HistoryItem> = { emptyList() }

    fun showHistory(items: () -> List<HistoryItem>, onExport: () -> Unit, onClear: () -> Unit) {
        if (historyPanel != null) return
        historyItems = items
        val frame = FrameLayout(ctx)
        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(theme.historyBg)
            isClickable = true
        }

        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpi(18f), dpi(18f), dpi(18f), dpi(18f))
        }
        header.addView(text("Historique", rem(1.17f), theme.modalText, bold = true), LinearLayout.LayoutParams(0, WRAP, 1f))
        header.addView(text("✕", rem(1.4f), theme.modalText).apply { setOnClickListener { close(frame) } })
        panel.addView(header, lp())
        panel.addView(View(ctx).apply { setBackgroundColor(Color.parseColor("#333333")) }, lp(h = dpi(1f)))

        val list = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(12f), dpi(12f), dpi(12f), dpi(12f))
        }
        val scroll = ScrollView(ctx)
        scroll.addView(list)
        panel.addView(scroll, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val footer = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dpi(12f), dpi(12f), dpi(12f), dpi(12f))
        }
        fun footerButton(label: String, onClick: () -> Unit) = TextView(ctx).apply {
            text = label
            sizeDp(13.33f)
            typeface = BOLD
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = BoxDrawable(Color.parseColor("#efefef"), dp(10f))
            setOnClickListener { onClick() }
        }
        footer.addView(footerButton("Exporter", onExport), LinearLayout.LayoutParams(0, dpi(44f), 1f))
        footer.addView(footerButton("Effacer", onClear), LinearLayout.LayoutParams(0, dpi(44f), 1f).apply { leftMargin = dpi(10f) })
        panel.addView(footer, lp())

        val width = Math.min(root.width, dpi(420f))
        frame.addView(panel, FrameLayout.LayoutParams(width, MATCH, Gravity.END))
        historyPanel = frame
        historyList = list
        renderHistory()
        add(frame)
        panel.translationX = width.toFloat()
        panel.animate().translationX(0f).setDuration(300).start()
    }

    fun renderHistory() {
        val list = historyList ?: return
        list.removeAllViews()
        val items = historyItems()
        if (items.isEmpty()) {
            list.addView(text("Aucun calcul enregistré", color = Color.parseColor("#aaaaaa"), center = true), lp())
            return
        }
        for (item in items) {
            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                background = BoxDrawable(Color.parseColor("#2d2d2d"), dp(10f), leftColor = theme.accent, leftWidth = dp(4f))
                setPadding(dpi(16f), dpi(12f), dpi(12f), dpi(12f))
            }
            box.addView(text(item.date, 13.33f, Color.parseColor("#aaaaaa")), lp())
            box.addView(text(item.exp, color = Color.WHITE, bold = true), lp(top = 6f))
            box.addView(text("= " + item.res, color = Color.parseColor("#ffb300"), bold = true), lp(top = 6f))
            list.addView(box, lp(bottom = 10f))
        }
    }

    /** Rounded corners and shadow for the screenshots of the guide. */
    internal fun roundOutline(v: View, radius: Float) {
        v.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radius)
            }
        }
        v.clipToOutline = true
    }
}
