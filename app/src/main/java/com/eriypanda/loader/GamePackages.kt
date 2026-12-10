package com.eriypanda.loader

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Color
import com.eriypanda.loader.R

data class GameRegion(
    val pkg: String,
    val badge: String,
    val display: String,
    val color: Int,
    val iconRes: Int
)

object GamePackages {
    const val PUBG_GLOBAL = "com.tencent.ig"
    const val PUBG_VNG = "com.vng.pubgmobile"
    const val PUBG_KR = "com.pubg.krmobile"
    const val PUBG_RU = "com.rekoo.pubgm"
    const val PUBG_IN = "com.pubg.imobile"

    val regions = listOf(
        GameRegion(PUBG_IN, "India", "PUBG MOBILE", Color.parseColor("#E4572E"), R.drawable.circlebgmi),
        GameRegion(PUBG_GLOBAL, "Global", "PUBG MOBILE", Color.parseColor("#2F80ED"), R.drawable.circlegl),
        GameRegion(PUBG_KR, "Korea", "PUBG MOBILE", Color.parseColor("#9B51E0"), R.drawable.circlekr),
        GameRegion(PUBG_VNG, "Vietnam", "PUBG MOBILE", Color.parseColor("#27AE60"), R.drawable.circlevn),
        GameRegion(PUBG_RU, "Taiwan", "PUBG MOBILE", Color.parseColor("#F2994A"), R.drawable.circletw)
    )

    val knownPackages = regions.map { it.pkg to it.display }

    /** Root folder Android/data/<pkg> pada penyimpanan bersama. */
    fun dataRoot(packageName: String): String =
        "/storage/emulated/0/Android/data/$packageName"

    /** Folder Saved/Paks tempat PATCH PAK PUBG dibaca game. */
    fun pakDirectory(packageName: String): String =
        dataRoot(packageName) +
            "/files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra/Saved/Paks"

    /** Lokasi EriyXPanda_settings.txt yang dibaca bridge Lua, urut prioritas. */
    fun settingLocations(packageName: String): List<String> = listOf(
        dataRoot(packageName) + "/files/EriyXPanda_settings.txt",
        pakDirectory(packageName) + "/EriyXPanda_settings.txt",
        "/storage/emulated/0/EriyXPanda_settings.txt",
        "/sdcard/EriyXPanda_settings.txt"
    )

    // Lokasi EriyXPanda.cfg (c.* dan t.*) yang dibaca Core.LoadSettings().
    fun cfgLocations(packageName: String): List<String> = listOf(
        dataRoot(packageName) + "/files/EriyXPanda.cfg",
        pakDirectory(packageName) + "/EriyXPanda.cfg",
        "/storage/emulated/0/EriyXPanda.cfg"
    )

    fun installedPackages(context: Context): Set<String> {
        val pm = context.packageManager
        return pm.getInstalledApplications(0)
            .map(ApplicationInfo::packageName)
            .toSet()
    }

    fun isInstalled(context: Context, pkg: String): Boolean =
        installedPackages(context).contains(pkg)

    fun regionOf(packageName: String): GameRegion? =
        regions.firstOrNull { it.pkg == packageName }

    fun displayName(packageName: String): String =
        regionOf(packageName)?.let { "${it.display} (${it.badge})" } ?: packageName
}
