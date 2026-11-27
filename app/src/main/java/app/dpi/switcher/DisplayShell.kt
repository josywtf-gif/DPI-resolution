package app.dpi.switcher

import android.content.Context
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

data class DisplayProfile(val width: Int, val height: Int, val dpi: Int)

object DisplayShell {
    const val REQUEST_CODE = 4107

    fun hasAccess(): Boolean =
        try { Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED }
        catch (_: Throwable) { false }

    fun requestAccess(activity: android.app.Activity) {
        if (!Shizuku.pingBinder()) throw IllegalStateException("Сначала запустите Shizuku")
        Shizuku.requestPermission(REQUEST_CODE)
    }

    private fun command(command: String): String {
        if (!Shizuku.pingBinder()) throw IllegalStateException("Shizuku не запущен")
        if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED)
            throw SecurityException("Нет разрешения Shizuku")
        val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)
        val output = BufferedReader(InputStreamReader(process.inputStream)).readText()
        val error = BufferedReader(InputStreamReader(process.errorStream)).readText()
        val code = process.waitFor()
        if (code != 0) throw IllegalStateException(error.ifBlank { output.ifBlank { "Команда завершилась с кодом $code" } })
        return output
    }

    fun readNativeProfile(): DisplayProfile {
        val size = command("wm size")
        val density = command("wm density")
        val sizeMatch = Regex("Physical size: (\\d+)x(\\d+)").find(size)
            ?: Regex("(\\d+)x(\\d+)").find(size)
            ?: throw IllegalStateException("Не удалось определить родное разрешение")
        val densityMatch = Regex("Physical density: (\\d+)").find(density)
            ?: Regex("(\\d+)").find(density)
            ?: throw IllegalStateException("Не удалось определить родной DPI")
        return DisplayProfile(sizeMatch.groupValues[1].toInt(), sizeMatch.groupValues[2].toInt(), densityMatch.groupValues[1].toInt())
    }

    fun apply(profile: DisplayProfile) {
        require(profile.width in 320..10000 && profile.height in 320..10000) { "Недопустимое разрешение" }
        require(profile.dpi in 80..1000) { "DPI должен быть от 80 до 1000" }
        command("wm size ${profile.width}x${profile.height} && wm density ${profile.dpi}")
    }

    fun resetNative() {
        command("wm size reset && wm density reset")
    }
}
