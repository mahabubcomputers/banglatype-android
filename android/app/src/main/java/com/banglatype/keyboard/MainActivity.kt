package com.banglatype.keyboard

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {

    private var status: TextView? = null
    private var photoStatus: TextView? = null
    private val PICK_IMAGE_REQ = 1001
    private val MIC_PERM_REQ = 1002

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(android.R.style.Theme_DeviceDefault_NoActionBar)
        super.onCreate(savedInstanceState)
        try {
            buildUi()
        } catch (t: Throwable) {
            val tv = TextView(this).apply {
                text = "App Error:\n${t.message}\n\n${t.stackTraceToString()}"
                textSize = 14f
                setTextColor(Color.RED)
                setPadding(30, 60, 30, 30)
            }
            setContentView(ScrollView(this).apply { addView(tv) })
        }
    }

    private fun buildUi() {
        val pad = dp(18)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        fun titleText(t: String, size: Float = 16f, color: Int = Color.parseColor("#1F2328")) =
            TextView(this).apply {
                text = t
                textSize = size
                setTextColor(color)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(12), 0, dp(4))
            }

        fun subText(t: String, color: Int = Color.parseColor("#667085")) =
            TextView(this).apply {
                text = t
                textSize = 13f
                setTextColor(color)
                setPadding(0, dp(2), 0, dp(6))
            }

        fun actionBtn(t: String, bgHex: String? = null, txtHex: String? = null, onClick: () -> Unit) = Button(this).apply {
            text = t
            transformationMethod = null
            if (bgHex != null) setBackgroundColor(Color.parseColor(bgHex))
            if (txtHex != null) setTextColor(Color.parseColor(txtHex))
            setOnClickListener { onClick() }
        }

        box.addView(titleText("মুক্ত বাংলা কিবোর্ড", 26f, Color.parseColor("#006A4E")))
        box.addView(subText("বর্ণ, জাতীয়, বিজয়, ফোনেটিক, English ও ভয়েস কিবোর্ড"))


        status = titleText("স্ট্যাটাস লোড হচ্ছে...", 15f)
        box.addView(status)

        box.addView(titleText("১. কিবোর্ড চালু ও নির্বাচন করুন"))
        box.addView(actionBtn("সেটিংস থেকে চালু করুন") {
            try {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            } catch (e: Exception) {
                Toast.makeText(this, "সেটিংস খোলা যায়নি", Toast.LENGTH_SHORT).show()
            }
        })
        box.addView(actionBtn("কিবোর্ড হিসেবে বেছে নিন") {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })

        box.addView(titleText("২. ভয়েস টাইপিং অনুমতি"))
        box.addView(actionBtn("মাইক্রোফোন পারমিশন দিন (🎤)") {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), MIC_PERM_REQ)
            } else {
                Toast.makeText(this, "মাইক্রোফোন পারমিশন চালু আছে!", Toast.LENGTH_SHORT).show()
            }
        })

        box.addView(titleText("৩. লিখে পরীক্ষা করুন"))
        box.addView(EditText(this).apply {
            hint = "এখানে ট্যাপ করে লিখে বা ভয়েস চেপে পরীক্ষা করুন..."
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
            minLines = 2
            gravity = Gravity.TOP
        })


        box.addView(titleText("৪. নিজের মতো লেআউট সাজান (Layout Editor)"))
        LayoutManager.ALL_IDS.forEach { layoutId ->
            box.addView(actionBtn("✏️  ${LayoutManager.label(layoutId)} লেআউট এডিট করুন") {
                openLayoutEditor(layoutId)
            })
        }
        box.addView(titleText("৫. থিম ও কাস্টম ছবি ব্যাকগ্রাউন্ড"))
        val prefs = getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val themeButtons = ArrayList<Pair<String, Button>>()

        fun refreshThemes() {
            val current = prefs.getString("theme", "dark") ?: "dark"
            themeButtons.forEach { (id, b) -> b.text = (if (id == current) "✔  " else "") + Themes.label(id) }
            val hasPhoto = File(filesDir, "custom_bg.jpg").exists()
            photoStatus?.text = if (current == "photo" && hasPhoto) "✔ কাস্টম ছবি থিম চালু আছে" else "গ্যালারি থেকে নিজের ছবি কিবোর্ডে সেট করুন"
        }

        Themes.IDS.forEach { id ->
            val p = Themes.palette(id, night)
            val b = Button(this).apply {
                transformationMethod = null
                setBackgroundColor(p.key)
                setTextColor(p.text)
                setOnClickListener { prefs.edit().putString("theme", id).apply(); refreshThemes() }
            }
            themeButtons.add(id to b)
            box.addView(b)
        }

        photoStatus = subText("")
        box.addView(photoStatus)
        box.addView(actionBtn("🖼️  গ্যালারি থেকে ছবি বেছে নিন", "#1B1C1E", "#FFFFFF") {
            val pick = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(Intent.createChooser(pick, "ছবি বেছে নিন"), PICK_IMAGE_REQ)
        })
        refreshThemes()

        box.addView(titleText("ডেভেলপার"))
        box.addView(subText("Md. Mahabubur Rahman\nmahabubcomputers@gmail.com"))

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.WHITE)
            fitsSystemWindows = true
            addView(box)
        }
        setContentView(scroll)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQ && resultCode == RESULT_OK && data?.data != null) {
            try {
                val uri: Uri = data.data!!
                val inputStream = contentResolver.openInputStream(uri)
                val original = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (original != null) {
                    val scaled = Bitmap.createScaledBitmap(original, 720, 480, true)
                    val outFile = File(filesDir, "custom_bg.jpg")
                    FileOutputStream(outFile).use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    getSharedPreferences("banglatype", Context.MODE_PRIVATE)
                        .edit().putString("theme", "photo").apply()
                    photoStatus?.text = "✔ কাস্টম ছবি সেভ হয়েছে! কিবোর্ড খুললেই দেখা যাবে।"
                    Toast.makeText(this, "কিবোর্ডে ছবি যুক্ত হয়েছে!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this, "ছবি সেভ করা যায়নি: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openLayoutEditor(layoutId: String) {
        val rows = LayoutManager.getLayout(this, layoutId).map { r -> r.map { it.copy() } }
        val scroll = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }

        val inputs = ArrayList<Triple<KeySpec, EditText, EditText>>()

        rows.forEachIndexed { rIdx, row ->
            val header = TextView(this).apply {
                text = "সারি ${rIdx + 1} (মূল অক্ষর  |  Shift অক্ষর)"
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(4))
            }
            container.addView(header)

            row.forEach { spec ->
                val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                val etNormal = EditText(this).apply {
                    setText(spec.normal)
                    hint = "মূল"
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                val etShift = EditText(this).apply {
                    setText(spec.shift)
                    hint = "Shift"
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                line.addView(etNormal)
                line.addView(etShift)
                container.addView(line)
                inputs.add(Triple(spec, etNormal, etShift))
            }
        }
        scroll.addView(container)

        AlertDialog.Builder(this)
            .setTitle("${LayoutManager.label(layoutId)} লেআউট এডিট")
            .setView(scroll)
            .setPositiveButton("সেভ করুন") { _, _ ->
                inputs.forEach { (spec, etN, etS) ->
                    spec.normal = etN.text.toString().ifEmpty { spec.normal }
                    spec.shift = etS.text.toString().ifEmpty { spec.shift }
                }
                LayoutManager.saveLayout(this, layoutId, rows)
                Toast.makeText(this, "লেআউট সেভ হয়েছে!", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("ডিফল্ট রিসেট") { _, _ ->
                LayoutManager.resetLayout(this, layoutId)
                Toast.makeText(this, "আগের ডিফল্ট লেআউটে ফিরে গেছে!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("বাতিল", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        try {
            val ids = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_INPUT_METHODS) ?: ""
            val on = ids.contains(packageName)
            status?.text = if (on) "✔ কিবোর্ড চালু আছে" else "⚠ কিবোর্ড এখনও চালু হয়নি"
            status?.setTextColor(Color.parseColor(if (on) "#006A4E" else "#B42318"))
        } catch (e: Exception) {
            status?.text = "সেটিংস থেকে কিবোর্ড চালু করুন"
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
}
