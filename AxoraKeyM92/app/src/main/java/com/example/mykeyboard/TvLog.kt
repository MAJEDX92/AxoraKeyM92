package com.example.mykeyboard

import android.content.Context
import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * سجل أعطال بسيط للجوال والتلفاز: يحفظ آخر انهيار أو خطأ رسم ليظهر في الشاشة الرئيسية،
 * فيكفي تصوير الشاشة وإرسالها بدل تخمين سبب التعطل.
 * يحفظ آخر ٥ أحداث لا حدثًا واحدًا، لأن أول خطأ هو غالبًا سبب ما بعده.
 */
object TvLog {
    private const val KEY = "tvCrash"
    private const val MAX = 5
    private const val SEP = "\n———\n"
    private var installed = false
    private var writes = 0
    private var lastSig = ""

    /** يُستدعى من الخدمة والشاشة الرئيسية، ويلتقط أي انهيار غير معالَج ثم يمرّره للمعالج الأصلي */
    fun install(ctx: Context) {
        if (installed) return
        installed = true
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            // الانهيار يقتل العملية فورًا، فنكتب بـ commit لا apply وإلا ضاع السجل
            try { save(app, "انهيار", e, sync = true) } catch (x: Throwable) { }
            if (prev != null) prev.uncaughtException(t, e)
        }
    }

    /**
     * خطأ التُقط ولم يُسقط التطبيق لكنه يفسّر سلوكًا غريبًا.
     * الكتابة محدودة: خطأ يتكرّر مع كل ضغطة زر لا يجوز أن يكتب مع كل ضغطة فيُبطئ الكتابة.
     */
    fun note(ctx: Context, what: String, e: Throwable) {
        val sig = what + "|" + e.javaClass.name + "|" + (e.stackTrace.firstOrNull()?.toString() ?: "")
        if (sig == lastSig || writes >= 20) return
        lastSig = sig
        writes++
        try { save(ctx.applicationContext, what, e, sync = false) } catch (x: Throwable) { }
    }

    private fun save(ctx: Context, what: String, e: Throwable, sync: Boolean) {
        val sw = StringWriter()
        e.printStackTrace(PrintWriter(sw))
        val head = what + " · " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()) +
            " · " + (if (BuildConfig.IS_TV) "TV" else "جوال") + " v" + BuildConfig.VERSION_NAME +
            " (" + BuildConfig.VERSION_CODE + ") · Android " + Build.VERSION.RELEASE +
            " (API " + Build.VERSION.SDK_INT + ") · " + Build.MANUFACTURER + " " + Build.MODEL
        val one = head + "\n" + sw.toString().take(1400)
        val sp = ctx.getSharedPreferences("kb", Context.MODE_PRIVATE)
        // الأحدث أولًا، ويُحفظ آخر MAX فقط حتى لا ينتفخ الملف
        val old = sp.getString(KEY, "") ?: ""
        val keep = old.split(SEP).filter { it.isNotBlank() }.take(MAX - 1)
        val txt = (listOf(one) + keep).joinToString(SEP)
        val ed = sp.edit().putString(KEY, txt)
        if (sync) ed.commit() else ed.apply()
    }

    fun last(ctx: Context): String? =
        ctx.getSharedPreferences("kb", Context.MODE_PRIVATE).getString(KEY, null)

    fun clear(ctx: Context) {
        ctx.getSharedPreferences("kb", Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
