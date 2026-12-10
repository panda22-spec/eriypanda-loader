#!/usr/bin/env bash
# Bangun rilis unduhan loader: AppProjects.zip + SHA256SUMS.txt
# Pemakaian: bash tools/build_release.sh
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT/release"

PAK="core_patch_4.7.0.21747.pak"
ZIP="AppProjects.zip"
LUA="../lua/BRPlayerCharacterBase.lua"

if [[ ! -f "$PAK" ]]; then
  echo "ERROR: $PAK tidak ada di release/. Isi PAK hasil repack dulu." >&2
  exit 1
fi

mkdir -p metadata
cp -f config.json metadata/config.json
cp -f version.txt metadata/version.txt
cp -f EriyXPanda_settings.txt metadata/EriyXPanda_settings.txt
[[ -f "$LUA" ]] && cp -f "$LUA" metadata/BRPlayerCharacterBase.lua

rm -f "$ZIP"
zip -q -r "$ZIP" "$PAK" metadata

sha256sum "$PAK" "$ZIP" > SHA256SUMS.txt

echo "Selesai."
ls -lh "$ZIP" "$PAK" SHA256SUMS.txt
echo
echo "Setelah repo GitHub dibuat, isi CDN_BASE_URL di app/build.gradle.kts dengan:"
echo "  https://cdn.jsdelivr.net/gh/<USER>/<REPO>@main/release/AppProjects.zip"
echo "atau Releases:"
echo "  https://github.com/<USER>/<REPO>/releases/latest/download/AppProjects.zip"
