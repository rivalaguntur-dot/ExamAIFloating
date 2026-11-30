package com.cancer666.examaifloating

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors
import kotlin.math.abs

class FloatingService : Service() {
    private lateinit var windowManager: WindowManager
    private val preferences by lazy { getSharedPreferences("exam_ai", MODE_PRIVATE) }
    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var bubbleView: TextView? = null
    private var panelView: View? = null
    private var panelAnswer: TextView? = null
    private var panelStatus: TextView? = null
    private var promptField: EditText? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun bubbleLayoutParams(): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            dp(62), dp(62), overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(190)
        }

    private fun showBubble() {
        if (bubbleView != null) return

        val bubble = TextView(this).apply {
            text = "AI"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = roundedBackground(Color.rgb(0, 125, 255), dp(31))
            elevation = dp(10).toFloat()
            contentDescription = "Buka Exam AI Floating"
        }

        val params = bubbleLayoutParams()
        bubble.setOnTouchListener(object : View.OnTouchListener {
            private var downX = 0f
            private var downY = 0f
            private var originX = 0
            private var originY = 0
            private var dragged = false

            override fun onTouch(view: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        originX = params.x
                        originY = params.y
                        dragged = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - downX).toInt()
                        val dy = (event.rawY - downY).toInt()
                        if (abs(dx) + abs(dy) > dp(7)) dragged = true
                        params.x = (originX + dx).coerceIn(0, resources.displayMetrics.widthPixels - dp(62))
                        params.y = (originY + dy).coerceAtLeast(0)
                        try {
                            windowManager.updateViewLayout(bubble, params)
                        } catch (_: IllegalArgumentException) {
                            return false
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!dragged) togglePanel()
                        return true
                    }
                }
                return false
            }
        })

        bubbleView = bubble
        windowManager.addView(bubble, params)
    }

    private fun togglePanel() {
        if (panelView != null) {
            removePanel()
        } else {
            showPanel()
        }
    }

    private fun showPanel() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = roundedBackground(Color.rgb(9, 22, 43), dp(20))
            elevation = dp(12).toFloat()
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heading = TextView(this).apply {
            text = "EXAM AI  /  GEMINI"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }
        val close = TextView(this).apply {
            text = "✕"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(2), dp(4), dp(2))
            setOnClickListener { removePanel() }
        }
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(close)

        val prompt = EditText(this).apply {
            hint = "Tulis pertanyaan atau teks..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(145, 166, 194))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 2
            maxLines = 5
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = roundedBackground(Color.rgb(21, 42, 70), dp(12))
            setText(preferences.getString("draft", ""))
        }
        promptField = prompt

        val answer = TextView(this).apply {
            text = preferences.getString("last_answer", "Jawaban Gemini akan muncul di sini.")
            textSize = 13f
            setTextColor(Color.rgb(225, 237, 250))
            setPadding(dp(2), dp(10), dp(2), dp(10))
        }
        panelAnswer = answer

        val status = TextView(this).apply {
            text = "Siap"
            textSize = 11f
            setTextColor(Color.rgb(91, 190, 255))
            setPadding(0, dp(5), 0, dp(5))
        }
        panelStatus = status

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        actions.addView(actionButton("KIRIM") {
            val text = prompt.text.toString().trim()
            if (text.isEmpty()) {
                status.text = "Isi pertanyaan terlebih dahulu."
            } else {
                preferences.edit().putString("draft", text).apply()
                status.text = "Mengirim ke Gemini..."
                sendToGemini(text)
            }
        }, weightedParams())
        actions.addView(actionButton("SEARCH") {
            openExternal("https://www.google.com/search?q=${encode(prompt.text.toString())}")
        }, weightedParams())
        actions.addView(actionButton("TRANSLATE") {
            openExternal("https://translate.google.com/?sl=auto&tl=id&text=${encode(prompt.text.toString())}")
        }, weightedParams())

        val answerScroll = ScrollView(this).apply {
            isFillViewport = false
            addView(answer)
        }

        panel.addView(header)
        panel.addView(prompt, LinearLayout.LayoutParams(-1, dp(104)).apply {
            topMargin = dp(12)
        })
        panel.addView(actions, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(8)
        })
        panel.addView(status)
        panel.addView(answerScroll, LinearLayout.LayoutParams(-1, dp(220)))

        val width = (resources.displayMetrics.widthPixels - dp(28)).coerceAtMost(dp(360))
        val params = WindowManager.LayoutParams(
            width, WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = dp(105)
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        panelView = panel
        windowManager.addView(panel, params)
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 10f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedBackground(Color.rgb(0, 105, 220), dp(10))
            setOnClickListener { action() }
        }

    private fun weightedParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, dp(44), 1f).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        }

    private fun sendToGemini(prompt: String) {
        val apiKey = preferences.getString("gemini_key", "")?.trim().orEmpty()
        if (apiKey.isEmpty()) {
            panelStatus?.text = "API key belum disimpan di halaman utama."
            return
        }

        worker.execute {
            var result: String? = null
            var failure = "Tidak ada respons dari server."

            for (attempt in 1..3) {
                var connection: HttpURLConnection? = null
                try {
                    val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/interactions")
                    connection = (endpoint.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15000
                        readTimeout = 45000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        setRequestProperty("x-goog-api-key", apiKey)
                    }

                    val payload = JSONObject()
                        .put("model", "gemini-3.8-flash")
                        .put("input", prompt)
                    connection.outputStream.use { stream ->
                        stream.write(payload.toString().toByteArray(Charsets.UTF_8))
                    }

                    val code = connection.responseCode
                    val responseStream = if (code in 200..299) {
                        connection.inputStream
                    } else {
                        connection.errorStream
                    }
                    val responseBody = responseStream?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    }.orEmpty()

                    if (code !in 200..299) {
                        val detail = try {
                            JSONObject(responseBody).optJSONObject("error")?.optString("message")
                                ?: responseBody.take(400)
                        } catch (_: Exception) {
                            responseBody.take(400)
                        }
                        throw IllegalStateException("HTTP $code: $detail")
                    }

                    val json = JSONObject(responseBody)
                    result = extractOutputText(json)
                    if (result.isNullOrBlank()) {
                        throw IllegalStateException("Respons berhasil diterima, tetapi teks jawaban kosong.")
                    }
                    break
                } catch (e: Exception) {
                    failure = e.message ?: e.javaClass.simpleName
                    if (attempt < 3) {
                        try {
                            Thread.sleep(700L * attempt)
                        } catch (_: InterruptedException) {
                            Thread.currentThread().interrupt()
                            failure = "Pengiriman dihentikan."
                            break
                        }
                    }
                } finally {
                    connection?.disconnect()
                }
            }

            mainHandler.post {
                val answerView = panelAnswer
                val statusView = panelStatus
                if (result != null) {
                    answerView?.text = result
                    preferences.edit()
                        .putString("last_answer", result)
                        .putString("draft", prompt)
                        .apply()
                    statusView?.text = "Respons diterima dari Gemini."
                } else {
                    statusView?.text = "Gagal setelah percobaan: $failure"
                }
            }
        }
    }

    private fun extractOutputText(response: JSONObject): String {
        val steps = response.optJSONArray("steps")
            ?: throw IllegalStateException("Format respons tidak memiliki steps.")
        val texts = ArrayList<String>()
        for (i in 0 until steps.length()) {
            val step = steps.optJSONObject(i) ?: continue
            if (step.optString("type") != "model_output") continue
            val content = step.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val item = content.optJSONObject(j) ?: continue
                if (item.optString("type") == "text") {
                    val text = item.optString("text")
                    if (text.isNotBlank()) texts.add(text)
                }
            }
        }
        return texts.joinToString("\n\n")
    }

    private fun openExternal(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            panelStatus?.text = "Tidak dapat membuka aplikasi/tautan: ${e.message}"
        }
    }

    private fun removePanel() {
        panelView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: IllegalArgumentException) {
            }
        }
        panelView = null
        panelAnswer = null
        panelStatus = null
        promptField = null
    }

    private fun roundedBackground(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            setStroke(dp(1), Color.rgb(39, 139, 245))
        }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8")

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        removePanel()
        bubbleView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (_: IllegalArgumentException) {
            }
        }
        bubbleView = null
        worker.shutdownNow()
        super.onDestroy()
    }
}
