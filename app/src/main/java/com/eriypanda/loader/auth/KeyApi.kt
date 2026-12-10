package com.eriypanda.loader.auth

import android.content.Context
import android.os.Build
import android.provider.Settings
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Verifikasi kunci ke panel admin EriyXPanda.
 * Endpoint: https://eriypanda.my.id/verify.php
 *
 * Parameter GET yang dikirim:
 *  key       = kunci dari admin
 *  device    = sidik jari perangkat (SHA-256 android_id|MODEL|BRAND, 32 hex)
 *  model     = Build.MODEL
 *  brand     = Build.BRAND
 *  app       = eriyxpanda
 *  version   = 1.3.1
 *
 * Respons JSON yang diterima:
 *  status        : valid | active | success | ok (diterima), expired | banned | invalid | inactive
 *  message       : pesan untuk ditampilkan
 *  name / nama   : nama pelanggan
 *  expires_at / kadaluarsa / kadaluwarsa / expiry / exp : waktu berlaku (epoch detik/ms atau tanggal)
 *  device        : bila terisi dan berbeda dari device HP ini -> ditolak (terkunci di perangkat lain)
 *  device_locked / locked : true bila kunci dikunci ke perangkat
 *  active        : true bila server memakai flag ini, bukan "status"
 */
object KeyApi {
    const val BASE_URL = "https://eriypanda.my.id/verify.php"

    data class Result(
        val ok: Boolean,
        val status: String,
        val message: String,
        val name: String?,
        val expiryMillis: Long,
        val deviceLocked: Boolean,
        val raw: String
    )

    /**
     * ID Perangkat yang ditampilkan di layar login.
     * Pelanggan menyalin ID ini dan memberikannya ke admin saat membuat kunci.
     */
    fun deviceHash(ctx: Context): String {
        val androidId = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
        val seed = "$androidId|${Build.MODEL}|${Build.BRAND}"
        val md = MessageDigest.getInstance("SHA-256")
        val hex = md.digest(seed.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        return hex.take(32)
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    fun verify(ctx: Context, key: String): Result {
        val device = deviceHash(ctx)
        val params = listOf(
            "key" to key.trim(),
            "device" to device,
            "model" to (Build.MODEL ?: ""),
            "brand" to (Build.BRAND ?: ""),
            "app" to "eriyxpanda",
            "version" to "1.3.1"
        )
        val url = URL(BASE_URL + "?" + params.joinToString("&") { (k, v) -> "$k=${enc(v)}" })

        var conn: HttpURLConnection? = null
        val raw: String
        try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 9000
                useCaches = false
                setRequestProperty("User-Agent", "EriyXPanda/1.3.1")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            raw = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                return Result(
                    ok = false,
                    status = "http_$code",
                    message = serverMessage(raw) ?: "Server mengembalikan kode $code.",
                    name = null,
                    expiryMillis = 0L,
                    deviceLocked = false,
                    raw = raw
                )
            }
        } catch (e: Exception) {
            return Result(
                ok = false,
                status = "error",
                message = "Tidak dapat menghubungi server kunci: ${e.localizedMessage ?: "koneksi gagal"}",
                name = null,
                expiryMillis = 0L,
                deviceLocked = false,
                raw = ""
            )
        } finally {
            conn?.disconnect()
        }

        val json = try {
            JSONObject(raw)
        } catch (_: Exception) {
            null
        }
        if (json == null) {
            return Result(false, "invalid", "Server merespon format tidak valid.", null, 0L, false, raw)
        }

        val status = json.optString("status", "invalid").ifBlank { "invalid" }
        val accepted = status in setOf("valid", "active", "success", "ok") || json.optBoolean("active", false)
        val name = (json.optString("name").ifBlank { json.optString("nama") }).ifBlank { null }

        val expiryRaw = listOf("expires_at", "kadaluarsa", "kadaluwarsa", "expiry", "exp")
            .map { json.optString(it) }.firstOrNull { it.isNotBlank() }
        val expiry = parseExpiry(expiryRaw)
        val now = System.currentTimeMillis()
        val expired = expiry in 1..now

        val serverDevice = json.optString("device").trim()
        val deviceMismatch = serverDevice.isNotEmpty() && serverDevice != device
        val deviceLocked = json.optBoolean("device_locked", false) ||
                json.optBoolean("locked", false) || deviceMismatch

        val message = when {
            deviceMismatch -> "Kunci terkunci di perangkat lain. Salin ID Perangkat di layar login ke admin."
            expired -> "Kunci sudah kedaluwarsa."
            status == "banned" -> "Kunci sedang dinonaktifkan."
            status == "inactive" -> "Kunci nonaktif."
            status == "expired" -> "Kunci sudah kedaluwarsa."
            else -> json.optString("message").ifBlank { if (accepted) "Kunci valid." else "Kunci ditolak server." }
        }

        val ok = accepted && !expired && !deviceMismatch
        return Result(ok, status, message, name, expiry, deviceLocked, raw)
    }

    private fun serverMessage(raw: String): String? = try {
        JSONObject(raw).optString("message").ifBlank { null }
    } catch (_: Exception) {
        null
    }

    private fun parseExpiry(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        trimmed.toLongOrNull()?.let { epoch ->
            return if (epoch <= 1_000_000_000_000L) epoch * 1000L else epoch
        }
        for (pattern in listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "dd-MM-yyyy")) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                return sdf.parse(trimmed)?.time ?: 0L
            }
        }
        return 0L
    }
}
