package com.banglatype.keyboard

import android.content.ClipDescription
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

data class StickerStyle(val fill: Int, val stroke: Int, val outlineOnly: Boolean = false)

object TextStickerHelper {
    val STYLES = listOf(
        StickerStyle(Color.WHITE, Color.BLACK),
        StickerStyle(Color.parseColor("#FF2E88"), Color.parseColor("#111111")),
        StickerStyle(Color.parseColor("#0A192F"), Color.parseColor("#38BDF8"), outlineOnly = true),
        StickerStyle(Color.parseColor("#FACC15"), Color.parseColor("#1F2937")),
        StickerStyle(Color.parseColor("#4ADE80"), Color.parseColor("#064E3B")),
        StickerStyle(Color.parseColor("#C084FC"), Color.parseColor("#2E1065"))
    )

    fun renderBitmap(raw: String, style: StickerStyle, tf: Typeface = Typeface.DEFAULT_BOLD, size: Int = 512): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val text = raw.trim().ifEmpty { "বাংলা" }
        val lines = text.split("\\s+".toRegex()).chunked(2).map { it.joinToString(" ") }.take(3)
        val maxLen = lines.maxOf { it.length }.coerceAtLeast(4)
        val textSize = (size * 0.24f / (maxLen / 4f)).coerceIn(52f, 128f)
        val boldTf = Typeface.create(tf, Typeface.BOLD)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.stroke; this.textSize = textSize; typeface = boldTf
            textAlign = Paint.Align.CENTER; this.style = Paint.Style.STROKE
            strokeWidth = textSize * 0.16f; strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.fill; this.textSize = textSize; typeface = boldTf
            textAlign = Paint.Align.CENTER; this.style = Paint.Style.FILL
        }

        val lineH = textSize * 1.12f
        var y = (size - lineH * (lines.size - 1)) / 2f + textSize * 0.34f
        for (line in lines) {
            canvas.drawText(line, size / 2f, y, strokePaint)
            if (!style.outlineOnly) canvas.drawText(line, size / 2f, y, fillPaint)
            y += lineH
        }
        return bmp
    }

    fun sendSticker(ctx: Context, ic: InputConnection?, text: String, style: StickerStyle, banglaFontIdx: Int): Boolean {
        if (ic == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        val dir = File(ctx.cacheDir, "stickers").apply { mkdirs() }
        val file = File(dir, "mukto_sticker.webp")
        val tf = BanglaFontHelper.getTypeface(ctx, banglaFontIdx)
        val bmp = renderBitmap(text, style, tf, 512)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.WEBP, 90, it) }
        bmp.recycle()
        val uri: Uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val desc = ClipDescription("Mukto Text Sticker", arrayOf("image/webp"))
        return ic.commitContent(InputContentInfo(uri, desc, null), InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)
    }
}
