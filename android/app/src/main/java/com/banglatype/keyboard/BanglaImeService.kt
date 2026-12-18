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
    private var numpadMode = false
    private var banglaDigits = true
    private var lastShiftTap = 0L
    private var isListening = false

    private var fontBarVisible = false
    private var activeFontIndex = 0
    private var activeBanglaFontIndex = 0
    private val enFontLabels = listOf(
        "Default", "𝒲𝓇𝒾𝓉𝓉ℯ𝓃", "𝐁𝐎𝐋𝐃", "𝑖𝑡𝑎𝑙𝑖𝑐", "𝕆𝕦𝕥𝕝𝕚𝕟𝕖", "ᴄᴀᴘɪᴛᴀʟ"
    )

    private var showKeyBorders = true
    private var banglaPredictions = true
    private var doubleSpaceDot = true
    private var keyPopupEnabled = true
    private var dariDefault = true
    private var incognitoMode = false
    private var oneHandedMode = 0
    private var keyHeightDp = 50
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
    private lateinit var stickerPanel: LinearLayout
    private lateinit var stickerGrid: GridLayout
    private lateinit var fontScrollBar: HorizontalScrollView
    private lateinit var suggestionRow: LinearLayout
    private lateinit var previewView: TextView
    private lateinit var micBtn: TextView
    private val candViews = ArrayList<TextView>()

    private val clipHistory = mutableListOf<String>()
    private var isClipboardVisible = false
    private var isEmojiVisible = false
    private var isStickerVisible = false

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
        keyHeightDp = prefs.getInt("key_height_dp", 50)
        activeBanglaFontIndex = prefs.getInt("bangla_font_idx", 0)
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
        cBg = if (hasCustomPhoto) Color.TRANSPARENT else p.bg
        cKey = if (hasCustomPhoto) Color.parseColor("#B32B2C2F") else p.key
        cKeyDown = if (hasCustomPhoto) Color.parseColor("#E64A4C50") else p.keyDown
        cSpecial = if (hasCustomPhoto) Color.parseColor("#CC1D1E20") else p.special
        cSpecialDown = if (hasCustomPhoto) Color.parseColor("#E6383A3E") else p.specialDown
        cText = if (hasCustomPhoto) Color.WHITE else p.text
        cHint = if (hasCustomPhoto) Color.parseColor("#D0D5DD") else p.hint
        cAccent = if (hasCustomPhoto) Color.parseColor("#4CC9A0") else p.accent
        applyRootBackground(photoFile, p.bg)
    }
    private fun applyRootBackground(photoFile: File, fallbackBg: Int) {
        val r = root ?: return
        if (!hasCustomPhoto) { r.setBackgroundColor(cBg); return }
        try {
            val opts = BitmapFactory.Options().apply {
                inSampleSize = 2
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = BitmapFactory.decodeFile(photoFile.absolutePath, opts) ?: run {
                r.setBackgroundColor(fallbackBg); return
            }
            val darkened = bmp.copy(Bitmap.Config.ARGB_8888, true)
            Canvas(darkened).drawRect(
                0f, 0f, darkened.width.toFloat(), darkened.height.toFloat(),
                Paint().apply { color = Color.parseColor("#75000000") }
            )
            r.background = BitmapDrawable(resources, darkened)
            bmp.recycle()
        } catch (_: Exception) { r.setBackgroundColor(fallbackBg) }
    }

    override fun onCreate() {
        super.onCreate()
        val json = assets.open("layouts/phonetic.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        engine = Engine(JSONObject(json), nukta = "single")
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
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        r.addView(mainWrapper)

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(2))
        }
        bar.addView(createTopToolBtn("📋") { toggleClipboardPanel() })
        bar.addView(createTopToolBtn("123") { toggleNumpadMode() })
        bar.addView(createTopToolBtn("Aa") { toggleFontBar() })
        bar.addView(createTopToolBtn("✨") { toggleStickerPanel() })
        bar.addView(createTopToolBtn("🤚") { cycleOneHandedMode() })
        bar.addView(createTopToolBtn("↕️") { cycleKeyboardHeight() })
        setupSuggestionAndFontBars(bar)
        mainWrapper.addView(bar)
        initPanelsAndKeysBox()
        applyOneHandedLayout(); rebuild(); refreshSuggestions()
        return r
    }
    private fun setupSuggestionAndFontBars(bar: LinearLayout) {
        val bnTf = BanglaFontHelper.getTypeface(this, activeBanglaFontIndex)
        suggestionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f)
        }
        previewView = TextView(this).apply {
            textSize = 12f; setTextColor(cHint); typeface = bnTf; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 0.7f)
        }
        suggestionRow.addView(previewView)
        candViews.clear()
        repeat(3) {
            val tv = TextView(this).apply {
                textSize = 16f; setTextColor(cText); typeface = bnTf; gravity = Gravity.CENTER
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1.1f)
                setOnClickListener { val w = text.toString(); if (w.isNotEmpty()) pickSuggestion(w) }
            }
            candViews.add(tv); suggestionRow.addView(tv)
        }
        bar.addView(suggestionRow)
        setupFontScrollBar()
        bar.addView(fontScrollBar)
        micBtn = TextView(this).apply {
            text = "🎤"; textSize = 17f; gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(38))
            setOnClickListener { toggleVoiceTyping() }
        }
        bar.addView(micBtn)
    }

    private fun initPanelsAndKeysBox() {
        setupClipboardPanel(); mainWrapper.addView(clipboardPanel)
        setupEmojiPanel(); mainWrapper.addView(emojiPanel)
        setupStickerPanel(); mainWrapper.addView(stickerPanel)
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
    }

    private fun toggleNumpadMode() {
        numpadMode = !numpadMode; symbols = false
        isClipboardVisible = false; isEmojiVisible = false; isStickerVisible = false
        clipboardPanel.visibility = View.GONE; emojiPanel.visibility = View.GONE; stickerPanel.visibility = View.GONE
        keysBox.visibility = View.VISIBLE; rebuild()
    }
    private fun setupFontScrollBar() {
        fontScrollBar = HorizontalScrollView(this).apply {
            visibility = View.GONE
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1f)
        }
        fontScrollBar.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        })
        populateFontChips()
    }

    private fun populateFontChips() {
        val row = fontScrollBar.getChildAt(0) as? LinearLayout ?: return
        row.removeAllViews()
        val isBn = LayoutManager.isBangla(activeLayout)
        val labels = if (isBn) BanglaFontHelper.ITEMS.map { it.label } else enFontLabels
        val selected = if (isBn) activeBanglaFontIndex else activeFontIndex
        labels.forEachIndexed { idx, label ->
            val chip = TextView(this).apply {
                text = label; textSize = 13f
                if (isBn) typeface = BanglaFontHelper.getTypeface(this@BanglaImeService, idx)
                setTextColor(if (idx == selected) Color.BLACK else cText)
                background = GradientDrawable().apply {
                    cornerRadius = dp(12).toFloat()
                    setColor(if (idx == selected) cAccent else cSpecial)
                }
                setPadding(dp(10), dp(4), dp(10), dp(4))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(dp(3), 0, dp(3), 0) }
                setOnClickListener {
                    if (isBn) {
                        activeBanglaFontIndex = idx
                        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putInt("bangla_font_idx", idx).apply()
                        val tf = BanglaFontHelper.getTypeface(this@BanglaImeService, idx)
                        previewView.typeface = tf
                        candViews.forEach { cv -> cv.typeface = tf }
                    } else activeFontIndex = idx
                    populateFontChips(); rebuild()
                }
            }
            row.addView(chip)
        }
    }

    private fun toggleFontBar() {
        fontBarVisible = !fontBarVisible
        if (fontBarVisible) populateFontChips()
        fontScrollBar.visibility = if (fontBarVisible) View.VISIBLE else View.GONE
        suggestionRow.visibility = if (fontBarVisible) View.GONE else View.VISIBLE
    }

    private fun applyStylishFont(text: String): String {
        if (activeFontIndex == 0) return text
        val base = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
        val maps = listOf(
            "",
            "𝒜ℬ𝒞𝒟ℰℱ𝒢ℋℐ𝒥𝒦ℒℳ𝒩𝒪𝒫𝒬ℛ𝒮𝒯𝒰𝒱𝒲𝒳𝒴𝒵𝒶𝒷𝒸𝒹ℯ𝒻ℊ𝒽𝒾𝒿𝓀𝓁𝓂𝓃ℴ𝓅𝓆𝓇𝓈𝓉𝓊𝓋𝓌𝓍𝓎𝓏",
            "𝐀𝐁𝐂𝐃𝐄𝐅𝐆𝐇𝐈𝐉𝐊𝐋𝐌𝐍𝐎𝐏𝐐𝐑𝐒𝐓𝐔𝐕𝐖𝐗𝐘𝐙𝐚𝐛𝐜𝐝𝐞𝐟𝐠𝐡𝐢𝐣𝐤𝐥𝐦𝐧𝐨𝐩𝐪𝐫𝐬𝐭𝐮𝐯𝐰𝐱𝐲𝐳",
            "𝐴𝐵𝐶𝐷𝐸𝐹𝐺𝐻𝐼𝐽𝐾𝐿𝑀𝑁𝑂𝑃𝑄𝑅𝑆𝑇𝑈𝑉𝑊𝑋𝑌𝑍𝑎𝑏𝑐𝑑𝑒𝑓𝑔ℎ𝑖𝑗𝑘𝑙𝑚𝑛𝑜𝑝𝑞𝑟𝑠𝑡𝑢𝑣𝑤𝑥𝑦𝑧",
            "𝔸𝔹ℂ𝔻𝔼𝔽𝔾ℍ𝕀𝕁𝕂𝕃𝕄ℕ𝕆ℙℚℝ𝕊𝕋𝕌𝕍𝕎𝕏𝕐ℤ𝕒𝕓𝕔𝕕𝕖𝕗𝕘𝕙𝕚𝕛𝕜𝕝𝕞𝕟𝕠𝕡𝕢𝕣𝕤𝕥𝕦𝕧𝕨𝕩𝕪𝕫",
            "ᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢᴀʙᴄᴅᴇғɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ"
        )
        val target = maps[activeFontIndex].codePoints().toArray()
        val sb = StringBuilder()
        for (ch in text) {
            val i = base.indexOf(ch)
            if (i != -1 && i < target.size) sb.appendCodePoint(target[i]) else sb.append(ch)
        }
        return sb.toString()
    }
    private fun createTopToolBtn(icon: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = icon; textSize = if (icon == "Aa" || icon == "123") 12f else 14f; setTextColor(cText)
        if (icon == "Aa" || icon == "123") setTypeface(null, Typeface.BOLD)
        gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(dp(28), dp(38))
        setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onClick() }
    }

    private fun cycleOneHandedMode() {
        oneHandedMode = (oneHandedMode + 1) % 3
        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putInt("one_handed_mode", oneHandedMode).apply()
        applyOneHandedLayout()
    }

    private fun applyOneHandedLayout() {
        if (!::mainWrapper.isInitialized) return
        val w = resources.displayMetrics.widthPixels
        val p = mainWrapper.layoutParams as LinearLayout.LayoutParams
        when (oneHandedMode) {
            1 -> { p.width = (w * 0.82f).toInt(); p.gravity = Gravity.END }
            2 -> { p.width = (w * 0.82f).toInt(); p.gravity = Gravity.START }
            else -> { p.width = ViewGroup.LayoutParams.MATCH_PARENT; p.gravity = Gravity.CENTER_HORIZONTAL }
        }
        mainWrapper.layoutParams = p; keysBox.post { mapKeyHitBoxes() }
    }

    private fun cycleKeyboardHeight() {
        keyHeightDp = when (keyHeightDp) { 50 -> 56; 56 -> 44; else -> 50 }
        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putInt("key_height_dp", keyHeightDp).apply()
        rebuild()
    }

    private fun mapKeyHitBoxes() {
        keyHitBoxes.clear()
        for (i in 0 until keysBox.childCount) {
            val rowView = keysBox.getChildAt(i) as? LinearLayout ?: continue
            for (j in 0 until rowView.childCount) {
                val cell = rowView.getChildAt(j); val t = cell.tag as? String ?: continue
                keyHitBoxes.add(Rect(cell.left + rowView.left, cell.top + rowView.top, cell.right + rowView.left, cell.bottom + rowView.top) to t)
            }
        }
    }

    private fun findKeyAt(x: Int, y: Int): String? = keyHitBoxes.firstOrNull { it.first.contains(x, y) }?.second

    private fun finishGlideGesture(swipedText: String) {
        val ic = currentInputConnection ?: return
        previewView.text = ""
        val word = if (isPhoneticMode) {
            swipedText.forEach { engine.feed(it) }; ic.finishComposingText()
            engine.out.ifEmpty { swipedText }.also { engine.reset() }
        } else {
            val best = dict.lookup(swipedText.take(2), 3).firstOrNull() ?: swipedText
            if (LayoutManager.isBangla(activeLayout)) best else applyStylishFont(best)
        }
        ic.commitText("$word ", 1)
        if (!incognitoMode) { dict.learn(word); smartPredictor.addUserWord(word) }
        lastCommittedWord = word
        val nextCands = smartPredictor.predictNextWords(word)
        candViews.forEachIndexed { i, tv -> tv.text = nextCands.getOrElse(i) { "" } }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        handler.removeCallbacksAndMessages(null); keyPopup?.dismiss(); engine.reset()
        loadPaletteAndBackground(); isClipboardVisible = false; isEmojiVisible = false; isStickerVisible = false
        if (::clipboardPanel.isInitialized) clipboardPanel.visibility = View.GONE
        if (::emojiPanel.isInitialized) emojiPanel.visibility = View.GONE
        if (::stickerPanel.isInitialized) stickerPanel.visibility = View.GONE
        if (::keysBox.isInitialized) keysBox.visibility = View.VISIBLE
        plain = isPlainField(info)
        if (!restarting) { shift = false; caps = false; symbols = false; numpadMode = false }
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
        val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.addPrimaryClipChangedListener {
            if (incognitoMode) return@addPrimaryClipChangedListener
            val txt = cb.primaryClip?.getItemAt(0)?.text?.toString()
            if (!txt.isNullOrBlank()) {
                clipHistory.remove(txt); clipHistory.add(0, txt)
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
        isClipboardVisible = !isClipboardVisible; isEmojiVisible = false; isStickerVisible = false
        emojiPanel.visibility = View.GONE; stickerPanel.visibility = View.GONE
        if (isClipboardVisible) {
            clipboardList.removeAllViews()
            clipboardList.addView(TextView(this).apply { text = "📋 ক্লিপবোর্ড হিস্ট্রি"; setTextColor(cHint); textSize = 13f; setPadding(dp(4), dp(2), dp(4), dp(8)) })
            if (clipHistory.isEmpty()) {
                clipboardList.addView(TextView(this).apply { text = "এখনো কোনো লেখা কপি করা হয়নি।"; setTextColor(cText); setPadding(dp(8), dp(16), dp(8), dp(16)) })
            } else clipHistory.forEach { item ->
                clipboardList.addView(TextView(this).apply {
                    text = item; setTextColor(cText); textSize = 15f; maxLines = 2; ellipsize = TextUtils.TruncateAt.END
                    background = keyBackground(false, false); setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, dp(6)) }
                    setOnClickListener { currentInputConnection?.commitText(item, 1); toggleClipboardPanel() }
                })
            }
            clipboardPanel.visibility = View.VISIBLE; keysBox.visibility = View.GONE
        } else { clipboardPanel.visibility = View.GONE; keysBox.visibility = View.VISIBLE }
    }
    private fun setupEmojiPanel() {
        emojiPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220))
            visibility = View.GONE; setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        val emojis = listOf("😀","😂","🥰","😍","😊","😇","🤔","😎","😭","😡","👍","👎","👏","🙏","❤️","💔","🌹","🔥","🎉","🎂","🇧🇩","🕌","🌙","⭐","💯","☕","🏏","⚽")
        val grid = GridLayout(this).apply { columnCount = 7; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) }
        emojis.forEach { emoji ->
            grid.addView(TextView(this).apply {
                text = emoji; textSize = 23f; gravity = Gravity.CENTER
                layoutParams = GridLayout.LayoutParams().apply { width = 0; height = ViewGroup.LayoutParams.WRAP_CONTENT; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); setMargins(dp(2), dp(4), dp(2), dp(4)) }
                setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); currentInputConnection?.commitText(emoji, 1) }
            })
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)) }
        bar.addView(simpleKey("কখগ / ABC", 1.5f, special = true) { toggleEmojiPanel() })
        bar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 2f) })
        bar.addView(simpleKey("⌫", 1.0f, special = true) { onBackspace() })
        emojiPanel.addView(grid); emojiPanel.addView(bar)
    }

    private fun toggleEmojiPanel() {
        isEmojiVisible = !isEmojiVisible; isClipboardVisible = false; isStickerVisible = false
        clipboardPanel.visibility = View.GONE; stickerPanel.visibility = View.GONE
        emojiPanel.visibility = if (isEmojiVisible) View.VISIBLE else View.GONE
        keysBox.visibility = if (isEmojiVisible) View.GONE else View.VISIBLE
    }

    private fun setupStickerPanel() {
        stickerPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(220))
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        stickerGrid = GridLayout(this).apply {
            columnCount = 3; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)) }
        bar.addView(simpleKey("কিবোর্ডে ফিরুন", 2f, special = true) { toggleStickerPanel() })
        stickerPanel.addView(stickerGrid); stickerPanel.addView(bar)
    }

    private fun toggleStickerPanel() {
        isStickerVisible = !isStickerVisible; isClipboardVisible = false; isEmojiVisible = false
        clipboardPanel.visibility = View.GONE; emojiPanel.visibility = View.GONE
        if (isStickerVisible) {
            stickerGrid.removeAllViews()
            val typed = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString()?.trim().orEmpty().ifEmpty { "বাংলা" }
            val tf = BanglaFontHelper.getTypeface(this, activeBanglaFontIndex)
            TextStickerHelper.STYLES.forEach { st ->
                val iv = ImageView(this).apply {
                    setImageBitmap(TextStickerHelper.renderBitmap(typed, st, tf, 256))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    background = keyBackground(special = true, active = false)
                    layoutParams = GridLayout.LayoutParams().apply { width = 0; height = dp(82); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f); setMargins(dp(3), dp(3), dp(3), dp(3)) }
                    setOnClickListener {
                        if (!TextStickerHelper.sendSticker(this@BanglaImeService, currentInputConnection, typed, st, activeBanglaFontIndex)) {
                            Toast.makeText(this@BanglaImeService, "এই অ্যাপটি সরাসরি স্টিকার সমর্থন করে না", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                stickerGrid.addView(iv)
            }
            stickerPanel.visibility = View.VISIBLE; keysBox.visibility = View.GONE
        } else { stickerPanel.visibility = View.GONE; keysBox.visibility = View.VISIBLE }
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

    private val bijoyVowelMap = mapOf("া" to "আ", "ি" to "ই", "ী" to "ঈ", "ু" to "উ", "ূ" to "ঊ", "ে" to "এ", "ৈ" to "ঐ")

    private fun onKeySpecTap(spec: KeySpec, forceHint: Boolean = false) {
        handler.removeCallbacksAndMessages(null)
        val ic = currentInputConnection ?: return
        val hint = if (shift) spec.shiftHint.ifEmpty { spec.normal } else spec.normalHint.ifEmpty { spec.shift }
        val rawOut = if (forceHint) hint else (if (shift) spec.shift else spec.normal)
        val outStr = if (!LayoutManager.isBangla(activeLayout)) applyStylishFont(rawOut) else rawOut
        if (shift && !caps && !forceHint) { shift = false; rebuild() }
        if (isPhoneticMode && rawOut.length == 1) {
            val prev = engine.out
            if (engine.feed(rawOut[0])) ic.setComposingText(engine.out, 1)
            else {
                ic.finishComposingText()
                if (prev.isNotEmpty() && !incognitoMode) { dict.learn(prev); smartPredictor.addUserWord(prev) }
                ic.commitText(outStr, 1)
            }
            refreshSuggestions()
        } else {
            val mapped = if (activeLayout == LayoutManager.BIJOY) bijoyVowelMap[outStr] else null
            if (mapped != null && ic.getTextBeforeCursor(1, 0)?.toString() == "্") {
                ic.deleteSurroundingText(1, 0); ic.commitText(mapped, 1)
            } else ic.commitText(outStr, 1)
            if (LayoutManager.isBangla(activeLayout) && banglaPredictions) refreshDirectSuggestions(mapped ?: outStr)
        }
    }

    private fun refreshDirectSuggestions(lastChar: String) {
        val cands = dict.lookup(lastChar, candViews.size)
        candViews.forEachIndexed { i, tv -> tv.text = cands.getOrElse(i) { "" } }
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
            val next = smartPredictor.predictNextWords(wordToSave)
            candViews.forEachIndexed { i, tv -> tv.text = next.getOrElse(i) { "" } }
        }
    }

    private fun onEnter() {
        handler.removeCallbacksAndMessages(null); commitWord()
        if (!sendDefaultEditorAction(true)) sendKeyChar('\n')
    }

    private fun onBackspace() {
        val ic = currentInputConnection ?: return
        if (isPhoneticMode && engine.buf.isNotEmpty()) {
            engine.backspace()
            if (engine.buf.isEmpty()) ic.commitText("", 1) else ic.setComposingText(engine.out, 1)
            refreshSuggestions()
        } else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }

    private fun onShift() {
        handler.removeCallbacksAndMessages(null)
        val now = System.currentTimeMillis()
        when { caps -> { caps = false; shift = false }; shift && now - lastShiftTap < 350 -> caps = true; else -> shift = !shift }
        lastShiftTap = now; rebuild()
    }

    private fun switchLayout() {
        handler.removeCallbacksAndMessages(null); commitWord()
        currentLayoutId = LayoutManager.nextLayout(this, currentLayoutId)
        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putString("active_layout", currentLayoutId).apply()
        shift = false; caps = false; symbols = false; numpadMode = false
        if (fontBarVisible) populateFontChips()
        rebuild(); refreshSuggestions()
    }

    private fun commitWord(learn: Boolean = true) {
        if (engine.buf.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            if (learn && !incognitoMode) { dict.learn(engine.out); smartPredictor.addUserWord(engine.out) }
        }
        engine.reset(); refreshSuggestions()
    }

    private fun pickSuggestion(word: String) {
        currentInputConnection?.commitText("$word ", 1)
        if (!incognitoMode) { dict.learn(word); smartPredictor.addUserWord(word) }
        lastCommittedWord = word; engine.reset()
        val next = smartPredictor.predictNextWords(word)
        candViews.forEachIndexed { i, tv -> tv.text = next.getOrElse(i) { "" } }
    }

    private fun refreshSuggestions() {
        if (root == null) return
        previewView.text = if (isPhoneticMode) engine.buf else ""
        val cands = if (isPhoneticMode && engine.out.isNotEmpty() && banglaPredictions) dict.lookup(engine.out, candViews.size) else emptyList()
        candViews.forEachIndexed { i, tv -> tv.text = cands.getOrElse(i) { "" } }
    }
    private fun createAvroArrowDrawable(type: String, color: Int): Drawable = object : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; strokeJoin = Paint.Join.MITER
        }
        override fun draw(canvas: Canvas) {
            val cx = bounds.width() / 2f; val cy = bounds.height() / 2f
            val s = minOf(bounds.width(), bounds.height()) * 0.30f
            if (type == "ENTER") {
                paint.style = Paint.Style.STROKE; paint.strokeWidth = s * 0.24f
                canvas.drawPath(Path().apply {
                    moveTo(cx + s * 0.65f, cy - s * 0.45f)
                    lineTo(cx + s * 0.65f, cy + s * 0.15f)
                    lineTo(cx - s * 0.55f, cy + s * 0.15f)
                }, paint)
                paint.style = Paint.Style.FILL
                canvas.drawPath(Path().apply {
                    moveTo(cx - s * 0.85f, cy + s * 0.15f)
                    lineTo(cx - s * 0.35f, cy - s * 0.25f)
                    lineTo(cx - s * 0.35f, cy + s * 0.55f); close()
                }, paint)
            } else {
                paint.style = if (type == "SHIFT_ON") Paint.Style.FILL else Paint.Style.STROKE
                paint.strokeWidth = s * 0.22f
                canvas.drawPath(Path().apply {
                    moveTo(cx, cy - s * 0.68f); lineTo(cx - s * 0.78f, cy + s * 0.12f)
                    lineTo(cx - s * 0.34f, cy + s * 0.12f); lineTo(cx - s * 0.34f, cy + s * 0.68f)
                    lineTo(cx + s * 0.34f, cy + s * 0.68f); lineTo(cx + s * 0.34f, cy + s * 0.12f)
                    lineTo(cx + s * 0.78f, cy + s * 0.12f); close()
                }, paint)
            }
        }
        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(cf: ColorFilter?) { paint.colorFilter = cf }
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private fun iconActionKey(type: String, weight: Float, active: Boolean = false, onTap: () -> Unit) =
        FrameLayout(this).apply {
            background = keyBackground(special = true, active = active)
            layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), weight).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
            addView(ImageView(this@BanglaImeService).apply {
                setImageDrawable(createAvroArrowDrawable(type, if (active) cBg else cText))
                scaleType = ImageView.ScaleType.FIT_CENTER; setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            })
            setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); onTap() }
        }

    private fun buildNumpadRows() {
        val altTop = if (banglaDigits) listOf("1","2","3","4","5","6","7","8","9","0")
                     else listOf("১","২","৩","৪","৫","৬","৭","৮","৯","০")
        keysBox.addView(rowList(altTop.map { ch -> simpleKey(ch) { onSymbol(ch) } }))
        val grid = if (banglaDigits) listOf(
            listOf("+", "১", "২", "৩", "⌫"), listOf("-", "৪", "৫", "৬", "SPACE"),
            listOf("*", "৭", "৮", "৯", "123"), listOf("/", "অকখ", "০", ".", "ENTER")
        ) else listOf(
            listOf("+", "1", "2", "3", "⌫"), listOf("-", "4", "5", "6", "SPACE"),
            listOf("*", "7", "8", "9", "১২৩"), listOf("/", "ABC", "0", ".", "ENTER")
        )
        grid.forEach { r ->
            keysBox.addView(rowList(r.map { k ->
                when (k) {
                    "⌫" -> backspaceKey(1.1f)
                    "ENTER" -> iconActionKey("ENTER", 1.1f) { onEnter() }
                    "SPACE" -> simpleKey("␣", 1.1f, special = true) { onSpace() }
                    "123", "১২৩" -> simpleKey(k, 1.1f, special = true) { banglaDigits = !banglaDigits; rebuild() }
                    "অকখ", "ABC" -> simpleKey(k, 1.0f, special = true) { numpadMode = false; rebuild() }
                    else -> simpleKey(k, 1.0f, special = k in listOf("+","-","*","/")) { onSymbol(k) }
                }
            }))
        }
    }
    private fun specToKey(spec: KeySpec, isBn: Boolean): View {
        val n = if (!isBn) applyStylishFont(spec.normal) else spec.normal
        val s = if (!isBn) applyStylishFont(spec.shift) else spec.shift
        val nh = if (!isBn && spec.normalHint.isNotEmpty()) applyStylishFont(spec.normalHint) else spec.normalHint
        val sh = if (!isBn && spec.shiftHint.isNotEmpty()) applyStylishFont(spec.shiftHint) else spec.shiftHint
        val main = if (shift) s else n
        val hint = if (shift) sh.ifEmpty { n } else nh.ifEmpty { s }
        return dualKey(main, hint, isBn = isBn, onLongTap = { onKeySpecTap(spec, forceHint = true) }) {
            onKeySpecTap(spec)
        }
    }

    private fun rebuild() {
        if (root == null) return
        keysBox.removeAllViews()
        val isBn = LayoutManager.isBangla(activeLayout)
        if (numpadMode) {
            buildNumpadRows()
            keysBox.post { mapKeyHitBoxes() }
            return
        }
        if (symbols) {
            val nums = if (banglaDigits) listOf("১","২","৩","৪","৫","৬","৭","৮","৯","০")
                       else listOf("1","2","3","4","5","6","7","8","9","0")
            keysBox.addView(rowList(nums.map { ch -> simpleKey(ch) { onSymbol(ch) } }))
            val s2 = listOf("@", "#", "৳", "%", "&", "-", "+", "(", ")")
            val s3 = listOf("*", "\"", "'", ":", ";", "!", "?", "/", "_")
            keysBox.addView(rowList(s2.map { ch -> simpleKey(ch) { onSymbol(ch) } }))
            keysBox.addView(rowList(s3.map { ch -> simpleKey(ch) { onSymbol(ch) } } + listOf(backspaceKey(1.4f))))
        } else {
            val rows = LayoutManager.getLayout(this, activeLayout)
            keysBox.addView(rowList(rows[0].map { specToKey(it, isBn) }))
            keysBox.addView(rowList(rows[1].map { specToKey(it, isBn) }))
            keysBox.addView(rowList(listOf(gap(0.4f)) + rows[2].map { specToKey(it, isBn) } + listOf(gap(0.4f))))
            val shiftType = if (shift || caps) "SHIFT_ON" else "SHIFT_OFF"
            keysBox.addView(rowList(
                listOf(iconActionKey(shiftType, 1.45f, active = caps) { onShift() }) +
                rows[3].map { specToKey(it, isBn) } +
                listOf(backspaceKey(1.45f))
            ))
        }
        val space = simpleKey(LayoutManager.label(activeLayout), 3.3f) { onSpace() }
        space.setOnLongClickListener {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            true
        }
        keysBox.addView(row(
            simpleKey(if (symbols) (if (isBn) "কখগ" else "ABC") else (if (isBn) "?১২৩" else "?123"), 1.3f, special = true) {
                symbols = !symbols; commitWord(); rebuild()
            },
            simpleKey("🌐", 1.1f, special = true) { switchLayout() },
            simpleKey(",", 0.9f) { onSymbol(",") },
            space,
            simpleKey(if (isBn && dariDefault) "।" else ".", 0.9f) { onSymbol(if (isBn && dariDefault) "।" else ".") },
            simpleKey("😊", 1.0f, special = true) { toggleEmojiPanel() },
            iconActionKey("ENTER", 1.3f) { onEnter() }
        ))
        keysBox.post { mapKeyHitBoxes() }
    }
        private fun row(vararg views: View) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; views.forEach { addView(it) }
    }

    private fun rowList(views: List<View>) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; views.forEach { addView(it) }
    }

    private fun gap(weight: Float) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), weight)
    }

    private fun showKeyPopup(anchor: View, text: String) {
        if (isGliding || !keyPopupEnabled) return
        try {
            keyPopup?.dismiss()
            val tv = TextView(this).apply {
                this.text = text; textSize = 25f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
                typeface = BanglaFontHelper.getTypeface(this@BanglaImeService, activeBanglaFontIndex)
                background = GradientDrawable().apply { cornerRadius = dp(8).toFloat(); setColor(cAccent) }
                setPadding(dp(12), dp(6), dp(12), dp(6))
            }
            val pw = PopupWindow(tv, dp(54), dp(58), false)
            val loc = IntArray(2); anchor.getLocationInWindow(loc)
            pw.showAtLocation(anchor, Gravity.NO_GRAVITY, loc[0] + (anchor.width - dp(54)) / 2, loc[1] - dp(62))
            keyPopup = pw
        } catch (_: Exception) {}
    }

    private fun dualKey(mainLabel: String, hintLabel: String, weight: Float = 1f, isBn: Boolean = false, onLongTap: (() -> Unit)? = null, onTap: () -> Unit): FrameLayout {
        val bnTf = if (isBn) BanglaFontHelper.getTypeface(this, activeBanglaFontIndex) else Typeface.DEFAULT
        val frame = FrameLayout(this).apply {
            tag = mainLabel; background = keyBackground(false, false)
            layoutParams = LinearLayout.LayoutParams(0, dp(keyHeightDp), weight).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
        }
        if (hintLabel.isNotEmpty() && hintLabel != mainLabel) {
            frame.addView(TextView(this).apply {
                text = hintLabel; textSize = if (isBn) 11.5f else 10f; typeface = bnTf; setTextColor(cHint)
                gravity = Gravity.TOP or Gravity.END; setPadding(0, dp(2), dp(4), 0)
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
            })
        }
        frame.addView(TextView(this).apply {
            text = mainLabel; textSize = if (isBn) 22.5f else 19f; typeface = bnTf; setTextColor(cText)
            gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0)
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        })
        var longPressed = false
        val longRun = Runnable {
            if (!isGliding && hintLabel.isNotEmpty() && onLongTap != null) {
                longPressed = true; frame.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); showKeyPopup(frame, hintLabel)
            }
        }
        frame.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { longPressed = false; v.isPressed = true; v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); showKeyPopup(v, mainLabel); handler.postDelayed(longRun, 320) }
                MotionEvent.ACTION_UP -> { v.isPressed = false; handler.removeCallbacks(longRun); keyPopup?.dismiss(); if (!isGliding) { if (longPressed && onLongTap != null) onLongTap() else onTap() } }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> { v.isPressed = false; handler.removeCallbacks(longRun); keyPopup?.dismiss() }
            }
            true
        }
        return frame
    }

    private fun simpleKey(label: String, weight: Float = 1f, special: Boolean = false, active: Boolean = false, onTap: () -> Unit) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; textSize = if (label.length > 3) 13f else 18f
        typeface = BanglaFontHelper.getTypeface(this@BanglaImeService, activeBanglaFontIndex)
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
        val normal = GradientDrawable().apply { cornerRadius = r; setColor(normalColor); if (showKeyBorders && !hasCustomPhoto) setStroke(1, Color.parseColor("#3F4247")) }
        val pressed = GradientDrawable().apply { cornerRadius = r; setColor(downColor) }
        return StateListDrawable().apply { addState(intArrayOf(android.R.attr.state_pressed), pressed); addState(intArrayOf(), normal) }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
