package com.banglatype.keyboard

import kotlin.math.pow

/** Colours of the keyboard. Plain data, so it can be unit-tested without Android. */
data class Palette(
    val id: String, val label: String,
    val bg: Int, val key: Int, val keyDown: Int, val special: Int, val specialDown: Int,
    val text: Int, val hint: Int, val accent: Int
)

object Themes {
    const val SYSTEM = "system"
    val IDS = listOf(SYSTEM, "light", "dark", "amoled", "green", "blue")

    private fun c(argb: Long) = argb.toInt()

    val PALETTES: Map<String, Palette> = mapOf(
        "light" to Palette("light", "Light", c(0xFFE4E7EB), c(0xFFFFFFFF), c(0xFFC9CED6), c(0xFFCBD0D8), c(0xFFAEB4BE),
            c(0xFF1F2328), c(0xFF566070), c(0xFF006A4E)),
        "dark" to Palette("dark", "Dark", c(0xFF1B1B1D), c(0xFF3A3A3C), c(0xFF55555A), c(0xFF2A2A2C), c(0xFF44444A),
            c(0xFFF2F2F2), c(0xFFA3A9B0), c(0xFF4CC9A0)),
        "amoled" to Palette("amoled", "AMOLED black", c(0xFF000000), c(0xFF1C1C1E), c(0xFF3A3A3C), c(0xFF111113), c(0xFF2C2C2E),
            c(0xFFFFFFFF), c(0xFFA3A9B0), c(0xFF4CC9A0)),
        "green" to Palette("green", "Green (Bangladesh)", c(0xFFDCEFE5), c(0xFFFFFFFF), c(0xFFB9E3CE), c(0xFFA9D6BF), c(0xFF8CC4A8),
            c(0xFF12241C), c(0xFF3F5A4C), c(0xFF006A4E)),
        "blue" to Palette("blue", "Blue", c(0xFFE3ECF8), c(0xFFFFFFFF), c(0xFFC2D6F2), c(0xFFB8CBE6), c(0xFF9DB6DA),
            c(0xFF14202E), c(0xFF43546A), c(0xFF1D4ED8))
    )

    fun label(id: String) = if (id == SYSTEM) "Follow phone" else PALETTES[id]?.label ?: id

    /** "system" follows the phone's light/dark setting. Unknown ids fall back to light. */
    fun palette(id: String, systemDark: Boolean): Palette =
        PALETTES[if (id == SYSTEM) (if (systemDark) "dark" else "light") else id] ?: PALETTES.getValue("light")

    private fun luminance(argb: Int): Double {
        fun lin(v: Int): Double {
            val c = v / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin((argb shr 16) and 0xFF) + 0.7152 * lin((argb shr 8) and 0xFF) + 0.0722 * lin(argb and 0xFF)
    }

    /** WCAG contrast ratio (4.5 or more is comfortable for text). */
    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }
}
