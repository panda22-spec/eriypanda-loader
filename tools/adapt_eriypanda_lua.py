#!/usr/bin/env python3
# Adaptasi EriyXPanda.lua -> BRPlayerCharacterBase.lua + settings template.
# Catatan: path SRC/OUT_DIR di bawah berasal dari sesi pembuatan awal.
# Ubah dua baris Path(...) ini sebelum dijalankan, atau pakai hasil yang sudah
# ada di lua/BRPlayerCharacterBase.lua dan release/EriyXPanda_settings.txt.

# Adaptasi EriyXPanda.lua ke project loader EriyXPanda.
# Hanya mengganti identitas, nama berkas lokal, dan nama patch default.
# Prosedur tanda tangan/jaringan dari modul auth tidak diubah.

from pathlib import Path
import re

SRC = Path("/home/user/.dola/agent_mode/workspace/.sessions/38418564992772113/attachments/EriyXPanda.lua")
OUT_DIR = Path("/home/user/Dola/chats/38418564992772113/eriypanda_lua_adaptation")
OUT_DIR.mkdir(parents=True, exist_ok=True)

text = SRC.read_bytes().decode("utf-8")

repls = [
    (
        '-- MEOW_FULL_APPLICATION_V1\n-- EriyXPanda | Offline-ready single-file Lua\n-- Build source: auth/login.lua + src modules. Phone filename: core.dat.\n\n-- EriyXPanda | Single-file release',
        '-- EriyXPanda_FULL_APPLICATION_V1\n-- EriyXPanda | Adapted single-file Lua for EriyXPanda loader project\n-- Build source: auth/login.lua + src modules. Phone filename: core.dat.\n\n-- EriyXPanda | Loader-compatible release\n-- Filename: BRPlayerCharacterBase.lua (internal PAK slot)'
    ),
    (
        '    Version = "4.0.0", -- Must match the allowed version in Lua Manager.\n    Edition = "free",\n    Delivery = "local",\n    AutoLogin = false, -- Show the saved-key login page on cold start; reconnect still retries.',
        '    Version = "4.7.0.21747", -- Versi patch game yang dipakai loader EriyXPanda.\n    Edition = "free",\n    Delivery = "local",\n    AutoLogin = true, -- Memakai kunci tersimpan bila ada; layar kunci tetap muncul bila belum tersimpan.'
    ),
    (
        '    Rebrand = MeowClientConfig.Rebrand,\n    Product = "PAK-FILE",',
        '    Rebrand = MeowClientConfig.Rebrand,\n    Product = "EriyXPanda",\n    PakFile = "core_patch_4.7.0.21747.pak",'
    ),
    ('"game_patch_4.6.0.21572.pak"', '"core_patch_4.7.0.21747.pak"'),
    ('"TrnDravix_UMG_ESP_settings.lua"', '"EriyXPanda_esp_settings.lua"'),
    ('TrnDravix_UMG_ESP_settings%.lua$', 'EriyXPanda_esp_settings%.lua$'),
    ('TrnDravix_UMG_ESP_settings.lua$', 'EriyXPanda_esp_settings.lua$'),
    ('"TrnDravix_FEATURES_V3_settings.lua"', '"EriyXPanda_features_settings.lua"'),
    ('"MEOW_MINIMAL.cfg"', '"EriyXPanda.cfg"'),
    ('label("v4.0.0 - EriyXPanda"', 'label("v4.7.0.21747 - EriyXPanda"'),
]

def crlf(s: str) -> str:
    return s.replace("\r\n", "\n").replace("\n", "\r\n")

# Panel bawaan Lua disembunyikan; kontrol fitur dipindah ke panel APK loader.
# Logika auth, tanda tangan JWT, dan pemeriksaan hash PAK tidak diubah.
ui_repls = [
    (
        'function LM.SetOpen(open, pc)\n        LM.open = open == true',
        'function LM.SetOpen(open, pc)\n        if true then\n            LM.open = false\n            return false\n        end\n        LM.open = open == true'
    ),
    (
        'function LM.Tick(pc)\n        if not Core.WidgetAttached(LM.root, Core.Canvas) then',
        'function LM.Tick(pc)\n        if true then\n            return\n        end\n        if not Core.WidgetAttached(LM.root, Core.Canvas) then'
    ),
    (
        'function Core.EnsureBrandWatermark(pc)\n        local canvas = Core.ResolveCanvas()',
        'function Core.EnsureBrandWatermark(pc)\n        if true then\n            return\n        end\n        local canvas = Core.ResolveCanvas()'
    ),
    (
        'function Core.LauncherTick(pc)\n        Core.MenuDragTick(pc)',
        'function Core.LauncherTick(pc)\n        Core.MenuDragTick(pc)\n        if true then\n            return\n        end'
    ),
    (
        'UI.Reflow = meowUI.Reflow\n        _G.LunarUIAssetCache = nil',
        'UI.Reflow = meowUI.Reflow\n        UI.Build = function() return nil end\n        UI.Branding = function() return nil end\n        UI.UpdateBranding = function() end\n        _G.LunarUIAssetCache = nil'
    ),
]

for old, new in repls:
    old_crlf, new_crlf = crlf(old), crlf(new)
    if old_crlf not in text:
        raise SystemExit(f"Pola tidak ditemukan: {old[:80]!r}")
    text = text.replace(old_crlf, new_crlf)

for old, new in ui_repls:
    old_crlf, new_crlf = crlf(old), crlf(new)
    if old_crlf not in text:
        raise SystemExit(f"Pola UI tidak ditemukan: {old[:80]!r}")
    text = text.replace(old_crlf, new_crlf, 1)

# Penggantian global yang aman untuk nama berkas.
text = text.replace("TrnDravix_UMG_ESP_settings.lua", "EriyXPanda_esp_settings.lua")
text = text.replace("TrnDravix_FEATURES_V3_settings.lua", "EriyXPanda_features_settings.lua")
text = text.replace("MEOW_MINIMAL.cfg", "EriyXPanda.cfg")

loader_settings_bridge = r'''
            -- EriyXPanda loader bridge: baca toggle yang ditulis panel APK loader.
            local function ApplyEriyLoaderSettings()
                if not (io and type(io.open) == "function") then
                    return
                end
                local loaderPackages = {
                    "com.tencent.ig",
                    "com.vng.pubgmobile",
                    "com.pubg.krmobile",
                    "com.rekoo.pubgm",
                    "com.pubg.imobile",
                }
                local candidates = {}
                for _, pkg in ipairs(loaderPackages) do
                    candidates[#candidates + 1] =
                        "/storage/emulated/0/Android/data/" .. pkg .. "/files/EriyXPanda_settings.txt"
                    candidates[#candidates + 1] =
                        "/storage/emulated/0/Android/data/" .. pkg
                            .. "/files/UE4Game/ShadowTrackerExtra/ShadowTrackerExtra/Saved/Paks/EriyXPanda_settings.txt"
                end
                candidates[#candidates + 1] = "/storage/emulated/0/EriyXPanda_settings.txt"
                candidates[#candidates + 1] = "/sdcard/EriyXPanda_settings.txt"

                local aliases = {
                    ModMenu_FakeHWID = "FakeHWID",
                    ModMenu_NoGrass = "RemoveGrass",
                    ModMenu_NoFog = "RemoveFog",
                    ModMenu_IpadView = "IpadView",
                }
                local targets = {}
                if _G.NTHUY2004Config then
                    targets[#targets + 1] = _G.NTHUY2004Config
                end
                if _G.MWConfig then
                    targets[#targets + 1] = _G.MWConfig
                end

                for _, path in ipairs(candidates) do
                    local ok, handle = pcall(io.open, path, "r")
                    if ok and handle then
                        local body = handle:read("*a")
                        handle:close()
                        for rawLine in tostring(body):gmatch("[^\r\n]+") do
                            local key, value = rawLine:match("^%s*([%w_]+)%s*=%s*(.+?)%s*$")
                            if key and value then
                                local effectiveKey = aliases[key] or key
                                for _, target in ipairs(targets) do
                                    if target[effectiveKey] ~= nil then
                                        if type(target[effectiveKey]) == "boolean" then
                                            target[effectiveKey] = (value == "true")
                                        elseif type(target[effectiveKey]) == "number" then
                                            local parsed = tonumber(value)
                                            if parsed ~= nil then
                                                target[effectiveKey] = parsed
                                            end
                                        else
                                            target[effectiveKey] = value:gsub('^"(.-)"$', "%1")
                                        end
                                        break
                                    end
                                end
                            end
                        end
                        break
                    end
                end
            end
            pcall(ApplyEriyLoaderSettings)
'''

bridge_anchor = crlf('''            end
            _G.NTHUY2004State = _G.NTHUY2004State''')
bridge_new = crlf('''            end
''' + loader_settings_bridge + '''            _G.NTHUY2004State = _G.NTHUY2004State''')
if bridge_anchor not in text:
    raise SystemExit("Anchor bridge loader settings tidak ditemukan")
text = text.replace(bridge_anchor, bridge_new, 1)

lua_out = OUT_DIR / "BRPlayerCharacterBase.lua"
lua_out.write_bytes(text.encode("utf-8"))

# Ekstrak pasangan key=default dari tiga blok konfigurasi Lua.
lines = text.splitlines()

def block(start_marker, end_marker):
    start = next(i for i, line in enumerate(lines) if start_marker in line)
    end = next(i for i in range(start + 1, len(lines)) if end_marker in lines[i])
    return lines[start:end]

def extract(prefix, block_lines, out):
    count = 0
    out.append(f"# ===== {prefix} =====")
    for line in block_lines:
        m = re.match(r'^\s*([A-Za-z0-9_]+)\s*=\s*(.+?),?\s*$', line)
        if m:
            key, value = m.group(1), m.group(2).strip()
            value = value.rstrip(',')
            out.append(f"{key}={value}")
            count += 1
    out.append("")
    return count

settings = []
settings.append("# EriyXPanda_settings.txt")
settings.append("# Peta default fitur hasil ekstrak BRPlayerCharacterBase.lua.")
settings.append("# Panel APK loader menulis file ini; bridge BRPlayerCharacterBase.lua membaca key yang dikenali.")
settings.append("")
n1 = extract("NTHUY2004Config: fitur ESP, aimbot, visual, skin", block("_G.NTHUY2004Config = _G.NTHUY2004Config", "if _G.NTHUY2004Config then"), settings)
n2 = extract("MWDefaultConfig: menu dan visual ESP", block("_G.MWDefaultConfig = function()", "_G.MWConfig = _G.MWDefaultConfig()"), settings)
n3 = extract("MWState.CustomTextData: nilai numerik aimbot", block("_G.MWState.CustomTextData = {", "function PlayerMapMarker.IsAI"), settings)

(OUT_DIR / "EriyXPanda_settings.txt").write_text("\n".join(settings) + "\n", encoding="utf-8")

(OUT_DIR / "version.txt").write_text("4.7.0.21747\n", encoding="utf-8")
(OUT_DIR / "config.json").write_text(
'''{\n  "app_name": "EriyXPanda",\n  "version_app": "1.0.0",\n  "supported_game": "4.7.0.21747",\n  "pak_file": "core_patch_4.7.0.21747.pak",\n  "lua_file": "BRPlayerCharacterBase.lua",\n  "esp_settings_file": "EriyXPanda_esp_settings.lua",\n  "features_settings_file": "EriyXPanda_features_settings.lua",\n  "minimal_config_file": "EriyXPanda.cfg",\n  "cdn_link": "https://cdn.jsdelivr.net/gh/NAMA_USER/NAMA_REPO@main/AppProjects.zip"\n}\n''',
    encoding="utf-8"
)

print(f"lua={lua_out}")
print(f"settings_keys=NTHUY:{n1} MW:{n2} custom:{n3}")
