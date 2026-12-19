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
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {

    private var statusBadge: TextView? = null
    private var photoStatus: TextView? = null
    private lateinit var contentContainer: FrameLayout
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

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun buildUi() {
        val prefs = getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        val isBn = (prefs.getString("app_lang", "bn") ?: "bn") == "bn"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F4F7F5"))
            fitsSystemWindows = true
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(18), dp(14), dp(18), dp(12))
            elevation = 4f
        }
        topBar.addView(TextView(this).apply {
            text = if (isBn) "মুক্ত বাংলা কিবোর্ড" else "Mukto Bangla Keyboard"
            textSize = 20f
            setTextColor(Color.parseColor("#006A4E"))
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        topBar.addView(TextView(this).apply {
            text = if (isBn) "EN" else "বাংলা"
            textSize = 13f
            setTextColor(Color.parseColor("#006A4E"))
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = roundBg("#E6F4F1", 16)
            setOnClickListener {
                prefs.edit().putString("app_lang", if (isBn) "en" else "bn").apply()
                recreate()
            }
        })
        root.addView(topBar)

        contentContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(contentContainer)

        // Bottom Navigation
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            elevation = 12f
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }
        bottomNav.addView(navTab(if (isBn) "হোম ও সেটআপ" else "Home") { showHomeTab() })
        bottomNav.addView(navTab(if (isBn) "থিম" else "Themes") { 
    private fun showThemesTab() {
        contentContainer.removeAllViews()
        val prefs = getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(24))
        }
        box.addView(sectionTitle("তৈরি করা থিমগুলো"))
        box.addView(cardBox().apply {
            setBackgroundColor(Color.parseColor("#E5E7EB"))
            gravity = Gravity.CENTER; minimumHeight = dp(96)
            addView(TextView(this@MainActivity).apply {
                text = "+\nথিম তৈরি করুন"; textSize = 15f
                gravity = Gravity.CENTER; setTextColor(Color.parseColor("#111827"))
            })
            setOnClickListener {
                ThemeCreatorDialog.show(this@MainActivity, {
                    val pick = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
                    startActivityForResult(Intent.createChooser(pick, "ছবি বেছে নিন"), PICK_IMAGE_REQ)
                }) { showThemesTab() }
            }
        })
        val selectedId = prefs.getString("gallery_theme_id", "") ?: ""
        listOf("কালার থিম", "আরও থিম", "Landscapes").forEach { sec ->
            box.addView(sectionTitle(sec).apply { setPadding(0, dp(12), 0, dp(6)) })
            ThemeGallery.ALL.filter { it.section == sec }.chunked(2).forEach { pair ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (i in 0 until 2) {
                    val item = pair.getOrNull(i)
                    val col = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply {
                            setMargins(dp(4), dp(4), dp(4), dp(8))
                        }
                    }
                    if (item != null) {
                        val card = FrameLayout(this).apply {
                            layoutParams = LinearLayout.LayoutParams(-1, dp(96))
                            background = if (item.scene.isNotEmpty()) {
                                android.graphics.drawable.BitmapDrawable(
                                    resources, ThemeRenderer.renderScene(item.scene, 360, 200)
                                )
                            } else {
                                GradientDrawable().apply {
                                    cornerRadius = dp(12).toFloat(); setColor(item.bg)
                                }
                            }
                            setOnClickListener {
                                ThemeRenderer.applyGalleryTheme(this@MainActivity, item)
                                showThemesTab()
                            }
                        }
                        if (item.scene.isEmpty()) {
                            card.addView(TextView(this).apply {
                                text = "y   u   i   o   p\ng   h   j   k   l"
                                textSize = 11f; gravity = Gravity.CENTER
                                setTextColor(item.text); rotation = -24f
                                background = GradientDrawable().apply {
                                    cornerRadius = dp(8).toFloat(); setColor(item.key)
                                }
                                setPadding(dp(12), dp(8), dp(12), dp(8))
                            })
                        }
                        col.addView(card)
                        col.addView(TextView(this).apply {
                            text = (if (item.id == selectedId) "✓ " else "") + item.title
                            textSize = 12f; gravity = Gravity.CENTER
                            setTextColor(Color.parseColor("#111827"))
                            setPadding(0, dp(4), 0, 0)
                        })
                    }
                    row.addView(col)
                }
                box.addView(row)
            }
        }
        contentContainer.addView(ScrollView(this).apply { addView(box) })
    }

 })
        bottomNav.addView(navTab(if (isBn) "সেটিংস" else "Settings") { showSettingsTab() })
        root.addView(bottomNav)

        setContentView(root)
        showHomeTab()
    }

    private fun updateStatus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val selected = current?.startsWith(packageName) == true
        statusBadge?.apply {
            text = when {
                enabled && selected -> "● কিবোর্ড সক্রিয় আছে (ব্যবহারের জন্য প্রস্তুত)"
                enabled -> "● চালু আছে, এখন ২নং বাটনে চেপে সিলেক্ট করুন"
                else -> "● নিষ্ক্রিয় (প্রথমে ১নং বাটনে চেপে চালু করুন)"
            }
            setTextColor(if (enabled && selected) Color.parseColor("#059669") else Color.parseColor("#D97706"))
        }
    }

    private fun showHomeTab() {
        contentContainer.removeAllViews()
        val prefs = getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(24))
        }

        // Card 1: 4-Step Setup & Test
        val setupCard = cardBox()
        statusBadge = TextView(this).apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, dp(10))
        }
        updateStatus()
        setupCard.addView(statusBadge)

        val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnRow.addView(pillBtn("১. চালু করুন", "#006A4E", "#FFFFFF", 1f) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }.apply { (layoutParams as LinearLayout.LayoutParams).rightMargin = dp(8) })
        btnRow.addView(pillBtn("২. সিলেক্ট করুন", "#1F2937", "#FFFFFF", 1f) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        setupCard.addView(btnRow)

        setupCard.addView(pillBtn("🎤 ভয়েস টাইপিং অনুমতি দিন", "#E6F4F1", "#006A4E", 0f) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), MIC_PERM_REQ)
            } else {
                Toast.makeText(this, "মাইক্রোফোন অনুমতি চালু আছে!", Toast.LENGTH_SHORT).show()
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        })

        setupCard.addView(EditText(this).apply {
            hint = "এখানে ট্যাপ করে লিখে পরীক্ষা করুন..."
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
            background = roundBg("#F3F4F6", 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(10)
            }
        })
        box.addView(setupCard)

        // Card 2: বাংলা লেখার পদ্ধতি পছন্দ করুন
        val layoutCard = cardBox()
        layoutCard.addView(sectionTitle("৩. বাংলা লেখার পদ্ধতি পছন্দ করুন"))
        layoutCard.addView(subLabel("কিবোর্ডে যে লেআউটগুলো রাখতে চান সেগুলো চালু রাখুন:"))

        val banglaLayouts = listOf(LayoutManager.BIJOY, LayoutManager.JATIYA, LayoutManager.BORNO, LayoutManager.PHONETIC)
        banglaLayouts.forEach { id ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            row.addView(TextView(this).apply {
                text = LayoutManager.label(id)
                textSize = 15f
                setTextColor(Color.parseColor("#111827"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = "✏️ এডিট"
                textSize = 12f
                setTextColor(Color.parseColor("#006A4E"))
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = roundBg("#E6F4F1", 10)
                setOnClickListener { openLayoutEditor(id) }
            })
            row.addView(Switch(this).apply {
                isChecked = prefs.getBoolean("enable_layout_$id", true)
                setPadding(dp(10), 0, 0, 0)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean("enable_layout_$id", checked).apply()
                }
            })
            layoutCard.addView(row)
        }
        box.addView(layoutCard)

        // Privacy Card
        val privCard = cardBox()
        privCard.addView(sectionTitle("🛡️ আপনার ডাটা ১০০% নিরাপদ"))
        privCard.addView(subLabel("মুক্ত বাংলা কিবোর্ড আপনার লেখা কোনো পাসওয়ার্ড বা ব্যক্তিগত তথ্য সংগ্রহ করে না। সবকিছু আপনার ফোনেই অফলাইনে সুরক্ষিত থাকে।"))
        box.addView(privCard)

        contentContainer.addView(ScrollView(this).apply { addView(box) })
    }

    private fun showThemesTab() {
        contentContainer.removeAllViews()
        val prefs = getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(24))
        }
        box.addView(toggleCard(
            "Show key borders (কী বর্ডার)",
            "বাটনের চারপাশে স্পষ্ট বর্ডার দেখাবে",
            prefs.getBoolean("show_key_borders", true)
        ) { prefs.edit().putBoolean("show_key_borders", it).apply() })

        val addCard = cardBox().apply {
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = dp(14).toFloat()
                setStroke(dp(2), Color.parseColor("#006A4E"), dp(6).toFloat(), dp(4).toFloat())
            }
            setOnClickListener {
                val pick = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE)
                }
                startActivityForResult(Intent.createChooser(pick, "ছবি বেছে নিন"), PICK_IMAGE_REQ)
            }
        }
        addCard.addView(sectionTitle("+ Add Photo (গ্যালারি থেকে ছবি দিন)"))
        photoStatus = subLabel(
            if (prefs.getString("theme", "dark") == "photo") "✔ কাস্টম ছবি/গ্যালারি থিম চালু আছে"
            else "নিজের ছবি কিবোর্ড ব্যাকগ্রাউন্ডে সেট করুন"
        )
        addCard.addView(photoStatus)
        box.addView(addCard)

        val selectedId = prefs.getString("gallery_theme_id", "") ?: ""
        ThemeGallery.CATEGORIES.forEach { cat ->
            box.addView(sectionTitle(cat).apply { setPadding(dp(2), dp(10), 0, dp(6)) })
            val items = ThemeGallery.ALL.filter { it.category == cat }
            items.chunked(3).forEach { rowItems ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (i in 0 until 3) {
                    val item = rowItems.getOrNull(i)
                    val tile = TextView(this).apply {
                        text = if (item == null) "" else if (item.id == selectedId) "✓" else item.label
                        textSize = if (item?.id == selectedId) 22f else 13f
                        gravity = Gravity.CENTER
                        setTextColor(if (item?.id == "def_light" || item?.id == "col_ice" || item?.id == "col_rose" || item?.id == "eff_sky") Color.BLACK else Color.WHITE)
                        if (item != null) {
                            background = ThemeGallery.cardDrawable(item, dp(12).toFloat())
                            setOnClickListener {
                                ThemeGallery.applyTheme(this@MainActivity, item)
                                showThemesTab()
                            }
                        }
                        layoutParams = LinearLayout.LayoutParams(0, dp(72), 1f).apply {
                            setMargins(dp(3), dp(3), dp(3), dp(3))
                        }
                    }
                    row.addView(tile)
                }
                box.addView(row)
            }
        }
        contentContainer.addView(ScrollView(this).apply { addView(box) })
    }

private fun showSettingsTab() {
contentContainer.removeAllViews()
val prefs = getSharedPreferences("banglatype", Context.MODE_PRIVATE)
val root = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(dp(16), dp(12), dp(16), dp(12))
}
val searchBox = EditText(this).apply {
hint = "🔍 সেটিংস খুঁজুন / Search settings..."
setTextColor(Color.BLACK)
setHintTextColor(Color.GRAY)
background = roundBg("#FFFFFF", 20)
setPadding(dp(14), dp(10), dp(14), dp(10))
}
root.addView(searchBox)
val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
val items = mutableListOf<Pair<String, View>>()
fun addHeader(t: String) {
listBox.addView(TextView(this).apply {
text = t
textSize = 14f
setTextColor(Color.parseColor("#006A4E"))
setTypeface(null, Typeface.BOLD)
setPadding(dp(4), dp(14), dp(4), dp(6))
})
}
fun addSetting(title: String, desc: String, key: String, def: Boolean) {
val v = toggleCard(title, desc, prefs.getBoolean(key, def)) {
prefs.edit().putBoolean(key, it).apply()
}
listBox.addView(v)
items.add("$title $desc".lowercase() to v)
}
addHeader("Typing & Suggestions (টাইপিং)")
addSetting("Bangla predictions", "টাইপ করার সাথে সাথে পূর্ণ শব্দ সাজেশন দেখাবে", "bangla_predictions", true)
addSetting("Auto capitalization", "ইংরেজি বাক্যের প্রথম অক্ষর বড় হাতের হবে", "auto_caps", true)
addSetting("Double-space full stop", "পরপর দুইবার স্পেস চাপলে ফুলস্টপ (.) বসবে", "double_space_dot", true)
addSetting("Key pop-up", "কী চাপলে অক্ষরের বড় প্রিভিউ দেখাবে", "key_popup", true)
addHeader("Numbers, Symbols & Privacy")
addSetting("Bangla numbers default", "নাম্বার কি-প্যাডে ১২৩৪৫ ডিফল্ট থাকবে", "bangla_numbers_default", true)
addSetting("Set দাড়ি (।) as default", "বাংলা মোডে এক চাপেই দাড়ি বসবে", "dari_default", true)
addSetting("Incognito mode (গোপন মোড)", "নতুন শব্দ ডিকশনারিতে সেভ হবে না", "incognito_mode", false)
val aboutCard = cardBox()
aboutCard.addView(sectionTitle("ডেভেলপার পরিচিতি"))
aboutCard.addView(subLabel("Md. Mahabubur Rahman\nmahabubcomputers@gmail.com\nভার্সন ১.০ • সম্পূর্ণ বিজ্ঞাপনমুক্ত"))
listBox.addView(aboutCard)
searchBox.addTextChangedListener(object : TextWatcher {
override fun afterTextChanged(s: Editable?) {
val q = s.toString().trim().lowercase()
items.forEach { (txt, v) -> v.visibility = if (q.isEmpty() || txt.contains(q)) View.VISIBLE else View.GONE }
}
override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
})
root.addView(ScrollView(this).apply {
layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(8) }
addView(listBox)
})
contentContainer.addView(root)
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
FileOutputStream(outFile).use { out -> scaled.compress(Bitmap.CompressFormat.JPEG, 85, out) }
getSharedPreferences("banglatype", Context.MODE_PRIVATE).edit().putString("theme", "photo").apply()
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
setPadding(dp(12), dp(12), dp(12), dp(12))
}
rows.forEachIndexed { rIdx, row ->
container.addView(TextView(this).apply {
text = "সারি ${rIdx + 1}"
setTypeface(null, Typeface.BOLD)
setPadding(0, dp(8), 0, dp(4))
})
row.forEach { key ->
val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
val nEdit = EditText(this).apply {
setText(key.normal)
hint = "Normal"
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
}
val sEdit = EditText(this).apply {
setText(key.shift)
hint = "Shift"
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
}
nEdit.addTextChangedListener(object : TextWatcher {
override fun afterTextChanged(s: Editable?) { key.normal = s.toString() }
override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
})
sEdit.addTextChangedListener(object : TextWatcher {
override fun afterTextChanged(s: Editable?) { key.shift = s.toString() }
override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
})
line.addView(nEdit)
line.addView(sEdit)
container.addView(line)
}
}
scroll.addView(container)
AlertDialog.Builder(this)
.setTitle("${LayoutManager.label(layoutId)} লেআউট এডিটর")
.setView(scroll)
.setPositiveButton("সেভ করুন") { _, _ ->
LayoutManager.saveLayout(this, layoutId, rows)
Toast.makeText(this, "লেআউট সেভ হয়েছে!", Toast.LENGTH_SHORT).show()
}
.setNeutralButton("রিসেট") { _, _ ->
LayoutManager.resetLayout(this, layoutId)
Toast.makeText(this, "ডিফল্ট লেআউট ফিরিয়ে আনা হয়েছে", Toast.LENGTH_SHORT).show()
}
.setNegativeButton("বাতিল", null)
.show()
}
private fun cardBox() = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
background = roundBg("#FFFFFF", 14)
setPadding(dp(16), dp(14), dp(16), dp(14))
elevation = 2f
layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
bottomMargin = dp(12)
}
}
private fun toggleCard(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit): LinearLayout {
val card = cardBox()
val row = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
}
val col = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
}
col.addView(sectionTitle(title))
col.addView(subLabel(desc))
row.addView(col)
row.addView(Switch(this).apply {
isChecked = checked
setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
})
card.addView(row)
return card
}
private fun sectionTitle(t: String) = TextView(this).apply {
text = t
textSize = 15f
setTextColor(Color.parseColor("#111827"))
setTypeface(null, Typeface.BOLD)
}
private fun subLabel(t: String) = TextView(this).apply {
text = t
textSize = 12f
setTextColor(Color.parseColor("#6B7280"))
}
private fun navTab(t: String, onClick: () -> Unit) = TextView(this).apply {
text = t
textSize = 14f
gravity = Gravity.CENTER
setTextColor(Color.parseColor("#006A4E"))
setTypeface(null, Typeface.BOLD)
setPadding(0, dp(6), 0, dp(6))
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener { onClick() }
}
private fun pillBtn(t: String, bg: String, fg: String, weight: Float, onClick: () -> Unit) = Button(this).apply {
text = t
transformationMethod = null
setTextColor(Color.parseColor(fg))
background = roundBg(bg, 10)
if (weight > 0f) layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)
setOnClickListener { onClick() }
}
private fun roundBg(hex: String, radiusDp: Int) = GradientDrawable().apply {
setColor(Color.parseColor(hex))
cornerRadius = dp(radiusDp).toFloat()
}
private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
