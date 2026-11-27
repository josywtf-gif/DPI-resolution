package app.dpi.switcher

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.service.quicksettings.TileService
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.WindowCompat
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dpi", MODE_PRIVATE) }
    private lateinit var toggle: TextView
    private lateinit var state: TextView
    private lateinit var detail: TextView
    private lateinit var hint: TextView
    private var customActive = false
    private var nativeProfile: DisplayProfile? = null

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == DisplayShell.REQUEST_CODE) {
            if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) loadNative()
            else toast("Разрешение Shizuku не предоставлено")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = Color.rgb(10, 18, 14)
        window.navigationBarColor = Color.rgb(10, 18, 14)
        window.decorView.systemUiVisibility = 0
        Shizuku.addRequestPermissionResultListener(permissionListener)
        customActive = prefs.getBoolean("custom_active", false)
        buildUi()
        if (DisplayShell.hasAccess(this)) loadNative() else showAccessRequired()
    }

    override fun onResume() {
        super.onResume()
        if (::toggle.isInitialized) {
            if (DisplayShell.hasAccess(this)) loadNative() else showAccessRequired()
        }
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(10), dp(22), dp(18))
            setBackgroundColor(Color.rgb(10, 18, 14))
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
        }, LinearLayout.LayoutParams(0, dp(54), 1f))
        header.addView(TextView(this).apply {
            text = "⚙"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(MINT)
            background = rounded(Color.rgb(24, 39, 30), dp(18).toFloat())
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        root.addView(header)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        state = TextView(this).apply {
            textSize = 12f
            letterSpacing = .18f
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(9), dp(16), dp(9))
            setTextColor(MINT)
            background = rounded(Color.rgb(24, 39, 30), dp(30).toFloat())
        }
        content.addView(state)
        toggle = TextView(this).apply {
            textSize = 19f
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setTextColor(Color.rgb(10, 28, 18))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = oval(MINT)
            elevation = dp(8).toFloat()
            setOnClickListener { switchMode() }
        }
        content.addView(toggle, LinearLayout.LayoutParams(dp(224), dp(224)).apply {
            topMargin = dp(30); bottomMargin = dp(24)
            gravity = Gravity.CENTER
        })
        detail = TextView(this).apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(180, 193, 184))
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        content.addView(detail)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))

        hint = TextView(this).apply {
            text = "Одно нажатие — переключение между двумя профилями экрана"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(111, 130, 117))
            setPadding(dp(12), dp(12), dp(12), dp(4))
        }
        root.addView(hint)
        setContentView(root)
        render()
    }

    private fun loadNative() {
        Thread {
            try {
                val profile = DisplayShell.readNativeProfile(this@MainActivity)
                runOnUiThread {
                    nativeProfile = profile
                    detail.text = "Родной экран  ·  ${profile.width} × ${profile.height}  ·  ${profile.dpi} DPI"
                    render()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    detail.text = e.message ?: "Не удалось прочитать параметры экрана"
                    showAccessRequired()
                }
            }
        }.start()
    }

    private fun showAccessRequired() {
        if (!::state.isInitialized || !::toggle.isInitialized) return
        state.text = "ТРЕБУЕТСЯ ДОСТУП SHIZUKU"
        toggle.text = "ПОДКЛЮЧИТЬ"
        toggle.background = oval(MINT)
        detail.text = "Запустите Shizuku и подтвердите запрос доступа"
        toggle.setOnClickListener {
            try { DisplayShell.requestAccess(this) }
            catch (e: Exception) { toast(e.message ?: "Запустите Shizuku и повторите") }
        }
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
        toggle.alpha = .65f
        Thread {
            try {
                customActive = ModeSwitcher.toggle(this@MainActivity)
                runOnUiThread {
                    toggle.isEnabled = true
                    toggle.alpha = 1f
                    render()
                    TileService.requestListeningState(this@MainActivity, ComponentName(this@MainActivity, DpiTileService::class.java))
                    toast(if (customActive) "Пользовательский профиль включён" else "Родной профиль восстановлен")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    toggle.isEnabled = true
                    toggle.alpha = 1f
                    toast(e.message ?: "Не удалось изменить параметры экрана")
                }
            }
        }.start()
    }

    private fun render() {
        if (!::toggle.isInitialized || !::state.isInitialized) return
        state.text = if (customActive) "ПОЛЬЗОВАТЕЛЬСКИЙ ПРОФИЛЬ" else "РОДНОЙ ПРОФИЛЬ"
        toggle.text = if (customActive) "ВЕРНУТЬ\nРОДНОЕ" else "ВКЛЮЧИТЬ\nПРОФИЛЬ"
        toggle.background = oval(if (customActive) Color.rgb(255, 202, 139) else MINT)
        toggle.setOnClickListener { switchMode() }
        if (customActive) {
            val w = prefs.getInt("width", 0); val h = prefs.getInt("height", 0); val d = prefs.getInt("dpi", 0)
            detail.text = "Настроенный экран  ·  $w × $h  ·  $d DPI"
        } else {
            nativeProfile?.let { detail.text = "Родной экран  ·  ${it.width} × ${it.height}  ·  ${it.dpi} DPI" }
        }
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }
    private fun oval(color: Int) = GradientDrawable().apply { setColor(color); shape = GradientDrawable.OVAL }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object { private val MINT = Color.rgb(165, 243, 193) }
}
