package dev.airqs

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.service.quicksettings.TileService
import dev.airqs.model.BatterySnapshot
import dev.airqs.session.TileSession

class ScanService : Service() {
    companion object {
        var snapshot = BatterySnapshot()
        var listener: ((BatterySnapshot) -> Unit)? = null
    }
    private val handler = Handler(Looper.getMainLooper())
    private var session: TileSession? = null
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("airqs_scan", "Поиск AirPods", NotificationManager.IMPORTANCE_LOW))
        startForeground(1001, Notification.Builder(this, "airqs_scan")
            .setSmallIcon(R.drawable.ic_tile_airpods).setContentTitle("Поиск AirPods").setOngoing(true).build())
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.removeCallbacksAndMessages(null)
        session?.stop()
        session = TileSession(this) {
            snapshot = it
            listener?.invoke(it)
            TileService.requestListeningState(this, ComponentName(this, AirPodsTileService::class.java))
        }.also { it.start() }
        handler.postDelayed({ stopSelf() }, 20_000)
        return START_NOT_STICKY
    }
    override fun onDestroy() { handler.removeCallbacksAndMessages(null); session?.stop(); session = null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}
