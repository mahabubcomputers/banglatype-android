package com.banglatype.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class KeySpec(var normal: String, var shift: String)

object LayoutManager {
    const val BORNO = "borno"
    const val JATIYA = "jatiya"
    const val BIJOY = "bijoy"
    const val PHONETIC = "phonetic"
    const val ENGLISH = "english"

    val ALL_IDS = listOf(BIJOY, JATIYA, BORNO, PHONETIC, ENGLISH)

    fun label(id: String): String = when (id) {
        BIJOY -> "ক্লাসিক"
        JATIYA -> "জাতীয়"
        BORNO -> "বর্ণ"
        PHONETIC -> "ফোনেটিক"
        ENGLISH -> "English"
        else -> id
    }

    fun isBangla(id: String): Boolean = id != ENGLISH

    fun isLayoutEnabled(ctx: Context, id: String): Boolean {
        if (id == ENGLISH) return true
        val prefs = ctx.getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        return prefs.getBoolean("enable_layout_$id", true)
    }

    fun nextLayout(ctx: Context, current: String): String {
        val enabled = ALL_IDS.filter { isLayoutEnabled(ctx, it) }.ifEmpty { listOf(ENGLISH) }
        val idx = enabled.indexOf(current)
        return if (idx == -1) enabled.first() else enabled[(idx + 1) % enabled.size]
    }

    private fun defaultRows(id: String): List<List<KeySpec>> = when (id) {
        BORNO -> listOf(
            listOf(
                KeySpec("অ", "আ"), KeySpec("ই", "ঈ"), KeySpec("উ", "ঊ"), KeySpec("ঋ", "এ"), KeySpec("ঐ", "ও"),
                KeySpec("ঔ", "১"), KeySpec("২", "৩"), KeySpec("৪", "৫"), KeySpec("৬", "৭"), KeySpec("৮", "৯")
            ),
            listOf(
                KeySpec("ক", "খ"), KeySpec("গ", "ঘ"), KeySpec("ঙ", "চ"), KeySpec("ছ", "জ"), KeySpec("ঝ", "ঞ"),
                KeySpec("ট", "ঠ"), KeySpec("ড", "ঢ"), KeySpec("ণ", "ত"), KeySpec("থ", "দ"), KeySpec("ধ", "ন")
            ),
            listOf(
                KeySpec("প", "ফ"), KeySpec("ব", "ভ"), KeySpec("ম", "য"), KeySpec("র", "ল"), KeySpec("শ", "ষ"),
                KeySpec("স", "হ"), KeySpec("ড়", "ঢ়"), KeySpec("য়", "ৎ"), KeySpec("ং", "ঃ")
            ),
            listOf(
                KeySpec("া", "ি"), KeySpec("ী", "ু"), KeySpec("ূ", "ৃ"), KeySpec("ে", "ৈ"), KeySpec("ো", "ৌ"),
                KeySpec("্", "্য"), KeySpec("্র", "র্")
            )
        )
        JATIYA -> listOf(
            listOf(
                KeySpec("১", "1"), KeySpec("২", "2"), KeySpec("৩", "3"), KeySpec("৪", "4"), KeySpec("৫", "5"),
                KeySpec("৬", "6"), KeySpec("৭", "7"), KeySpec("৮", "8"), KeySpec("৯", "9"), KeySpec("০", "0")
            ),
            listOf(
                KeySpec("ঙ", "ং"), KeySpec("য", "য়"), KeySpec("ড", "ঢ"), KeySpec("প", "ফ"), KeySpec("ট", "ঠ"),
                KeySpec("চ", "ছ"), KeySpec("জ", "ঝ"), KeySpec("হ", "ঞ"), KeySpec("গ", "ঘ"), KeySpec("ড়", "ঢ়")
            ),
            listOf(
                KeySpec("ৃ", "ঋ"), KeySpec("ু", "উ"), KeySpec("ি", "ই"), KeySpec("া", "আ"), KeySpec("্", "অ"),
                KeySpec("ব", "ভ"), KeySpec("ক", "খ"), KeySpec("ত", "থ"), KeySpec("দ", "ধ")
            ),
            listOf(
                KeySpec("ু", "ঊ"), KeySpec("ো", "ও"), KeySpec("ে", "এ"), KeySpec("র", "ল"), KeySpec("ন", "ণ"),
                KeySpec("স", "ষ"), KeySpec("ম", "শ")
            )
        )
        BIJOY -> listOf(
            listOf(
                KeySpec("১", "!"), KeySpec("২", "@"), KeySpec("৩", "#"), KeySpec("৪", "৳"), KeySpec("৫", "%"),
                KeySpec("৬", "^"), KeySpec("৭", "&"), KeySpec("৮", "*"), KeySpec("৯", "("), KeySpec("০", ")")
            ),
            listOf(
                KeySpec("ঙ", "ং"), KeySpec("য", "\u09CDয"), KeySpec("ড", "ঢ"), KeySpec("প", "ফ"), KeySpec("ট", "ঠ"),
                KeySpec("চ", "ছ"), KeySpec("জ", "ঝ"), KeySpec("হ", "ঞ"), KeySpec("গ", "ঘ"), KeySpec("ড়", "ঢ়")
            ),
            listOf(
                KeySpec("ৃ", "ঋ"), KeySpec("ু", "উ"), KeySpec("ি", "ই"), KeySpec("া", "আ"), KeySpec("্", "অ"),
                KeySpec("ব", "ভ"), KeySpec("ক", "খ"), KeySpec("ত", "থ"), KeySpec("দ", "ধ")
            ),
            listOf(
                KeySpec("ৗ", "ঔ"), KeySpec("ো", "ও"), KeySpec("ে", "এ"), KeySpec("ল", "\u09CDল"), KeySpec("ন", "ণ"),
                KeySpec("স", "ষ"), KeySpec("ম", "শ")
            )
        )
        PHONETIC -> listOf(
            listOf(
                KeySpec("১", "1"), KeySpec("২", "2"), KeySpec("৩", "3"), KeySpec("৪", "4"), KeySpec("৫", "5"),
                KeySpec("৬", "6"), KeySpec("৭", "7"), KeySpec("৮", "8"), KeySpec("৯", "9"), KeySpec("০", "0")
            ),
            listOf(
                KeySpec("q", "Q"), KeySpec("w", "W"), KeySpec("e", "E"), KeySpec("r", "R"), KeySpec("t", "T"),
                KeySpec("y", "Y"), KeySpec("u", "U"), KeySpec("i", "I"), KeySpec("o", "O"), KeySpec("p", "P")
            ),
            listOf(
                KeySpec("a", "A"), KeySpec("s", "S"), KeySpec("d", "D"), KeySpec("f", "F"), KeySpec("g", "G"),
                KeySpec("h", "H"), KeySpec("j", "J"), KeySpec("k", "K"), KeySpec("l", "L")
            ),
            listOf(
                KeySpec("z", "Z"), KeySpec("x", "X"), KeySpec("c", "C"), KeySpec("v", "V"), KeySpec("b", "B"),
                KeySpec("n", "N"), KeySpec("m", "M")
            )
        )
        else -> listOf(
            listOf(
                KeySpec("1", "!"), KeySpec("2", "@"), KeySpec("3", "#"), KeySpec("4", "$"), KeySpec("5", "%"),
                KeySpec("6", "^"), KeySpec("7", "&"), KeySpec("8", "*"), KeySpec("9", "("), KeySpec("0", ")")
            ),
            listOf(
                KeySpec("q", "Q"), KeySpec("w", "W"), KeySpec("e", "E"), KeySpec("r", "R"), KeySpec("t", "T"),
                KeySpec("y", "Y"), KeySpec("u", "U"), KeySpec("i", "I"), KeySpec("o", "O"), KeySpec("p", "P")
            ),
            listOf(
                KeySpec("a", "A"), KeySpec("s", "S"), KeySpec("d", "D"), KeySpec("f", "F"), KeySpec("g", "G"),
                KeySpec("h", "H"), KeySpec("j", "J"), KeySpec("k", "K"), KeySpec("l", "L")
            ),
            listOf(
                KeySpec("z", "Z"), KeySpec("x", "X"), KeySpec("c", "C"), KeySpec("v", "V"), KeySpec("b", "B"),
                KeySpec("n", "N"), KeySpec("m", "M")
            )
        )
    }

    fun getLayout(ctx: Context, id: String): List<List<KeySpec>> {
        val prefs = ctx.getSharedPreferences("banglatype_layouts", Context.MODE_PRIVATE)
        val raw = prefs.getString(id, null) ?: return defaultRows(id)
        return try {
            val arr = JSONArray(raw)
            val rows = ArrayList<List<KeySpec>>()
            for (r in 0 until arr.length()) {
                val rArr = arr.getJSONArray(r)
                val keys = ArrayList<KeySpec>()
                for (k in 0 until rArr.length()) {
                    val obj = rArr.getJSONObject(k)
                    keys.add(KeySpec(obj.getString("n"), obj.getString("s")))
                }
                rows.add(keys)
            }
            rows
        } catch (e: Exception) {
            defaultRows(id)
        }
    }

    fun saveLayout(ctx: Context, id: String, rows: List<List<KeySpec>>) {
        val arr = JSONArray()
        for (row in rows) {
            val rArr = JSONArray()
            for (k in row) {
                val obj = JSONObject()
                obj.put("n", k.normal)
                obj.put("s", k.shift)
                rArr.put(obj)
            }
            arr.put(rArr)
        }
        ctx.getSharedPreferences("banglatype_layouts", Context.MODE_PRIVATE)
            .edit().putString(id, arr.toString()).apply()
    }

    fun resetLayout(ctx: Context, id: String) {
        ctx.getSharedPreferences("banglatype_layouts", Context.MODE_PRIVATE)
            .edit().remove(id).apply()
    }
}
