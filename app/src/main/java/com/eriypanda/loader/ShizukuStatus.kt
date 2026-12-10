package com.eriypanda.loader

import rikka.shizuku.Shizuku

object ShizukuStatus {
    const val REQUEST_PERMISSION_CODE = 1001

    data class State(
        val alive: Boolean,
        val granted: Boolean,
        val summary: String
    )

    fun refresh(): State {
        return when {
            !Shell.shizukuAlive() -> State(
                alive = false,
                granted = false,
                summary = "Shizuku tidak aktif. Buka aplikasi Shizuku, nyalakan lewat Wireless debugging/ADB, lalu tekan Refresh."
            )
            !Shell.shizukuGranted() -> State(
                alive = true,
                granted = false,
                summary = "Shizuku aktif. Tekan Minta Izin, lalu setujui dialog di Shizuku."
            )
            else -> State(
                alive = true,
                granted = true,
                summary = "Shizuku aktif dan izin diberikan. PAK dapat disalin ke folder game."
            )
        }
    }

    fun requestPermission() {
        runCatching { Shizuku.requestPermission(REQUEST_PERMISSION_CODE) }
    }

    fun addListener(listener: Shizuku.OnRequestPermissionResultListener) {
        runCatching { Shizuku.addRequestPermissionResultListener(listener) }
    }

    fun removeListener(listener: Shizuku.OnRequestPermissionResultListener) {
        runCatching { Shizuku.removeRequestPermissionResultListener(listener) }
    }
}
