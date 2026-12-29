package dev.airqs.aap

import dev.airqs.model.BatteryData
import dev.airqs.model.PodKind
import dev.airqs.model.Slot

enum class AapBatteryType(val wireValue: Int) {
    SINGLE(1), RIGHT(2), LEFT(4), CASE(8);
    companion object { fun fromWire(value: Int) = entries.firstOrNull { it.wireValue == value } }
}
enum class AapChargingState(val wireValue: Int) {
    UNDEFINED(0), CHARGING(1), NOT_CHARGING(2), DISCONNECTED(4), CHARGING_OPTIMIZED(5);
    companion object { fun fromWire(value: Int) = entries.firstOrNull { it.wireValue == value } ?: UNDEFINED }
}
data class AapBattery(val type: AapBatteryType, val percent: Int, val charging: AapChargingState)
data class AapKeys(val irk: ByteArray?, val enc: ByteArray?)
sealed interface AapFrame {
    data class ConnectResponse(val status: Int) : AapFrame
    data class Message(val commandType: Int, val payload: ByteArray) : AapFrame
    data class Unknown(val packetType: Int) : AapFrame
}

object AapProtocol {
    const val PSM = 0x1001
    fun handshakePacket() = bytes("00 00 04 00 01 00 02 00 00 00 00 00 00 00 00 00")
    fun enableNotificationsPackets() = listOf(bytes("04 00 04 00 0F 00 FF FF EF FF"), bytes("04 00 04 00 0F 00 FF FF FF FF"))
    fun initExtPacket() = bytes("04 00 04 00 4D 00 D7 00 00 00 00 00 00 00")
    fun keyRequestPacket() = bytes("04 00 04 00 30 00 05 00")

    fun parseFrame(bytes: ByteArray): AapFrame? {
        if (bytes.size < 4) return null
        val type = le16(bytes, 0)
        return when (type) {
            1 -> if (bytes.size < 18) null else AapFrame.ConnectResponse(le16(bytes, 4))
            4 -> if (bytes.size < 6) null else AapFrame.Message(le16(bytes, 4), bytes.copyOfRange(6, bytes.size))
            else -> AapFrame.Unknown(type)
        }
    }

    fun parseBattery(payload: ByteArray): Map<AapBatteryType, AapBattery> {
        if (payload.isEmpty()) return emptyMap()
        val result = linkedMapOf<AapBatteryType, AapBattery>()
        val count = payload[0].toInt() and 0xff
        var offset = 1
        repeat(count) {
            if (offset + 5 > payload.size) return@repeat
            val type = AapBatteryType.fromWire(payload[offset].toInt() and 0xff)
            if (type != null) {
                val percent = payload[offset + 2].toInt() and 0xff
                val state = AapChargingState.fromWire(payload[offset + 3].toInt() and 0xff)
                if (percent <= 100) result[type] = AapBattery(type, percent, state)
            }
            offset += 5
        }
        return result
    }

    fun parseBatteryData(payload: ByteArray): BatteryData? {
        val batteries = parseBattery(payload)
        fun slot(type: AapBatteryType): Slot? = batteries[type]?.let {
            if (it.charging == AapChargingState.DISCONNECTED) null
            else Slot(it.percent, it.charging == AapChargingState.CHARGING || it.charging == AapChargingState.CHARGING_OPTIMIZED)
        }
        batteries[AapBatteryType.SINGLE]?.let { return BatteryData(PodKind.SINGLE, single = slot(AapBatteryType.SINGLE)) }
        return BatteryData(PodKind.DUAL, left = slot(AapBatteryType.LEFT), right = slot(AapBatteryType.RIGHT), case = slot(AapBatteryType.CASE)).takeIf { it.hasAny() }
    }

    fun parseKeys(payload: ByteArray): AapKeys? {
        if (payload.isEmpty()) return null
        var irk: ByteArray? = null
        var enc: ByteArray? = null
        val count = payload[0].toInt() and 0xff
        var offset = 1
        repeat(count) {
            if (offset + 4 > payload.size) return@repeat
            val type = payload[offset].toInt() and 0xff
            val length = payload[offset + 2].toInt() and 0xff
            offset += 4
            if (offset + length > payload.size) return@repeat
            if (length == 16) when (type) {
                1 -> irk = payload.copyOfRange(offset, offset + length)
                4 -> enc = payload.copyOfRange(offset, offset + length)
            }
            offset += length
        }
        return if (irk != null || enc != null) AapKeys(irk, enc) else null
    }

    private fun le16(b: ByteArray, i: Int) = (b[i].toInt() and 0xff) or ((b[i + 1].toInt() and 0xff) shl 8)
    private fun bytes(s: String) = s.trim().split(Regex("\\s+")).map { it.toInt(16).toByte() }.toByteArray()
}
