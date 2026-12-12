package com.banglatype.keyboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.io.File

class BanglaImeService : InputMethodService() {

    private lateinit var engine: Engine
    private lateinit var dict: Dictionary
    private val handler = Handler(Looper.getMainLooper())

    private var currentLayoutId = LayoutManager.JATIYA
    private var plain = false
    private var shift = false
    private var caps = false
    private var symbols = false
    private var lastShiftTap = 0L
    private var isListening = false

    private var speechRecognizer: SpeechRecognizer? = null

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
        currentLayoutId = prefs.getString("active_layout", LayoutManager.JATIYA) ?: LayoutManager.JATIYA
        val id = prefs.getString("theme", "dark") ?: "dark"
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val p = Themes.palette(id, night)

        val photoFile = File(filesDir, "custom_bg.jpg")
        hasCustomPhoto = (id == "photo" && photoFile.exists())

        if (hasCustomPhoto) {
            cBg = Color.TRANSPARENT
            cKey = Color.parseColor("#B32B2C2F")       // Semi-transparent dark key over photo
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
                    val darkened = bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
                    val canvas = Canvas(darkened)
                    val paint = Paint().apply { color = Color.parseColor("#75000000") } // 45% dark tint for readability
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

        // Top Toolbar & Suggestions Bar (like Gboard)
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

        // Voice Typing Mic Button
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
        stopVoiceTyping()
        commitWord(learn = false)
        dict.save()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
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

    // ------------------------------------------------------------------ Voice Typing

    private fun toggleVoiceTyping() {
        if (isListening) {
            stopVoiceTyping()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "ভয়েস টাইপিংয়ের জন্য BanglaType অ্যাপ থেকে মাইক্রোফোন অনুমতি দিন", Toast.LENGTH_LONG).show()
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
