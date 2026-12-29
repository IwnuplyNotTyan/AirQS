package dev.airqs.ble

import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import dev.airqs.model.BatteryData
import dev.airqs.model.PodKind
import dev.airqs.model.Slot

data class PublicAdvert(
    val modelId: Int, val kind: PodKind, val flipped: Boolean,
    val publicData: BatteryData, val encryptedBlock: ByteArray,
)

object ProximityParser {
    private const val TLV_TYPE_PROXIMITY = 0x07
    private const val PROXIMITY_LENGTH = 25
    private const val PROXIMITY_PREFIX = 0x01

    private val SINGLE_MODEL_IDS = setOf(
        0x0A20, 0x1F20, 0x2D20, 0x3820, 0x1020, 0x0620,
        0x2520, 0x0C20, 0x1720, 0x0520, 0x0320, 0x0D20,
    )

    fun parse(manufacturerData: ByteArray): PublicAdvert? {
        var offset = 0
        while (offset + 2 <= manufacturerData.size) {
            val type = manufacturerData[offset].toInt() and 0xFF
            val len = manufacturerData[offset + 1].toInt() and 0xFF
            if (offset + 2 + len > manufacturerData.size) return null
            if (type == TLV_TYPE_PROXIMITY &&
                len == PROXIMITY_LENGTH &&
                (manufacturerData[offset + 2].toInt() and 0xFF) == PROXIMITY_PREFIX
            ) {
                return parsePayload(manufacturerData.copyOfRange(offset + 2, offset + 2 + PROXIMITY_LENGTH))
            }
            offset += 2 + len
        }
        return null
    }

    /** Decrypts Apple's 16-byte battery block. Returns null for malformed or unusable data. */
    fun decrypt(advert: PublicAdvert, encKey: ByteArray): BatteryData? {
        if (encKey.size != 16 || advert.encryptedBlock.size != 16) return null
        val block = try {
            Cipher.getInstance("AES/ECB/NoPadding").run {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(encKey, "AES"))
                doFinal(advert.encryptedBlock)
            }
        } catch (_: Exception) {
            return null
        }
        fun slotAt(index: Int): Slot? {
            val raw = block[index].toInt() and 0xFF
            val percent = raw and 0x7F
            return if (percent <= 100) Slot(percent, raw and 0x80 != 0) else null
        }
        return when (advert.kind) {
            PodKind.SINGLE -> slotAt(1)?.let { BatteryData(PodKind.SINGLE, single = it) }
            PodKind.DUAL -> {
                val first = slotAt(1)
                val second = slotAt(2)
                val left = if (advert.flipped) second else first
                val right = if (advert.flipped) first else second
                val case = slotAt(3)
                BatteryData(PodKind.DUAL, left, right, case).takeIf { it.hasAny() }
            }
        }
    }

    private fun parsePayload(p: ByteArray): PublicAdvert {
        val modelId = ((p[1].toInt() and 0xFF) shl 8) or (p[2].toInt() and 0xFF)
        val kind = if (modelId in SINGLE_MODEL_IDS) PodKind.SINGLE else PodKind.DUAL
        val flipped = (p[3].toInt() and 0x20) == 0
        val pods = p[4].toInt() and 0xFF
        val flags = p[5].toInt() and 0xFF

        val publicData = when (kind) {
            PodKind.DUAL -> {
                val high = (pods shr 4) and 0x0F
                val low = pods and 0x0F
                val leftNibble = if (flipped) high else low
                val rightNibble = if (flipped) low else high
                val leftCharging = if (flipped) (flags and 0x20) != 0 else (flags and 0x10) != 0
                val rightCharging = if (flipped) (flags and 0x10) != 0 else (flags and 0x20) != 0
                val caseCharging = (flags and 0x40) != 0
                BatteryData(
                    kind = PodKind.DUAL,
                    left = slot(leftNibble, leftCharging),
                    right = slot(rightNibble, rightCharging),
                    case = slot(flags and 0x0F, caseCharging),
                )
            }
            PodKind.SINGLE -> BatteryData(
                kind = PodKind.SINGLE,
                single = slot(pods and 0x0F, (flags and 0x10) != 0),
            )
        }

        return PublicAdvert(
            modelId = modelId,
            kind = kind,
            flipped = flipped,
            publicData = publicData,
            encryptedBlock = p.copyOfRange(9, 25),
        )
    }

    private fun slot(nibble: Int, charging: Boolean): Slot? =
        if (nibble in 0..10) Slot(nibble * 10, charging) else null
}
