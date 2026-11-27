package app.dpi.switcher

import android.content.Context

object ModeSwitcher {
    fun isCustomActive(context: Context): Boolean {
        val native = DisplayShell.readNativeProfile(context)
        return DisplayShell.isCustomActive(context, native)
    }

    fun toggle(context: Context): Boolean {
        if (!DisplayShell.hasAccess(context)) throw SecurityException("Нет разрешения Shizuku")
        val prefs = context.getSharedPreferences("dpi", Context.MODE_PRIVATE)
        val native = DisplayShell.readNativeProfile(context)
        // Источник истины — фактические wm overrides, а не сохранённый флаг:
        // он мог устареть после сбоя, перезагрузки или переключения плиткой.
        val currentlyCustom = DisplayShell.isCustomActive(context, native)
        val targetCustom = !currentlyCustom
        if (targetCustom) {
            val profile = DisplayProfile(
                prefs.getInt("width", 0), prefs.getInt("height", 0), prefs.getInt("dpi", 0)
            )
            if (profile.width == 0 || profile.height == 0 || profile.dpi == 0)
                throw IllegalStateException("Сначала задайте разрешение и DPI в настройках DPI")
            DisplayShell.apply(context, profile)
        } else {
            DisplayShell.resetNative(context)
        }
        prefs.edit().putBoolean("custom_active", targetCustom).apply()
        return targetCustom
    }
}
