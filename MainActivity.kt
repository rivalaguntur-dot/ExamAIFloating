package com.cancer666.examaifloating

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("exam_ai", MODE_PRIVATE) }
    private lateinit var keyField: EditText
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(30), dp(22), dp(24))
            setBackgroundColor(Color.rgb(7, 15, 31))
        }

        val title = TextView(this).apply {
            text = "EXAM AI FLOATING"
            textSize = 25f
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        val version = TextView(this).apply {
            text = "VERSION 2.0  •  BLUE BUBBLE"
            textSize = 12f
            setTextColor(Color.rgb(75, 170, 255))
            setPadding(0, dp(5), 0, dp(22))
        }

        keyField = EditText(this).apply {
            hint = "Gemini API Key"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setText(prefs.getString("gemini_key", ""))
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setBackgroundColor(Color.rgb(20, 35, 58))
        }

        val saveKey = actionButton("SIMPAN API KEY") {
            val key = keyField.text.toString().trim()
            if (key.isEmpty()) {
                statusText.text = "API key masih kosong."
            } else {
                prefs.edit().putString("gemini_key", key).apply()
                statusText.text = "API key tersimpan di penyimpanan privat aplikasi."
            }
        }
        val permission = actionButton("IZINKAN FLOATING WINDOW") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            } else {
                statusText.text = "Izin floating sudah aktif."
            }
        }
        val start = actionButton("JALANKAN BLUE BUBBLE") {
            if (Settings.canDrawOverlays(this)) {
                startService(Intent(this, FloatingService::class.java))
                statusText.text = "Blue bubble dijalankan."
            } else {
                statusText.text = "Aktifkan izin floating terlebih dahulu."
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            }
        }
        val stop = actionButton("HENTIKAN FLOATING") {
            stopService(Intent(this, FloatingService::class.java))
            statusText.text = "Floating dihentikan."
        }
        val keyHelp = actionButton("BUKA GOOGLE AI STUDIO") {
            openUrl("https://aistudio.google.com/app/apikey")
        }

        statusText = TextView(this).apply {
            text = "Status: siap"
            textSize = 13f
            setTextColor(Color.rgb(105, 205, 255))
            setPadding(0, dp(18), 0, 0)
        }

        val note = TextView(this).apply {
            text = "Gunakan floating panel sesuai aturan aplikasi yang sedang dibuka. Aplikasi ini tidak menyembunyikan perpindahan aplikasi atau memalsukan status sistem pengawas."
            textSize = 12f
            setTextColor(Color.rgb(160, 178, 202))
            setPadding(0, dp(18), 0, 0)
        }

        page.addView(title)
        page.addView(version)
        page.addView(keyField, LinearLayout.LayoutParams(-1, dp(52)))
        page.addView(saveKey)
        page.addView(permission)
        page.addView(start)
        page.addView(stop)
        page.addView(keyHelp)
        page.addView(statusText)
        page.addView(note)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.rgb(7, 15, 31))
            addView(page)
        })
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(18, 111, 210))
            setOnClickListener { action() }
            val p = LinearLayout.LayoutParams(-1, dp(50))
            p.topMargin = dp(10)
            layoutParams = p
        }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            statusText.text = "Tidak dapat membuka tautan: ${e.message}"
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
