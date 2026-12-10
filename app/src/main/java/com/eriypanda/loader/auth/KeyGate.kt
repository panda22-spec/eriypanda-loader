package com.eriypanda.loader.auth

import android.content.Context

/**
 * Penyimpan sesi kunci hasil verifikasi Panda Admin.
 *
 * - Sumber kebenaran: `KeyApi.verify()` ke eriypanda.my.id.
 * - Validasi lokal hanya memeriksa format dasar; tidak lagi memaksa checksum CRC32
 *   karena kunci buatan panel admin memakai format sendiri.
 * - Mode offline hanya untuk pengujian tanpa jaringan dan tidak dipakai produksi sewa.
 */
object KeyGate {

    private const val PREF = "eriy_key_prefs"
    private const val FIELD_KEY = "license_key"
    private const val FIELD_NAME = "customer_name"
    private const val FIELD_EXPIRY = "expiry_millis"
    private const val FIELD_DEVICE = "device_hash"
    private const val FIELD_DEVICE_LOCKED = "device_locked"
    private const val FIELD_LAST_OK = "last_ok"
    private const val FIELD_OFFLINE = "offline_mode"

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun getKey(ctx: Context): String? =
        prefs(ctx).getString(FIELD_KEY, null)?.takeIf { it.isNotBlank() }

    fun customerName(ctx: Context): String? =
        prefs(ctx).getString(FIELD_NAME, null)?.takeIf { it.isNotBlank() }

    fun expiryMillis(ctx: Context): Long =
        prefs(ctx).getLong(FIELD_EXPIRY, 0L)

    fun savedOffline(ctx: Context): Boolean =
        prefs(ctx).getBoolean(FIELD_OFFLINE, false)

    /** Sesi boleh dipakai bila mode pengujian lokal aktif atau verifikasi terakhir valid dan belum kedaluwarsa. */
    fun sessionValid(ctx: Context): Boolean {
        if (savedOffline(ctx)) return true
        if (getKey(ctx).isNullOrBlank()) return false
        if (!prefs(ctx).getBoolean(FIELD_LAST_OK, false)) return false
        val expiry = expiryMillis(ctx)
        if (expiry in 1..System.currentTimeMillis()) return false
        return true
    }

    fun saveResult(ctx: Context, key: String, result: KeyApi.Result) {
        prefs(ctx).edit()
            .putString(FIELD_KEY, key.trim())
            .putString(FIELD_NAME, result.name)
            .putLong(FIELD_EXPIRY, result.expiryMillis)
            .putString(FIELD_DEVICE, KeyApi.deviceHash(ctx))
            .putBoolean(FIELD_DEVICE_LOCKED, result.deviceLocked)
            .putBoolean(FIELD_LAST_OK, true)
            .putBoolean(FIELD_OFFLINE, false)
            .apply()
    }

    fun enterOffline(ctx: Context) {
        prefs(ctx).edit().putBoolean(FIELD_OFFLINE, true).apply()
    }

    fun clear(ctx: Context) {
        prefs(ctx).edit().clear().apply()
    }

    data class Validation(val ok: Boolean, val message: String)

    /** Cek format dasar sebelum request ke server; bukan otoritas akhir. */
    fun validateLocal(raw: String): Validation {
        val key = raw.trim()
        if (key.isEmpty()) return Validation(false, "Kunci belum diisi.")
        if (key.length < 6) return Validation(false, "Kunci terlalu pendek.")
        if (!key.matches(Regex("^[A-Za-z0-9\\-_ ]+$"))) {
            return Validation(false, "Kunci hanya boleh huruf, angka, hubung, dan garis bawah.")
        }
        return Validation(true, "Format diterima, memeriksa server...")
    }
}
