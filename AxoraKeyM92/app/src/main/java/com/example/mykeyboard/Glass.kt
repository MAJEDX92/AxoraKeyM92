package com.example.mykeyboard

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.max

/**
 * الزجاج: لا يعتمد على تغبيش النظام (بعض الهواتف تعطّله).
 * نرسم خلفية سوداء/رمادية فيها أقواس ضوء ودوائر بوكيه، ونصنع منها نسخة خفيفة التغبيش
 * تظهر داخل كل زر مكبّرة قليلًا (كعدسة)، فيبدو الزر لوح زجاج فعلي فوق الخلفية الحادة:
 * ظل تماس، لمعان منحنٍ في النصف العلوي، توهج سفلي، وحافة مضيئة.
 */
object Glass {
    private const val GW = 540
    private const val GH = 420
    private const val LENS = 1.12f

    /** إعدادات كل نمط: تغميق/رفع الجسم المغبّش، وشدّة الطبقات البيضاء (قيم ألفا 0..255). */
    private class Sty(
        val gain: Float, val lift: Float,
        val t1: Int, val t2: Int, val t1d: Int, val t2d: Int,
        val gloss: Int, val gloss2: Int, val glow: Int, val bev: Int, val rim: Int
    )

    private val BLACK = Sty(0.82f, 2f, 32, 7, 100, 46, 58, 12, 44, 102, 240)
    private val GRAY = Sty(1.00f, 8f, 40, 12, 110, 52, 50, 12, 44, 100, 240)

    var sharp: Bitmap? = null
        private set
    var blur: Bitmap? = null
        private set
    private var builtKey = ""
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val m = Matrix()
    private val rim = RectF()
    private val box = RectF()
    private val oval = RectF()
    private val pRr = Path()
    private val pOv = Path()
    private val pGloss = Path()

    private class Blob(val x: Float, val y: Float, val r: Float, val rgb: Int, val a: Float)

    /** دائرة بوكيه: المركز والنصف قطر نسبةً لعرض/ارتفاع الخلفية، وألفا التعبئة وألفا الحلقة. */
    private class Disc(val fx: Float, val fy: Float, val r: Float, val a: Float, val ring: Float)

    private fun argb(rgb: Int, a: Int) = Color.argb(a.coerceIn(0, 255), (rgb shr 16) and 255, (rgb shr 8) and 255, rgb and 255)

    /** يبني الخلفية والنسخة المغبّشة عند أول استخدام أو عند تغيّر النمط أو صورة الخلفية. */
    fun ensure(user: Bitmap?) {
        val style = Pal.glassStyle
        val k = "$style|" + (if (user == null) 0 else System.identityHashCode(user))
        if (k == builtKey && sharp != null && blur != null) return
        builtKey = k
        val s = Bitmap.createBitmap(GW, GH, Bitmap.Config.ARGB_8888)
        val c = Canvas(s)
        if (user != null) paintUser(c, user) else paintBackdrop(c, style)
        sharp = s
        blur = makeBlur(s, style, user != null)
    }

    private fun paintUser(c: Canvas, user: Bitmap) {
        val sc = max(GW.toFloat() / user.width, GH.toFloat() / user.height)
        val sw = GW / sc
        val sh = GH / sc
        val l = (user.width - sw) / 2f
        val t = (user.height - sh) / 2f
        c.drawBitmap(user, Rect(l.toInt(), t.toInt(), (l + sw).toInt(), (t + sh).toInt()),
            RectF(0f, 0f, GW.toFloat(), GH.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
        c.drawColor(Color.argb(70, 0, 0, 0))
    }

    private fun paintBackdrop(c: Canvas, style: Int) {
        val w = GW.toFloat()
        val h = GH.toFloat()
        // نمطان بالأسود والرمادي فقط: 0 أسود، 1 رمادي
        val top = if (style == 0) 0x0B0C0E else 0x242528
        val bot = if (style == 0) 0x020203 else 0x0F1012
        val q = Paint(Paint.ANTI_ALIAS_FLAG)
        q.shader = LinearGradient(0f, 0f, 0f, h, argb(top, 255), argb(bot, 255), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, q)
        val blobs = if (style == 0) listOf(
            Blob(0.06f, 0.02f, 0.62f, 0xB9BFC8, 0.50f), Blob(0.98f, 0.30f, 0.60f, 0x7C828B, 0.55f),
            Blob(0.50f, 1.05f, 0.50f, 0xD8DCE2, 0.30f), Blob(0.34f, 0.60f, 0.18f, 0xFFFFFF, 0.12f)
        ) else listOf(
            Blob(0.06f, 0.02f, 0.62f, 0xC8CDD4, 0.52f), Blob(0.98f, 0.30f, 0.60f, 0x8A9099, 0.58f),
            Blob(0.50f, 1.05f, 0.50f, 0xE8EBEF, 0.34f), Blob(0.34f, 0.60f, 0.18f, 0xFFFFFF, 0.14f)
        )
        for (b in blobs) {
            val a = b.a * 255f
            q.shader = RadialGradient(b.x * w, b.y * h, b.r * w,
                intArrayOf(argb(b.rgb, a.toInt()), argb(b.rgb, (a * 0.62f).toInt()),
                    argb(b.rgb, (a * 0.18f).toInt()), argb(b.rgb, 0)),
                floatArrayOf(0f, 0.35f, 0.7f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, q)
        }
        // دوائر بوكيه ناعمة: تعبئة خفيفة وحلقة رفيعة عند الحافة (تُرى من خلال الأزرار كأنها خلف الزجاج)
        val da = if (style == 0) 1.0f else 1.15f
        val discs = listOf(
            Disc(0.20f, 0.55f, 95f, 0.16f * da, 0.30f), Disc(0.78f, 0.22f, 70f, 0.20f * da, 0.36f),
            Disc(0.58f, 0.78f, 58f, 0.16f * da, 0.30f), Disc(0.92f, 0.85f, 40f, 0.14f * da, 0.26f),
            Disc(0.40f, 0.10f, 36f, 0.14f * da, 0.26f)
        )
        for (d in discs) {
            val cx = d.fx * w
            val cy = d.fy * h
            q.style = Paint.Style.FILL
            q.shader = RadialGradient(cx, cy, d.r,
                intArrayOf(argb(0xFFFFFF, (d.a * 0.35f * 255f).toInt()), argb(0xFFFFFF, (d.a * 0.70f * 255f).toInt()),
                    argb(0xFFFFFF, (d.a * 255f).toInt()), argb(0xFFFFFF, 0)),
                floatArrayOf(0f, 0.70f, 0.97f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, d.r, q)
            q.shader = null
            q.style = Paint.Style.STROKE
            q.strokeWidth = 2f
            q.color = argb(0xFFFFFF, (d.ring * 255f).toInt())
            c.drawCircle(cx, cy, d.r, q)
        }
        q.style = Paint.Style.FILL
        // شعاع ضوء قطري خفيف
        val beam = Path()
        beam.moveTo(0.50f * w, 0f)
        beam.lineTo(0.86f * w, 0f)
        beam.lineTo(0.40f * w, h)
        beam.lineTo(0.04f * w, h)
        beam.close()
        q.shader = LinearGradient(0f, 0f, w, 0f,
            intArrayOf(argb(0xFFFFFF, 0), argb(0xFFFFFF, 36), argb(0xFFFFFF, 0)),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(beam, q)
        // أقواس وخطوط ضوئية (انعكاس زجاج) بتوهج مكدّس
        q.shader = null
        q.style = Paint.Style.STROKE
        q.strokeCap = Paint.Cap.ROUND
        val widths = floatArrayOf(11f, 6f, 3f, 1.4f)
        val alphas = intArrayOf(14, 26, 60, 150)
        // x0,y0, cx,cy, x1,y1, قوة
        val arcs = listOf(
            floatArrayOf(0f, 0.34f * h, 0.45f * w, 0.02f * h, w, 0.26f * h, 1f),
            floatArrayOf(0f, 0.92f * h, 0.55f * w, 0.55f * h, w, 0.80f * h, 0.75f),
            floatArrayOf(0.10f * w, h, 0.30f * w, 0.45f * h, 0.55f * w, 0f, 0.55f),
            floatArrayOf(0.35f * w, h, 0.60f * w, 0.50f * h, 0.95f * w, 0.05f * h, 0.40f)
        )
        for (ar in arcs) {
            val path = Path()
            path.moveTo(ar[0], ar[1])
            path.quadTo(ar[2], ar[3], ar[4], ar[5])
            for (i in widths.indices) {
                q.strokeWidth = widths[i]
                q.color = Color.argb((alphas[i] * ar[6]).toInt(), 255, 255, 255)
                c.drawPath(path, q)
            }
        }
    }

    // نسخة خفيفة التغبيش (نصف الدقة + تغبيش صندوقي مرتين): تبقى الأقواس والدوائر ظاهرة داخل الزر
    // بنعومة الزجاج المصنفر. التغميق/الرفع حسب النمط (الأسود أغمق).
    private fun makeBlur(src: Bitmap, style: Int, photo: Boolean): Bitmap {
        val st = if (style == 0) BLACK else GRAY
        val gain = if (photo) 0.95f else st.gain
        val lift = if (photo) 4f else st.lift
        val sat = if (photo) 1.25f else 1f
        val w = GW / 2
        val h = GH / 2
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        if (small !== src) small.recycle()
        val tmp = IntArray(px.size)
        repeat(2) {
            boxPass(px, tmp, w, h, 1, true)
            boxPass(tmp, px, w, h, 1, false)
        }
        for (i in px.indices) {
            val v = px[i]
            val r = (v shr 16) and 255
            val g = (v shr 8) and 255
            val b = v and 255
            val lum = r * 0.30f + g * 0.59f + b * 0.11f
            val rr = ((lum + (r - lum) * sat) * gain + lift).toInt().coerceIn(0, 255)
            val gg = ((lum + (g - lum) * sat) * gain + lift).toInt().coerceIn(0, 255)
            val bb = ((lum + (b - lum) * sat) * gain + lift).toInt().coerceIn(0, 255)
            px[i] = (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun boxPass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horiz: Boolean) {
        val n = if (horiz) w else h
        val lines = if (horiz) h else w
        val div = 2 * r + 1
        for (l in 0 until lines) {
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val j = i.coerceIn(0, n - 1)
                val v = src[if (horiz) l * w + j else j * w + l]
                sr += (v shr 16) and 255
                sg += (v shr 8) and 255
                sb += v and 255
            }
            for (i in 0 until n) {
                dst[if (horiz) l * w + i else i * w + l] =
                    (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val ja = (i + r + 1).coerceAtMost(n - 1)
                val jb = (i - r).coerceAtLeast(0)
                val a = src[if (horiz) l * w + ja else ja * w + l]
                val b = src[if (horiz) l * w + jb else jb * w + l]
                sr += ((a shr 16) and 255) - ((b shr 16) and 255)
                sg += ((a shr 8) and 255) - ((b shr 8) and 255)
                sb += (a and 255) - (b and 255)
            }
        }
    }

    /**
     * يرسم لوح زجاج داخل المستطيل r (بإحداثيات الـ View).
     * ox, oy: موضع الـ View داخل اللوحة الجذرية، ليظهر في الزر الجزء المقابل من الخلفية المغبّشة.
     * الطبقات (من الأسفل): ظل تماس ← جسم مغبّش مكبّر (عدسة) ← صبغة بيضاء ← لمعان منحنٍ ← لمعة قطرية
     * ← توهج سفلي ← حافة داخلية مشطوفة ← حافة مضيئة رفيعة.
     */
    fun drawFrost(
        c: Canvas, r: RectF, rad: Float, u: Float, ox: Float, oy: Float,
        rootW: Int, rootH: Int, down: Boolean, accent: Int, accentOn: Boolean
    ) {
        val w = r.width()
        val h = r.height()
        if (w <= 0f || h <= 0f || rootW <= 0 || rootH <= 0) return
        val st = if (Pal.glassStyle == 0) BLACK else GRAY
        val x0 = r.left
        val y0 = r.top
        val x1 = r.right
        val y1 = r.bottom
        p.style = Paint.Style.FILL
        p.shader = null
        // 0) ظل تماس: ظلان مزاحان للأسفل + إطار داكن رفيع حول الزر
        p.color = Color.argb(22, 0, 0, 0)
        box.set(x0, y0 + 4.5f * u, x1, y1 + 4.5f * u)
        c.drawRoundRect(box, rad, rad, p)
        p.color = Color.argb(42, 0, 0, 0)
        box.set(x0, y0 + 2.2f * u, x1, y1 + 2.2f * u)
        c.drawRoundRect(box, rad, rad, p)
        val g = 1.4f * u
        p.color = Color.argb(90, 0, 0, 0)
        box.set(x0 - g, y0 - g, x1 + g, y1 + g)
        c.drawRoundRect(box, rad + g, rad + g, p)
        // 1) جسم الزجاج: الجزء المغبّش من الخلفية خلف الزر، مكبّر قليلًا حول مركزه كعدسة
        val b = blur
        if (b != null) {
            val sh = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            m.setScale(rootW.toFloat() / b.width, rootH.toFloat() / b.height)
            m.postTranslate(-ox, -oy)
            m.postScale(LENS, LENS, r.centerX(), r.centerY())
            sh.setLocalMatrix(m)
            p.shader = sh
            p.color = Color.WHITE
            c.drawRoundRect(r, rad, rad, p)
        }
        // 2) صبغة لون التمييز لزر الإدخال
        if (accentOn) {
            p.shader = LinearGradient(0f, y0, 0f, y1, withAlpha(accent, 56), withAlpha(accent, 22), Shader.TileMode.CLAMP)
            c.drawRoundRect(r, rad, rad, p)
        }
        // 3) صبغة بيضاء متدرجة (أوضح عند الضغط)
        val a1 = if (down) st.t1d else st.t1
        val a2 = if (down) st.t2d else st.t2
        p.shader = LinearGradient(0f, y0, 0f, y1, Color.argb(a1, 255, 255, 255), Color.argb(a2, 255, 255, 255), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, rad, rad, p)
        // 4) لمعان منحنٍ في النصف العلوي بحافة سفلية مقوّسة: أوضح إشارة بصرية للزجاج
        pRr.reset()
        pRr.addRoundRect(r, rad, rad, Path.Direction.CW)
        oval.set(x0 - 0.35f * w, y0 - 1.05f * h, x1 + 0.35f * w, y0 + 0.50f * h)
        pOv.reset()
        pOv.addOval(oval, Path.Direction.CW)
        pGloss.reset()
        if (pGloss.op(pRr, pOv, Path.Op.INTERSECT)) {
            p.shader = LinearGradient(0f, y0, 0f, y0 + 0.50f * h,
                Color.argb(st.gloss, 255, 255, 255), Color.argb(st.gloss2, 255, 255, 255), Shader.TileMode.CLAMP)
            c.drawPath(pGloss, p)
        }
        // 5) لمعة قطرية خفيفة (انعكاس)
        p.shader = LinearGradient(x0, y0, x1, y1,
            intArrayOf(Color.argb(0, 255, 255, 255), Color.argb(0, 255, 255, 255), Color.argb(26, 255, 255, 255),
                Color.argb(0, 255, 255, 255), Color.argb(0, 255, 255, 255)),
            floatArrayOf(0f, 0.18f, 0.30f, 0.42f, 1f), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, rad, rad, p)
        // 6) توهج سفلي: يتركّز الضوء عند الحافة السفلية
        p.shader = LinearGradient(0f, y0, 0f, y1,
            intArrayOf(Color.argb(0, 255, 255, 255), Color.argb(0, 255, 255, 255), Color.argb(st.glow, 255, 255, 255)),
            floatArrayOf(0f, 0.66f, 1f), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, rad, rad, p)
        // 7) حافة داخلية مشطوفة عريضة: ساطعة من الأعلى اليسار وأخفّ من الأسفل اليمين
        val bw = 4.2f * u
        val bi = 2.1f * u + bw / 2f
        rim.set(x0 + bi, y0 + bi, x1 - bi, y1 - bi)
        p.style = Paint.Style.STROKE
        p.strokeWidth = bw
        p.shader = LinearGradient(x0, y0, x1, y1,
            intArrayOf(Color.argb(st.bev, 255, 255, 255), Color.argb(4, 255, 255, 255), Color.argb((st.bev * 0.62f).toInt(), 255, 255, 255)),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRoundRect(rim, max(rad - bi, 0f), max(rad - bi, 0f), p)
        // 8) حافة مضيئة رفيعة قطرية (انكسار الضوء)
        val sw = max(1f, 1.5f * u)
        rim.set(x0 + sw / 2f, y0 + sw / 2f, x1 - sw / 2f, y1 - sw / 2f)
        p.strokeWidth = sw
        p.shader = LinearGradient(x0, y0, x1, y1,
            intArrayOf(Color.argb(if (down) 255 else st.rim, 255, 255, 255), Color.argb(36, 255, 255, 255), Color.argb(150, 255, 255, 255)),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRoundRect(rim, max(rad - sw / 2f, 0f), max(rad - sw / 2f, 0f), p)
        // 9) هالة لون التمييز عند الضغط
        if (down && !accentOn) {
            val gw = 3.2f * u
            rim.set(x0 + gw / 2f, y0 + gw / 2f, x1 - gw / 2f, y1 - gw / 2f)
            p.shader = null
            p.strokeWidth = gw
            p.color = withAlpha(accent, 110)
            c.drawRoundRect(rim, max(rad - gw / 2f, 0f), max(rad - gw / 2f, 0f), p)
        }
        p.style = Paint.Style.FILL
        p.shader = null
    }

    private fun withAlpha(col: Int, a: Int) = Color.argb(a, Color.red(col), Color.green(col), Color.blue(col))
}
