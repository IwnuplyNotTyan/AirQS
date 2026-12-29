package dev.airqs.ble

import android.bluetooth.BluetoothAdapter
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.bluetooth.le.ScanFilter
import android.util.Log

class BleScanner(private val adapter: BluetoothAdapter) {
    interface Listener {
        fun onAdvertisement(address: String?, rssi: Int, manufacturerData: ByteArray)
        fun onScanFailed(code: Int)
    }
    private var callback: ScanCallback? = null
    @Volatile var advertisementsSeen: Int = 0
        private set
    @Volatile var appleAdvertisementsSeen: Int = 0
        private set
    fun start(listener: Listener): Boolean = try {
        val scanner = adapter.bluetoothLeScanner ?: return false
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) { deliver(result, listener) }
            override fun onBatchScanResults(results: MutableList<ScanResult>) { results.forEach { deliver(it, listener) } }
            override fun onScanFailed(errorCode: Int) { Log.e("AirQS-BLE", "scan failed code=$errorCode"); listener.onScanFailed(errorCode) }
            private fun deliver(result: ScanResult, l: Listener) {
                advertisementsSeen++
                val data = result.scanRecord?.getManufacturerSpecificData(0x004C) ?: return
                appleAdvertisementsSeen++
                val address = runCatching { result.device.address }.getOrNull()
                l.onAdvertisement(address, result.rssi, data)
            }
        }
        callback = cb
        val filter = ScanFilter.Builder().setManufacturerData(0x004C,
            ByteArray(27).also { it[0] = 0x07; it[1] = 0x19 },
            ByteArray(27).also { it[0] = 1; it[1] = 1 }).build()
        scanner.startScan(
            listOf(filter),
            ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_BALANCED)
                .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
                .setMatchMode(ScanSettings.MATCH_MODE_STICKY)
                .setNumOfMatches(ScanSettings.MATCH_NUM_MAX_ADVERTISEMENT)
                .setReportDelay(5000).build(), cb
        ); Log.i("AirQS-BLE", "Apple proximity BLE scan started"); true
    } catch (_: SecurityException) { false } catch (_: RuntimeException) { false }
    fun stop() { val cb = callback ?: return; callback = null; runCatching { adapter.bluetoothLeScanner?.stopScan(cb) } }
}
