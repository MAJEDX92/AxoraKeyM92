package com.example.mykeyboard

import java.util.Locale

/** مطابقة الكتابة بالتمرير: دوال نقية بلا اعتماد على أندرويد. */
object SwipeMatcher {

    private fun norm(s: String): String {
        val sb = StringBuilder()
        for (ch in s.lowercase(Locale.ROOT)) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ً', 'ٌ', 'ٍ', 'َ', 'ُ', 'ِ', 'ّ', 'ْ' -> {}
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun collapse(s: String): String {
        val sb = StringBuilder()
        for (ch in s) if (sb.isEmpty() || sb[sb.length - 1] != ch) sb.append(ch)
        return sb.toString()
    }

    /** يعيد عدد حروف الكلمة المطابقة بالترتيب داخل المسار (أو -1 إن لم تكن الكلمة متتالية جزئية له). */
    private fun subseq(word: String, trace: String): Int {
        var j = 0
        for (ch in trace) {
            if (j < word.length && word[j] == ch) j++
        }
        return if (j == word.length) j else -1
    }

    /**
     * trace: الحروف التي مرّ عليها الإصبع بالترتيب. vocab: كلمات القاموس (الأكثر شيوعًا أولًا).
     * learned: كلمات تعلّمها المستخدم مع عدد مرات استخدامها. يعيد أفضل المرشحين بالترتيب.
     */
    fun rank(traceRaw: String, vocab: List<String>, learned: Map<String, Int> = emptyMap(), max: Int = 4): List<String> {
        val trace = collapse(norm(traceRaw))
        if (trace.length < 2) return emptyList()
        val first = trace[0]
        val last = trace[trace.length - 1]
        val scored = HashMap<String, Double>()

        fun consider(w: String, freqBonus: Double) {
            if (w.length < 2) return
            val nw = collapse(norm(w))
            if (nw.length < 2 || nw[0] != first) return
            val m = subseq(nw, trace)
            if (m < 0) return
            var s = 1000.0
            if (nw[nw.length - 1] == last) s += 500.0
            s -= (trace.length - nw.length).coerceAtLeast(0) * 14.0
            s -= Math.abs(w.length - trace.length) * 3.0
            s += freqBonus
            val old = scored[w]
            if (old == null || s > old) scored[w] = s
        }

        for ((i, w) in vocab.withIndex()) consider(w, (300.0 - i * 0.25).coerceAtLeast(0.0))
        for ((w, n) in learned) consider(w, 260.0 + n * 40.0)

        if (scored.isEmpty()) {
            // مطابقة مرنة: نفس الحرف الأول والأخير وحروف الكلمة كلها ضمن المسار
            val set = trace.toSet()
            for ((i, w) in vocab.withIndex()) {
                val nw = collapse(norm(w))
                if (nw.length >= 2 && nw[0] == first && nw[nw.length - 1] == last && nw.all { it in set })
                    scored[w] = 400.0 - i * 0.2
            }
        }
        return scored.entries.sortedByDescending { it.value }.take(max).map { it.key }
    }
}
