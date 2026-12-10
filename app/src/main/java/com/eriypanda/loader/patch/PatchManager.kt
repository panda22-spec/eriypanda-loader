package com.eriypanda.loader.patch

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.eriypanda.loader.ActivePackage
import com.eriypanda.loader.GamePackages
import com.eriypanda.loader.PakInstaller
import com.eriypanda.loader.SettingsBridge
import com.eriypanda.loader.Shell
import com.eriypanda.loader.watch.GameWatcherService
import java.util.concurrent.Executors

/**
 * Padanan alur `applyPatchAndLaunch` dan `onFixClicked` pada loader referensi:
 * hapus PAK lama -> salin PAK baru lewat Shizuku -> tulis konfigurasi ->
 * verifikasi ukuran -> buka game -> nyalakan pengawas panel.
 */
object PatchManager {

    interface Listener {
        fun onStatus(message: String, progress: Int)
    }

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun deleteOldPaks(pkg: String, listener: Listener) {
        executor.execute {
            val dir = GamePackages.pakDirectory(pkg)
            val old = Shell.listFiles(dir)
                .filter { it.endsWith(".pak") && it != PakInstaller.PAK_NAME }
            if (old.isEmpty()) {
                post(listener, "Tidak ada PAK lama di $dir.", 10)
                return@execute
            }
            old.forEach { Shell.removeFile("$dir/$it") }
            post(listener, "Dibersihkan ${old.size} PAK lama.", 20)
        }
    }

    fun applyPatchAndLaunch(context: Context, pkg: String, openAfter: Boolean, listener: Listener) {
        ActivePackage.packageName = pkg
        executor.execute {
            val localPak = PakInstaller.localPakFile(context)
            if (!localPak.exists() || localPak.length() == 0L) {
                post(listener, "Payload PAK belum ada. Tekan DOWNLOAD terlebih dahulu.", 0)
                return@execute
            }

            val dir = GamePackages.pakDirectory(pkg)
            post(listener, "Membersihkan PAK lama...", 15)
            Shell.listFiles(dir)
                .filter { it.endsWith(".pak") && it != PakInstaller.PAK_NAME }
                .forEach { Shell.removeFile("$dir/$it") }

            post(listener, "Menyalin PAK ke ${GamePackages.displayName(pkg)}...", 35)
            val copy = Shell.copyFile(localPak, dir, PakInstaller.PAK_NAME)
            Shell.chmod("${dir}/${PakInstaller.PAK_NAME}", "644")
            val remoteSize = Shell.sizeOf("${dir}/${PakInstaller.PAK_NAME}")
            val installed = copy.ok && remoteSize == localPak.length()

            val txt = SettingsBridge.renderTxt(context)
            val cfg = SettingsBridge.renderCfg(context)
            runCatching {
                PakInstaller.localSettingsFile(context).writeText(txt, Charsets.UTF_8)
                PakInstaller.localCfgFile(context).writeText(cfg, Charsets.UTF_8)
            }

            val written = mutableListOf<String>()
            GamePackages.settingLocations(pkg).forEach { path ->
                val r = Shell.writeText(path, txt)
                if (r.ok) written += path
            }
            GamePackages.cfgLocations(pkg).forEach { path ->
                val r = Shell.writeText(path, cfg)
                if (r.ok) written += "cfg:$path"
            }

            if (installed) {
                post(listener, "PAK terpasang: $remoteSize bytes (cocok). ${written.size} lokasi konfigurasi tertulis.", 85)
                if (openAfter) {
                    post(listener, "Membuka game dan pengawas panel...", 95)
                    PakInstaller.openGame(context, pkg)
                    GameWatcherService.start(context)
                }
                post(listener, "Patch siap untuk ${GamePackages.displayName(pkg)}.", 100)
            } else {
                post(
                    listener,
                    "PAK belum tersalin (${copy.err.ifBlank { copy.out }}). Pastikan Shizuku diizinkan lalu tekan FIX.",
                    0
                )
            }
        }
    }

    fun fixInstall(context: Context, pkg: String, listener: Listener) {
        executor.execute {
            val localPak = PakInstaller.localPakFile(context)
            if (!localPak.exists()) {
                post(listener, "Payload belum diunduh. Tekan DOWNLOAD dulu.", 0)
                return@execute
            }
            val dir = GamePackages.pakDirectory(pkg)
            post(listener, "Memperbaiki folder dan izin...", 30)
            Shell.mkdir(dir)
            val copy = Shell.copyFile(localPak, dir, PakInstaller.PAK_NAME)
            Shell.chmod("${dir}/${PakInstaller.PAK_NAME}", "644")

            val txt = SettingsBridge.renderTxt(context)
            val cfg = SettingsBridge.renderCfg(context)
            GamePackages.settingLocations(pkg).forEach { Shell.writeText(it, txt) }
            GamePackages.cfgLocations(pkg).forEach { Shell.writeText(it, cfg) }

            val size = Shell.sizeOf("${dir}/${PakInstaller.PAK_NAME}")
            if (copy.ok && size == localPak.length()) {
                post(listener, "FIX selesai: PAK $size bytes, konfigurasi ditulis ulang.", 100)
            } else {
                post(listener, "FIX belum sempurna: ${copy.err.ifBlank { copy.out }}", 0)
            }
        }
    }

    private fun post(listener: Listener, message: String, progress: Int) {
        main.post { listener.onStatus(message, progress) }
    }
}
