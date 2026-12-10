package com.eriypanda.loader.config

/**
 * Konstanta payload dan branding tunggal. Nama berkas harus sama dengan yang
 * dibundel di AppProjects.zip dan dibaca Lua di sisi game.
 */
object AppConfig {
    const val APP_NAME = "EriyXPanda"
    const val PREMIUM_LABEL = "1.2 Premium"
    const val GAME_VERSION = "4.7.0.21747"

    const val PAYLOAD_ZIP = "AppProjects.zip"
    const val PAK_NAME = "core_patch_4.7.0.21747.pak"
    const val SETTINGS_NAME = "EriyXPanda_settings.txt"
    const val CFG_NAME = "EriyXPanda.cfg"
    const val LUA_NAME = "BRPlayerCharacterBase.lua"
    const val VERSION_FILE = "version.txt"
    
    /** Endpoint verifikasi kunci panel admin. */
    const val VERIFY_URL = "https://eriypanda.github.io.io/verify.php"

    /** Interval pengawas paket game milik layar floating. */
    const val WATCH_INTERVAL_MS = 1500L
}
