package dev.airqs.session

import dev.airqs.model.*

data class AdvertReading(val key: String, val rssi: Int, val observedAtMs: Long, val approx: BatteryData, val exact: BatteryData? = null)

class SnapshotArbiter(private val advertTtlMs: Long = 10_000L) {
    private var aap: BatteryData? = null
    private val adverts = linkedMapOf<String, AdvertReading>()
    private var availabilityError: TileError? = null
    private var directReason: String? = null
    private var exactError: String? = null
    fun updateAap(data: BatteryData?, nowMs: Long) { aap = data?.takeIf { it.hasAny() } }
    fun reportAdvert(reading: AdvertReading) { if (reading.approx.hasAny() || reading.exact?.hasAny() == true) adverts[reading.key] = reading }
    fun setAvailabilityError(error: TileError?) { availabilityError = error }
    fun setDirectUnavailable(reason: String?) { directReason = reason }
    fun setExactError(reason: String?) { exactError = reason }
    fun snapshot(nowMs: Long, scanning: Boolean, timedOut: Boolean = false): BatterySnapshot {
        availabilityError?.let { return BatterySnapshot(error = it) }
        aap?.let { return BatterySnapshot(it, BatterySource.EXACT_AAP) }
        val fresh = adverts.values.filter { nowMs - it.observedAtMs <= advertTtlMs }
            .sortedWith(compareByDescending<AdvertReading> { it.rssi }.thenByDescending { it.observedAtMs })
        fresh.firstNotNullOfOrNull { it.exact?.takeIf(BatteryData::hasAny) }?.let { return BatterySnapshot(it, BatterySource.EXACT_ADVERT) }
        fresh.firstOrNull { it.approx.hasAny() }?.let { return BatterySnapshot(it.approx, BatterySource.APPROX_PUBLIC, TileError.NO_EXACT, exactError = exactError ?: directReason ?: "no exact access") }
        if (timedOut) return BatterySnapshot(error = TileError.NO_AIRPODS, exactError = exactError)
        return BatterySnapshot(scanning = scanning)
    }
}
