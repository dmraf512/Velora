package com.example.security

import java.io.ByteArrayOutputStream

object Base64Utils {
    private const val CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun encode(data: ByteArray): String {
        val out = StringBuilder((data.size * 4 + 2) / 3)
        var i = 0
        while (i < data.size) {
            val b0 = data[i++].toInt() and 0xFF
            val b1 = if (i < data.size) data[i++].toInt() and 0xFF else -1
            val b2 = if (i < data.size) data[i++].toInt() and 0xFF else -1

            out.append(CHARS[b0 shr 2])
            out.append(CHARS[((b0 and 0x03) shl 4) or (if (b1 != -1) (b1 shr 4) else 0)])
            out.append(if (b1 != -1) CHARS[((b1 and 0x0F) shl 2) or (if (b2 != -1) (b2 shr 6) else 0)] else '=')
            out.append(if (b2 != -1) CHARS[b2 and 0x3F] else '=')
        }
        return out.toString()
    }

    fun decode(s: String): ByteArray {
        val clean = s.filter { it in CHARS || it == '=' }
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < clean.length) {
            val c0 = clean[i++]
            val c1 = if (i < clean.length) clean[i++] else '='
            val c2 = if (i < clean.length) clean[i++] else '='
            val c3 = if (i < clean.length) clean[i++] else '='

            val v0 = CHARS.indexOf(c0)
            val v1 = CHARS.indexOf(c1)
            val v2 = if (c2 != '=') CHARS.indexOf(c2) else -1
            val v3 = if (c3 != '=') CHARS.indexOf(c3) else -1

            if (v0 != -1 && v1 != -1) {
                out.write((v0 shl 2) or (v1 shr 4))
                if (v2 != -1) {
                    out.write(((v1 and 0x0F) shl 4) or (v2 shr 2))
                    if (v3 != -1) {
                        out.write(((v2 and 0x03) shl 6) or v3)
                    }
                }
            }
        }
        return out.toByteArray()
    }
}
