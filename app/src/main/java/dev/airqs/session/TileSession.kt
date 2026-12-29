package dev.airqs.session

import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import dev.airqs.ble.BleScanner
import dev.airqs.ble.ProximityParser
import dev.airqs.aap.AapClient
import dev.airqs.aap.AapSocketFactory
import dev.airqs.data.KeyStore
import dev.airqs.model.*
import dev.airqs.permissions.Permissions

class TileSession(private val context: Context, private val onSnapshot: (BatterySnapshot) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var running = false
    private var scanner: BleScanner? = null
    private var arbiter = SnapshotArbiter()
    private var timeout: Runnable? = null
    private var aap: AapClient? = null
    fun start() {
        if (running) return
        running = true; arbiter = SnapshotArbiter()
        if (!Permissions.hasScanPermission(context)) { arbiter.setAvailabilityError(TileError.PERMISSION); publish(false); return }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null || runCatching { !adapter.isEnabled }.getOrDefault(false)) { arbiter.setAvailabilityError(TileError.BT_OFF); publish(false); return }
        val keys = KeyStore(context); keys.importManualFileIfPresent()
        startAap(adapter, keys)
        val scan = BleScanner(adapter); scanner = scan
        var applePayloadSeen: ByteArray? = null
        val started = scan.start(object : BleScanner.Listener {
            override fun onAdvertisement(address: String?, rssi: Int, manufacturerData: ByteArray) { main.post {
                if (!running) return@post
                val advert = ProximityParser.parse(manufacturerData)
                if (advert == null) { applePayloadSeen = manufacturerData.copyOf(); return@post }
                val credential = address?.let(keys::matching)
                val exact = credential?.enc?.let { ProximityParser.decrypt(advert, it) }
                if (exact == null) arbiter.setExactError(if (credential == null) "no matching IRK key" else "decryption failed")
                arbiter.reportAdvert(AdvertReading(address ?: "${advert.modelId}", rssi, SystemClock.elapsedRealtime(), advert.publicData, exact)); publish(true)
            } }
            override fun onScanFailed(code: Int) { main.post { if (running) { arbiter.setExactError("scan failed: $code"); publish(false) } } }
        })
        if (!started) { arbiter.setAvailabilityError(TileError.SCAN_FAILED); publish(false); return }
        // AAP's classic L2CAP PSM 0x1001 is not exposed by Android's public
        // socket settings API. Keep this reason only as exact-source metadata.
        arbiter.setExactError("direct AAP classic L2CAP unavailable via public Android API")
        publish(true)
        timeout = Runnable {
            if (!running) return@Runnable
            when {
                scan.appleAdvertisementsSeen > 0 -> {
                    val sample = applePayloadSeen?.take(32)?.joinToString("") { "%02X".format(it) } ?: "unavailable"
                    arbiter.setExactError("Apple data ${applePayloadSeen?.size ?: 0}B: $sample")
                }
                scan.advertisementsSeen > 0 -> arbiter.setExactError("BLE seen; no Apple manufacturer data")
                else -> arbiter.setExactError("no BLE advertisements received")
            }
            publish(false, true)
        }.also { main.postDelayed(it, 10_000) }
    }
    fun stop() { running = false; timeout?.let(main::removeCallbacks); timeout = null; scanner?.stop(); scanner = null; aap?.close(); aap = null }
    fun restart() { stop(); start() }
    private fun publish(scanning: Boolean, timedOut: Boolean = false) { if (running) onSnapshot(arbiter.snapshot(SystemClock.elapsedRealtime(), scanning, timedOut)) }

    private fun startAap(adapter: android.bluetooth.BluetoothAdapter, keys: KeyStore) {
        Log.i("AirQS", "AAP startup; SDK=${android.os.Build.VERSION.SDK_INT}, connectPermission=${Permissions.hasConnectPermission(context)}")
        if (android.os.Build.VERSION.SDK_INT < 37 || !Permissions.hasConnectPermission(context) || !AapSocketFactory().isSupported()) {
            arbiter.setDirectUnavailable("AAP unsupported or unavailable"); return
        }
        try {
            val manager = context.getSystemService(BluetoothManager::class.java) ?: return
            val connected = (manager.getConnectedDevices(BluetoothProfile.A2DP) + manager.getConnectedDevices(BluetoothProfile.HEADSET)).map { it.address }.toSet()
            val candidates = adapter.bondedDevices.filter { it.address in connected }.sortedByDescending { it.name?.contains(Regex("airpods|beats|powerbeats", RegexOption.IGNORE_CASE)) == true }
            Log.i("AirQS", "connected bonded audio candidates=${candidates.size}; preferred=${candidates.count { it.name?.contains(Regex("airpods|beats|powerbeats", RegexOption.IGNORE_CASE)) == true }}")
            val device = candidates.firstOrNull() ?: run { arbiter.setDirectUnavailable("no connected bonded audio device"); return }
            val client = AapClient(); aap = client
            client.connect(device, object : AapClient.Listener {
                override fun onBattery(data: BatteryData) { main.post { if (running) { arbiter.updateAap(data, SystemClock.elapsedRealtime()); publish(true) } } }
                override fun onKeys(keys: dev.airqs.aap.AapKeys) {
                    val irk = keys.irk
                    val enc = keys.enc
                    if (irk != null && enc != null) this@TileSession.keysAdd(irk, enc)
                }
                override fun onDisconnected(reason: String) { main.post { if (running) { aap = null; arbiter.setDirectUnavailable("AAP: $reason"); publish(true) } } }
            })
        } catch (e: Exception) { Log.e("AirQS", "AAP setup failed: ${e.javaClass.simpleName}: ${e.message}"); arbiter.setDirectUnavailable("AAP: ${e.message ?: "unavailable"}") }
    }
    private fun keysAdd(irk: ByteArray, enc: ByteArray) { KeyStore(context).add(dev.airqs.data.KeyCredential(irk, enc)) }
}
