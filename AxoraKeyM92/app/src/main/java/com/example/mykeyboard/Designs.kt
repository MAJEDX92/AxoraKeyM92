package com.example.mykeyboard

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** تصميم جاهز للوحة: سمة ألوان بخلفية مرسومة + شكل الأزرار + توهج الحواف والضغط. */
class Design(
    val theme: Theme,
    val group: Int,
    val shape: Int,
    val edgeGlow: Boolean,
    val glow: Boolean
)

/**
 * كل التصاميم الجاهزة. تُضاف إلى KeyboardTheme.themes بعد السمات الأصلية (انظر KeyboardTheme.CLASSIC)،
 * فيُحفظ التصميم المختار كرقم سمة عادي، ويُحفظ معه شكل الأزرار والتوهج.
 * مفاتيح ألوان التصاميم الشفافة تحمل قيمة ألفا داخل اللون نفسه (#AARRGGBB).
 */
object Designs {
    const val AURORA = 1
    const val SUN = 2
    const val WAVES = 3
    const val BUBBLES = 4
    const val ARABESQUE = 5
    const val PINSTRIPE = 6
    const val BEAMS = 7
    const val SHEEN = 8
    const val CIRCUIT = 9
    const val GRID = 10
    const val CARBON = 11
    const val SCAN = 12
    const val HEX = 13
    const val DIAMOND = 14
    const val TOPO = 15
    const val RAYS = 16

    val groups = listOf("عصري", "كلاسيكي", "زجاجي", "تقني", "أسود ورمادي", "السعودية")

    private fun c(s: String) = Color.parseColor(s)

    val all: List<Design> = listOf(
        // ---------------- عصري ----------------
        Design(Theme("شفق نيون", c("#0B0824"), c("#34FFFFFF"), c("#1AFFFFFF"), c("#120C33"),
            c("#F4F0FF"), c("#38E8FF"), c("#140E38"), c("#6A3DE0"),
            bg2 = c("#2A0F52"), deco = AURORA, deco2 = c("#FF4FB8"), frost = true), 0, 1, true, true),
        Design(Theme("غروب ذهبي", c("#1B0A2B"), c("#9C2A1038"), c("#8A1E0B2C"), c("#240D33"),
            c("#FFF1DC"), c("#FFC857"), c("#2A1038"), c("#9A4A2E"),
            bg2 = c("#E2582A"), deco = SUN, deco2 = c("#FFC857"), frost = true), 0, 1, false, true),
        Design(Theme("أمواج المحيط", c("#031A26"), c("#38B5F0FF"), c("#1C7FD0E8"), c("#06293A"),
            c("#E6FBFF"), c("#6FE7EE"), c("#07303F"), c("#1B7490"),
            bg2 = c("#0B5C7C"), deco = WAVES, deco2 = c("#6FE7EE"), frost = true), 0, 1, true, false),
        Design(Theme("حلوى", c("#F9D9EE"), c("#E8FFFFFF"), c("#C8FFF2FA"), c("#FFF0F8"),
            c("#4B1D40"), c("#D6336C"), c("#FFEAF6"), c("#D6336C"), light = true,
            bg2 = c("#C9B6F7"), deco = BUBBLES, deco2 = c("#FFFFFF")), 0, 1, false, false),
        // ---------------- كلاسيكي ----------------
        Design(Theme("زخرفة ملكية", c("#07130D"), c("#C21F3F2F"), c("#B3142A20"), c("#0E2219"),
            c("#F6E9C2"), c("#E8C15A"), c("#0C1F16"), c("#6B5320"),
            bg2 = c("#16402E"), deco = ARABESQUE, deco2 = c("#E8C15A")), 1, 0, true, false),
        Design(Theme("ورق عاجي", c("#F1E8D4"), c("#F2FFFBF0"), c("#E6F6ECD6"), c("#F7EFDD"),
            c("#3A2A18"), c("#8B5A2B"), c("#F7EFDD"), c("#8B5A2B"), light = true,
            bg2 = c("#DCCBA6"), deco = PINSTRIPE, deco2 = c("#8B5A2B")), 1, 0, false, false),
        Design(Theme("ذهب أسود", c("#060606"), c("#B3241E12"), c("#A6141009"), c("#100D07"),
            c("#F7E9BD"), c("#E9C15B"), c("#0D0B06"), c("#6B5320"),
            bg2 = c("#20180A"), deco = BEAMS, deco2 = c("#F4D98A")), 1, 1, true, true),
        // ---------------- زجاجي (محايد: أسود ورمادي وأبيض) ----------------
        Design(Theme("زجاج أوبسيديان", c("#07080A"), c("#3CFFFFFF"), c("#16FFFFFF"), c("#101114"),
            c("#FFFFFF"), c("#F2F2F2"), c("#121316"), c("#EDEDED"),
            bg2 = c("#22252B"), deco = SHEEN, frost = true), 2, 1, false, false),
        Design(Theme("زجاج دخاني", c("#2B2E34"), c("#66202328"), c("#55181B20"), c("#1D2025"),
            c("#F5F6F8"), c("#FFFFFF"), c("#202328"), c("#D9DCE1"),
            bg2 = c("#727987"), deco = SHEEN, frost = true), 2, 1, false, false),
        Design(Theme("زجاج ثلجي", c("#E4E9F0"), c("#D9FFFFFF"), c("#A6F4F7FB"), c("#F2F5F9"),
            c("#1E232B"), c("#3A4352"), c("#EEF1F6"), c("#3A4352"), light = true,
            bg2 = c("#B4BECC"), deco = SHEEN), 2, 1, false, false),
        // ---------------- تقني ----------------
        Design(Theme("دارة خضراء", c("#020A06"), c("#2E2BFF9E"), c("#14168F5A"), c("#04140E"),
            c("#D9FFEF"), c("#2BFF9E"), c("#051A12"), c("#0B6B47"),
            bg2 = c("#06241A"), deco = CIRCUIT, deco2 = c("#00E58A"), frost = true), 3, 0, true, true),
        Design(Theme("شبكة سايبر", c("#0A0420"), c("#34E6C8FF"), c("#1AB48CFF"), c("#12072C"),
            c("#EAF6FF"), c("#18F0FF"), c("#150935"), c("#6A1FB0"),
            bg2 = c("#2A0B4D"), deco = GRID, deco2 = c("#FF2BD6"), frost = true), 3, 1, true, true),
        Design(Theme("كربون أحمر", c("#0B0B0C"), c("#B3303036"), c("#A6202024"), c("#141416"),
            c("#F2F2F2"), c("#FF3B4A"), c("#111113"), c("#7A1620"),
            bg2 = c("#18181B"), deco = CARBON, deco2 = c("#FF2D3D")), 3, 0, true, true),
        Design(Theme("هولوغرام", c("#03121F"), c("#305AD8FF"), c("#183C9ADC"), c("#06202F"),
            c("#E4F6FF"), c("#5AD8FF"), c("#072636"), c("#0F5F85"),
            bg2 = c("#0A3A55"), deco = SCAN, deco2 = c("#7AD7FF"), frost = true), 3, 1, true, false),
        Design(Theme("سداسي أسود", c("#050505"), c("#B3202124"), c("#A6141517"), c("#0D0E10"),
            c("#F2F2F2"), c("#D5D8DD"), c("#0E0F11"), c("#5A5E66"),
            bg2 = c("#1A1B1E"), deco = HEX, deco2 = c("#E6E6E6")), 4, 1, true, false),
        Design(Theme("ألماس رمادي", c("#26282C"), c("#B3303338"), c("#A6202226"), c("#17181B"),
            c("#F5F6F8"), c("#FFFFFF"), c("#1B1D20"), c("#7C818A"),
            bg2 = c("#5A5E66"), deco = DIAMOND, deco2 = c("#FFFFFF")), 4, 0, true, false),
        Design(Theme("طبوغرافيا الفحم", c("#09090A"), c("#B31E1F22"), c("#A6131416"), c("#0C0D0E"),
            c("#EDEEF0"), c("#C9CDD3"), c("#0D0E0F"), c("#50545B"),
            bg2 = c("#17181A"), deco = TOPO, deco2 = c("#C9CDD3")), 4, 1, false, true),
        Design(Theme("أشعة الظل", c("#0E0E10"), c("#B3232427"), c("#A6151618"), c("#101113"),
            c("#F0F0F2"), c("#E4E4E7"), c("#111214"), c("#62666E"),
            bg2 = c("#2B2D32"), deco = RAYS, deco2 = c("#FFFFFF")), 4, 2, true, true),
        Design(Theme("سداسي فولاذ", c("#1D1F22"), c("#B3363A40"), c("#A6232529"), c("#141517"),
            c("#F4F5F7"), c("#B8BDC6"), c("#17181B"), c("#6C717A"),
            bg2 = c("#3D4147"), deco = HEX, deco2 = c("#B8BDC6")), 4, 0, false, false),
        Design(Theme("ألماس فضي", c("#D6D9DE"), c("#F2FFFFFF"), c("#E6F3F4F6"), c("#E9EBEE"),
            c("#1C1F24"), c("#3A3F48"), c("#EEF0F3"), c("#3A3F48"), light = true,
            bg2 = c("#AEB3BC"), deco = DIAMOND, deco2 = c("#3A3F48")), 4, 1, false, false),
        Design(Theme("زجاج أسود لامع", c("#030304"), c("#4AFFFFFF"), c("#1CFFFFFF"), c("#0B0C0E"),
            c("#FFFFFF"), c("#FFFFFF"), c("#0D0E10"), c("#F5F5F5"),
            bg2 = c("#1B1D22"), deco = SHEEN, frost = true), 2, 2, true, false),
        Design(Theme("زجاج فحمي شفاف", c("#0C0D0F"), c("#2EFFFFFF"), c("#10FFFFFF"), c("#14151A"),
            c("#F7F7F8"), c("#E6E8EC"), c("#101114"), c("#D5D8DE"),
            bg2 = c("#3A3E46"), deco = SHEEN, frost = true), 2, 0, false, true),
        Design(Theme("زجاج سداسي أسود", c("#050506"), c("#38FFFFFF"), c("#14FFFFFF"), c("#0E0F12"),
            c("#FFFFFF"), c("#EDEDED"), c("#0F1013"), c("#EDEDED"),
            bg2 = c("#24272D"), deco = HEX, deco2 = c("#FFFFFF"), frost = true), 2, 1, true, true),
        Design(Theme("أسود حاد", c("#000000"), c("#B3181818"), c("#A60F0F0F"), c("#0A0A0A"),
            c("#FFFFFF"), c("#BDBDBD"), c("#0A0A0A"), c("#4A4A4A"),
            bg2 = c("#101010"), deco = BEAMS, deco2 = c("#FFFFFF")), 4, 2, false, false),
        Design(Theme("أسود كربوني", c("#070708"), c("#B3222225"), c("#A6161618"), c("#0D0D0F"),
            c("#F2F2F2"), c("#CFCFD4"), c("#0F0F11"), c("#55555C"),
            bg2 = c("#161618"), deco = CARBON, deco2 = c("#CFCFD4")), 4, 0, true, false),
        Design(Theme("أسود مطفي", c("#080808"), c("#B3141414"), c("#A60C0C0C"), c("#0B0B0B"),
            c("#E8E8E8"), c("#9A9A9A"), c("#0E0E0E"), c("#3C3C3C"),
            bg2 = c("#0F0F0F"), deco = PINSTRIPE, deco2 = c("#2A2A2A")), 4, 1, false, false),
        Design(Theme("زجاج دخاني", c("#0A0B0D"), c("#33FFFFFF"), c("#12FFFFFF"), c("#101114"),
            c("#FFFFFF"), c("#DADDE3"), c("#0E0F12"), c("#E4E6EB"),
            bg2 = c("#2B2E35"), deco = AURORA, deco2 = c("#FFFFFF"), frost = true), 2, 2, false, true),
        Design(Theme("أسود مطفي ناعم", c("#0D0D0E"), c("#B3171719"), c("#A6101011"), c("#0C0C0D"),
            c("#EDEDED"), c("#8E8E93"), c("#101011"), c("#3A3A3D"),
            bg2 = c("#131315"), deco = WAVES, deco2 = c("#26262A")), 4, 0, false, false),
        Design(Theme("راية الوطن", c("#04361D"), c("#B3006C35"), c("#A6005228"), c("#05391F"),
            c("#FFFFFF"), c("#CFE8D8"), c("#006C35"), c("#E9F5EE"),
            bg2 = c("#0A5C32"), deco = ARABESQUE, deco2 = c("#FFFFFF")), 5, 0, true, false),
        Design(Theme("نجد", c("#0B2A1A"), c("#B3174D32"), c("#A60F3A26"), c("#0C2B1B"),
            c("#F6EBC8"), c("#D4B35E"), c("#0F3A26"), c("#D4B35E"),
            bg2 = c("#17503A"), deco = DIAMOND, deco2 = c("#D4B35E")), 5, 1, false, false),
        Design(Theme("رمال الصحراء", c("#E9D8B4"), c("#F2FBF1DC"), c("#E6F3E6C8"), c("#EAD9B6"),
            c("#3B2A12"), c("#6B5128"), c("#F1E4C6"), c("#6B5128"), light = true,
            bg2 = c("#C9A96A"), deco = SUN, deco2 = c("#8A6A2F")), 5, 2, false, false),
        Design(Theme("أخضر وأبيض", c("#F4FAF6"), c("#FFFFFFFF"), c("#F0EAF5EE"), c("#EAF4EE"),
            c("#0B3D22"), c("#2E7D52"), c("#E4F1E9"), c("#2E7D52"), light = true,
            bg2 = c("#BFE0CD"), deco = WAVES, deco2 = c("#006C35")), 5, 0, false, false),
        Design(Theme("ليل الرياض", c("#06101C"), c("#B31B2B3F"), c("#A6122033"), c("#07121F"),
            c("#EAF2FF"), c("#9BB4D6"), c("#0B1A2C"), c("#F2C14E"),
            bg2 = c("#14304F"), deco = CIRCUIT, deco2 = c("#F2C14E")), 5, 2, true, true)
    )

    /** مجموعات مخفية من العرض (تبقى تصاميمها محفوظة كي لا تتغير أرقام السمات المحفوظة) */
    val hiddenGroups = setOf(0, 3)

    fun themeIndex(d: Design): Int = KeyboardTheme.CLASSIC + all.indexOf(d)

    /** يطبّق التصميم: السمة + شكل الأزرار + التوهج. notify=true يوقظ لوحة المفاتيح لتعيد الرسم فورًا. */
    fun apply(prefs: SharedPreferences, d: Design, notify: Boolean) {
        val e = prefs.edit()
        e.putInt("theme", themeIndex(d))
        e.putInt("keyShape", d.shape)
        e.putBoolean("edgeGlow", d.edgeGlow)
        e.putBoolean("glow", d.glow)
        if (notify) e.putLong("appTick", System.currentTimeMillis())
        e.apply()
    }
}

/**
 * رسم خلفيات التصاميم بالكود (بلا صور): تدرج + زخرفة. كل شيء نسبة إلى العرض فيصلح لأي مقاس.
 * get للوحة (كبيرة، تُخزَّن ٣ فقط)، وthumb لمعاينات التطبيق (صغيرة).
 */
object DesignBg {
    private const val W = 720
    private const val H = 560
    private val full = HashMap<String, Bitmap>()
    private val thumbs = HashMap<String, Bitmap>()

    fun get(t: Theme): Bitmap {
        val hit = full[t.name]
        if (hit != null) return hit
        if (full.size >= 3) full.clear()
        val b = make(t, W, H)
        full[t.name] = b
        return b
    }

    fun thumb(t: Theme): Bitmap {
        val hit = thumbs[t.name]
        if (hit != null) return hit
        val b = make(t, 288, 224)
        thumbs[t.name] = b
        return b
    }

    private fun make(t: Theme, w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        try {
            paint(cv, t, w.toFloat(), h.toFloat())
        } catch (e: Throwable) {
            cv.drawColor(t.bg)
        }
        return b
    }

    private fun al(col: Int, a: Int): Int =
        Color.argb(a.coerceIn(0, 255), Color.red(col), Color.green(col), Color.blue(col))

    private fun fillP(q: Paint) {
        q.style = Paint.Style.FILL
        q.shader = null
        q.strokeCap = Paint.Cap.BUTT
    }

    private fun paint(c: Canvas, t: Theme, w: Float, h: Float) {
        val u = w / 720f
        val q = Paint(Paint.ANTI_ALIAS_FLAG)
        val end = if (t.bg2 != 0) t.bg2 else t.bg
        q.shader = LinearGradient(0f, 0f, w * 0.38f, h, t.bg, end, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, q)
        q.shader = null
        val c2 = if (t.deco2 != 0) t.deco2 else t.accent
        when (t.deco) {
            Designs.AURORA -> aurora(c, q, t, c2, w, h, u)
            Designs.SUN -> sun(c, q, t, c2, w, h, u)
            Designs.WAVES -> waves(c, q, t, c2, w, h, u)
            Designs.BUBBLES -> bubbles(c, q, t, c2, w, h, u)
            Designs.ARABESQUE -> arabesque(c, q, t, c2, w, h, u)
            Designs.PINSTRIPE -> pinstripe(c, q, t, c2, w, h, u)
            Designs.BEAMS -> beams(c, q, t, c2, w, h, u)
            Designs.SHEEN -> sheen(c, q, t, c2, w, h, u)
            Designs.CIRCUIT -> circuit(c, q, t, c2, w, h, u)
            Designs.GRID -> grid(c, q, t, c2, w, h, u)
            Designs.CARBON -> carbon(c, q, t, c2, w, h, u)
            Designs.SCAN -> scan(c, q, t, c2, w, h, u)
            Designs.HEX -> hexes(c, q, t, c2, w, h, u)
            Designs.DIAMOND -> diamonds(c, q, t, c2, w, h, u)
            Designs.TOPO -> topo(c, q, t, c2, w, h, u)
            Designs.RAYS -> rays(c, q, t, c2, w, h, u)
            else -> {}
        }
    }

    // توهج دائري ناعم
    private fun blob(c: Canvas, q: Paint, cx: Float, cy: Float, r: Float, col: Int, a: Int) {
        fillP(q)
        q.shader = RadialGradient(cx, cy, r,
            intArrayOf(al(col, a), al(col, a * 55 / 100), al(col, a * 16 / 100), al(col, 0)),
            floatArrayOf(0f, 0.35f, 0.7f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, q)
        q.shader = null
    }

    // تعتيم ناعم عند الحواف يركّز النظر في الوسط
    private fun vignette(c: Canvas, q: Paint, col: Int, a: Int, w: Float, h: Float) {
        fillP(q)
        q.shader = RadialGradient(w * 0.5f, h * 0.5f, max(w, h) * 0.72f,
            intArrayOf(al(col, 0), al(col, 0), al(col, a)), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, q)
        q.shader = null
    }

    // ---- شفق: توهجات ملوّنة متداخلة وخيوط ضوء ----
    private fun aurora(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.08f, h * 0.04f, w * 0.64f, t.accent, 118)
        blob(c, q, w * 0.98f, h * 0.30f, w * 0.56f, c2, 128)
        blob(c, q, w * 0.46f, h * 1.06f, w * 0.62f, KeyboardTheme.mix(t.accent, c2, 0.5f), 108)
        blob(c, q, w * 0.30f, h * 0.62f, w * 0.20f, Color.WHITE, 36)
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.4f * u)
        q.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 6) {
            q.color = al(Color.WHITE, 16 + 4 * (i % 3))
            val x0 = w * (0.10f + 0.16f * i)
            c.drawLine(x0, 0f, x0 - w * 0.22f, h, q)
        }
        fillP(q)
    }

    // ---- غروب: توهج الأفق وقرص الشمس وسحب رفيعة ----
    private fun sun(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        fillP(q)
        q.shader = RadialGradient(w * 0.5f, h * 1.04f, w * 0.80f,
            intArrayOf(al(c2, 165), al(c2, 78), al(c2, 0)), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, q)
        val cx = w * 0.5f
        val cy = h * 0.66f
        val r = w * 0.16f
        q.shader = RadialGradient(cx, cy, r * 2.2f,
            intArrayOf(al(c2, 120), al(c2, 40), al(c2, 0)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r * 2.2f, q)
        q.shader = LinearGradient(0f, cy - r, 0f, cy + r, al(c2, 240), Color.argb(240, 255, 96, 122), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, q)
        q.shader = null
        val xs = floatArrayOf(0.06f, 0.58f, 0.22f, 0.66f, 0.10f)
        val ls = floatArrayOf(0.34f, 0.30f, 0.26f, 0.22f, 0.18f)
        q.color = al(Color.WHITE, 30)
        for (i in 0 until 5) {
            val y = h * (0.14f + 0.105f * i)
            val th = 5f * u
            c.drawRoundRect(RectF(w * xs[i], y, w * (xs[i] + ls[i]), y + th), th / 2f, th / 2f, q)
        }
    }

    // ---- أمواج: أربع طبقات جيبية متراكبة بحافة لامعة ----
    private fun waves(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.82f, h * 0.10f, w * 0.50f, c2, 60)
        val line = Path()
        val area = Path()
        for (i in 0 until 4) {
            val base = h * (0.46f + 0.14f * i)
            val amp = h * (0.032f + 0.006f * i)
            val k = (2.0 * PI * (1.5f + 0.5f * i) / w).toFloat()
            val ph = 0.9f * i
            line.reset()
            var x = 0f
            var first = true
            while (x <= w + 8f) {
                val y = base + amp * sin(x * k + ph)
                if (first) {
                    line.moveTo(x, y)
                    first = false
                } else {
                    line.lineTo(x, y)
                }
                x += 6f
            }
            area.set(line)
            area.lineTo(w + 8f, h)
            area.lineTo(0f, h)
            area.close()
            fillP(q)
            q.color = al(c2, 24 + 13 * i)
            c.drawPath(area, q)
            q.style = Paint.Style.STROKE
            q.strokeWidth = max(1f, 1.6f * u)
            q.color = al(Color.WHITE, 40 + 8 * i)
            c.drawPath(line, q)
        }
        fillP(q)
    }

    // ---- فقاعات: دوائر زجاجية بلمعة ----
    private fun bubbles(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.88f, h * 0.08f, w * 0.50f, t.accent, 64)
        blob(c, q, w * 0.10f, h * 0.92f, w * 0.52f, Color.WHITE, 96)
        val rnd = java.util.Random(5L)
        for (i in 0 until 16) {
            val r = (14f + rnd.nextFloat() * 54f) * u
            val cx = rnd.nextFloat() * w
            val cy = rnd.nextFloat() * h
            fillP(q)
            q.shader = RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.25f,
                intArrayOf(al(c2, 130), al(c2, 46), al(c2, 14)), floatArrayOf(0f, 0.7f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, q)
            q.shader = null
            q.style = Paint.Style.STROKE
            q.strokeWidth = max(1f, 1.5f * u)
            q.color = al(Color.WHITE, 120)
            c.drawCircle(cx, cy, r, q)
            fillP(q)
            q.color = al(Color.WHITE, 160)
            c.drawCircle(cx - r * 0.42f, cy - r * 0.42f, r * 0.14f, q)
        }
    }

    // ---- زخرفة إسلامية: نجمة ثمانية وحلقات متماسّة ----
    private fun arabesque(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        val s = w / 7f
        val l = s * 0.56f
        val cols = (w / s).toInt() + 1
        val rows = (h / s).toInt() + 1
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.5f * u)
        for (j in -1..rows) {
            for (i in -1..cols) {
                val cx = i * s + s / 2f
                val cy = j * s + s / 2f
                q.color = al(c2, 64)
                c.drawRect(cx - l / 2f, cy - l / 2f, cx + l / 2f, cy + l / 2f, q)
                c.save()
                c.rotate(45f, cx, cy)
                c.drawRect(cx - l / 2f, cy - l / 2f, cx + l / 2f, cy + l / 2f, q)
                c.restore()
                q.color = al(c2, 34)
                c.drawCircle(cx, cy, s / 2f, q)
                q.color = al(c2, 50)
                val d = s * 0.09f
                val kx = cx + s / 2f
                val ky = cy + s / 2f
                c.save()
                c.rotate(45f, kx, ky)
                c.drawRect(kx - d, ky - d, kx + d, ky + d, q)
                c.restore()
            }
        }
        fillP(q)
        vignette(c, q, t.bg, 170, w, h)
    }

    // ---- خطوط رأسية رفيعة كالورق القديم مع لمعة ----
    private fun pinstripe(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.1f * u)
        var x = 0f
        var i = 0
        while (x < w) {
            q.color = al(c2, if (i % 5 == 0) 40 else 17)
            c.drawLine(x, 0f, x, h, q)
            x += 9f * u
            i++
        }
        fillP(q)
        q.shader = RadialGradient(w * 0.28f, h * 0.06f, w * 0.85f,
            intArrayOf(al(Color.WHITE, 130), al(Color.WHITE, 0)), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, q)
        q.shader = null
        vignette(c, q, c2, 70, w, h)
    }

    // ---- أشعة ذهبية مائلة وشرارات ----
    private fun beams(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.20f, h * 0.15f, w * 0.50f, c2, 46)
        c.save()
        c.rotate(-24f, w * 0.5f, h * 0.5f)
        val xs = floatArrayOf(0.02f, 0.40f, 0.70f)
        val ws = floatArrayOf(0.22f, 0.07f, 0.14f)
        val aa = intArrayOf(52, 78, 40)
        fillP(q)
        for (i in 0 until 3) {
            val l = w * xs[i]
            val r = l + w * ws[i]
            q.shader = LinearGradient(l, 0f, r, 0f,
                intArrayOf(al(c2, 0), al(c2, aa[i]), al(c2, 0)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(l, -h * 0.6f, r, h * 1.6f, q)
        }
        q.shader = null
        c.restore()
        val rnd = java.util.Random(9L)
        for (i in 0 until 22) {
            val cx = rnd.nextFloat() * w
            val cy = rnd.nextFloat() * h
            val r = (1.2f + rnd.nextFloat() * 2.2f) * u
            q.color = al(c2, 90 + rnd.nextInt(120))
            c.drawCircle(cx, cy, r, q)
        }
    }

    // ---- لمعة زجاج: انعكاس قطري كبير وحافة مضيئة (محايد) ----
    private fun sheen(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.82f, h * 0.18f, w * 0.30f, Color.WHITE, 30)
        blob(c, q, w * 0.18f, h * 0.82f, w * 0.34f, Color.WHITE, 24)
        val p1 = Path()
        p1.moveTo(0f, 0f)
        p1.lineTo(w * 0.70f, 0f)
        p1.lineTo(0f, h * 0.85f)
        p1.close()
        fillP(q)
        q.shader = LinearGradient(0f, 0f, w * 0.36f, h * 0.42f, al(Color.WHITE, 54), al(Color.WHITE, 0), Shader.TileMode.CLAMP)
        c.drawPath(p1, q)
        val p2 = Path()
        p2.moveTo(w, h)
        p2.lineTo(w * 0.35f, h)
        p2.lineTo(w, h * 0.30f)
        p2.close()
        q.shader = LinearGradient(w, h, w * 0.68f, h * 0.65f, al(Color.WHITE, 24), al(Color.WHITE, 0), Shader.TileMode.CLAMP)
        c.drawPath(p2, q)
        q.shader = null
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.4f * u)
        q.color = al(Color.WHITE, 64)
        c.drawLine(0f, 1f, w, 1f, q)
        fillP(q)
    }

    // ---- دارة إلكترونية: مسارات وعُقد وشرائح ----
    private fun circuit(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.5f, h * 0.55f, w * 0.55f, t.accent, 46)
        val rnd = java.util.Random(11L)
        val g = 36f * u
        val gx = (w / g).toInt()
        val gy = (h / g).toInt()
        val path = Path()
        val sw = max(1f, 1.7f * u)
        for (n in 0 until 26) {
            var x = rnd.nextInt(gx + 1) * g
            var y = rnd.nextInt(gy + 1) * g
            val sx = x
            val sy = y
            path.reset()
            path.moveTo(x, y)
            var horiz = rnd.nextBoolean()
            val segs = 2 + rnd.nextInt(3)
            for (k in 0 until segs) {
                val len = (1 + rnd.nextInt(4)) * g * (if (rnd.nextBoolean()) 1f else -1f)
                if (horiz) x += len else y += len
                path.lineTo(x, y)
                horiz = !horiz
            }
            q.shader = null
            q.style = Paint.Style.STROKE
            q.strokeCap = Paint.Cap.ROUND
            q.strokeJoin = Paint.Join.ROUND
            q.strokeWidth = sw
            q.color = al(if (n % 3 == 0) c2 else t.accent, 76)
            c.drawPath(path, q)
            val nr = 4.2f * u
            q.style = Paint.Style.FILL
            q.color = al(t.bg, 255)
            c.drawCircle(x, y, nr, q)
            q.style = Paint.Style.STROKE
            q.color = al(t.accent, 140)
            c.drawCircle(x, y, nr, q)
            q.style = Paint.Style.FILL
            q.color = al(t.accent, 120)
            c.drawCircle(sx, sy, 2.4f * u, q)
        }
        // شرائح بأرجل
        val cx = floatArrayOf(0.12f, 0.78f, 0.44f)
        val cy = floatArrayOf(0.14f, 0.60f, 0.84f)
        q.style = Paint.Style.STROKE
        q.strokeWidth = sw
        q.color = al(c2, 96)
        for (i in 0 until 3) {
            val l = w * cx[i]
            val tp = h * cy[i]
            val cw = 76f * u
            val ch = 48f * u
            c.drawRect(l, tp, l + cw, tp + ch, q)
            for (k in 1..4) {
                val px = l + cw * k / 5f
                c.drawLine(px, tp, px, tp - 8f * u, q)
                c.drawLine(px, tp + ch, px, tp + ch + 8f * u, q)
            }
        }
        fillP(q)
    }

    // ---- شبكة سايبر: أفق نيون وشمس وأرضية منظورية ----
    private fun grid(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        val hz = h * 0.50f
        // شمس نصف دائرة فوق الأفق
        fillP(q)
        val sr = w * 0.20f
        q.shader = LinearGradient(0f, hz - sr, 0f, hz, al(c2, 215), Color.argb(230, 255, 166, 64), Shader.TileMode.CLAMP)
        c.save()
        c.clipRect(0f, 0f, w, hz)
        c.drawCircle(w * 0.5f, hz, sr, q)
        c.restore()
        // شقوق أفقية في الشمس بلون الخلفية
        q.shader = null
        q.color = KeyboardTheme.mix(t.bg, t.bg2, 0.5f)
        for (i in 0 until 4) {
            val y = hz - sr * (0.12f + 0.2f * i)
            val th = (2.2f + 1.4f * (3 - i)) * u
            c.drawRect(w * 0.5f - sr, y - th, w * 0.5f + sr, y, q)
        }
        // الأرضية
        q.shader = LinearGradient(0f, hz, 0f, h, al(t.bg2, 255), al(t.bg, 255), Shader.TileMode.CLAMP)
        c.drawRect(0f, hz, w, h, q)
        q.shader = null
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.4f * u)
        q.color = al(t.accent, 84)
        for (k in 1..9) {
            val f = k / 9f
            val y = hz + (h - hz) * f * f
            c.drawLine(0f, y, w, y, q)
        }
        q.color = al(c2, 96)
        for (i in -10..10) {
            c.drawLine(w * 0.5f + i * w * 0.012f, hz, w * 0.5f + i * w * 0.15f, h, q)
        }
        // توهج الأفق
        fillP(q)
        val gh = 16f * u
        q.shader = LinearGradient(0f, hz - gh, 0f, hz + gh,
            intArrayOf(al(c2, 0), al(c2, 160), al(c2, 0)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, hz - gh, w, hz + gh, q)
        q.shader = null
    }

    // ---- ألياف الكربون: نسيج صغير متكرر ولمعة وتوهج أحمر سفلي ----
    private fun carbon(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        val ts = max(6, (12f * u).toInt()) / 2 * 2
        val tile = Bitmap.createBitmap(ts, ts, Bitmap.Config.ARGB_8888)
        val tc = Canvas(tile)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG)
        val hi = Color.rgb(58, 58, 63)
        val lo = Color.rgb(14, 14, 16)
        val hs = ts / 2f
        // خليتان بتدرج رأسي وخليتان بتدرج أفقي (نسج متقاطع)
        tp.shader = LinearGradient(0f, 0f, 0f, hs, hi, lo, Shader.TileMode.CLAMP)
        tc.drawRect(0f, 0f, hs, hs, tp)
        tp.shader = LinearGradient(0f, hs, 0f, ts.toFloat(), hi, lo, Shader.TileMode.CLAMP)
        tc.drawRect(hs, hs, ts.toFloat(), ts.toFloat(), tp)
        tp.shader = LinearGradient(hs, 0f, ts.toFloat(), 0f, lo, hi, Shader.TileMode.CLAMP)
        tc.drawRect(hs, 0f, ts.toFloat(), hs, tp)
        tp.shader = LinearGradient(0f, hs, hs, hs, lo, hi, Shader.TileMode.CLAMP)
        tc.drawRect(0f, hs, hs, ts.toFloat(), tp)
        fillP(q)
        q.shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        c.drawRect(0f, 0f, w, h, q)
        q.shader = LinearGradient(0f, 0f, w * 0.5f, h * 0.6f, al(Color.WHITE, 34), al(Color.WHITE, 0), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, q)
        q.shader = LinearGradient(0f, h * 0.62f, 0f, h, al(c2, 0), al(c2, 82), Shader.TileMode.CLAMP)
        c.drawRect(0f, h * 0.62f, w, h, q)
        q.shader = null
        vignette(c, q, Color.BLACK, 120, w, h)
    }

    // ---- سداسيات: شبكة خلايا نحل رفيعة مع توهج خفيف ----
    private fun hexes(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.82f, h * 0.12f, w * 0.55f, c2, 38)
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.5f * u)
        q.color = al(c2, 50)
        val r = 34f * u
        val dx = r * 1.732f
        val dy = r * 1.5f
        var row = 0
        var y = 0f
        while (y < h + r) {
            var x = if (row % 2 == 0) 0f else dx / 2f
            while (x < w + dx) {
                val p = Path()
                for (i in 0..5) {
                    val a = PI / 3.0 * i + PI / 6.0
                    val px = x + r * cos(a).toFloat()
                    val py = y + r * sin(a).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                c.drawPath(p, q)
                x += dx
            }
            y += dy
            row++
        }
        fillP(q)
        vignette(c, q, Color.BLACK, 140, w, h)
    }

    // ---- ألماس: شبكة معينات متقاطعة ----
    private fun diamonds(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.6f * u)
        q.color = al(c2, 42)
        val s = 62f * u
        var x = -h
        while (x < w + h) {
            c.drawLine(x, 0f, x + h, h, q)
            c.drawLine(x + h, 0f, x, h, q)
            x += s
        }
        fillP(q)
        blob(c, q, w * 0.2f, h * 0.9f, w * 0.5f, c2, 30)
        vignette(c, q, Color.BLACK, 110, w, h)
    }

    // ---- طبوغرافيا: دوائر كنتورية متداخلة ----
    private fun topo(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.6f * u)
        for (k in 1..16) {
            q.color = al(c2, max(10, 70 - k * 4))
            c.drawCircle(w * 0.78f, h * 0.28f, k * 34f * u, q)
        }
        for (k in 1..12) {
            q.color = al(c2, max(10, 56 - k * 4))
            c.drawCircle(w * 0.12f, h * 0.95f, k * 42f * u, q)
        }
        fillP(q)
        vignette(c, q, Color.BLACK, 120, w, h)
    }

    // ---- أشعة: مروحة خطوط من الزاوية العليا ----
    private fun rays(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        q.style = Paint.Style.STROKE
        q.strokeCap = Paint.Cap.BUTT
        val cx = w * 0.92f
        val cy = -h * 0.18f
        val len = w * 1.6f
        for (i in 0 until 26) {
            val a = PI * 0.52 + i * (PI * 0.5 / 26.0)
            q.strokeWidth = (if (i % 2 == 0) 14f else 6f) * u
            q.color = al(c2, if (i % 2 == 0) 26 else 14)
            c.drawLine(cx, cy, cx + len * cos(a).toFloat(), cy + len * sin(a).toFloat(), q)
        }
        fillP(q)
        blob(c, q, cx, cy + h * 0.1f, w * 0.6f, c2, 46)
        vignette(c, q, Color.BLACK, 130, w, h)
    }

    // ---- هولوغرام: خطوط مسح وشعاع وأقواس زوايا ----
    private fun scan(c: Canvas, q: Paint, t: Theme, c2: Int, w: Float, h: Float, u: Float) {
        blob(c, q, w * 0.5f, h * 0.5f, w * 0.6f, t.accent, 70)
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1f, 1.2f * u)
        var y = 0f
        var i = 0
        while (y < h) {
            q.color = al(t.accent, if (i % 4 == 0) 42 else 18)
            c.drawLine(0f, y, w, y, q)
            y += 5f * u
            i++
        }
        fillP(q)
        q.shader = LinearGradient(0f, h * 0.30f, 0f, h * 0.46f,
            intArrayOf(al(t.accent, 0), al(t.accent, 74), al(t.accent, 0)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, h * 0.30f, w, h * 0.46f, q)
        q.shader = null
        q.style = Paint.Style.STROKE
        q.strokeWidth = max(1.5f, 2.4f * u)
        q.color = al(c2, 170)
        val m = 14f * u
        val len = 40f * u
        c.drawLine(m, m, m + len, m, q)
        c.drawLine(m, m, m, m + len, q)
        c.drawLine(w - m, m, w - m - len, m, q)
        c.drawLine(w - m, m, w - m, m + len, q)
        c.drawLine(m, h - m, m + len, h - m, q)
        c.drawLine(m, h - m, m, h - m - len, q)
        c.drawLine(w - m, h - m, w - m - len, h - m, q)
        c.drawLine(w - m, h - m, w - m, h - m - len, q)
        fillP(q)
    }
}

/** قائمة الخطوط المشتركة بين لوحة المفاتيح والتطبيق (الاسم العربي، العائلة أو ملف الخط داخل التطبيق). */
object Fonts {
    val list: List<Pair<String, String>> = listOf(
        "خط النظام (الافتراضي)" to "", "Sans" to "sans-serif", "متوسط" to "sans-serif-medium",
        "رفيع" to "sans-serif-light", "مضغوط" to "sans-serif-condensed", "Serif" to "serif",
        "ثابت العرض" to "monospace", "كتابة يد" to "casual", "خط مائل" to "cursive",
        "كوفي هندسي حديث" to "asset:reemkufi.ttf",
        "القاهرة" to "asset:font_cairo.ttf", "تجوال" to "asset:font_tajawal.ttf",
        "المراعي" to "asset:font_almarai.ttf", "أميري (نسخ)" to "asset:font_amiri.ttf",
        "لاله زار" to "asset:font_lalezar.ttf", "تشانغا" to "asset:font_changa.ttf",
        "المسيري" to "asset:font_elmessiri.ttf", "نوتو كوفي" to "asset:font_notokufiarabic.ttf",
        "نوتو نسخ" to "asset:font_notonaskharabic.ttf", "رقّاص" to "asset:font_rakkas.ttf",
        "رقعة" to "asset:font_arefruqaa.ttf", "ليموناضة" to "asset:font_lemonada.ttf",
        "مرحي" to "asset:font_marhey.ttf", "جمهورية" to "asset:font_jomhuria.ttf",
        "مدى" to "asset:font_mada.ttf", "بلاكس" to "asset:font_blaka.ttf",
        "هرمتان" to "asset:font_harmattan.ttf", "شهرزاد" to "asset:font_scheherazadenew.ttf",
        "كوفام" to "asset:font_kufam.ttf", "كاتبة" to "asset:font_katibeh.ttf",
        "ريدكس" to "asset:font_readexpro.ttf", "IBM عربي" to "asset:font_ibmplexsansarabic.ttf",
        "Poppins" to "asset:font_poppins.ttf", "Montserrat" to "asset:font_montserrat.ttf",
        "Oswald" to "asset:font_oswald.ttf", "Playfair" to "asset:font_playfairdisplay.ttf",
        "Lobster" to "asset:font_lobster.ttf", "Pacifico" to "asset:font_pacifico.ttf"
    )

    private val cache = HashMap<Int, Typeface>()

    /** أرقام الخطوط الموجودة فعلًا: خطوط النظام + ملفات الخطوط التي نزلت داخل التطبيق. */
    fun available(ctx: Context): List<Int> {
        val have: Set<String> = try {
            ctx.assets.list("")?.toSet() ?: emptySet()
        } catch (e: Throwable) {
            emptySet()
        }
        val out = ArrayList<Int>()
        for (i in list.indices) {
            val fam = list[i].second
            if (fam.startsWith("asset:") && fam.removePrefix("asset:") !in have) continue
            out.add(i)
        }
        return out
    }

    fun face(ctx: Context, i: Int): Typeface {
        val fam = list[i.coerceIn(0, list.size - 1)].second
        if (fam.startsWith("asset:")) {
            val hit = cache[i]
            if (hit != null) return hit
            val f = try {
                Typeface.createFromAsset(ctx.assets, fam.removePrefix("asset:"))
            } catch (e: Throwable) {
                Typeface.DEFAULT
            }
            cache[i] = f
            return f
        }
        return if (fam.isEmpty()) Typeface.DEFAULT else Typeface.create(fam, Typeface.NORMAL)
    }
}

/** اختصارات النصوص: اكتب الاختصار ثم مسافة فيتحوّل إلى النص الكامل. تُحفظ كـ JSON في التفضيلات. */
object Snips {
    private const val KEY = "snips"
    const val MAX = 100

    fun load(prefs: SharedPreferences): MutableList<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()
        val raw = prefs.getString(KEY, "") ?: ""
        if (raw.isEmpty()) return out
        try {
            val a = JSONArray(raw)
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val k = o.optString("k", "")
                val v = o.optString("v", "")
                if (k.isNotEmpty() && v.isNotEmpty()) out.add(k to v)
            }
        } catch (e: Throwable) {
        }
        return out
    }

    fun rawOf(prefs: SharedPreferences): String = prefs.getString(KEY, "") ?: ""

    fun save(prefs: SharedPreferences, list: List<Pair<String, String>>) {
        val a = JSONArray()
        for ((k, v) in list) a.put(JSONObject().put("k", k).put("v", v))
        prefs.edit().putString(KEY, a.toString()).putLong("appTick", System.currentTimeMillis()).apply()
    }

    /** يعوّض {date} بتاريخ اليوم و{time} بالوقت الآن. */
    fun expand(text: String): String {
        var s = text
        if (s.contains("{date}")) {
            s = s.replace("{date}", java.text.SimpleDateFormat("yyyy/MM/dd", java.util.Locale.ENGLISH).format(java.util.Date()))
        }
        if (s.contains("{time}")) {
            s = s.replace("{time}", java.text.SimpleDateFormat("HH:mm", java.util.Locale.ENGLISH).format(java.util.Date()))
        }
        return s
    }

    fun clip(text: String, n: Int): String = if (text.length <= n) text else text.substring(0, min(n, text.length)) + "…"
}
