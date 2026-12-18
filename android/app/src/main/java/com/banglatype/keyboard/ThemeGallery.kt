package com.banglatype.keyboard

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import java.io.File
import java.io.FileOutputStream

data class GalleryTheme(
    val id: String,
    val category: String,
    val colors: IntArray,
    val label: String = "Aa",
    val glowStroke: Int = 0
)

object ThemeGallery {
    val CATEGORIES = listOf("Default", "Colors", "Effects", "Patterns", "Landscapes")

    val ALL = listOf(
        GalleryTheme("def_auto", "Default", intArrayOf(0xFF2B2D30.toInt(), 0xFF9CA3AF.toInt())),
        GalleryTheme("def_dark", "Default", intArrayOf(0xFF0E1D1B.toInt(), 0xFF0E1D1B.toInt())),
        GalleryTheme("def_light", "Default", intArrayOf(0xFFECEFF1.toInt(), 0xFFECEFF1.toInt())),
        GalleryTheme("col_ice", "Colors", intArrayOf(0xFFF1F5F9.toInt(), 0xFFDBEAFE.toInt())),
        GalleryTheme("col_blue", "Colors", intArrayOf(0xFF1D4ED8.toInt(), 0xFF1E40AF.toInt())),
        GalleryTheme("col_slate", "Colors", intArrayOf(0xFF1E293B.toInt(), 0xFF0F172A.toInt())),
        GalleryTheme("col_rose", "Colors", intArrayOf(0xFFFFF1F2.toInt(), 0xFFFECDD3.toInt())),
        GalleryTheme("col_char", "Colors", intArrayOf(0xFF27272A.toInt(), 0xFF18181B.toInt())),
        GalleryTheme("col_navy", "Colors", intArrayOf(0xFF090D16.toInt(), 0xFF111827.toInt())),
        GalleryTheme("eff_amber", "Effects", intArrayOf(0xFF120C07.toInt(), 0xFF1C120A.toInt()), "q w e", 0xFFF59E0B.toInt()),
        GalleryTheme("eff_sky", "Effects", intArrayOf(0xFFE0ECFF.toInt(), 0xFFDBEAFE.toInt()), "q w e", 0xFF3B82F6.toInt()),
        GalleryTheme("eff_crimson", "Effects", intArrayOf(0xFF09090B.toInt(), 0xFF18080C.toInt()), "q w e", 0xFFEF4444.toInt()),
        GalleryTheme("pat_prism", "Patterns", intArrayOf(0xFF5B21B6.toInt(), 0xFF0D9488.toInt(), 0xFF4C1D95.toInt()), ""),
        GalleryTheme("pat_mint", "Patterns", intArrayOf(0xFF10B981.toInt(), 0xFF06B6D4.toInt()), ""),
        GalleryTheme("pat_cosmic", "Patterns", intArrayOf(0xFF1C1917.toInt(), 0xFF292524.toInt(), 0xFF0C0A09.toInt()), ""),
        GalleryTheme("lnd_aurora", "Landscapes", intArrayOf(0xFF042F2E.toInt(), 0xFF0E7490.toInt(), 0xFF083344.toInt()), ""),
        GalleryTheme("lnd_coast", "Landscapes", intArrayOf(0xFF0F766E.toInt(), 0xFF5EEAD4.toInt(), 0xFFD6B98C.toInt()), ""),
        GalleryTheme("lnd_sunset", "Landscapes", intArrayOf(0xFF1E1B4B.toInt(), 0xFFBE123C.toInt(), 0xFFF97316.toInt()), "")
    )

    fun cardDrawable(item: GalleryTheme, radiusPx: Float) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, item.colors).apply {
            cornerRadius = radiusPx
            if (item.glowStroke != 0) setStroke(3, item.glowStroke)
        }

    fun applyTheme(ctx: Context, item: GalleryTheme) {
        val bmp = Bitmap.createBitmap(720, 480, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val grad = LinearGradient(0f, 0f, 720f, 480f, item.colors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, 720f, 480f, Paint().apply { shader = grad })
        FileOutputStream(File(ctx.filesDir, "custom_bg.jpg")).use {
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, it)
        }
        bmp.recycle()
        ctx.getSharedPreferences("banglatype", Context.MODE_PRIVATE).edit()
            .putString("theme", "photo").putString("gallery_theme_id", item.id).apply()
    }
}
