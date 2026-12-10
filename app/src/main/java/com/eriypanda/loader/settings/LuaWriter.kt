package com.eriypanda.loader.settings

import java.io.File

/**
 * Penulis berkas konfigurasi bergaya `key=value` (EriyXPanda_settings.txt) dan
 * `c.key=` / `t.key=` (EriyXPanda.cfg). Mengganti baris yang sudah ada secara
 * regex, menambah di akhir bila kunci belum terdaftar.
 */
object LuaWriter {

    fun applyKeyValue(content: String, key: String, value: String): String {
        val k = key.trim()
        val regex = Regex("(?m)^\\s*" + Regex.escape(k) + "\\s*=.*$")
        val line = "$k=$value"
        return if (regex.containsMatchIn(content)) {
            content.replace(regex, line)
        } else {
            val base = content.trimEnd()
            (if (base.isEmpty()) "" else base + "\n") + line + "\n"
        }
    }

    fun applyMap(content: String, values: Map<String, String>): String {
        var out = content
        values.forEach { (key, value) -> out = applyKeyValue(out, key, value) }
        return out
    }

    fun writeLocalFile(file: File, values: Map<String, String>) {
        val existing = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        file.writeText(applyMap(existing, values), Charsets.UTF_8)
    }
}
