package com.example.mykeyboard

import android.content.Context
import android.os.Build
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * سجل أعطال بسيط لنسخة التلفاز فقط: يحفظ آخر انهيار أو خطأ رسم ليظهر في الشاشة الرئيسية،
 * فيكفي تصوير الشاشة وإرسالها بدل تخمين سبب التعطل. لا يفعل شيئًا في نسخة الجوال.
 */
object TvLog {
    private const val KEY = "tvCrash"
    private var installed = false
    private var notes = 0

    /** يُستدعى من الخدمة والشاشة الرئيسية، ويلتقط أي انهيار غير معالَج ثم يمرّره للمعالج الأصلي */
    fun install(ctx: Context) {
        if (!BuildConfig.IS_TV || installed) return
        installed = true
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { save(app, "انهيار", e) } catch (x: Throwable) { }
            if (prev != null) prev.uncaughtException(t, e)
        }
    }

    /** خطأ التُقط ولم يُسقط التطبيق لكنه يفسّر سلوكًا غريبًا (بحد أقصى ٥ مرات في كل تشغيل حتى لا نُبطئ الرسم) */
    fun note(ctx: Context, what: String, e: Throwable) {
        if (!BuildConfig.IS_TV || notes >= 5) return
        notes++
        try { save(ctx.applicationContext, what, e) } catch (x: Throwable) { }
    }

    private fun save(ctx: Context, what: String, e: Throwable) {
        val sw = StringWriter()
        e.printStackTrace(PrintWriter(sw))
        val head = what + " · " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()) +
            " · Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ") · " +
            Build.MANUFACTURER + " " + Build.MODEL
        val txt = head + "\n" + sw.toString().take(1800)
        ctx.getSharedPreferences("kb", Context.MODE_PRIVATE).edit().putString(KEY, txt).commit()
    }

    fun last(ctx: Context): String? =
        ctx.getSharedPreferences("kb", Context.MODE_PRIVATE).getString(KEY, null)

    fun clear(ctx: Context) {
        ctx.getSharedPreferences("kb", Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
