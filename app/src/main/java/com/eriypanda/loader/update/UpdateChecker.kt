package com.eriypanda.loader.update

import android.content.Context
import com.eriypanda.loader.BuildConfig
import com.eriypanda.loader.config.AppConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pemeriksa versi payload, padanan alur `Downtwo.Version()` pada loader referensi:
 *
 * 1. Ambil `version.txt` dari sumber payload (jsDelivr branch main, lalu GitHub
 *    Releases). Berkas ini hanya berisi nomor versi, misalnya `4.7.0.21747`.
 * 2. Bandingkan dengan versi payload terakhir yang berhasil diunduh di perangkat.
 * 3. Bila nomor berbeda atau berkas PAK lokal tidak ada, tanda unduh ulang;
 *    bila sama, unduhan dilewati agar kuota dan waktu tidak terbuang.
 *
 * Loader tidak mengunggah apa pun ke server. Arah data selalu
 * GitHub/CDN -> aplikasi -> folder privat game (lewat Shizuku).
 */
object UpdateChecker {

    private const val PREF = "eriy_payload_prefs"
    private const val FIELD_VERSION = "payload_version"

    fun localVersion(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(FIELD_VERSION, "").orEmpty().trim()

    fun saveVersion(ctx: Context, version: String) {
        val value = version.trim()
        if (value.isEmpty()) return
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString(FIELD_VERSION, value).apply()
    }

    /** Deret sumber version.txt: CDN branch main, lalu Releases terbaru. */
    fun versionUrls(): List<String> {
        val base = BuildConfig.CDN_BASE_URL.trimEnd('/')
        val urls = mutableListOf("$base/${AppConfig.VERSION_FILE}")
        releaseBaseUrl()?.let { urls += "$it/${AppConfig.VERSION_FILE}" }
        return urls.distinct()
    }

    /**
     * Mengubah URL jsDelivr `https://cdn.jsdelivr.net/gh/OWNER/REPO@main/release`
     * menjadi `https://github.com/OWNER/REPO/releases/latest/download`.
     * Bila URL bukan format gh, kembalikan null.
     */
    fun releaseBaseUrl(): String? {
        val base = BuildConfig.CDN_BASE_URL.trimEnd('/')
        val gh = "cdn.jsdelivr.net/gh/"
        if (!base.contains(gh)) return null
        val tail = base.substringAfter(gh).substringBefore('@')
        val parts = tail.split('/')
        if (parts.size < 2) return null
        val (owner, repo) = parts[0] to parts[1]
        return "https://github.com/$owner/$repo/releases/latest/download"
    }

    /** Mengambil baris versi pertama dari sumber yang dapat dijangkau. Null bila gagal. */
    fun fetchRemoteVersion(): String? {
        for (url in versionUrls()) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    instanceFollowRedirects = true
                    useCaches = false
                    setRequestProperty("User-Agent", "EriyXPanda/${BuildConfig.VERSION_NAME}")
                }
                if (conn.responseCode !in 200..299) continue
                val value = conn.inputStream.bufferedReader().use { reader ->
                    reader.readLine()?.trim().orEmpty()
                }
                if (value.isNotBlank()) return value
            } catch (_: Exception) {
                continue
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
        return null
    }

    /** True bila payload lokal belum ada atau nomor versi server berbeda dari yang tersimpan. */
    fun needsUpdate(ctx: Context, remoteVersion: String?): Boolean {
        val pak = File(ctx.filesDir, "paks/${AppConfig.PAK_NAME}")
        if (!pak.exists() || pak.length() == 0L) return true
        val remote = remoteVersion?.trim().orEmpty()
        if (remote.isEmpty()) return false
        return localVersion(ctx).isEmpty() || localVersion(ctx) != remote
    }

    /** Ringkasan status untuk ditampilkan di log panel. */
    fun describe(ctx: Context, remoteVersion: String?): String {
        val local = localVersion(ctx).ifBlank { "belum pernah" }
        val remote = remoteVersion?.ifBlank { null } ?: "tidak terbaca"
        val pak = File(ctx.filesDir, "paks/${AppConfig.PAK_NAME}")
        val size = if (pak.exists()) "%,d B".format(pak.length()) else "belum ada"
        return "Versi payload — server: $remote | perangkat: $local | PAK: $size"
    }
}
