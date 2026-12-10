package com.eriypanda.loader

import android.os.ParcelFileDescriptor
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.File

/**
 * Eksekusi perintah non-root.
 * Utama: IShizukuService.newProcess (uid shell) sehingga bisa menulis ke Android/data/<pkg>.
 * Fallback: Runtime.exec (hanya efektif untuk folder publik).
 */
object Shell {

    data class Result(val code: Int, val out: String, val err: String) {
        val ok: Boolean get() = code == 0
    }

    private fun service(): IShizukuService? = runCatching {
        val binder = Shizuku.getBinder() ?: return@runCatching null
        IShizukuService.Stub.asInterface(binder)
    }.getOrNull()

    fun shizukuAlive(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun shizukuGranted(): Boolean = try {
        Shizuku.checkSelfPermission() == 0
    } catch (_: Throwable) {
        false
    }

    private fun readPfd(pfd: ParcelFileDescriptor?): String {
        if (pfd == null) return ""
        return runCatching {
            ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }
        }.getOrDefault("")
    }

    private fun execViaShizuku(command: String): Result? {
        val svc = service() ?: return null
        return runCatching {
            val remote = svc.newProcess(arrayOf("sh", "-c", command), null, null)
            val out = readPfd(remote.inputStream)
            val err = readPfd(remote.errorStream)
            val code = remote.waitFor()
            runCatching { remote.destroy() }
            Result(code, out.trim(), err.trim())
        }.getOrNull()
    }

    private fun execViaRuntime(command: String): Result = runCatching {
        val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
        val out = process.inputStream.bufferedReader().readText()
        val err = process.errorStream.bufferedReader().readText()
        Result(process.waitFor(), out.trim(), err.trim())
    }.getOrElse { Result(-1, "", it.message ?: "shell error") }

    fun exec(command: String, preferShizuku: Boolean = true): Result {
        if (preferShizuku && shizukuAlive() && shizukuGranted()) {
            execViaShizuku(command)?.let { return it }
        }
        return execViaRuntime(command)
    }

    fun mkdir(path: String): Result = exec("mkdir -p '$path'")

    fun copyFile(source: File, targetDir: String, fileName: String): Result {
        mkdir(targetDir)
        return exec(
            "cp -f '${source.absolutePath}' '$targetDir/$fileName' && " +
                "chmod 644 '$targetDir/$fileName' && " +
                "ls -l '$targetDir/$fileName'"
        )
    }

    fun writeText(path: String, content: String): Result {
        val parent = File(path).parent ?: "."
        mkdir(parent)
        val b64 = android.util.Base64.encodeToString(
            content.toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
        return exec("echo '$b64' | base64 -d > '$path' && wc -c '$path'")
    }

    fun sizeOf(path: String): Long? {
        val result = exec("wc -c < '$path' 2>/dev/null || true")
        return result.out.lineSequence().firstOrNull()?.trim()?.toLongOrNull()
    }

    /** Daftar nama berkas pada folder; kosong bila folder belum ada. */
    fun listFiles(dir: String): List<String> {
        val result = exec("ls -1 '$dir' 2>/dev/null || true")
        return result.out.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    fun removeFile(path: String): Result = exec("rm -f '$path'")

    fun chmod(path: String, mode: String = "644"): Result =
        exec("chmod $mode '$path' 2>/dev/null || true")
}
