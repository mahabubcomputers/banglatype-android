package com.banglatype.keyboard

import org.json.JSONObject

/**
 * Kotlin port of engine.py (same layout JSON files).
 *
 * Keeps the Latin keys typed since the last word break in [buf] and re-renders the whole
 * word into [out] after every key. The keyboard shows [out] as the "composing" text.
 *
 * Supports both layout types: "phonetic" and "fixed" (pre-base kar reordering, Bijoy-style
 * reph placement, compose rules).
 */
class Engine(layout: JSONObject, private val nukta: String? = null) {   // nukta: "single" | "separate" | null

    private class Tok(val kind: Char, val a: String, val b: String)

    private val phonetic = layout.optString("type", "phonetic") == "phonetic"
    private val autoConjunct = layout.optBoolean("auto_conjunct", true)
    private val rephAfter = layout.optBoolean("reph_after", false)

    private val compose: List<Pair<String, String>>
    private val table = HashMap<String, Tok>()
    private val fixedMap = HashMap<String, String>()
    private val afterC = HashMap<String, String>()
    private val maxLen: Int
    private val alphabet: Set<Char>

    /** Latin keys typed in the current word. */
    var buf: String = ""
        private set

    /** Bangla text for the current word. */
    var out: String = ""
        private set

    init {
        val comp = ArrayList<Pair<String, String>>()
        layout.optJSONObject("compose")?.let { o -> for (k in o.keys()) comp.add(k to o.getString(k)) }
        compose = comp.sortedByDescending { it.first.length }

        if (phonetic) {
            layout.optJSONObject("consonants")?.let { o ->
                for (k in o.keys()) table[k] = Tok('C', o.getString(k), "")
            }
            layout.optJSONObject("vowels")?.let { o ->
                for (k in o.keys()) {
                    val a = o.getJSONArray(k)                       // [kar form, full form]
                    table[k] = Tok('V', a.getString(0), a.getString(1))
                }
            }
            layout.optJSONObject("others")?.let { o ->
                for (k in o.keys()) table[k] = Tok('S', o.getString(k), "")
            }
            layout.optJSONObject("phala")?.let { o ->
                for (k in o.keys()) table[k] = Tok('P', o.getString(k), "")
            }
            layout.optJSONObject("after_consonant")?.let { o ->
                for (k in o.keys()) afterC[k] = o.getString(k)
            }
            maxLen = table.keys.maxOfOrNull { it.length } ?: 1
            alphabet = table.keys.flatMap { it.toList() }.toSet()
        } else {
            layout.optJSONObject("map")?.let { o ->
                for (k in o.keys()) fixedMap[k] = o.getString(k)
            }
            maxLen = 1
            alphabet = fixedMap.keys.flatMap { it.toList() }.toSet()
        }
    }

    fun reset() {
        buf = ""
        out = ""
    }

    /** True if the key belongs to the layout (and was added to the word); false if it is a word break. */
    fun feed(ch: Char): Boolean {
        if (ch !in alphabet) {
            reset()
            return false
        }
        if (buf.length >= MAX_BUF) reset()
        buf += ch
        out = render()
        return true
    }

    /** Removes the last typed Latin key. False if the word is already empty. */
    fun backspace(): Boolean {
        if (buf.isEmpty()) return false
        buf = buf.dropLast(1)
        out = render()
        return true
    }

    // ---------------------------------------------------------------------

    private fun render(): String {
        var s = if (phonetic) renderPhonetic(buf) else renderFixed(buf)
        for ((k, v) in compose) s = s.replace(k, v)
        return convertNukta(s)
    }

    /** ড় ঢ় য় as one code point ("single") or base + nukta ("separate"). */
    private fun convertNukta(text: String): String {
        var s = text
        when (nukta) {
            "single" -> for ((a, b) in NUKTA_PAIRS) s = s.replace(a, b)
            "separate" -> for ((a, b) in NUKTA_PAIRS) s = s.replace(b, a)
        }
        return s
    }

    private fun renderPhonetic(s: String): String {
        val res = StringBuilder()
        var prev = ' '                                   // C consonant, V vowel, O inherent o, Y phala, S sign, X other
        var i = 0
        while (i < s.length) {
            var tok: Tok? = null
            var key = ""
            var n = minOf(maxLen, s.length - i)
            while (n > 0) {                              // longest match first
                val t = s.substring(i, i + n)
                val e = table[t]
                if (e != null) { tok = e; key = t; break }
                n--
            }
            if (tok == null) {
                res.append(s[i]); prev = 'X'; i++
                continue
            }
            i += n
            if (prev == 'C' && afterC.containsKey(key)) {   // y / w right after a consonant
                res.append(afterC[key]); prev = 'Y'
                continue
            }
            when (tok.kind) {
                'C' -> {
                    if (prev == 'C' && autoConjunct) res.append(HASANTA)
                    res.append(tok.a); prev = 'C'
                }
                'V' -> if (prev == 'C' || prev == 'Y') {
                    res.append(tok.a)
                    prev = if (tok.a.isEmpty()) 'O' else 'V'
                } else {
                    res.append(tok.b); prev = 'V'
                }
                'P' -> { res.append(tok.a); prev = 'Y' }
                else -> { res.append(tok.a); prev = 'S' }
            }
        }
        return res.toString()
    }

    private fun renderFixed(s: String): String {
        val sb = StringBuilder()
        for (c in s) {
            val t = fixedMap[c.toString()]
            when {
                t == null -> sb.append(c)
                rephAfter && t == RA_HASANTA -> sb.append(REPH_MARK)
                else -> sb.append(t)
            }
        }
        val seq = sb.toString()

        val res = ArrayList<Char>()
        var pending: Char? = null
        var inCl = false
        var clStart = -1
        var i = 0
        val n = seq.length

        // Bijoy: reph is typed AFTER the consonant it sits on; move it in front of that cluster.
        fun putReph() {
            if (clStart < 0) {
                res.add(RA); res.add(HASANTA)
            } else {
                res.add(clStart, HASANTA); res.add(clStart, RA)
            }
        }

        while (i < n) {
            val c = seq[i]
            val p = pending
            if (c == REPH_MARK && (p == null || inCl)) {
                putReph(); i++
            } else if (p == null) {
                val afterHas = res.isNotEmpty() && res.last() == HASANTA
                if (c in PRE_KARS && !afterHas) {            // "্ি" etc. is a stand-alone vowel (compose rules)
                    pending = c; inCl = false
                } else {
                    if (isConsonant(c) && !afterHas) clStart = res.size
                    res.add(c)
                }
                i++
            } else if (isConsonant(c) && (!inCl || res.last() == HASANTA)) {
                if (!inCl) clStart = res.size
                res.add(c); inCl = true; i++
            } else if (c == NUKTA && inCl && res.last() != HASANTA) {
                res.add(c); i++                              // nukta belongs to its consonant: kar goes after it
            } else if (c == HASANTA && inCl && res.last() != HASANTA) {
                val next = if (i + 1 < n) seq[i + 1] else null
                if (next != null && isConsonant(next)) {
                    res.add(c); i++                          // conjunct: ক + ্ + ষ
                } else {                                     // hasanta + kar = stand-alone vowel (compose rule):
                    res.add(p); pending = null               // the pending kar belongs to the cluster BEFORE it
                }
            } else {                                         // cluster ended: put the pre-base kar after it
                if (inCl && p == '\u09C7' && (c == '\u09BE' || c == '\u09D7')) {
                    res.add(if (c == '\u09BE') '\u09CB' else '\u09CC')   // ে+া=ো, ে+ৗ=ৌ
                    i++
                } else {
                    res.add(p)
                }
                pending = null
            }
        }
        pending?.let { res.add(it) }
        return res.joinToString("")
    }

    private fun isConsonant(c: Char) =
        c in '\u0995'..'\u09B9' || c == '\u09DC' || c == '\u09DD' || c == '\u09DF' || c == '\u09CE'

    companion object {
        const val MAX_BUF = 48
        private const val HASANTA = '\u09CD'
        private const val NUKTA = '\u09BC'                  // য় ড় ঢ় = base + nukta
        private const val RA = '\u09B0'
        private const val RA_HASANTA = "\u09B0\u09CD"
        private const val REPH_MARK = '\uE000'
        private val NUKTA_PAIRS = listOf("\u09A1\u09BC" to "\u09DC", "\u09A2\u09BC" to "\u09DD", "\u09AF\u09BC" to "\u09DF")
        private val PRE_KARS = setOf('\u09BF', '\u09C7', '\u09C8')   // ি ে ৈ
    }
}
