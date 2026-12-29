package dev.airqs.data

import android.content.Context
import dev.airqs.ble.RpaResolver
import java.io.File

class KeyStore(private val context: Context) {
    private val prefs get() = context.getSharedPreferences("airqs_keys", Context.MODE_PRIVATE)
    fun credentials(): List<KeyCredential> = prefs.getStringSet("keys", emptySet()).orEmpty().mapNotNull { encoded ->
        val p = encoded.split('|'); if (p.size != 2) return@mapNotNull null
        KeyCredential(p[0].decodeHex(), p[1].decodeHex())
    }
    fun add(credential: KeyCredential) {
        if (credential.irk?.size != 16 && credential.enc?.size != 16) return
        val all = credentials().toMutableList()
        val key = credential.irk?.hex() ?: credential.enc?.hex() ?: return
        all.removeAll { (it.irk?.hex() ?: it.enc?.hex()) == key }
        all.add(0, credential); val encoded = all.take(8).map { "${it.irk?.hex().orEmpty()}|${it.enc?.hex().orEmpty()}" }.toSet()
        prefs.edit().putStringSet("keys", encoded).apply()
    }
    fun matching(address: String): KeyCredential? = credentials().firstOrNull { it.irk?.size == 16 && it.enc?.size == 16 && RpaResolver.resolves(address, it.irk) }
    fun importManualFileIfPresent() { runCatching { File(context.getExternalFilesDir(null), "enc_key.txt").takeIf(File::isFile)?.readText()?.let(KeyFileParser::parse)?.let(::add) } }
    private fun ByteArray.hex() = joinToString("") { "%02X".format(it) }
    private fun String.decodeHex() = takeIf { it.isNotEmpty() }?.chunked(2)?.map { it.toInt(16).toByte() }?.toByteArray()
}
