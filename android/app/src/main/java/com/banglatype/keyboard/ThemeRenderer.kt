package com.banglatype.keyboard

import android.content.Context
import android.graphics.*
import java.io.File
import java.io.FileOutputStream

object ThemeRenderer {
    fun renderScene(scene: String, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val sky = when (scene) {
            "aurora" -> intArrayOf(0xFF021B24.toInt(), 0xFF0D9488.toInt(), 0xFF064E3B.toInt())
            "coast" -> intArrayOf(0xFF0284C7.toInt(), 0xFF2DD4BF.toInt(), 0xFFE7C896.toInt())
            else -> intArrayOf(0xFF1E1B4B.toInt(), 0xFFBE123C.toInt(), 0xFFF97316.toInt())
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), sky, null, Shader.TileMode.CLAMP)
        })
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        if (scene == "sunset" || scene == "aurora") {
            p.color = if (scene == "sunset") 0x88FDE047.toInt() else 0x55A7F3D0
            c.drawCircle(w * 0.68f, h * 0.34f, minOf(w, h) * 0.16f, p)
        }
        p.color = if (scene == "coast") 0x88FFFFFF.toInt() else 0xCC090D16.toInt()
        val mtn = Path().apply {
            moveTo(0f, h.toFloat()); lineTo(0f, h * 0.68f)
            lineTo(w * 0.28f, h * 0.46f); lineTo(w * 0.56f, h * 0.66f)
            lineTo(w * 0.82f, h * 0.42f); lineTo(w.toFloat(), h * 0.62f)
            lineTo(w.toFloat(), h.toFloat()); close()
        }
        c.drawPath(mtn, p)
        return bmp
    }

    fun applyGalleryTheme(ctx: Context, item: GalleryTheme) {
        val prefs = ctx.getSharedPreferences("banglatype", Context.MODE_PRIVATE).edit()
            .putString("gallery_theme_id", item.id)
            .putInt("custom_bg_color", item.bg)
            .putInt("custom_key_color", item.key)
            .putInt("custom_func_color", item.func)
            .putInt("custom_text_color", item.text)
            .putInt("custom_hint_color", item.hint)
            .putInt("custom_bg_alpha", 100)
            .putInt("custom_key_alpha", 100)
            .putInt("custom_func_alpha", 100)
        if (item.scene.isNotEmpty()) {
            val bmp = renderScene(item.scene, 720, 480)
            FileOutputStream(File(ctx.filesDir, "custom_bg.jpg")).use {
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, it)
            }
            bmp.recycle()
            prefs.putString("theme", "photo")
        } else {
            prefs.putString("theme", "custom")
        }
        prefs.apply()
    }
}
