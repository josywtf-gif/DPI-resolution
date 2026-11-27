package app.dpi.switcher

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.content.Intent
import android.os.Build
import android.widget.Toast

class DpiTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        if (!DisplayShell.hasAccess(this)) {
            Toast.makeText(this, "Откройте DPI и настройте доступ Shizuku или ADB", Toast.LENGTH_LONG).show()
            unlockAndRun {
                startActivityAndCollapse(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            return
        }
        qsTile?.state = Tile.STATE_UNAVAILABLE
        qsTile?.updateTile()
        Thread {
            try {
                val custom = ModeSwitcher.toggle(this)
                android.os.Handler(mainLooper).post {
                    refreshTile()
                    Toast.makeText(this, if (custom) "Пользовательское разрешение включено" else "Родное разрешение восстановлено", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.os.Handler(mainLooper).post {
                    refreshTile()
                    Toast.makeText(this, e.message ?: "Не удалось переключить режим", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val custom = try { ModeSwitcher.isCustomActive(this) }
            catch (_: Exception) { getSharedPreferences("dpi", MODE_PRIVATE).getBoolean("custom_active", false) }
        tile.icon = Icon.createWithResource(this, R.drawable.ic_dpi_tile)
        tile.label = if (custom) "DPI: настроенное" else "DPI: родное"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (custom) "Нажмите для возврата" else "Нажмите для переключения"
        }
        tile.state = if (!DisplayShell.hasAccess(this)) Tile.STATE_UNAVAILABLE
            else if (custom) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
