package com.example.mykeyboard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** ألوان الشاشة الرئيسية: أسود مائل للزرقة مع لون مميّز أزرق/سماوي مأخوذ من أيقونة التطبيق. */
internal object Ui {
    val BASE = Color.rgb(5, 6, 10)
    val BLUE = Color.rgb(47, 140, 255)
    val CYAN = Color.rgb(24, 214, 236)
    val VIOLET = Color.rgb(124, 92, 255)
    val G1 = Color.rgb(37, 99, 235)
    val G2 = Color.rgb(14, 165, 233)
    val TEXT = Color.rgb(243, 245, 249)
    val SUB = Color.rgb(160, 168, 184)
    val DIM = Color.rgb(112, 120, 137)
    val GOOD = Color.rgb(61, 220, 151)
    val WARN = Color.rgb(255, 184, 77)

    fun white(a: Int): Int = Color.argb(a.coerceIn(0, 255), 255, 255, 255)

    fun alpha(c: Int, a: Int): Int = Color.argb(a.coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

    /** أرقام عربية-هندية (٠١٢٣…) */
    fun arNum(n: Int): String {
        val sb = StringBuilder()
        for (ch in n.toString()) sb.append(if (ch in '0'..'9') ('٠' + (ch - '0')) else ch)
        return sb.toString()
    }
}

/**
 * خلفية الشفق: قاعدة سوداء وفوقها توهجات ناعمة (أزرق، سماوي، بنفسجي، أبيض خافت) تدور ببطء شديد.
 * الأشكال تُرسم بتدرجات شعاعية جاهزة فلا يحدث أي تخصيص ذاكرة أثناء الحركة، وتتوقف الحركة عند إخفاء الشاشة.
 */
internal class AuroraView(ctx: Context) : View(ctx) {
    private class Blob(
        val rgb: Int, val a: Int,
        val fx: Float, val fy: Float, val rf: Float,
        val ax: Float, val ay: Float, val sp: Int, val ph: Float
    ) {
        var shader: Shader? = null
        var r = 1f
    }

    private val blobs = arrayOf(
        Blob(Ui.BLUE, 96, 0.12f, 0.10f, 0.80f, 0.12f, 0.05f, 1, 0.0f),
        Blob(Ui.CYAN, 58, 0.98f, 0.34f, 0.62f, 0.10f, 0.06f, 1, 2.2f),
        Blob(Ui.VIOLET, 60, 0.10f, 0.74f, 0.74f, 0.12f, 0.05f, 2, 4.1f),
        Blob(Color.WHITE, 24, 0.86f, 0.96f, 0.70f, 0.10f, 0.04f, 1, 1.0f)
    )
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fadePaint = Paint()
    private var fade: Shader? = null
    private var phase = 0f
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 38000L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedFraction
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        val m = max(w, h).toFloat()
        for (b in blobs) {
            b.r = m * b.rf
            b.shader = RadialGradient(
                0f, 0f, b.r,
                intArrayOf(Ui.alpha(b.rgb, b.a), Ui.alpha(b.rgb, (b.a * 0.38f).toInt()), Ui.alpha(b.rgb, 0)),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
            )
        }
        // تعتيم أعلى وأسفل الشاشة حتى تذوب الخلفية في شريطي الحالة والتنقل
        fade = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(Ui.BASE, Ui.alpha(Ui.BASE, 0), Ui.alpha(Ui.BASE, 0), Ui.BASE),
            floatArrayOf(0f, 0.05f, 0.9f, 1f), Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(Ui.BASE)
        val t = phase.toDouble() * 2.0 * PI
        for (b in blobs) {
            val ang = t * b.sp + b.ph
            val x = (b.fx + b.ax * sin(ang).toFloat()) * w
            val y = (b.fy + b.ay * cos(ang).toFloat()) * h
            paint.shader = b.shader
            canvas.save()
            canvas.translate(x, y)
            canvas.drawCircle(0f, 0f, b.r, paint)
            canvas.restore()
        }
        val f = fade
        if (f != null) {
            fadePaint.shader = f
            canvas.drawRect(0f, 0f, w, h, fadePaint)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!anim.isStarted) anim.start()
    }

    override fun onDetachedFromWindow() {
        anim.cancel()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) {
            if (!anim.isStarted) anim.start() else anim.resume()
        } else {
            anim.pause()
        }
    }
}

/** حلقة التقدّم حول الأيقونة: تمتلئ بتدرج أزرق/سماوي/بنفسجي كلما اكتملت خطوة. */
internal class RingView(ctx: Context) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private var shown = 0f
    private var anim: ValueAnimator? = null
    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f * d
        color = Ui.white(28)
    }
    private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f * d
        strokeCap = Paint.Cap.ROUND
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()
    private var cx = 0f
    private var cy = 0f

    fun show(p: Float) {
        anim?.cancel()
        val a = ValueAnimator.ofFloat(shown, p.coerceIn(0f, 1f))
        a.duration = 800L
        a.interpolator = DecelerateInterpolator(1.6f)
        a.addUpdateListener {
            shown = it.animatedValue as Float
            invalidate()
        }
        anim = a
        a.start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        cx = w / 2f
        cy = h / 2f
        val half = min(w, h) / 2f
        val r = half - 8f * d
        oval.set(cx - r, cy - r, cx + r, cy + r)
        arc.shader = SweepGradient(
            cx, cy,
            intArrayOf(Ui.CYAN, Ui.BLUE, Ui.VIOLET, Ui.CYAN),
            floatArrayOf(0f, 0.34f, 0.68f, 1f)
        )
        glow.shader = RadialGradient(
            cx, cy, half,
            intArrayOf(Ui.alpha(Ui.BLUE, 96), Ui.alpha(Ui.BLUE, 30), Ui.alpha(Ui.BLUE, 0)),
            floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(c: Canvas) {
        if (width <= 0 || height <= 0) return
        c.drawCircle(cx, cy, min(width, height) / 2f, glow)
        c.drawOval(oval, track)
        if (shown > 0.002f) {
            c.save()
            c.rotate(-90f, cx, cy)
            c.drawArc(oval, 0f, 360f * shown, false, arc)
            c.restore()
        }
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        super.onDetachedFromWindow()
    }
}

/** شارة رقم الخطوة: دائرة بحدّ خفيف وفيها الرقم، وتتحول إلى دائرة متدرجة بعلامة ✓ عند اكتمال الخطوة. */
internal class BadgeView(ctx: Context, private val label: String) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * d
    }
    private val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.8f * d
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 17f * d
        color = Ui.TEXT
        isFakeBoldText = true
    }
    private val path = Path()

    var done: Boolean = false
        set(v) {
            if (field == v) return
            field = v
            invalidate()
            if (v) {
                scaleX = 0.6f
                scaleY = 0.6f
                animate().scaleX(1f).scaleY(1f).setDuration(420L)
                    .setInterpolator(OvershootInterpolator(2.4f)).start()
            }
        }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) / 2f - 2f * d
        if (r <= 0f) return
        if (done) {
            fill.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, Ui.G1, Ui.CYAN, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, fill)
            path.reset()
            path.moveTo(cx - 0.42f * r, cy + 0.02f * r)
            path.lineTo(cx - 0.10f * r, cy + 0.34f * r)
            path.lineTo(cx + 0.44f * r, cy - 0.30f * r)
            c.drawPath(path, tick)
        } else {
            fill.shader = null
            fill.color = Ui.white(16)
            c.drawCircle(cx, cy, r, fill)
            stroke.color = Ui.white(80)
            c.drawCircle(cx, cy, r, stroke)
            val fm = txt.fontMetrics
            c.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2f, txt)
        }
    }
}

/** خلفية «زجاج»: تدرج أبيض شفاف من الأعلى للأسفل وحدّ لامع يخفت نحو الزاوية المقابلة. */
internal class GlassDrawable(
    private val radius: Float,
    private val d: Float,
    private val topA: Int = 38,
    private val botA: Int = 12
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val box = RectF()

    override fun onBoundsChange(b: Rect) {
        super.onBoundsChange(b)
        fill.shader = LinearGradient(
            0f, b.top.toFloat(), 0f, b.bottom.toFloat(),
            Ui.white(topA), Ui.white(botA), Shader.TileMode.CLAMP
        )
        line.shader = LinearGradient(
            b.left.toFloat(), b.top.toFloat(), b.right.toFloat(), b.bottom.toFloat(),
            intArrayOf(Ui.white(100), Ui.white(18), Ui.white(52)), null, Shader.TileMode.CLAMP
        )
        line.strokeWidth = max(1f, d)
    }

    override fun draw(c: Canvas) {
        val b = bounds
        if (b.width() <= 0 || b.height() <= 0) return
        val h = line.strokeWidth / 2f
        box.set(b.left + h, b.top + h, b.right - h, b.bottom - h)
        c.drawRoundRect(box, radius, radius, fill)
        c.drawRoundRect(box, radius, radius, line)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        line.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(cf: ColorFilter?) {
        fill.colorFilter = cf
        line.colorFilter = cf
        invalidateSelf()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** معاينة حيّة لحجم الكيبورد: جوال صغير ولوحة تكبر وتصغر مع الشريط. */
internal class KbPreview(ctx: Context) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    var pct: Int = 100
        set(v) {
            field = v
            invalidate()
        }

    // قيمة سالبة = فراغ، وقيمة موجبة = زر بهذا العرض النسبي
    private val rows = arrayOf(
        floatArrayOf(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f),
        floatArrayOf(-0.5f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, -0.5f),
        floatArrayOf(1.5f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.5f),
        floatArrayOf(1.3f, 1.3f, 4.8f, 1.3f, 1.7f)
    )

    private fun bar(c: Canvas, x: Float, y: Float, w: Float) {
        box.set(x, y, x + w, y + 6f * d)
        c.drawRoundRect(box, 3f * d, 3f * d, p)
    }

    override fun onDraw(c: Canvas) {
        val vw = width.toFloat()
        val vh = height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        val fw = min(vw, 168f * d)
        val fx = (vw - fw) / 2f
        val rad = 22f * d

        // جسم الجوال
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = Color.argb(110, 0, 0, 0)
        box.set(fx + 0.5f * d, 0.5f * d, fx + fw - 0.5f * d, vh - 0.5f * d)
        c.drawRoundRect(box, rad, rad, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = d
        p.color = Ui.white(64)
        c.drawRoundRect(box, rad, rad, p)
        p.style = Paint.Style.FILL

        // محتوى وهمي في الأعلى (محادثة)
        p.color = Ui.white(30)
        bar(c, fx + fw * 0.12f, 22f * d, fw * 0.50f)
        bar(c, fx + fw * 0.12f, 36f * d, fw * 0.34f)
        p.color = Ui.alpha(Ui.BLUE, 150)
        bar(c, fx + fw * 0.52f, 54f * d, fw * 0.36f)

        // اللوحة نفسها: ارتفاعها يتبع النسبة
        val pad = 8f * d
        val kh = vh * 0.62f * (pct / 130f)
        val top = vh - pad - kh
        val rowH = kh / rows.size
        val g = 2f * d
        val kr = 3f * d
        for (i in rows.indices) {
            val row = rows[i]
            var tot = 0f
            for (wgt in row) tot += abs(wgt)
            val unit = (fw - 2f * pad) / tot
            var x = fx + pad
            val y = top + i * rowH
            for (j in row.indices) {
                val wgt = row[j]
                val ww = abs(wgt) * unit
                if (wgt > 0f) {
                    p.color = if (i == rows.size - 1 && j == row.size - 1) Ui.BLUE else Ui.white(58)
                    box.set(x + g / 2f, y + g / 2f, x + ww - g / 2f, y + rowH - g / 2f)
                    c.drawRoundRect(box, kr, kr, p)
                }
                x += ww
            }
        }
    }
}

/** أيقونة سلة المهملات بخطوط رفيعة. */
internal class TrashIcon(ctx: Context, tint: Int) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = tint
    }
    private val path = Path()

    override fun onDraw(c: Canvas) {
        val s = min(width, height) / 24f
        if (s <= 0f) return
        val ox = (width - 24f * s) / 2f
        val oy = (height - 24f * s) / 2f
        p.strokeWidth = 1.9f * s
        path.reset()
        // الغطاء والمقبض
        path.moveTo(ox + 4f * s, oy + 7f * s)
        path.lineTo(ox + 20f * s, oy + 7f * s)
        path.moveTo(ox + 9f * s, oy + 7f * s)
        path.lineTo(ox + 9f * s, oy + 4.5f * s)
        path.lineTo(ox + 15f * s, oy + 4.5f * s)
        path.lineTo(ox + 15f * s, oy + 7f * s)
        // الجسم
        path.moveTo(ox + 6f * s, oy + 7f * s)
        path.lineTo(ox + 7f * s, oy + 19.5f * s)
        path.lineTo(ox + 17f * s, oy + 19.5f * s)
        path.lineTo(ox + 18f * s, oy + 7f * s)
        // الخطان الداخليان
        path.moveTo(ox + 10f * s, oy + 11f * s)
        path.lineTo(ox + 10f * s, oy + 16f * s)
        path.moveTo(ox + 14f * s, oy + 11f * s)
        path.lineTo(ox + 14f * s, oy + 16f * s)
        c.drawPath(path, p)
    }
}

/** معاينة تصميم جاهز: خلفيته المرسومة وفوقها لوحة صغيرة بألوانه وشكل أزراره. */
internal class DesignPreview(ctx: Context, private val design: Design) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val t = design.theme
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clip = Path()
    private val box = RectF()
    private val src = Rect()
    private val dst = RectF()
    private var bmp: Bitmap? = null
    private var tried = false
    private val rows = arrayOf(
        floatArrayOf(1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f),
        floatArrayOf(-0.5f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, -0.5f),
        floatArrayOf(1.5f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.5f),
        floatArrayOf(1.3f, 1.3f, 4.8f, 1.3f, 1.7f)
    )
    private val letters = arrayOf("ضصثقفغعهخح", "شسيبلاتنم", "ئءؤرىةو", "")

    private fun avg(a: Int, b: Int): Int = Color.argb(
        (Color.alpha(a) + Color.alpha(b)) / 2, (Color.red(a) + Color.red(b)) / 2,
        (Color.green(a) + Color.green(b)) / 2, (Color.blue(a) + Color.blue(b)) / 2
    )

    private fun withA(c: Int, a: Int): Int = Color.argb(a.coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        clip.reset()
        clip.addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 14f * d, 14f * d, Path.Direction.CW)
    }

    override fun onDraw(c: Canvas) {
        val vw = width.toFloat()
        val vh = height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        if (!tried) {
            tried = true
            if (t.deco != 0 || t.bg2 != 0) bmp = DesignBg.thumb(t)
        }
        c.save()
        c.clipPath(clip)
        val b = bmp
        p.shader = null
        p.style = Paint.Style.FILL
        if (b != null) {
            val sc = max(vw / b.width, vh / b.height)
            val sw = vw / sc
            val sh = vh / sc
            val l = (b.width - sw) / 2f
            val tp = (b.height - sh) / 2f
            src.set(l.toInt(), tp.toInt(), (l + sw).toInt(), (tp + sh).toInt())
            dst.set(0f, 0f, vw, vh)
            p.isFilterBitmap = true
            c.drawBitmap(b, src, dst, p)
        } else {
            c.drawColor(t.bg)
        }
        val pad = 7f * d
        // شريط الاقتراحات
        val barH = vh * 0.15f
        box.set(pad, pad, vw - pad, pad + barH)
        p.color = withA(t.bar, if (t.frost) 150 else 216)
        c.drawRoundRect(box, barH / 2f, barH / 2f, p)
        p.color = withA(t.text, 120)
        val pw = vw * 0.17f
        for (i in 0 until 3) {
            val x0 = vw * 0.5f + (i - 1) * (pw + 8f * d) - pw / 2f
            box.set(x0, pad + barH * 0.36f, x0 + pw, pad + barH * 0.64f)
            c.drawRoundRect(box, barH * 0.14f, barH * 0.14f, p)
        }
        // أزرار اللوحة
        val top = pad + barH + 5f * d
        val rowH = (vh - pad - top) / rows.size
        val gx = 2f * d
        val gy = 2.2f * d
        val edge = when {
            design.edgeGlow -> withA(t.accent, 190)
            t.frost -> Color.argb(80, 255, 255, 255)
            t.light -> KeyboardTheme.shade(t.bg, 0.62f)
            else -> KeyboardTheme.shade(t.bg, 0.45f)
        }
        var kt = t.keyTop
        var kb = t.keyBot
        if (Color.alpha(kt) == 255) kt = withA(kt, 208)
        if (Color.alpha(kb) == 255) kb = withA(kb, 208)
        val keyFill = avg(kt, kb)
        for (i in rows.indices) {
            val row = rows[i]
            var tot = 0f
            for (wgt in row) tot += abs(wgt)
            val unit = (vw - 2f * pad) / tot
            var x = pad
            val y = top + i * rowH
            var li = 0
            for (j in row.indices) {
                val wgt = row[j]
                val ww = abs(wgt) * unit
                if (wgt > 0f) {
                    box.set(x + gx / 2f, y + gy / 2f, x + ww - gx / 2f, y + rowH - gy / 2f)
                    val kr = when (design.shape) {
                        1 -> min(box.width(), box.height()) * 0.30f
                        2 -> min(box.width(), box.height()) / 2f
                        else -> 2f * d
                    }
                    val enter = i == rows.size - 1 && j == row.size - 1
                    p.style = Paint.Style.FILL
                    p.color = if (enter) withA(t.accent, 150) else keyFill
                    c.drawRoundRect(box, kr, kr, p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = max(1f, 0.8f * d)
                    p.color = edge
                    c.drawRoundRect(box, kr, kr, p)
                    p.style = Paint.Style.FILL
                    val lt = letters[i]
                    if (lt.isNotEmpty() && wgt == 1f && li < lt.length) {
                        p.color = t.text
                        p.textAlign = Paint.Align.CENTER
                        p.typeface = Typeface.DEFAULT
                        p.textSize = rowH * 0.50f
                        val cy = (box.top + box.bottom) / 2f - (p.descent() + p.ascent()) / 2f
                        c.drawText(lt.substring(li, li + 1), box.centerX(), cy, p)
                        li++
                    }
                }
                x += ww
            }
        }
        c.restore()
    }
}

/** مفتاح تشغيل/إيقاف بنفس روح الواجهة: مسار زجاجي يمتلئ بتدرج أزرق عند التشغيل. */
internal class ToggleView(ctx: Context) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()
    private var pos = 0f
    private var anim: ValueAnimator? = null

    var checked: Boolean = false
        private set

    fun show(v: Boolean, animate: Boolean) {
        checked = v
        anim?.cancel()
        val to = if (v) 1f else 0f
        if (!animate || width <= 0) {
            pos = to
            invalidate()
            return
        }
        val a = ValueAnimator.ofFloat(pos, to)
        a.duration = 170L
        a.addUpdateListener {
            pos = it.animatedValue as Float
            invalidate()
        }
        anim = a
        a.start()
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        setMeasuredDimension((50f * d).toInt(), (30f * d).toInt())
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        box.set(0f, h * 0.1f, w, h * 0.9f)
        val r = box.height() / 2f
        p.style = Paint.Style.FILL
        p.shader = null
        p.color = Ui.white(44)
        c.drawRoundRect(box, r, r, p)
        if (pos > 0.01f) {
            p.shader = LinearGradient(box.left, 0f, box.right, 0f, Ui.G1, Ui.CYAN, Shader.TileMode.CLAMP)
            p.alpha = (255 * pos).toInt().coerceIn(0, 255)
            c.drawRoundRect(box, r, r, p)
            p.shader = null
            p.alpha = 255
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = max(1f, d)
        p.color = Ui.white(70)
        c.drawRoundRect(box, r, r, p)
        val kr = r - 3f * d
        val cx = box.left + r + (box.width() - 2f * r) * pos
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        c.drawCircle(cx, box.centerY(), kr, p)
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        super.onDetachedFromWindow()
    }
}
