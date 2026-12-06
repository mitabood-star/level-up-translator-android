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

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
            setBackgroundColor(Color.BLACK)
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.level_up_splash)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        layout.addView(logo, LinearLayout.LayoutParams(-1, (180 * resources.displayMetrics.density).toInt()))

        val title = TextView(this).apply {
            text = "LEVEL UP TRANSLATOR"
            textSize = 24f
            setTextColor(green)
            gravity = Gravity.CENTER
        }
        layout.addView(title)

        val subtitle = TextView(this).apply {
            text = "تفعيل مدى الحياة"
            textSize = 20f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 20)
        }
        layout.addView(subtitle)

        val key = EditText(this).apply {
            hint = "LEVELUP-XXXX-XXXX"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
            gravity = Gravity.CENTER
            setText(prefs.getString("key", ""))
        }
        layout.addView(key, LinearLayout.LayoutParams(-1, -2))

        val button = Button(this).apply {
            text = "تفعيل التطبيق"
            setBackgroundColor(green)
            setTextColor(Color.BLACK)
        }
        layout.addView(button, LinearLayout.LayoutParams(-1, -2))

        val status = TextView(this).apply {
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 0)
        }
        layout.addView(status)

        setContentView(layout)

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
