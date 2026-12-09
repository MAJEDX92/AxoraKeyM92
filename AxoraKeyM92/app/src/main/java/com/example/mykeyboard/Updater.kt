package com.example.mykeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * تحديث نسخة التلفاز من داخل التطبيق (زر «تحديث التطبيق» في الإعدادات).
 * يقرأ latest.json من إصدار GitHub الثابت tv-latest (ينشره بناء GitHub بعد كل رفع)، فإن وجد رقمًا أحدث
 * نزّل ملف الـ APK وتحقق من بصمته ثم فتح مثبّت النظام. أندرويد لا يسمح لتطبيق عادي بتثبيت صامت،
 * لذلك تبقى ضغطة «تثبيت» واحدة في نافذة النظام. يعمل في نسخة التلفاز والجوال (لكل منهما إصداره).
 */
object Updater {
    /** ما تعرضه الشاشة: pct = نسبة التنزيل (سالب = بلا شريط)، وtext الفارغ = الحالة الهادئة */
    class State(val pct: Int, val text: String, val busy: Boolean)

    private class Info(val code: Int, val apk: String, val size: Long, val sha: String)

    private val BASE = "https://github.com/MAJEDX92/AxoraKeyM92/releases/download/" + (if (BuildConfig.IS_TV) "tv" else "phone") + "-latest/"

    private val ui = Handler(Looper.getMainLooper())
    private var host: Activity? = null
    private var render: ((State) -> Unit)? = null
    private var state = State(-1, "", false)

    private val busy = AtomicBoolean(false)
   @Volatile private var worker: Thread? = null
    @Volatile private var ready: File? = null
    private var needPerm = false

    fun current(): String = BuildConfig.VERSION_NAME + " · بناء " + BuildConfig.VERSION_CODE

    fun idleText(): String = "الإصدار الحالي " + current() + " · اضغط للبحث عن تحديث وتثبيته"

    /** تُستدعى من onResume في الشاشة الرئيسية: تربط الشاشة الظاهرة بالحالة الحالية */
    fun attach(a: Activity, r: (State) -> Unit) {
        host = a
        render = r
        val f = ready
        if (!busy.get() && f != null && f.exists()) {
            if (needPerm && canInstall(a)) {
                // رجع المستخدم من شاشة الإذن بعد تفعيله: نكمل التثبيت وحدنا
                install(a, f)
                return
            }
            if (!needPerm) state = State(-1, "التحديث جاهز · اضغط للتثبيت", false)
        }
        r(state)
    }

    /** تُستدعى من onPause */
    fun detach() {
        host = null
        render = null
        worker?.interrupt()
        worker = null
    }

    /** الضغطة الواحدة: بحث ← تنزيل ← فتح مثبّت النظام (أو إكمال التثبيت إن كان الملف جاهزًا) */
    fun press(a: Activity) {
        if (!busy.compareAndSet(false, true)) return
        val f = ready
        if (f != null && f.exists()) {
           busy.set(false)
            install(a, f)
            return
        }
        busy.set(true)
        show(State(-1, "جارٍ البحث عن تحديث…", true))
        val app = a.applicationContext
        val t = Thread {
            try {
                val info = fetch()
                if (info.code <= BuildConfig.VERSION_CODE) {
                    show(State(-1, "أنت على آخر إصدار ✓ · " + current(), false))
                } else {
                    show(State(0, "وُجد إصدار أحدث · جارٍ التنزيل…", true))
                    val file = download(app, info)
                    ready = file
                    ui.post {
                        val h = host
                        if (h != null) install(h, file)
                        else show(State(-1, "التحديث جاهز · اضغط للتثبيت", false))
                    }
                }
            } catch (e: Exception) {
                if (e !is IOException) TvLog.note(app, "تحديث", e)
                show(State(-1, "تعذّر التحديث: " + why(e) + " · اضغط للمحاولة مرة أخرى", false))
            } finally {
                busy.set(false); if (worker === Thread.currentThread()) worker = null
            }
        }; worker = t; t.start()
    }

    private fun show(s: State) {
        ui.post {
            state = s
            render?.invoke(s)
        }
    }

    private fun canInstall(a: Activity): Boolean =
        Build.VERSION.SDK_INT < 26 || a.packageManager.canRequestPackageInstalls()

    private fun install(a: Activity, f: File) {
        try {
            if (!canInstall(a)) {
                needPerm = true
                show(State(-1, "فعّل «السماح بتثبيت التطبيقات غير المعروفة» لتطبيق M92 ثم ارجع إلى هنا", false))
                try {
                    a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName)))
                    return
                } catch (e: Exception) {
                    // لا توجد شاشة مباشرة لهذا الإذن على هذا الجهاز: يعرض مثبّت النظام نافذته الخاصة بزر «الإعدادات»
                return
                }
            }
            needPerm = false
            val uri = FileProvider.getUriForFile(a, a.packageName + ".files", f)
            val i = Intent(Intent.ACTION_VIEW)
            i.setDataAndType(uri, "application/vnd.android.package-archive")
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            a.startActivity(i)
            show(State(-1, "اضغط «تثبيت» في نافذة النظام لإكمال التحديث", false))
        } catch (e: Exception) {
            TvLog.note(a, "تحديث", e)
            show(State(-1, "تعذّر فتح المثبّت (" + why(e) + ") · اضغط للمحاولة مرة أخرى", false))
        }
    }

    private fun why(e: Throwable): String = when (e) {
        is UnknownHostException -> "لا يوجد اتصال بالإنترنت"
        is SocketTimeoutException -> "انتهت مهلة الاتصال"
        is IOException -> e.message ?: "خطأ في الشبكة"
        else -> e.javaClass.simpleName
    }

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        c.instanceFollowRedirects = true
        c.useCaches = false
        c.setRequestProperty("User-Agent", "M92-TV-Updater")
        c.setRequestProperty("Cache-Control", "no-cache")
        return c
    }

    private fun fetch(): Info {
        val c = open(BASE + "latest.json")
        try {
            val code = c.responseCode
            if (code == 404) throw IOException("لا يوجد إصدار منشور بعد")
            if (code != 200) throw IOException("رد الخادم " + code)
            val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val apk = j.getString("apk")
            // اسم الملف فقط (لا مسارات ولا عناوين أخرى): التنزيل يبقى من إصدارنا على GitHub حصرًا
            if (!Regex("[A-Za-z0-9._-]+\\.apk").matches(apk)) throw IOException("اسم الملف غير صالح")
            return Info(j.getInt("versionCode"), apk, j.optLong("size", 0L), j.optString("sha256", "").lowercase())
        } finally {
            c.disconnect()
        }
    }

    private fun download(ctx: Context, info: Info): File {
        val dir = File(ctx.cacheDir, "m92update")
        dir.mkdirs()
        val dest = File(dir, info.apk)
        // الملف نفسه نُزِّل سابقًا وبصمته سليمة؟ نعيد استخدامه بدل تنزيله من جديد
        if (dest.exists() && info.sha.isNotEmpty() && sha256(dest) == info.sha) return dest
        dir.listFiles()?.forEach { it.delete() }
        val part = File(dir, info.apk + ".part")
        val c = open(BASE + info.apk)
        try {
            if (c.responseCode != 200) throw IOException("رد الخادم " + c.responseCode)
            val total = if (c.contentLengthLong > 0) c.contentLengthLong else info.size
            val md = MessageDigest.getInstance("SHA-256")
            var done = 0L
            var last = -1
            c.inputStream.use { ins ->
                FileOutputStream(part).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        md.update(buf, 0, n)
                        done += n
                        if (total > 0) {
                            val p = (done * 100 / total).toInt().coerceIn(0, 100)
                            if (p != last) {
                                last = p
                                show(State(p, "جارٍ تنزيل الإصدار الجديد… " + Ui.arNum(p) + "٪", true))
                            }
                        }
                    }
                }
            }
            if (info.size > 0 && part.length() != info.size) {
                part.delete()
                throw IOException("لم يكتمل التنزيل")
            }
            if (info.sha.isNotEmpty() && hex(md.digest()) != info.sha) {
                part.delete()
                throw IOException("فشل التحقق من الملف، حاول بعد دقيقة")
            }
            if (!part.renameTo(dest)) throw IOException("تعذّر حفظ الملف")
            return dest
        } finally {
            c.disconnect()
        }
    }

    private fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        FileInputStream(f).use { ins ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = ins.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return hex(md.digest())
    }

    private fun hex(b: ByteArray): String {
        val sb = StringBuilder()
        for (x in b) sb.append(String.format("%02x", x))
        return sb.toString()
    }
}
