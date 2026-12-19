# Setup: Google Play, Play Games Services, AdMob

Everything below is done in web consoles by the account owner. The code already has
placeholders for every id. Search the project for `REPLACE_` and `0000000000` to find them.

## 0. Decide two things first (they can't change after publishing)

* **Package name**: now `com.puzzlepocket.minigames` in `app/build.gradle.kts` (`applicationId`).
  Change it if you want your own (for example `com.yourname.puzzlepocket`).
* **App name**: now "Puzzle Pocket" in `app/src/main/res/values/strings.xml`.
  Search Google Play first to be sure the name is free.

## 1. Google Play Console (one-time $25)

1. Create a developer account: https://play.google.com/console/signup
   New personal accounts must run a **closed test with at least 12 testers for 14 days**
   before they can publish to production. Plan for this.
2. **Create app** → Game → Free.
3. **App content**: privacy policy URL (required, because of ads and sign-in),
   **Ads: Yes**, **Target audience: 13+** (keeps you out of the stricter Families ads rules),
   content rating questionnaire, data safety form (declare: device/advertising ID used by AdMob,
   Play Games player ID).
4. Build a release bundle: Android Studio → **Build → Generate Signed App Bundle** → create an
   upload key (keep the `.jks` file and passwords safe and **out of git**). Upload the `.aab`
   to **Internal testing** first.

## 2. Play Games Services (sign-in, leaderboards, achievements)

1. Play Console → your app → **Grow users → Play Games Services → Setup and management → Configuration**.
2. Choose "No, my game doesn't use Google APIs" (creates a new Google Cloud project).
3. **Credentials → Add credential → Android**: package name + **SHA-1** of
   * your debug key (Android Studio: Gradle panel → `app > Tasks > android > signingReport`), and
   * the **App signing key** SHA-1 from Play Console → **Test and release → App integrity**.
   Both are needed: debug for testing, app signing for Play installs.
4. Copy the **Project ID** (a number) into `game_services_project_id` in
   `app/src/main/res/values/games-ids.xml`.
5. **Leaderboards** (create these; "Larger is better" unless noted):
   | Name | Format | Order |
   |---|---|---|
   | Total points | Numeric | Larger is better |
   | Block Drop | Numeric | Larger is better |
   | Merge Tiles | Numeric | Larger is better |
   | Daily Sudoku | **Time** (milliseconds) | **Smaller is better** |
   | Slide Puzzle 4×4 | **Time** | **Smaller is better** |
   | Color Sort level | Numeric | Larger is better |
   | Car Sort lot | Numeric | Larger is better |
   | Memory Match | **Time** | **Smaller is better** |
   Play Games automatically shows each leaderboard as **daily, weekly and all-time**.
6. **Achievements** (need at least 5 to publish): First game, Try them all,
   1,000 points, 10,000 points, 7-day streak, Four lines at once (Block Drop),
   Reach 2048 (Merge Tiles), Solve a hard Sudoku, Color Sort level 50,
   Car Sort lot 30.
   Each needs a 512×512 icon.
7. On the leaderboards or achievements page click **Get resources**, copy the XML and paste it
   over `app/src/main/res/values/games-ids.xml`. **Keep the string names** used in the file
   (rename the generated ones if needed: `leaderboard_total_points`, `achievement_first_game`, ...).
8. **Testers**: add your Google account(s) under Play Games Services → Testers, then
   **Review and publish** the Play Games configuration.

## 3. AdMob (ads inside the app)

1. Create an account at https://admob.google.com and **Add app** (Android, link to the Play listing
   once it exists).
2. Create 3 ad units: **Banner**, **Interstitial**, **Rewarded**.
3. Put the ids into `gradle.properties` (`ADMOB_APP_ID`, `ADMOB_BANNER_ID`,
   `ADMOB_INTERSTITIAL_ID`, `ADMOB_REWARDED_ID`). Debug builds keep using test ids; only release
   builds use these. **Never click your own real ads.**
4. **Privacy & messaging → GDPR**: create and publish a consent message (the app already shows
   it through Google's UMP SDK; without a published message nothing appears for EEA/UK users).
5. Add `app-ads.txt` to your developer website (AdMob shows the exact line).
6. Payments: AdMob pays after you reach the threshold; fill in tax info for your country.

How ads are placed (already coded, keeps you inside policy):
* no ad when the app opens, never during a round;
* interstitial only after a finished game, max every 3rd game and 2 minutes apart;
* rewarded ads only when the player chooses (Sudoku hint, Merge undo, extra tube, double points);
* banners on the menu and on calm turn-based screens, not next to Block Drop controls.

## 4. Advertising the app itself (user acquisition)

That is a marketing step, not code:
* **Google Ads → App campaign** (promotes the app on Search, Play, YouTube, AdMob network).
  Needs the app live on Play. Link Google Ads to Play Console and to Firebase/Analytics so
  installs are counted. Start small (for example $5–10/day) and measure cost per install.
* Free: a good store listing (icon, 4–8 screenshots, short video), ask happy players for reviews
  (Google's In-App Review API is a good next feature), cross-promote on social media.
* Optional later: add Firebase Analytics so you can see which games people play most.

## 5. Release checklist

- [ ] package name and app name final
- [ ] games-ids.xml filled, Play Games config published
- [ ] AdMob ids in gradle.properties, GDPR message published
- [ ] privacy policy page online
- [ ] store listing, screenshots, content rating, data safety, target audience 13+
- [ ] closed test with 12+ testers for 14 days (new personal accounts)
- [ ] `versionCode` +1 for every upload
