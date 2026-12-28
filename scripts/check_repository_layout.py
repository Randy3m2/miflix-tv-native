"""Cheap, offline regression check for the BruniO monorepo layout."""
from pathlib import Path
import json
import subprocess

ROOT = Path(__file__).resolve().parents[1]

def read(path):
    return (ROOT / path).read_text(encoding="utf-8")

def present(path):
    assert (ROOT / path).exists(), f"Missing {path}"

for path in (
    "tv/src/main/AndroidManifest.xml",
    "tv/src/tv/java",
    "mobile/src/main/AndroidManifest.xml",
    "mobile/src/main/java",
    "android-shared/src/main/java",
    "android-shared/src/main/res",
    "android-shared/src/main/assets",
    "android-shared/src/test/java",
    "android-shared/src/test/resources",
    "web/index.html",
    "web/player.html",
    "web/pairing-pages/pair/index.html",
    "web/pairing-pages/party/index.html",
    "pc/brunio-desktop2/tools/prepare_nuvio.py",
    "pc/brunio-pc/assets/brunio_icon.png",
    "supabase/functions",
    "supabase/manual-sql",
    "supabase/optional-sql",
    "signing_certificate_sha256.txt",
):
    present(path)

for gradle in ("tv/build.gradle", "mobile/build.gradle"):
    content = read(gradle)
    for subdir in ("main/java", "main/res", "main/assets", "test/java", "test/resources"):
        assert f"../android-shared/src/{subdir}" in content, f"{gradle}: shared {subdir} not wired"
assert "project(':app').projectDir = file('tv')" in read("settings.gradle")
assert "applicationId 'com.miflix.native2'" in read("tv/build.gradle")
assert "applicationId 'com.brunio.mobile'" in read("mobile/build.gradle")
assert "tv/build/outputs/apk/release/app-release.apk" in read(".github/workflows/build-native-tv-apk.yml")
assert "mobile/build/outputs/apk/release/mobile-release.apk" in read(".github/workflows/build-brunio-mobile-apk.yml")
assert "path: web/pairing-pages" in read(".github/workflows/deploy-pages.yml")

catalog = json.loads(read("documentation/attribution/PROFILE_AVATAR_SOURCES.json"))
for pack in catalog["packs"]:
    present(pack["sheet"])

# Reject tracked copies of the old root mirrors, not merely untracked local folders.
tracked = subprocess.check_output(["git", "-C", str(ROOT), "ls-files", "-z"]).decode().split("\0")
assert not any(p.startswith(("main/", "test/", "app/", "desktop/", "docs/", "optional_sql/")) for p in tracked)
print("Repository layout OK: four platforms, shared Android sources, pairing paths and avatar assets.")
