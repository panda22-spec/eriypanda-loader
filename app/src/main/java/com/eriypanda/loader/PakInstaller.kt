package com.eriypanda.loader

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import com.eriypanda.loader.update.UpdateChecker
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.zip.ZipInputStream

/**
 * Unduh rilis (AppProjects.zip), ekstrak PAK, salin ke folder game lewat Shizuku,
 * dan tulis EriyXPanda_settings.txt. Semua kerja berat dijalankan di executor;
 * pesan UI dikirim balik lewat Handler main.
 */
object PakInstaller {

    const val PAK_NAME = "core_patch_4.7.0.21747.pak"
    const val SETTINGS_NAME = "EriyXPanda_settings.txt"
    const val CFG_NAME = "EriyXPanda.cfg"
    private const val ZIP_NAME = "AppProjects.zip"

    interface Listener {
        fun onStatus(message: String, progress: Int)
    }

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private fun candidates(): List<String> {
        val base = BuildConfig.CDN_BASE_URL.trimEnd('/')
        val list = mutableListOf(
            "$base/$ZIP_NAME",
            "$base/$PAK_NAME"
        )
        // Fallback GitHub Releases terbaru, diturunkan dari URL CDN jsDelivr.
        UpdateChecker.releaseBaseUrl()?.let { release ->
            list += "$release/$ZIP_NAME"
            list += "$release/$PAK_NAME"
        }
        return list.distinct()
    }

    private fun downloadDir(context: Context) = File(context.filesDir, "download").apply { mkdirs() }
    private fun pakDir(context: Context) = File(context.filesDir, "paks").apply { mkdirs() }
    fun localPakFile(context: Context) = File(pakDir(context), PAK_NAME)
    fun localSettingsFile(context: Context) = File(context.filesDir, SETTINGS_NAME)
    fun localCfgFile(context: Context) = File(context.filesDir, CFG_NAME)

    fun download(context: Context, listener: Listener, remoteVersion: String? = null) {
        executor.execute {
            val dest = File(downloadDir(context), ZIP_NAME)
            val sources = candidates()
            var ok = false
            for ((index, url) in sources.withIndex()) {
                post(listener, "Mencoba sumber ${index + 1}/${sources.size}: $url", 0)
                if (downloadOne(url, dest, listener)) {
                    ok = true
                    break
                }
            }
            if (!ok) {
                post(listener, "Gagal mengunduh. Periksa koneksi internet dan isi CDN_BASE_URL dengan repo GitHub kamu.", 0)
                return@execute
            }
            post(listener, "Unduh selesai (${dest.length()} bytes). Ekstrak PAK...", 90)
            when (val result = extractPak(context, dest)) {
                null -> post(listener, "PAK tidak ditemukan di dalam $ZIP_NAME.", 0)
                else -> {
                    downloadRemoteConfig(context, listener)
                    if (!remoteVersion.isNullOrBlank()) {
                        UpdateChecker.saveVersion(context, remoteVersion)
                    }
                    post(listener, "PAK siap: ${result.name} (${result.length()} bytes). Tekan MULAI / Pasang PAK.", 100)
                }
            }
        }
    }

    /**
     * Unduh optional EriyXPanda_settings.txt / EriyXPanda.cfg dari CDN.
     * File inilah yang menentukan fitur aktif di sisi Lua; kalau tidak ada,
     * loader memakai template bawaan.
     */
    private fun downloadRemoteConfig(context: Context, listener: Listener) {
        val base = BuildConfig.CDN_BASE_URL.trimEnd('/')
        val targets = listOf(
            "$base/$SETTINGS_NAME" to localSettingsFile(context),
            "$base/$CFG_NAME" to localCfgFile(context)
        )
        targets.forEach { (url, dest) ->
            val ok = downloadOne(url, dest, listener)
            if (ok) post(listener, "Konfigurasi terunduh: ${dest.name}", 95)
        }
    }

    private fun downloadOne(url: String, dest: File, listener: Listener): Boolean {
        return runCatching {
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.requestMethod = "GET"
            connection.connect()
            if (connection.responseCode !in 200..299) {
                connection.disconnect()
                return false
            }
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: -1L
            connection.inputStream.use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(8192)
                    var readTotal = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        readTotal += read
                        if (total > 0) {
                            val progress = (readTotal * 100 / total).toInt().coerceIn(0, 99)
                            post(listener, "Mengunduh... $progress% (${readTotal / 1024} KB)", progress)
                        } else {
                            post(listener, "Mengunduh... ${readTotal / 1024} KB", 0)
                        }
                    }
                }
            }
            connection.disconnect()
            dest.length() > 0
        }.getOrElse { false }
    }

    /** Ekstrak .pak dari zip; metadata juga diekstrak untuk referensi versi. */
    private fun extractPak(context: Context, zipFile: File): File? {
        ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
            var entry = zip.nextEntry
            var found: File? = null
            while (entry != null) {
                val name = entry.name.substringAfterLast('/')
                when {
                    entry.isDirectory -> Unit
                    name.endsWith(".pak") -> {
                        val target = File(pakDir(context), name)
                        FileOutputStream(target).use { output -> zip.copyTo(output) }
                        found = target
                    }
                    name.endsWith(".json") || name.endsWith(".txt") -> {
                        val metaDir = File(context.filesDir, "metadata").apply { mkdirs() }
                        val target = File(metaDir, name)
                        FileOutputStream(target).use { output -> zip.copyTo(output) }
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
            return found
        }
    }

    data class InstallReport(
        val pakInstalled: Boolean,
        val pakTarget: String,
        val localSize: Long,
        val remoteSize: Long?,
        val settingsWritten: List<String>,
        val message: String
    )

    fun install(
        context: Context,
        packageName: String,
        settingsText: String,
        cfgText: String,
        listener: Listener
    ) {
        executor.execute {
            val localPak = localPakFile(context)
            if (!localPak.exists() || localPak.length() == 0L) {
                post(listener, "PAK lokal belum ada. Tekan Unduh PAK terlebih dahulu.", 0)
                return@execute
            }

            val targetDir = GamePackages.pakDirectory(packageName)
            post(listener, "Menyalin PAK ke $targetDir", 20)
            val copyResult = Shell.copyFile(localPak, targetDir, PAK_NAME)
            val remoteSize = Shell.sizeOf("$targetDir/$PAK_NAME")
            val pakInstalled = copyResult.ok && remoteSize == localPak.length()

            val written = mutableListOf<String>()
            // Salinan lokal di folder loader (selalu ada).
            runCatching {
                localSettingsFile(context).writeText(settingsText, Charsets.UTF_8)
                written += localSettingsFile(context).absolutePath
                localCfgFile(context).writeText(cfgText, Charsets.UTF_8)
                written += localCfgFile(context).absolutePath
            }
            // Lokasi yang dibaca Lua; Shizuku lebih dulu, fallback publik.
            for (path in GamePackages.settingLocations(packageName)) {
                val r = Shell.writeText(path, settingsText)
                if (r.ok) written += path
            }
            for (path in GamePackages.cfgLocations(packageName)) {
                val r = Shell.writeText(path, cfgText)
                if (r.ok) written += "cfg:$path"
            }

            val message = buildString {
                appendLine(if (pakInstalled) "PAK terpasang: $remoteSize bytes (cocok dengan sumber)."
                else "PAK belum tersalin (${copyResult.err.ifBlank { copyResult.out }}). Aktifkan Shizuku + izin, lalu ulangi Pasang PAK.")
                appendLine("Settings tertulis di ${written.size} lokasi.")
            }
            post(listener, message.trim(), if (pakInstalled) 100 else 0)
        }
    }

    fun openGame(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun post(listener: Listener, message: String, progress: Int) {
        main.post { listener.onStatus(message, progress) }
    }
}
