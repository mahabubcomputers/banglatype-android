package com.banglatype.keyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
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
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File

class BanglaImeService : InputMethodService() {

    private lateinit var engine: Engine
    private lateinit var dict: Dictionary
    private val handler = Handler(Looper.getMainLooper())

    private var currentLayoutId = LayoutManager.BORNO
    private var plain = false
    private var shift = false
    private var caps = false
    private var symbols = false
    private var lastShiftTap = 0L
    private var isListening = false

    private var speechRecognizer: SpeechRecognizer? = null
    private var keyPopup: PopupWindow? = null

    private var root: LinearLayout? = null
    private lateinit var keysBox: LinearLayout
    private lateinit var previewView: TextView
    private lateinit var micBtn: TextView
    private val candViews = ArrayList<TextView>()

    private val activeLayout: String get() = if (plain) LayoutManager.ENGLISH else currentLayoutId
    private val isPhoneticMode: Boolean get() = activeLayout == LayoutManager.PHONETIC

    private var cBg = 0
    private var cKey = 0
    private var cKeyDown = 0
    private var cSpecial = 0
    private var cSpecialDown = 0
    private var cText = 0
    private var cHint = 0
    private var cAccent = 0
    private var hasCustomPhoto = false

    private fun loadPaletteAndBackground() {
        val prefs = getSharedPreferences("banglatype", MODE_PRIVATE)
        currentLayoutId = prefs.getString("active_layout", LayoutManager.BORNO) ?: LayoutManager.BORNO
        val id = prefs.getString("theme", "dark") ?: "dark"
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val p = Themes.palette(id, night)

        val photoFile = File(filesDir, "custom_bg.jpg")
        hasCustomPhoto = (id == "photo" && photoFile.exists())

        if (hasCustomPhoto) {
            cBg = Color.TRANSPARENT
            cKey = Color.parseColor("#B32B2C2F")
            cKeyDown = Color.parseColor("#E64A4C50")
            cSpecial = Color.parseColor("#CC1D1E20")
            cSpecialDown = Color.parseColor("#E6383A3E")
            cText = Color.WHITE
            cHint = Color.parseColor("#D0D5DD")
            cAccent = Color.parseColor("#4CC9A0")
        } else {
            cBg = p.bg; cKey = p.key; cKeyDown = p.keyDown
            cSpecial = p.special; cSpecialDown = p.specialDown
            cText = p.text; cHint = p.hint; cAccent = p.accent
        }

        val r = root ?: return
        if (hasCustomPhoto) {
            try {
                val bmp = BitmapFactory.decodeFile(photoFile.absolutePath)
                if (bmp != null) {
                    val darkened = bmp.copy(Bitmap.Config.ARGB_8888, true)
                    val canvas = Canvas(darkened)
                    val paint = Paint().apply { color = Color.parseColor("#75000000") }
                    canvas.drawRect(0f, 0f, darkened.width.toFloat(), darkened.height.toFloat(), paint)
                    r.background = BitmapDrawable(resources, darkened)
                } else {
                    r.setBackgroundColor(p.bg)
                }
            } catch (e: Exception) {
                r.setBackgroundColor(p.bg)
            }
        } else {
            r.setBackgroundColor(cBg)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val layoutJson = assets.open("layouts/phonetic.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        engine = Engine(JSONObject(layoutJson), nukta = "single")
        val words = assets.open("words.txt").bufferedReader(Charsets.UTF_8).use { it.readLines() }
        dict = Dictionary(words, File(filesDir, "words.json"))
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onCreateInputView(): View {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(3), dp(3), dp(5))
        }
        root = r
        loadPaletteAndBackground()

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(2))
        }

        previewView = TextView(this).apply {
            textSize = 13f
            setTextColor(cHint)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(38), 1.0f)
        }
        bar.addView(previewView)

        candViews.clear()
        repeat(3) {
            val tv = TextView(this).apply {
                textSize = 16f
                setTextColor(cText)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(38), 1.2f)
                setOnClickListener {
                    val w = text.toString()
                    if (w.isNotEmpty()) pickSuggestion(w)
                }
            }
            candViews.add(tv)
            bar.addView(tv)
        }

        micBtn = TextView(this).apply {
            text = "🎤"
            textSize = 18f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(38))
            setOnClickListener { toggleVoiceTyping() }
        }
        bar.addView(micBtn)

        r.addView(bar)

        keysBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        r.addView(keysBox)

        rebuild()
        refreshSuggestions()
        return r
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        handler.removeCallbacksAndMessages(null)
        keyPopup?.dismiss()
        engine.reset()
        loadPaletteAndBackground()
        plain = isPlainField(info)
        if (!restarting) {
            shift = false; caps = false; symbols = false
        }
        rebuild()
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        handler.removeCallbacksAndMessages(null)
        keyPopup?.dismiss()
        stopVoiceTyping()
        commitWord(learn = false)
        dict.save()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        keyPopup?.dismiss()
        speechRecognizer?.destroy()
        dict.save()
        super.onDestroy()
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
    private fun toggleVoiceTyping() {
        handler.removeCallbacksAndMessages(null)
        if (isListening) {
            stopVoiceTyping()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "ভয়েস টাইপিংয়ের জন্য মুক্ত বাংলা কিবোর্ড অ্যাপ থেকে মাইক্রোফোন অনুমতি দিন", Toast.LENGTH_LONG).show()
            val intent = Intent(this, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            startActivity(intent)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "এই ফোনে Google Voice Typing চালু নেই", Toast.LENGTH_SHORT).show()
            return
        }

        commitWord()
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    micBtn.text = "🔴"
                    previewView.text = if (LayoutManager.isBangla(activeLayout)) "বলুন..." else "Speak..."
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    isListening = false
                    micBtn.text = "🎤"
                }
                override fun onError(error: Int) {
                    isListening = false
                    micBtn.text = "🎤"
                    previewView.text = ""
                }
                override fun onResults(results: Bundle?) {
                    isListening = false
                    micBtn.text = "🎤"
                    previewView.text = ""
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        currentInputConnection?.commitText(matches[0] + " ", 1)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!partial.isNullOrEmpty()) previewView.text = partial[0]
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val lang = if (LayoutManager.isBangla(activeLayout)) "bn-BD" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer?.startListening(intent)
    }

    private fun stopVoiceTyping() {
        if (isListening) {
            speechRecognizer?.stopListening()
            isListening = false
            if (::micBtn.isInitialized) micBtn.text = "🎤"
            if (::previewView.isInitialized) previewView.text = ""
        }
    }

    private fun onKeySpecTap(spec: KeySpec, forceShift: Boolean = false) {
        handler.removeCallbacksAndMessages(null)
        val ic = currentInputConnection ?: return
        val useShift = shift || forceShift
        val outStr = if (useShift) spec.shift else spec.normal
        if (shift && !caps && !forceShift) {
            shift = false
            rebuild()
        }

        if (isPhoneticMode && outStr.length == 1) {
            val ch = outStr[0]
            val previous = engine.out
            if (engine.feed(ch)) {
                ic.setComposingText(engine.out, 1)
            } else {
                ic.finishComposingText()
                if (previous.isNotEmpty()) dict.learn(previous)
                ic.commitText(outStr, 1)
            }
            refreshSuggestions()
        } else {
            ic.commitText(outStr, 1)
            if (LayoutManager.isBangla(activeLayout)) {
                refreshDirectSuggestions(outStr)
            }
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
        commitWord()
        currentInputConnection?.commitText(" ", 1)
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
        currentLayoutId = LayoutManager.nextLayout(currentLayoutId)
        getSharedPreferences("banglatype", MODE_PRIVATE).edit().putString("active_layout", currentLayoutId).apply()
        shift = false; caps = false; symbols = false
        rebuild()
        refreshSuggestions()
    }

    private fun commitWord(learn: Boolean = true) {
        if (engine.buf.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            if (learn) dict.learn(engine.out)
        }
        engine.reset()
        refreshSuggestions()
    }

    private fun pickSuggestion(word: String) {
        currentInputConnection?.commitText(word, 1)
        dict.learn(word)
        engine.reset()
        refreshSuggestions()
    }

    private fun refreshSuggestions() {
        if (root == null) return
        previewView.text = if (isPhoneticMode) engine.buf else ""
        val cands = if (isPhoneticMode && engine.out.isNotEmpty()) dict.lookup(engine.out, candViews.size) else emptyList()
        candViews.forEachIndexed { i, tv -> tv.text = if (i < cands.size) cands[i] else "" }
    }

    private fun rebuild() {
        if (root == null) return
        keysBox.removeAllViews()
        val rows = LayoutManager.getLayout(this, activeLayout)

        keysBox.addView(row(*rows[0].map { spec ->
            dualKey(
                mainLabel = if (symbols) spec.shift else (if (shift) spec.shift else spec.normal),
                hintLabel = if (symbols) "" else (if (shift) spec.normal else spec.shift),
                onLongTap = { if (!symbols) onKeySpecTap(spec, forceShift = true) }
            ) {
                if (symbols) onSymbol(spec.shift) else onKeySpecTap(spec)
            }
        }.toTypedArray()))

        if (symbols) {
            val s2 = "@#৳%&-+()"
            val s3 = "*\"':;!?/_"
            keysBox.addView(row(*s2.map { ch -> simpleKey(ch.toString()) { onSymbol(ch.toString()) } }.toTypedArray()))
            keysBox.addView(row(*(s3.map { ch -> simpleKey(ch.toString()) { onSymbol(ch.toString()) } } +
                listOf(backspaceKey(1.5f))).toTypedArray()))
        } else {
            keysBox.addView(row(*rows[1].map { spec ->
                dualKey(
                    mainLabel = if (shift) spec.shift else spec.normal,
                    hintLabel = if (shift) spec.normal else spec.shift,
                    onLongTap = { onKeySpecTap(spec, forceShift = true) }
                ) { onKeySpecTap(spec) }
            }.toTypedArray()))

            keysBox.addView(row(*(
                listOf(gap(0.4f)) +
                rows[2].map { spec ->
                    dualKey(
                        mainLabel = if (shift) spec.shift else spec.normal,
                        hintLabel = if (shift) spec.normal else spec.shift,
                        onLongTap = { onKeySpecTap(spec, forceShift = true) }
                    ) { onKeySpecTap(spec) }
                } +
                listOf(gap(0.4f))
            ).toTypedArray()))

            val shiftIcon = when {
                caps -> "⇪"
                shift -> "⬆"
                else -> "⇧"
            }
            keysBox.addView(row(*(
                listOf(simpleKey(shiftIcon, 1.45f, special = true, active = shift || caps) { onShift() }) +
                rows[3].map { spec ->
                    dualKey(
                        mainLabel = if (shift) spec.shift else spec.normal,
                        hintLabel = if (shift) spec.normal else spec.shift,
                        onLongTap = { onKeySpecTap(spec, forceShift = true) }
                    ) { onKeySpecTap(spec) }
                } +
                listOf(backspaceKey(1.45f))
            ).toTypedArray()))
        }

        val isBn = LayoutManager.isBangla(activeLayout)
        val spaceLabel = "◀  ${LayoutManager.label(activeLayout)}  ▶"
        val space = simpleKey(spaceLabel, 3.3f) { onSpace() }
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
            simpleKey(if (isBn) "।" else ".", 0.9f) { onSymbol(if (isBn) "।" else ".") },
            simpleKey("😊", 1.0f, special = true) { onSymbol("😊") },
            simpleKey("⏎", 1.3f, special = true) { onEnter() }
        ))
    }

    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        for (v in views) addView(v)
    }

    private fun gap(weight: Float) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, dp(47), weight)
    }

    private fun showKeyPopup(anchor: View, text: String) {
        try {
            keyPopup?.dismiss()
            val tv = TextView(this).apply {
                this.text = text
                textSize = 24f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(cAccent)
                }
                setPadding(dp(12), dp(6), dp(12), dp(6))
            }
            val pw = PopupWindow(tv, dp(52), dp(56), false)
            val loc = IntArray(2)
            anchor.getLocationInWindow(loc)
            pw.showAtLocation(anchor, Gravity.NO_GRAVITY, loc[0] + (anchor.width - dp(52)) / 2, loc[1] - dp(60))
            keyPopup = pw
        } catch (_: Exception) {}
    }

    private fun dualKey(
        mainLabel: String,
        hintLabel: String,
        weight: Float = 1f,
        onLongTap: (() -> Unit)? = null,
        onTap: () -> Unit
    ): FrameLayout {
        val frame = FrameLayout(this).apply {
            background = keyBackground(special = false, active = false)
            layoutParams = LinearLayout.LayoutParams(0, dp(47), weight).apply {
                setMargins(dp(2), dp(3), dp(2), dp(3))
            }
        }

        if (hintLabel.isNotEmpty() && hintLabel != mainLabel) {
            val hintTv = TextView(this).apply {
                text = hintLabel
                textSize = 10f
                setTextColor(cHint)
                gravity = Gravity.TOP or Gravity.END
                setPadding(0, dp(2), dp(4), 0)
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            }
            frame.addView(hintTv)
        }

        val mainTv = TextView(this).apply {
            text = mainLabel
            textSize = 19f
            setTextColor(cText)
            gravity = Gravity.CENTER
            setPadding(0, dp(3), 0, 0)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        frame.addView(mainTv)

        var longPressed = false
        val longPressRunnable = Runnable {
            if (hintLabel.isNotEmpty() && onLongTap != null) {
                longPressed = true
                frame.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                showKeyPopup(frame, hintLabel)
            }
        }

        frame.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    longPressed = false
                    v.isPressed = true
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    showKeyPopup(v, mainLabel)
                    handler.postDelayed(longPressRunnable, 320)
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    handler.removeCallbacks(longPressRunnable)
                    keyPopup?.dismiss()
                    if (longPressed && onLongTap != null) {
                        onLongTap()
                    } else {
                        onTap()
                    }
                }
                MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> {
                    v.isPressed = false
                    handler.removeCallbacks(longPressRunnable)
                    keyPopup?.dismiss()
                }
            }
            true
        }
        return frame
    }

    private fun simpleKey(label: String, weight: Float = 1f, special: Boolean = false, active: Boolean = false, onTap: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = if (label.length > 3) 13f else 17f
            setTextColor(if (active) cBg else cText)
            background = keyBackground(special, active)
            layoutParams = LinearLayout.LayoutParams(0, dp(47), weight).apply {
                setMargins(dp(2), dp(3), dp(2), dp(3))
            }
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onTap()
            }
        }

    private fun backspaceKey(weight: Float): TextView {
        var repeating = false
        val repeat = object : Runnable {
            override fun run() {
                if (repeating) {
                    onBackspace()
                    handler.postDelayed(this, 60)
                }
            }
        }
        return simpleKey("⌫", weight, special = true) {}.apply {
            setOnClickListener(null)
            setOnTouchListener { v, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        repeating = true
                        v.isPressed = true
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onBackspace()
                        handler.removeCallbacks(repeat)
                        handler.postDelayed(repeat, 450)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_OUTSIDE -> {
                        repeating = false
                        v.isPressed = false
                        handler.removeCallbacks(repeat)
                        handler.removeCallbacksAndMessages(null)
                    }
                }
                true
            }
        }
    }

    private fun keyBackground(special: Boolean, active: Boolean): StateListDrawable {
        fun shape(c: Int) = GradientDrawable().apply {
            cornerRadius = dp(6).toFloat()
            setColor(c)
        }
        val normalColor = when {
            active -> cAccent
            special -> cSpecial
            else -> cKey
        }
        val pressedColor = if (special) cSpecialDown else cKeyDown
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), shape(pressedColor))
            addState(intArrayOf(), shape(normalColor))
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
}
