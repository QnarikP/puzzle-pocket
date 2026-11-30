# Debug log

Three debug passes on 2026-11-30, each followed by fixes. The Android app could not be compiled yet
(no Android SDK on the build machines), so app passes are code reviews plus a Kotlin syntax/type pass
against the real `core` classes; `core` and the browser preview were executed and tested.

## Pass 1
Checks: `:core:test` (20 tests, all pass), full code review of every app screen, automated browser run
of all six games (Playwright: play to the end, tampered storage, shop).

Found and fixed:
1. Block Drop: after "Play again" the first move played the line-clear sound (old counter kept). Reset on replay.
2. Block Drop: control buttons used default padding, so the arrows were squashed in 60 dp buttons.
3. Sudoku / Slide / Memory: timers kept counting while the app was in the background, inflating times and
   leaderboard values. New `TickWhileResumed` only counts while the app is on screen.
4. Memory Match: `graphicsLayer` was imported from the wrong package (would not compile).
5. Preview: values from browser storage were inserted into HTML unchecked (possible script injection). Now sanitised.

## Pass 2
Checks: browser run at 360 px and 820 px widths (overflow, shop purchase, theme switch, memory solve,
touch controls on Block Drop, daily puzzle is identical twice), Kotlin compiler pass over all app sources.

Found and fixed:
1. Preview: page background kept the Midnight colour in other themes. Now follows the theme.
2. Kotlin pass: no syntax errors; every reference into `core` (game rules, shop, sounds) resolves.

## Pass 3
Checks: all browser runs again, light "Paper" theme screenshots, scoring review.

Found and fixed:
1. Sudoku: using many hints still gave a "New personal best" (for example 0:02). Now a personal best allows at
   most 3 hints, and the daily leaderboard only takes hint-free solves (app and preview).
2. Preview, Paper Light theme: game card and number pad text was dark on dark colours. Text colour now
   adapts to the theme (white on cards, readable text on the primary colour).

Open: compile and run on a device once Android Studio is installed; expect a few small compile fixes.
