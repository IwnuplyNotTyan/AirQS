package dev.airqs.ble

import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

/** Resolves Bluetooth Resolvable Private Addresses against an IRK. */
object RpaResolver {
    fun resolves(address: String, irk: ByteArray): Boolean {
        if (irk.size != 16) return false
        val parts = address.split(':')
        if (parts.size != 6 || parts.any { it.length != 2 || it.any { c -> c.digitToIntOrNull(16) == null } }) {
            return false
        }
        val octets = try {
            parts.map { it.toInt(16).toByte() }.toByteArray()
        } catch (_: Exception) {
            return false
        }
        return try {
            if (matches(octets, irk)) return true
            val reversed = octets.reversedArray()
            (reversed[0].toInt() and 0xC0) == 0x40 && matches(reversed, irk)
        } catch (_: Exception) {
            false
        }
    }

    private fun matches(octets: ByteArray, irk: ByteArray): Boolean {
        val rpa = octets.reversedArray()
        val prand = rpa.copyOfRange(3, 6)
        val hash = rpa.copyOfRange(0, 3)
        val plaintext = (prand + ByteArray(13)).reversedArray()
        val encrypted = Cipher.getInstance("AES/ECB/NoPadding").run {
            init(Cipher.ENCRYPT_MODE, SecretKeySpec(irk.reversedArray(), "AES"))
            doFinal(plaintext)
        }.reversedArray()
        return encrypted.copyOfRange(0, 3).contentEquals(hash)
    }
}
