package com.eriypanda.loader.auth

import android.content.Context

/**
 * Penyimpanan hasil verifikasi kunci.
 * TIDAK ADA mode lokal/offline: layar utama hanya terbuka bila kunci valid dari server.
 */
object KeyGate {
    data class Validation(val ok: Boolean, val message: String)

    private const val PREF = "eriy_key_prefs"
    private const val FIELD_KEY = "license_key"
    private const val FIELD_NAME = "customer_name"
    private const val FIELD_EXPIRY = "expiry_millis"
    private const val FIELD_DEVICE = "device_hash"
    private const val FIELD_LOCKED = "device_locked"
    private const val FIELD_LAST_OK = "last_ok"

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    /** Cek format dasar sebelum dikirim ke server (validasi panjang & karakter). */
    fun validateLocal(raw: String): Validation {
        val k = raw.trim()
        if (k.isEmpty()) return Validation(false, "Kunci belum diisi.")
        if (k.length < 6) return Validation(false, "Kunci terlalu pendek.")
        if (!Regex("^[A-Za-z0-9\\-_ ]+$").matches(k))
            return Validation(false, "Kunci hanya boleh huruf, angka, tanda hubung, dan garis bawah.")
        return Validation(true, "Format diterima, memeriksa server...")
    }

    fun getKey(ctx: Context): String? =
        prefs(ctx).getString(FIELD_KEY, null)?.takeIf { it.isNotBlank() }

    fun customerName(ctx: Context): String? =
        prefs(ctx).getString(FIELD_NAME, null)?.takeIf { it.isNotBlank() }

    fun expiryMillis(ctx: Context): Long = prefs(ctx).getLong(FIELD_EXPIRY, 0L)

    fun deviceHash(ctx: Context): String? =
        prefs(ctx).getString(FIELD_DEVICE, null)?.takeIf { it.isNotBlank() }

    fun deviceLocked(ctx: Context): Boolean = prefs(ctx).getBoolean(FIELD_LOCKED, false)

    fun saveResult(ctx: Context, key: String, result: KeyApi.Result) {
        prefs(ctx).edit()
            .putString(FIELD_KEY, key.trim())
            .putString(FIELD_NAME, result.name)
            .putLong(FIELD_EXPIRY, result.expiryMillis)
            .putString(FIELD_DEVICE, KeyApi.deviceHash(ctx))
            .putBoolean(FIELD_LOCKED, result.deviceLocked)
            .putBoolean(FIELD_LAST_OK, true)
            .apply()
    }

    /**
     * True bila masih boleh masuk ke layar utama:
     *  - kunci tersimpan
     *  - verifikasi terakhir berhasil
     *  - masa berlaku belum lewat (expiry 0 = tanpa batas dari sisi client, tetap divalidasi ulang saat server bisa dijangkau)
     */
    fun sessionValid(ctx: Context): Boolean {
        if (getKey(ctx).isNullOrBlank()) return false
        if (!prefs(ctx).getBoolean(FIELD_LAST_OK, false)) return false
        val exp = expiryMillis(ctx)
        if (exp in 1..System.currentTimeMillis()) return false
        return true
    }

    fun clear(ctx: Context) = prefs(ctx).edit().clear().apply()
}
