package com.constructioncalculator.pro

import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** The guide (#helpModal of index.html), section by section. */
class HelpContent(private val ov: Overlays) {

    private val ctx = ov.ctx
    private val theme = ov.theme
    private val sections = HashMap<String, View>()
    private lateinit var scroll: ScrollView

    private fun dp(v: Float) = ctx.dp(v)
    private fun dpi(v: Float) = ctx.dpi(v)

    private val toc = listOf(
        "g-ecran" to "L’écran", "g-base" to "Calcul simple", "g-pieds" to "Pieds et pouces",
        "g-fractions" to "Fractions", "g-metrique" to "Métrique", "g-surfaces" to "Surfaces et volumes",
        "g-shift" to "SHIFT", "g-precision" to "Précision", "g-conv" to "Conversions",
        "g-corriger" to "Corriger", "g-ans" to "Ans", "g-racines" to "Racines", "g-toiture" to "Toiture",
        "g-hip" to "Arêtier / noue", "g-escalier" to "Escalier", "g-historique" to "Historique",
        "g-reglages" to "Thèmes et installation", "g-erreurs" to "Messages"
    )

    private fun goTo(id: String) {
        val target = sections[id.removePrefix("#")] ?: return
        scroll.smoothScrollTo(0, (target.top - dpi(10f)).coerceAtLeast(0))
    }

    fun build(c: LinearLayout, scroll: ScrollView) {
        this.scroll = scroll
        c.addView(ov.text("Guide d’utilisation", rem(1.5f), theme.helpTitle, bold = true, center = true), ov.lp())
        c.addView(ov.rich(
            "Calculatrice de chantier : pieds, pouces et fractions, métrique, surfaces, volumes, toiture et escaliers. " +
                "Sur les captures, les <dot>1</dot> <dot>2</dot> … montrent l’ordre des touches. " +
                "Touchez une capture pour l’agrandir.",
            color = theme.intro, lineHeight = 1.5f
        ), ov.lp(bottom = 15f))

        val flow = FlowLayout(ctx, dpi(6f))
        for ((id, label) in toc) {
            flow.addView(TextView(ctx).apply {
                text = label
                sizeDp(rem(.8f))
                typeface = BOLD
                setTextColor(theme.modalText)
                background = BoxDrawable(Color.argb(31, 255, 179, 0), dp(999f), Color.argb(115, 255, 179, 0), dp(1f))
                setPadding(dpi(10f), dpi(6f), dpi(10f), dpi(6f))
                setOnClickListener { goTo(id) }
            })
        }
        c.addView(flow, ov.lp(top = 4f, bottom = 16f))

        section(c, "g-ecran", "1. L’écran et les touches") {
            img("guide/01-ecran.webp")
            steps(true,
                "<b>Écran</b> : en haut le calcul tapé, au centre la saisie ou le résultat (avec le curseur), en bas l’équivalent métrique ou une information.",
                "<b>Toiture</b> : Pitch, Rise, Run, Diag et Hip/V. <b>SHIFT</b> active les petites inscriptions des touches (1/8, 1/16, 1/32 = arrondi des fractions).",
                "<b>Unités</b> (touches bleu pâle) : m, cm, mm, Yds, Feet, Inch.",
                "<b>Pavé</b> : chiffres, opérateurs, <kbd>/</kbd> pour les fractions, <kbd>Conv</kbd>, <kbd>√x</kbd>, <kbd>Ans</kbd>.",
                "<b>En haut</b> : 🎨 thème, ℹ️ à propos, 📜 historique. Ce guide s’ouvre avec <kbd>SHIFT</kbd> <kbd>C</kbd> (inscription « Aide »)."
            )
        }
        section(c, "g-base", "2. Calcul simple") {
            p("Comme une calculatrice normale. <kbd>÷</kbd> divise ; la touche <kbd>/</kbd> sert aux fractions de pouce.")
            example("<kbd>4</kbd><kbd>5</kbd> <kbd>×</kbd> <kbd>2</kbd> <kbd>=</kbd> → 90<br>" +
                "<kbd>(</kbd> 10 <kbd>+</kbd> 5 <kbd>)</kbd> <kbd>×</kbd> 2 <kbd>=</kbd> → 30")
        }
        section(c, "g-pieds", "3. Pieds et pouces") {
            p("Tapez le nombre, puis l’unité : <kbd>Feet</kbd> écrit <code>'</code>, <kbd>Inch</kbd> écrit <code>\"</code>.")
            img("guide/03-pieds-pouces.webp")
            example("5 <kbd>Feet</kbd> 6 <kbd>Inch</kbd> <kbd>+</kbd> 3 <kbd>Feet</kbd> 8 <kbd>Inch</kbd> <kbd>=</kbd> → 9'2\" (279.4 cm)")
            tip("💡 Les fractions sont arrondies au 1/16\" (réglable, voir <a href=\"#g-precision\">Précision</a>). " +
                "Les nombres décimaux ont 2 chiffres après la virgule. Un nombre sans unité ajouté à une longueur compte en pouces : 5' + 6 = 5'6\".")
        }
        section(c, "g-fractions", "4. Fractions de pouce") {
            p("Après les pouces, tapez le numérateur, <kbd>/</kbd>, puis le dénominateur. La fraction s’écrit <code>4 1/8\"</code>.")
            img("guide/04-fractions.webp")
            example("4 <kbd>Inch</kbd> 1 <kbd>/</kbd> 8 <kbd>+</kbd> 2 <kbd>Inch</kbd> 3 <kbd>/</kbd> 4 <kbd>=</kbd> → 6 7/8\"<br>" +
                "8 <kbd>Feet</kbd> 2 <kbd>Inch</kbd> 1 <kbd>/</kbd> 2 → 8'2 1/2\"<br>" +
                "3 <kbd>/</kbd> 8 <kbd>Inch</kbd> → 3/8\"")
            tip("💡 Pas besoin de fermer le pouce : le <code>\"</code> s’ajoute tout seul quand vous tapez " +
                "<kbd>+</kbd> <kbd>-</kbd> <kbd>×</kbd> <kbd>÷</kbd> <kbd>)</kbd> ou <kbd>=</kbd>.")
        }
        section(c, "g-metrique", "5. Métrique et mélange d’unités") {
            p("Vous pouvez mélanger m, cm, mm, pieds, pouces et yards dans un même calcul. Le résultat s’affiche en pieds-pouces, avec les cm en dessous.")
            example("1 <kbd>m</kbd> <kbd>+</kbd> 2 <kbd>Inch</kbd> <kbd>=</kbd> → 3'5 3/8\" (105.08 cm)<br>" +
                "250 <kbd>cm</kbd> <kbd>-</kbd> 120 <kbd>mm</kbd> <kbd>=</kbd> → 7'9 11/16\" (238 cm)")
            tip("💡 Pour un résultat en mètres, utilisez <a href=\"#g-conv\">Conv</a>.")
        }
        section(c, "g-surfaces", "6. Surfaces et volumes") {
            p("Deux longueurs multipliées donnent une surface, trois un volume. Le résultat est en feet² ou feet³, avec m² ou m³ en dessous.")
            img("guide/06-volume.webp")
            example("12 <kbd>Feet</kbd> <kbd>×</kbd> 8 <kbd>Feet</kbd> <kbd>=</kbd> → 96 feet² (8.92 m²)<br>" +
                "12 <kbd>Feet</kbd> <kbd>×</kbd> 8 <kbd>Feet</kbd> <kbd>×</kbd> 4 <kbd>Inch</kbd> <kbd>=</kbd> → 32 feet³ (0.91 m³)<br>" +
                "96 <kbd>SHIFT</kbd> <kbd>Feet</kbd> <kbd>÷</kbd> 8 <kbd>Feet</kbd> <kbd>=</kbd> → 12'0\"")
            tip("💡 Exemple : une dalle de 12' × 8' sur 4\" d’épaisseur = 32 pi³ de béton.")
        }
        section(c, "g-shift", "7. SHIFT") {
            p("Appuyez sur <kbd>SHIFT</kbd> (il s’allume), puis sur la touche : vous obtenez la petite inscription au-dessus d’elle. SHIFT s’éteint tout seul.")
            table(.55f, false,
                "<kbd>SHIFT</kbd> <kbd>m</kbd>" to "→ m²",
                "<kbd>SHIFT</kbd> <kbd>cm</kbd>" to "→ cm²",
                "<kbd>SHIFT</kbd> <kbd>mm</kbd>" to "→ m³",
                "<kbd>SHIFT</kbd> <kbd>Feet</kbd>" to "→ feet²",
                "<kbd>SHIFT</kbd> <kbd>Inch</kbd>" to "→ feet³",
                "<kbd>SHIFT</kbd> <kbd>inch²</kbd>" to "→ inch³",
                "<kbd>SHIFT</kbd> <kbd>√x</kbd>" to "→ ³√x (racine cubique)",
                "<kbd>SHIFT</kbd> <kbd>=</kbd>" to "→ Ans",
                "<kbd>SHIFT</kbd> <kbd>C</kbd>" to "→ ce guide (Aide)",
                "<kbd>SHIFT</kbd> <kbd>Pitch</kbd>" to "→ fractions au 1/8\"",
                "<kbd>SHIFT</kbd> <kbd>Rise</kbd>" to "→ fractions au 1/16\"",
                "<kbd>SHIFT</kbd> <kbd>Run</kbd>" to "→ fractions au 1/32\""
            )
        }
        section(c, "g-precision", "8. Précision des fractions") {
            p("Choisissez l’arrondi des résultats en pieds-pouces. Par défaut : <b>1/16\"</b>. L’inscription en haut à droite de Pitch, Rise et Run montre la précision ; celle qui est active est soulignée.")
            example("<kbd>SHIFT</kbd> <kbd>Pitch</kbd> → au 1/8\"<br>" +
                "<kbd>SHIFT</kbd> <kbd>Rise</kbd> → au 1/16\" (par défaut)<br>" +
                "<kbd>SHIFT</kbd> <kbd>Run</kbd> → au 1/32\"<br>" +
                "10 <kbd>Inch</kbd> <kbd>÷</kbd> 3 <kbd>=</kbd> → 3 5/16\" · 3 3/8\" · 3 11/32\"")
            tip("💡 Le résultat affiché change tout de suite, et votre choix est gardé à la prochaine ouverture.")
        }
        section(c, "g-conv", "9. Conversions") {
            p("Tapez la valeur, appuyez sur <kbd>Conv</kbd> (il s’allume), puis sur l’unité voulue.")
            img("guide/08-conversion.webp")
            example("3 <kbd>m</kbd> <kbd>Conv</kbd> <kbd>Feet</kbd> → 9'10 1/8\"<br>" +
                "10 <kbd>Feet</kbd> <kbd>Conv</kbd> <kbd>m</kbd> → 3.05m<br>" +
                "96 <kbd>SHIFT</kbd> <kbd>Feet</kbd> <kbd>Conv</kbd> <kbd>SHIFT</kbd> <kbd>m</kbd> → 8.92 m²<br>" +
                "6.375 <kbd>Conv</kbd> <kbd>/</kbd> → 6 3/8\" (décimal en fraction)")
            tip("💡 Appuyez de nouveau sur <kbd>Conv</kbd> pour annuler.")
        }
        section(c, "g-corriger", "10. Corriger une saisie") {
            steps(false,
                "<kbd>⌫</kbd> efface le dernier caractère, ou l’unité entière : <code>4inch²</code> → <code>4</code>.",
                "<kbd>◄</kbd> <kbd>►</kbd> déplacent le curseur. Il saute par-dessus les unités : <code>4|inch²</code>.",
                "Tapez ensuite pour insérer à l’endroit du curseur.",
                "<kbd>C</kbd> efface tout.",
                "Après « Erreur » ou « Syntaxe invalide », <kbd>⌫</kbd> <kbd>◄</kbd> ou <kbd>►</kbd> ramènent votre saisie pour la corriger."
            )
        }
        section(c, "g-ans", "11. Continuer un calcul et Ans") {
            p("Après un résultat, tapez directement un opérateur pour continuer. <kbd>Ans</kbd> insère le dernier résultat n’importe où.")
            example("5 <kbd>Feet</kbd> <kbd>+</kbd> 5 <kbd>Feet</kbd> <kbd>=</kbd> → 10'0\"<br>" +
                "<kbd>×</kbd> 2 <kbd>=</kbd> → 20'0\"<br>" +
                "3 <kbd>Feet</kbd> <kbd>+</kbd> <kbd>Ans</kbd> <kbd>=</kbd> → 23'0\"")
            tip("💡 Un chiffre tapé après un résultat commence un nouveau calcul.")
        }
        section(c, "g-racines", "12. Racines") {
            p("Tapez la valeur, puis <kbd>√x</kbd> (ou <kbd>SHIFT</kbd> <kbd>√x</kbd> pour ³√x). Les unités suivent.")
            example("144 <kbd>√x</kbd> → 12<br>" +
                "64 <kbd>SHIFT</kbd> <kbd>Feet</kbd> <kbd>√x</kbd> → 8'0\" (côté d’un carré de 64 pi²)<br>" +
                "64 <kbd>SHIFT</kbd> <kbd>Inch</kbd> <kbd>SHIFT</kbd> <kbd>√x</kbd> → 4'0\" (côté d’un cube de 64 pi³)")
        }
        section(c, "g-toiture", "13. Toiture : Pitch, Rise, Run, Diag") {
            diagram(false)
            steps(false,
                "<b>Pitch</b> : pente en pouces de montée par 12\" de course (6 = 6/12).",
                "<b>Rise</b> : hauteur. <b>Run</b> : course horizontale. <b>Diag</b> : longueur du chevron sur la course (sans le débord).",
                "Entrez <b>deux</b> de ces valeurs : tapez la valeur, puis sa touche. L’app calcule les deux autres."
            )
            img("guide/12-toiture.webp")
            example("6 <kbd>Pitch</kbd> 12 <kbd>Feet</kbd> <kbd>Run</kbd><br>→ Rise 6'0\" · Run 12'0\" · Diag 13'5\" · Pitch 6")
            tip("💡 Une fois le toit calculé, une nouvelle longueur garde la même pente : 10 <kbd>Feet</kbd> <kbd>Run</kbd> recalcule tout. " +
                "Pour changer de pente, entrez d’abord la nouvelle pente, puis une longueur. <kbd>Pitch</kbd> sans nombre = 4/12.")
        }
        section(c, "g-hip", "14. Arêtier / noue (Hip/V)") {
            p("Après un calcul de toiture (Pitch et Run connus), appuyez sur <kbd>Hip/V</kbd> : longueur de l’arêtier ou de la noue, pour deux versants de même pente.")
            example("6 <kbd>Pitch</kbd> 12 <kbd>Feet</kbd> <kbd>Run</kbd> <kbd>Hip/V</kbd> → 18'0\"")
        }
        section(c, "g-escalier", "15. Escalier (Stair)") {
            diagram(true)
            p("<b>Hauteur totale seulement</b> : tapez la hauteur de plancher à plancher, puis <kbd>Stair</kbd>.")
            img("guide/14-escalier.webp")
            example("8 <kbd>Feet</kbd> 2 <kbd>Inch</kbd> <kbd>Stair</kbd><br>→ 14R à 7\" | G: 10 1/2\"<br>→ Limon 13'8 1/16\" | Recul total 11'4 1/2\"")
            steps(false,
                "<b>14R à 7\"</b> : 14 contremarches de 7\" chacune.",
                "<b>G</b> : giron (profondeur de marche). <b>Limon</b> : longueur du limon. <b>Recul total</b> : longueur au sol."
            )
            p("<b>Avec une longueur disponible</b> : entrez la hauteur avec <kbd>Rise</kbd> et la longueur au sol avec <kbd>Run</kbd>, puis <kbd>Stair</kbd>. " +
                "L’app vérifie les limites d’un escalier privé (contremarche de 125 à 200 mm, giron de 210 à 355 mm).")
            example("9 <kbd>Feet</kbd> <kbd>Rise</kbd> 12 <kbd>Feet</kbd> <kbd>Run</kbd> <kbd>Stair</kbd><br>→ 15R à 7 3/16\" | G: 10 5/16\" · ✅ Conforme CNB/QC privé")
            tip("⚠️ Vérifiez toujours le code du bâtiment de votre région avant de construire.")
        }
        section(c, "g-historique", "16. Historique") {
            p("📜 ouvre les 100 derniers calculs, avec la date. <b>Exporter</b> enregistre un fichier texte ; <b>Effacer</b> vide la liste. L’historique reste sur votre téléphone.")
        }
        section(c, "g-reglages", "17. Thèmes") {
            steps(false,
                "🎨 passe au thème suivant (6 thèmes). Votre choix est gardé.",
                "L’app fonctionne entièrement sans Internet."
            )
        }
        section(c, "g-erreurs", "18. Messages") {
            table(.42f, true,
                "Dimensions incompatibles" to "Addition de mesures différentes, ex. 3' + 2 feet².",
                "Syntaxe invalide" to "Calcul incomplet, ex. 3 + × . Corrigez avec ◄ ►.",
                "Entrez une longueur avant RUN" to "Tapez la valeur avant d’appuyer sur Rise, Run ou Diag.",
                "Manque Pitch &amp; Run" to "Faites un calcul de toiture avant Hip/V.",
                "H. Totale ?" to "Tapez la hauteur avant Stair."
            )
        }
    }

    // ---------- blocks of a section ----------

    private inner class Section(val box: LinearLayout) {
        private var count = 0
        private fun add(v: View, top: Float, bottom: Float = 0f, w: Int = ov.MATCH, gravity: Int = -1) {
            box.addView(v, ov.lp(w, ov.WRAP, top = if (count == 0) 0f else top, bottom = bottom, gravity = gravity))
            count++
        }

        fun p(html: String) = add(ov.rich(html, rem(.92f), theme.sectionP, lineHeight = 1.45f, onLink = ::goTo), 8f)

        fun tip(html: String) = add(ov.rich(html, rem(.92f), theme.sectionP, lineHeight = 1.45f, onLink = ::goTo).apply {
            background = BoxDrawable(Color.argb(31, 255, 179, 0), dp(8f))
            setPadding(dpi(10f), dpi(8f), dpi(10f), dpi(8f))
        }, 10f)

        fun example(html: String) = add(ov.rich(html, rem(.86f), theme.exampleFg, lineHeight = 1.5f, typeface = android.graphics.Typeface.MONOSPACE).apply {
            background = BoxDrawable(theme.exampleBg, dp(6f), leftColor = theme.exampleBorder, leftWidth = dp(2f), leftDashed = true, dash = dp(4f))
            setPadding(dpi(12f), dpi(10f), dpi(10f), dpi(10f))
        }, 8f)

        fun steps(ordered: Boolean, vararg items: String) {
            val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            items.forEachIndexed { i, html ->
                val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(ov.text(if (ordered) "${i + 1}." else "•", rem(.92f), theme.sectionText, lineHeight = 1.5f).apply {
                    gravity = Gravity.END
                }, LinearLayout.LayoutParams(dpi(16f), ov.WRAP).apply { rightMargin = dpi(4f) })
                row.addView(ov.rich(html, rem(.92f), theme.sectionText, lineHeight = 1.5f, onLink = ::goTo),
                    LinearLayout.LayoutParams(0, ov.WRAP, 1f))
                list.addView(row, ov.lp(bottom = 6f))
            }
            add(list, 8f)
        }

        fun img(asset: String) {
            val bitmap = ctx.assets.open(asset).use { BitmapFactory.decodeStream(it) }
            val image = object : ImageView(ctx) {
                override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                    val w = Math.min(MeasureSpec.getSize(widthMeasureSpec), dpi(230f))
                    setMeasuredDimension(w, w * bitmap.height / bitmap.width)
                }
            }
            image.setImageBitmap(bitmap)
            image.scaleType = ImageView.ScaleType.FIT_XY
            image.elevation = dp(5f)
            ov.roundOutline(image, dp(12f))
            image.setOnClickListener { ov.showImage(asset) }
            add(image, 10f, 10f, ov.WRAP, Gravity.CENTER_HORIZONTAL)
        }

        fun diagram(stair: Boolean) = add(DiagramView(ctx, stair, theme.sectionText), 8f, 8f, ov.WRAP, Gravity.CENTER_HORIZONTAL)

        fun table(firstShare: Float, firstBold: Boolean, vararg rows: Pair<String, String>) {
            val t = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            for ((a, b) in rows) {
                val row = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dpi(6f), 0, dpi(6f))
                }
                row.addView(ov.rich(if (firstBold) "<b>$a</b>" else a, rem(.86f), theme.sectionText).apply {
                    setPadding(dpi(4f), 0, dpi(4f), 0)
                }, LinearLayout.LayoutParams(0, ov.WRAP, firstShare))
                row.addView(ov.rich(b, rem(.86f), theme.sectionText).apply {
                    setPadding(dpi(4f), 0, dpi(4f), 0)
                }, LinearLayout.LayoutParams(0, ov.WRAP, 1f - firstShare))
                t.addView(row, ov.lp())
                t.addView(View(ctx).apply { setBackgroundColor(Color.argb(64, 127, 127, 127)) }, ov.lp(h = dpi(1f)))
            }
            add(t, 8f)
        }
    }

    private fun section(c: LinearLayout, id: String, title: String, build: Section.() -> Unit) {
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = BoxDrawable(theme.sectionBg, dp(10f), leftColor = theme.sectionBorder, leftWidth = dp(4f))
            setPadding(dpi(16f), dpi(12f), dpi(12f), dpi(12f))
        }
        box.addView(ov.text(title, rem(1f), theme.sectionH3, bold = true), ov.lp(bottom = 8f))
        Section(box).build()
        sections[id] = box
        c.addView(box, ov.lp(bottom = 14f))
    }
}
