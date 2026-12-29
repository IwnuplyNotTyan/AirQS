package dev.airqs.model

enum class PodKind { DUAL, SINGLE }

enum class BatterySource { EXACT_AAP, EXACT_ADVERT, APPROX_PUBLIC }

enum class TileError(val text: String) {
    PERMISSION("ERR: permission"), BT_OFF("ERR: BT off"), NO_AIRPODS("ERR: no AirPods"),
    SCAN_FAILED("ERR: scan failed"), NO_DIRECT("ERR: no direct"), NO_EXACT("ERR: no exact")
}

data class Slot(val percent: Int, val charging: Boolean = false)

data class BatteryData(
    val kind: PodKind,
    val left: Slot? = null, val right: Slot? = null, val case: Slot? = null, val single: Slot? = null,
) {
    fun hasAny(): Boolean = left != null || right != null || case != null || single != null
}

data class SourceReading(val data: BatteryData, val source: BatterySource, val observedAtMs: Long)

data class BatterySnapshot(
    val data: BatteryData? = null, val source: BatterySource? = null,
    val error: TileError? = null, val scanning: Boolean = false, val exactError: String? = null,
)
