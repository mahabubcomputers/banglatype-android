package com.banglatype.keyboard

import android.content.Context
import android.graphics.*
import java.io.File
import java.io.FileOutputStream

data class GalleryTheme(
    val id: String,
    val title: String,
    val section: String,
    val bg: Int,
    val key: Int,
    val func: Int,
    val text: Int,
    val hint: Int = 0xFF9CA3AF.toInt(),
    val scene: String = ""
)

object ThemeGallery {
    val ALL = listOf(
        GalleryTheme("dark_night", "Dark Night", "কালার থিম", 0xFF0A0A0A.toInt(), 0xFF1A1A1A.toInt(), 0xFF111111.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("greenery", "Greenery", "কালার থিম", 0xFF0D260D.toInt(), 0xFF4CAF50.toInt(), 0xFF2E7D32.toInt(), 0xFF062106.toInt()),
        GalleryTheme("aqua_sky", "Aqua Sky", "কালার থিম", 0xFFD9F3FA.toInt(), 0xFF81D4FA.toInt(), 0xFF00838F.toInt(), 0xFF083344.toInt()),
        GalleryTheme("light_ocean", "Light Ocean", "কালার থিম", 0xFFE3F2FD.toInt(), 0xFFFFFFFF.toInt(), 0xFF0288D1.toInt(), 0xFF0F172A.toInt()),
        GalleryTheme("pastel_leaves", "Pastel Leaves", "কালার থিম", 0xFFE8F5E9.toInt(), 0xFFA5D6A7.toInt(), 0xFF00897B.toInt(), 0xFF1B4332.toInt()),
        GalleryTheme("rose_quartz", "Rose Quartz", "কালার থিম", 0xFFFCE4EC.toInt(), 0xFFF48FB1.toInt(), 0xFFE57373.toInt(), 0xFF4A1525.toInt()),
        GalleryTheme("minty_fresh", "Minty Fresh", "কালার থিম", 0xFFE0F2F1.toInt(), 0xFF80CBC4.toInt(), 0xFF00897B.toInt(), 0xFF00363A.toInt()),
        GalleryTheme("deep_teal", "Deep Teal", "কালার থিম", 0xFF004D40.toInt(), 0xFF80CBC4.toInt(), 0xFF00695C.toInt(), 0xFF00251A.toInt()),
        GalleryTheme("purple_haze", "Purple Haze", "কালার থিম", 0xFF4A148C.toInt(), 0xFFF3E5F5.toInt(), 0xFF311B92.toInt(), 0xFF2E1065.toInt()),
        GalleryTheme("lavender_dream", "Lavender Dream", "কালার থিম", 0xFF9FA8DA.toInt(), 0xFF5C6BC0.toInt(), 0xFFFFFFFF.toInt(), 0xFF1E1B4B.toInt()),
        GalleryTheme("blue_lagoon", "Blue Lagoon", "কালার থিম", 0xFF1A237E.toInt(), 0xFF3949AB.toInt(), 0xFF03A9F4.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("orchid_bloom", "Orchid Bloom", "কালার থিম", 0xFF4A148C.toInt(), 0xFF7B1FA2.toInt(), 0xFFCE93D8.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("midnight_plum", "Midnight Plum", "কালার থিম", 0xFF1A1A1D.toInt(), 0xFF6A1B9A.toInt(), 0xFFCE93D8.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("oceanic_elegance", "Oceanic Elegance", "কালার থিম", 0xFF121617.toInt(), 0xFF004D40.toInt(), 0xFF00897B.toInt(), 0xFFE0F2F1.toInt()),
        GalleryTheme("midnight_aqua", "Elegant Midnight Aqua", "কালার থিম", 0xFF050505.toInt(), 0xFF18181B.toInt(), 0xFF00BFA5.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("twilight_blossom", "Twilight Blossom", "কালার থিম", 0xFF09090B.toInt(), 0xFF1C1917.toInt(), 0xFFF48FB1.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("mystic_magenta", "Mystic Magenta", "কালার থিম", 0xFF09090B.toInt(), 0xFFE91E63.toInt(), 0xFF1F1F23.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("black_pearl", "Black Pearl", "আরও থিম", 0xFF08080A.toInt(), 0xFF141418.toInt(), 0xFF0E0E12.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("admiral_black", "Admiral Black", "আরও থিম", 0xFF0D47A1.toInt(), 0xFF15181C.toInt(), 0xFF1976D2.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("dark_fossil", "Dark Fossil", "আরও থিম", 0xFFEFEBE0.toInt(), 0xFF3E3B32.toInt(), 0xFF2B2923.toInt(), 0xFFF5F5DC.toInt()),
        GalleryTheme("aventurine_light", "Aventurine Light", "আরও থিম", 0xFF2E7D6B.toInt(), 0xFF3B9A83.toInt(), 0xFF1F5C4E.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("seaweed_green", "Seaweed Green", "আরও থিম", 0xFF263229.toInt(), 0xFF344538.toInt(), 0xFF1B241D.toInt(), 0xFFE8F5E9.toInt()),
        GalleryTheme("ivory_white", "Ivory White", "আরও থিম", 0xFFF5F5F0.toInt(), 0xFFFFFFFF.toInt(), 0xFFE0E0D8.toInt(), 0xFF1F2937.toInt()),
        GalleryTheme("shiny_black", "Shiny Black", "আরও থিম", 0xFF1C1C1E.toInt(), 0xFF2C2C2E.toInt(), 0xFF141416.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("moonstruck_blue", "Moonstruck Blue", "আরও থিম", 0xFF0A192F.toInt(), 0xFF112240.toInt(), 0xFF1D3557.toInt(), 0xFFE6F1FF.toInt()),
        GalleryTheme("midnight_black", "Midnight Black", "আরও থিম", 0xFF050507.toInt(), 0xFF111115.toInt(), 0xFF0A0A0D.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("midnight_green", "Midnight Green", "আরও থিম", 0xFF0B1F1A.toInt(), 0xFF14332B.toInt(), 0xFF0E2620.toInt(), 0xFFD1FAE5.toInt()),
        GalleryTheme("sour_grape", "Sour Grape", "আরও থিম", 0xFF6A1B9A.toInt(), 0xFF8E24AA.toInt(), 0xFF4A148C.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("peachy_marble", "Peachy Marble", "আরও থিম", 0xFFC25E6D.toInt(), 0xFFD97987.toInt(), 0xFF9E4452.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("aquamarine", "Aquamarine", "আরও থিম", 0xFF2E86AB.toInt(), 0xFF439EC4.toInt(), 0xFF1E6584.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("ridmik_blue", "Ridmik Blue", "আরও থিম", 0xFF0D6EFD.toInt(), 0xFF2B82FF.toInt(), 0xFF0852C4.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("only_pink", "Only Pink", "আরও থিম", 0xFFD81B60.toInt(), 0xFFEC407A.toInt(), 0xFFAD1457.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("matte_black", "Matte Black", "আরও থিম", 0xFF121212.toInt(), 0xFF222222.toInt(), 0xFF181818.toInt(), 0xFFFFFFFF.toInt()),
        GalleryTheme("lnd_aurora", "Aurora Hills", "Landscapes", 0xFF042F2E.toInt(), 0x990F2928.toInt(), 0xCC06201F.toInt(), 0xFFFFFFFF.toInt(), scene = "aurora"),
        GalleryTheme("lnd_coast", "Ocean Coast", "Landscapes", 0xFF0F766E.toInt(), 0x990D3B3E.toInt(), 0xCC09292B.toInt(), 0xFFFFFFFF.toInt(), scene = "coast"),
        GalleryTheme("lnd_sunset", "Mountain Sunset", "Landscapes", 0xFF1E1B4B.toInt(), 0x992E1A36.toInt(), 0xCC1B1024.toInt(), 0xFFFFFFFF.toInt(), scene = "sunset")
    )
}
