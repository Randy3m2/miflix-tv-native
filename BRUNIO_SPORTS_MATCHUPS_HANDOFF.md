# NBA / MLB matchup metadata — design handoff

The shared app/src/main/java code is compiled by both TV and Mobile. This branch adds a presentation model, not a streaming provider. SportsStream still supplies the original LiveChannel and is resolved only through the existing playback path.

## Claude's UI contract

- `SportsMatchups.identify(league, channel, teams)`: map SportsStream titles to two canonical teams. Supports abbreviations, nicknames and full names; returns null for unknown/ambiguous pairs.
- `rememberSportsMatchups(league, channels, state.appForeground)`: lifecycle-bound Compose state keyed by LiveChannel.id. Shows team metadata before the optional scoreboard request. Call once for the league list, not per card.
- `SportsMatchup`: league, left/right (provider title order, not assumed away/home), source (original LiveChannel), startsAt (ISO), status (unknown/scheduled/live/final), phase, scoreboardId, updatedAt.
- `MatchupTeam`: canonical id, name, code, logo (URL from the existing bundled 60-team catalog), optional score.
- `MatchupArtwork` is intentionally a minimal temporary display to verify the contract. Replace it with the visual treatment in the LIDOM mockup. Keep existing playback click and long-press callbacks. Unknown score is not 0; unknown status is not live. Keep provider title/art fallback if no reliable team match.

For NBA, use ESPN's already-integrated scoreboard client. For MLB, use the existing MLB Stats API client. No new endpoint or account is required. Score matching checks the league, date and unordered team IDs; an explicit start time must match within 15 minutes. Refuse ambiguous doubleheaders. Undated listings are compared only against today's New York date; replay/recording listings are not score-enriched. Requests are bounded to three dates per refresh; no scoreboard work while the screen is absent or app is backgrounded. Refresh 30 s for live scores, 120 s otherwise, stop after all displayed games are final. The original player identifiers are unchanged.

The current TV and mobile NBA/MLB league screens consume this model. TV's current Easy Mode MLB screen shares the same TV hub. Other sports and LIDOM remain unchanged.

## Standalone Lite follow-up

Lite is a separate deliverable: fixed Easy Mode, independent app ID/signing/updates, Mandanguita for movies/series, SportsStream explicitly restricted to NBA and MLB, existing TV channel catalog if retained. Reuse this presentation model and the existing playback components. Do not expose an add-on store or the full sports catalog, and do not enable background social/TorBox features. No separate Lite APK/module has been created by this sports-only change. The logo catalog is bundled as metadata; actual logo images load and cache on demand, not as 60 embedded bitmaps. Verify CDN access and logo reuse rights before redistribution of image files.

## Verification

Run `bash verification/check_matchup_teams.sh` (JDK required) and Android unit tests (`gradle :app:testDebugUnitTest :mobile:testDebugUnitTest`). Test live and scheduled games, two same-day baseball games, bad provider titles, unavailable scoreboard and logo downloads, and stream selection on actual TV/mobile. A full Android build and on-device verification are pending.
