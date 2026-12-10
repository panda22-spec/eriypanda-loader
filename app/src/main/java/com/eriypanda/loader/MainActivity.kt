package com.eriypanda.loader

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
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
import com.eriypanda.loader.patch.PatchManager
import com.eriypanda.loader.update.UpdateChecker
import rikka.shizuku.Shizuku

/**
 * Layar utama. Hanya terbuka bila KeyGate.sessionValid() true (kunci valid dari server).
 * Alur MULAI pada region:
 *  1. Cek game terpasang.
 *  2. Bila payload (PAK) belum ada -> unduh otomatis.
 *  3. Pasang PAK + konfigurasi lewat Shizuku, buka game, nyalakan panel melayang + watcher.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView
    private lateinit var logView: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var regionList: LinearLayout
    private lateinit var espToggle: Button

    private var selectedPkg: String? = null
    private val rowViews = mutableMapOf<String, View>()
    private val failureViews = mutableMapOf<String, TextView>()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ ->
        mainHandler.post { refreshStatus() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!KeyGate.sessionValid(this)) {
            startActivity(Intent(this, com.eriypanda.loader.auth.LoginActivity::class.java))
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

        findViewById<TextView>(R.id.tvAppVersion).text = "App Version: 1.3.1"
        findViewById<TextView>(R.id.tvGameVersion).text = "Games Version Available: v4.7.0.21747"

        buildRegionRows()
        setupEspToggle()

        statusView.setOnClickListener {
            val state = ShizukuStatus.refresh()
            if (state.alive) {
                ShizukuStatus.requestPermission()
                Toast.makeText(this, "Cek dialog izin Shizuku.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Shizuku belum aktif. Buka aplikasi Shizuku lalu nyalakan dulu.", Toast.LENGTH_LONG).show()
            }
        }

        ShizukuStatus.addListener(permissionListener)
        refreshStatus()
        checkPayloadVersion()
    }

    private fun buildRegionRows() {
        regionList.removeAllViews()
        GamePackages.regions.forEach { region ->
            val row = FrameLayout(this)
            val inner = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = getDrawable(R.drawable.bg_region_card)
                setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT)
            }

            val icon = ImageView(this).apply {
                setImageResource(region.iconRes)
                scaleType = ImageView.ScaleType.CENTER_CROP
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply { marginEnd = dp(10) }
            }

            val dot = TextView(this).apply {
                setBackgroundResource(R.drawable.bg_btn_purple)
                layoutParams = LinearLayout.LayoutParams(dp(12), dp(12)).apply { marginEnd = dp(10) }
            }

            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val nameTv = TextView(this).apply {
                text = region.display
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val badgeTv = TextView(this).apply {
                text = region.badge
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setBackgroundResource(R.drawable.bg_tag_black)
                setPadding(dp(8), dp(3), dp(8), dp(3))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    marginStart = dp(8); marginEnd = dp(8)
                }
            }
            texts.addView(nameTv)
            texts.addView(badgeTv)

            val startBtn = Button(this).apply {
                text = "MULAI"
                setTextColor(Color.WHITE)
                setBackgroundResource(R.drawable.bg_btn_purple)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(dp(104), dp(38))
                setOnClickListener { onRegionStart(region) }
            }

            inner.addView(icon)
            inner.addView(dot)
            inner.addView(texts)
            inner.addView(badgeTv)
            inner.addView(startBtn)

            val failure = TextView(this).apply {
                text = "✕ Patch Failed!"
                setTextColor(Color.parseColor("#EF4444"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.bg_failed_overlay)
                visibility = View.GONE
                layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER)
            }

            row.addView(inner)
            row.addView(failure)
            row.tag = region.pkg
            rowViews[region.pkg] = inner
            failureViews[region.pkg] = failure
            regionList.addView(row)
        }
        refreshRowStates()
        selectedPkg = GamePackages.regions.firstOrNull { GamePackages.isInstalled(this, it.pkg) }?.pkg
            ?: GamePackages.regions.firstOrNull()?.pkg
    }

    private fun onRegionStart(region: GameRegion) {
        selectedPkg = region.pkg
        ActivePackage.packageName = region.pkg
        refreshRowStates()

        if (!GamePackages.isInstalled(this, region.pkg)) {
            Toast.makeText(this, "${region.badge} belum terpasang di HP ini.", Toast.LENGTH_LONG).show()
            return
        }
        if (PakInstaller.localPakFile(this).exists()) {
            installSelected(openAfter = true)
        } else {
            Toast.makeText(this, "Payload belum ada. Mengunduh kebutuhan otomatis...", Toast.LENGTH_LONG).show()
            autoDownloadAndLaunch()
        }
    }

    private fun autoDownloadAndLaunch() {
        log("Mengecek versi payload di server...")
        Thread {
            val remote = UpdateChecker.fetchRemoteVersion()
            mainHandler.post { log(UpdateChecker.describe(this, remote ?: "")) }
            PakInstaller.download(this, object : PakInstaller.Listener {
                override fun onStatus(message: String, progress: Int) {
                    mainHandler.post {
                        progressBar.progress = progress
                        log(message)
                        if (progress == 100) {
                            refreshRowStates()
                            installSelected(openAfter = true)
                        }
                    }
                }
            }, remote ?: "")
        }.start()
    }

    private fun installSelected(openAfter: Boolean) {
        val pkg = selectedPkg
        if (pkg == null) {
            Toast.makeText(this, "Pilih region game.", Toast.LENGTH_SHORT).show()
            return
        }
        ActivePackage.packageName = pkg

        if (!Shell.shizukuGranted()) {
            Toast.makeText(this, "Shizuku belum diizinkan. Izinkan dulu agar PAK bisa disalin ke folder game.", Toast.LENGTH_LONG).show()
            ShizukuStatus.requestPermission()
        }
        log("Patch PAK ke ${GamePackages.displayName(pkg)}...")
        PatchManager.applyPatchAndLaunch(this, pkg, openAfter, object : PatchManager.Listener {
            override fun onStatus(message: String, progress: Int) {
                mainHandler.post {
                    progressBar.progress = progress
                    log(message)
                    if (openAfter && progress == 100) maybeStartOverlay()
                }
            }
        })
    }

    private fun refreshRowStates() {
        GamePackages.regions.forEach { region ->
            val ready = GamePackages.isInstalled(this, region.pkg) &&
                    PakInstaller.localPakFile(this).exists()
            failureViews[region.pkg]?.visibility = if (ready) View.GONE else View.VISIBLE
        }
    }

    private fun refreshStatus() {
        val state = ShizukuStatus.refresh()
        val text = when {
            !state.granted && !state.alive -> "Offline"
            !state.granted -> "Waiting Permission"
            else -> "Berhasil"
        }
        val color = when {
            !state.granted && !state.alive -> "#DC2626"
            !state.granted -> "#D97706"
            else -> "#16A34A"
        }
        statusView.text = text
        statusView.setTextColor(Color.parseColor(color))
        log(state.summary)
    }

    private fun setupEspToggle() {
        val prefs = getSharedPreferences("eriy_ui", MODE_PRIVATE)
        renderEsp(prefs)
        espToggle.setOnClickListener {
            val next = !prefs.getBoolean("espMasterOn", false)
            prefs.edit().putBoolean("espMasterOn", next).apply()
            renderEsp(prefs)
            Toast.makeText(
                this,
                if (next) "Induk ESP aktif: buka panel melayang untuk toggle fitur." else "Induk ESP nonaktif.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun renderEsp(prefs: SharedPreferences) {
        espToggle.text = if (prefs.getBoolean("espMasterOn", false)) "ESP ON" else "ESP OFF"
        espToggle.setTextColor(Color.WHITE)
    }

    private fun maybeStartOverlay() {
        if (Settings.canDrawOverlays(this)) {
            startForegroundService(Intent(this, OverlayPanelService::class.java))
        } else {
            Toast.makeText(this, "Beri izin panel melayang (overlay) terlebih dahulu.", Toast.LENGTH_LONG).show()
            startActivity(Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION"))
        }
    }

    private fun checkPayloadVersion() {
        Thread {
            val remote = UpdateChecker.fetchRemoteVersion()
            mainHandler.post { log(UpdateChecker.describe(this, remote ?: "")) }
        }.start()
    }

    private fun requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 12)
        }
    }

    private fun log(message: String) {
        logView.append("\n" + message.trim())
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        refreshStatus()
        refreshRowStates()
    }

    override fun onDestroy() {
        ShizukuStatus.removeListener(permissionListener)
        super.onDestroy()
    }
}
