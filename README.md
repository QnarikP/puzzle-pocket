# Puzzle Pocket (working name)

Many mini puzzle games in one Android app, for Google Play.

| Game | Genre | Leaderboard |
|---|---|---|
| Block Drop | falling blocks, clear lines | high score |
| Sudoku | 9×9 logic, 3 difficulties + **daily puzzle** | daily puzzle time (daily / weekly / all-time) |
| Merge Tiles | swipe and merge numbers to 2048 | high score |
| Color Sort | pour balls until each tube is one colour, endless levels | highest level |
| Car Sort | drive car convoys between parking lanes until each lane is one colour, with a small side street for waiting cars | highest lot |
| Slide Puzzle | 3×3 / 4×4 / 5×5 sliding numbers | 4×4 best time |
| Memory Match | find the pairs | best time |

Shared across all games: **points** (also spendable as **coins** in the **theme shop**, 7 colour themes),
one **XP level**, a **daily streak**, personal bests, **sound effects** (synthesized, original) and animations,
**Google Play Games sign-in**, **leaderboards** and **achievements**, **AdMob** ads
(banner, interstitial, rewarded) with the **Google consent form** for EEA/UK users.

## Tech

* Kotlin + Jetpack Compose (Material 3), min Android 8.0 (API 26), target API 36
* `core/` is pure Kotlin game logic with unit tests (no Android needed)
* `app/` is the Android app: screens, Play Games Services v2, AdMob, UMP consent

```
core/src/main/kotlin/com/puzzlepocket/core/   game rules (blocks, sudoku, merge, slide, sort, cars, memory, progress)
core/src/test/kotlin/...                      unit tests
app/src/main/java/com/puzzlepocket/app/
    MainActivity.kt, AppServices.kt          start-up, points/leaderboard/achievement glue
    GameId.kt                                list of games (add a new game here)
    data/ProgressStore.kt                    points, XP, streak, bests (on device)
    play/PlayGamesManager.kt                 sign-in, leaderboards, achievements
    ads/AdsManager.kt, ads/BannerAd.kt       consent form + AdMob
    ui/ (home, profile, theme, shared widgets)
    games/ (one screen per game)
app/src/main/res/values/games-ids.xml        Play Games ids (PLACEHOLDERS)
gradle.properties                            release AdMob ids (PLACEHOLDERS)
```

## Run it

1. Install **Android Studio** (latest stable). Open this folder (`File > Open`).
2. Let Gradle sync. Accept the SDK / version updates Android Studio suggests.
3. Press **Run** on an emulator or a phone with USB debugging.

Debug builds use Google's **test ad ids**, so you will see "Test Ad" banners. That is expected and safe.
Sign-in, leaderboards and achievements need the console setup in [docs/SETUP.md](docs/SETUP.md);
until then the app works offline and those buttons do nothing.

Unit tests for the game rules (works on Windows, macOS, Linux):

```
gradlew :core:test        (Windows: .\gradlew.bat :core:test)
```

## Browser preview

`preview/index.html` is a single-file web version of the same games (with Sudoku notes and a 6×4 Memory board).
Open it in any browser to play. It has the shop, themes and sounds, but no sign-in, leaderboards or ads.

## Next steps

* Security review: [docs/SECURITY.md](docs/SECURITY.md)
* Debug passes and fixes: [docs/DEBUG_LOG.md](docs/DEBUG_LOG.md)

* Console setup and release checklist: [docs/SETUP.md](docs/SETUP.md)
* Feature ideas and roadmap: [docs/IDEAS.md](docs/IDEAS.md)
