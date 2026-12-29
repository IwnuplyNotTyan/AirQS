package dev.airqs.ui

import dev.airqs.model.*

object TileFormatter {
    fun subtitle(snapshot: BatterySnapshot): String {
        val data = snapshot.data
        if (data != null) {
            val body = if (data.kind == PodKind.SINGLE) data.single?.let { "${it.percent}%${if (it.charging) "+" else ""}" }.orEmpty()
            else listOf("L" to data.left, "R" to data.right, "C" to data.case).mapNotNull { (label, slot) -> slot?.let { "$label ${it.percent}${if (it.charging) "+" else ""}" } }.joinToString(" ")
            if (body.isNotEmpty() && snapshot.source != null) return body
        }
        val status = snapshot.error?.text ?: if (snapshot.scanning) "Scanning…" else TileError.NO_AIRPODS.text
        return if (snapshot.error == TileError.NO_AIRPODS && snapshot.exactError != null) "$status · ${snapshot.exactError}" else status
    }
    fun contentDescription(snapshot: BatterySnapshot): String = "AirPods: ${subtitle(snapshot)}" +
        if (snapshot.source == BatterySource.APPROX_PUBLIC && snapshot.exactError != null) " — exact unavailable: ${snapshot.exactError}" else ""
}
