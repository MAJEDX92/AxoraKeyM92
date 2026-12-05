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
 * رسم أيقونات مربعات قائمة الأدوات الأربع والعشرين.
 * الإحداثيات بوحدات مربع الأداة (165 بكسل) حول المركز، والرسم كله يُكبَّر بمعامل u.
 */
object ToolIcons {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rf = RectF()

    fun draw(c: Canvas, id: String, cx: Float, cy: Float, u: Float, col: Int, gray: Int, back: Int) {
        c.save()
        c.translate(cx, cy)
        c.scale(u, u)
        val g = G(c, col, gray, back)
        when (id) {
            "shape" -> g.palette()
            "phrases" -> g.clipboard(true)
            "clip" -> g.clipboard(false)
            "font" -> g.fontBox()
            "calc" -> g.calculator()
            "float" -> g.stand()
            "langs" -> g.kbGlobe()
            "sound" -> g.music()
            "light" -> g.sun()
            "size" -> g.kbMove()
            "numrow" -> g.num123()
            "cursor" -> g.diamond()
            "custom" -> g.cornerPlus()
            "toolbar" -> g.layered()
            "correct" -> g.aCheck()
            "onehand" -> g.kbRight()
            "copytr" -> g.transCheck()
            "frEn" -> g.frEn()
            "swipe" -> g.swipe()
            "cursortool" -> g.ibeam()
            "translate" -> g.tx("a→أ", 0f, 2f, 54f)
            "decor" -> g.ain()
            "caps" -> g.aa()
            "fontsize" -> g.aBoxUpDown()
        }
        c.restore()
    }

    private class G(val c: Canvas, val col: Int, val gray: Int, val back: Int) {
        fun st(w: Float = 4.4f) {
            p.style = Paint.Style.STROKE; p.strokeWidth = w
            p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = col
        }

        fun fl(color: Int) {
            p.style = Paint.Style.FILL; p.color = color
        }

        fun ln(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 4.4f) {
            st(w); c.drawLine(x1, y1, x2, y2, p)
        }

        fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float, w: Float = 4.4f) {
            st(w); rf.set(l, t, r, b); c.drawRoundRect(rf, rad, rad, p)
        }

        fun rrFill(l: Float, t: Float, r: Float, b: Float, rad: Float, color: Int) {
            fl(color); rf.set(l, t, r, b); c.drawRoundRect(rf, rad, rad, p)
        }

        fun ci(x: Float, y: Float, r: Float, w: Float = 4.4f) {
            st(w); c.drawCircle(x, y, r, p)
        }

        fun dot(x: Float, y: Float, r: Float, color: Int = col) {
            fl(color); c.drawCircle(x, y, r, p)
        }

        fun tx(s: String, x: Float, yc: Float, size: Float, color: Int = col,
               tf: Typeface = Typeface.DEFAULT, align: Paint.Align = Paint.Align.CENTER) {
            fl(color); p.typeface = tf; p.textSize = size; p.textAlign = align
            c.drawText(s, x, yc - (p.descent() + p.ascent()) / 2f, p)
            p.typeface = Typeface.DEFAULT
        }

        fun poly(vararg pts: Float, close: Boolean = true, fill: Boolean = false, w: Float = 4.4f) {
            path.reset()
            var k = 0
            while (k + 1 < pts.size) {
                if (k == 0) path.moveTo(pts[0], pts[1]) else path.lineTo(pts[k], pts[k + 1])
                k += 2
            }
            if (close) path.close()
            if (fill) fl(col) else st(w)
            c.drawPath(path, p)
        }

        fun chevron(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            poly(x1, y1, x2, y2, x3, y3, close = false)
        }

        // لوحة مفاتيح بصفين من النقاط وزر مسافة
        fun kb(l: Float, t: Float, r: Float, b: Float, dots: Int = 5) {
            rr(l, t, r, b, 5f)
            val w = r - l
            val h = b - t
            for (row in 0..1) {
                for (k in 0 until dots) {
                    dot(l + w * (0.5f + (k - (dots - 1) / 2f) * 0.17f), t + h * (0.27f + 0.25f * row), 2.8f)
                }
            }
            ln(l + w * 0.3f, t + h * 0.78f, r - w * 0.3f, t + h * 0.78f, 3.4f)
        }

        fun palette() {
            st(); rf.set(-39f, -30f, 31f, 38f); c.drawOval(rf, p)
            ci(10f, 21f, 6f, 3.6f)
            ci(-23f, -2f, 4.6f, 3.4f); ci(-12f, -17f, 4.6f, 3.4f); ci(3f, -19f, 4.6f, 3.4f); ci(-25f, 15f, 4.6f, 3.4f)
            ln(9f, -6f, 37f, -35f, 7f)
            dot(41f, -39f, 3.4f)
        }

        fun clipboard(pencil: Boolean) {
            rr(-34f, -30f, 34f, 40f, 8f)
            rrFill(-14f, -42f, 14f, -26f, 5f, back)
            rr(-12f, -40f, 12f, -28f, 4f)
            if (pencil) {
                c.save()
                c.translate(2f, 6f)
                c.rotate(-45f)
                rr(-4f, -7f, 26f, 7f, 2f)
                poly(-4f, -7f, -18f, 0f, -4f, 7f)
                c.restore()
                ln(-8f, 27f, 18f, 27f, 3.6f)
            } else {
                ln(-9f, 14f, 10f, -10f)
                ln(9f, 14f, -10f, -10f)
                ci(-10f, 22f, 7f, 3.8f)
                ci(10f, 22f, 7f, 3.8f)
            }
        }

        fun fontBox() {
            rr(-48f, -27f, 48f, 27f, 3f, 3.6f)
            rr(-42f, -21f, 42f, 21f, 2f, 3f)
            tx("الخط", 0f, 1f, 30f, col, Typeface.DEFAULT_BOLD)
        }

        fun calculator() {
            rr(-36f, -37f, 36f, 37f, 9f)
            ln(-21f, -18f, -7f, -18f, 4.6f); ln(-14f, -25f, -14f, -11f, 4.6f)
            ln(8f, -18f, 22f, -18f, 4.6f)
            ln(-20f, 4f, -8f, 16f, 4.6f); ln(-20f, 16f, -8f, 4f, 4.6f)
            ln(8f, 6f, 22f, 6f, 4.6f); ln(8f, 14f, 22f, 14f, 4.6f)
        }

        fun stand() {
            kb(-40f, -36f, 40f, 16f)
            poly(-6f, 24f, 6f, 24f, 0f, 31f, fill = true)
            ln(-20f, 37f, 20f, 37f, 3.6f)
        }

        fun kbGlobe() {
            kb(-44f, -29f, 24f, 20f)
            rrFill(2f, -8f, 46f, 36f, 22f, back)
            ci(24f, 14f, 17f, 3.6f)
            rf.set(15f, -3f, 33f, 31f); st(3.2f); c.drawOval(rf, p)
            ln(7f, 14f, 41f, 14f, 3.2f)
        }

        fun music() {
            ln(-26f, 22f, -26f, -26f); ln(18f, 16f, 18f, -36f)
            poly(-26f, -26f, 18f, -36f, 18f, -24f, -26f, -14f, fill = false)
            ci(-33f, 25f, 7f, 4f); ci(11f, 19f, 7f, 4f)
            for (side in 0..1) {
                val x = if (side == 0) -45f else 44f
                path.reset()
                path.moveTo(x, -34f)
                path.lineTo(x + 5f, -26f); path.lineTo(x - 5f, -18f); path.lineTo(x + 5f, -10f); path.lineTo(x - 5f, -2f)
                st(3.4f); c.drawPath(path, p)
            }
        }

        fun sun() {
            ci(0f, 0f, 21f)
            for (k in 0 until 8) {
                val a = (k * PI / 4).toFloat()
                ln(30f * cos(a), 30f * sin(a), 39f * cos(a), 39f * sin(a), 3.6f)
            }
        }

        fun kbMove() {
            kb(-44f, -29f, 24f, 20f)
            rrFill(2f, -12f, 45f, 31f, 8f, back)
            rrFill(5f, -9f, 42f, 28f, 6f, gray)
            val m = 23.5f
            val my = 9.5f
            p.color = back
            p.style = Paint.Style.STROKE; p.strokeWidth = 3f
            p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
            c.drawLine(m - 11f, my, m + 11f, my, p)
            c.drawLine(m, my - 11f, m, my + 11f, p)
            path.reset()
            path.moveTo(m - 5f, my - 6f); path.lineTo(m, my - 11f); path.lineTo(m + 5f, my - 6f)
            path.moveTo(m - 5f, my + 6f); path.lineTo(m, my + 11f); path.lineTo(m + 5f, my + 6f)
            path.moveTo(m - 6f, my - 5f); path.lineTo(m - 11f, my); path.lineTo(m - 6f, my + 5f)
            path.moveTo(m + 6f, my - 5f); path.lineTo(m + 11f, my); path.lineTo(m + 6f, my + 5f)
            c.drawPath(path, p)
        }

        fun num123() {
            rr(-39f, -32f, 39f, 32f, 7f)
            tx("123", 0f, 1f, 36f)
        }

        fun diamond() {
            chevron(-12f, -30f, 0f, -41f, 12f, -30f)
            chevron(-12f, 30f, 0f, 41f, 12f, 30f)
            chevron(-30f, -12f, -41f, 0f, -30f, 12f)
            chevron(30f, -12f, 41f, 0f, 30f, 12f)
        }

        fun cornerPlus() {
            val a = 37f
            val s = 15f
            chevron(-a, -a + s, -a, -a, -a + s, -a)
            chevron(a - s, -a, a, -a, a, -a + s)
            chevron(-a, a - s, -a, a, -a + s, a)
            chevron(a - s, a, a, a, a, a - s)
            ln(-14f, 0f, 14f, 0f); ln(0f, -14f, 0f, 14f)
        }

        fun layered() {
            rr(-12f, -33f, 30f, 9f, 5f)
            rrFill(-28f, -19f, 14f, 27f, 6f, back)
            rr(-26f, -17f, 14f, 25f, 5f)
            ln(-14f, 4f, 2f, 4f); ln(-6f, -4f, -6f, 12f)
            chevron(-36f, -4f, -42f, 4f, -36f, 12f)
            chevron(34f, -4f, 40f, 4f, 34f, 12f)
        }

        fun aCheck() {
            poly(-30f, 22f, -12f, -32f, 6f, 22f, close = false)
            ln(-24f, 4f, 0f, 4f)
            chevron(4f, 20f, 17f, 31f, 41f, 7f)
        }

        fun kbRight() {
            rr(-41f, -27f, 41f, 27f, 5f)
            for (row in 0..1) for (k in 0..2) dot(10f + k * 11f, -10f + row * 12f, 2.8f)
            ln(6f, 15f, 36f, 15f, 3.4f)
        }

        fun transCheck() {
            rr(-41f, -36f, 5f, 8f, 8f, 4f)
            tx("أ", -18f, -14f, 28f)   // تغيير a إلى أ (عربي)
            path.reset()
            path.moveTo(-2f, -34f); path.cubicTo(30f, -38f, 40f, -14f, 30f, 6f)
            st(3.6f); c.drawPath(path, p)
            tx("ع", 24f, -10f, 17f)
            rrFill(2f, 2f, 52f, 52f, 25f, back)
            ci(26f, 25f, 15f, 4f)
            chevron(19f, 25f, 24f, 31f, 34f, 19f)
            path.reset()
            path.moveTo(-34f, 14f); path.cubicTo(-30f, 30f, -16f, 38f, -2f, 38f)
            st(3.6f); c.drawPath(path, p)
        }

        fun frEn() {
            kb(-31f, -39f, 31f, -9f)
            tx("Fr", -24f, 25f, 25f, col, Typeface.DEFAULT_BOLD)
            tx("En", 25f, 25f, 25f, col, Typeface.DEFAULT_BOLD)
            ln(-8f, 21f, 8f, 21f, 3f); ln(-8f, 29f, 8f, 29f, 3f)
            poly(8f, 21f, 3f, 17f, 3f, 25f, fill = true)
            poly(-8f, 29f, -3f, 25f, -3f, 33f, fill = true)
        }

        fun swipe() {
            path.reset()
            path.moveTo(-35f, -36f)
            path.cubicTo(-38f, -18f, -8f, -34f, 4f, -22f)
            path.cubicTo(14f, -12f, 2f, -4f, -8f, -14f)
            path.cubicTo(-14f, -20f, 12f, -34f, 36f, -24f)
            st(3.6f); c.drawPath(path, p)
            rr(10f, -2f, 22f, 26f, 6f, 3.8f)
            rr(4f, 18f, 40f, 42f, 8f, 3.8f)
            ln(26f, 22f, 26f, 8f, 3.4f)
        }

        fun ibeam() {
            ln(0f, -35f, 0f, 35f); ln(-13f, -35f, 13f, -35f); ln(-13f, 35f, 13f, 35f)
            poly(-27f, -9f, -27f, 9f, -41f, 0f, fill = true)
            poly(27f, -9f, 27f, 9f, 41f, 0f, fill = true)
        }

        fun ain() {
            tx("ع", 0f, 6f, 104f, col, Typeface.DEFAULT)
            ln(-30f, 42f, 12f, 12f, 3.6f)
        }

        fun aa() {
            rr(-39f, -39f, 39f, 39f, 7f)
            tx("Aa", 0f, 2f, 52f)
        }

        fun aBoxUpDown() {
            rr(-41f, -39f, 21f, 25f, 6f)
            tx("A", -10f, -7f, 56f)
            rrFill(12f, 6f, 46f, 40f, 6f, gray)
            p.color = back
            p.style = Paint.Style.STROKE; p.strokeWidth = 3.2f
            p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
            c.drawLine(29f, 12f, 29f, 34f, p)
            path.reset()
            path.moveTo(23f, 18f); path.lineTo(29f, 12f); path.lineTo(35f, 18f)
            path.moveTo(23f, 28f); path.lineTo(29f, 34f); path.lineTo(35f, 28f)
            c.drawPath(path, p)
        }
    }
}
