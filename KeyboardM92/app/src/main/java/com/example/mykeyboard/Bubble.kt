package com.example.mykeyboard

import android.content.Context
import android.view.KeyEvent
import android.widget.EditText
import android.widget.LinearLayout

/** حقل نص داخل النافذة العائمة: يُبلّغ عند ضغط «رجوع» أثناء ظهور لوحة المفاتيح حتى نخرج من وضع التعديل. */
internal class BubbleEdit(ctx: Context) : EditText(ctx) {
    var onBack: (() -> Unit)? = null

    override fun onKeyPreIme(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            val cb = onBack
            if (cb != null) {
                cb()
                return true
            }
        }
        return super.onKeyPreIme(keyCode, event)
    }
}

/** بطاقة النافذة العائمة: تلتقط زر «رجوع» عندما تكون النافذة في وضع التعديل. */
internal class BubbleCard(ctx: Context) : LinearLayout(ctx) {
    var onBack: (() -> Boolean)? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            val cb = onBack
            if (cb != null && cb()) return true
        }
        return super.dispatchKeyEvent(event)
    }
}

/**
 * تقسيم النص الطويل إلى قطع قصيرة قبل الترجمة: الترجمة على الجهاز تقصّ المدخل الطويل في الطلب الواحد.
 * الأسطر والمسافات تُحفظ كما هي لتعود الترجمة بنفس شكل النص الأصلي.
 */
internal object TrChunks {
    class Piece(val text: String, val translate: Boolean)

    fun split(src: String, max: Int = 240): List<Piece> {
        val out = ArrayList<Piece>()
        val lines = src.replace("\r\n", "\n").replace('\r', '\n').split("\n")
        for (li in lines.indices) {
            val line = lines[li]
            if (line.isNotBlank()) splitLine(line, max, out)
            else if (line.isNotEmpty()) out.add(Piece(line, false))
            if (li < lines.size - 1) out.add(Piece("\n", false))
        }
        return out
    }

    // موضع قطع مقبول: نهاية جملة، أو فاصلة/نقطتان/نقطة يليها فراغ (حتى لا نقطع داخل الروابط والأرقام)
    private fun isCut(line: String, k: Int): Boolean {
        val ch = line[k]
        if ("!?؟。！？؛".indexOf(ch) >= 0) return true
        if (".;:,،".indexOf(ch) >= 0) return k + 1 >= line.length || line[k + 1] == ' '
        return false
    }

    private fun splitLine(line: String, max: Int, out: MutableList<Piece>) {
        var start = 0
        val n = line.length
        while (start < n) {
            var end = if (n - start <= max) n else start + max
            if (end < n) {
                var cut = -1
                val lo = start + max / 3
                var k = end - 1
                while (k >= lo) {
                    if (isCut(line, k)) {
                        cut = k + 1
                        break
                    }
                    k--
                }
                if (cut < 0) {
                    k = end - 1
                    while (k >= lo) {
                        if (line[k] == ' ') {
                            cut = k
                            break
                        }
                        k--
                    }
                }
                if (cut > start) end = cut
            }
            addChunk(line.substring(start, end), out)
            start = end
        }
    }

    // يفصل المسافات الطرفية عن القطعة حتى لا تضيع عند إعادة التركيب
    private fun addChunk(c: String, out: MutableList<Piece>) {
        var a = 0
        var b = c.length
        while (a < b && c[a].isWhitespace()) a++
        while (b > a && c[b - 1].isWhitespace()) b--
        if (a > 0) out.add(Piece(c.substring(0, a), false))
        if (b > a) out.add(Piece(c.substring(a, b), true))
        if (b < c.length) out.add(Piece(c.substring(b), false))
    }

    /** يخمّن لغة النص من الأبجدية الغالبة (لا يحتاج مكتبة): عربي، روسي، صيني، ياباني، كوري، هندي، وإلا إنجليزي. */
    fun guess(s: String): String {
        var ar = 0
        var lat = 0
        var cyr = 0
        var han = 0
        var kana = 0
        var hang = 0
        var dev = 0
        for (ch in s) {
            if (ch in '؀'..'ۿ' || ch in 'ݐ'..'ݿ') ar++
            else if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in 'À'..'ɏ') lat++
            else if (ch in 'Ѐ'..'ӿ') cyr++
            else if (ch in '一'..'鿿') han++
            else if (ch in '぀'..'ヿ') kana++
            else if (ch in '가'..'힯') hang++
            else if (ch in 'ऀ'..'ॿ') dev++
        }
        val best = maxOf(ar, lat, cyr, han, kana, hang, dev)
        if (best == 0) return "en"
        if (ar == best) return if (s.any { it in "ٹڈڑںے" }) "ur" else "ar"
        if (cyr == best) return "ru"
        if (kana == best || (han == best && kana > 0)) return "ja"
        if (han == best) return "zh"
        if (hang == best) return "ko"
        if (dev == best) return "hi"
        return latin(s)
    }

    // كلمات شائعة مميّزة لكل لغة لاتينية (مجموعات صغيرة تكفي لتمييز الجمل العادية)
    private val STOP: Map<String, Set<String>> = mapOf(
        "en" to setOf("the", "and", "is", "are", "to", "of", "in", "that", "it", "you", "for", "with", "this", "was", "have", "not", "be", "on", "my", "your", "what", "how"),
        "fr" to setOf("le", "les", "des", "est", "une", "et", "que", "pour", "pas", "vous", "nous", "dans", "avec", "sur", "je", "il", "elle", "ce", "qui", "du", "au", "ne", "sont", "très", "mais"),
        "es" to setOf("el", "los", "las", "una", "es", "que", "y", "por", "para", "con", "no", "se", "del", "al", "como", "pero", "más", "muy", "yo", "está", "son", "hola", "gracias"),
        "de" to setOf("der", "die", "das", "und", "ist", "nicht", "ich", "du", "sie", "wir", "ein", "eine", "mit", "für", "auf", "zu", "den", "dem", "von", "auch", "sich", "im", "aber", "wie"),
        "tr" to setOf("ve", "bir", "bu", "için", "ile", "da", "ne", "mi", "çok", "gibi", "ben", "sen", "biz", "var", "yok", "ama", "daha", "olarak", "değil", "evet", "hayır", "merhaba"),
        "it" to setOf("il", "lo", "gli", "una", "è", "che", "di", "per", "con", "non", "sono", "come", "anche", "più", "questo", "questa", "del", "della", "ma", "io", "ciao", "grazie"),
        "id" to setOf("yang", "dan", "di", "ini", "itu", "dengan", "untuk", "tidak", "dari", "ke", "pada", "saya", "kamu", "kami", "adalah", "akan", "juga", "atau", "ada", "apa", "bisa", "sudah", "terima", "kasih")
    )

    // يميّز اللغات اللاتينية بالكلمات الشائعة وبعض الحروف الخاصة؛ وعند التعادل أو قلّة الدليل يبقى الإنجليزي
    private fun latin(s: String): String {
        val score = HashMap<String, Int>()
        val words = s.lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
        for (w in words.take(120)) {
            for ((lang, set) in STOP) if (w in set) score[lang] = (score[lang] ?: 0) + 1
        }
        fun bump(lang: String, chars: String, pts: Int) {
            if (s.any { chars.indexOf(it.lowercaseChar()) >= 0 }) score[lang] = (score[lang] ?: 0) + pts
        }
        bump("tr", "ğşı", 3)
        bump("de", "ßä", 3)
        bump("de", "öü", 2)
        bump("es", "ñ¿¡", 3)
        bump("fr", "çœèêâîôûëï", 2)
        var best = "en"
        var top = score["en"] ?: 0
        for ((lang, v) in score) if (lang != "en" && v > top && v >= 2) {
            best = lang
            top = v
        }
        return best
    }
}
