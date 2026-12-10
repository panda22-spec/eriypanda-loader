package com.eriypanda.loader.auth

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.eriypanda.loader.BuildConfig
import com.eriypanda.loader.config.AppConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Koneksi ke panel kunci Panda Admin (eriypanda.my.id/verify.php).
 *
 * Permintaan mengirim kunci, hash perangkat read-only, model, brand, dan versi APK.
 * Server mengembalikan status, pesan, nama pelanggan, dan batas waktu berlaku.
 * Hash perangkat hanya dicatat; loader tidak mengubah identifier sistem.
 */
object KeyApi {

    data class Result(
        val ok: Boolean,
        val status: String,
        val message: String,
        val name: String?,
        val expiryMillis: Long,
        val deviceLocked: Boolean,
        val raw: String
    )

    private val BASE_URL = AppConfig.VERIFY_URL

    fun deviceHash(ctx: Context): String {
        val androidId = Settings.Secure.getString(
            ctx.contentResolver, Settings.Secure.ANDROID_ID
        ).orEmpty()
        val raw = "$androidId|${Build.MODEL}|${Build.BRAND}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    fun verify(ctx: Context, key: String): Result {
        val params = listOf(
            "key" to key.trim(),
            "device" to deviceHash(ctx),
            "model" to Build.MODEL.orEmpty(),
            "brand" to Build.BRAND.orEmpty(),
            "app" to "eriyxpanda",
            "version" to BuildConfig.VERSION_NAME
        ).joinToString("&") { (k, v) -> "${enc(k)}=${enc(v)}" }

        var conn: HttpURLConnection? = null
        try {
            conn = (URL("$BASE_URL?$params").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 9000
                useCaches = false
                setRequestProperty("User-Agent", "EriyXPanda/${BuildConfig.VERSION_NAME}")
            }

            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()

            val json = runCatching { JSONObject(body) }.getOrNull()
            val status = json?.optString("status", "invalid")?.ifBlank { "invalid" } ?: "invalid"
            val name = json?.optString("name")?.takeIf { it.isNotBlank() }
                ?: json?.optString("nama")?.takeIf { it.isNotBlank() }

            val expiryRaw = json?.optString("expiry")?.ifBlank { null }
                ?: json?.optString("expires_at")?.ifBlank { null }
                ?: json?.optString("kadaluarsa")?.ifBlank { null }
                ?: json?.optString("kadaluwarsa")?.ifBlank { null }
                ?: json?.optString("exp")?.ifBlank { null }
            val expiryMillis = parseExpiry(expiryRaw)

            val statusOk = status.equals("valid", true) ||
                status.equals("active", true) ||
                status.equals("success", true) ||
                status.equals("ok", true) ||
                json?.optBoolean("active", false) == true
            val expired = expiryMillis in 1..System.currentTimeMillis()
            val deviceLocked = !json?.optString("device").isNullOrBlank() ||
                json?.optBoolean("device_locked", false) == true ||
                json?.optBoolean("locked", false) == true
            val ok = statusOk && !expired

            val finalMessage = when {
                expired -> "Kunci sudah kedaluwarsa."
                ok -> messageOrFallback(json, status, "Kunci valid.")
                else -> messageOrFallback(json, status, "Kunci ditolak server.")
            }

            return Result(ok, status, finalMessage, name, expiryMillis, deviceLocked, body)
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
    }

    private fun messageOrFallback(json: JSONObject?, status: String, fallback: String): String {
        val fromServer = json?.optString("message")?.takeIf { it.isNotBlank() }
        if (fromServer != null) return fromServer
        return when (status.lowercase()) {
            "expired" -> "Kunci sudah kedaluwarsa."
            "banned", "inactive" -> "Kunci sedang nonaktif."
            else -> fallback
        }
    }

    private fun parseExpiry(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "dd-MM-yyyy")
        for (pattern in patterns) {
            runCatching {
                val formatter = SimpleDateFormat(pattern, Locale.US)
                formatter.timeZone = TimeZone.getTimeZone("UTC")
                formatter.isLenient = false
                val parsed: Date? = formatter.parse(raw.trim())
                if (parsed != null) return parsed.time
            }
        }
        return raw.toLongOrNull()?.takeIf { it > 1_000_000_000_000L } ?: 0L
    }
}
