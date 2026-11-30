package com.example.gamelimiter

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var root: LinearLayout

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        root.removeAllViews()
        if (Security.hasPin(this)) renderStatus() else renderForm(false)
    }

    private fun text(t: String, size: Float) = TextView(this).apply {
        text = t
        textSize = size
        gravity = Gravity.CENTER
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun pinField(h: String) = EditText(this).apply {
        hint = h
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        filters = arrayOf(InputFilter.LengthFilter(8))
    }

    /** Parol o'rnatish yoki o'zgartirish */
    private fun renderForm(change: Boolean) {
        root.addView(text(if (change) "Parolni o'zgartirish" else "Parol o'rnating (4-8 ta raqam)", 20f))
        val old = if (change) pinField("Eski parol") else null
        val p1 = pinField("Yangi parol")
        val p2 = pinField("Yangi parolni takrorlang")
        val err = text("", 14f).apply { setTextColor(Color.RED) }
        if (old != null) root.addView(old)
        root.addView(p1)
        root.addView(p2)
        root.addView(err)
        root.addView(Button(this).apply {
            text = "Saqlash"
            setOnClickListener {
                val a = p1.text.toString()
                val b = p2.text.toString()
                when {
                    old != null && !Security.check(this@MainActivity, old.text.toString()) ->
                        err.text = "Eski parol noto'g'ri"
                    a.length < 4 -> err.text = "Kamida 4 ta raqam kiriting"
                    a != b -> err.text = "Parollar bir xil emas"
                    else -> {
                        Security.setPin(this@MainActivity, a)
                        Toast.makeText(this@MainActivity, "Parol saqlandi", Toast.LENGTH_SHORT).show()
                        render()
                    }
                }
            }
        })
        if (change) {
            root.addView(Button(this).apply {
                text = "Bekor qilish"
                setOnClickListener { render() }
            })
        }
    }

    private fun renderStatus() {
        val usedMs = Guard.usedMs(this)
        root.addView(text("Bugun: ${usedMs / 60_000} daq ${(usedMs / 1000) % 60} son / ${Guard.LIMIT_MIN} daqiqa", 22f))
        root.addView(
            text(
                if (serviceEnabled()) "Himoya YOQILGAN. O'yin vaqti hisoblanmoqda."
                else "Himoya O'CHIQ. Quyidagi tugmani bosib, \"Game Limiter\" ni yoqing.",
                16f
            )
        )
        val ago = Guard.beatAgoSec(this)
        val beat = when {
            ago < 0 -> "Xizmat hali ishga tushmagan"
            ago < 15 -> "Xizmat tirik (${ago} soniya oldin tekshirgan)"
            else -> "Xizmat ${ago} soniya oldin to'xtagan, Vivo o'chirib qo'ygan bo'lishi mumkin"
        }
        root.addView(
            text(
                "Oxirgi ochilgan ilova: ${Guard.dbgPkg(this)}\nO'yin deb aniqlandi: ${if (Guard.dbgGame(this)) "ha" else "yo'q"}\n$beat",
                13f
            )
        )
        root.addView(Button(this).apply {
            text = "Yangilash"
            setOnClickListener { render() }
        })
        root.addView(Button(this).apply {
            text = "Himoyani yoqish / sozlash"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "Parolni o'zgartirish"
            setOnClickListener {
                root.removeAllViews()
                renderForm(true)
            }
        })
    }

    private fun serviceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains("$packageName/${GameGuardService::class.java.name}")
    }
}
