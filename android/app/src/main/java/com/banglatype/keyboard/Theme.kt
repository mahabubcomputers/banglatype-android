package com.banglatype.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object ThemeImageHelper {

    private const val THEME_IMAGE_NAME = "custom_keyboard_bg.jpg"

    fun saveOptimizedThemeImage(context: Context, imageUri: Uri): Boolean {
        return try {
            val contentResolver = context.contentResolver
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            options.inSampleSize = calculateInSampleSize(options, 1080, 600)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.RGB_565

            val scaledBitmap = contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return false

            val file = File(context.filesDir, THEME_IMAGE_NAME)
            FileOutputStream(file).use { out ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            scaledBitmap.recycle()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun loadThemeDrawable(context: Context): Drawable? {
        val file = File(context.filesDir, THEME_IMAGE_NAME)
        if (!file.exists()) return null
        return try {
            val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            if (bitmap != null) BitmapDrawable(context.resources, bitmap) else null
        } catch (e: Exception) {
            null
        }
    }

    fun clearCustomTheme(context: Context) {
        val file = File(context.filesDir, THEME_IMAGE_NAME)
        if (file.exists()) file.delete()
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
