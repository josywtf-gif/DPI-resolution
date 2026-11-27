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
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dpi", MODE_PRIVATE) }
    private lateinit var toggle: TextView
    private lateinit var state: TextView
    private lateinit var detail: TextView
    private lateinit var hint: TextView
    private var customActive = false
    private var switchInProgress = false
    private var nativeProfile: DisplayProfile? = null

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == DisplayShell.REQUEST_CODE) {
            if (grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED) loadNative()
            else toast("Разрешение Shizuku не предоставлено")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.rgb(10, 18, 14)
        window.navigationBarColor = Color.rgb(10, 18, 14)
        window.decorView.systemUiVisibility = 0
        Shizuku.addRequestPermissionResultListener(permissionListener)
        buildUi()
        if (DisplayShell.hasAccess(this)) loadNative() else showAccessRequired()
    }

    override fun onResume() {
        super.onResume()
        if (::toggle.isInitialized && !switchInProgress) {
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
            setPadding(dp(22), 0, dp(22), 0)
            setBackgroundColor(Color.rgb(10, 18, 14))
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(dp(22), bars.top + dp(8), dp(22), bars.bottom + dp(14))
            insets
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
        root.addView(header, LinearLayout.LayoutParams(-1, dp(58)))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        state = TextView(this).apply {
            textSize = 12f
            letterSpacing = .16f
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(9), dp(16), dp(9))
            setTextColor(MINT)
            background = rounded(Color.rgb(24, 39, 30), dp(30).toFloat())
        }
        content.addView(state)
        toggle = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setTextColor(Color.rgb(10, 28, 18))
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = oval(MINT)
            elevation = dp(8).toFloat()
            setOnClickListener { switchMode() }
        }
        content.addView(toggle, LinearLayout.LayoutParams(dp(220), dp(220)).apply {
            topMargin = dp(26); bottomMargin = dp(18)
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
            text = "Одно нажатие — переключение между родным и пользовательским профилем"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(111, 130, 117))
            setPadding(dp(12), dp(10), dp(12), dp(4))
        }
        root.addView(hint, LinearLayout.LayoutParams(-1, dp(52)))
        setContentView(root)
        ViewCompat.requestApplyInsets(root)
        render()
    }

    private fun loadNative() {
        Thread {
            try {
                val profile = DisplayShell.readNativeProfile(this@MainActivity)
                val actualCustom = DisplayShell.isCustomActive(this@MainActivity, profile)
                prefs.edit().putBoolean("custom_active", actualCustom).apply()
                runOnUiThread {
                    nativeProfile = profile
                    customActive = actualCustom
                    detail.text = if (actualCustom) currentCustomDescription() else nativeDescription(profile)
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
        toggle.setOnClickListener {
            try { DisplayShell.requestAccess(this) }
            catch (e: Exception) { toast(e.message ?: "Запустите Shizuku и повторите") }
        }
        detail.text = "Запустите Shizuku и подтвердите запрос доступа"
    }

    private fun switchMode() {
        if (switchInProgress) return
        if (!DisplayShell.hasAccess(this)) { showAccessRequired(); return }
        val hasProfile = prefs.getInt("width", 0) > 0 && prefs.getInt("height", 0) > 0 && prefs.getInt("dpi", 0) > 0
        if (!customActive && !hasProfile) {
            toast("Сначала задайте разрешение и DPI в настройках")
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }
        switchInProgress = true
        toggle.isEnabled = false
        toggle.text = "ПЕРЕКЛЮЧАЮ…"
        toggle.alpha = .65f
        Thread {
            try {
                val newState = ModeSwitcher.toggle(this@MainActivity)
                runOnUiThread {
                    customActive = newState
                    switchInProgress = false
                    toggle.isEnabled = true
                    toggle.alpha = 1f
                    render()
                    TileService.requestListeningState(this@MainActivity, ComponentName(this@MainActivity, DpiTileService::class.java))
                    toast(if (customActive) "Пользовательский профиль включён" else "Родной профиль восстановлен")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    switchInProgress = false
                    toggle.isEnabled = true
                    toggle.alpha = 1f
                    render()
                    toast(e.message ?: "Не удалось изменить параметры экрана")
                    loadNative()
                }
            }
        }.start()
    }

    private fun currentCustomDescription(): String {
        val w = prefs.getInt("width", 0)
        val h = prefs.getInt("height", 0)
        val d = prefs.getInt("dpi", 0)
        return "Текущий экран  ·  $w × $h  ·  $d DPI"
    }

    private fun nativeDescription(profile: DisplayProfile) =
        "Родной экран  ·  ${profile.width} × ${profile.height}  ·  ${profile.dpi} DPI"

    private fun render() {
        if (!::toggle.isInitialized || !::state.isInitialized) return
        state.text = if (customActive) "ПОЛЬЗОВАТЕЛЬСКИЙ ПРОФИЛЬ АКТИВЕН" else "РОДНОЙ ПРОФИЛЬ АКТИВЕН"
        toggle.text = if (customActive) "ВЕРНУТЬ\nРОДНОЕ" else "ВКЛЮЧИТЬ\nПРОФИЛЬ"
        toggle.background = oval(if (customActive) Color.rgb(255, 202, 139) else MINT)
        toggle.setOnClickListener { switchMode() }
        if (customActive) detail.text = currentCustomDescription()
        else nativeProfile?.let { detail.text = nativeDescription(it) }
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }
    private fun oval(color: Int) = GradientDrawable().apply { setColor(color); shape = GradientDrawable.OVAL }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    companion object { private val MINT = Color.rgb(165, 243, 193) }
}
