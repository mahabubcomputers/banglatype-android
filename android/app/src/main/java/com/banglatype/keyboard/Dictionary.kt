package com.banglatype.keyboard

import org.json.JSONObject
import java.io.File

/**
 * Word suggestions: a bundled starter list plus words learned from the user's typing.
 * Learned words are kept only in the app's private storage ([file]); nothing leaves the phone.
 */
class Dictionary(bundledWords: List<String>, private val file: File? = null) {

    private val bundled: List<String> = bundledWords.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    private val user = HashMap<String, Int>()
    private var dirty = false

    init {
        try {
            if (file != null && file.exists()) {
                val o = JSONObject(file.readText(Charsets.UTF_8))
                for (k in o.keys()) user[k] = o.getInt(k)
            }
        } catch (e: Exception) {
            user.clear()
        }
    }

    fun lookup(prefix: String, n: Int = 5): List<String> {
        if (prefix.isEmpty()) return emptyList()
        val score = LinkedHashMap<String, Int>()
        for ((w, c) in user) if (w.startsWith(prefix) && w != prefix) score[w] = 1000 + c
        for (w in bundled) if (w.startsWith(prefix) && w != prefix && w !in score) score[w] = 0
        return score.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.length })
            .take(n)
            .map { it.key }
    }

    fun learn(word: String) {
        val w = word.trim { it in STRIP }
        if (w.length in 2..40 && w.any { it in '\u0980'..'\u09FF' }) {
            user[w] = (user[w] ?: 0) + 1
            dirty = true
        }
    }

    fun clearUser() {
        user.clear()
        dirty = true
        save()
    }

    fun save() {
        if (!dirty || file == null) return
        try {
            file.writeText(JSONObject(user as Map<*, *>).toString(), Charsets.UTF_8)
            dirty = false
        } catch (e: Exception) {
            // ignore: suggestions are a convenience only
        }
    }

    private companion object {
        const val STRIP = " \t\r\n।,.;:!?\"'()[]{}-–‘’“”"
    }
}
