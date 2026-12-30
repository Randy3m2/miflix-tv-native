# Independent BruniO release setup
The fork-release branch builds three non-debuggable R8 release APKs from the RP302 baseline using the owner's independently generated PKCS12 key. The original release workflow and RP302 performance branch are unchanged.

| Edition | Independent package | Permanent direct APK URL (after first publication) |
|---|---|---|
| TV | com.miflix.native2.fork | https://github.com/dioniciogarcia/BruniOTV/releases/download/fork-native-latest/BruniO-TV.apk |
| Mobile | com.brunio.mobile.fork | https://github.com/dioniciogarcia/BruniOTV/releases/download/fork-mobile-latest/BruniO-Mobile.apk |
| Lite | com.brunio.lite.fork | https://github.com/dioniciogarcia/BruniOTV/releases/download/fork-lite-latest/BruniO-Lite.apk |

The old apps can remain installed. Accounts may sync using the existing backend, but local downloads, credentials and preferences do not migrate automatically.

## Owner enrollment (once)
1. Install Java JDK 17+ and GitHub CLI on your own PC; use `gh auth login`, signed into dioniciogarcia.
2. Download and review scripts/setup-fork-signing.ps1 and run it locally in PowerShell. The key remains in your user profile, outside the source code. Make two encrypted backups and keep the password separately. The script prompts before uploading four repository Actions secrets with the BRUNIO_FORK_SIGNING_ prefix. It does not modify Randy's signing secrets.
3. Share only the public SHA-256 certificate fingerprint. Commit that 64-character hexadecimal string as signing/fork-certificate-sha256.txt, after verifying it from the exported public certificate. Never commit the keystore, private key or password.
4. Verify MIFLIX_TMDB_TOKEN is still configured in repository Actions secrets. Never paste its value into chat.
5. Pushing the public fingerprint to fork-release triggers the signed build. All three tests, package/certificate/metadata checks and R8 checks must pass before the publish job runs.
6. Once releases exist, test all three APKs on real devices and create shortcodes for the permanent direct URLs in the Downloader shortcode service.

Future updates: maintain fork-release; bump each edition's versionCode and versionName before publishing changed binaries, preserve the key, fingerprint and package IDs. Pushing to fork-release publishes the stable channel when pinned. Beta routing is independent; manual beta workflow dispatch is available once the workflow is on the repository default branch. Until a beta is published the beta endpoint is unavailable. GitHub releases must remain accessible to intended users.
