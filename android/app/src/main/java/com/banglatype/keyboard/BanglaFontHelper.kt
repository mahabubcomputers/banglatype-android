package com.banglatype.keyboard

import android.content.Context
import android.graphics.Typeface

data class BanglaFontItem(val id: String, val label: String, val assetPath: String?)

object BanglaFontHelper {
    val ITEMS = listOf(
        BanglaFontItem("default", "অভ্র ডিফল্ট", "fonts/noto_sans_bengali.ttf"),
        BanglaFontItem("solaiman", "সোলাইমান লিপি", "fonts/solaimanlipi.ttf"),
        BanglaFontItem("kalpurush", "কালপুরুষ", "fonts/kalpurush.ttf"),
        BanglaFontItem("hind", "হিন্দ শিলিগুড়ি", "fonts/hind_siliguri.ttf"),
        BanglaFontItem("serif", "নোটো সেরিফ", "fonts/noto_serif_bengali.ttf")
    )

    private val cache = HashMap<String, Typeface>()

    fun getTypeface(ctx: Context, index: Int): Typeface {
        val item = ITEMS.getOrElse(index) { ITEMS[0] }
        cache[item.id]?.let { return it }
        val tf = try {
            if (item.assetPath != null) Typeface.createFromAsset(ctx.assets, item.assetPath)
            else Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }
        cache[item.id] = tf
        return tf
    }
}
