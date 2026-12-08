package com.example.mykeyboard

import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.TextViewCompat
import kotlin.math.max
import kotlin.math.min

// الشاشة الرئيسية: خطوات إعداد اللوحة مع حالة كل خطوة، حجم اللوحة بمعاينة حيّة، وتجربة الكتابة
class MainActivity : AppCompatActivity() {

    private class Step(
        val title: String,
        val desc: String,
        val action: String,
        val doneLabel: String,
        val cta: String,
        val optional: Boolean,
        val isDone: () -> Boolean,
        val act: () -> Unit
    ) {
        var badge: BadgeView? = null
        var chip: TextView? = null
    }

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    private val isTv = BuildConfig.IS_TV
    private val scMin = 70
    private val scMax = 130

    private var d = 1f
    private var uiOk = false
    private lateinit var prefs: SharedPreferences
    private val steps = ArrayList<Step>()
    private val blocks = ArrayList<View>()
    private lateinit var scroll: ScrollView
    private lateinit var ring: RingView
    private lateinit var icon: ImageView
    private lateinit var dot: View
    private lateinit var statusTv: TextView
    private lateinit var cta: TextView
    private var ctaAct: () -> Unit = {}
    private val designCards = ArrayList<Pair<Int, View>>()
    private val fontCards = ArrayList<Pair<Int, View>>()
    private var snipBox: LinearLayout? = null
    private var floatAnim: ObjectAnimator? = null
    private var saveScale: Runnable? = null
    private var updRender: ((Updater.State) -> Unit)? = null   // التلفاز فقط: يعرض حالة زر التحديث

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        TvLog.install(this)   // يسجّل آخر انهيار ليظهر في هذه الشاشة (جوال وتلفاز)
        d = resources.displayMetrics.density
        prefs = getSharedPreferences("kb", Context.MODE_PRIVATE)
        window.statusBarColor = Ui.BASE
        window.navigationBarColor = Ui.BASE
        makeSteps()
        val ui = try {
            buildUi()
        } catch (e: Throwable) {
            null
        }
        if (ui == null) {
            // شبكة أمان: لو فشل رسم الواجهة الجديدة تبقى الأزرار الأساسية تعمل
            setContentView(fallbackUi())
            return
        }
        uiOk = true
        setContentView(ui)
        refresh()
        playIntro()
    }

    override fun onResume() {
        super.onResume()
        if (!uiOk) return
        refresh()
        startFloat()
        safe { updRender?.let { Updater.attach(this, it) } }
    }

    override fun onPause() {
        Updater.detach()
        if (uiOk) {
            floatAnim?.cancel()
            icon.translationY = 0f
            saveScale?.run()
        }
        super.onPause()
    }

    // بعد العودة من شاشة الإعدادات أو نافذة اختيار الكيبورد
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (uiOk && hasFocus) refresh()
    }

    // ================= الخطوات وحالتها =================

    private fun makeSteps() {
        steps.clear()
        steps.add(Step(
            "فعّل لوحة المفاتيح",
            if (isTv) "الإعدادات ← النظام ← لوحة المفاتيح ← إدارة لوحات المفاتيح ← فعّل M92"
            else "أضف AxoraKeyM92 إلى لوحات الكتابة في جوالك",
            "تفعيل", "مفعّلة", "فعّل لوحة المفاتيح", false, { imeEnabled() }, { openEnable() }
        ))
        steps.add(Step(
            "اخترها كلوحة للكتابة",
            if (isTv) "الإعدادات ← النظام ← لوحة المفاتيح ← لوحة المفاتيح الحالية ← M92"
            else "اجعل M92 لوحة الكتابة الحالية",
            "اختيار", "محدّدة", "اختر M92 كلوحة للكتابة", false, { imeSelected() }, { openPicker() }
        ))
        if (!isTv) {
            steps.add(Step(
                "الظهور فوق التطبيقات", "اختياري · لنافذة الترجمة العائمة عند النسخ",
                "السماح", "مسموح", "فعّل نافذة الترجمة العائمة", true, { canOverlay() }, { openOverlay() }
            ))
            steps.add(Step(
                "الوصول إلى الصور", "اختياري · لإضافة لقطات الشاشة إلى الحافظة",
                "السماح", "مسموح", "اسمح بلقطات الشاشة", true, { photosOk() }, { askPhotos() }
            ))
        }
    }

    private fun imeEnabled(): Boolean = try {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.enabledInputMethodList.any { it.packageName == packageName }
    } catch (e: Throwable) {
        false
    }

    private fun imeSelected(): Boolean = try {
        val cur = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        cur != null && cur.startsWith("$packageName/")
    } catch (e: Throwable) {
        false
    }

    private fun canOverlay(): Boolean = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(this)

    private fun photoPerm(): String =
        if (Build.VERSION.SDK_INT >= 33) "android.permission.READ_MEDIA_IMAGES"
        else "android.permission.READ_EXTERNAL_STORAGE"

    private fun photosOk(): Boolean =
        checkSelfPermission(photoPerm()) == PackageManager.PERMISSION_GRANTED

    private fun toast(m: String) {
        Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
    }

    private fun openEnable() {
        try {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        } catch (e: Throwable) {
            toast(
                if (isTv) "افتح الإعدادات ← النظام ← لوحة المفاتيح ← إدارة لوحات المفاتيح وفعّل M92"
                else "افتح إعدادات الجوال ثم لوحة المفاتيح وفعّل AxoraKeyM92"
            )
        }
    }

    private fun openPicker() {
        if (!imeEnabled()) {
            toast("فعّل لوحة المفاتيح أولًا")
            openEnable()
            return
        }
        if (isTv) {
            // التلفاز: نافذة اختيار اللوحة قد لا تظهر، فنفتح صفحة «لوحة المفاتيح» التي فيها «لوحة المفاتيح الحالية»
            toast("اختر «لوحة المفاتيح الحالية» ثم M92")
            openEnable()
            return
        }
        try {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        } catch (e: Throwable) {
            toast("اختر M92 من أيقونة لوحة المفاتيح أسفل الشاشة")
        }
    }

    private fun openOverlay() {
        try {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } catch (e: Throwable) {
            openAppSettings()
        }
    }

    private fun askPhotos() {
        if (photosOk()) {
            toast("الصلاحية مفعّلة مسبقًا")
            return
        }
        val perm = photoPerm()
        val asked = prefs.getBoolean("photoAsked", false)
        // بعد الرفض النهائي لا يظهر طلب الصلاحية، فنفتح إعدادات التطبيق مباشرة
        if (!asked || shouldShowRequestPermissionRationale(perm)) {
            prefs.edit().putBoolean("photoAsked", true).apply()
            requestPermissions(arrayOf(perm), 7)
        } else {
            openAppSettings()
        }
    }

    private fun openAppSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (e: Throwable) {
            toast("افتح إعدادات الجوال ثم التطبيقات")
        }
    }

    // ================= أدوات رسم صغيرة =================

    private fun dp(v: Float): Int = (v * d + 0.5f).toInt()

    private fun dp(v: Int): Int = dp(v.toFloat())

    private fun dpf(v: Float): Float = v * d

    private fun medium(): Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    private fun lp(w: Int, h: Int, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(w, h)
        p.setMargins(l, t, r, b)
        return p
    }

    private fun gradPill(r: Float): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Ui.G1, Ui.G2))
        g.cornerRadius = dpf(r)
        return g
    }

    private fun ctaSolid(): Drawable {
        val g = gradPill(27f)
        g.setStroke(dp(1), Ui.white(70))
        return g
    }

    private fun ctaGlass(): Drawable = GlassDrawable(dpf(27f), d, 52, 22)

    // خلفية الصف: تتغير عند اللمس وعند التركيز بزر التحكم (للتلفاز)
    private fun pressBg(): Drawable {
        val sl = StateListDrawable()
        sl.addState(intArrayOf(android.R.attr.state_pressed), ColorDrawable(Ui.white(34)))
        sl.addState(intArrayOf(android.R.attr.state_focused), ColorDrawable(Ui.white(30)))
        sl.addState(intArrayOf(), ColorDrawable(Color.TRANSPARENT))
        return sl
    }

    // يقصّ العنصر على شكل مستطيل بزوايا مدوّرة (حتى لا يخرج تأثير الضغط عن حدود البطاقة)
    private fun View.roundClip(r: Float) {
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, r)
            }
        }
        clipToOutline = true
    }

    // تصغير خفيف عند الضغط
    private fun View.pressable(to: Float = 0.97f) {
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(to).scaleY(to).setDuration(90L).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(170L).start()
            }
            false
        }
    }

    private fun card(): LinearLayout {
        val c = LinearLayout(this)
        c.orientation = LinearLayout.VERTICAL
        c.background = GlassDrawable(dpf(22f), d)
        c.roundClip(dpf(22f))
        return c
    }

    private fun sectionLabel(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 13f
        v.typeface = medium()
        v.setTextColor(Ui.SUB)
        v.letterSpacing = 0.02f
        v.setPadding(dp(8), dp(24), dp(8), dp(9))
        blocks.add(v)
        return v
    }

    private fun smallText(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 12f
        v.setTextColor(Ui.SUB)
        return v
    }

    private fun hair(): View {
        val v = View(this)
        v.setBackgroundColor(Ui.white(20))
        return v
    }

    private fun pctText(v: Int): String = Ui.arNum(v) + "٪"

    // ================= بناء الواجهة =================

    private fun buildUi(): View {
        val root = FrameLayout(this)
        root.layoutDirection = View.LAYOUT_DIRECTION_LTR
        root.addView(AuroraView(this), FrameLayout.LayoutParams(MATCH, MATCH))

        scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(18), dp(8), dp(18), dp(32))
        val colW = min(resources.displayMetrics.widthPixels, dp(560))
        scroll.addView(col, FrameLayout.LayoutParams(colW, WRAP, Gravity.CENTER_HORIZONTAL))
        root.addView(scroll, FrameLayout.LayoutParams(MATCH, MATCH))

        // ---------- الجزء العلوي: الحلقة والأيقونة والعنوان ----------
        val hero = LinearLayout(this)
        hero.orientation = LinearLayout.VERTICAL
        hero.gravity = Gravity.CENTER_HORIZONTAL

        val ringBox = FrameLayout(this)
        ring = RingView(this)
        ringBox.addView(ring, FrameLayout.LayoutParams(dp(156), dp(156)))
        icon = ImageView(this)
        icon.setImageResource(R.drawable.app_icon)
        icon.scaleType = ImageView.ScaleType.FIT_CENTER
        ringBox.addView(icon, FrameLayout.LayoutParams(dp(98), dp(98), Gravity.CENTER))
        hero.addView(ringBox, lp(dp(156), dp(156), 0, dp(4), 0, 0))
        blocks.add(ringBox)

        val title = TextView(this)
        title.text = applicationInfo.loadLabel(packageManager).toString()
        title.textSize = 30f
        title.typeface = medium()
        title.setTextColor(Ui.TEXT)
        title.gravity = Gravity.CENTER
        title.includeFontPadding = false
        title.letterSpacing = 0.02f
        // تدرج أبيض مائل للأزرق على العنوان
        title.post {
            val w = title.width.toFloat()
            if (w > 0f) {
                title.paint.shader = LinearGradient(
                    0f, 0f, w, 0f, Color.WHITE, Color.rgb(150, 196, 255), Shader.TileMode.CLAMP
                )
                title.invalidate()
            }
        }
        hero.addView(title, lp(WRAP, WRAP, 0, dp(12), 0, 0))
        blocks.add(title)

        val chips = LinearLayout(this)
        chips.orientation = LinearLayout.HORIZONTAL
        chips.gravity = Gravity.CENTER
        for (t in listOf("ترجمة فورية", "ذكاء اصطناعي", "حافظة ذكية")) {
            val c = TextView(this)
            c.text = t
            c.textSize = 11.5f
            c.setTextColor(Ui.SUB)
            c.setPadding(dp(10), dp(4), dp(10), dp(5))
            c.background = GlassDrawable(dpf(20f), d, 26, 8)
            chips.addView(c, lp(WRAP, WRAP, dp(3), 0, dp(3), 0))
        }
        hero.addView(chips, lp(WRAP, WRAP, 0, dp(10), 0, 0))
        blocks.add(chips)

        val pill = LinearLayout(this)
        pill.orientation = LinearLayout.HORIZONTAL
        pill.gravity = Gravity.CENTER_VERTICAL
        pill.setPadding(dp(16), dp(7), dp(14), dp(7))
        pill.background = GlassDrawable(dpf(20f), d, 32, 10)
        statusTv = TextView(this)
        statusTv.textSize = 13.5f
        statusTv.setTextColor(Ui.TEXT)
        pill.addView(statusTv, lp(WRAP, WRAP))
        dot = View(this)
        val dotBg = GradientDrawable()
        dotBg.shape = GradientDrawable.OVAL
        dotBg.setColor(Ui.WARN)
        dot.background = dotBg
        pill.addView(dot, lp(dp(8), dp(8), dp(8), 0, 0, 0))
        hero.addView(pill, lp(WRAP, WRAP, 0, dp(14), 0, 0))
        blocks.add(pill)

        cta = TextView(this)
        cta.textSize = 16f
        cta.typeface = medium()
        cta.gravity = Gravity.CENTER
        cta.setTextColor(Color.WHITE)
        cta.isClickable = true
        cta.isFocusable = true
        cta.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            ctaAct()
        }
        cta.pressable()
        hero.addView(cta, lp(MATCH, dp(54), 0, dp(18), 0, 0))
        blocks.add(cta)
        col.addView(hero, lp(MATCH, WRAP))

        // ---------- خطوات الإعداد ----------
        val stepsCard = card()
        for (i in steps.indices) {
            if (i > 0) stepsCard.addView(hair(), lp(MATCH, 1, dp(16), 0, dp(16), 0))
            stepsCard.addView(stepRow(i, steps[i]), lp(MATCH, WRAP))
        }
        if (isTv) {
            col.addView(sectionLabel("الإعداد"), lp(MATCH, WRAP))
            col.addView(stepsCard, lp(MATCH, WRAP))
            blocks.add(stepsCard)
        } else {
            safe { folder(col, "الإعداد", "تفعيل لوحة M92 واختيارها") { c ->
                c.addView(sectionLabel("الإعداد"), lp(MATCH, WRAP))
                c.addView(stepsCard, lp(MATCH, WRAP))
            } }
        }

        // التلفاز: الحافظة والترجمة والذكاء الاصطناعي فقط، فلا تصاميم ولا خطوط ولا أدوات ولا اختصارات
        if (!isTv) safe { folder(col, "التصاميم", "ألوان وخلفيات وأشكال أزرار لوحة المفاتيح") { designsSection(it) } }


        // ---------- حجم اللوحة وشكل الحروف (مجلد واحد) ----------
        safe { folder(col, "حجم لوحة المفاتيح والحروف", "ارتفاع اللوحة وحجم الحرف وشكله") { col ->
        // ---------- حجم اللوحة ----------
        col.addView(sectionLabel("حجم لوحة المفاتيح"), lp(MATCH, WRAP))
        val sizeCard = card()
        sizeCard.setPadding(dp(16), dp(14), dp(16), dp(10))
        val cur = prefs.getInt("scale", 100).coerceIn(scMin, scMax)

        val pctView = TextView(this)
        pctView.text = pctText(cur)
        pctView.textSize = 15f
        pctView.typeface = medium()
        pctView.setTextColor(Color.WHITE)
        pctView.gravity = Gravity.CENTER
        pctView.setPadding(dp(14), dp(5), dp(14), dp(6))
        pctView.background = gradPill(16f)
        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(pctView, lp(WRAP, WRAP))
        val headHint = TextView(this)
        headHint.text = if (isTv) "حرّك بزرّي اليمين واليسار لتكبير اللوحة أو تصغيرها" else "اسحب لتكبير اللوحة أو تصغيرها"
        headHint.textSize = 13f
        headHint.setTextColor(Ui.SUB)
        head.addView(headHint, LinearLayout.LayoutParams(0, WRAP, 1f))
        sizeCard.addView(head, lp(MATCH, WRAP))

        val prev = KbPreview(this)
        prev.pct = cur
        sizeCard.addView(prev, lp(MATCH, dp(196), 0, dp(10), 0, 0))

        val seek = SeekBar(this)
        seek.progressDrawable = seekTrack()
        seek.thumb = seekThumb()
        seek.splitTrack = false
        seek.max = scMax - scMin
        seek.progress = cur - scMin
        seek.setPadding(dp(16), dp(8), dp(16), dp(8))
        val saver = Runnable { prefs.edit().putInt("scale", scMin + seek.progress).apply() }
        saveScale = saver
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val v = scMin + p
                pctView.text = pctText(v)
                prev.pct = v
                // حفظ مؤجل يغطي التحريك بأزرار التحكم أيضًا
                seek.removeCallbacks(saver)
                seek.postDelayed(saver, 350L)
            }

            override fun onStartTrackingTouch(s: SeekBar?) {}

            override fun onStopTrackingTouch(s: SeekBar?) {
                seek.removeCallbacks(saver)
                saver.run()
            }
        })
        sizeCard.addView(seek, lp(MATCH, WRAP, 0, dp(8), 0, 0))

        val lab = LinearLayout(this)
        lab.orientation = LinearLayout.HORIZONTAL
        lab.gravity = Gravity.CENTER_VERTICAL
        lab.addView(smallText("أصغر"), lp(WRAP, WRAP))
        val reset = smallText("إعادة الضبط  " + pctText(100))
        reset.setTextColor(Ui.CYAN)
        reset.gravity = Gravity.CENTER
        reset.setPadding(dp(8), dp(6), dp(8), dp(6))
        reset.isClickable = true
        reset.setOnClickListener { seek.progress = 100 - scMin }
        lab.addView(reset, LinearLayout.LayoutParams(0, WRAP, 1f))
        lab.addView(smallText("أكبر"), lp(WRAP, WRAP))
        sizeCard.addView(lab, lp(MATCH, WRAP, dp(4), 0, dp(4), 0))
        col.addView(sizeCard, lp(MATCH, WRAP))
        blocks.add(sizeCard)
            col.addView(subLabel("حجم الحرف"), lp(MATCH, WRAP))
            val gCard = card()
            addRows(gCard, listOf(sliderRow("حجم الحرف", "fontScale", 70, 140, 100, "٪")))
            col.addView(gCard, lp(MATCH, WRAP))
            blocks.add(gCard)
            if (!isTv) fontsSection(col)
        } }


        if (!isTv) {
            safe { folder(col, "الأدوات والإعدادات", "شريط الأدوات والاختصارات السريعة وخيارات الكتابة") { toolsSection(it) } }

            safe { folder(col, "اختصاراتي النصية", "اكتب اختصارًا فيتحوّل إلى نص كامل") { snipsSection(it) } }

            // التغيير 28: الكلمات المتعلمة في مجلد مع إمكانية عرضها وتعديلها
            safe { folder(col, "الكلمات المتعلَّمة", "الكلمات التي تعلّمتها اللوحة من كتابتك — اضغط لتعديل أو حذف") { learnedSection(it) } }

        }

        // التلفاز: زر «تحديث التطبيق» (بحث وتنزيل وتثبيت بضغطة واحدة)

        // آخر الأعطال المسجّلة (إن وُجدت) لتُصوَّر وتُرسَل للمطوّر بدل تخمين السبب — جوال وتلفاز
        safe { crashSection(col) }

        // «تحديث التطبيق» في آخر الواجهة
        safe { updateSection(col) }

        val credit = TextView(this)
        val ksa = android.text.SpannableString("صُمِّم في KSA")
        ksa.setSpan(android.text.style.ForegroundColorSpan(Color.rgb(61, 220, 151)),
            ksa.length - 3, ksa.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        ksa.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
            ksa.length - 3, ksa.length, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        credit.text = ksa
        credit.textSize = 14f
        credit.typeface = medium()
        credit.setTextColor(Ui.SUB)
        credit.gravity = Gravity.CENTER
        col.addView(credit, lp(MATCH, WRAP, 0, dp(28), 0, 0))
        blocks.add(credit)

        val designer = TextView(this)
        designer.text = "المصمم: Majid Al - Zahrani"
        designer.textSize = 13f
        designer.setTextColor(Ui.SUB)
        designer.gravity = Gravity.CENTER
        col.addView(designer, lp(MATCH, WRAP, 0, dp(4), 0, 0))
        blocks.add(designer)

        val foot = TextView(this)
        foot.text = applicationInfo.loadLabel(packageManager).toString() + " · الإصدار " + BuildConfig.VERSION_NAME
        foot.textSize = 12f
        foot.setTextColor(Ui.DIM)
        foot.gravity = Gravity.CENTER
        col.addView(foot, lp(MATCH, WRAP, 0, dp(14), 0, dp(10)))
        blocks.add(foot)

        return root
    }

    private fun stepRow(i: Int, s: Step): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(14), dp(13), dp(14), dp(13))
        row.background = pressBg()
        row.isClickable = true
        row.isFocusable = true
        row.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            s.act()
        }
        // الترتيب من اليسار إلى اليمين: زر الإجراء، ثم النص، ثم رقم الخطوة (واجهة عربية)
        val chip = TextView(this)
        chip.textSize = 13f
        chip.typeface = medium()
        chip.gravity = Gravity.CENTER
        chip.setPadding(dp(14), dp(7), dp(14), dp(8))
        row.addView(chip, lp(WRAP, WRAP))

        val tx = LinearLayout(this)
        tx.orientation = LinearLayout.VERTICAL
        tx.setPadding(dp(12), 0, dp(12), 0)
        val t1 = TextView(this)
        t1.text = s.title
        t1.textSize = 16f
        t1.typeface = medium()
        t1.setTextColor(Ui.TEXT)
        tx.addView(t1, lp(MATCH, WRAP))
        val t2 = TextView(this)
        t2.text = s.desc
        t2.textSize = 12.5f
        t2.setTextColor(Ui.SUB)
        tx.addView(t2, lp(MATCH, WRAP, 0, dp(2), 0, 0))
        row.addView(tx, LinearLayout.LayoutParams(0, WRAP, 1f))

        val badge = BadgeView(this, Ui.arNum(i + 1))
        row.addView(badge, lp(dp(42), dp(42)))
        s.badge = badge
        s.chip = chip
        return row
    }

    // مسار شريط الحجم: خلفية شفافة وتعبئة متدرجة بنهايات مدوّرة
    private fun seekTrack(): Drawable {
        val h = dp(6)
        val bg = GradientDrawable()
        bg.setColor(Ui.white(40))
        bg.cornerRadius = h / 2f
        val fg = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Ui.G1, Ui.CYAN))
        fg.cornerRadius = h / 2f
        val clip = ClipDrawable(fg, Gravity.LEFT, ClipDrawable.HORIZONTAL)
        val layers = LayerDrawable(arrayOf<Drawable>(bg, clip))
        layers.setId(0, android.R.id.background)
        layers.setId(1, android.R.id.progress)
        layers.setLayerHeight(0, h)
        layers.setLayerGravity(0, Gravity.CENTER_VERTICAL)
        layers.setLayerHeight(1, h)
        layers.setLayerGravity(1, Gravity.CENTER_VERTICAL)
        return layers
    }

    private fun seekThumb(): Drawable {
        val t = GradientDrawable()
        t.shape = GradientDrawable.OVAL
        t.setColor(Color.WHITE)
        t.setSize(dp(26), dp(26))
        t.setStroke(dp(3), Ui.alpha(Ui.BLUE, 120))
        return t
    }

    // ================= التحديث والحركة =================

    private fun refresh() {
        if (!uiOk || steps.isEmpty()) return
        val total = steps.size
        var n = 0
        for (s in steps) {
            val ok = s.isDone()
            if (ok) n++
            s.badge?.done = ok
            val c = s.chip ?: continue
            if (ok) {
                c.text = "✓  " + s.doneLabel
                c.setTextColor(Ui.GOOD)
                val g = GradientDrawable()
                g.cornerRadius = dpf(16f)
                g.setColor(Ui.alpha(Ui.GOOD, 30))
                g.setStroke(dp(1), Ui.alpha(Ui.GOOD, 80))
                c.background = g
            } else {
                c.text = s.action
                c.setTextColor(Color.WHITE)
                c.background = gradPill(16f)
            }
        }
        ring.show(n.toFloat() / total)
        refreshDesigns()
        refreshFonts()

        val baseDone = steps.filter { !it.optional }.all { it.isDone() }
        val tone: Int
        val msg: String
        if (n == total) {
            msg = ""
            tone = Ui.GOOD
        } else if (baseDone) {
            msg = "جاهزة للاستخدام · " + Ui.arNum(n) + " من " + Ui.arNum(total)
            tone = Ui.GOOD
        } else {
            msg = "الإعداد " + Ui.arNum(n) + " من " + Ui.arNum(total)
            tone = Ui.WARN
        }
        statusTv.text = msg
        (statusTv.parent as? View)?.visibility = if (msg.isEmpty()) View.GONE else View.VISIBLE
        (dot.background as GradientDrawable).setColor(tone)

        // الزر الكبير يقود إلى الخطوة التالية، وبعد اكتمال كل شيء يقود إلى تجربة الكتابة
        val next = steps.firstOrNull { !it.optional && !it.isDone() } ?: steps.firstOrNull { !it.isDone() }
        if (next == null) {
            cta.visibility = View.GONE
            ctaAct = {}
        } else {
            cta.visibility = View.VISIBLE
            cta.text = next.cta
            cta.background = if (next.optional) ctaGlass() else ctaSolid()
            ctaAct = next.act
        }
    }


    private fun learnedSection(col: LinearLayout) {
        col.addView(sectionLabel("الكلمات المتعلَّمة"), lp(MATCH, WRAP))
        val hint = smallText("اضغط على كلمة لتعديلها أو حذفها")
        hint.setPadding(dp(8), 0, dp(8), dp(8))
        col.addView(hint, lp(MATCH, WRAP))
        val card = card()
        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        card.addView(list, lp(MATCH, WRAP))
        col.addView(card, lp(MATCH, WRAP))
        blocks.add(card)
        fun load(): LinkedHashMap<String, Int> {
            val m = LinkedHashMap<String, Int>()
            for (e in (prefs.getString("words", "") ?: "").split("\u001E")) {
                val p = e.split("\u001F")
                if (p.size == 2 && p[0].isNotEmpty()) m[p[0]] = p[1].toIntOrNull() ?: 1
            }
            return m
        }
        fun store(m: Map<String, Int>) {
            save { e -> e.putString("words", m.entries.joinToString("\u001E") { it.key + "\u001F" + it.value }) }
        }
        lateinit var render: () -> Unit
        fun editWord(w: String) {
            val input = EditText(this)
            input.setText(w)
            input.setSelection(w.length)
            AlertDialog.Builder(this)
                .setTitle("تعديل الكلمة")
                .setView(input)
                .setPositiveButton("حفظ") { _, _ ->
                    val nw = input.text.toString().trim()
                    val m = load()
                    val n = m.remove(w) ?: 1
                    if (nw.isNotEmpty()) m[nw] = (m[nw] ?: 0) + n
                    store(m)
                    render()
                }
                .setNeutralButton("حذف") { _, _ ->
                    val m = load()
                    m.remove(w)
                    store(m)
                    render()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }
        render = {
            list.removeAllViews()
            val m = load()
            if (m.isEmpty()) {
                val t = smallText("لا توجد كلمات متعلَّمة بعد")
                t.setPadding(dp(16), dp(14), dp(16), dp(14))
                list.addView(t, lp(MATCH, WRAP))
            } else {
                var n = 0
                for ((w, c) in m.entries.sortedByDescending { it.value }.take(300)) {
                    if (n++ > 0) list.addView(hair(), lp(MATCH, 1, dp(16), 0, dp(16), 0))
                    val row = LinearLayout(this)
                    row.orientation = LinearLayout.HORIZONTAL
                    row.gravity = Gravity.CENTER_VERTICAL
                    row.setPadding(dp(16), dp(11), dp(16), dp(11))
                    row.background = pressBg()
                    row.isClickable = true
                    row.setOnClickListener { editWord(w) }
                    val t = TextView(this)
                    t.text = w
                    t.textSize = 15f
                    t.setTextColor(Ui.TEXT)
                    row.addView(t, LinearLayout.LayoutParams(0, WRAP, 1f))
                    val k = TextView(this)
                    k.text = Ui.arNum(c)
                    k.textSize = 12.5f
                    k.setTextColor(Ui.SUB)
                    row.addView(k, lp(WRAP, WRAP))
                    list.addView(row, lp(MATCH, WRAP))
                }
            }
        }
        render()
        val clear = TextView(this)
        clear.text = "مسح كل الكلمات المتعلَّمة"
        clear.textSize = 15f
        clear.typeface = medium()
        clear.gravity = Gravity.CENTER
        clear.setTextColor(Ui.WARN)
        clear.setPadding(dp(16), dp(14), dp(16), dp(14))
        clear.setOnClickListener { confirmClear() }
        col.addView(clear, lp(MATCH, WRAP))
    }

    private fun confirmClear() {
        AlertDialog.Builder(this)
            .setTitle("مسح الكلمات المتعلَّمة؟")
            .setMessage("ستُحذف الكلمات والاقتراحات التي تعلّمتها اللوحة من كتابتك.")
            .setPositiveButton("مسح") { _, _ ->
                prefs.edit().remove("words").remove("bigrams").apply()
                toast("تم المسح")
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    // طفو بطيء للأيقونة داخل الحلقة
    private fun startFloat() {
        floatAnim?.cancel()
        val a = ObjectAnimator.ofFloat(icon, View.TRANSLATION_Y, -dpf(3f), dpf(3f))
        a.duration = 2800L
        a.repeatCount = ObjectAnimator.INFINITE
        a.repeatMode = ObjectAnimator.REVERSE
        a.interpolator = AccelerateDecelerateInterpolator()
        a.start()
        floatAnim = a
    }

    // دخول متتابع للعناصر عند فتح الشاشة
    private fun playIntro() {
        for (i in blocks.indices) {
            val v = blocks[i]
            v.alpha = 0f
            v.translationY = dpf(28f)
            v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(min(70L * i, 640L))
                .setDuration(560L)
                .setInterpolator(DecelerateInterpolator(1.8f))
                .start()
        }
    }

    // ================= الأقسام الجديدة: التصاميم، الخطوط، الأدوات والإعدادات، الاختصارات =================

    private inline fun safe(block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
        }
    }

    // يحفظ إعدادًا ويوقظ لوحة المفاتيح لتعيد الرسم فورًا إن كانت ظاهرة
    private fun save(block: (SharedPreferences.Editor) -> Unit) {
        val e = prefs.edit()
        block(e)
        e.putLong("appTick", System.currentTimeMillis())
        e.apply()
    }

    private fun half(): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(0, WRAP, 1f)
        p.setMargins(dp(4), 0, dp(4), 0)
        return p
    }

    private fun subLabel(t: String): TextView {
        val v = TextView(this)
        v.text = t
        v.textSize = 13f
        v.typeface = medium()
        v.setTextColor(Ui.CYAN)
        v.setPadding(dp(8), dp(12), dp(8), dp(7))
        blocks.add(v)
        return v
    }

    // ---------- التصاميم ----------

    // مجلد قابل للطي: عنوان واحد يفتح محتوى القسم ويغلقه ليبقى ترتيب الشاشة نظيفًا
    private fun folder(col: LinearLayout, title: String, sub: String, build: (LinearLayout) -> Unit) {
        val c = card()
        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        head.setPadding(dp(16), dp(14), dp(16), dp(14))
        head.background = pressBg()
        head.isClickable = true
        head.isFocusable = true
        val tx = LinearLayout(this)
        tx.orientation = LinearLayout.VERTICAL
        val t1 = TextView(this)
        t1.text = title
        t1.textSize = 16f
        t1.typeface = medium()
        t1.setTextColor(Ui.TEXT)
        tx.addView(t1, lp(MATCH, WRAP))
        val t2 = TextView(this)
        t2.text = sub
        t2.textSize = 12.5f
        t2.setTextColor(Ui.SUB)
        tx.addView(t2, lp(MATCH, WRAP, 0, dp(2), 0, 0))
        head.addView(tx, LinearLayout.LayoutParams(0, WRAP, 1f))
        val arrow = TextView(this)
        arrow.text = "⌄"
        arrow.textSize = 22f
        arrow.setTextColor(Ui.CYAN)
        head.addView(arrow, lp(WRAP, WRAP, dp(10), 0, 0, 0))
        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(10), 0, dp(10), dp(8))
        build(body)
        if (body.childCount > 0) body.getChildAt(0).visibility = View.GONE
        body.visibility = View.GONE
        head.setOnClickListener {
            val open = body.visibility != View.VISIBLE
            body.visibility = if (open) View.VISIBLE else View.GONE
            arrow.text = if (open) "⌃" else "⌄"
            if (open) body.post { fixScroll(body) }
        }
        c.addView(head, lp(MATCH, WRAP))
        c.addView(body, lp(MATCH, WRAP))
        col.addView(c, lp(MATCH, WRAP))
        blocks.add(c)
    }

    // الصفوف الأفقية تبدأ من اليمين (ترتيب القراءة العربي) بعد فتح المجلد
    private fun fixScroll(v: View) {
        if (v is HorizontalScrollView) {
            val ch = v.getChildAt(0)
            if (ch != null) v.scrollTo(max(0, ch.width - v.width), 0)
        } else if (v is ViewGroup) {
            for (i in 0 until v.childCount) fixScroll(v.getChildAt(i))
        }
    }

    private fun designsSection(col: LinearLayout) {
        col.addView(sectionLabel("تصاميم لوحة المفاتيح"), lp(MATCH, WRAP))
        val hint = smallText("اضغط على أي تصميم ليُطبَّق فورًا، ثم جرّب الكتابة في الخانة بالأسفل")
        hint.setPadding(dp(8), 0, dp(8), dp(4))
        col.addView(hint, lp(MATCH, WRAP))
        blocks.add(hint)
        designCards.clear()
        for (g in Designs.groups.indices) {
            if (g in Designs.hiddenGroups) continue
            col.addView(subLabel(Designs.groups[g]), lp(MATCH, WRAP))
            val hs = HorizontalScrollView(this)
            hs.isHorizontalScrollBarEnabled = false
            hs.overScrollMode = View.OVER_SCROLL_NEVER
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.setPadding(dp(2), dp(2), dp(2), dp(4))
            val ds = Designs.all.filter { it.group == g }.reversed()
            for (dsg in ds) row.addView(designCard(dsg), lp(dp(160), WRAP, dp(5), 0, dp(5), 0))
            hs.addView(row, FrameLayout.LayoutParams(WRAP, WRAP))
            // الترتيب العربي: يبدأ من اليمين
            hs.post { hs.scrollTo(max(0, row.width - hs.width), 0) }
            col.addView(hs, lp(MATCH, WRAP))
            blocks.add(hs)
        }
        refreshDesigns()
    }

    private fun designCard(dsg: Design): View {
        val idx = Designs.themeIndex(dsg)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(6), dp(6), dp(6), dp(9))
        box.isClickable = true
        box.isFocusable = true
        box.pressable(0.96f)
        box.addView(DesignPreview(this, dsg), lp(MATCH, dp(110)))
        val name = TextView(this)
        name.text = dsg.theme.name
        name.textSize = 13.5f
        name.typeface = medium()
        name.gravity = Gravity.CENTER
        name.setTextColor(Ui.TEXT)
        box.addView(name, lp(MATCH, WRAP, 0, dp(8), 0, 0))
        box.setOnClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            Designs.apply(prefs, dsg, true)
            refreshDesigns()
        }
        designCards.add(idx to box)
        return box
    }

    private fun refreshDesigns() {
        if (designCards.isEmpty()) return
        val cur = prefs.getInt("theme", 0)
        for ((idx, v) in designCards) {
            if (idx == cur) {
                val g = GradientDrawable()
                g.cornerRadius = dpf(20f)
                g.setColor(Ui.white(30))
                g.setStroke(dp(2), Ui.CYAN)
                v.background = g
            } else {
                v.background = GlassDrawable(dpf(20f), d, 30, 10)
            }
        }
    }

    // ---------- الخطوط (بطاقات بيضاء، كل خط يكتب اسم AxoraKeyM92) ----------

    private fun fontsSection(col: LinearLayout) {
        col.addView(sectionLabel("الخطوط"), lp(MATCH, WRAP))
        val hint = smallText("اضغط على الخط ليُطبَّق على أزرار لوحة المفاتيح")
        hint.setPadding(dp(8), 0, dp(8), dp(8))
        col.addView(hint, lp(MATCH, WRAP))
        blocks.add(hint)
        fontCards.clear()
        val avail = Fonts.available(this)
        var k = 0
        while (k < avail.size) {
            val a = avail[k]
            val b = if (k + 1 < avail.size) avail[k + 1] else -1
            val r = LinearLayout(this)
            r.orientation = LinearLayout.HORIZONTAL
            // الأول على اليمين (ترتيب القراءة العربي)
            if (b >= 0) r.addView(fontCard(b), half()) else r.addView(View(this), half())
            r.addView(fontCard(a), half())
            col.addView(r, lp(MATCH, WRAP, 0, 0, 0, dp(8)))
            blocks.add(r)
            k += 2
        }
        refreshFonts()
    }

    private fun fontCard(i: Int): View {
        val card = FrameLayout(this)
        card.isClickable = true
        card.isFocusable = true
        card.pressable(0.97f)
        val inner = LinearLayout(this)
        inner.orientation = LinearLayout.VERTICAL
        inner.gravity = Gravity.CENTER
        inner.setPadding(dp(10), dp(16), dp(10), dp(12))
        val face = Fonts.face(this, i)
        val big = TextView(this)
        big.text = if (isTv) "AxoraKeyTVM92" else "AxoraKeyM92"
        big.typeface = face
        big.textSize = 19f
        big.setTextColor(Color.rgb(20, 22, 26))
        big.gravity = Gravity.CENTER
        big.maxLines = 1
        TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(big, 11, 20, 1, TypedValue.COMPLEX_UNIT_SP)
        inner.addView(big, lp(MATCH, WRAP))
        val sub = TextView(this)
        sub.text = Fonts.list[i].first
        sub.typeface = face
        sub.textSize = 13f
        sub.setTextColor(Color.rgb(98, 104, 116))
        sub.gravity = Gravity.CENTER
        sub.maxLines = 1
        inner.addView(sub, lp(MATCH, WRAP, 0, dp(5), 0, 0))
        card.addView(inner, FrameLayout.LayoutParams(MATCH, WRAP))
        val tick = TextView(this)
        tick.text = "✓"
        tick.textSize = 11f
        tick.typeface = medium()
        tick.setTextColor(Color.WHITE)
        tick.gravity = Gravity.CENTER
        val tb = GradientDrawable()
        tb.shape = GradientDrawable.OVAL
        tb.setColor(Ui.G1)
        tick.background = tb
        val tlp = FrameLayout.LayoutParams(dp(20), dp(20), Gravity.TOP or Gravity.RIGHT)
        tlp.setMargins(0, dp(6), dp(6), 0)
        card.addView(tick, tlp)
        card.tag = tick
        card.setOnClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            save { e -> e.putInt("font", i) }
            refreshFonts()
        }
        fontCards.add(i to card)
        return card
    }

    private fun refreshFonts() {
        if (fontCards.isEmpty()) return
        val cur = prefs.getInt("font", 0)
        for ((i, v) in fontCards) {
            val sel = i == cur
            val g = GradientDrawable()
            g.cornerRadius = dpf(16f)
            g.setColor(Color.WHITE)
            if (sel) g.setStroke(dp(3), Ui.BLUE) else g.setStroke(dp(1), Color.rgb(222, 226, 233))
            v.background = g
            val t = v.tag
            if (t is View) t.visibility = if (sel) View.VISIBLE else View.GONE
        }
    }

    // ---------- الأدوات والإعدادات ----------

    private fun switchRow(title: String, sub: String?, on: Boolean, change: (Boolean) -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(16), dp(12), dp(16), dp(12))
        row.background = pressBg()
        row.isClickable = true
        row.isFocusable = true
        val tg = ToggleView(this)
        tg.show(on, false)
        row.addView(tg, lp(WRAP, WRAP))
        val tx = LinearLayout(this)
        tx.orientation = LinearLayout.VERTICAL
        tx.setPadding(dp(14), 0, 0, 0)
        val t1 = TextView(this)
        t1.text = title
        t1.textSize = 15f
        t1.typeface = medium()
        t1.setTextColor(Ui.TEXT)
        tx.addView(t1, lp(MATCH, WRAP))
        if (sub != null) {
            val t2 = TextView(this)
            t2.text = sub
            t2.textSize = 12f
            t2.setTextColor(Ui.SUB)
            tx.addView(t2, lp(MATCH, WRAP, 0, dp(2), 0, 0))
        }
        row.addView(tx, LinearLayout.LayoutParams(0, WRAP, 1f))
        row.setOnClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            val nv = !tg.checked
            tg.show(nv, true)
            change(nv)
        }
        return row
    }

    private fun prefSwitch(title: String, sub: String?, key: String, def: Boolean): View =
        switchRow(title, sub, prefs.getBoolean(key, def)) { v -> save { e -> e.putBoolean(key, v) } }

    private fun sliderRow(title: String, key: String, lo: Int, hi: Int, def: Int, suffix: String): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(16), dp(12), dp(16), dp(6))
        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL
        val value = TextView(this)
        value.textSize = 13f
        value.typeface = medium()
        value.setTextColor(Color.WHITE)
        value.setPadding(dp(10), dp(3), dp(10), dp(4))
        value.background = gradPill(12f)
        head.addView(value, lp(WRAP, WRAP))
        val t = TextView(this)
        t.text = title
        t.textSize = 15f
        t.typeface = medium()
        t.setTextColor(Ui.TEXT)
        t.setPadding(dp(12), 0, 0, 0)
        head.addView(t, LinearLayout.LayoutParams(0, WRAP, 1f))
        box.addView(head, lp(MATCH, WRAP))
        val cur = prefs.getInt(key, def).coerceIn(lo, hi)
        value.text = Ui.arNum(cur) + suffix
        val seek = SeekBar(this)
        seek.progressDrawable = seekTrack()
        seek.thumb = seekThumb()
        seek.splitTrack = false
        seek.max = hi - lo
        seek.progress = cur - lo
        seek.setPadding(dp(14), dp(8), dp(14), dp(8))
        val saver = Runnable { save { e -> e.putInt(key, lo + seek.progress) } }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                value.text = Ui.arNum(lo + p) + suffix
                seek.removeCallbacks(saver)
                seek.postDelayed(saver, 300L)
            }

            override fun onStartTrackingTouch(s: SeekBar?) {}

            override fun onStopTrackingTouch(s: SeekBar?) {
                seek.removeCallbacks(saver)
                saver.run()
            }
        })
        box.addView(seek, lp(MATCH, WRAP, 0, dp(4), 0, 0))
        return box
    }

    private fun addRows(card: LinearLayout, rows: List<View>) {
        for ((n, v) in rows.withIndex()) {
            if (n > 0) card.addView(hair(), lp(MATCH, 1, dp(16), 0, dp(16), 0))
            card.addView(v, lp(MATCH, WRAP))
        }
    }

    private fun toolsSection(col: LinearLayout) {
        col.addView(sectionLabel("أدوات وإعدادات لوحة المفاتيح"), lp(MATCH, WRAP))
        val hint = smallText("كل تغيير يظهر في لوحة المفاتيح مباشرة")
        hint.setPadding(dp(8), 0, dp(8), dp(2))
        col.addView(hint, lp(MATCH, WRAP))
        blocks.add(hint)

        // أدوات الشريط العلوي: اختر ما يظهر
        col.addView(subLabel("أدوات الشريط العلوي"), lp(MATCH, WRAP))
        val hidden0 = (prefs.getString("toolHidden", "") ?: "").split(",").filter { it.isNotEmpty() }.toSet()
        val toolCard = card()
        val tools = ArrayList<View>()
        val items = listOf("calc" to "الحاسبة", "gif" to "صور GIF", "emoji" to "الرموز التعبيرية",
            "trans" to "الترجمة", "clip" to "الحافظة", "ai" to "الذكاء الاصطناعي")
        for ((k, name) in items) {
            if (isTv && (k == "gif" || k == "ai")) continue
            tools.add(switchRow(name, null, k !in hidden0) { on ->
                // نقرأ القائمة الحالية عند كل تبديل حتى لا نمسح ما غيّرته إعدادات اللوحة نفسها
                val now = (prefs.getString("toolHidden", "") ?: "").split(",").filter { it.isNotEmpty() }.toMutableSet()
                if (on) now.remove(k) else now.add(k)
                save { e -> e.putString("toolHidden", now.joinToString(",")) }
            })
        }
        tools.add(prefSwitch("إظهار شريط الأدوات", "عند الإيقاف يبقى شريط صغير بالترس واللغة فقط", "toolbarOn", true))
        addRows(toolCard, tools)
        col.addView(toolCard, lp(MATCH, WRAP))
        blocks.add(toolCard)

        // الكتابة والاقتراحات
        col.addView(subLabel("الكتابة والاقتراحات"), lp(MATCH, WRAP))
        val writeCard = card()
        val write = ArrayList<View>()
        if (isTv) write.add(prefSwitch("الكلمات المرشّحة وتكملة الكلمة", null, "sugOn", true))
        if (isTv) write.add(prefSwitch("ترشيح الرموز التعبيرية", null, "emojiSugOn", true))
        if (isTv) write.add(prefSwitch("تعلّم كلماتي", "يحفظ ما تكتبه لاقتراحه لاحقًا، ولا يحفظ كلمات المرور", "learnOn", true))
        write.add(prefSwitch("الوضع الخفي", "لا يحفظ الكلمات ولا المنسوخات أثناء تفعيله", "incognito", false))
        if (!isTv) {
            if (isTv) write.add(prefSwitch("الكتابة بالتمرير", "مرّر إصبعك على الحروف دون رفعه", "swipeOn", false))
            if (isTv) write.add(prefSwitch("أثر الإصبع عند التمرير", null, "trailOn", true))
            write.add(prefSwitch("فتح الترجمة عند نسخ نص", "يظهر زر «ترجمة» عند نسخ أي نص", "autoTr", false))
        }
        addRows(writeCard, write)
        col.addView(writeCard, lp(MATCH, WRAP))
        blocks.add(writeCard)

        // الصوت والمظهر
        col.addView(subLabel("الصوت والمظهر"), lp(MATCH, WRAP))
        val lookCard = card()
        val look = ArrayList<View>()
        look.add(prefSwitch("صوت الضغط", "يتبع إعداد أصوات اللمس في الهاتف", "sound", false))
        look.add(prefSwitch("الاهتزاز عند الضغط", null, "vib", true))
        look.add(prefSwitch("توهّج الزر عند الضغط (أبيض)", null, "glow", true))
        look.add(prefSwitch("حواف مضيئة للأزرار", null, "edgeGlow", false))
        look.add(sliderRow("إضاءة اللوحة", "light", 50, 160, 100, "٪"))
        look.add(sliderRow("هامش سفلي", "bottomPad", 0, 40, 0, " dp"))
        if (isTv) look.add(sliderRow("مستوى صوت الضغط", "soundVol", 5, 100, 60, "٪"))
        addRows(lookCard, look)
        col.addView(lookCard, lp(MATCH, WRAP))
        blocks.add(lookCard)

        // الأرقام داخل مجلد
        folder(col, "الأرقام", "صف الأرقام العلوي ولوحة الأرقام") { c ->
            val nc = card()
            addRows(nc, arrayListOf<View>(
                prefSwitch("صف الأرقام في الإنجليزية", null, "numRow", false),
                prefSwitch("صف الأرقام في العربية", null, "numRowAr", false),
                prefSwitch("أرقام عربية (١٢٣) في لوحة الأرقام", null, "numAr", false)))
            c.addView(nc, lp(MATCH, WRAP))
            blocks.add(nc)
        }

        // ذكاء اللوحة
        col.addView(subLabel("ذكاء اللوحة"), lp(MATCH, WRAP))
        val smartCard = card()
        val smart = ArrayList<View>()
        smart.add(prefSwitch("تذكّر لغة كل تطبيق", "تفتح اللوحة بآخر لغة استعملتها في ذلك التطبيق", "appLang", true))
        smart.add(prefSwitch("الإنجليزية تلقائيًا للبريد وكلمة المرور", "تنتقل اللوحة إلى الإنجليزية في هذه الحقول", "smartField", true))
        smart.add(prefSwitch("الاختصارات النصية", "اكتب الاختصار ثم مسافة ليتحوّل إلى النص الكامل", "snipOn", true))
        addRows(smartCard, smart)
        col.addView(smartCard, lp(MATCH, WRAP))
        blocks.add(smartCard)
    }

    // ---------- الاختصارات النصية ----------

    private fun fieldEdit(hint: String, multi: Boolean): EditText {
        val e = EditText(this)
        e.hint = hint
        e.setHintTextColor(Ui.DIM)
        e.setTextColor(Ui.TEXT)
        e.textSize = 15f
        if (multi) {
            e.minLines = 2
            e.maxLines = 5
            e.gravity = Gravity.TOP or Gravity.START
            e.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        } else {
            e.setSingleLine(true)
            e.inputType = InputType.TYPE_CLASS_TEXT
        }
        e.setPadding(dp(14), dp(10), dp(14), dp(10))
        val bg = GradientDrawable()
        bg.cornerRadius = dpf(14f)
        bg.setColor(Color.argb(96, 0, 0, 0))
        bg.setStroke(dp(1), Ui.white(42))
        e.background = bg
        return e
    }

    private fun snipsSection(col: LinearLayout) {
        col.addView(sectionLabel("اختصاراتي النصية"), lp(MATCH, WRAP))
        val hint = smallText("اكتب الاختصار في أي مكان ثم مسافة فيتحوّل إلى النص الكامل. يمكنك استعمال {date} للتاريخ و{time} للوقت")
        hint.setPadding(dp(8), 0, dp(8), dp(8))
        col.addView(hint, lp(MATCH, WRAP))
        blocks.add(hint)

        val tc = card()
        tc.setPadding(dp(14), dp(10), dp(14), dp(14))
        val list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        snipBox = list
        tc.addView(list, lp(MATCH, WRAP))
        renderSnips()

        val abbr = fieldEdit("الاختصار، مثل: ايميلي", false)
        val body = fieldEdit("النص الكامل", true)
        tc.addView(abbr, lp(MATCH, WRAP, 0, dp(10), 0, 0))
        tc.addView(body, lp(MATCH, WRAP, 0, dp(8), 0, 0))
        val add = TextView(this)
        add.text = "إضافة الاختصار"
        add.textSize = 15f
        add.typeface = medium()
        add.gravity = Gravity.CENTER
        add.setTextColor(Color.WHITE)
        add.background = ctaSolid()
        add.isClickable = true
        add.isFocusable = true
        add.pressable()
        add.setOnClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            val k = abbr.text.toString().trim()
            val t = body.text.toString().trim()
            val cur = Snips.load(prefs)
            val at = cur.indexOfFirst { e -> e.first == k }
            if (k.isEmpty() || t.isEmpty()) {
                toast("اكتب الاختصار والنص")
            } else if (k.any { ch -> ch.isWhitespace() }) {
                toast("الاختصار كلمة واحدة بلا مسافات")
            } else if (k.length > 24) {
                toast("الاختصار طويل، الحد الأقصى ٢٤ حرفًا")
            } else if (at < 0 && cur.size >= Snips.MAX) {
                toast("وصلت إلى الحد الأقصى من الاختصارات")
            } else {
                if (at >= 0) {
                    cur[at] = k to t
                } else {
                    cur.add(k to t)
                }
                Snips.save(prefs, cur)
                abbr.setText("")
                body.setText("")
                renderSnips()
                toast("تم حفظ الاختصار")
            }
        }
        tc.addView(add, lp(MATCH, dp(48), 0, dp(12), 0, 0))
        col.addView(tc, lp(MATCH, WRAP))
        blocks.add(tc)
    }

    private fun renderSnips() {
        val box = snipBox ?: return
        box.removeAllViews()
        val items = Snips.load(prefs)
        if (items.isEmpty()) {
            val e = smallText("لا توجد اختصارات بعد، أضف أولها من الأسفل")
            e.setPadding(dp(2), dp(4), dp(2), dp(2))
            box.addView(e, lp(MATCH, WRAP))
            return
        }
        for ((idx, pr) in items.withIndex()) {
            if (idx > 0) box.addView(hair(), lp(MATCH, 1))
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(9), 0, dp(9))
            val del = TextView(this)
            del.text = "✕"
            del.textSize = 16f
            del.setTextColor(Ui.alpha(Ui.WARN, 230))
            del.setPadding(dp(8), dp(4), dp(14), dp(4))
            del.isClickable = true
            del.setOnClickListener { _ ->
                val cur = Snips.load(prefs)
                cur.removeAll { e -> e.first == pr.first }
                Snips.save(prefs, cur)
                renderSnips()
            }
            row.addView(del, lp(WRAP, WRAP))
            val tx = LinearLayout(this)
            tx.orientation = LinearLayout.VERTICAL
            val t1 = TextView(this)
            t1.text = pr.first
            t1.textSize = 15f
            t1.typeface = medium()
            t1.setTextColor(Ui.TEXT)
            tx.addView(t1, lp(MATCH, WRAP))
            val t2 = TextView(this)
            t2.text = Snips.clip(pr.second.replace('\n', ' '), 60)
            t2.textSize = 12.5f
            t2.setTextColor(Ui.SUB)
            tx.addView(t2, lp(MATCH, WRAP, 0, dp(2), 0, 0))
            row.addView(tx, LinearLayout.LayoutParams(0, WRAP, 1f))
            box.addView(row, lp(MATCH, WRAP))
        }
    }

    // التلفاز: زر «تحديث التطبيق» — ضغطة واحدة تبحث عن إصدار أحدث وتنزّله وتفتح مثبّت النظام (انظر Updater)
    private fun updateSection(col: LinearLayout) {
        col.addView(sectionLabel("التحديث"), lp(MATCH, WRAP))
        val c = card()
        val row = LinearLayout(this)
        row.orientation = LinearLayout.VERTICAL
        row.setPadding(dp(16), dp(14), dp(16), dp(14))
        row.background = pressBg()
        row.isClickable = true
        row.isFocusable = true
        val t1 = TextView(this)
        t1.text = "تحديث التطبيق"
        t1.textSize = 15f
        t1.typeface = medium()
        t1.setTextColor(Ui.TEXT)
        row.addView(t1, lp(MATCH, WRAP))
        val t2 = TextView(this)
        t2.text = Updater.idleText()
        t2.textSize = 12.5f
        t2.setTextColor(Ui.SUB)
        row.addView(t2, lp(MATCH, WRAP, 0, dp(2), 0, 0))
        // شريط تقدّم التنزيل: جزء ممتلئ وجزء فارغ بنسبة الوزن
        val track = LinearLayout(this)
        track.orientation = LinearLayout.HORIZONTAL
        val tb = GradientDrawable()
        tb.cornerRadius = dpf(3f)
        tb.setColor(Ui.white(28))
        track.background = tb
        val fill = View(this)
        fill.background = gradPill(3f)
        track.addView(fill, LinearLayout.LayoutParams(0, MATCH, 0f))
        track.addView(View(this), LinearLayout.LayoutParams(0, MATCH, 100f))
        track.visibility = View.GONE
        row.addView(track, lp(MATCH, dp(6), 0, dp(10), 0, 0))
        row.setOnClickListener { Updater.press(this) }
        c.addView(row, lp(MATCH, WRAP))
        col.addView(c, lp(MATCH, WRAP))
        blocks.add(c)
        updRender = { s ->
            t2.text = if (s.text.isEmpty()) Updater.idleText() else s.text
            if (s.pct in 0..100) {
                track.visibility = View.VISIBLE
                (fill.layoutParams as LinearLayout.LayoutParams).weight = s.pct.toFloat()
                (track.getChildAt(1).layoutParams as LinearLayout.LayoutParams).weight = (100 - s.pct).toFloat()
                track.requestLayout()
            } else {
                track.visibility = View.GONE
            }
        }
    }

    // التلفاز: آخر عطل سجّله التطبيق (تظهر البطاقة فقط إن حدث عطل) ليُصوَّر ويُرسَل بدل تخمين السبب
    private fun crashSection(col: LinearLayout) {
        val log = TvLog.last(this) ?: return
        val lab = sectionLabel("آخر الأعطال المسجّلة · انسخها وأرسلها للمطوّر")
        col.addView(lab, lp(MATCH, WRAP))
        val c = card()
        c.setPadding(dp(14), dp(12), dp(14), dp(12))
        val tx = TextView(this)
        tx.text = log
        tx.textSize = 11f
        tx.setTextColor(Ui.SUB)
        tx.maxLines = 60
        tx.ellipsize = android.text.TextUtils.TruncateAt.END
        tx.textDirection = View.TEXT_DIRECTION_LTR
        tx.gravity = Gravity.START
        tx.setTextIsSelectable(true)
        c.addView(tx, lp(MATCH, WRAP))
        // الجوال بلا حاسب: النسخ أسهل من تصوير عدة شاشات
        val cp = TextView(this)
        cp.text = "نسخ السجل"
        cp.textSize = 14f
        cp.typeface = medium()
        cp.setTextColor(Ui.CYAN)
        cp.gravity = Gravity.CENTER
        cp.setPadding(dp(8), dp(10), dp(8), dp(10))
        cp.background = pressBg()
        cp.isClickable = true
        cp.isFocusable = true
        cp.setOnClickListener {
            try {
                val clip = getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager
                clip.setPrimaryClip(android.content.ClipData.newPlainText("AxoraKey log", log))
                toast("نُسخ السجل")
            } catch (e: Throwable) { toast("تعذّر النسخ") }
        }
        c.addView(cp, lp(MATCH, WRAP, 0, dp(10), 0, 0))
        val clr = TextView(this)
        clr.text = "مسح السجل"
        clr.textSize = 14f
        clr.typeface = medium()
        clr.setTextColor(Ui.CYAN)
        clr.gravity = Gravity.CENTER
        clr.setPadding(dp(8), dp(10), dp(8), dp(10))
        clr.background = pressBg()
        clr.isClickable = true
        clr.isFocusable = true
        clr.setOnClickListener {
            TvLog.clear(this)
            lab.visibility = View.GONE
            c.visibility = View.GONE
            toast("تم المسح")
        }
        c.addView(clr, lp(MATCH, WRAP, 0, dp(10), 0, 0))
        col.addView(c, lp(MATCH, WRAP))
        blocks.add(c)
    }

    // واجهة بسيطة تظهر فقط إذا تعذّر بناء الواجهة الجديدة لأي سبب
    private fun fallbackUi(): View {
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        val pad = dp(24)
        layout.setPadding(pad, pad * 2, pad, pad)
        for (s in steps) {
            val b = Button(this)
            b.text = s.title
            b.setOnClickListener { s.act() }
            layout.addView(b)
        }
        val sv = ScrollView(this)
        sv.addView(layout)
        return sv
    }
}
