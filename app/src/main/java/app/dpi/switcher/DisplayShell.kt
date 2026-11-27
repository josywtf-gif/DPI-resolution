package app.dpi.switcher

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Point
import android.os.Process
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

data class DisplayProfile(val width: Int, val height: Int, val dpi: Int)

object DisplayShell {
    const val REQUEST_CODE = 4107

    fun hasAccess(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun requestAccess(activity: Activity) {
        if (!Shizuku.pingBinder()) throw IllegalStateException("Запустите Shizuku или выдайте разрешение через ADB")
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(REQUEST_CODE)
        } else {
            grantSecureSettings()
        }
    }

    fun grantSecureSettings() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED)
            throw SecurityException("Нет разрешения Shizuku")
        // Shizuku 13.1.x keeps newProcess private. Invoke that API reflectively
        // so the command still runs as the Shizuku shell user without compile-time
        // access to a private method.
        val process = try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            method.invoke(
                null,
                arrayOf("sh", "-c", "pm grant app.dpi.switcher android.permission.WRITE_SECURE_SETTINGS"),
                null,
                null
            ) as Process
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Не удалось запустить команду через Shizuku: ${e.message}", e)
        }
        val output = BufferedReader(InputStreamReader(process.inputStream)).readText()
        val error = BufferedReader(InputStreamReader(process.errorStream)).readText()
        val code = process.waitFor()
        if (code != 0) throw IllegalStateException(error.ifBlank { output.ifBlank { "Не удалось выдать WRITE_SECURE_SETTINGS" } })
    }

    private fun controller(context: Context): DisplayResolutionController {
        if (!hasAccess(context)) throw SecurityException("Нет WRITE_SECURE_SETTINGS. Выдайте разрешение через Shizuku или ADB.")
        return DisplayResolutionController(context.contentResolver)
    }

    fun readNativeProfile(context: Context): DisplayProfile {
        val c = controller(context)
        val point: Point = c.realResolution
        return DisplayProfile(point.x, point.y, c.realDensity)
    }

    fun apply(context: Context, profile: DisplayProfile) {
        require(profile.width in 320..10000 && profile.height in 320..10000) { "Недопустимое разрешение" }
        require(profile.dpi in 80..1000) { "DPI должен быть от 80 до 1000" }
        val c = controller(context)
        c.setResolution(profile.width, profile.height)
        c.setDensity(profile.dpi)
    }

    fun resetNative(context: Context) {
        val c = controller(context)
        c.clearResolution()
        c.clearDensity()
    }
}
