package com.eriypanda.loader.config

/** Konstansta global loader. */
object AppConfig {
    const val APP_NAME = "EriyXPanda"
    const val PAK_NAME = "core_patch_4.7.0.21747.pak"
    const val PAYLOAD_ZIP = "AppProjects.zip"
    const val SETTINGS_NAME = "EriyXPanda_settings.txt"
    const val CFG_NAME = "EriyXPanda.cfg"
    const val LUA_NAME = "BRPlayerCharacterBase.lua"
    const val GAME_VERSION = "4.7.0.21747"
    const val APP_VERSION_NAME = "1.3.1"
    const val PREMIUM_LABEL = "1.3.1 Premium"

    const val VERSION_FILE = "version.txt"
    const val CDN_BASE_URL = "https://cdn.jsdelivr.net/gh/ojeng22/eriypanda-loader@main/releases"
    
    /** Interval pengecekan status game dalam milidetik */
    const val WATCH_INTERVAL_MS = 5000L

    /** Endpoint verifikasi kunci milik admin. */
    const val VERIFY_URL = "https://eriypanda.my.id/verify.php"

    /** Grup Telegram pembelian kunci (tombol GET KEY). */
    const val TELEGRAM_GROUP = "https://t.me/brankas_game"
}
