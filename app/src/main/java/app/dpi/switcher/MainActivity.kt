package app.dpi.switcher

import android.app.Activity
import android.content.Intent
import android.content.ComponentName
import android.service.quicksettings.TileService
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dpi", MODE_PRIVATE) }
    private lateinit var toggle: Button
    private lateinit var state: TextView
    private lateinit var detail: TextView
    private var customActive = false
    private var nativeProfile: DisplayProfile? = null

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == DisplayShell.REQUEST_CODE) {
            if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Thread {
                    try {
                        DisplayShell.grantSecureSettings()
                        runOnUiThread { loadNative() }
                    } catch (e: Exception) {
                        runOnUiThread { toast(e.message ?: "Не удалось выдать системное разрешение") }
                    }
                }.start()
            } else toast("Разрешение Shizuku не предоставлено")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        customActive = prefs.getBoolean("custom_active", false)
        buildUi()
        if (DisplayShell.hasAccess(this)) loadNative() else showAccessRequired()
    }

    override fun onResume() {
        super.onResume()
        if (DisplayShell.hasAccess(this)) loadNative() else showAccessRequired()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(18), dp(24), dp(28))
            setBackgroundColor(Color.rgb(16, 21, 18))
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        header.addView(TextView(this).apply {
            text = "DPI"
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(0, dp(52), 1f))
        header.addView(TextView(this).apply {
            text = "⚙"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(165, 243, 193))
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(52), dp(52)))
        root.addView(header)

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        state = TextView(this).apply {
            text = "РОДНОЙ РЕЖИМ"
            textSize = 13f
            letterSpacing = .16f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(165, 243, 193))
        }
        center.addView(state)
        toggle = Button(this).apply {
            text = "ПЕРЕКЛЮЧИТЬ"
            textSize = 17f
            isAllCaps = false
            setTextColor(Color.rgb(16, 37, 26))
            background = rounded(Color.rgb(165, 243, 193), dp(100).toFloat())
            setOnClickListener { switchMode() }
        }
        center.addView(toggle, LinearLayout.LayoutParams(dp(220), dp(220)).apply { topMargin = dp(28); bottomMargin = dp(26) })
        detail = TextView(this).apply {
            text = "Определяем параметры экрана…"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(172, 184, 176))
        }
        center.addView(detail)
        root.addView(center, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "Одно нажатие — и экран возвращается к нужному профилю"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(112, 128, 117))
        })
        setContentView(root)
        render()
    }

    private fun loadNative() {
        Thread {
            try {
                val profile = DisplayShell.readNativeProfile(this@MainActivity)
                runOnUiThread {
                    nativeProfile = profile
                    detail.text = "Родной экран: ${profile.width} × ${profile.height} · ${profile.dpi} DPI"
                    render()
                }
            } catch (e: Exception) {
                runOnUiThread { detail.text = e.message ?: "Не удалось прочитать параметры экрана"; showAccessRequired() }
            }
        }.start()
    }

    private fun showAccessRequired() {
        state.text = "ТРЕБУЕТСЯ ДОСТУП"
        toggle.text = "ПОДКЛЮЧИТЬ SHIZUKU"
        toggle.setOnClickListener {
            try { DisplayShell.requestAccess(this) }
            catch (e: Exception) { toast(e.message ?: "Запустите Shizuku и повторите") }
        }
        detail.text = "Откройте настройки DPI для инструкции по подключению"
    }

    private fun switchMode() {
        if (!DisplayShell.hasAccess(this)) { showAccessRequired(); return }
        val hasProfile = prefs.getInt("width", 0) > 0 && prefs.getInt("height", 0) > 0 && prefs.getInt("dpi", 0) > 0
        if (!prefs.getBoolean("custom_active", false) && !hasProfile) {
            toast("Сначала задайте разрешение и DPI в настройках")
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }
        toggle.isEnabled = false
        Thread {
            try {
                customActive = ModeSwitcher.toggle(this@MainActivity)
                runOnUiThread {
                    render()
                    toggle.isEnabled = true
                    TileService.requestListeningState(
                        this@MainActivity,
                        ComponentName(this@MainActivity, DpiTileService::class.java)
                    )
                    toast(if (customActive) "Пользовательский режим включён" else "Родной режим восстановлен")
                }
            } catch (e: Exception) {
                runOnUiThread { toggle.isEnabled = true; toast(e.message ?: "Не удалось изменить экран") }
            }
        }.start()
    }

    private fun render() {
        if (!::toggle.isInitialized) return
        state.text = if (customActive) "ПОЛЬЗОВАТЕЛЬСКИЙ РЕЖИМ" else "РОДНОЙ РЕЖИМ"
        toggle.text = if (customActive) "ВЕРНУТЬ РОДНОЕ" else "ВКЛЮЧИТЬ DPI"
        toggle.background = rounded(if (customActive) Color.rgb(255, 197, 125) else Color.rgb(165, 243, 193), dp(100).toFloat())
        nativeProfile?.let { detail.text = "Родной экран: ${it.width} × ${it.height} · ${it.dpi} DPI" }
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
