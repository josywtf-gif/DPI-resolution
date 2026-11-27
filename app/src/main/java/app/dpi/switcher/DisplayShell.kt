package app.dpi.switcher

import android.app.Activity
import android.content.Context
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

data class DisplayProfile(val width: Int, val height: Int, val dpi: Int)

object DisplayShell {
    const val REQUEST_CODE = 4107

    fun hasAccess(context: Context): Boolean =
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun requestAccess(activity: Activity) {
        if (!Shizuku.pingBinder()) {
            throw IllegalStateException("Сначала запустите Shizuku через беспроводную отладку")
        }
        if (Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(REQUEST_CODE)
        }
    }

    private fun runShell(command: String): String {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Нет разрешения Shizuku. Откройте настройки доступа и подтвердите запрос.")
        }
        val process = try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
            )
            method.isAccessible = true
            method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        } catch (e: Exception) {
            throw IllegalStateException("Не удалось выполнить команду Shizuku: ${e.message}", e)
        }
        val output = BufferedReader(InputStreamReader(process.inputStream)).readText()
        val error = BufferedReader(InputStreamReader(process.errorStream)).readText()
        val code = process.waitFor()
        if (code != 0) throw IllegalStateException(error.ifBlank { output.ifBlank { "Команда завершилась с кодом $code" } })
        return output.trim()
    }

    fun readNativeProfile(context: Context): DisplayProfile {
        val sizeOutput = runShell("wm size")
        val densityOutput = runShell("wm density")
        val size = Regex("Physical size: ([0-9]+)x([0-9]+)").find(sizeOutput)
            ?: throw IllegalStateException("Не удалось определить физическое разрешение: $sizeOutput")
        val density = Regex("Physical density: ([0-9]+)").find(densityOutput)
            ?: throw IllegalStateException("Не удалось определить родной DPI: $densityOutput")
        return DisplayProfile(size.groupValues[1].toInt(), size.groupValues[2].toInt(), density.groupValues[1].toInt())
    }

    fun readCurrentProfile(context: Context): DisplayProfile {
        val sizeOutput = runShell("wm size")
        val densityOutput = runShell("wm density")
        val physicalSize = Regex("Physical size: ([0-9]+)x([0-9]+)").find(sizeOutput)
            ?: throw IllegalStateException("Не удалось прочитать физическое разрешение: $sizeOutput")
        val overrideSize = Regex("Override size: ([0-9]+)x([0-9]+)").find(sizeOutput)
        val physicalDensity = Regex("Physical density: ([0-9]+)").find(densityOutput)
            ?: throw IllegalStateException("Не удалось прочитать физический DPI: $densityOutput")
        val overrideDensity = Regex("Override density: ([0-9]+)").find(densityOutput)
        val size = overrideSize ?: physicalSize
        val density = overrideDensity ?: physicalDensity
        return DisplayProfile(size.groupValues[1].toInt(), size.groupValues[2].toInt(), density.groupValues[1].toInt())
    }

    fun isCustomActive(context: Context, native: DisplayProfile): Boolean {
        val current = readCurrentProfile(context)
        return current.width != native.width || current.height != native.height || current.dpi != native.dpi
    }

    fun apply(context: Context, profile: DisplayProfile) {
        require(profile.width in 320..10000 && profile.height in 320..10000) { "Недопустимое разрешение" }
        require(profile.dpi in 80..1000) { "DPI должен быть от 80 до 1000" }
        runShell("wm size ${profile.width}x${profile.height}")
        runShell("wm density ${profile.dpi}")
        val actual = readCurrentProfile(context)
        if (actual != profile) throw IllegalStateException("Система не применила профиль. Сейчас: ${actual.width} × ${actual.height}, ${actual.dpi} DPI")
    }

    fun resetNative(context: Context) {
        runShell("wm size reset")
        runShell("wm density reset")
        val current = readCurrentProfile(context)
        val native = readNativeProfile(context)
        if (current != native) throw IllegalStateException("Не удалось полностью восстановить родные параметры экрана")
    }
}
