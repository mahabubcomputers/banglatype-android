package com.banglatype.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class KeySpec(
    var normal: String,
    var shift: String,
    var normalHint: String = "",
    var shiftHint: String = ""
)

object LayoutManager {
    const val BORNO = "borno"
    const val JATIYA = "jatiya"
    const val BIJOY = "bijoy"
    const val PHONETIC = "phonetic"
    const val ENGLISH = "english"
    private const val LAYOUT_VERSION = 3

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
        return ctx.getSharedPreferences("banglatype", Context.MODE_PRIVATE)
            .getBoolean("enable_layout_$id", true)
    }

    fun nextLayout(ctx: Context, current: String): String {
        val enabled = ALL_IDS.filter { isLayoutEnabled(ctx, it) }.ifEmpty { listOf(ENGLISH) }
        val idx = enabled.indexOf(current)
        return if (idx == -1) enabled.first() else enabled[(idx + 1) % enabled.size]
    }

    private fun bornoRows(): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("অ", "আ"), KeySpec("ই", "ঈ"), KeySpec("উ", "ঊ"), KeySpec("ঋ", "এ"), KeySpec("ঐ", "ও"),
            KeySpec("ঔ", "১"), KeySpec("২", "৩"), KeySpec("৪", "৫"), KeySpec("৬", "৭"), KeySpec("৮", "৯", "০", "০")
        ),
        listOf(
            KeySpec("ক", "খ"), KeySpec("গ", "ঘ"), KeySpec("ঙ", "চ"), KeySpec("ছ", "জ"), KeySpec("ঝ", "ঞ"),
            KeySpec("ট", "ঠ"), KeySpec("ড", "ঢ"), KeySpec("ণ", "ত"), KeySpec("থ", "দ"), KeySpec("ধ", "ন")
        ),
        listOf(
            KeySpec("প", "ফ"), KeySpec("ব", "ভ"), KeySpec("ম", "য"), KeySpec("র", "ল"), KeySpec("শ", "ষ"),
            KeySpec("স", "হ"), KeySpec("ড়", "ঢ়"), KeySpec("য়", "ৎ"), KeySpec("ং", "ঃ", "ঁ", "ঁ")
        ),
        listOf(
            KeySpec("া", "ি"), KeySpec("ী", "ু"), KeySpec("ূ", "ৃ"), KeySpec("ে", "ৈ"), KeySpec("ো", "ৌ"),
            KeySpec("্", "্য"), KeySpec("্র", "র্")
        )
    )
    private fun jatiyaRows(): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("১", "1"), KeySpec("২", "2"), KeySpec("৩", "3"), KeySpec("৪", "4"), KeySpec("৫", "5"),
            KeySpec("৬", "6"), KeySpec("৭", "7"), KeySpec("৮", "8"), KeySpec("৯", "9"), KeySpec("০", "0")
        ),
        listOf(
            KeySpec("ঙ", "ং", "ং"), KeySpec("য", "য়", "য়"), KeySpec("ড", "ঢ", "ঢ"),
            KeySpec("প", "ফ", "ফ"), KeySpec("ট", "ঠ", "ঠ"), KeySpec("চ", "ছ", "ছ"),
            KeySpec("জ", "ঝ", "ঝ"), KeySpec("হ", "ঞ", "ঞ"), KeySpec("গ", "ঘ", "ঘ"),
            KeySpec("ড়", "ঢ়", "ঢ়")
        ),
        listOf(
            KeySpec("ৃ", "র্", "ঋ"), KeySpec("ু", "ূ", "উ", "ঊ"), KeySpec("ি", "ী", "ই", "ঈ"),
            KeySpec("া", "অ", "আ"), KeySpec("্", "ঁ"), KeySpec("ব", "ভ", "ভ"),
            KeySpec("ক", "খ", "খ"), KeySpec("ত", "থ", "থ", "ৎ"), KeySpec("দ", "ধ", "ধ", "ঃ")
        ),
        listOf(
            KeySpec("্র", "্য", "্য", "্র্য"), KeySpec("ো", "ৌ", "ও", "ঔ"), KeySpec("ে", "ৈ", "এ", "ঐ"),
            KeySpec("র", "ল", "ল"), KeySpec("ন", "ণ", "ণ"), KeySpec("স", "ষ", "ষ"),
            KeySpec("ম", "শ", "শ")
        )
    )

    private fun bijoyRows(): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("১", "!"), KeySpec("২", "@"), KeySpec("৩", "#"), KeySpec("৪", "৳"), KeySpec("৫", "%"),
            KeySpec("৬", "^"), KeySpec("৭", "&"), KeySpec("৮", "*"), KeySpec("৯", "("), KeySpec("০", ")")
        ),
        listOf(
            KeySpec("ঙ", "ং", "ঁ", "ঃ"), KeySpec("য", "\u09CDয"), KeySpec("ড", "ঢ"),
            KeySpec("প", "ফ"), KeySpec("ট", "ঠ"), KeySpec("চ", "ছ"),
            KeySpec("জ", "ঝ"), KeySpec("হ", "ঞ"), KeySpec("গ", "ঘ"), KeySpec("ড়", "ঢ়")
        ),
        listOf(
            KeySpec("ৃ", "ঋ", "", "র্"), KeySpec("ু", "ূ", "উ", "ঊ"), KeySpec("ি", "ী", "ই", "ঈ"),
            KeySpec("া", "অ", "আ"), KeySpec("্", "।"), KeySpec("ব", "ভ"),
            KeySpec("ক", "খ"), KeySpec("ত", "থ", "", "ৎ"), KeySpec("দ", "ধ")
        ),
        listOf(
            KeySpec("\u09CDর", "\u09CDয", "ৗ", "ঔ"), KeySpec("ো", "ৌ", "ও", "ঔ"), KeySpec("ে", "ৈ", "এ", "ঐ"),
            KeySpec("র", "ল"), KeySpec("ন", "ণ"), KeySpec("স", "ষ"), KeySpec("ম", "শ")
        )
    )

    private fun alphaRows(bnDigits: Boolean): List<List<KeySpec>> = listOf(
        if (bnDigits) listOf(
            KeySpec("১", "1"), KeySpec("২", "2"), KeySpec("৩", "3"), KeySpec("৪", "4"), KeySpec("৫", "5"),
            KeySpec("৬", "6"), KeySpec("৭", "7"), KeySpec("৮", "8"), KeySpec("৯", "9"), KeySpec("০", "0")
        ) else listOf(
            KeySpec("1", "!"), KeySpec("2", "@"), KeySpec("3", "#"), KeySpec("4", "$"), KeySpec("5", "%"),
            KeySpec("6", "^"), KeySpec("7", "&"), KeySpec("8", "*"), KeySpec("9", "("), KeySpec("0", ")")
        ),
        listOf("q","w","e","r","t","y","u","i","o","p").map { KeySpec(it, it.uppercase()) },
        listOf("a","s","d","f","g","h","j","k","l").map { KeySpec(it, it.uppercase()) },
        listOf("z","x","c","v","b","n","m").map { KeySpec(it, it.uppercase()) }
    )

    fun getLayout(ctx: Context, id: String): List<List<KeySpec>> {
        val prefs = ctx.getSharedPreferences("banglatype_layouts", Context.MODE_PRIVATE)
        if (prefs.getInt("layout_version", 1) < LAYOUT_VERSION) {
            prefs.edit().clear().putInt("layout_version", LAYOUT_VERSION).apply()
        }
        val raw = prefs.getString(id, null) ?: return defaultRows(id)
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { r ->
                val rArr = arr.getJSONArray(r)
                List(rArr.length()) { k ->
                    val o = rArr.getJSONObject(k)
                    KeySpec(o.getString("n"), o.getString("s"), o.optString("nh", ""), o.optString("sh", ""))
                }
            }
        } catch (_: Exception) { defaultRows(id) }
    }

    private fun defaultRows(id: String) = when (id) {
        BORNO -> bornoRows(); JATIYA -> jatiyaRows(); BIJOY -> bijoyRows()
        PHONETIC -> alphaRows(true); else -> alphaRows(false)
    }

    fun saveLayout(ctx: Context, id: String, rows: List<List<KeySpec>>) {
        val arr = JSONArray()
        rows.forEach { row ->
            val rArr = JSONArray()
            row.forEach { k ->
                rArr.put(JSONObject().put("n", k.normal).put("s", k.shift).put("nh", k.normalHint).put("sh", k.shiftHint))
            }
            arr.put(rArr)
        }
        ctx.getSharedPreferences("banglatype_layouts", Context.MODE_PRIVATE).edit().putString(id, arr.toString()).apply()
    }

    fun resetLayout(ctx: Context, id: String) {
        ctx.getSharedPreferences("banglatype_layouts", Context.MODE_PRIVATE).edit().remove(id).apply()
    }
}
