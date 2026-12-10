package com.eriypanda.loader

import android.content.Context
import java.io.File

/**
 * Katalog fitur panel loader -> EriyXPanda_settings.txt + EriyXPanda.cfg.
 *
 * Scope:
 *  - N : NTHUY2004Config (dibaca dari EriyXPanda_settings.txt oleh bridge Lua)
 *  - C : MWConfig        (EriyXPanda_settings.txt dan bagian c.* pada EriyXPanda.cfg)
 *  - T : MWState.CustomTextData (bagian t.* pada EriyXPanda.cfg, nilai numerik aimbot)
 */
object SettingsBridge {

    enum class Scope { N, C, T }

    data class BoolF(
        val key: String,
        val label: String,
        val tab: String,
        val scope: Scope = Scope.N,
        val def: Boolean = false
    )

    data class NumF(
        val key: String,
        val label: String,
        val tab: String,
        val min: Int,
        val max: Int,
        val def: Int,
        val scope: Scope
    )

    const val TAB_ESP = "ESP"
    const val TAB_ESP_VIP = "ESP VIP"
    const val TAB_AIM = "AIMBOT"
    const val TAB_MEMORY = "MEMORY"
    const val TAB_SKIN = "MOD SKIN"

    val tabs = listOf(TAB_ESP, TAB_ESP_VIP, TAB_AIM, TAB_MEMORY, TAB_SKIN)

    val bools = listOf(
        // ESP
        BoolF("EspPlayerName", "Show Player Name", TAB_ESP, Scope.C, true),
        BoolF("EspPlayerHP", "Show Vertical HP Bar", TAB_ESP, Scope.C, true),
        BoolF("EspPlayerDistance", "Show Distance", TAB_ESP, Scope.C, false),
        BoolF("EspPlayerBox", "ESP Box", TAB_ESP, Scope.C, false),
        BoolF("EspPlayerSkeleton", "Skeleton ESP", TAB_ESP, Scope.C, false),
        BoolF("EspPlayerWeapon", "Show Enemy Weapon", TAB_ESP, Scope.C, false),
        BoolF("EspPlayerCount", "Show Enemies Count", TAB_ESP, Scope.C, true),
        BoolF("EspPlayerTeamID", "Team Color Box", TAB_ESP, Scope.C, false),
        BoolF("EspPlayerLine", "Line ESP", TAB_ESP, Scope.C, false),
        BoolF("EspAntenna", "Antenna ESP", TAB_ESP, Scope.N, false),
        BoolF("EspVehicle", "Vehicle ESP", TAB_ESP, Scope.N, false),
        BoolF("EspVeh_Dacia", "Show Dacia", TAB_ESP, Scope.N, true),
        BoolF("EspVeh_UAZ", "Show UAZ", TAB_ESP, Scope.N, true),
        BoolF("EspVeh_Buggy", "Show Buggy", TAB_ESP, Scope.N, true),
        BoolF("EspVeh_Coupe", "Show Coupe", TAB_ESP, Scope.N, true),
        BoolF("EspVeh_Mirado", "Show Mirado", TAB_ESP, Scope.N, true),
        BoolF("EspVeh_Motor", "Show Motorcycles", TAB_ESP, Scope.N, true),
        BoolF("EspVeh_Other", "Show Others", TAB_ESP, Scope.N, true),
        BoolF("EspItemBom", "Item ESP", TAB_ESP, Scope.N, false),
        BoolF("EspActiveBom", "Active Item ESP", TAB_ESP, Scope.N, false),

        // ESP VIP
        BoolF("EspVip", "ESP VIP (Red Box)", TAB_ESP_VIP, Scope.N, false),
        BoolF("EspVipPro", "ESP VIP Pro", TAB_ESP_VIP, Scope.N, false),
        BoolF("EspWidget", "Widget ESP", TAB_ESP_VIP, Scope.N, false),
        BoolF("EspCanvas", "Canvas ESP", TAB_ESP_VIP, Scope.N, false),
        BoolF("EspRadar", "Radar ESP", TAB_ESP_VIP, Scope.N, false),
        BoolF("EspOutline", "Outline / Chams", TAB_ESP_VIP, Scope.N, false),
        BoolF("Esp3ShowName", "VIP Player Name", TAB_ESP_VIP, Scope.N, true),
        BoolF("Esp3ShowHP", "VIP Health Bar", TAB_ESP_VIP, Scope.N, true),
        BoolF("WorldVehicle", "World Vehicle", TAB_ESP_VIP, Scope.C, false),
        BoolF("WorldWallVision", "Wall Vision", TAB_ESP_VIP, Scope.C, false),
        BoolF("WorldGrenade", "Grenade ESP", TAB_ESP_VIP, Scope.C, false),
        BoolF("SmallCrosshair", "Small Crosshair", TAB_ESP_VIP, Scope.C, false),

        // AIMBOT
        BoolF("AimTouchEnable", "Aimbot Master", TAB_AIM, Scope.N, false),
        BoolF("AimTouchHipfire", "Hipfire Aimbot", TAB_AIM, Scope.N, false),
        BoolF("AimTouchHipIgKnock", "Hip Ignore Knocked", TAB_AIM, Scope.N, true),
        BoolF("AimTouchHipIgBot", "Hip Ignore Bots", TAB_AIM, Scope.N, false),
        BoolF("AimTouchHipVisCheck", "Hip Visibility Check", TAB_AIM, Scope.N, true),
        BoolF("AimTouchSG", "Shotgun Aimbot", TAB_AIM, Scope.N, false),
        BoolF("AimTouchSGAutoFire", "Shotgun Auto Fire", TAB_AIM, Scope.N, false),
        BoolF("AimTouchSGIgKnock", "SG Ignore Knocked", TAB_AIM, Scope.N, false),
        BoolF("AimTouchSGIgBot", "SG Ignore Bots", TAB_AIM, Scope.N, false),
        BoolF("AimTouchSGVisCheck", "SG Visibility Check", TAB_AIM, Scope.N, false),
        BoolF("AimTouchScopeAll", "Scope Aimbot", TAB_AIM, Scope.N, false),
        BoolF("AimTouchScopeIgKnock", "Scope Ignore Knocked", TAB_AIM, Scope.N, true),
        BoolF("AimTouchScopeIgBot", "Scope Ignore Bots", TAB_AIM, Scope.N, false),
        BoolF("AimTouchScopeVisCheck", "Scope Visibility Check", TAB_AIM, Scope.N, true),
        BoolF("AimTouchScopeSniper", "Sniper Aimbot", TAB_AIM, Scope.N, false),
        BoolF("AimTouchSniperIgKnock", "Sniper Ignore Knocked", TAB_AIM, Scope.N, false),
        BoolF("AimTouchSniperIgBot", "Sniper Ignore Bots", TAB_AIM, Scope.N, false),
        BoolF("AimTouchSniperVisCheck", "Sniper Visibility Check", TAB_AIM, Scope.N, false),
        BoolF("AimMortar", "Mortar Aimbot", TAB_AIM, Scope.N, false),
        BoolF("AimTouchShowFOV", "Show FOV Circle", TAB_AIM, Scope.C, true),

        // MEMORY
        BoolF("FakeHWID", "Fake HWID (Anti-Ban)", TAB_MEMORY, Scope.N, false),
        BoolF("UnlockFPS", "Unlock 165 FPS", TAB_MEMORY, Scope.N, false),
        BoolF("WallXuyenTuong", "Wallhack V1", TAB_MEMORY, Scope.N, false),
        BoolF("WallVehicle", "Vehicle Wallhack", TAB_MEMORY, Scope.N, false),
        BoolF("WallClimb", "Wall Climb", TAB_MEMORY, Scope.N, false),
        BoolF("WhiteBody", "White Body", TAB_MEMORY, Scope.N, false),
        BoolF("BlackSky", "Black Sky", TAB_MEMORY, Scope.N, false),
        BoolF("RemoveFog", "Remove Fog", TAB_MEMORY, Scope.N, false),
        BoolF("RemoveGrass", "Remove Grass", TAB_MEMORY, Scope.N, false),
        BoolF("RemoveTrees", "Remove Trees", TAB_MEMORY, Scope.N, false),
        BoolF("ColorBodyV2", "Chams V2", TAB_MEMORY, Scope.N, false),
        BoolF("ColorBodyNew", "New Engine Chams", TAB_MEMORY, Scope.N, false),
        BoolF("ColorBodyV3", "Wall V2 + Chams V3", TAB_MEMORY, Scope.N, false),
        BoolF("IpadView", "Ipad View", TAB_MEMORY, Scope.N, false),
        BoolF("BugManEnable", "Screen Stretch", TAB_MEMORY, Scope.N, false),
        BoolF("FastCar", "Fast Car", TAB_MEMORY, Scope.N, false),
        BoolF("WeaponGlow", "Weapon Glow (HDR)", TAB_MEMORY, Scope.N, false),
        BoolF("LessShake", "Less Shake", TAB_MEMORY, Scope.N, false),
        BoolF("CustomHRecoil", "Horizontal No Recoil", TAB_MEMORY, Scope.N, false),
        BoolF("CustomVRecoil", "Vertical No Recoil", TAB_MEMORY, Scope.N, false),
        BoolF("GodMode", "God Mode Flag", TAB_MEMORY, Scope.N, false),
        BoolF("Crosshair", "Custom Crosshair", TAB_MEMORY, Scope.N, false),

        // MOD SKIN
        BoolF("ModSkin", "VIP Mod Skin System", TAB_SKIN, Scope.N, true),
        BoolF("UseScriptSkins", "Use Script Skins", TAB_SKIN, Scope.N, true),
        BoolF("SkinDeadBox", "Deadbox Skin", TAB_SKIN, Scope.N, false),
        BoolF("SkinAttachment", "Weapon Attachment Skin", TAB_SKIN, Scope.N, false),
        BoolF("KillMessage", "VIP Kill Messenger", TAB_SKIN, Scope.N, false),
        BoolF("KillCountUI", "Kill Counter UI", TAB_SKIN, Scope.N, false),
        BoolF("ModEmote", "Unlock VIP Emotes", TAB_SKIN, Scope.N, false),
        BoolF("ModPet", "Mod Pet", TAB_SKIN, Scope.N, false),
        BoolF("SkinEnabled", "Master Skin Engine", TAB_SKIN, Scope.C, false),
        BoolF("SkinWeapons", "Weapon Skins", TAB_SKIN, Scope.C, false),
        BoolF("SkinOutfits", "Outfit Skins", TAB_SKIN, Scope.C, false),
        BoolF("SkinVehicles", "Vehicle Skins", TAB_SKIN, Scope.C, false),
        BoolF("SkinAirborne", "Airborne Skins", TAB_SKIN, Scope.C, false),
        BoolF("SkinPets", "Pet Skins", TAB_SKIN, Scope.C, false),
        BoolF("SkinEmotes", "Emote Skins", TAB_SKIN, Scope.C, false),
        BoolF("SkinEffects", "Effect Skins", TAB_SKIN, Scope.C, false),
        BoolF("SkinMatchLoop", "Skin Match Loop", TAB_SKIN, Scope.N, true),
        BoolF("SkinMatchWatcher", "Skin Match Watcher", TAB_SKIN, Scope.N, true),
        BoolF("SkinMatchOutfit", "Match Outfit", TAB_SKIN, Scope.N, true),
        BoolF("SkinMatchWeapon", "Match Weapon", TAB_SKIN, Scope.N, true),
        BoolF("SkinMatchVehicle", "Match Vehicle", TAB_SKIN, Scope.N, true)
    )

    val nums = listOf(
        NumF("EspMaxDistance", "ESP Max Distance", TAB_ESP_VIP, 10, 800, 300, Scope.C),
        NumF("ESPTextSize", "ESP Text Size", TAB_ESP_VIP, 70, 140, 100, Scope.C),
        NumF("OutlineThickness", "Outline Thickness", TAB_ESP_VIP, 1, 20, 10, Scope.N),
        NumF("AimTarget", "Aim Target Bone", TAB_AIM, 1, 4, 2, Scope.T),
        NumF("AimRecoilCompensation", "Recoil Compensation", TAB_AIM, 0, 100, 60, Scope.T),
        NumF("AimTouchHipPrio", "Hip Priority (1-4)", TAB_AIM, 1, 4, 1, Scope.T),
        NumF("AimTouchHipBone", "Hip Bone (1-4)", TAB_AIM, 1, 4, 1, Scope.T),
        NumF("AimTouchHipCond", "Hip Trigger (1-2)", TAB_AIM, 1, 2, 1, Scope.T),
        NumF("AimTouchHipSpeed", "Hip Smoothness", TAB_AIM, 1, 100, 80, Scope.T),
        NumF("AimTouchHipFOV", "Hip FOV Radius", TAB_AIM, 1, 100, 48, Scope.T),
        NumF("AimTouchHipDist", "Hip Distance", TAB_AIM, 1, 500, 300, Scope.T),
        NumF("AimTouchScopePrio", "Scope Priority (1-4)", TAB_AIM, 1, 4, 1, Scope.T),
        NumF("AimTouchScopeBone", "Scope Bone (1-4)", TAB_AIM, 1, 4, 1, Scope.T),
        NumF("AimTouchScopeCond", "Scope Trigger (1-2)", TAB_AIM, 1, 2, 1, Scope.T),
        NumF("AimTouchScopeSpeed", "Scope Smoothness", TAB_AIM, 1, 100, 80, Scope.T),
        NumF("AimTouchScopeFOV", "Scope FOV Radius", TAB_AIM, 1, 100, 100, Scope.T),
        NumF("AimTouchScopeDist", "Scope Distance", TAB_AIM, 1, 500, 300, Scope.T),
        NumF("IpadViewFOV", "FOV Value (Ipad)", TAB_MEMORY, 30, 150, 120, Scope.T)
    )

    private const val PREFS = "eriy_state"

    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isOn(ctx: Context, f: BoolF): Boolean =
        prefs(ctx).getBoolean(f.key, f.def)

    fun setOn(ctx: Context, f: BoolF, value: Boolean) =
        prefs(ctx).edit().putBoolean(f.key, value).apply()

    fun number(ctx: Context, f: NumF): Int =
        prefs(ctx).getInt(f.key, f.def)

    fun setNumber(ctx: Context, f: NumF, value: Int) =
        prefs(ctx).edit().putInt(f.key, value).apply()

    fun boolByKey(key: String): BoolF? = bools.firstOrNull { it.key == key }
    fun numByKey(key: String): NumF? = nums.firstOrNull { it.key == key }

    /**
     * Template aset: prioritas file yang diunduh dari server GitHub/CDN
     * (filesDir/EriyXPanda_settings.txt), fallback ke bundel assets.
     */
    fun loadTemplate(ctx: Context): List<String> {
        val lines = mutableListOf<String>()
        val remote = File(ctx.filesDir, PakInstaller.SETTINGS_NAME)
        if (remote.exists() && remote.length() > 0) {
            runCatching {
                remote.bufferedReader().use { reader ->
                    reader.forEachLine { lines += it }
                }
            }
            if (lines.isNotEmpty()) return lines
        }
        runCatching {
            ctx.assets.open("settings/EriyXPanda_settings.txt").bufferedReader().use { reader ->
                reader.forEachLine { lines += it }
            }
        }
        return lines
    }

    /**
     * EriyXPanda_settings.txt: template dipertahankan, nilai known-key ditimpa state panel.
     * Hanya scope N dan C yang ditulis ke file ini (bridge Lua membaca NTHUY + MWConfig).
     */
    fun renderTxt(ctx: Context): String {
        val known = bools.filter { it.scope != Scope.T }.associate {
            it.key to if (isOn(ctx, it)) "true" else "false"
        } + nums.filter { it.scope != Scope.T }.associate {
            it.key to number(ctx, it).toString()
        }
        val out = StringBuilder()
        out.appendLine("# EriyXPanda_settings.txt")
        out.appendLine("# Dibuat loader EriyXPanda non-root; dibaca BRPlayerCharacterBase.lua")
        val written = mutableSetOf<String>()
        loadTemplate(ctx).forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) {
                out.appendLine(raw)
                return@forEach
            }
            val idx = line.indexOf('=')
            if (idx <= 0) {
                out.appendLine(raw); return@forEach
            }
            val key = line.substring(0, idx).trim()
            if (known.containsKey(key)) {
                out.appendLine("$key=${known[key]}")
                written += key
            } else {
                out.appendLine(raw)
            }
        }
        (known.keys - written).forEach { key -> out.appendLine("$key=${known[key]}") }
        return out.toString()
    }

    /**
     * EriyXPanda.cfg: format c.Key= untuk MWConfig, t.Key= untuk MWState.CustomTextData.
     * Dibaca Core.LoadSettings() saat Lua mulai.
     */
    fun renderCfg(ctx: Context): String {
        val sb = StringBuilder()
        sb.appendLine("# EriyXPanda.cfg")
        bools.filter { it.scope == Scope.C }.forEach {
            sb.appendLine("c.${it.key}=${if (isOn(ctx, it)) "true" else "false"}")
        }
        nums.filter { it.scope == Scope.C }.forEach {
            sb.appendLine("c.${it.key}=${number(ctx, it)}")
        }
        nums.filter { it.scope == Scope.T }.forEach {
            sb.appendLine("t.${it.key}=${number(ctx, it)}")
        }
        return sb.toString()
    }

    /** Kompatibilitas lama: daftar toggle sederhana (tidak dipakai UI baru). */
    data class LegacyToggle(val key: String, val label: String, var enabled: Boolean)

    @Deprecated("Digantikan bools/nums", replaceWith = ReplaceWith("bools"))
    val legacyToggles = listOf(
        LegacyToggle("FakeHWID", "Fake HWID", false),
        LegacyToggle("RemoveGrass", "Remove Grass", false),
        LegacyToggle("RemoveFog", "Remove Fog", false),
        LegacyToggle("IpadView", "Ipad View", false),
        LegacyToggle("AimTouchEnable", "Aim Touch Enable", false),
        LegacyToggle("ModSkin", "Mod Skin", true),
        LegacyToggle("UseScriptSkins", "Use Script Skins", true)
    )
}
