# BruniO Lite 0.1.0 — family preview
Independent :lite module and com.brunio.lite package. The launcher enters the existing Easy Mode screens directly through a small local-only Compose shell, not MiFlixNativeApp. The full TV and mobile modules retain their existing behavior. No account login, cloud sync, calendar, cast host, social polling, analytics or optional full-app runtime is started by this shell. Favorites and watch progress use the existing local Easy Mode snapshot. Lite is permanently Spanish and cannot exit Easy Mode.

- Mandanguita only for VOD; SportsStream NBA/MLB screens use the shared team metadata. TV channels retain the separate existing catalog; SportsStream does not appear in that catalog.
- Preferred audio: Latin American Spanish, Castilian Spanish, other Spanish, then a single plausible unlabelled supported audio track from the trusted provider (never guess between multiple unknown tracks); explicit foreign tags are not accepted. Unlabelled audio cannot be independently language-verified by the player. Mandanguita-specific LA/lat/Latino/LATAM aliases, regional codes and Spanish labels are normalized without reinterpreting ISO Latin on other providers. English-first bilingual files remain muted until Spanish is selected.
- Spanish captions default to on. One toggle in the player saves the preference and enables/disables Spanish text tracks. Uses supported embedded and provider-supplied Spanish captions; no subtitle service lookup/reprepare in Lite.
- VOD lookup retries an empty/failing response once, prefers 1080/720, caps alternatives to five, and tries the remaining provider URLs silently and preserves position; the normal Easy Mode also prioritizes Mandanguita mirrors even when the user has disabled general automatic fallback. Unrecoverable errors return to the content page or channel list without exposing technical dialogs. Other live channels get one extra automatic prepare attempt, in addition to existing protocol handling; sports use existing recovery.
- Image memory cache 7%, disk cache 50 MiB, playback buffer target 16 MiB; no offscreen artwork warmup; limit optional home shelves to three. Actual peak RAM and APK size require measurement. Shared playback and AppState still compile into the app; release uses R8/resource shrinking, not a claim that all unused code is eliminated.
- Back leaves playback in one press; background playback pauses and resumes with the prior play state.

## Build
GitHub Actions workflow Validate BruniO Lite builds a debug validation artifact on feature-development and a minified signed preview if permanent signing secrets are available. A real TMDB token is needed to browse movies/series. No signed APK or independent updater release channel is published automatically. Configure a separate Lite release feed before distributing production updates; do not use native-latest or mobile-latest. The package ID is independent of both apps.

## Device checklist
Test on Chromecast Google TV 4K and actual older Fire Stick (minimum SDK 23; dependency/runtime compatibility still requires testing). In particular:
1. Fresh launch without account, Spanish, all five navigation choices plus NBA, no Easy Mode exit gesture.
2. Try an MKV with unlabeled default audio, multi-audio with EN/ES and EN/LA in both orders, explicit foreign-only, bad source, network loss, and exhausted sources. No technical modal; confirm playback/position or return to usable menu.
3. Test embedded and external provider caption tracks, toggle off/on, seek, exit/resume and relaunch. No English text selected; unavailable captions stay invisible.
4. Check MLB/NBA matchup playback and TV channel browsing, and verify the full sports menu cannot be reached.
5. Measure APK size, startup time, low-memory trim, background behavior and hour-long playback. Run :lite:testDebugUnitTest plus full TV/mobile regression tests. Release R8 output and physical hardware remain unverified until CI/device tests complete.
