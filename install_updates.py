import os

files = {}

# 1. Avro Shift Off Icon
files["android/app/src/main/res/drawable/ic_shift_off.xml"] = '''<vector xmlns:android="http://android.com"
    android:width="32dp"
    android:height="32dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#00000000"
        android:strokeColor="#FFFFFF"
        android:strokeWidth="2.4"
        android:strokeLineJoin="miter"
        android:pathData="M12,4.5 L3.5,13.5 H8.2 V19.5 H15.8 V13.5 H20.5 Z" />
</vector>
'''

# 2. Avro Shift On Icon
files["android/app/src/main/res/drawable/ic_shift_on.xml"] = '''<vector xmlns:android="http://android.com"
    android:width="32dp"
    android:height="32dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M12,3.5 L2.5,13.5 H7.8 V20.5 H16.2 V13.5 H21.5 Z" />
</vector>
'''

# 3. Avro Enter Icon
files["android/app/src/main/res/drawable/ic_enter_avro.xml"] = '''<vector xmlns:android="http://android.com"
    android:width="30dp"
    android:height="30dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FFFFFF"
        android:pathData="M19,7v4H6.83l3.58,-3.59L9,6l-6,6l6,6l1.41,-1.41L6.83,13H21V7H19z" />
</vector>
'''

# 4. Classic Layout with Fixed 'ল'
files["android/app/src/main/java/com/banglatype/keyboard/layouts/ClassicLayout.kt"] = '''package com.banglatype.keyboard.layouts

data class KeyData(
    val normal: String,
    val shift: String,
    val hint: String = ""
)

object ClassicLayout {
    val row1 = listOf(
        KeyData("ঙ", "ং", "১"), KeyData("য", "য়", "২"), KeyData("ড", "ঢ", "৩"),
        KeyData("প", "ফ", "৪"), KeyData("ট", "ঠ", "৫"), KeyData("চ", "ছ", "৬"),
        KeyData("জ", "ঝ", "৭"), KeyData("হ", "ঞ", "৮"), KeyData("গ", "ঘ", "৯"),
        KeyData("ড়", "ঢ়", "০")
    )

    val row2 = listOf(
        KeyData("ৃ", "র্"), KeyData("ু", "ূ"), KeyData("ি", "ী"),
        KeyData("া", "অ"), KeyData("্", "।"), KeyData("ব", "ভ"),
        KeyData("ক", "খ"), KeyData("ত", "থ"), KeyData("দ", "ধ")
    )

    val row3 = listOf(
        KeyData("্র", "্য"), KeyData("ও", "ঔ"), KeyData("ে", "ৈ"),
        KeyData("ল", "্ল"), KeyData("ন", "ণ"), KeyData("স", "ষ"),
        KeyData("ম", "শ")
    )
}
'''

# 5. Stylish Unicode Font Manager
files["android/app/src/main/java/com/banglatype/keyboard/utils/StylishFontManager.kt"] = '''package com.banglatype.keyboard.utils

enum class FontStyle(val displayName: String) {
    NORMAL("Normal"),
    MEDIEVAL("𝔐𝔢𝔡𝔦𝔢𝔳𝔞𝔩"),
    GUMMY("🄶🅄🄼🄼🅈"),
    LILAC("𝓁𝒾𝓁𝒶𝒸"),
    UNDERLINE("U̲n̲d̲e̲r̲l̲i̲n̲e̲"),
    GOTHIC("𝕲𝖔𝖙𝖍𝖎𝖈"),
    CIRCLED("Ⓒⓘⓡⓒⓛⓔⓓ")
}

object StylishFontManager {
    var currentStyle: FontStyle = FontStyle.NORMAL
    private const val BASE_ALPHA = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    private val MEDIEVAL_MAP = "𝔄𝔅ℭ𝔇𝔈𝔉𝔊ℌℑ𝔍𝔎𝔏𝔐𝔑𝔒𝔓𝔔ℜ𝔖𝔗𝔘𝔙𝔚𝔛𝔜ℨ𝔞𝔟𝔠𝔡𝔢𝔣𝔤𝔥𝔦𝔧𝔨𝔩𝔪𝔫𝔬𝔭𝔮𝔯𝔰𝔱𝔲𝔳𝔴𝔵𝔶𝔷"
    private val GUMMY_MAP = "🄰🄱🄲🄳🄴🄵🄶🄷🄸🄹🄺🄻🄼🄽🄾🄿𝅀🅁🅂🅃🅄🅅🅆𝅇𝅈𝅉🄰🄱🄲🄳🄴🄵🄶🄷🄸🄹🄺🄻🄼🄽🄾🄿𝅀🅁🅂🅃🅄🅅🅆𝅇𝅈𝅉"
    private val LILAC_MAP = "𝒜ℬ𝒞𝒟ℰℱ𝒢ℋℐ𝒥𝒦ℒℳ𝒩𝒪𝒫𝒬ℛ𝒮𝒯𝒰𝒱𝒲𝒳𝒴𝒵𝒶𝒷𝒸𝒹ℯ𝒻ℊ𝒽𝒾𝒿𝓀𝓁𝓂𝓃ℴ𝓅𝓆𝓇𝓈𝓉𝓊𝓋𝓌𝓍𝓎𝓏"
    private val GOTHIC_MAP = "𝕬𝕭𝕮𝕯𝕰𝕱𝕲𝕳𝕴𝕵𝕶𝕷𝕸𝕹𝕺𝕻𝕼𝕽𝕾𝕿𝖀𝖁𝖂𝖃𝖄𝖅𝖆𝖇𝖈𝖉𝖊𝖋𝖌𝖍𝖎𝖏𝖐𝖑𝖒𝖓𝖔𝖕𝖖𝖗𝖘𝖙𝖚𝖛𝖜𝖝𝖞𝖟"
    private val CIRCLED_MAP = "ⒶⒷⒸⒹⒺⒻⒼⒽⒾⒿⓀⓁⓂⓃⓄⓅⓆⓇⓈⓉⓊⓋⓌⓍⓎⓏⓐⓑⓒⓓⓔⓕⓖⓗⓘⓙⓚⓛⓜⓝⓞⓟⓠⓡⓢⓣⓤⓥⓦⓧⓨⓩ"

    fun transform(input: String, style: FontStyle = currentStyle): String {
        if (style == FontStyle.NORMAL) return input
        if (style == FontStyle.UNDERLINE) {
            return input.map { if (it != ' ') "$it\\u0332" else " " }.joinToString("")
        }
        val targetChars = when (style) {
            FontStyle.MEDIEVAL -> MEDIEVAL_MAP.codePoints().toArray()
            FontStyle.GUMMY -> GUMMY_MAP.codePoints().toArray()
            FontStyle.LILAC -> LILAC_MAP.codePoints().toArray()
            FontStyle.GOTHIC -> GOTHIC_MAP.codePoints().toArray()
            FontStyle.CIRCLED -> CIRCLED_MAP.codePoints().toArray()
            else -> return input
        }
        val sb = StringBuilder()
        for (ch in input) {
            val idx = BASE_ALPHA.indexOf(ch)
            if (idx != -1 && idx < targetChars.size) sb.appendCodePoint(targetChars[idx]) else sb.append(ch)
        }
        return sb.toString()
    }
}
'''

# 6. KeyboardPrefs.kt
files["android/app/src/main/java/com/banglatype/keyboard/utils/KeyboardPrefs.kt"] = '''package com.banglatype.keyboard.utils

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

class KeyboardPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("mukto_keyboard_prefs", Context.MODE_PRIVATE)

    var enableClassicLayout: Boolean
        get() = prefs.getBoolean("layout_classic", true)
        set(value) = prefs.edit().putBoolean("layout_classic", value).apply()

    var enableJatiyaLayout: Boolean
        get() = prefs.getBoolean("layout_jatiya", true)
        set(value) = prefs.edit().putBoolean("layout_jatiya", value).apply()

    var enableBornoLayout: Boolean
        get() = prefs.getBoolean("layout_borno", true)
        set(value) = prefs.edit().putBoolean("layout_borno", value).apply()

    var enablePhoneticLayout: Boolean
        get() = prefs.getBoolean("layout_phonetic", true)
        set(value) = prefs.edit().putBoolean("layout_phonetic", value).apply()

    var keyboardHeightScale: Int
        get() = prefs.getInt("height_scale", 1)
        set(value) = prefs.edit().putInt("height_scale", value).apply()

    var showKeyBorders: Boolean
        get() = prefs.getBoolean("show_key_borders", true)
        set(value) = prefs.edit().putBoolean("show_key_borders", value).apply()

    var banglaPredictions: Boolean
        get() = prefs.getBoolean("bangla_predictions", true)
        set(value) = prefs.edit().putBoolean("bangla_predictions", value).apply()

    var spaceSelectsSuggestion: Boolean
        get() = prefs.getBoolean("space_suggestion", true)
        set(value) = prefs.edit().putBoolean("space_suggestion", value).apply()

    var autoCapitalization: Boolean
        get() = prefs.getBoolean("auto_caps", true)
        set(value) = prefs.edit().putBoolean("auto_caps", value).apply()

    var doubleSpaceFullStop: Boolean
        get() = prefs.getBoolean("double_space_dot", true)
        set(value) = prefs.edit().putBoolean("double_space_dot", value).apply()

    var keyPopupEnabled: Boolean
        get() = prefs.getBoolean("key_popup", true)
        set(value) = prefs.edit().putBoolean("key_popup", value).apply()

    var emojiRowEnabled: Boolean
        get() = prefs.getBoolean("emoji_row", true)
        set(value) = prefs.edit().putBoolean("emoji_row", value).apply()

    var numberRowEnabled: Boolean
        get() = prefs.getBoolean("number_row", false)
        set(value) = prefs.edit().putBoolean("number_row", value).apply()

    var dariAsDefault: Boolean
        get() = prefs.getBoolean("dari_default", true)
        set(value) = prefs.edit().putBoolean("dari_default", value).apply()

    var banglaNumbersDefault: Boolean
        get() = prefs.getBoolean("bangla_numbers_default", true)
        set(value) = prefs.edit().putBoolean("bangla_numbers_default", value).apply()

    var soundOnKeypress: Boolean
        get() = prefs.getBoolean("key_sound", true)
        set(value) = prefs.edit().putBoolean("key_sound", value).apply()

    var incognitoMode: Boolean
        get() = prefs.getBoolean("incognito_mode", false)
        set(value) = prefs.edit().putBoolean("incognito_mode", value).apply()

    var appLanguage: String
        get() = prefs.getString("app_language", "bn") ?: "bn"
        set(value) = prefs.edit().putString("app_language", value).apply()

    var themeBgColor: Int
        get() = prefs.getInt("theme_bg_color", Color.parseColor("#18191B"))
        set(value) = prefs.edit().putInt("theme_bg_color", value).apply()

    var themeKeyColor: Int
        get() = prefs.getInt("theme_key_color", Color.parseColor("#2B2D30"))
        set(value) = prefs.edit().putInt("theme_key_color", value).apply()

    var themeKeyTextColor: Int
        get() = prefs.getInt("theme_key_text_color", Color.WHITE)
        set(value) = prefs.edit().putInt("theme_key_text_color", value).apply()

    var themeFunctionalKeyColor: Int
        get() = prefs.getInt("theme_func_key_color", Color.parseColor("#1F2023"))
        set(value) = prefs.edit().putInt("theme_func_key_color", value).apply()
}
'''

# 7. Dedicated Calculator Style NumpadView.kt
files["android/app/src/main/java/com/banglatype/keyboard/views/NumpadView.kt"] = '''package com.banglatype.keyboard.views

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.banglatype.keyboard.R
import com.banglatype.keyboard.utils.KeyboardPrefs

class NumpadView(
    context: Context,
    private val prefs: KeyboardPrefs,
    private val onCommitText: (String) -> Unit,
    private val onBackspace: () -> Unit,
    private val onEnter: () -> Unit,
    private val onBackToAlphabet: () -> Unit
) : LinearLayout(context) {

    private var isBanglaDigits: Boolean = prefs.banglaNumbersDefault

    init {
        orientation = VERTICAL
        setBackgroundColor(prefs.themeBgColor)
        setPadding(12, 16, 12, 16)
        buildGrid()
    }

    private fun buildGrid() {
        removeAllViews()
        val rows = if (isBanglaDigits) {
            listOf(
                listOf("১", "২", "৩", "ABC"),
                listOf("৪", "৫", "৬", ","),
                listOf("৭", "৮", "৯", "DEL"),
listOf(".", "০", "SPACE", "ENTER")
)
} else {
listOf(
listOf("1", "2", "3", "কখগ"),
listOf("4", "5", "6", ","),
listOf("7", "8", "9", "DEL"),
listOf(".", "0", "SPACE", "ENTER")
)
}
val topBar = LinearLayout(context).apply {
orientation = HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
setPadding(8, 4, 8, 12)
}
val toggleLangBtn = TextView(context).apply {
text = if (isBanglaDigits) "১২৩ ⇄ 123" else "123 ⇄ ১২৩"
textSize = 14f
setTextColor(prefs.themeKeyTextColor)
setPadding(24, 12, 24, 12)
background = createKeyBg(prefs.themeFunctionalKeyColor)
setOnClickListener {
isBanglaDigits = !isBanglaDigits
buildGrid()
}
}
topBar.addView(toggleLangBtn)
addView(topBar)
rows.forEach { rowItems ->
val rowLayout = LinearLayout(context).apply {
orientation = HORIZONTAL
layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 135).apply { bottomMargin = 10 }
}
rowItems.forEach { label ->
val isFunctional = label in listOf("ABC", "কখগ", ",", "DEL", "ENTER")
val bgColor = if (isFunctional) prefs.themeFunctionalKeyColor else prefs.themeKeyColor
val keyView: View = when (label) {
"DEL" -> ImageView(context).apply {
setImageResource(android.R.drawable.ic_input_delete)
setColorFilter(prefs.themeKeyTextColor)
scaleType = ImageView.ScaleType.CENTER_INSIDE
setPadding(28, 28, 28, 28)
setOnClickListener { onBackspace() }
}
"ENTER" -> ImageView(context).apply {
setImageResource(R.drawable.ic_enter_avro)
setColorFilter(prefs.themeKeyTextColor)
scaleType = ImageView.ScaleType.CENTER_INSIDE
setPadding(24, 24, 24, 24)
setOnClickListener { onEnter() }
}
else -> TextView(context).apply {
text = if (label == "SPACE") "␣" else label
textSize = if (label in listOf("ABC", "কখগ")) 16f else 24f
gravity = Gravity.CENTER
setTextColor(prefs.themeKeyTextColor)
setOnClickListener {
when (label) {
"ABC", "কখগ" -> onBackToAlphabet()
"SPACE" -> onCommitText(" ")
else -> onCommitText(label)
}
}
}
}
keyView.background = createKeyBg(bgColor)
keyView.layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
leftMargin = 5; rightMargin = 5
}
rowLayout.addView(keyView)
}
addView(rowLayout)
}
}
private fun createKeyBg(color: Int): GradientDrawable {
return GradientDrawable().apply {
setColor(color)
cornerRadius = 18f
if (prefs.showKeyBorders) setStroke(1, Color.parseColor("#3F4247"))
}
}
}
'''

8. SettingsActivity.kt (4-Step Setup + Layout Selection + Themes + Grouped Settings)

files["android/app/src/main/java/com/banglatype/keyboard/SettingsActivity.kt"] = '''package com.banglatype.keyboard
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.banglatype.keyboard.utils.KeyboardPrefs
class SettingsActivity : AppCompatActivity() {
private lateinit var prefs: KeyboardPrefs
private lateinit var contentContainer: FrameLayout
private lateinit var statusBadge: TextView
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
prefs = KeyboardPrefs(this)
val rootLayout = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setBackgroundColor(Color.parseColor("#F4F7F5"))
}
val topBar = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
setPadding(40, 36, 40, 24)
setBackgroundColor(Color.WHITE)
}
val titleView = TextView(this).apply {
text = if (prefs.appLanguage == "bn") "মুক্ত বাংলা কিবোর্ড" else "Mukto Bangla Keyboard"
textSize = 20f
setTextColor(Color.parseColor("#111827"))
setTypeface(null, android.graphics.Typeface.BOLD)
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
}
val langToggleBtn = TextView(this).apply {
text = if (prefs.appLanguage == "bn") "EN" else "বাংলা"
textSize = 13f
setTextColor(Color.parseColor("#0F766E"))
setPadding(24, 12, 24, 12)
background = createRoundedBg(Color.parseColor("#CCFBF1"), 32f)
setOnClickListener {
prefs.appLanguage = if (prefs.appLanguage == "bn") "en" else "bn"
recreate()
}
}
topBar.addView(titleView)
topBar.addView(langToggleBtn)
rootLayout.addView(topBar)
contentContainer = FrameLayout(this).apply {
layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
}
rootLayout.addView(contentContainer)
val bottomNav = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
setBackgroundColor(Color.WHITE)
elevation = 16f
setPadding(16, 16, 16, 16)
}
bottomNav.addView(createBottomTab(if (prefs.appLanguage == "bn") "হোম ও সেটআপ" else "Home") { showHomeTab() })
bottomNav.addView(createBottomTab(if (prefs.appLanguage == "bn") "থিম" else "Themes") { showThemesTab() })
bottomNav.addView(createBottomTab(if (prefs.appLanguage == "bn") "সেটিংস" else "Settings") { showSettingsTab() })
rootLayout.addView(bottomNav)
setContentView(rootLayout)
showHomeTab()
}
override fun onResume() {
super.onResume()
updateKeyboardStatus()
}
private fun isKeyboardEnabled(): Boolean {
val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
return imm.enabledInputMethodList.any { it.packageName == packageName }
}
private fun isKeyboardSelected(): Boolean {
val currentIme = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
return currentIme?.startsWith(packageName) == true
}
private fun updateKeyboardStatus() {
if (!::statusBadge.isInitialized) return
val active = isKeyboardEnabled() && isKeyboardSelected()
statusBadge.text = if (active) "● কিবোর্ড সক্রিয় আছে" else "● নিষ্ক্রিয় (ধাপ ১ ও ২ সম্পন্ন করুন)"
statusBadge.setTextColor(if (active) Color.parseColor("#059669") else Color.parseColor("#DC2626"))
}
private fun showHomeTab() {
contentContainer.removeAllViews()
val scroll = ScrollView(this)
val container = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(32, 28, 32, 32)
}
val setupCard = createCard()
val setupInner = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(32, 32, 32, 32)
}
statusBadge = TextView(this).apply {
textSize = 15f
setTypeface(null, android.graphics.Typeface.BOLD)
}
updateKeyboardStatus()
val btnRow = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
setPadding(0, 20, 0, 12)
}
val step1Btn = Button(this).apply {
text = "১. চালু করুন"
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 12 }
setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
}
val step2Btn = Button(this).apply {
text = "২. সিলেক্ট করুন"
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener {
val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
imm.showInputMethodPicker()
}
}
btnRow.addView(step1Btn)
btnRow.addView(step2Btn)
val testInput = EditText(this).apply {
hint = "এখানে টাইপ করে পরীক্ষা করুন..."
setPadding(24, 20, 24, 20)
background = createRoundedBg(Color.parseColor("#F3F4F6"), 16f)
}
setupInner.addView(statusBadge)
setupInner.addView(btnRow)
setupInner.addView(testInput)
setupCard.addView(setupInner)
container.addView(setupCard)
val layoutCard = createCard()
val layoutInner = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(32, 28, 32, 28)
}
layoutInner.addView(TextView(this).apply {
text = "৩. বাংলা লেখার পদ্ধতি পছন্দ করুন"
textSize = 16f
setTextColor(Color.parseColor("#0F766E"))
setTypeface(null, android.graphics.Typeface.BOLD)
})
layoutInner.addView(TextView(this).apply {
text = "কিবোর্ডে যে লেআউটগুলো রাখতে চান সেগুলো চালু রাখুন:"
textSize = 13f
setTextColor(Color.parseColor("#6B7280"))
setPadding(0, 6, 0, 16)
})
fun addLayoutToggle(name: String, initial: Boolean, onChange: (Boolean) -> Unit) {
val row = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
setPadding(0, 14, 0, 14)
}
row.addView(TextView(this).apply {
text = name
textSize = 15f
setTextColor(Color.parseColor("#111827"))
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
})
row.addView(Switch(this).apply {
isChecked = initial
setOnCheckedChangeListener { _, checked -> onChange(checked) }
})
layoutInner.addView(row)
}
addLayoutToggle("ক্লাসিক (বিজয় স্টাইল)", prefs.enableClassicLayout) { prefs.enableClassicLayout = it }
addLayoutToggle("জাতীয়", prefs.enableJatiyaLayout) { prefs.enableJatiyaLayout = it }
addLayoutToggle("বর্ণ", prefs.enableBornoLayout) { prefs.enableBornoLayout = it }
addLayoutToggle("ফোনেটিক (অভ্র স্টাইল)", prefs.enablePhoneticLayout) { prefs.enablePhoneticLayout = it }
layoutCard.addView(layoutInner)
container.addView(layoutCard)
val privacyCard = createCard()
val privacyRow = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(32, 24, 32, 24)
}
privacyRow.addView(TextView(this).apply {
text = "🛡️ আপনার ডাটা ১০০% নিরাপদ"
textSize = 15f
setTextColor(Color.parseColor("#059669"))
setTypeface(null, android.graphics.Typeface.BOLD)
})
privacyRow.addView(TextView(this).apply {
text = "মুক্ত বাংলা কিবোর্ড আপনার লেখা কোনো পাসওয়ার্ড বা ব্যক্তিগত তথ্য সংগ্রহ করে না।"
textSize = 13f
setTextColor(Color.parseColor("#4B5563"))
setPadding(0, 8, 0, 0)
})
privacyCard.addView(privacyRow)
container.addView(privacyCard)
scroll.addView(container)
contentContainer.addView(scroll)
}
private fun showThemesTab() {
contentContainer.removeAllViews()
val scroll = ScrollView(this)
val container = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(32, 32, 32, 32)
}
container.addView(createSwitchRow(
"Show key borders (কী বর্ডার দেখান)",
"প্রতিটি বাটনের চারপাশে স্পষ্ট বর্ডার দেখাবে",
prefs.showKeyBorders
) { prefs.showKeyBorders = it })
data class ThemePreset(val name: String, val bg: Int, val key: Int, val func: Int, val text: Int)
val presets = listOf(
ThemePreset("Avro Dark (অভ্র ডার্ক)", Color.parseColor("#18191B"), Color.parseColor("#2B2D30"), Color.parseColor("#1F2023"), Color.WHITE),
ThemePreset("AMOLED Pure Black", Color.BLACK, Color.parseColor("#141414"), Color.parseColor("#0D0D0D"), Color.WHITE),
ThemePreset("Classic Light", Color.parseColor("#E5E7EB"), Color.WHITE, Color.parseColor("#D1D5DB"), Color.parseColor("#111827")),
ThemePreset("Mint Greenery", Color.parseColor("#ECFDF5"), Color.parseColor("#A7F3D0"), Color.parseColor("#059669"), Color.parseColor("#064E3B")),
ThemePreset("Ocean Blue", Color.parseColor("#0F172A"), Color.parseColor("#1E293B"), Color.parseColor("#0284C7"), Color.WHITE)
)
presets.forEach { preset ->
val card = createCard().apply {
setOnClickListener {
prefs.themeBgColor = preset.bg
prefs.themeKeyColor = preset.key
prefs.themeFunctionalKeyColor = preset.func
prefs.themeKeyTextColor = preset.text
Toast.makeText(this@SettingsActivity, "${preset.name} সেট করা হয়েছে!", Toast.LENGTH_SHORT).show()
}
}
val row = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
setPadding(32, 28, 32, 28)
}
row.addView(View(this).apply {
layoutParams = LinearLayout.LayoutParams(60, 60).apply { rightMargin = 24 }
background = createRoundedBg(preset.key, 16f)
})
row.addView(TextView(this).apply {
text = preset.name
textSize = 15f
setTextColor(Color.parseColor("#111827"))
setTypeface(null, android.graphics.Typeface.BOLD)
})
card.addView(row)
container.addView(card)
}
scroll.addView(container)
contentContainer.addView(scroll)
}
private fun showSettingsTab() {
contentContainer.removeAllViews()
val root = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(32, 24, 32, 24)
}
val searchBox = EditText(this).apply {
hint = "🔍 Search settings / সেটিংস খুঁজুন..."
setPadding(32, 24, 32, 24)
background = createRoundedBg(Color.WHITE, 40f)
}
root.addView(searchBox)
val scroll = ScrollView(this).apply {
layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = 20 }
}
val listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
val settingViews = mutableListOf<Pair<String, View>>()
fun addGroupHeader(title: String) {
listContainer.addView(TextView(this).apply {
text = title
textSize = 14f
setTextColor(Color.parseColor("#0F766E"))
setTypeface(null, android.graphics.Typeface.BOLD)
setPadding(12, 28, 12, 12)
})
}
fun addToggle(title: String, desc: String, initial: Boolean, onChange: (Boolean) -> Unit) {
val v = createSwitchRow(title, desc, initial, onChange)
listContainer.addView(v)
settingViews.add("$title $desc".lowercase() to v)
}
addGroupHeader("Typing & Suggestions")
addToggle("Bangla predictions", "টাইপ করার সাথে সাথে পূর্ণ শব্দ সাজেশন দেখাবে", prefs.banglaPredictions) { prefs.banglaPredictions = it }
addToggle("Select suggestion with space", "স্পেস চাপলে হাইলাইট করা শব্দ বসবে", prefs.spaceSelectsSuggestion) { prefs.spaceSelectsSuggestion = it }
addToggle("Auto capitalization", "ইংরেজি বাক্যের প্রথম অক্ষর বড় হাতের হবে", prefs.autoCapitalization) { prefs.autoCapitalization = it }
addToggle("Double-space full stop", "পরপর দুইবার স্পেস চাপলে ফুলস্টপ (.) বসবে", prefs.doubleSpaceFullStop) { prefs.doubleSpaceFullStop = it }
addToggle("Key pop-up", "কী চাপলে অক্ষরের বড় প্রিভিউ দেখাবে", prefs.keyPopupEnabled) { prefs.keyPopupEnabled = it }
addGroupHeader("Emojis, Numbers & Symbols")
addToggle("Emoji row", "কিবোর্ডের ওপরে সাম্প্রতিক ইমোজি সারি দেখাবে", prefs.emojiRowEnabled) { prefs.emojiRowEnabled = it }
addToggle("Separate number row", "ওপরে আলাদা সংখ্যা সারি যুক্ত করবে", prefs.numberRowEnabled) { prefs.numberRowEnabled = it }
addToggle("Set দাড়ি (।) as default", "বাংলা মোডে এক চাপেই দাড়ি বসবে", prefs.dariAsDefault) { prefs.dariAsDefault = it }
addToggle("Set Bangla numbers as default", "নাম্বার কি-প্যাডে ১২৩৪৫ ডিফল্ট থাকবে", prefs.banglaNumbersDefault) { prefs.banglaNumbersDefault = it }
addGroupHeader("Sound, Vibration & Privacy")
addToggle("Sound on keypress", "টাইপ করার সময় হালকা শব্দ হবে", prefs.soundOnKeypress) { prefs.soundOnKeypress = it }
addToggle("Incognito mode (গোপন মোড)", "নতুন শব্দ ডিকশনারিতে সেভ হবে না", prefs.incognitoMode) { prefs.incognitoMode = it }
searchBox.addTextChangedListener(object : TextWatcher {
override fun afterTextChanged(s: Editable?) {
val query = s.toString().trim().lowercase()
settingViews.forEach { (text, view) ->
view.visibility = if (query.isEmpty() || text.contains(query)) View.VISIBLE else View.GONE
}
}
override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
})
scroll.addView(listContainer)
root.addView(scroll)
contentContainer.addView(root)
}
private fun createBottomTab(label: String, onClick: () -> Unit): TextView {
return TextView(this).apply {
text = label
textSize = 15f
gravity = Gravity.CENTER
setTextColor(Color.parseColor("#0F766E"))
setTypeface(null, android.graphics.Typeface.BOLD)
setPadding(0, 16, 0, 16)
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
setOnClickListener { onClick() }
}
}
private fun createCard(): CardView {
return CardView(this).apply {
radius = 28f
cardElevation = 2f
setCardBackgroundColor(Color.WHITE)
layoutParams = LinearLayout.LayoutParams(
LinearLayout.LayoutParams.MATCH_PARENT,
LinearLayout.LayoutParams.WRAP_CONTENT
).apply { bottomMargin = 20 }
}
}
private fun createSwitchRow(title: String, desc: String, checked: Boolean, onToggle: (Boolean) -> Unit): CardView {
val card = createCard()
val row = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
setPadding(32, 24, 32, 24)
}
val textCol = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
}
textCol.addView(TextView(this).apply {
text = title
textSize = 15f
setTextColor(Color.parseColor("#111827"))
setTypeface(null, android.graphics.Typeface.BOLD)
})
textCol.addView(TextView(this).apply {
text = desc
textSize = 12f
setTextColor(Color.parseColor("#6B7280"))
})
row.addView(textCol)
row.addView(Switch(this).apply {
isChecked = checked
setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
})
card.addView(row)
return card
}
private fun createRoundedBg(color: Int, radius: Float): GradientDrawable {
return GradientDrawable().apply {
setColor(color)
cornerRadius = radius
}
}
}
'''

9. Privacy Policy

files["privacy-policy.html"] = '''




Privacy Policy - Mukto Bangla Keyboard

body { font-family: system-ui, sans-serif; line-height: 1.6; max-width: 760px; margin: 40px auto; padding: 0 20px; color: #1f2937; }
h1, h2 { color: #0f766e; }



Privacy Policy for Mukto Bangla Keyboard
Effective Date: December 2026
Mukto Bangla Keyboard (com.banglatype.keyboard) does not collect, log, store, or transmit anything you type to any external server.
Local Storage & Privacy
All predictions, learned words, and clipboard history stay strictly on your device. You can enable Incognito Mode anytime to pause local learning.
Contact
GitHub: mahabubcomputers/banglatype-android
'''

10. GitHub Actions Workflow

files[".github/workflows/android.yml"] = '''name: Build Mukto Bangla Keyboard APK
on:
push:
branches: [ "main", "master" ]
workflow_dispatch:
jobs:
build:
runs-on: ubuntu-latest
steps:
- name: Checkout code
uses: actions/checkout@v4
- name: Set up JDK 17
uses: actions/setup-java@v4
with:
java-version: '17'
distribution: 'temurin'
cache: gradle
- name: Grant execute permission for gradlew
working-directory: ./android
run: chmod +x gradlew
- name: Build Debug & Release APK
working-directory: ./android
run: ./gradlew assembleDebug assembleRelease
- name: Upload APKs
uses: actions/upload-artifact@v4
with:
name: Mukto-Bangla-Keyboard-APKs
path: |
android/app/build/outputs/apk/debug/.apk
android/app/build/outputs/apk/release/.apk
'''
for path, content in files.items():
os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
with open(path, "w", encoding="utf-8") as f:
f.write(content)
print(f"Created/Updated: {path}")
print("Done! All 10 files created cleanly.")
