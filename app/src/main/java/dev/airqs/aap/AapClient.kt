package dev.airqs.aap

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.util.Log
import dev.airqs.model.BatteryData
import java.util.concurrent.atomic.AtomicBoolean

class AapClient(private val factory: AapSocketFactory = AapSocketFactory()) {
    private val tag = "AirQS-AAP"
    interface Listener { fun onBattery(data: BatteryData); fun onKeys(keys: AapKeys); fun onDisconnected(reason: String) }
    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var worker: Thread? = null
    private val closed = AtomicBoolean(false)
    fun connect(device: BluetoothDevice, listener: Listener) {
        close(); closed.set(false)
        val s = factory.create(device)
        if (s == null) { Log.w(tag, "socket factory returned null"); listener.onDisconnected("L2CAP unsupported"); return }
        Log.i(tag, "socket created; starting connect")
        socket = s
        val reported = AtomicBoolean(false)
        fun disconnected(reason: String) { if (reported.compareAndSet(false, true) && !closed.get()) listener.onDisconnected(reason) }
        worker = Thread({
            try {
                s.connect()
                Log.i(tag, "L2CAP connected")
                val out = s.outputStream
                out.write(AapProtocol.handshakePacket())
                AapProtocol.enableNotificationsPackets().forEach(out::write)
                out.write(AapProtocol.initExtPacket()); out.write(AapProtocol.keyRequestPacket()); out.flush()
                Log.i(tag, "AAP handshake packets sent")
                val buffer = ByteArray(1024)
                while (!closed.get()) {
                    val n = s.inputStream.read(buffer)
                    if (n < 0) throw IllegalStateException("socket closed")
                    Log.i(tag, "received frame: ${n} bytes")
                    when (val frame = AapProtocol.parseFrame(buffer.copyOf(n))) {
                        is AapFrame.ConnectResponse -> if (frame.status != 0) throw IllegalStateException("connect status ${frame.status}")
                        is AapFrame.Message -> when (frame.commandType) {
                            4 -> AapProtocol.parseBatteryData(frame.payload)?.let(listener::onBattery)
                            0x31 -> AapProtocol.parseKeys(frame.payload)?.let(listener::onKeys)
                        }
                        else -> Unit
                    }
                }
            } catch (e: Exception) { Log.e(tag, "worker failed: ${e.javaClass.simpleName}: ${e.message}"); disconnected(e.message ?: e.javaClass.simpleName) }
        }, "airqs-aap").also { it.start() }
    }
    fun close() { closed.set(true); runCatching { socket?.close() }; socket = null; worker?.interrupt(); worker = null }
}
