package dev.airqs

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.airqs.model.BatterySnapshot
import dev.airqs.model.TileError
import dev.airqs.permissions.Permissions
import dev.airqs.ui.TileFormatter

class AirPodsTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        ScanService.listener = ::render
        render(if (Permissions.missingRuntimePermissions(this).isNotEmpty()) BatterySnapshot(error = TileError.PERMISSION) else ScanService.snapshot)
    }
    override fun onStopListening() { ScanService.listener = null; super.onStopListening() }
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, PermissionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (android.os.Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)) else @Suppress("DEPRECATION") startActivityAndCollapse(intent)
    }
    override fun onTileAdded() { super.onTileAdded(); render(BatterySnapshot(error = if (Permissions.missingRuntimePermissions(this).isEmpty()) null else TileError.PERMISSION)) }
    private fun render(snapshot: BatterySnapshot) {
        val tile = qsTile ?: return
        tile.label = "AirPods"; tile.subtitle = TileFormatter.subtitle(snapshot); tile.contentDescription = TileFormatter.contentDescription(snapshot)
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_airpods)
        tile.state = if (snapshot.data != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
