package app.dpi.switcher

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dpi", MODE_PRIVATE) }
    private lateinit var width: EditText
    private lateinit var height: EditText
    private lateinit var dpi: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
            setBackgroundColor(Color.rgb(16, 21, 18))
        }
        root.addView(TextView(this).apply {
            text = "Настройки"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "ПОЛЬЗОВАТЕЛЬСКИЙ ПРОФИЛЬ"
            textSize = 12f
            letterSpacing = .12f
            setTextColor(Color.rgb(165, 243, 193))
            setPadding(0, dp(28), 0, dp(14))
        })
        width = field("Ширина (px)", prefs.getInt("width", 0).takeIf { it > 0 }?.toString() ?: "")
        height = field("Высота (px)", prefs.getInt("height", 0).takeIf { it > 0 }?.toString() ?: "")
        dpi = field("Плотность (DPI)", prefs.getInt("dpi", 0).takeIf { it > 0 }?.toString() ?: "")
        listOf(width, height, dpi).forEach { root.addView(it, LinearLayout.LayoutParams(-1, dp(58)).apply { bottomMargin = dp(12) }) }

        val save = Button(this).apply {
            text = "СОХРАНИТЬ ПРОФИЛЬ"
            isAllCaps = false
            setTextColor(Color.rgb(16, 37, 26))
            background = rounded(Color.rgb(165, 243, 193))
            setOnClickListener { saveProfile() }
        }
        root.addView(save, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) })

        root.addView(TextView(this).apply {
            text = "РОДНОЙ ПРОФИЛЬ"
            textSize = 12f
            letterSpacing = .12f
            setTextColor(Color.rgb(165, 243, 193))
            setPadding(0, dp(30), 0, dp(10))
        })
        root.addView(TextView(this).apply {
            text = "Родное разрешение и DPI определяются автоматически. Этот профиль нельзя изменить или удалить — кнопка всегда возвращает исходные параметры."
            textSize = 14f
            setTextColor(Color.rgb(184, 194, 187))
        })
        val help = Button(this).apply {
            text = "ИНСТРУКЦИЯ: SHIZUKU И ADB"
            isAllCaps = false
            setTextColor(Color.rgb(165, 243, 193))
            background = rounded(Color.rgb(37, 49, 42))
            setOnClickListener { showHelp() }
        }
        root.addView(help, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(28) })
        setContentView(root)
    }

    private fun field(hintText: String, value: String) = EditText(this).apply {
        hint = hintText
        setHintTextColor(Color.rgb(116, 130, 120))
        setTextColor(Color.WHITE)
        textSize = 16f
        setSingleLine(true)
        inputType = android.text.InputType.TYPE_CLASS_NUMBER
        setText(value)
        background = rounded(Color.rgb(34, 43, 37))
        setPadding(dp(16), 0, dp(16), 0)
    }

    private fun saveProfile() {
        val w = width.text.toString().toIntOrNull()
        val h = height.text.toString().toIntOrNull()
        val d = dpi.text.toString().toIntOrNull()
        if (w == null || h == null || d == null || w !in 320..10000 || h !in 320..10000 || d !in 80..1000) {
            Toast.makeText(this, "Проверьте значения: ширина/высота 320–10000, DPI 80–1000", Toast.LENGTH_LONG).show()
            return
        }
        prefs.edit().putInt("width", w).putInt("height", h).putInt("dpi", d).apply()
        Toast.makeText(this, "Профиль сохранён", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun showHelp() {
        AlertDialog.Builder(this)
            .setTitle("Подключение DPI")
            .setMessage(
                "Вариант 1 — Shizuku (рекомендуется)\n" +
                "1. Установите Shizuku из официального источника: https://shizuku.rikka.app/\n" +
                "2. Запустите Shizuku через «Беспроводная отладка» или ADB с компьютера.\n" +
                "3. Вернитесь в DPI и нажмите центральную кнопку.\n" +
                "4. Подтвердите запрос доступа Shizuku.\n\n" +
                "Вариант 2 — ADB\n" +
                "1. Включите параметры разработчика и USB-отладку.\n" +
                "2. Подключите телефон к компьютеру, включите USB-отладку и выполните:\n" +
                "adb shell pm grant app.dpi.switcher android.permission.WRITE_SECURE_SETTINGS\n" +
                "3. Полностью закройте и снова откройте DPI.\n\n" +
                "Если команда ADB недоступна, запустите Shizuku через беспроводную отладку и выдайте DPI доступ в запросе Shizuku.\n\n" +
                "Если изображение стало неудобным, подключите ADB и выполните:\n" +
                "adb shell wm size reset\n" +
                "adb shell wm density reset"
            )
            .setPositiveButton("ПОНЯТНО", null)
            .show()
    }

    private fun rounded(color: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(14).toFloat() }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
