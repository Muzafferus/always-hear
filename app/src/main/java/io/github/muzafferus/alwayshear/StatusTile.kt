package io.github.muzafferus.alwayshear

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import java.text.DateFormat
import java.util.Date

/**
 * Quick Settings tile. Tap: on / off (or resume when paused). Long-press opens the app.
 */
class StatusTile : TileService() {

    override fun onStartListening() = render()

    override fun onClick() {
        val s = Store.settings(this)
        when {
            !s.enabled -> Store.setEnabled(this, true)
            Store.isPaused(this) -> Store.resume(this)
            else -> Store.setEnabled(this, false)
        }
        render()
    }

    private fun render() {
        val tile = qsTile ?: return
        val s = Store.settings(this)
        val paused = Store.isPaused(this)
        tile.state = if (s.enabled && !paused) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.app_name)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_bell)
        if (Build.VERSION.SDK_INT >= 29) {
            tile.subtitle = when {
                !s.enabled -> getString(R.string.tile_off)
                paused -> getString(
                    R.string.tile_paused_until,
                    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.pausedUntil)),
                )
                else -> getString(R.string.tile_on)
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestUpdate(c: Context) {
            try {
                requestListeningState(c, ComponentName(c, StatusTile::class.java))
            } catch (_: Exception) { }
        }
    }
}
