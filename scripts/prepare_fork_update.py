"""Prepare an independently signed fork APK and metadata. Fail closed on identity, version or signing mismatch."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess

parser = argparse.ArgumentParser()
parser.add_argument("module", choices=["app", "mobile", "lite"])
parser.add_argument("apk", type=Path)
parser.add_argument("--channel", choices=["stable","beta"], default="stable")
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
module = args.module
family, application_id, basename = {
    "app": ("native", "com.miflix.native2.fork", "BruniO-TV"),
    "mobile": ("mobile", "com.brunio.mobile.fork", "BruniO-Mobile"),
    "lite": ("lite", "com.brunio.lite.fork", "BruniO-Lite"),
}[module]
config = (root / module / "build.gradle").read_text()
version = re.search(r"versionName\s+'([^']+)'", config).group(1)
code = int(re.search(r"versionCode\s+(\d+)", config).group(1))
assert re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9.-]+)?", version)
sdk = Path(os.environ["ANDROID_HOME"]) / "build-tools/36.0.0"
verified = subprocess.check_output([str(sdk / "apksigner"), "verify", "--verbose", "--print-certs", str(args.apk)], text=True)
certs = re.findall(r"Signer #\d+ certificate SHA-256 digest:\s*([A-Fa-f0-9]+)", verified)
expected = (root / "signing/fork-certificate-sha256.txt").read_text().strip().lower()
if not re.fullmatch(r"[a-f0-9]{64}", expected) or len(certs) != 1 or certs[0].lower() != expected:
    raise SystemExit("Independent fork signing certificate does not match. Release blocked.")
badging = subprocess.check_output([str(sdk / "aapt"), "dump", "badging", str(args.apk)], text=True)
package = re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']+)'", badging)
if not package or package.groups() != (application_id, str(code), version):
    raise SystemExit("Wrong application id or version. Release blocked.")
if "application-debuggable" in badging:
    raise SystemExit("Debug builds cannot be distributed as release updates.")
repo = os.environ["GITHUB_REPOSITORY"]
if repo.lower() != "dioniciogarcia/bruniotv":
    raise SystemExit("Release must be in the BruniO fork.")
out = root / "fork-dist"
out.mkdir(exist_ok=True)
channel = f"fork-{family}" + ("-beta" if args.channel == "beta" else "")
tag = f"{channel}-v{version}"
latest = f"{channel}-latest"
name = f"{basename}.apk"
target = out / name
shutil.copyfile(args.apk, target)
with target.open("rb") as f:
    checksum = hashlib.file_digest(f, "sha256").hexdigest()
metadata = {
    "applicationId": application_id,
    "version": version,
    "versionCode": code,
    "downloadUrl": f"https://github.com/{repo}/releases/download/{tag}/{name}",
    "sha256": checksum,
    "sizeBytes": target.stat().st_size,
}
(out / "update.json").write_text(json.dumps(metadata, indent=2) + "\n")
with open(os.environ["GITHUB_OUTPUT"], "a") as f:
    f.write(f"tag={tag}\nlatest={latest}\napk={name}\n")
print(f"Verified independent certificate, {application_id} and {version} ({code}).")
