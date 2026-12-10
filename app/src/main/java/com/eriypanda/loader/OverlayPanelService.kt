package com.eriypanda.loader

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.io.File

/**
 * Panel melayang bergaya menu in-game:
 * ikon bulat (logo) -> panel ber-tab (ESP / ESP VIP / AIMBOT / MEMORY / MOD SKIN)
 * -> toggle chip + slider, lalu menulis EriyXPanda_settings.txt dan EriyXPanda.cfg.
 */
class OverlayPanelService : Service() {

    private var wm: WindowManager? = null
    private var launcher: ImageView? = null
    private var panel: LinearLayout? = null

    private var launcherParams: WindowManager.LayoutParams? = null
    private var panelParams: WindowManager.LayoutParams? = null

    private val tabButtons = mutableMapOf<String, Button>()
    private val tabViews = mutableMapOf<String, ScrollView>()

    companion object {
        private const val CHANNEL_ID = "eriy_overlay_channel"
        private const val NOTIFICATION_ID = 7101
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        buildLauncher()
        buildPanel()
    }

    /** Tidak sticky: saat loader ditutup dari recent apps, ikon melayang ikut hilang. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Panel Loader EriyXPanda",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Menjaga panel melayang tetap berjalan" }
            manager.createNotificationChannel(channel)
        }
        val notification: Notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("EriyXPanda Loader")
            .setContentText("Panel melayang aktif")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun baseFlags(): Int =
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

    private fun buildLauncher() {
        val icon = ImageView(this).apply {
            setBackgroundResource(R.drawable.bg_launcher_circle)
            setImageResource(R.drawable.logo_panda)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = "Buka menu EriyXPanda"
        }
        val params = WindowManager.LayoutParams(
            dp(58), dp(58), overlayType(), baseFlags(), PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(170)
        }
        launcherParams = params
        icon.setOnTouchListener(touchDrag(params) { togglePanel() })
        wm?.addView(icon, params)
        launcher = icon
    }

    private fun buildPanel() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_panel)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            visibility = View.GONE
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundResource(R.drawable.bg_red)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        val title = TextView(this).apply {
            text = "EriyXPanda VIP CHEAT"
            setTextColor(Color.WHITE)
            textSize = 15f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val minimize = TextView(this).apply {
            text = "—"
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(dp(30), dp(30))
            lp.marginEnd = dp(6)
            layoutParams = lp
            setOnClickListener { panel?.visibility = View.GONE }
            contentDescription = "Ciutkan panel"
        }
        val close = ImageView(this).apply {
            setImageResource(R.drawable.close_rainbow)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setPadding(dp(2), dp(2), dp(2), dp(2))
            contentDescription = "Tutup menu"
            val lp = LinearLayout.LayoutParams(dp(24), dp(24))
            lp.marginStart = dp(8)
            layoutParams = lp
            setOnClickListener { panel?.visibility = View.GONE }
        }
        header.addView(title)
        header.addView(minimize)
        header.addView(close)
        root.addView(header)

        // Tabs (horizontal scroll agar 5 tab tidak terpotong)
        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(6), 0, dp(6))
        }
        val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        SettingsBridge.tabs.forEach { tab ->
            val btn = Button(this).apply {
                text = tab
                setTextColor(Color.WHITE)
                textSize = 12f
                setAllCaps(true)
                setBackgroundResource(R.drawable.bg_tab_off)
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(34)
                ).apply { setMargins(dp(3), 0, dp(3), 0) }
                layoutParams = lp
                setOnClickListener { switchTab(tab) }
            }
            tabButtons[tab] = btn
            tabRow.addView(btn)
        }
        tabScroll.addView(tabRow)
        root.addView(tabScroll)

        // Content: satu ScrollView per tab
        SettingsBridge.tabs.forEach { tab ->
            val scroll = ScrollView(this)
            val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            buildContentFor(tab, column)
            scroll.addView(column)
            scroll.visibility = View.GONE
            tabViews[tab] = scroll
            root.addView(scroll)
        }

        val params = WindowManager.LayoutParams(
            dp(330), dp(500), overlayType(), baseFlags(), PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(28)
            y = dp(96)
        }
        panelParams = params
        root.setOnTouchListener(touchDrag(params) { })
        wm?.addView(root, params)
        panel = root
        switchTab(SettingsBridge.TAB_ESP)
    }

    private fun switchTab(tab: String) {
        tabViews.forEach { (key, view) -> view.visibility = if (key == tab) View.VISIBLE else View.GONE }
        tabButtons.forEach { (key, btn) ->
            btn.setBackgroundResource(if (key == tab) R.drawable.bg_tab_on else R.drawable.bg_tab_off)
        }
    }

    private fun sectionTitle(parent: LinearLayout, text: String) {
        val t = TextView(this).apply {
            this.text = text.uppercase()
            setTextColor(Color.parseColor("#FF6B6B"))
            textSize = 13f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(8)
            lp.bottomMargin = dp(4)
            layoutParams = lp
        }
        parent.addView(t)
    }

    private fun chipGrid(parent: LinearLayout, items: List<SettingsBridge.BoolF>) {
        if (items.isEmpty()) return
        val grid = GridLayout(this).apply {
            columnCount = 3
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        items.forEach { feature ->
            val btn = Button(this).apply {
                val on = SettingsBridge.isOn(context, feature)
                text = (if (on) "✔ " else "") + feature.label
                setTextColor(if (on) Color.parseColor("#22C55E") else Color.WHITE)
                setBackgroundResource(if (on) R.drawable.bg_chip_black else R.drawable.bg_chip_red)
                textSize = 9.5f
                setAllCaps(false)
                maxLines = 2
                val lp = GridLayout.LayoutParams().apply {
                    width = 0
                    height = dp(48)
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                }
                layoutParams = lp
                setOnClickListener {
                    val now = !SettingsBridge.isOn(context, feature)
                    SettingsBridge.setOn(context, feature, now)
                    text = (if (now) "✔ " else "") + feature.label
                    setTextColor(if (now) Color.parseColor("#22C55E") else Color.WHITE)
                    setBackgroundResource(if (now) R.drawable.bg_chip_black else R.drawable.bg_chip_red)
                    saveFiles(false)
                }
            }
            grid.addView(btn)
        }
        parent.addView(grid)
    }

    private fun sliderRow(parent: LinearLayout, feature: SettingsBridge.NumF) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_slider_row)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(3)
            lp.bottomMargin = dp(3)
            lp.leftMargin = dp(3)
            lp.rightMargin = dp(3)
            layoutParams = lp
        }
        val label = TextView(this).apply {
            text = feature.label
            setTextColor(Color.WHITE)
            textSize = 11f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val value = TextView(this).apply {
            text = SettingsBridge.number(context, feature).toString()
            setTextColor(Color.WHITE)
            textSize = 11f
            layoutParams = LinearLayout.LayoutParams(dp(34), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val seek = SeekBar(this).apply {
            max = feature.max - feature.min
            progress = SettingsBridge.number(context, feature) - feature.min
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = feature.min + p
                    value.text = v.toString()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    val v = feature.min + (sb?.progress ?: 0)
                    SettingsBridge.setNumber(context, feature, v)
                    saveFiles(false)
                }
            })
        }
        row.addView(label)
        row.addView(value)
        row.addView(seek)
        parent.addView(row)
    }

    private fun buildContentFor(tab: String, parent: LinearLayout) {
        when (tab) {
            SettingsBridge.TAB_ESP -> {
                sectionTitle(parent, "ESP Basic")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && (
                        it.key.startsWith("EspPlayer") ||
                            it.key in listOf("EspAntenna")
                        )
                })
                sectionTitle(parent, "ESP Vehicle")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && (it.key == "EspVehicle" || it.key.startsWith("EspVeh_"))
                })
                sectionTitle(parent, "ESP Items")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key in listOf("EspItemBom", "EspActiveBom")
                })
            }

            SettingsBridge.TAB_ESP_VIP -> {
                sectionTitle(parent, "VIP Options")
                chipGrid(parent, SettingsBridge.bools.filter { it.tab == tab })
                sectionTitle(parent, "ESP Outline")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key == "EspOutline"
                })
                sectionTitle(parent, "Values")
                SettingsBridge.nums.filter { it.tab == tab }.forEach { sliderRow(parent, it) }
            }

            SettingsBridge.TAB_AIM -> {
                sectionTitle(parent, "Aimbot Master")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key == "AimTouchEnable"
                })
                sectionTitle(parent, "Hip Fire")
                val hip = SettingsBridge.bools.filter { it.tab == tab && it.key.startsWith("AimTouchHip") }
                chipGrid(parent, hip)
                sectionTitle(parent, "Shotgun")
                val sg = SettingsBridge.bools.filter { it.tab == tab && it.key.startsWith("AimTouchSG") }
                chipGrid(parent, sg)
                sectionTitle(parent, "Scope")
                val scope = SettingsBridge.bools.filter {
                    it.tab == tab && it.key.startsWith("AimTouchScope") && it.key != "AimTouchScopeSniper"
                }
                chipGrid(parent, scope)
                sectionTitle(parent, "Sniper")
                val sniper = SettingsBridge.bools.filter { it.tab == tab && it.key.startsWith("AimTouchSniper") }
                chipGrid(parent, sniper)
                sectionTitle(parent, "Mortar")
                chipGrid(parent, SettingsBridge.bools.filter { it.tab == tab && it.key == "AimMortar" })
                val shown = (hip + sg + scope + sniper).map { it.key }.toSet() + "AimTouchEnable"
                sectionTitle(parent, "Others")
                chipGrid(parent, SettingsBridge.bools.filter { it.tab == tab && it.key !in shown })
                sectionTitle(parent, "Sliders")
                SettingsBridge.nums.filter { it.tab == tab && it.key.startsWith("AimTouchHip") }.forEach { sliderRow(parent, it) }
                SettingsBridge.nums.filter { it.tab == tab && it.key.startsWith("AimTouchScope") }.forEach { sliderRow(parent, it) }
                SettingsBridge.nums.filter {
                    it.tab == tab && it.key in listOf("AimTarget", "AimRecoilCompensation")
                }.forEach { sliderRow(parent, it) }
            }

            SettingsBridge.TAB_MEMORY -> {
                sectionTitle(parent, "World")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key in listOf(
                        "WallXuyenTuong", "WallVehicle", "WallClimb",
                        "BlackSky", "RemoveFog", "RemoveGrass", "RemoveTrees"
                    )
                })
                sectionTitle(parent, "Body Color")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && (it.key == "WhiteBody" || it.key.startsWith("ColorBody"))
                })
                sectionTitle(parent, "Misc")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key in listOf(
                        "FakeHWID", "UnlockFPS", "LessShake",
                        "CustomHRecoil", "CustomVRecoil", "GodMode", "Crosshair"
                    )
                })
                sectionTitle(parent, "Ipad / Bugman")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key in listOf("IpadView", "BugManEnable")
                })
                sectionTitle(parent, "Fast Car")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key == "FastCar"
                })
                sectionTitle(parent, "Weapon Glow")
                chipGrid(parent, SettingsBridge.bools.filter {
                    it.tab == tab && it.key == "WeaponGlow"
                })
                SettingsBridge.nums.filter { it.tab == tab }.forEach { sliderRow(parent, it) }
            }

            SettingsBridge.TAB_SKIN -> {
                sectionTitle(parent, "Mod Skin")
                chipGrid(parent, SettingsBridge.bools.filter { it.tab == tab })
            }
        }
    }

    private fun togglePanel() {
        val current = panel?.visibility ?: View.GONE
        panel?.visibility = if (current == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun touchDrag(
        params: WindowManager.LayoutParams,
        onClick: () -> Unit
    ): View.OnTouchListener {
        var downX = 0
        var downY = 0
        var startX = 0
        var startY = 0
        var moved = false
        return View.OnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX.toInt()
                    downY = event.rawY.toInt()
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX.toInt() - downX
                    val dy = event.rawY.toInt() - downY
                    if (Math.abs(dx) + Math.abs(dy) > dp(6)) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    wm?.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onClick()
                    true
                }
                else -> false
            }
        }
    }

    private fun saveFiles(showToast: Boolean) {
        val txt = SettingsBridge.renderTxt(this)
        val cfg = SettingsBridge.renderCfg(this)
        runCatching {
            File(filesDir, PakInstaller.SETTINGS_NAME).writeText(txt, Charsets.UTF_8)
            File(filesDir, PakInstaller.CFG_NAME).writeText(cfg, Charsets.UTF_8)
            PakInstaller.localSettingsFile(this).writeText(txt, Charsets.UTF_8)
            PakInstaller.localCfgFile(this).writeText(cfg, Charsets.UTF_8)
        }
        val pkg = ActivePackage.packageName
        if (pkg != null && Shell.shizukuGranted()) {
            GamePackages.settingLocations(pkg).forEach { Shell.writeText(it, txt) }
            GamePackages.cfgLocations(pkg).forEach { Shell.writeText(it, cfg) }
        }
        if (showToast) Toast.makeText(this, "Pengaturan tersimpan.", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        listOfNotNull(launcher, panel).forEach { view ->
            runCatching { wm?.removeView(view) }
        }
        launcher = null
        panel = null
        super.onDestroy()
    }
}
