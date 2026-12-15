package com.banglatype.keyboard

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.text.TextUtils
import android.view.*
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import org.json.JSONObject
import java.io.File

class BanglaImeService : InputMethodService() {

    private lateinit var engine: Engine
    private lateinit var dict: Dictionary
    private lateinit var smartPredictor: SmartPredictor
    private var lastCommittedWord = ""
    private var lastSpaceTime = 0L
    private val handler = Handler(Looper.getMainLooper())

    private var currentLayoutId = LayoutManager.BIJOY
    private var plain = false
    private var shift = false
    private var caps = false
    private var symbols = false
    private var banglaDigits = true
    private var lastShiftTap = 0L
    private var isListening = false

    private var fontBarVisible = false
    private var activeFontIndex = 0
    private val fontLabels = listOf("Normal", "𝔐𝔢𝔡𝔦𝔢𝔳𝔞𝔩", "🄶🅄🄼🄼🅈", "𝓁𝒾𝓁𝒶𝒸", "U̲n̲d̲e̲r̲l̲i̲n̲e̲", "𝕲𝖔𝖙𝖍𝖎𝖈", "Ⓒⓘⓡⓒⓛⓔⓓ")

    private var showKeyBorders = true
    private var banglaPredictions = true
    private var doubleSpaceDot = true
    private var keyPopupEnabled = true
    private var dariDefault = true
    private var incognitoMode = false

    private var oneHandedMode = 0
    private var keyHeightDp = 47

    private val keyHitBoxes = mutableListOf<Pair<Rect, String>>()
    private val glideBuffer = StringBuilder()
    private var isGliding = false
    private var lastGlidedChar = ""

    private var speechRecognizer: SpeechRecognizer? = null
    private var keyPopup: PopupWindow? = null

    private var root: LinearLayout? = null
    private lateinit var mainWrapper: LinearLayout
    private lateinit var keysBox: LinearLayout
    private lateinit var clipboardPanel: ScrollView
    private lateinit var clipboardList: LinearLayout
    private lateinit var emojiPanel: LinearLayout
    private lateinit var fontScrollBar: HorizontalScrollView
    private lateinit var suggestionRow: LinearLayout
    private lateinit var previewView: TextView
    private lateinit var micBtn: TextView
    private val candViews = ArrayList<TextView>()

    private val clipHistory = mutableListOf<String>()
    private var isClipboardVisible = false
    private var isEmojiVisible = false

    private val activeLayout: String get() = if (plain) LayoutManager.ENGLISH else currentLayoutId
    private val isPhoneticMode: Boolean get() = activeLayout == LayoutManager.PHONETIC

    private var cBg = 0; private var cKey = 0; private var cKeyDown = 0
    private var cSpecial = 0; private var cSpecialDown = 0
    private var cText = 0; private var cHint = 0; private var cAccent = 0
    private var hasCustomPhoto = false
    private fun loadPaletteAndBackground() {
        val prefs = getSharedPreferences("banglatype", MODE_PRIVATE)
        currentLayoutId = prefs.getString("active_layout", LayoutManager.BIJOY) ?: LayoutManager.BIJOY
        oneHandedMode = prefs.getInt("one_handed_mode", 0)
        keyHeightDp = prefs.getInt("key_height_dp", 47)

        showKeyBorders = prefs.getBoolean("show_key_borders", true)
        banglaPredictions = prefs.getBoolean("bangla_predictions", true)
        doubleSpaceDot = prefs.getBoolean("double_space_dot", true)
        keyPopupEnabled = prefs.getBoolean("key_popup", true)
        dariDefault = prefs.getBoolean("dari_default", true)
        incognitoMode = prefs.getBoolean("incognito_mode", false)
        banglaDigits = prefs.getBoolean("bangla_numbers_default", true)

        val id = prefs.getString("theme", "dark") ?: "dark"
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val p = Themes.palette(id, night)

        val photoFile = File(filesDir, "custom_bg.jpg")
        hasCustomPhoto = (id == "photo" && photoFile.exists())

        if (hasCustomPhoto) {
            cBg = Color.TRANSPARENT
            cKey = Color.parseColor("#B32B2C2F"); cKeyDown = Color.parseColor("#E64A4C50")
            cSpecial = Color.parseColor("#CC1D1E20"); cSpecialDown = Color.parseColor("#E6383A3E")
            cText = Color.WHITE; cHint = Color.parseColor("#D0D5DD"); cAccent = Color.parseColor("#4CC9A0")
        } else {
            cBg = p.bg; cKey = p.key; cKeyDown = p.keyDown
            cSpecial = p.special; cSpecialDown = p.specialDown
            cText = p.text; cHint = p.hint; cAccent = p.accent
        }

        val r = root ?: return
        if (hasCustomPhoto) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 2
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                val bmp = BitmapFactory.decodeFile(photoFile.absolutePath, opts)
                if (bmp != null) {
                    val darkened = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    val canvas = Canvas(darkened)
                    canvas.drawRect(0f, 0f, darkened.width.toFloat(), darkened.height.toFloat(), Paint().apply {
                        color = Color.parseColor("#75000000")
                    })
                    r.background = BitmapDrawable(resources, darkened)
                    bmp.recycle()
                } else r.setBackgroundColor(p.bg)
            } catch (e: Exception) { r.setBackgroundColor(p.bg) }
        } else r.setBackgroundColor(cBg)
    }

    override fun onCreate() {
        super.onCreate()
        val layoutJson = assets.open("layouts/phonetic.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        engine = Engine(JSONObject(layoutJson), nukta = "single")
        val words = assets.open("words.txt").bufferedReader(Charsets.UTF_8).use { it.readLines() }
        dict = Dictionary(words, File(filesDir, "words.json"))
        smartPredictor = SmartPredictor(this)
        setupClipboardListener()
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onCreateInputView(): View {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(3), dp(3), dp(5))
        }
        root = r
        loadPaletteAndBackground()

        mainWrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        r.addView(mainWrapper)

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(2))
        }
        bar.addView(createTopToolBtn("📋") { toggleClipboardPanel() })
        bar.addView(createTopToolBtn("Aa") { toggleFontBar() })
        bar.addView(createTopToolBtn("🤚") { cycleOneHandedMode() })
        bar.addView(createTopToolBtn("↕️") { cycleKeyboardHeight() })

        suggestionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f)
        }
        previewView = TextView(this).apply {
            textSize = 12f; setTextColor(cHint); gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 0.7f)
        }
        suggestionRow.addView(previewView)

        candViews.clear()
        repeat(3) {
            val tv = TextView(this).apply {
                textSize = 15f; setTextColor(cText); gravity = Gravity.CENTER
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1.1f)
                setOnClickListener { val w = text.toString(); if (w.isNotEmpty()) pickSuggestion(w) }
            }
            candViews.add(tv); suggestionRow.addView(tv)
        }
        bar.addView(suggestionRow)
        setupFontScrollBar(); bar.addView(fontScrollBar)

        micBtn = TextView(this).apply {
            text = "🎤"; textSize = 17f; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(38))
            setOnClickListener { toggleVoiceTyping() }
        }
        bar.addView(micBtn); mainWrapper.addView(bar)
        setupClipboardPanel(); mainWrapper.addView(clipboardPanel)
        setupEmojiPanel(); mainWrapper.addView(emojiPanel)

        keysBox = object : LinearLayout(this) {
            override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        isGliding = false; glideBuffer.clear(); lastGlidedChar = ""
                        findKeyAt(ev.x.toInt(), ev.y.toInt())?.let { lastGlidedChar = it; glideBuffer.append(it) }
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val hit = findKeyAt(ev.x.toInt(), ev.y.toInt())
                        if (hit != null && hit != lastGlidedChar) {
                            isGliding = true; keyPopup?.dismiss(); handler.removeCallbacksAndMessages(null)
                            lastGlidedChar = hit; glideBuffer.append(hit); previewView.text = glideBuffer.toString()
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (isGliding && glideBuffer.length > 1) {
                            finishGlideGesture(glideBuffer.toString()); isGliding = false; glideBuffer.clear(); return true
                        }
                        isGliding = false; glideBuffer.clear()
                    }
                }
                return super.onInterceptTouchEvent(ev)
            }
        }.apply { orientation = LinearLayout.VERTICAL }

        mainWrapper.addView(keysBox)
        applyOneHandedLayout(); rebuild(); refreshSuggestions()
        return r
    }
    private fun setupFontScrollBar() {
        fontScrollBar = HorizontalScrollView(this).apply {
            visibility = View.GONE
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f)
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        fontLabels.forEachIndexed { index, label ->
            val chip = TextView(this).apply {
                text = label; textSize = 13f
                setTextColor(if (index == activeFontIndex) Color.BLACK else cText)
                background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(if (index == activeFontIndex) cAccent else cSpecial) }
                setPadding(dp(10), dp(4), dp(10), dp(4))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(3), 0, dp(3), 0) }
                setOnClickListener {
                    activeFontIndex = index
                    for (i in 0 until row.childCount) {
                        val tv = row.getChildAt(i) as TextView
                        tv.setTextColor(if (i == activeFontIndex) Color.BLACK else cText)
                        (tv.background as GradientDrawable).setColor(if (i == activeFontIndex) cAccent else cSpecial)
                    }
                    rebuild()
                }
            }
            row.addView(chip)
        }
        fontScrollBar.addView(row)
    }

    private fun toggleFontBar() {
        fontBarVisible = !fontBarVisible
        fontScrollBar.visibility = if (fontBarVisible) View.VISIBLE else View.GONE
        suggestionRow.visibility = if (fontBarVisible) View.GONE else View.VISIBLE
    }

    private fun applyStylishFont(text: String): String {
        if (activeFontIndex == 0) return text
        if (activeFontIndex == 4) return text.map { if (it != ' ') "$it\u0332" else " " }.joinToString("")
        val base = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
        val maps = listOf(
            "",
            "𝔄𝔅ℭ𝔇𝔈𝔉𝔊ℌℑ𝔍𝔎𝔏𝔐𝔑𝔒𝔓𝔔ℜ𝔖𝔗𝔘𝔙𝔚𝔛𝔜ℨ𝔞𝔟𝔠𝔡𝔢𝔣𝔤𝔥𝔦𝔧𝔨𝔩𝔪𝔫𝔬𝔭𝔮𝔯𝔰𝔱𝔲𝔳𝔴𝔵𝔶𝔷",
            "🄰🄱🄲🄳🄴🄵🄶🄷🄸𝔍𝄺🄻🄼🄽🄾🄿𝅀🅁🅂🅃🅄🅅🅆𝅇𝅈𝅉🄰🄱🄲🄳🄴🄵🄶🄷🄸𝔍𝄺🄻🄼🄽🄾🄿𝅀🅁🅂🅃🅄🅅🅆𝅇𝅈𝅉",
            "𝒜ℬ𝒞𝒟ℰℱ𝒢ℋℐ𝒥𝒦ℒℳ𝒩𝒪𝒫𝒬ℛ𝒮𝒯𝒰𝒱𝒲𝒳𝒴𝒵𝒶𝒷𝒸𝒹ℯ𝒻ℊ𝒽𝒾𝒿𝓀𝓁𝓂𝓃ℴ𝓅𝓆𝓇𝓈𝓉𝓊𝓋𝓌𝓍𝓎𝓏",
            "",
            "𝕬𝕭𝕮𝕯𝕰𝕱𝕲𝕳𝕴𝕵𝕶𝕷𝕸𝕹𝕺𝕻𝕼𝕽𝕾𝕿𝖀𝖁𝖂𝖃𝖄𝖅𝖆𝖇𝖈𝖉𝖊𝖋𝖌𝖍𝖎𝖏𝖐𝖑𝖒𝖓𝖔𝖕𝖖𝖗𝖘𝖙𝖚𝖛𝖜𝖝𝖞𝖟",
            "ⒶⒷⒸⒹⒺⒻⒼⒽⒾⒿⓀⓁⓂⓃⓄⓅⓆⓇⓈⓉⓊⓋⓌⓍⓎⓏⓐⓑⓒⓓⓔⓕⓖⓗⓘⓙⓚⓛⓜⓝⓞⓟⓠⓡⓢⓣⓤⓥⓦⓧⓨⓩ"
        )
        val target = maps[activeFontIndex].codePoints().toArray()
        val sb = StringBuilder()
        for (ch in text) {
            val idx = base.indexOf(ch)
            if (idx != -1 && idx < target.size) sb.appendCodePoint(target[idx]) else sb.append(ch)
        }
        return sb.toString()
    }
    private fun createTopToolBtn(icon: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = icon; textSize = if (icon == "Aa") 14f else 15f; setTextColor(cText)
        if (icon == "Aa") setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(dp(30), dp(38))
        setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onClick() }
    }

    private fun cycleOneHandedMode() {
        oneHandedMode = (oneHandedMode + 1) % 3
        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putInt("one_handed_mode", oneHandedMode).apply()
        applyOneHandedLayout()
    }

    private fun applyOneHandedLayout() {
        if (!::mainWrapper.isInitialized) return
        val screenWidth = resources.displayMetrics.widthPixels
        val params = mainWrapper.layoutParams as LinearLayout.LayoutParams
        when (oneHandedMode) {
            1 -> { params.width = (screenWidth * 0.82f).toInt(); params.gravity = Gravity.END }
            2 -> { params.width = (screenWidth * 0.82f).toInt(); params.gravity = Gravity.START }
            else -> { params.width = ViewGroup.LayoutParams.MATCH_PARENT; params.gravity = Gravity.CENTER_HORIZONTAL }
        }
        mainWrapper.layoutParams = params; keysBox.post { mapKeyHitBoxes() }
    }

    private fun cycleKeyboardHeight() {
        keyHeightDp = when (keyHeightDp) { 47 -> 54; 54 -> 41; else -> 47 }
        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putInt("key_height_dp", keyHeightDp).apply()
        rebuild()
    }

    private fun mapKeyHitBoxes() {
        keyHitBoxes.clear()
        for (i in 0 until keysBox.childCount) {
            val rowView = keysBox.getChildAt(i) as? LinearLayout ?: continue
            for (j in 0 until rowView.childCount) {
                val cell = rowView.getChildAt(j); val tagText = cell.tag as? String ?: continue
                keyHitBoxes.add(Rect(cell.left + rowView.left, cell.top + rowView.top, cell.right + rowView.left, cell.bottom + rowView.top) to tagText)
            }
        }
    }

    private fun findKeyAt(x: Int, y: Int): String? {
        for ((rect, char) in keyHitBoxes) if (rect.contains(x, y)) return char
        return null
    }

    private fun finishGlideGesture(swipedText: String) {
        val ic = currentInputConnection ?: return
        previewView.text = ""
        if (isPhoneticMode) {
            for (ch in swipedText) engine.feed(ch)
            ic.finishComposingText()
            val result = engine.out.ifEmpty { swipedText }
            ic.commitText("$result ", 1)
            if (!incognitoMode) { dict.learn(result); smartPredictor.addUserWord(result) }
            lastCommittedWord = result; engine.reset()
        } else {
            val matches = dict.lookup(swipedText.take(2), 3)
            val bestWord = applyStylishFont(matches.firstOrNull() ?: swipedText)
            ic.commitText("$bestWord ", 1)
            if (!incognitoMode) { dict.learn(bestWord); smartPredictor.addUserWord(bestWord) }
            lastCommittedWord = bestWord
        }
        val nextCands = smartPredictor.predictNextWords(lastCommittedWord)
        candViews.forEachIndexed { i, tv -> tv.text = if (i < nextCands.size) nextCands[i] else "" }
    }
    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        handler.removeCallbacksAndMessages(null); keyPopup?.dismiss(); engine.reset()
        loadPaletteAndBackground(); isClipboardVisible = false; isEmojiVisible = false
        if (::clipboardPanel.isInitialized) clipboardPanel.visibility = View.GONE
        if (::emojiPanel.isInitialized) emojiPanel.visibility = View.GONE
        if (::keysBox.isInitialized) keysBox.visibility = View.VISIBLE
        plain = isPlainField(info)
        if (!restarting) { shift = false; caps = false; symbols = false }
        applyOneHandedLayout(); rebuild(); refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        handler.removeCallbacksAndMessages(null); keyPopup?.dismiss(); stopVoiceTyping()
        commitWord(learn = false); dict.save(); super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null); keyPopup?.dismiss(); speechRecognizer?.destroy(); dict.save(); super.onDestroy()
    }

    private fun isPlainField(info: EditorInfo?): Boolean {
        if (info == null) return false
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE || cls == InputType.TYPE_CLASS_DATETIME) return true
        if (cls == InputType.TYPE_CLASS_TEXT) {
            val v = info.inputType and InputType.TYPE_MASK_VARIATION
            return v == InputType.TYPE_TEXT_VARIATION_PASSWORD || v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD || v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                v == InputType.TYPE_TEXT_VARIATION_URI
        }
        return false
    }

    private fun setupClipboardListener() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.addPrimaryClipChangedListener {
            if (incognitoMode) return@addPrimaryClipChangedListener
            val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
            if (!text.isNullOrBlank()) {
                clipHistory.remove(text); clipHistory.add(0, text)
                if (clipHistory.size > 20) clipHistory.removeAt(clipHistory.lastIndex)
            }
        }
    }

    private fun setupClipboardPanel() {
        clipboardList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(6), dp(8), dp(6)) }
        clipboardPanel = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220))
            visibility = View.GONE; addView(clipboardList)
        }
    }

    private fun toggleClipboardPanel() {
        isClipboardVisible = !isClipboardVisible; isEmojiVisible = false; emojiPanel.visibility = View.GONE
        if (isClipboardVisible) {
            clipboardList.removeAllViews()
            clipboardList.addView(TextView(this).apply { text = "📋 ক্লিপবোর্ড হিস্ট্রি"; setTextColor(cHint); textSize = 13f; setPadding(dp(4), dp(2), dp(4), dp(8)) })
            if (clipHistory.isEmpty()) {
                clipboardList.addView(TextView(this).apply { text = "এখনো কোনো লেখা কপি করা হয়নি।"; setTextColor(cText); setPadding(dp(8), dp(16), dp(8), dp(16)) })
            } else {
                for (item in clipHistory) {
                    clipboardList.addView(TextView(this).apply {
                        text = item; setTextColor(cText); textSize = 15f; maxLines = 2; ellipsize = TextUtils.TruncateAt.END
                        background = keyBackground(special = false, active = false); setPadding(dp(12), dp(10), dp(12), dp(10))
                        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(6)) }
                        setOnClickListener { currentInputConnection?.commitText(item, 1); toggleClipboardPanel() }
                    })
                }
            }
            clipboardPanel.visibility = View.VISIBLE; keysBox.visibility = View.GONE
        } else { clipboardPanel.visibility = View.GONE; keysBox.visibility = View.VISIBLE }
    }

    private fun setupEmojiPanel() {
        emojiPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220))
            visibility = View.GONE; setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val emojis = listOf("😀","😂","🥰","😍","😊","😇","🤔","😎","😭","😡","👍","👎","👏","🙏","❤️","💔","🌹","🔥","🎉","🎂","🇧🇩","🕌","🌙","⭐","💯","☕","🏏","⚽")
        val grid = GridLayout(this).apply { columnCount = 7; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        for (emoji in emojis) {
            grid.addView(TextView(this).apply {
                text = emoji; textSize = 23f; gravity = Gravity.CENTER
                layoutParams = GridLayout.LayoutParams().apply { width = 0; height = ViewGroup.LayoutParams.WRAP_CONTENT; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); setMargins(dp(2), dp(4), dp(2), dp(4)) }
                setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); currentInputConnection?.commitText(emoji, 1) }
            })
        }
        val bottomBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)); gravity = Gravity.CENTER_VERTICAL }
        bottomBar.addView(simpleKey("কখগ / ABC", 1.5f, special = true) { toggleEmojiPanel() })
        bottomBar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 2f) })
        bottomBar.addView(simpleKey("⌫", 1.0f, special = true) { onBackspace() })
        emojiPanel.addView(grid); emojiPanel.addView(bottomBar)
    }

    private fun toggleEmojiPanel() {
        isEmojiVisible = !isEmojiVisible; isClipboardVisible = false; clipboardPanel.visibility = View.GONE
        if (isEmojiVisible) { emojiPanel.visibility = View.VISIBLE; keysBox.visibility = View.GONE } else { emojiPanel.visibility = View.GONE; keysBox.visibility = View.VISIBLE }
    }
    private fun toggleVoiceTyping() {
        handler.removeCallbacksAndMessages(null)
        if (isListening) { stopVoiceTyping(); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            startActivity(Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        commitWord(); speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { isListening = true; micBtn.text = "🔴"; previewView.text = if (LayoutManager.isBangla(activeLayout)) "বলুন..." else "Speak..." }
                override fun onBeginningOfSpeech() {}; override fun onRmsChanged(rmsdB: Float) {}; override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { isListening = false; micBtn.text = "🎤" }
                override fun onError(error: Int) { isListening = false; micBtn.text = "🎤"; previewView.text = "" }
                override fun onResults(results: Bundle?) {
                    isListening = false; micBtn.text = "🎤"; previewView.text = ""
                    results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { currentInputConnection?.commitText("$it ", 1) }
                }
                override fun onPartialResults(partialResults: Bundle?) { partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { previewView.text = it } }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val lang = if (LayoutManager.isBangla(activeLayout)) "bn-BD" else "en-US"
        speechRecognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM); putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang); putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        })
    }

    private fun stopVoiceTyping() {
        if (isListening) { speechRecognizer?.stopListening(); isListening = false; if (::micBtn.isInitialized) micBtn.text = "🎤"; if (::previewView.isInitialized) previewView.text = "" }
    }

    private fun onKeySpecTap(spec: KeySpec, forceShift: Boolean = false) {
        handler.removeCallbacksAndMessages(null)
        val ic = currentInputConnection ?: return
        val useShift = shift || forceShift
        val rawOut = if (useShift) spec.shift else spec.normal
        val outStr = if (!LayoutManager.isBangla(activeLayout)) applyStylishFont(rawOut) else rawOut
        if (shift && !caps && !forceShift) { shift = false; rebuild() }
        if (isPhoneticMode && rawOut.length == 1) {
            val ch = rawOut[0]; val previous = engine.out
            if (engine.feed(ch)) ic.setComposingText(engine.out, 1)
            else {
                ic.finishComposingText()
                if (previous.isNotEmpty() && !incognitoMode) { dict.learn(previous); smartPredictor.addUserWord(previous) }
                ic.commitText(outStr, 1)
            }
            refreshSuggestions()
        } else {
            ic.commitText(outStr, 1)
            if (LayoutManager.isBangla(activeLayout) && banglaPredictions) refreshDirectSuggestions(outStr)
        }
    }

    private fun refreshDirectSuggestions(lastChar: String) {
        val cands = dict.lookup(lastChar, candViews.size)
        candViews.forEachIndexed { i, tv -> tv.text = if (i < cands.size) cands[i] else "" }
    }
    private fun onSymbol(s: String) {
        handler.removeCallbacksAndMessages(null)
        commitWord()
        currentInputConnection?.commitText(s, 1)
    }

    private fun onSpace() {
        handler.removeCallbacksAndMessages(null)
        val now = System.currentTimeMillis()
        if (doubleSpaceDot && now - lastSpaceTime < 350 && engine.buf.isEmpty()) {
            val ic = currentInputConnection
            val before = ic?.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.endsWith(" ") && before.trim().isNotEmpty()) {
                ic?.deleteSurroundingText(1, 0)
                val dot = if (LayoutManager.isBangla(activeLayout) && dariDefault) "। " else ". "
                ic?.commitText(dot, 1)
                lastSpaceTime = 0L
                return
            }
        }
        lastSpaceTime = now

        val wordToSave = if (isPhoneticMode && engine.out.isNotEmpty()) engine.out else {
            currentInputConnection?.getTextBeforeCursor(30, 0)?.toString()?.trim()?.split("\\s+".toRegex())?.lastOrNull() ?: ""
        }
        commitWord()
        currentInputConnection?.commitText(" ", 1)
        if (wordToSave.isNotEmpty() && !incognitoMode) {
            lastCommittedWord = wordToSave
            smartPredictor.addUserWord(wordToSave)
            val nextCands = smartPredictor.predictNextWords(lastCommittedWord)
            candViews.forEachIndexed { i, tv -> tv.text = if (i < nextCands.size) nextCands[i] else "" }
        }
    }

    private fun onEnter() {
        handler.removeCallbacksAndMessages(null)
        commitWord()
        if (!sendDefaultEditorAction(true)) sendKeyChar('\n')
    }

    private fun onBackspace() {
        val ic = currentInputConnection ?: return
        if (isPhoneticMode && engine.buf.isNotEmpty()) {
            engine.backspace()
            if (engine.buf.isEmpty()) ic.commitText("", 1) else ic.setComposingText(engine.out, 1)
            refreshSuggestions()
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    private fun onShift() {
        handler.removeCallbacksAndMessages(null)
        val now = System.currentTimeMillis()
        when {
            caps -> { caps = false; shift = false }
            shift && now - lastShiftTap < 350 -> caps = true
            else -> shift = !shift
        }
        lastShiftTap = now
        rebuild()
    }

    private fun switchLayout() {
        handler.removeCallbacksAndMessages(null)
        commitWord()
        currentLayoutId = LayoutManager.nextLayout(this, currentLayoutId)
        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putString("active_layout", currentLayoutId).apply()
        shift = false; caps = false; symbols = false
        rebuild()
        refreshSuggestions()
    }

    private fun commitWord(learn: Boolean = true) {
        if (engine.buf.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            if (learn && !incognitoMode) {
                dict.learn(engine.out)
                smartPredictor.addUserWord(engine.out)
            }
        }
        engine.reset()
        refreshSuggestions()
    }

    private fun pickSuggestion(word: String) {
        currentInputConnection?.commitText("$word ", 1)
        if (!incognitoMode) { dict.learn(word); smartPredictor.addUserWord(word) }
        lastCommittedWord = word
        engine.reset()
        val nextCands = smartPredictor.predictNextWords(word)
        candViews.forEachIndexed { i, tv -> tv.text = if (i < nextCands.size) nextCands[i] else "" }
    }

    private fun refreshSuggestions() {
        if (root == null) return
        previewView.text = if (isPhoneticMode) engine.buf else ""
        val cands = if (isPhoneticMode && engine.out.isNotEmpty() && banglaPredictions) dict.lookup(engine.out, candViews.size) else emptyList()
        candViews.forEachIndexed { i, tv -> tv.text = if (i < cands.size) cands[i] else "" }
    }
    private fun createAvroArrowDrawable(type: String, color: Int): Drawable {
        return object : Drawable() {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                strokeJoin = Paint.Join.MITER
            }
            override fun draw(canvas: Canvas) {
                val w = bounds.width().toFloat()
                val h = bounds.height().toFloat()
                val cx = w / 2f
                val cy = h / 2f
                val s = minOf(w, h) * 0.48f

                if (type == "ENTER") {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = s * 0.22f
                    val path = Path().apply {
                        moveTo(cx + s * 0.65f, cy - s * 0.45f)
                        lineTo(cx + s * 0.65f, cy + s * 0.15f)
                        lineTo(cx - s * 0.55f, cy + s * 0.15f)
                    }
                    canvas.drawPath(path, paint)
                    paint.style = Paint.Style.FILL
                    val head = Path().apply {
                        moveTo(cx - s * 0.85f, cy + s * 0.15f)
                        lineTo(cx - s * 0.35f, cy - s * 0.25f)
                        lineTo(cx - s * 0.35f, cy + s * 0.55f)
                        close()
                    }
                    canvas.drawPath(head, paint)
                } else {
                    val isFilled = (type == "SHIFT_ON")
                    paint.style = if (isFilled) Paint.Style.FILL else Paint.Style.STROKE
                    paint.strokeWidth = s * 0.20f
                    val path = Path().apply {
                        moveTo(cx, cy - s * 0.68f)
                        lineTo(cx - s * 0.78f, cy + s * 0.12f)
                        lineTo(cx - s * 0.34f, cy + s * 0.12f)
                        lineTo(cx - s * 0.34f, cy + s * 0.68f)
                        lineTo(cx + s * 0.34f, cy + s * 0.68f)
                        lineTo(cx + s * 0.34f, cy + s * 0.12f)
                        lineTo(cx + s * 0.78f, cy + s * 0.12f)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
            }
            override fun setAlpha(alpha: Int) { paint.alpha = alpha }
            override fun setColorFilter(cf: ColorFilter?) { paint.colorFilter = cf }
            override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
        }
    }

    private fun iconActionKey(type: String, weight: Float, active: Boolean = false, onTap: () -> Unit): FrameLayout {
        return FrameLayout(this).apply {
            background = keyBackground(special = true, active = active)
            layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), weight).apply {
                setMargins(dp(2), dp(3), dp(2), dp(3))
            }
            val iv = ImageView(this@BanglaImeService).apply {
                setImageDrawable(createAvroArrowDrawable(type, if (active) cBg else cText))
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(8), dp(8), dp(8), dp(8))
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            }
            addView(iv)
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onTap()
            }
        }
    }

    private fun rebuild() {
        if (root == null) return
        keysBox.removeAllViews()
        val isBn = LayoutManager.isBangla(activeLayout)

        if (symbols) {
            val numRow1 = if (banglaDigits) listOf("১", "২", "৩", "৪", "৫", "৬", "৭", "৮", "৯", "০")
            else listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
            keysBox.addView(rowList(numRow1.map { ch -> simpleKey(ch) { onSymbol(ch) } }))

            val s2 = listOf("@", "#", "৳", "%", "&", "-", "+", "(", ")")
            val s3 = listOf(if (banglaDigits) "১২৩⇄123" else "123⇄১২৩", "*", "\"", "'", ":", ";", "!", "?", "/")
            keysBox.addView(rowList(s2.map { ch -> simpleKey(ch) { onSymbol(ch) } }))
            keysBox.addView(rowList(s3.mapIndexed { idx, ch ->
                if (idx == 0) simpleKey(ch, 1.4f, special = true) { banglaDigits = !banglaDigits; rebuild() }
                else simpleKey(ch) { onSymbol(ch) }
            } + listOf(backspaceKey(1.4f))))
        } else {
            val rows = LayoutManager.getLayout(this, activeLayout)
            keysBox.addView(rowList(rows[0].map { spec ->
                val n = if (!isBn) applyStylishFont(spec.normal) else spec.normal
                val s = if (!isBn) applyStylishFont(spec.shift) else spec.shift
                dualKey(mainLabel = if (shift) s else n, hintLabel = if (shift) n else s, onLongTap = { onKeySpecTap(spec, forceShift = true) }) { onKeySpecTap(spec) }
            }))
            keysBox.addView(rowList(rows[1].map { spec ->
                val n = if (!isBn) applyStylishFont(spec.normal) else spec.normal
                val s = if (!isBn) applyStylishFont(spec.shift) else spec.shift
                dualKey(mainLabel = if (shift) s else n, hintLabel = if (shift) n else s, onLongTap = { onKeySpecTap(spec, forceShift = true) }) { onKeySpecTap(spec) }
            }))
            keysBox.addView(rowList(listOf(gap(0.4f)) + rows[2].map { spec ->
                val n = if (!isBn) applyStylishFont(spec.normal) else spec.normal
                val s = if (!isBn) applyStylishFont(spec.shift) else spec.shift
                dualKey(mainLabel = if (shift) s else n, hintLabel = if (shift) n else s, onLongTap = { onKeySpecTap(spec, forceShift = true) }) { onKeySpecTap(spec) }
            } + listOf(gap(0.4f))))

            val shiftType = if (shift || caps) "SHIFT_ON" else "SHIFT_OFF"
            keysBox.addView(rowList(listOf(iconActionKey(shiftType, 1.45f, active = caps) { onShift() }) + rows[3].map { spec ->
                val n = if (!isBn) applyStylishFont(spec.normal) else spec.normal
                val s = if (!isBn) applyStylishFont(spec.shift) else spec.shift
                dualKey(mainLabel = if (shift) s else n, hintLabel = if (shift) n else s, onLongTap = { onKeySpecTap(spec, forceShift = true) }) { onKeySpecTap(spec) }
            } + listOf(backspaceKey(1.45f))))
        }

        val spaceLabel = LayoutManager.label(activeLayout)
        val space = simpleKey(spaceLabel, 3.3f) { onSpace() }
        space.setOnLongClickListener { (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker(); true }

        keysBox.addView(row(
            simpleKey(if (symbols) (if (isBn) "কখগ" else "ABC") else (if (isBn) "?১২৩" else "?123"), 1.3f, special = true) { symbols = !symbols; commitWord(); rebuild() },
            simpleKey("🌐", 1.1f, special = true) { switchLayout() },
            simpleKey(",", 0.9f) { onSymbol(",") },
            space,
            simpleKey(if (isBn && dariDefault) "।" else ".", 0.9f) { onSymbol(if (isBn && dariDefault) "।" else ".") },
            simpleKey("😊", 1.0f, special = true) { toggleEmojiPanel() },
            iconActionKey("ENTER", 1.3f) { onEnter() }
        ))
        keysBox.post { mapKeyHitBoxes() }
    }
    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; for (v in views) addView(v)
    }

    private fun rowList(views: List<View>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; for (v in views) addView(v)
    }

    private fun gap(weight: Float) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), weight)
    }

    private fun showKeyPopup(anchor: View, text: String) {
        if (isGliding || !keyPopupEnabled) return
        try {
            keyPopup?.dismiss()
            val tv = TextView(this).apply {
                this.text = text; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = GradientDrawable().apply { cornerRadius = dp(8).toFloat(); setColor(cAccent) }
                setPadding(dp(12), dp(6), dp(12), dp(6))
            }
            val pw = PopupWindow(tv, dp(52), dp(56), false)
            val loc = IntArray(2); anchor.getLocationInWindow(loc)
            pw.showAtLocation(anchor, Gravity.NO_GRAVITY, loc[0] + (anchor.width - dp(52)) / 2, loc[1] - dp(60))
            keyPopup = pw
        } catch (_: Exception) {}
    }

    private fun dualKey(mainLabel: String, hintLabel: String, weight: Float = 1f, onLongTap: (() -> Unit)? = null, onTap: () -> Unit): FrameLayout {
        val frame = FrameLayout(this).apply {
            tag = mainLabel; background = keyBackground(special = false, active = false)
            layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), weight).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
        }
        if (hintLabel.isNotEmpty() && hintLabel != mainLabel) {
            frame.addView(TextView(this).apply {
                text = hintLabel; textSize = 10f; setTextColor(cHint); gravity = Gravity.TOP or Gravity.END
                setPadding(0, dp(2), dp(4), 0)
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
            })
        }
        frame.addView(TextView(this).apply {
            text = mainLabel; textSize = 19f; setTextColor(cText); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0)
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        })
        var longPressed = false
        val longPressRunnable = Runnable {
            if (!isGliding && hintLabel.isNotEmpty() && onLongTap != null) {
                longPressed = true; frame.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); showKeyPopup(frame, hintLabel)
            }
        }
        frame.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    longPressed = false; v.isPressed = true; v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showKeyPopup(v, mainLabel); handler.postDelayed(longPressRunnable, 320)
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false; handler.removeCallbacks(longPressRunnable); keyPopup?.dismiss()
                    if (!isGliding) { if (longPressed && onLongTap != null) onLongTap() else onTap() }
                }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> {
                    v.isPressed = false; handler.removeCallbacks(longPressRunnable); keyPopup?.dismiss()
                }
            }
            true
        }
        return frame
    }

    private fun simpleKey(label: String, weight: Float = 1f, special: Boolean = false, active: Boolean = false, onTap: () -> Unit): TextView =
        TextView(this).apply {
            text = label; gravity = Gravity.CENTER; textSize = if (label.length > 3) 13f else 17f
            setTextColor(if (active) cBg else cText); background = keyBackground(special, active)
            layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), weight).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
            setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onTap() }
        }

    private fun backspaceKey(weight: Float): TextView {
        var repeating = false
        val repeat = object : Runnable { override fun run() { if (repeating) { onBackspace(); handler.postDelayed(this, 60) } } }
        return simpleKey("⌫", weight, special = true) {}.apply {
            setOnTouchListener { v, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { v.isPressed = true; v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onBackspace(); repeating = true; handler.postDelayed(repeat, 380) }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.isPressed = false; repeating = false; handler.removeCallbacks(repeat) }
                }
                true
            }
        }
    }

    private fun keyBackground(special: Boolean, active: Boolean): StateListDrawable {
        val normalColor = when { active -> cAccent; special -> cSpecial; else -> cKey }
        val downColor = if (special) cSpecialDown else cKeyDown
        val r = dp(6).toFloat()
        val normal = GradientDrawable().apply {
            cornerRadius = r; setColor(normalColor)
            if (showKeyBorders && !hasCustomPhoto) setStroke(1, Color.parseColor("#3F4247"))
        }
        val pressed = GradientDrawable().apply { cornerRadius = r; setColor(downColor) }
        return StateListDrawable().apply { addState(intArrayOf(android.R.attr.state_pressed), pressed); addState(intArrayOf(), normal) }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
