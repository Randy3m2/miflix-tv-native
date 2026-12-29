# Release hardening and performance previews
This branch intentionally does not alter main, the stable signer, or Claude's UI work.

- Release and performance variants use R8 optimization, code shrinking and resource shrinking.
- A shared keep file preserves JSON models, the persisted home snapshot and manifest-discovered Cast options.
- Keep dynamically named sports logos; do not delete assets by guessing.
- All three modules include a baseline profile and ProfileInstaller.
- The performance variant is non-debuggable, profileable by adb, signed with a disposable CI debug certificate, and has a separate .performance application ID. It must never enter the stable/beta updater or replace the original package.
- Catalog availability requires MIFLIX_TMDB_TOKEN (or an existing supported catalog configuration); the build can verify packaging without this secret.

## Validation before merging
1. Run the performance APK workflow; verify signature, package, debug flag, and artifact size.
2. On physical TV hardware, check boot, D-pad navigation, settings, watch history, TorBox auth, subtitles, fallback, live sports, and update/export behavior. Test mobile downloads, casting, offline and watch party. Ensure that dynamically named logos and persisted JSON still work.
3. Record comparable cold-start, frame timing, and memory from the original RP298 preview and performance variant. No performance improvement is assumed until measured.
4. Integrate after Claude's optimization work is pushed. Maintain signing certificate, package IDs and version progression for actual releases. Randy must configure the five Actions secrets described in BRUNIO_BETA.md. Never share private keys in chat.
5. After validation, profile which features remain reachable in Lite and remove unnecessary assets/services by explicit audited allowlist; R8 does not remove arbitrary assets.
