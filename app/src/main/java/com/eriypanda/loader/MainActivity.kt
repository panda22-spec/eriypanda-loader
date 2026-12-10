package com.eriypanda.loader

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.eriypanda.loader.auth.KeyGate
import com.eriypanda.loader.auth.LoginActivity
import com.eriypanda.loader.patch.PatchManager
import com.eriypanda.loader.update.UpdateChecker
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView
    private lateinit var logView: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var regionList: LinearLayout
    private lateinit var espToggle: Button
    private lateinit var btnFix: Button
    private lateinit var btnEspRemove: Button
    private lateinit var tvAppVersion: TextView
    private lateinit var tvGameVersion: TextView
    private var selectedPkg: String? = null
    private val rowViews = mutableMapOf<String, View>()
    private val failureViews = mutableMapOf<String, TextView>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { _, _ -> refreshStatus() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!KeyGate.sessionValid(this)) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        requestNotificationPermission()

        statusView = findViewById(R.id.tvStatus)
        logView = findViewById(R.id.tvLog)
        progressBar = findViewById(R.id.progressBar)
        regionList = findViewById(R.id.regionList)
        espToggle = findViewById(R.id.btnEspToggle)
        btnFix = findViewById(R.id.btnFix)
        btnEspRemove = findViewById(R.id.btnEspRemove)
        tvAppVersion = findViewById(R.id.tvAppVersion)
        tvGameVersion = findViewById(R.id.tvGameVersion)

        tvAppVersion.text = "App Version: ${BuildConfig.VERSION_NAME}"
        tvGameVersion.text = "Games Version Available: ${BuildConfig.GAME_VERSION}"

        buildRegionRows()
        setupEspToggle()

        findViewById<Button>(R.id.btnRefresh).setOnClickListener { refreshStatus() }
        findViewById<Button>(R.id.btnRequestPermission).setOnClickListener {
            ShizukuStatus.requestPermission()
            Toast.makeText(this, "Cek dialog izin Shizuku.", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnDownload).setOnClickListener { downloadPatch() }
        findViewById<Button>(R.id.btnInstall).setOnClickListener { installSelected(openAfter = false) }
        findViewById<Button>(R.id.btnOverlay).setOnClickListener { openOverlay() }
        findViewById<Button>(R.id.btnOpenGame).setOnClickListener {
            val pkg = selectedPkg ?: run {
                Toast.makeText(this, "Pilih region game.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            openGame(pkg)
        }
        btnFix.setOnClickListener { fixSelected() }
        btnEspRemove.setOnClickListener { resetEsp() }

        ShizukuStatus.addListener(permissionListener)
        refreshStatus()
        checkPayloadVersion()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        refreshRowStates()
    }

    override fun onDestroy() {
        ShizukuStatus.removeListener(permissionListener)
        super.onDestroy()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 12)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun setupEspToggle() {
        val prefs = getSharedPreferences("eriy_ui", MODE_PRIVATE)
        fun render() {
            val on = prefs.getBoolean("espMasterOn", false)
            espToggle.text = if (on) "ESP ON" else "ESP OFF"
            espToggle.setTextColor(Color.WHITE)
        }
        render()
        espToggle.setOnClickListener {
            val now = !prefs.getBoolean("espMasterOn", false)
            prefs.edit().putBoolean("espMasterOn", now).apply()
            render()
            Toast.makeText(this, if (now) "Induk ESP aktif: buka MENU untuk toggle fitur." else "Induk ESP nonaktif.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun buildRegionRows() {
        regionList.removeAllViews()
        GamePackages.regions.forEach { region ->
            val outer = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dp(7), 0, dp(7)) }
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = getDrawable(R.drawable.bg_region_card)
                setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val icon = ImageView(this).apply {
                setImageResource(region.iconRes)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
                    setMargins(0, 0, dp(10), 0)
                }
            }

            val dot = TextView(this).apply {
                text = ""
                setBackgroundResource(R.drawable.bg_btn_purple)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                    setMargins(0, 0, dp(10), 0)
                }
            }

            val titles = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val title = TextView(this).apply {
                text = region.display
                setTextColor(Color.WHITE)
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            titles.addView(title)

            val tag = TextView(this).apply {
                text = region.badge
                setTextColor(Color.WHITE)
                textSize = 11f
                setBackgroundResource(R.drawable.bg_tag_black)
                setPadding(dp(8), dp(3), dp(8), dp(3))
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.marginStart = dp(8)
                lp.marginEnd = dp(8)
                layoutParams = lp
            }

            val start = Button(this).apply {
                text = "MULAI"
                setTextColor(Color.WHITE)
                setBackgroundResource(R.drawable.bg_btn_purple)
                textSize = 13f
                setAllCaps(false)
                layoutParams = LinearLayout.LayoutParams(dp(104), dp(38))
                setOnClickListener { onRegionStart(region) }
            }

            row.addView(icon)
            row.addView(dot)
            row.addView(titles)
            row.addView(tag)
            row.addView(start)
            outer.addView(row)

            val failure = TextView(this).apply {
                text = "✕ Patch Failed!"
                setTextColor(Color.parseColor("#EF4444"))
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_failed_overlay)
                visibility = View.GONE
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER
                )
            }
            outer.addView(failure)

            row.tag = region.pkg
            rowViews[region.pkg] = row
            failureViews[region.pkg] = failure
            regionList.addView(outer)
        }
        refreshRowStates()
        selectedPkg = GamePackages.regions.firstOrNull { GamePackages.isInstalled(this, it.pkg) }?.pkg
            ?: GamePackages.regions.first().pkg
    }

    private fun refreshRowStates() {
        GamePackages.regions.forEach { region ->
            val failure = failureViews[region.pkg] ?: return@forEach
            val installed = GamePackages.isInstalled(this, region.pkg)
            val pakReady = PakInstaller.localPakFile(this).exists()
            failure.visibility = if (installed && pakReady) View.GONE else View.VISIBLE
        }
    }

    private fun onRegionStart(region: GameRegion) {
        selectedPkg = region.pkg
        ActivePackage.packageName = region.pkg
        refreshRowStates()
        if (!GamePackages.isInstalled(this, region.pkg)) {
            Toast.makeText(this, "${region.badge} belum terpasang di HP ini.", Toast.LENGTH_LONG).show()
            return
        }
        if (!PakInstaller.localPakFile(this).exists()) {
            Toast.makeText(this, "Payload belum ada. Tekan DOWNLOAD dulu.", Toast.LENGTH_LONG).show()
            downloadPatch()
            return
        }
        installSelected(openAfter = true)
    }

    private fun refreshStatus() {
        val state = ShizukuStatus.refresh()
        statusView.text = if (state.granted) "Successful" else (if (state.alive) "Waiting Permission" else "Offline")
        statusView.setTextColor(
            if (state.granted) Color.parseColor("#16A34A")
            else if (state.alive) Color.parseColor("#D97706")
            else Color.parseColor("#DC2626")
        )
        log(state.summary)
    }

    /** Cek version.txt dari GitHub; tampilkan ringkasan versi server vs perangkat. */
    private fun checkPayloadVersion() {
        Thread {
            val remote = UpdateChecker.fetchRemoteVersion()
            mainHandler.post { log(UpdateChecker.describe(this, remote)) }
        }.start()
    }

    private fun downloadPatch() {
        log("Mengecek versi payload di GitHub...")
        Thread {
            val remote = UpdateChecker.fetchRemoteVersion()
            val need = UpdateChecker.needsUpdate(this, remote)
            mainHandler.post {
                log(UpdateChecker.describe(this, remote))
                if (!need) {
                    log("Payload lokal sudah versi terbaru. Tekan PASANG / MULAI untuk memasang.")
                    return@post
                }
                log("Mengunduh payload versi ${remote ?: "terbaru"}...")
                PakInstaller.download(this, object : PakInstaller.Listener {
                    override fun onStatus(message: String, progress: Int) {
                        progressBar.progress = progress
                        log(message)
                        if (progress == 100) refreshRowStates()
                    }
                }, remote)
            }
        }.start()
    }

    private fun installSelected(openAfter: Boolean) {
        val pkg = selectedPkg ?: run {
            Toast.makeText(this, "Pilih region game.", Toast.LENGTH_SHORT).show()
            return
        }
        ActivePackage.packageName = pkg
        if (!Shell.shizukuGranted()) {
            Toast.makeText(this, "Shizuku belum diizinkan. Izin diminta agar PAK bisa disalin ke folder game.", Toast.LENGTH_LONG).show()
            ShizukuStatus.requestPermission()
        }
        log("Patch PAK ke ${GamePackages.displayName(pkg)}...")
        PatchManager.applyPatchAndLaunch(this, pkg, openAfter, object : PatchManager.Listener {
            override fun onStatus(message: String, progress: Int) {
                progressBar.progress = progress
                log(message)
                if (openAfter && progress == 100) {
                    maybeStartOverlay()
                }
            }
        })
    }

    private fun fixSelected() {
        val pkg = selectedPkg ?: run {
            Toast.makeText(this, "Pilih region game.", Toast.LENGTH_SHORT).show()
            return
        }
        ActivePackage.packageName = pkg
        log("Memperbaiki pemasangan PAK dan konfigurasi...")
        PatchManager.fixInstall(this, pkg, object : PatchManager.Listener {
            override fun onStatus(message: String, progress: Int) {
                progressBar.progress = progress
                log(message)
            }
        })
    }

    /** ESP REMOVE: kembalikan seluruh kunci prefiks Esp* ke false dan tulis ulang settings. */
    private fun resetEsp() {
        SettingsBridge.bools.filter { it.key.startsWith("Esp") }
            .forEach { SettingsBridge.setOn(this, it, false) }
        val txt = SettingsBridge.renderTxt(this)
        runCatching {
            PakInstaller.localSettingsFile(this).writeText(txt, Charsets.UTF_8)
        }
        val pkg = selectedPkg
        if (pkg != null && Shell.shizukuGranted()) {
            GamePackages.settingLocations(pkg).forEach { Shell.writeText(it, txt) }
        }
        log("ESP REMOVE: semua kunci Esp* dikembalikan ke false.")
        Toast.makeText(this, "ESP direset ke nonaktif.", Toast.LENGTH_SHORT).show()
    }

    private fun openGame(pkg: String) {
        val ok = PakInstaller.openGame(this, pkg)
        Toast.makeText(this, if (ok) "Membuka ${GamePackages.displayName(pkg)}..." else "Tidak ada peluncur untuk $pkg", Toast.LENGTH_SHORT).show()
    }

    private fun overlayPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun maybeStartOverlay() {
        if (!overlayPermissionGranted()) return
        startForegroundService(Intent(this, OverlayPanelService::class.java))
    }

    private fun openOverlay() {
        if (!overlayPermissionGranted()) {
            Toast.makeText(this, "Beri izin overlay terlebih dahulu.", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
            return
        }
        startForegroundService(Intent(this, OverlayPanelService::class.java))
        Toast.makeText(this, "Panel melayang aktif. Ketuk ikon bulat untuk membuka menu.", Toast.LENGTH_SHORT).show()
    }

    private fun log(message: String) {
        logView.append("\n" + message.trim())
    }
}
