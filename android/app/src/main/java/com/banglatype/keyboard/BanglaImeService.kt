package com.banglatype.keyboard

import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.io.File

/**
 * Bangla phonetic keyboard.
 *
 * The typed Latin letters are turned into Bangla by [Engine]; the current word is shown to the
 * app as "composing text" (underlined) so it can be replaced as more letters arrive.
 */
class BanglaImeService : InputMethodService() {

    private lateinit var engine: Engine
    private lateinit var dict: Dictionary
    private val handler = Handler(Looper.getMainLooper())

    private var bangla = true       // user's Bangla/English switch
    private var plain = false       // numbers, passwords, e-mail, URL fields: always plain typing
    private var shift = false
    private var caps = false
    private var symbols = false
    private var lastShiftTap = 0L

    private var root: LinearLayout? = null
    private lateinit var keysBox: LinearLayout
    private lateinit var previewView: TextView
    private val candViews = ArrayList<TextView>()

    private val useBangla: Boolean get() = bangla && !plain

    // colours (set for light/dark in onCreateInputView)
    private var cBg = 0
    private var cKey = 0
    private var cKeyDown = 0
    private var cSpecial = 0
    private var cSpecialDown = 0
    private var cText = 0
    private var cHint = 0
    private var themeKey = ""

    /** Reads the chosen theme (set in the app) and the phone's light/dark mode. True if the colours changed. */
    private fun loadPalette(): Boolean {
        val id = getSharedPreferences("banglatype", MODE_PRIVATE).getString("theme", Themes.SYSTEM) ?: Themes.SYSTEM
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val p = Themes.palette(id, night)
        cBg = p.bg; cKey = p.key; cKeyDown = p.keyDown; cSpecial = p.special; cSpecialDown = p.specialDown
        cText = p.text; cHint = p.hint
        val changed = themeKey != id + night
        themeKey = id + night
        return changed
    }

    /** Re-colours the keyboard that is already on screen (after a theme change). */
    private fun restyle() {
        val r = root ?: return
        r.setBackgroundColor(cBg)
        previewView.setTextColor(cHint)
        candViews.forEach { it.setTextColor(cText) }
        rebuild()
    }

    // ------------------------------------------------------------------ lifecycle

    override fun onCreate() {
        super.onCreate()
        val layoutJson = assets.open("layouts/phonetic.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        engine = Engine(JSONObject(layoutJson), nukta = "single")
        val words = assets.open("words.txt").bufferedReader(Charsets.UTF_8).use { it.readLines() }
        dict = Dictionary(words, File(filesDir, "words.json"))
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onCreateInputView(): View {
        loadPalette()

        val r = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cBg)
            setPadding(dp(3), dp(2), dp(3), dp(4))
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        previewView = TextView(this).apply {
            textSize = 14f
            setTextColor(cHint)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(40), 1.2f)
        }
        bar.addView(previewView)
        candViews.clear()
        repeat(4) {
            val tv = TextView(this).apply {
                textSize = 17f
                setTextColor(cText)
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, dp(40), 1f)
                setOnClickListener {
                    val w = text.toString()
                    if (w.isNotEmpty()) pickSuggestion(w)
                }
            }
            candViews.add(tv)
            bar.addView(tv)
        }
        r.addView(bar)

        keysBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        r.addView(keysBox)
        root = r
        rebuild()
        refreshSuggestions()
        return r
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        engine.reset()
        if (loadPalette() && root != null) restyle()
        plain = isPlainField(info)
        if (!restarting) {
            shift = false; caps = false; symbols = false
        }
        rebuild()
        refreshSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        commitWord(learn = false)
        dict.save()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        dict.save()
        super.onDestroy()
    }

    /** If the app moves the cursor away from the word being typed, start a new word. */
    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (engine.buf.isNotEmpty() && candidatesStart >= 0 && candidatesEnd >= 0 &&
            (newSelStart != candidatesEnd || newSelEnd != candidatesEnd)
        ) {
            currentInputConnection?.finishComposingText()
            engine.reset()
            refreshSuggestions()
        }
    }

    private fun isPlainField(info: EditorInfo?): Boolean {
        if (info == null) return false
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE ||
            cls == InputType.TYPE_CLASS_DATETIME
        ) return true
        if (cls == InputType.TYPE_CLASS_TEXT) {
            val v = info.inputType and InputType.TYPE_MASK_VARIATION
            return v == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                v == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                v == InputType.TYPE_TEXT_VARIATION_URI
        }
        return false
    }

    // ------------------------------------------------------------------ key actions

    private fun onLetter(c: Char) {
        val ic = currentInputConnection ?: return
        val ch = if (shift) c.uppercaseChar() else c
        if (shift && !caps) {
            shift = false
            rebuild()
        }
        if (!useBangla) {
            ic.commitText(ch.toString(), 1)
            return
        }
        val previous = engine.out
        if (engine.feed(ch)) {
            ic.setComposingText(engine.out, 1)
        } else {                                    // not a layout key: finish the word, type it as is
            ic.finishComposingText()
            if (previous.isNotEmpty()) dict.learn(previous)
            ic.commitText(ch.toString(), 1)
        }
        refreshSuggestions()
    }

    private fun onSymbol(s: String) {
        commitWord()
        currentInputConnection?.commitText(s, 1)
    }

    private fun onSpace() {
        commitWord()
        currentInputConnection?.commitText(" ", 1)
    }

    private fun onEnter() {
        commitWord()
        if (!sendDefaultEditorAction(true)) sendKeyChar('\n')
    }

    private fun onBackspace() {
        val ic = currentInputConnection ?: return
        if (useBangla && engine.buf.isNotEmpty()) {
            engine.backspace()
            if (engine.buf.isEmpty()) ic.commitText("", 1) else ic.setComposingText(engine.out, 1)
            refreshSuggestions()
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    private fun onShift() {
        val now = System.currentTimeMillis()
        when {
            caps -> { caps = false; shift = false }
            shift && now - lastShiftTap < 350 -> caps = true     // double tap = caps lock
            else -> shift = !shift
        }
        lastShiftTap = now
        rebuild()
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
        currentInputConnection?.commitText(word, 1)      // replaces the composing text
        dict.learn(word)
        engine.reset()
        refreshSuggestions()
    }

    private fun refreshSuggestions() {
        if (root == null) return
        val bn = useBangla
        previewView.text = if (bn) engine.buf else ""
        val cands = if (bn && engine.out.isNotEmpty()) dict.lookup(engine.out, candViews.size) else emptyList()
        candViews.forEachIndexed { i, tv -> tv.text = if (i < cands.size) cands[i] else "" }
    }

    // ------------------------------------------------------------------ keyboard UI

    private fun rebuild() {
        if (root == null) return
        keysBox.removeAllViews()
        val bn = useBangla

        // number row: Bangla digits in Bangla mode; plain digits on the symbols page
        keysBox.addView(row(*"1234567890".map { d ->
            key(d.toString()) { if (symbols) onSymbol(d.toString()) else onLetter(d) }
        }.toTypedArray()))

        if (symbols) {
            val s2 = "@#\$%&-+()"
            val s3 = "*\"':;!?/_"
            keysBox.addView(row(*s2.map { ch -> key(ch.toString()) { onSymbol(ch.toString()) } }.toTypedArray()))
            keysBox.addView(row(*(s3.map { ch -> key(ch.toString()) { onSymbol(ch.toString()) } } +
                listOf(backspaceKey(1.5f))).toTypedArray()))
        } else {
            fun letters(s: String) = s.map { ch ->
                key(if (shift) ch.uppercase() else ch.toString()) { onLetter(ch) }
            }
            keysBox.addView(row(*letters("qwertyuiop").toTypedArray()))
            keysBox.addView(row(*(listOf(gap(0.5f)) + letters("asdfghjkl") + listOf(gap(0.5f))).toTypedArray()))
            keysBox.addView(row(*(
                listOf(key(if (caps) "⇪" else "⇧", 1.5f, special = true) { onShift() }) +
                    letters("zxcvbnm") + listOf(backspaceKey(1.5f))
                ).toTypedArray()))
        }

        val space = key(if (bn) "বাংলা" else "English", 3.5f) { onSpace() }
        space.setOnLongClickListener {                       // long-press space: switch keyboard
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            true
        }
        keysBox.addView(row(
            key(if (symbols) "abc" else "?123", 1.3f, special = true) { symbols = !symbols; commitWord(); rebuild() },
            key(if (bn) "বাং" else "EN", 1.2f, special = true) {
                bangla = !bangla; commitWord(); rebuild(); refreshSuggestions()
            },
            key(",", 1f) { if (useBangla) onLetter(',') else onSymbol(",") },
            space,
            key(".", 1f) { if (useBangla) onLetter('.') else onSymbol(".") },
            key("⏎", 1.3f, special = true) { onEnter() }
        ))
    }

    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        for (v in views) addView(v)
    }

    private fun gap(weight: Float) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, dp(46), weight)
    }

    private fun key(label: String, weight: Float = 1f, special: Boolean = false, onTap: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            textSize = if (label.length > 2) 14f else 18f
            setTextColor(cText)
            background = keyBackground(special)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), weight).apply {
                setMargins(dp(2), dp(3), dp(2), dp(3))
            }
            setOnClickListener {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onTap()
            }
        }

    /** Backspace repeats while held. */
    private fun backspaceKey(weight: Float): TextView {
        val repeat = object : Runnable {
            override fun run() {
                onBackspace()
                handler.postDelayed(this, 50)
            }
        }
        return key("⌫", weight, special = true) {}.apply {
            setOnClickListener(null)
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onBackspace()
                        handler.postDelayed(repeat, 400)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        handler.removeCallbacks(repeat)
                    }
                }
                true
            }
        }
    }

    private fun keyBackground(special: Boolean): StateListDrawable {
        fun shape(c: Int) = GradientDrawable().apply {
            cornerRadius = dp(6).toFloat()
            setColor(c)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), shape(if (special) cSpecialDown else cKeyDown))
            addState(intArrayOf(), shape(if (special) cSpecial else cKey))
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
}
