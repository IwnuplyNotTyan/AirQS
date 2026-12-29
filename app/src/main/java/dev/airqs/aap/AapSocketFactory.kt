package dev.airqs.aap

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket

/** Public Android sockets expose LE CoC, not the classic L2CAP transport AAP needs. */
class AapSocketFactory {
    fun isSupported(): Boolean = false
    fun create(device: BluetoothDevice): BluetoothSocket? = null
}
