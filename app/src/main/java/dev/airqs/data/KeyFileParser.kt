package dev.airqs.data

data class KeyCredential(val irk: ByteArray?, val enc: ByteArray?)

object KeyFileParser {
    fun parse(text: String): KeyCredential? {
        var irk: ByteArray? = null
        var enc: ByteArray? = null
        text.lineSequence().forEach { line ->
            val s = line.trim()
            if (s.isEmpty() || s.startsWith("#")) return@forEach
            val i = s.indexOf('=')
            if (i < 0) return@forEach
            val key = s.substring(0, i).trim().lowercase()
            if (key != "irk" && key != "enc") return@forEach
            val value = s.substring(i + 1).filterNot { it == '-' || it == ':' || it.isWhitespace() }
            if (value.length != 32 || value.any { it.digitToIntOrNull(16) == null }) {
                if (key == "irk") irk = null else enc = null
            } else {
                val decoded = value.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                if (key == "irk") irk = decoded else enc = decoded
            }
        }
        return if (irk != null && enc != null) KeyCredential(irk, enc) else null
    }
}
