package com.example.mykeyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** يصغّر حجم الخط حتى يتسع النص في العرض المطلوب */
private fun fitText(p: Paint, text: String, maxW: Float) {
    val w = p.measureText(text)
    if (w > maxW && w > 0f) p.textSize = p.textSize * maxW / w
}

/** صف خيار في صفحات الإعدادات: راديو، مفتاح تشغيل، علامة اختيار، سهم، أو إجراء. */
class OptRow(
    ctx: Context,
    private val b: Float,
    private val title: String,
    private val kind: Int,
    var checked: Boolean = false,
    private val sub: String? = null,
    private val tf: Typeface? = null,
    private val swatch: IntArray? = null,
    private val onTap: () -> Unit
) : View(ctx) {

    companion object {
        const val RADIO = 0
        const val SWITCH = 1
        const val CHECK = 2
        const val ARROW = 3
        const val ACTION = 4
    }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private val path = Path()
    private var down = false

    fun rowH(): Int = (b * (if (sub != null) 0.138f else 0.108f)).toInt()

    fun setOn(v: Boolean) {
        checked = v
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.style = Paint.Style.FILL
        if (down) {
            p.color = Pal.keyDown
            p.alpha = 90
            c.drawRect(0f, 0f, w, h, p)
            p.alpha = 255
        }
        p.color = Pal.divider
        c.drawRect(b * 0.03f, h - 1f, w - b * 0.03f, h, p)

        val xr = w - b * 0.045f
        val xl = b * 0.085f
        val sw = if (swatch != null) b * 0.045f * swatch.size + b * 0.02f else 0f
        p.typeface = tf ?: Typeface.DEFAULT
        p.textAlign = Paint.Align.RIGHT
        p.textSize = b * 0.042f
        p.color = if (kind == ACTION) Pal.accent else Pal.text
        fitText(p, title, xr - (xl + b * 0.09f + sw))
        val ty = if (sub != null) h * 0.40f else h / 2f
        c.drawText(title, xr, ty - (p.descent() + p.ascent()) / 2f, p)
        if (sub != null) {
            p.typeface = Typeface.DEFAULT
            p.textSize = b * 0.030f
            p.color = Pal.hint
            fitText(p, sub, xr - (xl + b * 0.05f))
            c.drawText(sub, xr, h * 0.75f - (p.descent() + p.ascent()) / 2f, p)
        }

        val cy = h / 2f
        when (kind) {
            RADIO -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = b * 0.0035f
                p.color = if (checked) Pal.accent else Pal.hint
                c.drawCircle(xl, cy, b * 0.02f, p)
                if (checked) {
                    p.style = Paint.Style.FILL
                    p.color = Pal.accent
                    c.drawCircle(xl, cy, b * 0.0115f, p)
                }
            }
            SWITCH -> {
                val tw = b * 0.092f
                val th = b * 0.048f
                rf.set(xl - tw / 2f, cy - th / 2f, xl + tw / 2f, cy + th / 2f)
                p.style = Paint.Style.FILL
                p.color = if (checked) Pal.accentBg else Pal.divider
                c.drawRoundRect(rf, th / 2f, th / 2f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = b * 0.003f
                p.color = if (checked) Pal.accent else Pal.hint
                c.drawRoundRect(rf, th / 2f, th / 2f, p)
                p.style = Paint.Style.FILL
                p.color = if (checked) Pal.accent else Pal.hint
                val kx = if (checked) rf.right - th / 2f else rf.left + th / 2f
                c.drawCircle(kx, cy, th * 0.34f, p)
            }
            CHECK -> {
                val s = b * 0.04f
                rf.set(xl - s / 2f, cy - s / 2f, xl + s / 2f, cy + s / 2f)
                p.style = Paint.Style.STROKE
                p.strokeWidth = b * 0.0035f
                p.color = if (checked) Pal.accent else Pal.hint
                if (checked) {
                    p.style = Paint.Style.FILL
                    c.drawRoundRect(rf, s * 0.2f, s * 0.2f, p)
                    p.style = Paint.Style.STROKE
                    p.color = Pal.bg
                    p.strokeCap = Paint.Cap.ROUND
                    p.strokeJoin = Paint.Join.ROUND
                    path.reset()
                    path.moveTo(xl - s * 0.24f, cy)
                    path.lineTo(xl - s * 0.06f, cy + s * 0.2f)
                    path.lineTo(xl + s * 0.26f, cy - s * 0.2f)
                    c.drawPath(path, p)
                } else {
                    c.drawRoundRect(rf, s * 0.2f, s * 0.2f, p)
                }
            }
            ARROW -> {
                p.style = Paint.Style.STROKE
                p.strokeWidth = b * 0.004f
                p.color = Pal.hint
                p.strokeCap = Paint.Cap.ROUND
                p.strokeJoin = Paint.Join.ROUND
                path.reset()
                path.moveTo(xl + b * 0.01f, cy - b * 0.02f)
                path.lineTo(xl - b * 0.01f, cy)
                path.lineTo(xl + b * 0.01f, cy + b * 0.02f)
                c.drawPath(path, p)
            }
        }
        if (swatch != null) {
            p.style = Paint.Style.FILL
            for (k in swatch.indices) {
                p.color = swatch[k]
                c.drawCircle(xl + b * 0.085f + k * b * 0.045f, cy, b * 0.017f, p)
            }
        }
        p.typeface = Typeface.DEFAULT
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { down = true; invalidate() }
            MotionEvent.ACTION_UP -> {
                val inside = e.x >= 0f && e.x <= width && e.y >= 0f && e.y <= height
                down = false
                invalidate()
                if (inside) onTap()
            }
            MotionEvent.ACTION_CANCEL -> { down = false; invalidate() }
        }
        return true
    }
}

/** شريط تمرير مع عنوان وقيمة. onLive أثناء السحب، onDone عند رفع الإصبع. */
class SliderRow(
    ctx: Context,
    private val b: Float,
    private val title: String,
    private val lo: Int,
    private val hi: Int,
    var value: Int,
    private val suffix: String,
    private val onLive: (Int) -> Unit,
    private val onDone: (Int) -> Unit
) : View(ctx) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    fun rowH(): Int = (b * 0.17f).toInt()

    private fun x0() = b * 0.07f
    private fun x1() = width - b * 0.07f

    private fun update(x: Float, commit: Boolean = false) {
        val t = ((x - x0()) / max(1f, x1() - x0())).coerceIn(0f, 1f)
        val v = lo + (t * (hi - lo)).roundToInt()
        if (v != value) {
            value = v
            onLive(v)
        }
        if (commit) onDone(value)
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.style = Paint.Style.FILL
        p.color = Pal.divider
        c.drawRect(b * 0.03f, h - 1f, w - b * 0.03f, h, p)
        p.textSize = b * 0.04f
        p.color = Pal.text
        p.textAlign = Paint.Align.RIGHT
        c.drawText(title, w - b * 0.045f, h * 0.30f - (p.descent() + p.ascent()) / 2f, p)
        p.color = Pal.accent
        p.textAlign = Paint.Align.LEFT
        c.drawText("$value$suffix", b * 0.05f, h * 0.30f - (p.descent() + p.ascent()) / 2f, p)
        val ty = h * 0.70f
        val t = (value - lo).toFloat() / max(1, hi - lo)
        val kx = x0() + t * (x1() - x0())
        p.strokeCap = Paint.Cap.ROUND
        p.style = Paint.Style.STROKE
        p.strokeWidth = b * 0.009f
        p.color = Pal.divider
        c.drawLine(x0(), ty, x1(), ty, p)
        p.color = Pal.accent
        c.drawLine(x0(), ty, kx, ty, p)
        p.style = Paint.Style.FILL
        c.drawCircle(kx, ty, b * 0.027f, p)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                update(e.x)
            }
            MotionEvent.ACTION_MOVE -> update(e.x)
            MotionEvent.ACTION_UP -> {
                update(e.x, commit = true)
                onDone(value)
            }
        }
        return true
    }
}

/** مربع أداة في قائمة الإعدادات: أيقونة مرسومة وتحتها اسم من سطر أو سطرين. */
class ToolTile(
    ctx: Context,
    private val b: Float,
    private val id: String,
    private val lines: List<String>,
    private val labelSize: Float,
    private val onTap: () -> Unit
) : View(ctx) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private var down = false

    override fun onDraw(c: Canvas) {
        val u = b / 1080f
        val t = b * KeyboardTheme.TILE
        val cx = width / 2f
        rf.set(cx - t / 2f, 0f, cx + t / 2f, t)
        p.style = Paint.Style.FILL
        p.color = if (down) Pal.keyTop else Pal.tile
        c.drawRect(rf, p)
        ToolIcons.draw(c, id, cx, t / 2f, t / 165f, Pal.toolIcon, if (Pal.light) Pal.hint else Color9A, Pal.tile)
        p.textAlign = Paint.Align.CENTER
        p.textSize = labelSize
        p.color = Pal.label
        p.typeface = Typeface.DEFAULT
        for (k in lines.indices) {
            val yc = t + (40f + 47.5f * k) * u
            c.drawText(lines[k], cx, yc - (p.descent() + p.ascent()) / 2f, p)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { down = true; invalidate() }
            MotionEvent.ACTION_UP -> {
                val inside = e.x >= 0f && e.x <= width && e.y >= 0f && e.y <= height
                down = false
                invalidate()
                if (inside) onTap()
            }
            MotionEvent.ACTION_CANCEL -> { down = false; invalidate() }
        }
        return true
    }

    private companion object {
        const val Color9A = -6710887 // #999999
    }
}

/** لوحة لمس لتحريك المؤشر: الحركة الأفقية تنقل حرفًا، والعمودية تنقل سطرًا. */
class PadView(
    ctx: Context,
    private val b: Float,
    private val hintText: String,
    private val onStep: (Int, Int) -> Unit
) : View(ctx) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private var lx = 0f
    private var ly = 0f
    private var ax = 0f
    private var ay = 0f
    private var active = false

    override fun onDraw(c: Canvas) {
        rf.set(b * 0.02f, b * 0.012f, width - b * 0.02f, height - b * 0.012f)
        p.style = Paint.Style.FILL
        p.color = if (active) Pal.accentBg else Pal.panel
        c.drawRoundRect(rf, b * 0.04f, b * 0.04f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = b * 0.003f
        p.color = if (active) Pal.accent else Pal.divider
        c.drawRoundRect(rf, b * 0.04f, b * 0.04f, p)
        p.style = Paint.Style.FILL
        p.color = Pal.hint
        val gx = b * 0.075f
        var y = rf.top + gx
        while (y < rf.bottom - gx / 2f) {
            var x = rf.left + gx
            while (x < rf.right - gx / 2f) {
                c.drawCircle(x, y, b * 0.0025f, p)
                x += gx
            }
            y += gx
        }
        p.textAlign = Paint.Align.CENTER
        p.textSize = b * 0.036f
        p.color = Pal.text
        c.drawText(hintText, width / 2f, height / 2f - (p.descent() + p.ascent()) / 2f, p)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                lx = e.x; ly = e.y; ax = 0f; ay = 0f; active = true
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                ax += e.x - lx
                ay += e.y - ly
                lx = e.x
                ly = e.y
                val sx = b * 0.034f
                val sy = b * 0.07f
                var dx = 0
                var dy = 0
                while (abs(ax) >= sx) { if (ax > 0) { dx++; ax -= sx } else { dx--; ax += sx } }
                while (abs(ay) >= sy) { if (ay > 0) { dy++; ay -= sy } else { dy--; ay += sy } }
                if (dx != 0 || dy != 0) onStep(dx, dy)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { active = false; invalidate() }
        }
        return true
    }
}

/** مقبض سحب للوحة المتحركة. */
class GripView(
    ctx: Context,
    private val b: Float,
    private val onDrag: (Float) -> Unit,
    private val onUp: () -> Unit = {}
) : View(ctx) {

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()
    private var lastX = 0f

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        rf.set(w / 2f - b * 0.09f, h / 2f - b * 0.007f, w / 2f + b * 0.09f, h / 2f + b * 0.007f)
        p.style = Paint.Style.FILL
        p.color = Pal.accent
        c.drawRoundRect(rf, b * 0.007f, b * 0.007f, p)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                lastX = e.rawX
            }
            MotionEvent.ACTION_MOVE -> {
                onDrag(e.rawX - lastX)
                lastX = e.rawX
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> onUp()
        }
        return true
    }
}
