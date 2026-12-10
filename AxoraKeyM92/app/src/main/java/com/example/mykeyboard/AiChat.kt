package com.example.mykeyboard

import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import org.json.JSONArray
import org.json.JSONObject

/**
 * محادثة ذكاء اصطناعي بلا متصفح ولا مفتاح ولا حساب.
 *
 * السؤال يُرسل إلى خدمات مجانية متوافقة مع واجهة OpenAI تُجرَّب بالترتيب. إن اعتذرت إحداها (ازدحام أو حدّ الاستعمال)
 * ننتقل إلى التالية تلقائيًا، وتُؤجَّل الخدمة المعتذرة فترة قصيرة حتى لا نضغط عليها.
 * قائمة الخدمات كلها في routes أدناه: لتبديل خدمة أو نموذج يكفي تعديل سطر واحد.
 * الرد يصل تدريجيًا (بثّ) فيظهر الكلام وهو يُكتب، وكل شيء يعمل في خيط مستقل فلا يتأثر الكيبورد.
 */
object AiChat {

    /** رسالة في المحادثة: role = user أو assistant */
    class Msg(val role: String, var text: String)

    /** تُستدعى كلها من خيط الشبكة، فعلى المستقبِل أن ينقل العمل إلى الخيط الرئيسي */
    interface Listener {
        /** النص المتجمّع حتى الآن (قد يحتوي رموز تنسيق: استعمل plain قبل العرض) */
        fun onText(raw: String)

        fun onDone(raw: String)

        fun onError(msg: String)
    }

    /** مقبض الطلب الجاري: cancel يقطع الاتصال فورًا */
    class Call {
        @Volatile
        var cancelled = false

        @Volatile
        internal var conn: HttpURLConnection? = null

        fun cancel() {
            cancelled = true
            val c = conn
            if (c != null) {
                Thread {
                    try {
                        c.disconnect()
                    } catch (e: Exception) {
                    }
                }.start()
            }
        }
    }

    // wait: كم ثانية نترك الخدمة بعد اعتذارها بالازدحام إن لم تذكر هي المدة
    private class Route(val id: String, val url: String, val model: String?, val stream: Boolean, val wait: Int)

    private const val OVH = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions"

    // الترتيب = الأفضلية. كلها بلا مفتاح:
    // OVHcloud (طبقة مجهولة رسمية بحدّ طلبين في الدقيقة لكل نموذج)، Kilo Gateway، وPollinations كملاذ أخير
    private val routes = listOf(
        Route("ovh2", OVH, "Meta-Llama-3_3-70B-Instruct", true, 30),
        Route("ovh1", OVH, "Mistral-Small-3.2-24B-Instruct-2506", true, 30),
        Route("kilo", "https://api.kilo.ai/api/gateway/chat/completions", "kilo-auto/free", true, 60),
        Route("ovh3", OVH, "Mistral-Nemo-Instruct-2407", true, 30),
        Route("poll", "https://text.pollinations.ai/openai", null, false, 50)
    )

    private val cool = ConcurrentHashMap<String, Long>()

    private const val SYSTEM =
    "أنت مساعد ذكي صغير داخل لوحة مفاتيح الهاتف. أجب بإيجاز ووضوح (غالبًا بضعة أسطر) وبنفس لغة المستخدم. " +
    "اكتب نصًا عاديًا بلا عناوين ولا جداول ولا رموز تنسيق، وتجنّب الحشو الطويل. " +
    "وإن طلب المستخدم نصًا يريد إرساله (رسالة أو رد أو ترجمة) فاكتب النص نفسه فقط بلا مقدمات ولا شرح."
    private const val OK = 0
    private const val STOP = 1
    private const val FAIL = 2
    private const val NET = 3
    private val RE_HEADING = Regex("(?m)^[ \\t]{0,3}#{1,6}[ \\t]+")
    private val RE_BULLET = Regex("(?m)^([ \\t]*)[-*][ \\t]+")
    private val RE_BLANKS = Regex("\\n{3,}")
    
    /** يبدأ الطلب في خيط مستقل ويعيد مقبضًا لإلغائه */
    fun ask(history: List<Msg>, l: Listener): Call {
        val call = Call()
        val msgs = clean(history)
        Thread {
            try {
                work(call, msgs, l)
            } catch (e: Exception) {
                if (!call.cancelled) l.onError("تعذّر الحصول على رد، حاول مرة أخرى")
            }
        }.start()
        return call
    }

    /** يحوّل رد النموذج إلى نص عادي للعرض (بلا ** وعناوين # وأسوار الكود) */
    fun plain(s: String): String {
        var t = s.replace("\r", "")
        t = t.replace("```", "").replace("`", "")
        t = t.replace("**", "").replace("__", "")
        t = RE_HEADING.replace(t, "")
        t = RE_BULLET.replace(t) { m -> m.groupValues[1] + "• " }
        t = RE_BLANKS.replace(t, "\n\n")
        return t.trim()
    }

    // أفكار النماذج المفكّرة بين <think> و</think> لا تُعرض
    private fun visible(s: String): String {
        var t = s
        while (true) {
            val a = t.indexOf("<think>")
            if (a < 0) break
            val b = t.indexOf("</think>", a)
            if (b < 0) {
                t = t.substring(0, a)
                break
            }
            t = t.substring(0, a) + t.substring(b + 8)
        }
        return t
    }

    // يجعل السجل صالحًا لكل الخدمات: يبدأ برسالة مستخدم، والأدوار متناوبة، وحجمه خفيف
    private fun clean(history: List<Msg>): List<Msg> {
        val out = ArrayList<Msg>()
        for (m in history) {
            var t = m.text.trim()
            if (t.isEmpty()) continue
            if (t.length > 3000) t = t.substring(0, 3000)
            val last = out.lastOrNull()
            if (last != null && last.role == m.role) {
                out[out.size - 1] = Msg(m.role, last.text + "\n" + t)
            } else {
                out.add(Msg(m.role, t))
            }
        }
        var from = max(0, out.size - 10)
        while (from < out.size && out[from].role != "user") from++
        var chars = 0
        for (i in from until out.size) chars += out[i].text.length
        while (from < out.size - 1 && chars > 6000) {
            chars -= out[from].text.length
            from++
            while (from < out.size - 1 && out[from].role != "user") {
                chars -= out[from].text.length
                from++
            }
        }
        return ArrayList(out.subList(from, out.size))
    }

    private fun bodyFor(r: Route, msgs: List<Msg>): String {
        val arr = JSONArray()
        arr.put(JSONObject().put("role", "system").put("content", SYSTEM))
        for (m in msgs) arr.put(JSONObject().put("role", m.role).put("content", m.text))
        val o = JSONObject()
        if (r.model != null) o.put("model", r.model)
        o.put("messages", arr)
        o.put("stream", r.stream)
        o.put("max_tokens", 700)
        o.put("temperature", 0.6)
        return o.toString()
    }

    // يؤجّل الخدمة عدّة ثوانٍ بعد فشلها حتى لا نكرّر الطلب عليها
    private fun hold(id: String, secs: Long) {
        cool[id] = System.currentTimeMillis() + secs * 1000L
    }

    private fun work(call: Call, msgs: List<Msg>, l: Listener) {
        val fails = ArrayList<String>()
        var tried = 0
        var net = 0
        for (r in routes) {
            if (call.cancelled) return
            val left = (cool[r.id] ?: 0L) - System.currentTimeMillis()
            if (left > 0L) {
                fails.add(r.id + ":" + ((left + 999L) / 1000L) + "s")
                continue
            }
            tried++
            when (attempt(call, r, bodyFor(r, msgs), l, fails)) {
                OK, STOP -> return
                NET -> net++
                else -> {
                }
            }
        }
        if (call.cancelled) return
        val now = System.currentTimeMillis()
        var soon = Long.MAX_VALUE
        for (r in routes) {
            val left = (cool[r.id] ?: 0L) - now
            if (left > 0L && left < soon) soon = left
        }
        val msg = when {
            tried > 0 && net == tried -> "لا يوجد اتصال بالإنترنت"
            soon != Long.MAX_VALUE -> {
                val s = (soon + 999L) / 1000L
                "الخدمات المجانية مشغولة الآن، حاول بعد " +
                    (if (s <= 90L) "$s ثانية" else "${(s + 59L) / 60L} دقيقة")
            }
            else -> "تعذّر الحصول على رد، حاول مرة أخرى بعد قليل"
        }
        l.onError(msg + "\n(" + fails.joinToString(" ") + ")")
    }

    // يفتح الاتصال ويرسل الطلب (الرد لم يُقرأ بعد). التحويلات نتابعها بأنفسنا لأن الطلب POST
    private fun open(call: Call, r: Route, url: String, bytes: ByteArray): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        call.conn = c
        c.requestMethod = "POST"
        c.instanceFollowRedirects = false
        c.connectTimeout = 10000
        c.readTimeout = if (r.stream) 35000 else 55000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        c.setRequestProperty("Accept", if (r.stream) "text/event-stream" else "application/json")
        c.setRequestProperty("Accept-Encoding", "identity")
        c.setRequestProperty("User-Agent", "AxoraKeyM92")
        c.setFixedLengthStreamingMode(bytes.size)
        c.outputStream.use { it.write(bytes) }
        return c
    }

    private fun attempt(call: Call, r: Route, body: String, l: Listener, fails: MutableList<String>): Int {
        var conn: HttpURLConnection? = null
        val acc = StringBuilder()
        try {
            val bytes = body.toByteArray(Charsets.UTF_8)
            var url = r.url
            var c = open(call, r, url, bytes)
            conn = c
            if (call.cancelled) return STOP
            var code = c.responseCode
            var hops = 0
            while (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                val loc = c.getHeaderField("Location")
                try {
                    c.disconnect()
                } catch (e: Exception) {
                }
                if (loc.isNullOrEmpty() || hops >= 2) {
                    hold(r.id, 120L)
                    fails.add(r.id + ":" + code)
                    return FAIL
                }
                hops++
                url = URL(URL(url), loc).toString()
                c = open(call, r, url, bytes)
                conn = c
                if (call.cancelled) return STOP
                code = c.responseCode
            }
            if (call.cancelled) return STOP
            if (code < 200 || code > 299) {
                val ra = c.getHeaderField("Retry-After")?.trim()?.toLongOrNull()
                val secs = when (code) {
                    429, 402 -> (ra ?: r.wait.toLong()).coerceIn(5L, 300L)
                    in 500..599 -> 45L
                    else -> 120L
                }
                hold(r.id, secs)
                fails.add(r.id + ":" + code)
                return FAIL
            }
            if (r.stream) {
                BufferedReader(InputStreamReader(c.inputStream, Charsets.UTF_8)).use { rd ->
                while (true) {
                    val line = rd.readLine() ?: break
                    if (call.cancelled) return STOP
                    if (!line.startsWith("data:")) continue
                    val d = line.substring(5).trim()
                    if (d.isEmpty()) continue
                    if (d == "[DONE]") break
                    val piece = deltaOf(d)
                    if (!piece.isNullOrEmpty()) {
                        acc.append(piece)
                        l.onText(visible(acc.toString()))
                    }
                } }
            } else {
                acc.append(messageOf(readAll(c)))
            }
        } catch (e: IOException) {
            if (call.cancelled) return STOP
            if (acc.isEmpty()) {
                val slow = e is SocketTimeoutException
                hold(r.id, if (slow) 30L else 10L)
                fails.add(r.id + (if (slow) ":slow" else ":io"))
                return if (slow) FAIL else NET
            }
           val partial = visible(acc.toString()).trim(); l.onError(if (partial.isNotEmpty()) "انقطع الاتصال أثناء استلام الرد:\n$partial" else "انقطع الاتصال أثناء استلام الرد"); return STOP  // وصل جزء من الرد ثم انقطع الاتصال: نكتفي بما وصل
        } catch (e: Exception) {
            if (call.cancelled) return STOP
            hold(r.id, 60L)
            fails.add(r.id + ":err")
            return FAIL
        } finally {
            call.conn = null
            try {
                conn?.disconnect()
            } catch (e: Exception) {
            }
        }
        val text = visible(acc.toString())
        if (text.isBlank()) {
            hold(r.id, 60L)
            fails.add(r.id + ":empty")
            return FAIL
        }
        l.onDone(text)
        return OK
    }

    // قطعة النص الجديدة من سطر بثّ واحد (نتجاهل حقول «التفكير» ولا نأخذ إلا content)
    private fun deltaOf(d: String): String? {
        return try {
            val o = JSONObject(d)
            val ch = o.optJSONArray("choices") ?: return null
            if (ch.length() == 0) return null
            val dl = ch.optJSONObject(0)?.optJSONObject("delta") ?: return null
            if (dl.isNull("content")) null else dl.optString("content", "")
        } catch (e: Exception) {
            null
        }
    }

    // نص الرد من جواب كامل (بلا بثّ)
    private fun messageOf(s: String): String {
        val t = s.trim()
        if (t.isEmpty()) return ""
        return try {
            val o = JSONObject(t)
            val ch = o.optJSONArray("choices")
            if (ch != null && ch.length() > 0) {
                val m = ch.optJSONObject(0)?.optJSONObject("message")
                if (m != null && !m.isNull("content")) return m.optString("content", "")
            }
            ""
        } catch (e: Exception) {
            if (t.startsWith("{") || t.startsWith("[")) "" else t
        }
    }

    private fun readAll(c: HttpURLConnection): String {
        val sb = StringBuilder()
        BufferedReader(InputStreamReader(c.inputStream, Charsets.UTF_8)).use { rd ->
            val buf = CharArray(4096)
            while (true) {
                val n = rd.read(buf)
                if (n < 0) break
                sb.append(buf, 0, n)
                if (sb.length > 200000) break
            }
        }
        return sb.toString()
    }
}
