package app.vitranslator.phone.license

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import app.vitranslator.phone.R
import app.vitranslator.phone.ui.MainActivity
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class ActivationActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val green = 0xFFAAFF00.toInt()
        val prefs = getSharedPreferences("level_up_license", MODE_PRIVATE)

        actionBar?.hide()
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
        fun rounded(fill: Int, stroke: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), stroke)
        }
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.BLACK); isFillViewport = true }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(8), dp(12), dp(12))
            isFocusableInTouchMode = true
        }
        scroll.addView(layout)
        fun artwork(res: Int) = ImageView(this).apply {
            setImageResource(res)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        layout.addView(artwork(R.drawable.activation_hero), LinearLayout.LayoutParams(-1, -2))
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(18), dp(16), dp(12))
            background = rounded(0xFF101910.toInt(), green, 24)
        }
        layout.addView(panel, LinearLayout.LayoutParams(-1, -2))
        fun label(value: String, size: Float, color: Int) = TextView(this).apply {
            text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER
        }
        panel.addView(label("♛  تفعيل مدى الحياة", 25f, Color.WHITE).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        panel.addView(label("أدخل مفتاح التفعيل الخاص بك", 15f, 0xFFCFD8CC.toInt()).apply {
            setPadding(0, dp(8), 0, dp(16))
        })
        val key = EditText(this).apply {
            hint = "LEVELUP-XXXX-XXXX"
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF9AA89A.toInt())
            setSingleLine(true)
            gravity = Gravity.CENTER
            textDirection = android.view.View.TEXT_DIRECTION_LTR
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            background = rounded(0xFF0A110D.toInt(), green, 14)
            setPadding(dp(10), 0, dp(10), 0)
            setText(prefs.getString("key", ""))
        }
        panel.addView(key, LinearLayout.LayoutParams(-1, dp(54)))
        val button = Button(this).apply {
            text = "تفعيل التطبيق  🔒"
            textSize = 19f
            setTextColor(Color.BLACK)
            setTypeface(null, android.graphics.Typeface.BOLD)
            backgroundTintList = null
            background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(green, 0xFF59D900.toInt())).apply {
                cornerRadius = dp(28).toFloat()
            }
        }
        panel.addView(button, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(12) })
        val status = label("", 14f, Color.WHITE).apply { setPadding(0, dp(8), 0, 0) }
        panel.addView(status)
        layout.addView(artwork(R.drawable.activation_footer), LinearLayout.LayoutParams(-1, -2))
        setContentView(scroll)
        layout.requestFocus()

        button.setOnClickListener {
            val license = key.text.toString().trim()

            if (license.isEmpty()) {
                status.text = "يرجى إدخال مفتاح التفعيل"
                return@setOnClickListener
            }

            button.isEnabled = false
            status.text = "جاري التحقق من المفتاح..."

            Thread {
                try {
                    val device = Settings.Secure.getString(
                        contentResolver,
                        Settings.Secure.ANDROID_ID
                    ) ?: error("Device ID unavailable")

                    val connection = URL(
                        "https://level-up-activation.mitabood-726.workers.dev/activate"
                    ).openConnection() as HttpsURLConnection

                    val result = try {
                        connection.requestMethod = "POST"
                        connection.connectTimeout = 15000
                        connection.readTimeout = 15000
                        connection.doOutput = true
                        connection.setRequestProperty(
                            "Content-Type", "application/json"
                        )

                        val body = JSONObject()
                            .put("key", license)
                            .put("device_id", device)

                        connection.outputStream.use {
                            it.write(body.toString().toByteArray(Charsets.UTF_8))
                        }

                        val stream = if (connection.responseCode in 200..299)
                            connection.inputStream
                        else connection.errorStream

                        JSONObject(stream?.bufferedReader()?.use {
                            it.readText()
                        } ?: "{}")
                    } finally {
                        connection.disconnect()
                    }

                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        button.isEnabled = true

                        if (result.optBoolean("success") &&
                            result.optBoolean("lifetime") &&
                            result.optString("status") == "active") {

                            prefs.edit()
                                .putString("key", license)
                                .putBoolean("activated", true)
                                .putLong("last_verified", System.currentTimeMillis())
                                .apply()

                            startActivity(Intent(this, MainActivity::class.java))
                            finish()
                        } else {
                            status.text = "المفتاح غير صالح أو مستخدم على جهاز آخر"
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        button.isEnabled = true
                        status.text = "تعذر الاتصال بسيرفر التفعيل، حاول مجدداً"
                    }
                }
            }.start()
        }
    }
}
