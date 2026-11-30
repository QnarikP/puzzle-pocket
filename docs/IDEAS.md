# What else to add (researched ideas, roughly in priority order)

## Retention (what makes people come back)
1. **More daily challenges**: a daily level for every game, not only Sudoku, with a daily
   leaderboard each (Play Games gives daily/weekly boards for free).
2. **Streak rewards**: bonus points on day 3, 7, 30; a "streak freeze" bought with points or a rewarded ad.
3. **Cloud save** with Play Games *Saved Games* so progress survives a new phone.
4. **Weekly events / tournaments** (for example "most Block Drop lines this week").
5. **Daily login gift** and simple **missions** ("Play 3 games today", "Solve a Sudoku without mistakes").

## More mini games (all original, cheap to build in the same style)
* Minesweeper-style mine finder
* Word search / word builder (needs a word list per language)
* Nonogram / picture-cross logic puzzles
* Connect-the-dots pipe puzzle (flow style)
* Block puzzle without falling (place pieces on a 9×9 board)
* Number link / KenKen / Kakuro
* Solitaire and other card games
* Match-3, bubble shooter (larger effort: art + level design)
* Arrow/maze escape, knight's tour, lights-out

## Polish
* Done: sound effects with on/off switch, animations, confetti, 7 colour themes in a coin shop
* Next: background music, haptic feedback, colour-blind mode (Color Sort already uses symbols)
* Next: Sudoku pencil notes in the app (the preview has them), 6×4 Memory in the app, Block Drop "hold" piece
* Shop extras: tile/card skins, sound packs, profile frames (all cosmetic)
* Translations (Armenian, Portuguese, Russian, Spanish ...): move texts into `strings.xml`
* Tablet / landscape layouts
* Onboarding: a 3-screen "how to play" per game

## Money
* **Remove ads** one-time purchase (Google Play Billing). Most-requested by players.
* Optional premium pack: extra themes, unlimited hints.
* Rewarded ads for cosmetic rewards (themes, tile skins) bought with points.

## Growth
* In-App Review prompt after a win (Google Play In-App Review API)
* Share score image to social apps
* Firebase Analytics + Crashlytics to see crashes and which games are played
* Remote Config to tune ad frequency and points without a new release
