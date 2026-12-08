package com.example.mykeyboard

import android.graphics.Color

/** سمة ألوان كاملة للوحة. السمة الأولى هي الألوان المقيسة بالضبط من لوحة المرجع. */
class Theme(
    val name: String,
    val bg: Int, val keyTop: Int, val keyBot: Int, val bar: Int,
    val text: Int, val accent: Int, val panel: Int, val teal: Int,
    val light: Boolean = false, val exact: Boolean = false,
    val glass: Boolean = false,
    // التصاميم: لون ثانٍ للتدرج، رقم الزخرفة (انظر Designs)، لون الزخرفة، وحواف زجاجية فاتحة
    val bg2: Int = 0, val deco: Int = 0, val deco2: Int = 0,
    val frost: Boolean = false
)

/**
 * KeyboardTheme: كل أبعاد وألوان اللوحة في مكان واحد.
 * كل الأبعاد نسبة إلى عرض الشاشة (b) كما قيست بالبكسل من صور اللوحة الأصلية (عرض 1080).
 */
object KeyboardTheme {
    // ---- أبعاد الصفوف ----
    const val ROW_PITCH = 0.1583f      // مسافة بين صفوف الأزرار (171)
    const val BAR = 0.1088f            // شريط الأدوات / الاقتراحات (117.5 مع الحلقة الداكنة)
    const val CALC_PITCH = 0.1330f     // صف الحاسبة (143.7)
    const val PAD_TOP = 0.0046f        // فراغ أعلى الشريط (5)
    const val PAD_BOTTOM = 0.0093f     // فراغ أسفل الصف الأخير (10)
    const val PAD_SIDE = 0.0037f       // فراغ الجانبين (4)
    const val CONTENT_TOP = 0.0032f    // بين الشريط وأول صف (3.5)

    // ---- شكل الزر ----
    const val KEY_GAP_X = 0.0033f      // الفراغ الأفقي حول الزر (3.6)
    const val KEY_GAP_Y = 0.076f       // الفراغ العمودي كنسبة من ارتفاع الصف (13 من 171)
    const val CALC_GAP_Y = 0.061f      // نفس الفكرة لصف الحاسبة (8.7 من 143.5)
    const val EDGE = 0.0027f           // سُمك الحافة الداكنة (3)
    const val RADIUS = 1f / 180f       // استدارة الزوايا (6)

    // ---- قائمة الأدوات ----
    const val TILE = 0.1528f           // مربع الأداة (165)
    const val TILE_CELL_H = 0.2824f    // ارتفاع خلية الأداة (305)
    const val TILE_TOP = 0.039f        // من أسفل الشريط إلى أول مربع (42)

    /** عدد السمات الأصلية؛ ما بعدها تصاميم جاهزة من Designs. */
    const val CLASSIC = 19

    private val classic: List<Theme> = listOf(
        Theme("داكن (الأصلي)", c("#0F0F0F"), c("#242424"), c("#1C1C1C"), c("#1D1D1D"),
            c("#BBBBBB"), c("#06A9BD"), c("#161616"), c("#0D5164"), exact = true),
        Theme("أسود تمامًا", c("#000000"), c("#1A1A1A"), c("#111111"), c("#0F0F0F"),
            c("#CFCFCF"), c("#19C3D9"), c("#0A0A0A"), c("#0B4452")),
        Theme("أزرق ليلي", c("#0B1220"), c("#1B2A44"), c("#14213A"), c("#16223A"),
            c("#C9D6EE"), c("#5AA9FF"), c("#101A2E"), c("#1B4A7A")),
        Theme("أخضر", c("#0C1712"), c("#1C3326"), c("#152A1E"), c("#17291F"),
            c("#C8E6D2"), c("#3DDC84"), c("#10201A"), c("#1B5E3A")),
        Theme("بنفسجي", c("#120D1A"), c("#2A1F3D"), c("#21172F"), c("#241A35"),
            c("#E0D4F5"), c("#B388FF"), c("#1A1326"), c("#4A2C7A")),
        Theme("وردي", c("#1A0E14"), c("#3A1F2E"), c("#2E1824"), c("#311C28"),
            c("#F5D4E4"), c("#FF6FA8"), c("#24141C"), c("#7A2B52")),
        Theme("فاتح", c("#E4E7EB"), c("#FFFFFF"), c("#F1F3F5"), c("#F6F7F9"),
            c("#2B2F33"), c("#0A7F95"), c("#F6F7F9"), c("#0A7F95"), light = true),
        Theme("ذهبي ملكي", c("#120F08"), c("#2B2416"), c("#221C10"), c("#241E12"),
            c("#F1E3BF"), c("#E0B54A"), c("#1A160C"), c("#6B5320")),
        Theme("أحمر عنابي", c("#170A0C"), c("#36181C"), c("#2A1216"), c("#2D1418"),
            c("#F3D2D6"), c("#FF5A6E"), c("#200E11"), c("#7A1F2E")),
        Theme("برتقالي", c("#160E07"), c("#352212"), c("#2A1A0D"), c("#2C1C10"),
            c("#F6DEC6"), c("#FF9A3C"), c("#1F1409"), c("#7A4416")),
        Theme("بني قهوة", c("#140F0B"), c("#2E241C"), c("#241C16"), c("#271E18"),
            c("#EADBCC"), c("#C8925A"), c("#1C1510"), c("#5C4030")),
        Theme("زيتي", c("#0F120A"), c("#262D1A"), c("#1E2414"), c("#202617"),
            c("#E1E8CF"), c("#A5C25A"), c("#161A0F"), c("#4A5A24")),
        Theme("سماوي", c("#071417"), c("#133038"), c("#0E262D"), c("#10282F"),
            c("#CFEFF4"), c("#2ED3E6"), c("#0A1D22"), c("#0E5C69")),
        Theme("رمادي فضي", c("#1A1B1E"), c("#34363B"), c("#2A2C30"), c("#2D2F33"),
            c("#E4E6EA"), c("#9FB4C8"), c("#222327"), c("#4C5A68")),
        Theme("فاتح أزرق", c("#DCE7F5"), c("#FFFFFF"), c("#EEF4FB"), c("#F2F6FC"),
            c("#1F2A3A"), c("#2B6FD6"), c("#F2F6FC"), c("#2B6FD6"), light = true),
        Theme("فاتح وردي", c("#F6DDE6"), c("#FFFFFF"), c("#FBEEF3"), c("#FCF2F6"),
            c("#3A1F2A"), c("#D6336C"), c("#FCF2F6"), c("#D6336C"), light = true),
        Theme("فاتح نعناعي", c("#D8F0E6"), c("#FFFFFF"), c("#ECF8F2"), c("#F0FAF5"),
            c("#1D3A2E"), c("#1E9E6A"), c("#F0FAF5"), c("#1E9E6A"), light = true),
        Theme("بيج كريمي", c("#EDE4D3"), c("#FFFDF8"), c("#F7F1E6"), c("#F9F4EA"),
            c("#3B3325"), c("#B07A2A"), c("#F9F4EA"), c("#B07A2A"), light = true),
        // ---- سمة زجاجية: أسود أو رمادي فقط ----
        Theme("زجاج مصنفر", c("#000000"), c("#FFFFFF"), c("#FFFFFF"), c("#141414"),
            c("#FFFFFF"), c("#EDEDED"), c("#141414"), c("#EDEDED"), glass = true)
    )

    val themes: List<Theme> = classic + Designs.all.map { it.theme }

    private fun c(s: String) = Color.parseColor(s)

    fun mix(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * k).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * k).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).toInt()
        )
    }

    fun shade(col: Int, f: Float): Int = Color.rgb(
        (Color.red(col) * f).toInt().coerceIn(0, 255),
        (Color.green(col) * f).toInt().coerceIn(0, 255),
        (Color.blue(col) * f).toInt().coerceIn(0, 255)
    )
}

/** الألوان الحالية (تُحسب من السمة والإضاءة). */
object Pal {
    var light = false
    var glass = false
    var glassStyle = 0
    var bg = 0; var bar = 0; var barEdge = 0
    var keyTop = 0; var keyBot = 0; var keyDown = 0
    var enterTop = 0; var enterBot = 0
    var edge = 0; var shine = 0
    var text = 0; var calcText = 0; var hint = 0; var hintTeal = 0
    var accent = 0; var accentBg = 0
    var teal = 0; var tealIcon = 0
    var divider = 0; var line = 0; var panel = 0; var outline = 0; var grayBtn = 0
    var catBar = 0; var catSel = 0; var catIcon = 0; var emoBg = 0
    var rowLine = 0; var label = 0; var tile = 0; var toolIcon = 0
    var bg2 = 0; var deco = 0; var frost = false
    /** نسبة (٪) من شفافية الأشرطة واللوحات فوق خلفية التصميم: أقل = زجاج أوضح. */
    var seeP = 100
    /** هل للتصميم خلفية مرسومة (تدرج/زخرفة) فتصير الأزرار والأشرطة شبه شفافة؟ */
    val backdrop: Boolean get() = !glass && (deco != 0 || bg2 != 0)

    private fun c(s: String) = Color.parseColor(s)

    fun apply(t: Theme, level: Float) {
        val k = level.coerceIn(0.5f, 1.6f)
        fun lv(col: Int): Int {
            if (k == 1f) return col
            val al = Color.alpha(col)
            val rgb = if (k < 1f) KeyboardTheme.shade(col, k) else KeyboardTheme.mix(col, Color.WHITE, (k - 1f) * 0.35f)
            return Color.argb(al, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
        }
        val m = KeyboardTheme::mix
        val s = KeyboardTheme::shade
        light = t.light
        bg = t.bg; bar = t.bar; text = t.text; accent = t.accent; panel = t.panel; teal = t.teal
        keyTop = lv(t.keyTop); keyBot = lv(t.keyBot)
        if (!t.light) {
            edge = s(t.bg, 0.45f); barEdge = s(t.bg, 0.7f)
            shine = m(keyTop, Color.WHITE, 0.08f)
            keyDown = m(t.keyTop, t.text, 0.22f)
            hint = m(t.text, t.bg, 0.45f)
            catBar = m(t.bar, t.text, 0.05f); catSel = s(t.bg, 0.9f); emoBg = m(t.bg, t.bar, 0.3f)
            catIcon = m(t.text, Color.WHITE, 0.15f)
            tealIcon = m(t.text, t.teal, 0.12f)
            divider = m(t.bar, t.text, 0.14f)
            grayBtn = m(t.keyTop, t.text, 0.2f)
        } else {
            edge = s(t.bg, 0.62f); barEdge = s(t.bg, 0.8f)
            shine = Color.WHITE
            keyDown = m(t.keyBot, t.text, 0.15f)
            hint = m(t.text, t.bg, 0.4f)
            catBar = s(t.bg, 0.96f); catSel = s(t.bg, 0.88f); emoBg = t.bg
            catIcon = t.text
            tealIcon = Color.WHITE
            divider = s(t.bg, 0.85f)
            grayBtn = s(t.bg, 0.8f)
        }
        enterTop = m(keyTop, t.accent, 0.10f); enterBot = m(keyBot, t.accent, 0.10f)
        calcText = t.text
        hintTeal = m(t.accent, t.bg, 0.35f)
        accentBg = m(t.bar, t.accent, 0.22f)
        line = t.text; outline = hint
        rowLine = m(t.text, t.bg, 0.25f)
        label = m(t.text, t.accent, 0.12f)
        tile = t.panel
        toolIcon = m(t.text, t.bg, 0.1f)
        glass = t.glass
        if (t.glass && glassStyle == 0) glassStyle = 1
        bg2 = t.bg2; deco = t.deco; frost = t.frost
        seeP = if (t.frost) 70 else 100
        if (t.frost && !t.glass) {
            // زجاج ملوّن: حافة وسطح بيضاء شفافة، والضغط يلوّن الزر بلون التصميم
            fun wa(a: Int) = Color.argb(a, 255, 255, 255)
            val ar = Color.red(t.accent); val ag = Color.green(t.accent); val ab = Color.blue(t.accent)
            edge = wa(70); barEdge = wa(52); shine = wa(104); divider = wa(48)
            keyDown = Color.argb(150, ar, ag, ab)
            grayBtn = wa(54)
            catBar = Color.argb(100, 0, 0, 0); catSel = wa(40)
            emoBg = Color.argb(80, 0, 0, 0)
            enterTop = Color.argb(0x58, ar, ag, ab); enterBot = Color.argb(0x2C, ar, ag, ab)
        }
        if (t.glass) {
            panel = Color.argb(46, 255, 255, 255)
            fun wa(a: Int) = Color.argb(a, 255, 255, 255)
            edge = wa(70); barEdge = wa(60); shine = wa(115)
            keyTop = wa(70); keyBot = wa(30); keyDown = wa(80); grayBtn = wa(60)
            divider = wa(55)
            hint = Color.argb(170, Color.red(t.text), Color.green(t.text), Color.blue(t.text))
            catBar = Color.argb(110, 0, 0, 0); catSel = wa(45)
            emoBg = Color.argb(60, 0, 0, 0)
            tealIcon = Color.WHITE
            accentBg = Color.argb(90, Color.red(t.accent), Color.green(t.accent), Color.blue(t.accent))
            enterTop = m(t.accent, Color.WHITE, 0.35f); enterBot = t.accent
        }
        if (t.exact && k == 1f) {
            edge = c("#050505"); barEdge = c("#0A0A0A"); shine = c("#303030"); keyDown = c("#3A3A3A")
            enterTop = c("#1A1D22"); enterBot = c("#181B20"); hint = c("#8A8A8A"); hintTeal = c("#46929B")
            accentBg = c("#26383C"); tealIcon = c("#B8C1C5"); divider = c("#2E2E2E"); line = c("#C8CFD5")
            outline = c("#8A8A8A"); grayBtn = c("#4A4A4A"); catBar = c("#282828"); catSel = c("#141414")
            catIcon = c("#D2D2D2"); emoBg = c("#141414"); rowLine = c("#BBBBBB"); label = c("#C1D1E8")
            toolIcon = c("#BEBEBE")
        }
    }
}
