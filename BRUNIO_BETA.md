# BruniO beta distribution (RP294)

The fork publishes manually selected beta updates independently of Randy's stable TV/mobile releases. Lite has a separate package and stable channel namespace; it has no stable publication yet. Do not use the TV feed for Lite.

| Edition | Package | Permanent beta downloader URL |
|---|---|---|
| TV | com.miflix.native2 | https://github.com/dioniciogarcia/BruniOTV/releases/download/native-beta-latest/BruniO-TV.apk |
| Mobile | com.brunio.mobile | https://github.com/dioniciogarcia/BruniOTV/releases/download/mobile-beta-latest/BruniO-Mobile.apk |
| Lite | com.brunio.lite | https://github.com/dioniciogarcia/BruniOTV/releases/download/lite-beta-latest/BruniO-Lite.apk |

URLs become usable after the first successful signed publication. Every edition is a separate release APK. Android requires the same application ID, certificate and non-decreasing version code for an in-place update; the in-app updater requires a strictly newer version. A debug preview cannot be upgraded to a differently signed release. Never uninstall a working app just to install a beta without backing up its local data.

## Signing configuration

Randy or the custodian of the original signing key must configure GitHub Actions repository secrets in the fork:
- MIFLIX_SIGNING_KEYSTORE_BASE64 (original PKCS12 keystore encoded in base64)
- MIFLIX_SIGNING_STORE_PASSWORD
- MIFLIX_SIGNING_KEY_ALIAS
- MIFLIX_SIGNING_KEY_PASSWORD
- MIFLIX_TMDB_TOKEN

Do not send secrets via chat or commit them. The existing public fingerprint in signing_certificate_sha256.txt is used to verify all three APKs. Publication fails on missing credentials, incorrect signing certificate, package/version mismatch, debug APK or failed tests. The workflow is **Publish signed BruniO betas** and can be re-run manually from main once configured. A new versionCode and versionName are required for each new beta. The initial promotion uses [beta-only] to leave stable publication untouched.

Updates in Settings are explicit opt-in, with separate stable and beta feed checks, package ID/version/checksum/signature validation and Android install confirmation.
