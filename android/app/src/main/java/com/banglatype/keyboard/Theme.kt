package com.banglatype.keyboard

import android.graphics.Color

data class Palette(
    val bg: Int,
    val key: Int,
    val keyDown: Int,
    val special: Int,
    val specialDown: Int,
    val text: Int,
    val hint: Int,
    val accent: Int
)

object Themes {
    val IDS = listOf("dark", "light", "green", "blue", "photo")
    val ALL = IDS

    fun label(id: String): String = when (id) {
        "dark" -> "ডার্ক"
        "light" -> "লাইট"
        "green" -> "সবুজ"
        "blue" -> "নীল"
        "photo" -> "কাস্টম ছবি"
        else -> id
    }

    fun palette(id: String, isNight: Boolean): Palette = when (id) {
        "light" -> Palette(
            bg = Color.parseColor("#ECEFF1"),
            key = Color.parseColor("#FFFFFF"),
            keyDown = Color.parseColor("#CFD8DC"),
            special = Color.parseColor("#CFD8DC"),
            specialDown = Color.parseColor("#B0BEC5"),
            text = Color.parseColor("#111827"),
            hint = Color.parseColor("#6B7280"),
            accent = Color.parseColor("#006A4E")
        )
        "green" -> Palette(
            bg = Color.parseColor("#062C22"),
            key = Color.parseColor("#0D4738"),
            keyDown = Color.parseColor("#166953"),
            special = Color.parseColor("#09362A"),
            specialDown = Color.parseColor("#115241"),
            text = Color.WHITE,
            hint = Color.parseColor("#A7F3D0"),
            accent = Color.parseColor("#34D399")
        )
        "blue" -> Palette(
            bg = Color.parseColor("#0F172A"),
            key = Color.parseColor("#1E293B"),
            keyDown = Color.parseColor("#334155"),
            special = Color.parseColor("#162032"),
            specialDown = Color.parseColor("#283548"),
            text = Color.WHITE,
            hint = Color.parseColor("#93C5FD"),
            accent = Color.parseColor("#38BDF8")
        )
        else -> Palette(
            bg = Color.parseColor("#18181B"),
            key = Color.parseColor("#27272A"),
            keyDown = Color.parseColor("#3F3F46"),
            special = Color.parseColor("#1F1F23"),
            specialDown = Color.parseColor("#323238"),
            text = Color.WHITE,
            hint = Color.parseColor("#A1A1AA"),
            accent = Color.parseColor("#4CC9A0")
        )
    }
}
