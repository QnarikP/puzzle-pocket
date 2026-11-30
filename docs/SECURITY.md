# Security review (2026-11-30)

Scope: the Android app (`app/`, `core/`) and the browser preview (`preview/index.html`).
The app has no own server, no accounts of its own and no payments yet, so the attack surface is small.

| # | Area | Finding | Status |
|---|------|---------|--------|
| 1 | Secrets | No API keys or passwords in the code. AdMob ids and Play Games ids are public identifiers, not secrets. Release ad ids live in `gradle.properties`; signing keys (`*.jks`, `keystore.properties`) are git-ignored. | OK |
| 2 | Network | `usesCleartextTraffic="false"`: the app can only use HTTPS. Only Google SDKs talk to the network. | Fixed |
| 3 | Backups | Android backup now includes **only** `progress.xml` (game progress), not ad/consent SDK caches (`data_extraction_rules.xml`, `backup_rules.xml`). | Fixed |
| 4 | Exported components | Only `MainActivity` is exported (launcher, required). No services, receivers or providers of our own. | OK |
| 5 | Leaderboard cheating | Scores are created on the phone, so a rooted device could send fake values. Mitigations added: each game has a plausible range (`GameId.plausible`, for example Daily Sudoku must take at least 60 s) and points per game are capped (`MAX_POINTS_PER_GAME`). Daily Sudoku only counts hint-free solves. **Also turn on "Tamper protection" for each leaderboard in Play Console** (it hides suspicious scores). | Fixed + console step |
| 6 | Local data tampering | Progress is in SharedPreferences. A rooted user could edit coins; that only affects their own device (themes are cosmetic, no real money yet). Loading ignores unknown theme ids and negative coins. When "Remove ads" (real money) is added, entitlement must come from **Google Play Billing**, never from local storage. | OK for now |
| 7 | Ads policy | No ads on app open or mid-round, interstitials capped (every 3rd game, 2 min apart), rewarded ads only when the player chooses, UMP consent form for EEA/UK, privacy options button when required. Target audience 13+. | OK |
| 8 | Release build | R8 minify + resource shrinking on, debuggable off by default in release. | OK |
| 9 | Dependencies | All from Google Maven / Maven Central, pinned versions. Accept Android Studio's update suggestions before release. | OK |
| 10 | Preview: stored data | The preview built HTML from `localStorage` values. A tampered value (for example `<img onerror=...>`) could have run script in the page. Now every stored field is type-checked on load (numbers, known theme ids only). Tested with a malicious value: no script ran. | Fixed |
| 11 | Preview: external code | Only Google Fonts is loaded; no third-party scripts, no network calls. | OK |

Not covered (needs a running build): dynamic testing on a device, Play pre-launch report.
Re-check this list before each release.
