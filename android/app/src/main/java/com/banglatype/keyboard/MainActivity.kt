package com.banglatype.keyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Setup screen: enable the keyboard, choose it, try it, read the privacy note. */
class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = dp(20)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }

        fun text(t: String, size: Float, bold: Boolean = false, color: Int = Color.parseColor("#1F2328")) =
            TextView(this).apply {
                this.text = t
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(6), 0, dp(6))
            }

        fun button(t: String, onClick: () -> Unit) = Button(this).apply {
            this.text = t
            setOnClickListener { onClick() }
        }

        box.addView(text("BanglaType", 26f, true, Color.parseColor("#006A4E")))
        box.addView(text("ফোনেটিক বাংলা কিবোর্ড", 15f, color = Color.parseColor("#667085")))
        status = text("", 15f, true)
        box.addView(status)

        box.addView(text("১. কিবোর্ড চালু করুন", 16f, true))
        box.addView(button("সেটিংসে খুলুন") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) })
        box.addView(text("তালিকায় BanglaType চালু (on) করুন।", 14f))

        box.addView(text("২. কিবোর্ডটি বেছে নিন", 16f, true))
        box.addView(button("কিবোর্ড বদলান") {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })

        box.addView(text("৩. পরীক্ষা করুন", 16f, true))
        box.addView(EditText(this).apply {
            hint = "এখানে লিখুন, যেমন: ami banglay gan gai"
            minLines = 2
            gravity = Gravity.TOP
        })
        box.addView(text("Shift চেপে বড় হাতের অক্ষর পাবেন (যেমন T = ট, D = ড, N = ণ)। স্পেস-এ দীর্ঘ চাপলে কিবোর্ড বদলানোর মেনু আসে।", 13f,
            color = Color.parseColor("#667085")))

        box.addView(text("থিম", 16f, true))
        val prefs = getSharedPreferences("banglatype", Context.MODE_PRIVATE)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val themeButtons = ArrayList<Pair<String, Button>>()
        fun refreshThemes() {
            val current = prefs.getString("theme", Themes.SYSTEM) ?: Themes.SYSTEM
            themeButtons.forEach { (id, b) -> b.text = (if (id == current) "✔  " else "") + Themes.label(id) }
        }
        Themes.IDS.forEach { id ->
            val p = Themes.palette(id, night)
            val b = Button(this).apply {
                transformationMethod = null              // keep the label's own capitalisation
                setBackgroundColor(p.key)
                setTextColor(p.text)
                setOnClickListener { prefs.edit().putString("theme", id).apply(); refreshThemes() }
            }
            themeButtons.add(id to b)
            box.addView(b)
        }
        refreshThemes()
        box.addView(text("পরের বার কিবোর্ড খুললে নতুন থিম দেখা যাবে।", 13f, color = Color.parseColor("#667085")))

        box.addView(text("গোপনীয়তা", 16f, true))
        box.addView(text(
            "এই অ্যাপের কোনো ইন্টারনেট অনুমতি নেই। আপনার টাইপ করা কিছুই কোথাও পাঠানো হয় না। " +
                "শব্দ-সাজেশনের জন্য শেখা শব্দ শুধু এই ফোনের ভেতরে থাকে। পাসওয়ার্ড, ইমেইল, নম্বর ও লিংকের ঘরে কিবোর্ড সাধারণ মোডে চলে এবং কিছু শেখে না।",
            14f))

        box.addView(text("ডেভেলপার", 16f, true))
        box.addView(text("Md. Mahabubur Rahman\nmahabubcomputers@gmail.com", 14f))

        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(box)
        })
    }

    override fun onResume() {
        super.onResume()
        val ids = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_INPUT_METHODS) ?: ""
        val on = ids.contains(packageName)
        status.text = if (on) "✔ কিবোর্ড চালু আছে" else "কিবোর্ড এখনও চালু হয়নি"
        status.setTextColor(Color.parseColor(if (on) "#006A4E" else "#B42318"))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
}
