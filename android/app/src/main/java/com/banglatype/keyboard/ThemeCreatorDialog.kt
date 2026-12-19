package com.banglatype.keyboard

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

object ThemeCreatorDialog {
    private val SWATCHES = intArrayOf(
        Color.WHITE, Color.BLACK, 0xFFB71C1C.toInt(), 0xFFD81B60.toInt(),
        0xFF6A1B9A.toInt(), 0xFF311B92.toInt(), 0xFF1A237E.toInt(), 0xFF0D47A1.toInt()
    )

    fun show(act: Activity, onPickPhoto: () -> Unit, onSaved: () -> Unit) {
        val prefs = act.getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        var bgCol = prefs.getInt("custom_bg_color", 0xFF212121.toInt())
        var keyCol = prefs.getInt("custom_key_color", 0xFF424242.toInt())
        var textCol = prefs.getInt("custom_text_color", Color.WHITE)
        var hintCol = prefs.getInt("custom_hint_color", 0xFFBDBDBD.toInt())
        var funcCol = prefs.getInt("custom_func_color", 0xFF303030.toInt())
        var bgAlpha = prefs.getInt("custom_bg_alpha", 100)
        var keyAlpha = prefs.getInt("custom_key_alpha", 100)
        var funcAlpha = prefs.getInt("custom_func_alpha", 100)
        var tab = 0
        val dlg = Dialog(act, android.R.style.Theme_DeviceDefault_Light_NoActionBar_Fullscreen)
        val root = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        val preview = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setPadding(14, 18, 14, 18) }
        val controls = LinearLayout(act).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 16, 28, 28) }
        fun drawPreview() {
            preview.removeAllViews(); preview.setBackgroundColor(Color.argb(bgAlpha * 255 / 100, Color.red(bgCol), Color.green(bgCol), Color.blue(bgCol)))
            listOf(listOf("q","w","e","r","t","y","u","i","o","p"), listOf("a","s","d","f","g","h","j","k","l")).forEach { r ->
                val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
                r.forEach { k ->
                    row.addView(TextView(act).apply {
                        text = k; textSize = 15f; gravity = Gravity.CENTER; setTextColor(textCol)
                        background = GradientDrawable().apply { cornerRadius = 10f; setColor(Color.argb(keyAlpha * 255 / 100, Color.red(keyCol), Color.green(keyCol), Color.blue(keyCol))) }
                        layoutParams = LinearLayout.LayoutParams(0, 74, 1f).apply { setMargins(4, 4, 4, 4) }
                    })
                }
                preview.addView(row)
            }
            preview.addView(TextView(act).apply {
                text = "↵"; gravity = Gravity.CENTER; setTextColor(textCol)
                background = GradientDrawable().apply { cornerRadius = 10f; setColor(Color.argb(funcAlpha * 255 / 100, Color.red(funcCol), Color.green(funcCol), Color.blue(funcCol))) }
                layoutParams = LinearLayout.LayoutParams(120, 68).apply { gravity = Gravity.END; topMargin = 6 }
            })
        }
        fun swatchRow(title: String, onPick: (Int) -> Unit) {
            controls.addView(TextView(act).apply { text = title; textSize = 13f; setTextColor(0xFF374151.toInt()); setPadding(0, 14, 0, 8) })
            val row = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
            SWATCHES.forEach { col ->
                row.addView(View(act).apply {
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(col); setStroke(2, 0xFFCBD5E1.toInt()) }
                    layoutParams = LinearLayout.LayoutParams(68, 68).apply { rightMargin = 14 }
                    setOnClickListener { onPick(col); drawPreview() }
                })
            }
            controls.addView(HorizontalScrollView(act).apply { addView(row) })
        }
        fun alphaBar(title: String, cur: Int, onSet: (Int) -> Unit) {
            val lbl = TextView(act).apply { text = "$title ($cur%)"; textSize = 13f; setPadding(0, 18, 0, 4) }
            controls.addView(lbl)
            controls.addView(SeekBar(act).apply {
                max = 100; progress = cur
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) { val v = p.coerceAtLeast(15); onSet(v); lbl.text = "$title ($v%)"; drawPreview() }
                    override fun onStartTrackingTouch(s: SeekBar?) {}; override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            })
        }
        fun drawControls() {
            controls.removeAllViews()
            when (tab) {
                0 -> {
                    swatchRow("ব্যাকগ্রাউন্ড রঙ") { bgCol = it }
                    controls.addView(Button(act).apply { text = "গ্যালারি থেকে ছবি বাছাই করুন"; setOnClickListener { onPickPhoto() } })
                    alphaBar("ব্যাকগ্রাউন্ড উজ্জ্বলতা", bgAlpha) { bgAlpha = it }
                }
                1 -> { swatchRow("বাটন ব্যাকগ্রাউন্ড") { keyCol = it }; swatchRow("কী লেখার রঙ") { textCol = it }; swatchRow("কী হিন্ট রঙ") { hintCol = it }; alphaBar("বাটন উজ্জ্বলতা", keyAlpha) { keyAlpha = it } }
                2 -> { swatchRow("সাজেশন ব্যাকগ্রাউন্ড") { funcCol = it }; swatchRow("সাজেশন লেখার রঙ") { textCol = it } }
                else -> { swatchRow("ফাংশনাল বাটন ব্যাকগ্রাউন্ড") { funcCol = it }; swatchRow("ফাংশনাল বাটন লেখার রঙ") { textCol = it }; alphaBar("ফাংশনাল বাটন উজ্জ্বলতা", funcAlpha) { funcAlpha = it } }
            }
        }
        val top = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(24, 24, 24, 16) }
        top.addView(TextView(act).apply { text = "←"; textSize = 22f; setPadding(0, 0, 24, 0); setOnClickListener { dlg.dismiss() } })
        top.addView(TextView(act).apply { text = "নতুন থিম"; textSize = 18f; setTypeface(null, Typeface.BOLD); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        top.addView(TextView(act).apply {
            text = "সেভ করুন"; textSize = 15f; setTextColor(0xFF00897B.toInt()); setTypeface(null, Typeface.BOLD)
            setOnClickListener {
                prefs.edit().putString("theme", "custom").putInt("custom_bg_color", bgCol).putInt("custom_key_color", keyCol)
                    .putInt("custom_text_color", textCol).putInt("custom_hint_color", hintCol).putInt("custom_func_color", funcCol)
                    .putInt("custom_bg_alpha", bgAlpha).putInt("custom_key_alpha", keyAlpha).putInt("custom_func_alpha", funcAlpha).apply()
                onSaved(); dlg.dismiss()
            }
        })
        val tabs = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL; setPadding(12, 12, 12, 8) }
        listOf("ব্যাকগ্রাউন্ড", "বাটন", "সাজেশন", "ফাংশনাল বাটন").forEachIndexed { i, t ->
            tabs.addView(TextView(act).apply { text = t; textSize = 12f; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f); setOnClickListener { tab = i; drawControls() } })
        }
        root.addView(top); root.addView(preview); root.addView(tabs); root.addView(ScrollView(act).apply { addView(controls) })
        drawPreview(); drawControls(); dlg.setContentView(root); dlg.show()
    }
}
