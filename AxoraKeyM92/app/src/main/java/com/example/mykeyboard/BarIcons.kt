package com.example.mykeyboard

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * أيقونات الشريط العلوي واللوحات. كل أيقونة تُرسم حول مركزها بالمقاس المقيس من صور المرجع (عرض 1080 = u 1).
 */
object BarIcons {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rf = RectF()
    private var glow = 0f

    val names = setOf(
        "gear", "gearFill", "calc", "gif", "smile", "trans", "transOn", "clip", "kb", "trash", "lock", "unlock",
        "plus", "dots", "pinFill", "pinOutline", "clock", "clockFill", "shift", "shiftOn", "backspace", "backFill",
        "search", "mic", "smileHint", "closeFill", "magnify", "heart", "face", "ball", "flag", "bulb", "burger",
        "flower", "sparkFace", "emoOn", "emoOff", "tabEmo", "tabKao", "tabGreet", "tabCombo", "tabHello", "ai", "stop", "growUp", "growDown"
    )

    /** يرسم الأيقونة id متمركزة في (cx,cy). col لون الأيقونة، bg لون الخلفية خلفها (للفتحات). يعيد false إن لم تكن معروفة. */
    fun draw(c: Canvas, id: String, cx: Float, cy: Float, u: Float, col: Int, bg: Int): Boolean {
        if (id !in names) return false
        c.save()
        c.translate(cx, cy)
        c.scale(u, u)
        val g = G(c, col, bg)
        when (id) {
            "gear" -> g.gear()
            "gearFill" -> g.gearFill()
            "calc" -> g.calc()
            "gif" -> g.gif()
            "smile" -> g.smile(3f)
            "trans" -> g.trans(false)
            "transOn" -> g.trans(true)
            "clip" -> g.clip()
            "kb" -> g.kb()
            "trash" -> g.trash()
            "lock" -> g.lock(false)
            "unlock" -> g.lock(true)
            "plus" -> g.plus()
            "dots" -> g.dots()
            "pinFill" -> g.pinFill()
            "pinOutline" -> g.pinOutline()
            "clock" -> g.clock()
            "clockFill" -> g.clockFill()
            "shift" -> g.shift(false)
            "shiftOn" -> g.shift(true)
            "backspace" -> g.backspace()
            "backFill" -> g.backFill()
            "search" -> g.search()
            "mic" -> g.mic()
            "smileHint" -> {
                c.scale(0.51f, 0.51f)
                g.smile(4.4f)
            }
            "closeFill" -> g.closeFill()
            "magnify" -> g.magnify()
            "heart" -> g.heart()
            "face" -> g.face()
            "ball" -> g.ball()
            "flag" -> g.flag()
            "bulb" -> g.bulb()
            "burger" -> g.burger()
            "flower" -> g.flower()
            "sparkFace" -> g.sparkFace()
            "emoOn" -> g.emoToggle(true)
            "emoOff" -> g.emoToggle(false)
            "tabEmo" -> g.tabEmo()
            "tabKao" -> g.tabKao()
            "tabGreet" -> g.tabGreet()
            "tabCombo" -> g.tabCombo()
            "tabHello" -> g.tabHello()
            "ai" -> g.ai()
            "stop" -> g.stop()
            "growUp" -> g.grow(true)
            "growDown" -> g.grow(false)
        }
        c.restore()
        return true
    }

    /** توهج نيون حول الأيقونة المفرغة: ثلاث طبقات أسمك وأخفّ ثم الأيقونة الحادة (يعمل بدون تسريع خاص). */
    fun drawGlow(c: Canvas, id: String, cx: Float, cy: Float, u: Float, col: Int, bg: Int, glowCol: Int): Boolean {
        if (id !in names) return false
        val widths = floatArrayOf(11f, 7f, 3.6f)
        val alphas = intArrayOf(30, 46, 78)
        for (i in widths.indices) {
            glow = widths[i]
            draw(c, id, cx, cy, u, (alphas[i] shl 24) or (glowCol and 0xFFFFFF), bg)
        }
        glow = 0f
        return draw(c, id, cx, cy, u, col, bg)
    }

    private class G(val c: Canvas, val col: Int, val bg: Int) {
        fun st(w: Float, color: Int = col) {
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = w + glow
            p.strokeCap = Paint.Cap.ROUND
            p.strokeJoin = Paint.Join.ROUND
            p.color = color
        }

        fun fl(color: Int = col) {
            p.shader = null
            p.style = Paint.Style.FILL
            p.color = color
        }

        fun ln(x0: Float, y0: Float, x1: Float, y1: Float) {
            c.drawLine(x0, y0, x1, y1, p)
        }

        fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float) {
            rf.set(l, t, r, b)
            c.drawRoundRect(rf, rad, rad, p)
        }

        fun arc(cx: Float, cy: Float, rx: Float, ry: Float, start: Float, sweep: Float) {
            rf.set(cx - rx, cy - ry, cx + rx, cy + ry)
            c.drawArc(rf, start, sweep, false, p)
        }

        fun circle(cx: Float, cy: Float, r: Float) {
            c.drawCircle(cx, cy, r, p)
        }

        fun star4(cx: Float, cy: Float, r: Float, color: Int = col) {
            fl(color)
            path.reset()
            val k = r * 0.26f
            path.moveTo(cx, cy - r)
            path.quadTo(cx + k, cy - k, cx + r, cy)
            path.quadTo(cx + k, cy + k, cx, cy + r)
            path.quadTo(cx - k, cy + k, cx - r, cy)
            path.quadTo(cx - k, cy - k, cx, cy - r)
            path.close()
            c.drawPath(path, p)
        }

        fun polygon(cx: Float, cy: Float, r: Float, n: Int, startDeg: Double) {
            path.reset()
            for (i in 0 until n) {
                val a = (startDeg + 360.0 * i / n) * PI / 180.0
                val x = cx + r * cos(a).toFloat()
                val y = cy + r * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            c.drawPath(path, p)
        }

        // قلب بعرض w ومركزه (cx,cy)
        fun heartAt(cx: Float, cy: Float, w: Float, color: Int) {
            fl(color)
            val k = w / 47f
            path.reset()
            path.moveTo(cx, cy + 20.5f * k)
            path.cubicTo(cx - 12f * k, cy + 11f * k, cx - 23.5f * k, cy + 2f * k, cx - 23.5f * k, cy - 8.5f * k)
            path.cubicTo(cx - 23.5f * k, cy - 17f * k, cx - 17f * k, cy - 20.5f * k, cx - 11.5f * k, cy - 20.5f * k)
            path.cubicTo(cx - 6.5f * k, cy - 20.5f * k, cx - 2f * k, cy - 17.5f * k, cx, cy - 12.5f * k)
            path.cubicTo(cx + 2f * k, cy - 17.5f * k, cx + 6.5f * k, cy - 20.5f * k, cx + 11.5f * k, cy - 20.5f * k)
            path.cubicTo(cx + 17f * k, cy - 20.5f * k, cx + 23.5f * k, cy - 17f * k, cx + 23.5f * k, cy - 8.5f * k)
            path.cubicTo(cx + 23.5f * k, cy + 2f * k, cx + 12f * k, cy + 11f * k, cx, cy + 20.5f * k)
            path.close()
            c.drawPath(path, p)
        }

        // ---------- الشريط العلوي ----------

        fun gear() {
            st(3f)
            path.reset()
            val rt = 26f
            val rr = 20.3f
            val at = 14.0
            val ar = 22.0
            for (k in 0 until 6) {
                val th = -90.0 + 60.0 * k
                val rad = floatArrayOf(rr, rt, rt, rr)
                val ang = doubleArrayOf(th - ar, th - at, th + at, th + ar)
                for (i in 0 until 4) {
                    val a = ang[i] * PI / 180.0
                    val x = rad[i] * cos(a).toFloat()
                    val y = rad[i] * sin(a).toFloat()
                    if (k == 0 && i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }
            path.close()
            c.drawPath(path, p)
            circle(0f, 0f, 10.4f)
        }

        fun gearFill() {
            fl()
            path.reset()
            val n = 120
            for (i in 0..n) {
                val a = i * 2.0 * PI / n
                val r = 21f + 3.5f * cos(6.0 * (a - PI / 2.0)).toFloat()
                val x = r * cos(a).toFloat()
                val y = r * sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            c.drawPath(path, p)
            fl(bg)
            circle(0f, 0f, 6.2f)
        }

        fun calc() {
            st(3f)
            rr(-24f, -24f, 24f, 24f, 8f)
            st(3.2f)
            ln(-14f, -8f, -4f, -8f)
            ln(-9f, -13f, -9f, -3f)
            ln(5f, -8f, 14.5f, -8f)
            ln(-12.6f, 6.6f, -5.4f, 13.8f)
            ln(-12.6f, 13.8f, -5.4f, 6.6f)
            ln(5.2f, 6f, 14.5f, 6f)
            ln(5.2f, 13f, 14.5f, 13f)
        }

        fun gif() {
            st(3f)
            rr(-31.5f, -20.5f, 20.5f, 20.5f, 7f)
            path.reset()
            path.moveTo(20.5f, -10.8f)
            path.lineTo(31.5f, -15.8f)
            path.lineTo(31.5f, 15.8f)
            path.lineTo(20.5f, 10.8f)
            c.drawPath(path, p)
            val top = -8.5f
            val bot = 10f
            val gx = -16.5f
            p.strokeWidth = 2.6f
            path.reset()
            rf.set(gx - 7.6f, top, gx + 7.6f, bot)
            path.arcTo(rf, -38f, -322f, true)
            path.lineTo(gx + 0.8f, 0.6f)
            c.drawPath(path, p)
            val ix = -2f
            ln(ix, top, ix, bot)
            val fx = 7.5f
            ln(fx, top, fx, bot)
            ln(fx, top, fx + 8f, top)
            ln(fx, 0.2f, fx + 6.5f, 0.2f)
        }

        fun smile(sw: Float) {
            st(sw)
            circle(0f, 0f, 26.2f)
            arc(-11f, -2.5f, 7f, 7f, 180f, 180f)
            arc(11f, -2.5f, 7f, 7f, 180f, 180f)
            arc(0f, -0.1f, 15.6f, 15.6f, 33.5f, 113f)
        }

        fun trans(on: Boolean) {
            st(3.3f)
            // a
            arc(-23.4f, 4.6f, 9.4f, 9.4f, 0f, 360f)
            path.reset()
            path.moveTo(-33f, -6.5f)
            path.cubicTo(-31f, -12.5f, -26.5f, -13f, -22.5f, -13f)
            path.cubicTo(-17f, -13f, -14f, -9.5f, -14f, -3f)
            path.lineTo(-14f, 13.8f)
            c.drawPath(path, p)
            st(3f)
            // السهم
            ln(-5f, 1f, 16f, 1f)
            ln(10.8f, -4.8f, 16f, 1f)
            ln(10.8f, 6.8f, 16f, 1f)
            // أ
            fl()
            path.reset()
            path.moveTo(27.2f, -11.5f)
            path.lineTo(32.2f, -11.5f)
            path.cubicTo(32.2f, 5f, 31.4f, 18f, 30.2f, 24.2f)
            path.cubicTo(29.6f, 25.2f, 28.4f, 24.9f, 28.2f, 24f)
            path.cubicTo(27.4f, 16f, 27f, 4f, 27.2f, -11.5f)
            path.close()
            c.drawPath(path, p)
            st(2.4f)
            path.reset()
            path.moveTo(33.8f, -23.6f)
            path.cubicTo(31.5f, -25.4f, 27.6f, -24.8f, 27f, -22.4f)
            path.cubicTo(26.8f, -20.6f, 29.4f, -20.2f, 31.2f, -19.8f)
            c.drawPath(path, p)
            ln(24.8f, -14.2f, 34.2f, -17.2f)
            if (on) {
                fl(bg)
                circle(24f, 17f, 11.5f)
                st(2.6f)
                circle(24f, 17f, 9.2f)
                ln(19.5f, 17.2f, 22.8f, 20.6f)
                ln(22.8f, 20.6f, 28.8f, 13.6f)
            }
        }

        fun clip() {
            st(3f)
            // جسم الحافظة بفتحة علوية للمشبك
            path.reset()
            path.moveTo(-13.5f, -23f)
            path.cubicTo(-18.5f, -23f, -21.5f, -20f, -21.5f, -15f)
            path.lineTo(-21.5f, 17f)
            path.cubicTo(-21.5f, 22f, -18.5f, 25f, -13.5f, 25f)
            path.lineTo(13.5f, 25f)
            path.cubicTo(18.5f, 25f, 21.5f, 22f, 21.5f, 17f)
            path.lineTo(21.5f, -15f)
            path.cubicTo(21.5f, -20f, 18.5f, -23f, 13.5f, -23f)
            c.drawPath(path, p)
            rr(-9.5f, -25.5f, 9.5f, -21.5f, 2f)
            // المقص
            ln(-8f, -9.6f, 6.5f, 9f)
            ln(9f, -9.6f, -6.5f, 9f)
            circle(-8.8f, 12.2f, 4.1f)
            circle(8.8f, 12.2f, 4.1f)
        }

        // ---------- الحافظة ----------

        fun kb() {
            fl()
            for (i in 0 until 4) {
                val x = -23.4f + i * 12.73f
                rr(x, -17.8f, x + 8.6f, -9.2f, 1.4f)
                rr(x, -4.2f, x + 8.6f, 4.4f, 1.4f)
            }
            rr(-19f, 9.4f, 19f, 18f, 1.4f)
        }

        fun trash() {
            fl()
            rr(-6f, -25.5f, 6f, -21.5f, 1.6f)
            rr(-19.2f, -22.5f, 19.2f, -17.1f, 1f)
            path.reset()
            path.moveTo(-16.7f, -15f)
            path.lineTo(16.7f, -15f)
            path.lineTo(16.7f, 22f)
            path.cubicTo(16.7f, 24.5f, 15.5f, 25.5f, 13.2f, 25.5f)
            path.lineTo(-13.2f, 25.5f)
            path.cubicTo(-15.5f, 25.5f, -16.7f, 24.5f, -16.7f, 22f)
            path.close()
            c.drawPath(path, p)
            fl(bg)
            rr(-7.8f, -5.9f, -2.8f, 18.5f, 0.4f)
            rr(2.8f, -5.9f, 7.8f, 18.5f, 0.4f)
        }

        fun lock(open: Boolean) {
            fl()
            rr(-20.5f, -3f, 20.5f, 26f, 3.5f)
            st(4.2f)
            path.reset()
            path.moveTo(-11.4f, -2f)
            path.lineTo(-11.4f, -12.5f)
            rf.set(-11.4f, -24f, 11.4f, -1f)
            path.arcTo(rf, 180f, 180f, false)
            path.lineTo(11.4f, if (open) -9f else -2f)
            c.drawPath(path, p)
            fl(bg)
            circle(0f, 9.5f, 3.6f)
            st(3.4f, bg)
            ln(0f, 10f, 0f, 17f)
        }

        fun plus() {
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4.4f
            p.strokeCap = Paint.Cap.BUTT
            p.color = col
            ln(-21f, 0f, 21f, 0f)
            ln(0f, -21f, 0f, 21f)
        }

        fun dots() {
            fl()
            circle(0f, -19.2f, 5.4f)
            circle(0f, 0f, 5.4f)
            circle(0f, 19.2f, 5.4f)
        }

        fun pinFill() {
            fl()
            rr(-15f, -28.5f, 15f, -19.5f, 3.8f)
            rr(-10f, -21f, 10f, -3f, 0.5f)
            path.reset()
            path.moveTo(-10f, -4f)
            path.quadTo(-10f, 1.2f, -19.4f, 2.4f)
            path.lineTo(-19.4f, 6.6f)
            path.quadTo(-19.4f, 9.5f, -16.4f, 9.5f)
            path.lineTo(16.4f, 9.5f)
            path.quadTo(19.4f, 9.5f, 19.4f, 6.6f)
            path.lineTo(19.4f, 2.4f)
            path.quadTo(10f, 1.2f, 10f, -4f)
            path.close()
            c.drawPath(path, p)
            rr(-2.4f, 8f, 2.4f, 28.5f, 2.4f)
        }

        fun pinOutline() {
            c.save()
            c.scale(1.04f, 1.04f)
            c.rotate(45f)
            st(3.6f)
            path.reset()
            path.moveTo(-11.5f, -25f)
            path.lineTo(11.5f, -25f)
            path.quadTo(14.5f, -25f, 14.5f, -22f)
            path.lineTo(14.5f, -20f)
            path.quadTo(14.5f, -18f, 12.5f, -18f)
            path.lineTo(8.5f, -18f)
            path.lineTo(8.5f, -6f)
            path.quadTo(8.5f, -1.5f, 16f, -0.5f)
            path.lineTo(16.5f, 3.5f)
            path.quadTo(16.5f, 5.5f, 14.5f, 5.5f)
            path.lineTo(-14.5f, 5.5f)
            path.quadTo(-16.5f, 5.5f, -16.5f, 3.5f)
            path.lineTo(-16f, -0.5f)
            path.quadTo(-8.5f, -1.5f, -8.5f, -6f)
            path.lineTo(-8.5f, -18f)
            path.lineTo(-12.5f, -18f)
            path.quadTo(-14.5f, -18f, -14.5f, -20f)
            path.lineTo(-14.5f, -22f)
            path.quadTo(-14.5f, -25f, -11.5f, -25f)
            path.close()
            c.drawPath(path, p)
            ln(0f, 5.5f, 0f, 26f)
            c.restore()
        }

        fun clock() {
            st(2.8f)
            circle(0f, 0f, 15.6f)
            path.reset()
            path.moveTo(-0.8f, -7.4f)
            path.lineTo(0f, 0f)
            path.lineTo(7.4f, 3.6f)
            c.drawPath(path, p)
        }

        fun clockFill() {
            fl()
            circle(0f, 0f, 23f)
            st(3.6f, bg)
            path.reset()
            path.moveTo(0f, -11.5f)
            path.lineTo(0f, 0.5f)
            path.lineTo(9f, 6f)
            c.drawPath(path, p)
        }

        // ---------- أزرار لوحة الحروف ----------

        fun shift(on: Boolean) {
            if (on) fl() else st(2.8f)
            path.reset()
            path.moveTo(0f, -23.4f)
            path.lineTo(21.2f, -1.4f)
            path.lineTo(10.5f, -1.4f)
            path.lineTo(10.5f, 10f)
            path.lineTo(-10.5f, 10f)
            path.lineTo(-10.5f, -1.4f)
            path.lineTo(-21.2f, -1.4f)
            path.close()
            c.drawPath(path, p)
            rr(-11.4f, 16.6f, 11.4f, 22.6f, 1.6f)
        }

        fun backspace() {
            st(3f)
            path.reset()
            path.moveTo(-25.5f, 0f)
            path.lineTo(-10.5f, -15.6f)
            path.cubicTo(-9.6f, -16.5f, -8.8f, -16.8f, -7.4f, -16.8f)
            path.lineTo(19.6f, -16.8f)
            path.cubicTo(22.4f, -16.8f, 24.2f, -15f, 24.2f, -12.2f)
            path.lineTo(24.2f, 12.2f)
            path.cubicTo(24.2f, 15f, 22.4f, 16.8f, 19.6f, 16.8f)
            path.lineTo(-7.4f, 16.8f)
            path.cubicTo(-8.8f, 16.8f, -9.6f, 16.5f, -10.5f, 15.6f)
            path.close()
            c.drawPath(path, p)
            ln(-0.6f, -7.4f, 14.4f, 7.6f)
            ln(-0.6f, 7.6f, 14.4f, -7.4f)
        }

        fun backFill() {
            fl()
            path.reset()
            path.moveTo(-24.5f, 0f)
            path.lineTo(-11f, -17.2f)
            path.cubicTo(-10f, -18.4f, -9f, -19f, -7.5f, -19f)
            path.lineTo(20.5f, -19f)
            path.cubicTo(23f, -19f, 24.5f, -17.5f, 24.5f, -15f)
            path.lineTo(24.5f, 15f)
            path.cubicTo(24.5f, 17.5f, 23f, 19f, 20.5f, 19f)
            path.lineTo(-7.5f, 19f)
            path.cubicTo(-9f, 19f, -10f, 18.4f, -11f, 17.2f)
            path.close()
            c.drawPath(path, p)
            st(3.6f, bg)
            ln(-2.8f, -7.6f, 13.2f, 7.8f)
            ln(-2.8f, 7.8f, 13.2f, -7.6f)
        }

        fun search() {
            st(4.4f)
            circle(-3f, -2f, 19.4f)
            st(4.8f)
            ln(10.7f, 11.7f, 23.2f, 23.4f)
        }

        fun mic() {
            // الأيقونة مرسومة حول مركز الميكروفون (المقبض والخط السفلي أسفله)
            fl()
            rr(-11.2f, -22f, 11.2f, 3.3f, 11.2f)
            st(3.6f)
            path.reset()
            path.moveTo(-14.4f, -4.5f)
            path.lineTo(-14.4f, -0.4f)
            rf.set(-14.4f, -14.4f, 14.4f, 14.4f)
            path.arcTo(rf, 180f, -180f, false)
            path.lineTo(14.4f, -4.5f)
            c.drawPath(path, p)
            ln(0f, 14f, 0f, 19.5f)
            ln(-9.5f, 20.8f, 9.5f, 20.8f)
            // الخط السفلي
            st(3.4f)
            path.reset()
            path.moveTo(-26.5f, 26f)
            path.lineTo(-26.5f, 31.5f)
            path.lineTo(28.5f, 31.5f)
            path.lineTo(28.5f, 26f)
            c.drawPath(path, p)
        }

        fun closeFill() {
            fl()
            circle(0f, 0f, 25f)
            st(5f, bg)
            ln(-8f, -8f, 8f, 8f)
            ln(-8f, 8f, 8f, -8f)
        }

        fun magnify() {
            st(4.4f)
            circle(-5f, -5f, 15.5f)
            st(5f)
            ln(6.5f, 6.5f, 20.5f, 20.5f)
        }

        // ---------- أيقونات لوحة الرموز ----------

        fun heart() {
            heartAt(0f, 0f, 47f, col)
        }

        fun face() {
            fl()
            circle(0f, 0f, 23f)
            fl(bg)
            rf.set(-11.2f, -11f, -5.6f, -1.6f)
            c.drawOval(rf, p)
            rf.set(5.6f, -11f, 11.2f, -1.6f)
            c.drawOval(rf, p)
            st(3.4f, bg)
            arc(0f, -2f, 15.5f, 15.5f, 25f, 130f)
        }

        fun ball() {
            fl()
            circle(0f, 0f, 23f)
            c.save()
            path.reset()
            path.addCircle(0f, 0f, 23f, Path.Direction.CW)
            c.clipPath(path)
            fl(bg)
            polygon(0f, 0f, 8.8f, 5, -90.0)
            for (k in 0 until 5) {
                val a = (-90.0 + 72.0 * k) * PI / 180.0
                val ca = cos(a).toFloat()
                val sa = sin(a).toFloat()
                st(2.4f, bg)
                ln(8.8f * ca, 8.8f * sa, 15f * ca, 15f * sa)
                fl(bg)
                polygon(23f * ca, 23f * sa, 7.4f, 5, -90.0 + 72.0 * k + 180.0)
            }
            c.restore()
        }

        fun flag() {
            fl()
            rr(-19.5f, -24.5f, -15.5f, 24.5f, 2f)
            path.reset()
            path.moveTo(-15.5f, -23f)
            path.cubicTo(-7f, -27f, 3f, -17.5f, 19.5f, -22f)
            path.lineTo(19.5f, 2f)
            path.cubicTo(3f, 6.5f, -7f, -3f, -15.5f, 1.5f)
            path.close()
            c.drawPath(path, p)
        }

        fun bulb() {
            fl()
            circle(0f, -8f, 16.5f)
            path.reset()
            path.moveTo(-10.5f, 3f)
            path.lineTo(10.5f, 3f)
            path.lineTo(6.5f, 14f)
            path.lineTo(-6.5f, 14f)
            path.close()
            c.drawPath(path, p)
            rr(-5.5f, 16.5f, 5.5f, 24.5f, 3f)
        }

        fun burger() {
            fl()
            path.reset()
            path.moveTo(-22.5f, -6.5f)
            path.cubicTo(-22.5f, -17f, -12f, -21.5f, 0f, -21.5f)
            path.cubicTo(12f, -21.5f, 22.5f, -17f, 22.5f, -6.5f)
            path.close()
            c.drawPath(path, p)
            st(4.4f)
            path.reset()
            path.moveTo(-21.5f, 0.5f)
            path.quadTo(-16f, -5f, -10.7f, 0.5f)
            path.quadTo(-5.3f, 6f, 0f, 0.5f)
            path.quadTo(5.3f, -5f, 10.7f, 0.5f)
            path.quadTo(16f, 6f, 21.5f, 0.5f)
            c.drawPath(path, p)
            fl()
            rr(-22.5f, 8.5f, 22.5f, 21.5f, 5.5f)
        }

        fun flower() {
            fl()
            for (k in 0 until 5) {
                val a = (-90.0 + 72.0 * k) * PI / 180.0
                circle(-11.5f + 8.4f * cos(a).toFloat(), -8.5f + 8.4f * sin(a).toFloat(), 6.4f)
            }
            fl(bg)
            circle(-11.5f, -8.5f, 3.6f)
            st(3f)
            ln(-11.5f, 2f, -11.5f, 20.5f)
            fl()
            path.reset()
            path.moveTo(-11.5f, 15f)
            path.quadTo(-4f, 8f, 2f, 12f)
            path.quadTo(-4f, 20f, -11.5f, 15f)
            c.drawPath(path, p)
            // النحلة
            fl()
            rf.set(2.5f, 0f, 24.5f, 15.5f)
            c.drawOval(rf, p)
            fl(bg)
            rr(9f, 0.5f, 11.4f, 15f, 0f)
            rr(15f, 0.5f, 17.4f, 15f, 0f)
            st(2.4f)
            rf.set(7.5f, -9f, 16f, 0f)
            c.drawOval(rf, p)
            rf.set(14f, -10f, 22.5f, -1f)
            c.drawOval(rf, p)
        }

        fun sparkFace() {
            fl()
            circle(-2f, 3.5f, 19.5f)
            path.reset()
            path.moveTo(-17f, 12f)
            path.lineTo(-24f, 23.5f)
            path.lineTo(-9f, 20f)
            path.close()
            c.drawPath(path, p)
            star4(15f, -17f, 8f)
            star4(22.5f, -5f, 4.6f)
            star4(-9.5f, 0f, 4.6f, bg)
            star4(5.5f, 0f, 4.6f, bg)
            st(2.8f, bg)
            arc(-2f, 3f, 9.5f, 9f, 25f, 130f)
        }

        // الذكاء الاصطناعي: نجمة كبيرة ونجمتان صغيرتان (شرارات)
        fun ai() {
            star4(-3.5f, 3.5f, 19.5f)
            star4(15.5f, -15.5f, 8.5f)
            star4(16f, 16.5f, 5.2f)
        }

        // إيقاف: مربع ممتلئ بزوايا مدوّرة
        fun stop() {
            fl()
            rr(-11f, -11f, 11f, 11f, 4.5f)
        }

        // تكبير/تصغير: رأسا سهم متتاليان إلى الأعلى أو الأسفل
        fun grow(up: Boolean) {
            st(3.6f)
            val d = if (up) 1f else -1f
            for (y in floatArrayOf(-7f, 8f)) {
                ln(-12f, y + 6f * d, 0f, y - 6f * d)
                ln(0f, y - 6f * d, 12f, y + 6f * d)
            }
        }

        fun emoToggle(on: Boolean) {
            fl()
            circle(-8f, 9.5f, 26.5f)
            heartAt(-17.5f, 4f, 11.5f, bg)
            heartAt(1.5f, 4f, 11.5f, bg)
            st(3.2f, bg)
            arc(-8f, 13f, 12f, 9f, 25f, 130f)
            star4(-29f, -24.5f, 9.5f)
            if (on) {
                fl()
                rr(-7.5f, -36f, 34.5f, -13f, 11.5f)
                fl(bg)
                circle(23f, -24.5f, 7.6f)
            } else {
                st(2.6f)
                rr(-6.2f, -34.7f, 33.2f, -14.3f, 10.2f)
                fl()
                circle(4f, -24.5f, 6.6f)
            }
        }

        // ---------- تبويبات الإيموجي العلوية (ملونة) ----------

        fun tabEmo() {
            fl(0xFFFFC83D.toInt())
            circle(0f, 0f, 39f)
            st(2.6f, 0xFFE89A12.toInt())
            circle(0f, 0f, 38f)
            fl(0xFF5B3A00.toInt())
            rf.set(-16.5f, -20f, -8f, -4f)
            c.drawOval(rf, p)
            rf.set(8f, -20f, 16.5f, -4f)
            c.drawOval(rf, p)
            path.reset()
            path.moveTo(-26f, 3f)
            path.quadTo(0f, 8f, 26f, 3f)
            path.quadTo(22f, 30f, 0f, 30f)
            path.quadTo(-22f, 30f, -26f, 3f)
            path.close()
            c.drawPath(path, p)
            fl(0xFFFFFFFF.toInt())
            rr(-20f, 5f, 20f, 12f, 3f)
            fl(0xFFE5483C.toInt())
            rf.set(-11f, 19f, 11f, 31f)
            c.drawOval(rf, p)
        }

        fun tabKao() {
            st(3.2f)
            arc(-58f, 0f, 11f, 23f, 112f, 136f)
            arc(58f, 0f, 11f, 23f, -68f, 136f)
            for (s in intArrayOf(-1, 1)) {
                val ex = 34f * s
                st(3.2f)
                circle(ex, -1f, 17.2f)
                fl()
                path.reset()
                for (i in 0 until 10) {
                    val a = (-90.0 + 36.0 * i) * PI / 180.0
                    val r = if (i % 2 == 0) 10.5f else 4.4f
                    val x = ex + r * cos(a).toFloat()
                    val y = -1f + r * sin(a).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                c.drawPath(path, p)
            }
            st(3.2f)
            arc(0f, 3f, 8f, 8f, 20f, 140f)
        }

        fun tabGreet() {
            heartAt(0f, 0f, 84f, 0xFFE0312E.toInt())
            st(3f, 0xFFFFFFFF.toInt())
            path.reset()
            val k = 84f / 47f
            path.moveTo(0f, 20.5f * k)
            path.cubicTo(-12f * k, 11f * k, -23.5f * k, 2f * k, -23.5f * k, -8.5f * k)
            path.cubicTo(-23.5f * k, -17f * k, -17f * k, -20.5f * k, -11.5f * k, -20.5f * k)
            path.cubicTo(-6.5f * k, -20.5f * k, -2f * k, -17.5f * k, 0f, -12.5f * k)
            path.cubicTo(2f * k, -17.5f * k, 6.5f * k, -20.5f * k, 11.5f * k, -20.5f * k)
            path.cubicTo(17f * k, -20.5f * k, 23.5f * k, -17f * k, 23.5f * k, -8.5f * k)
            path.cubicTo(23.5f * k, 2f * k, 12f * k, 11f * k, 0f, 20.5f * k)
            path.close()
            c.drawPath(path, p)
            fl(0xFFFFFFFF.toInt())
            p.textAlign = Paint.Align.CENTER
            p.typeface = Typeface.DEFAULT_BOLD
            p.textSize = 21f
            c.drawText("كل عام", 0f, -4f, p)
            c.drawText("وأنتم بخير", 0f, 19f, p)
            p.typeface = Typeface.DEFAULT
        }

        fun tabCombo() {
            fl(0xFFFFC83D.toInt())
            circle(-5f, 0f, 36f)
            fl(0xFF1A1A1A.toInt())
            rr(-31f, -15f, -6f, -1f, 4f)
            rr(-4f, -15f, 21f, -1f, 4f)
            rr(-8f, -13f, -2f, -9f, 1f)
            path.reset()
            path.moveTo(-26f, 8f)
            path.quadTo(-5f, 12f, 16f, 8f)
            path.quadTo(12f, 29f, -5f, 29f)
            path.quadTo(-22f, 29f, -26f, 8f)
            path.close()
            c.drawPath(path, p)
            fl(0xFFE5483C.toInt())
            rf.set(-14f, 20f, 4f, 30f)
            c.drawOval(rf, p)
            // القلم
            c.save()
            c.translate(27f, 14f)
            c.rotate(40f)
            fl(0xFF3F8EEB.toInt())
            rr(-5f, -30f, 5f, 8f, 2f)
            fl(0xFFF48FB1.toInt())
            rr(-5f, -36f, 5f, -29f, 2f)
            fl(0xFFFFE0B2.toInt())
            path.reset()
            path.moveTo(-5f, 8f)
            path.lineTo(0f, 20f)
            path.lineTo(5f, 8f)
            path.close()
            c.drawPath(path, p)
            c.restore()
        }

        fun tabHello() {
            fl(0xFFE9ECEF.toInt())
            rr(-37f, -31f, 37f, 31f, 4f)
            fl(0xFF3C5A5B.toInt())
            rr(-33f, -27f, 33f, 27f, 2f)
            fl(0xFF4F7F55.toInt())
            path.reset()
            path.moveTo(-33f, 27f)
            path.lineTo(-33f, 8f)
            path.lineTo(-14f, -8f)
            path.lineTo(2f, 10f)
            path.lineTo(14f, 0f)
            path.lineTo(33f, 18f)
            path.lineTo(33f, 27f)
            path.close()
            c.drawPath(path, p)
            fl(0xFFFFFFFF.toInt())
            p.textAlign = Paint.Align.CENTER
            p.typeface = Typeface.DEFAULT_BOLD
            p.textSize = 26f
            c.drawText("اهلا", -2f, 9f, p)
            p.typeface = Typeface.DEFAULT
            c.save()
            c.translate(30f, 10f)
            c.rotate(40f)
            fl(0xFFFFC107.toInt())
            rr(-5f, -28f, 5f, 8f, 2f)
            fl(0xFFF48FB1.toInt())
            rr(-5f, -34f, 5f, -27f, 2f)
            fl(0xFFFFE0B2.toInt())
            path.reset()
            path.moveTo(-5f, 8f)
            path.lineTo(0f, 20f)
            path.lineTo(5f, 8f)
            path.close()
            c.drawPath(path, p)
            c.restore()
        }
    }
}
