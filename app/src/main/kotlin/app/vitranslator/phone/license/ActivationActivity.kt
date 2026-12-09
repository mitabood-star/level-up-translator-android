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

        val prefs = getSharedPreferences("level_up_license", MODE_PRIVATE)

        val purple = 0xFF963DFF.toInt()
        val blue = 0xFF3478FF.toInt()
        val muted = 0xFFB0B4D0.toInt()

        actionBar?.hide()
        window.statusBarColor = 0xFF08091B.toInt()
        window.navigationBarColor = 0xFF08091B.toInt()

        fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

        fun rounded(fill: Int, stroke: Int, radius: Int) =
            android.graphics.drawable.GradientDrawable().apply {
                setColor(fill)
                cornerRadius = dp(radius).toFloat()
                setStroke(dp(1), stroke)
            }

        fun label(value: String, size: Float, color: Int) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
            }

        val root = FrameLayout(this).apply {
            setBackgroundColor(0xFF08091B.toInt())
        }

        root.addView(ImageView(this).apply {
            setImageResource(R.drawable.phone_background)
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.65f
        }, FrameLayout.LayoutParams(-1, -1))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            isFocusableInTouchMode = true
        }

        scroll.addView(layout)
        root.addView(scroll, FrameLayout.LayoutParams(-1, -1))

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.level_up_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        layout.addView(logo, LinearLayout.LayoutParams(dp(170), dp(170)))

        layout.addView(label("LEVEL UP", 32f, Color.WHITE).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            letterSpacing = 0.08f
        })

        layout.addView(label("TRANSLATOR", 17f, 0xFFC79AFF.toInt()).apply {
            letterSpacing = 0.25f
        })

        layout.addView(label("مترجم الألعاب الاحترافي", 15f, muted).apply {
            setPadding(0, dp(10), 0, dp(24))
        })

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            background = rounded(
                0xF217132F.toInt(),
                0xFF7551BA.toInt(),
                26
            )
            elevation = dp(8).toFloat()
        }

        layout.addView(panel, LinearLayout.LayoutParams(-1, -2))

        panel.addView(label("LIFETIME ACCESS", 11f, 0xFFC79AFF.toInt()).apply {
            letterSpacing = 0.18f
            background = rounded(0xFF302550.toInt(), purple, 20)
            setPadding(dp(14), dp(7), dp(14), dp(7))
        })

        panel.addView(label("تفعيل مدى الحياة", 25f, Color.WHITE).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(18), 0, dp(6))
        })

        panel.addView(label("أدخل مفتاح التفعيل الخاص بك", 14f, muted).apply {
            setPadding(0, 0, 0, dp(22))
        })

        val key = EditText(this).apply {
            hint = "LEVELUP-XXXX-XXXX"
            textSize = 16f
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setSingleLine(true)
            gravity = Gravity.CENTER
            textDirection = android.view.View.TEXT_DIRECTION_LTR
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            background = rounded(0xFF08091B.toInt(), purple, 16)
            setPadding(dp(12), 0, dp(12), 0)
            setText(prefs.getString("key", ""))
        }

        panel.addView(key, LinearLayout.LayoutParams(-1, dp(58)))

        val button = Button(this).apply {
            text = "تفعيل التطبيق"
            textSize = 19f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTypeface(null, android.graphics.Typeface.BOLD)
            backgroundTintList = null
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(purple, blue)
            ).apply {
                cornerRadius = dp(16).toFloat()
            }
        }

        panel.addView(button, LinearLayout.LayoutParams(-1, dp(56)).apply {
            topMargin = dp(16)
        })

        val status = label("", 14f, Color.WHITE).apply {
            setPadding(0, dp(12), 0, 0)
        }

        panel.addView(status)

        layout.addView(label("ادفع مرة واحدة • تفعيل مدى الحياة", 14f, 0xFFC79AFF.toInt()).apply {
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, dp(24), 0, dp(10))
        })

        layout.addView(label("POWERED BY LEVEL UP", 10f, muted).apply {
            letterSpacing = 0.15f
        })

        setContentView(root)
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
