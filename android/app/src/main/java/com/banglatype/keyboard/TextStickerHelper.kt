package com.banglatype.keyboard

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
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

    fun renderBitmap(raw: String, style: StickerStyle, size: Int = 512): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val lines = raw.trim().ifEmpty { "বাংলা" }.split("\\s+".toRegex()).chunked(2).map { it.joinToString(" ") }.take(3)
        val textSize = (size * 0.24f / (lines.maxOf { it.length }.coerceAtLeast(4) / 4f)).coerceIn(52f, 128f)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.stroke; this.textSize = textSize; typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER; this.style = Paint.Style.STROKE; strokeWidth = textSize * 0.16f; strokeJoin = Paint.Join.ROUND
        }
        val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.fill; this.textSize = textSize; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        val lineH = textSize * 1.12f
        var y = (size - lineH * (lines.size - 1)) / 2f + textSize * 0.34f
        for (line in lines) {
            canvas.drawText(line, size / 2f, y, sp)
            if (!style.outlineOnly) canvas.drawText(line, size / 2f, y, fp)
            y += lineH
        }
        return bmp
    }

    fun sendSticker(ctx: Context, ic: InputConnection?, info: EditorInfo?, text: String, style: StickerStyle): Boolean {
        val file = File(File(ctx.cacheDir, "stickers").apply { mkdirs() }, "mukto_sticker.webp")
        val bmp = renderBitmap(text, style, 512)
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.WEBP, 90, it) }
        bmp.recycle()
        val uri = Uri.parse("content://${ctx.packageName}.fileprovider/mukto_sticker.webp")
        val mimes = info?.contentMimeTypes ?: emptyArray()
        val accepts = mimes.any { it == "image/webp" || it == "image/*" }
        if (ic != null && accepts && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val desc = ClipDescription("Mukto Text Sticker", arrayOf("image/webp"))
            if (ic.commitContent(InputContentInfo(uri, desc, null), InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)) return true
        }
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/webp"; putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(Intent.createChooser(share, "স্টিকার পাঠান").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
}
