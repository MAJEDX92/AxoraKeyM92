package com.example.mykeyboard

/** أدوات زخرفة النص (عربي: تطويل وأقواس، لاتيني: خطوط يونيكود). دوال نقية بلا اعتماد على أندرويد. */
object Decor {

    private const val TATWEEL = '\u0640'
    // حروف لا تتصل بما بعدها
    private const val NON_JOIN = "ادذرزوؤءةىأإآ"
    private const val ALEF_FORMS = "اأإآ"

    private fun isArabicLetter(c: Char) = c in '\u0621'..'\u064A'
    private fun isMark(c: Char) = c in '\u064B'..'\u0670'

    /** تطويل الحروف المتصلة: مرحبا ← مـــرحـــبـــا */
    fun kashida(s: String, count: Int = 2): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            sb.append(c)
            if (isArabicLetter(c) && c !in NON_JOIN) {
                var j = i + 1
                while (j < s.length && isMark(s[j])) j++
                if (j < s.length && isArabicLetter(s[j]) && !(c == 'ل' && s[j] in ALEF_FORMS)) {
                    for (k in i + 1 until j) sb.append(s[k])
                    repeat(count) { sb.append(TATWEEL) }
                    i = j
                    continue
                }
            }
            i++
        }
        return sb.toString()
    }

    fun wrap(s: String, l: String, r: String) = "$l $s $r"

    fun spaced(s: String): String = s.toCharArray().joinToString(" ") { it.toString() }

    fun combine(s: String, mark: Char): String {
        val sb = StringBuilder()
        for (c in s) {
            sb.append(c)
            if (!c.isWhitespace()) sb.append(mark)
        }
        return sb.toString()
    }

    private fun mapSeq(s: String, upper: Int, lower: Int, digit: Int = 0, ex: Map<Char, Int> = emptyMap()): String {
        val sb = StringBuilder()
        for (c in s) {
            val e = ex[c]
            when {
                e != null -> sb.appendCodePoint(e)
                c in 'A'..'Z' -> sb.appendCodePoint(upper + (c - 'A'))
                c in 'a'..'z' -> sb.appendCodePoint(lower + (c - 'a'))
                c in '0'..'9' && digit != 0 -> sb.appendCodePoint(digit + (c - '0'))
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    fun bold(s: String) = mapSeq(s, 0x1D400, 0x1D41A, 0x1D7CE)
    fun italic(s: String) = mapSeq(s, 0x1D434, 0x1D44E, 0, mapOf('h' to 0x210E))
    fun boldItalic(s: String) = mapSeq(s, 0x1D468, 0x1D482)
    fun script(s: String) = mapSeq(s, 0x1D49C, 0x1D4B6, 0, mapOf(
        'B' to 0x212C, 'E' to 0x2130, 'F' to 0x2131, 'H' to 0x210B, 'I' to 0x2110, 'L' to 0x2112,
        'M' to 0x2133, 'R' to 0x211B, 'e' to 0x212F, 'g' to 0x210A, 'o' to 0x2134))
    fun boldScript(s: String) = mapSeq(s, 0x1D4D0, 0x1D4EA)
    fun fraktur(s: String) = mapSeq(s, 0x1D504, 0x1D51E, 0, mapOf(
        'C' to 0x212D, 'H' to 0x210C, 'I' to 0x2111, 'R' to 0x211C, 'Z' to 0x2128))
    fun boldFraktur(s: String) = mapSeq(s, 0x1D56C, 0x1D586)
    fun doubleStruck(s: String) = mapSeq(s, 0x1D538, 0x1D552, 0x1D7D8, mapOf(
        'C' to 0x2102, 'H' to 0x210D, 'N' to 0x2115, 'P' to 0x2119, 'Q' to 0x211A, 'R' to 0x211D, 'Z' to 0x2124))
    fun sansBold(s: String) = mapSeq(s, 0x1D5D4, 0x1D5EE, 0x1D7EC)
    fun sansItalic(s: String) = mapSeq(s, 0x1D608, 0x1D622)
    fun monospace(s: String) = mapSeq(s, 0x1D670, 0x1D68A, 0x1D7F6)

    fun circled(s: String): String {
        val sb = StringBuilder()
        for (c in s) {
            when (c) {
                in 'A'..'Z' -> sb.appendCodePoint(0x24B6 + (c - 'A'))
                in 'a'..'z' -> sb.appendCodePoint(0x24D0 + (c - 'a'))
                in '1'..'9' -> sb.appendCodePoint(0x2460 + (c - '1'))
                '0' -> sb.appendCodePoint(0x24EA)
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private const val SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ"

    fun smallCaps(s: String): String {
        val sb = StringBuilder()
        for (c in s) {
            val l = c.lowercaseChar()
            if (l in 'a'..'z') sb.append(SMALL[l - 'a']) else sb.append(c)
        }
        return sb.toString()
    }

    fun hasArabic(s: String) = s.any { isArabicLetter(it) }
    fun hasLatin(s: String) = s.any { it in 'a'..'z' || it in 'A'..'Z' }

    /** قائمة (اسم الشكل ← النص الناتج) مناسبة لنوع النص. */
    fun variants(src: String): List<Pair<String, String>> {
        val s = src.trim().ifEmpty { "KeyboardM92" }
        val out = ArrayList<Pair<String, String>>()
        if (hasArabic(s)) {
            out.add("تطويل" to kashida(s, 2))
            out.add("تطويل خفيف" to kashida(s, 1))
        }
        out.add("نجوم" to wrap(s, "✦", "✦"))
        out.add("زخرفة ملكية" to wrap(s, "꧁", "꧂"))
        out.add("أقواس" to wrap(s, "【", "】"))
        out.add("اقتباس" to wrap(s, "❝", "❞"))
        out.add("قلوب" to wrap(s, "♡", "♡"))
        out.add("هلال" to wrap(s, "☾", "☽"))
        out.add("أقواس قرآنية" to wrap(s, "﴾", "﴿"))
        out.add("وردة" to wrap(s, "✿", "✿"))
        out.add("مفرّق" to spaced(s))
        if (hasLatin(s)) {
            out.add("عريض" to bold(s))
            out.add("مائل" to italic(s))
            out.add("عريض مائل" to boldItalic(s))
            out.add("خط يد" to boldScript(s))
            out.add("خط يد رفيع" to script(s))
            out.add("قوطي" to boldFraktur(s))
            out.add("قوطي رفيع" to fraktur(s))
            out.add("مزدوج" to doubleStruck(s))
            out.add("سانس عريض" to sansBold(s))
            out.add("سانس مائل" to sansItalic(s))
            out.add("آلة كاتبة" to monospace(s))
            out.add("دوائر" to circled(s))
            out.add("حروف صغيرة" to smallCaps(s))
            out.add("تحته خط" to combine(s, '\u0332'))
            out.add("عليه خط" to combine(s, '\u0336'))
        }
        return out
    }
}
