package dev.airqs.ble

import dev.airqs.model.BatteryData
import dev.airqs.model.PodKind
import dev.airqs.model.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProximityParserTest {
    @Test fun `public vector decodes dual values and charging`() {
        val a = ProximityParser.parse(hex("07 19 01 0E 20 54 AA B5 31 00 00 E0 0C A7 8A 60 4B D3 7D F4 60 4F 2C 73 E9 A7 F4"))!!
        assertEquals(0x0E20, a.modelId)
        assertEquals(PodKind.DUAL, a.kind)
        assertTrue(a.flipped)
        assertEquals(BatteryData(PodKind.DUAL, left = Slot(100, true), right = Slot(100, true), case = Slot(50, false)), a.publicData)
    }

    @Test fun `flipped vector has unknown left and case but right 30`() {
        val a = ProximityParser.parse(hex("07 19 01 0E 20 00 F3 8F 02 00 04 79 C6 3F F9 C3 15 D9 11 A1 3C B1 58 66 B9 8B 67"))!!
        assertEquals(BatteryData(PodKind.DUAL, left = null, right = Slot(30, false), case = null), a.publicData)
    }

    @Test fun `single model uses low nibble and charges from flag bit 0`() {
        val a = ProximityParser.parse(hex("07 19 01 0A 20 00 7A 1F 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"))!!
        assertEquals(0x0A20, a.modelId)
        assertEquals(PodKind.SINGLE, a.kind)
        assertEquals(BatteryData(PodKind.SINGLE, single = Slot(100, true)), a.publicData)
    }

    @Test fun `unknown nibbles become null`() {
        val a = ProximityParser.parse(hex("07 19 01 0E 20 00 FB 0D 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"))!!
        assertEquals(BatteryData(PodKind.DUAL), a.publicData)
        assertFalse(a.publicData.hasAny())
    }

    @Test fun `skips other tlvs and ignores malformed input`() {
        val a = ProximityParser.parse(hex("01 02 AA BB 07 19 01 0E 20 54 AA B5 31 00 00 E0 0C A7 8A 60 4B D3 7D F4 60 4F 2C 73 E9 A7 F4"))
        assertNotNull(a)
        listOf(
            "", "07", "07 19 01", "07 18 01 0E 20 54 AA B5 31 00 00 E0 0C A7 8A 60 4B D3 7D F4 60 4F 2C 73 E9 A7 F4",
            "07 19 02 0E 20 54 AA B5 31 00 00 E0 0C A7 8A 60 4B D3 7D F4 60 4F 2C 73 E9 A7 F4"
        ).forEach { assertNull(ProximityParser.parse(hex(it))) }
    }

    private fun hex(s: String): ByteArray =
        s.split(" ").filter { it.isNotEmpty() }.map { it.toInt(16).toByte() }.toByteArray()
}
