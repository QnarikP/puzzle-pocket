package com.puzzlepocket.app

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color

/** Every mini game in the app. Add a new game here, then add its screen in AppRoot. */
enum class GameId(
    val title: String,
    val tagline: String,
    val symbol: String,
    val color: Color,
    @StringRes val leaderboard: Int,
    /** true when a lower leaderboard score is better (times, moves). */
    val lowerIsBetter: Boolean,
    /**
     * Leaderboard values outside this range are treated as impossible (bug or tampering) and not submitted.
     * Times are in milliseconds.
     */
    val plausible: LongRange,
) {
    BLOCK_DROP("Block Drop", "Stack falling shapes, clear lines", "▦", Color(0xFF7C4DFF), R.string.leaderboard_block_drop, false, 1L..10_000_000L),
    SUDOKU("Sudoku", "Classic 9×9 logic puzzle", "9", Color(0xFF26A69A), R.string.leaderboard_daily_sudoku, true, 60_000L..86_400_000L),
    MERGE_TILES("Merge Tiles", "Swipe, merge, reach 2048", "⧉", Color(0xFFFF7043), R.string.leaderboard_merge_tiles, false, 1L..4_000_000L),
    COLOR_SORT("Color Sort", "Pour balls until each tube is one color", "◍", Color(0xFFEC407A), R.string.leaderboard_color_sort, false, 1L..100_000L),
    CAR_SORT("Car Sort", "Park every car in a lane of its color", "🚗", Color(0xFF26C6DA), R.string.leaderboard_car_sort, false, 1L..100_000L),
    SLIDE_PUZZLE("Slide Puzzle", "Slide the tiles back in order", "⇄", Color(0xFF42A5F5), R.string.leaderboard_slide_puzzle, true, 5_000L..86_400_000L),
    MEMORY_MATCH("Memory Match", "Find all the pairs", "◆", Color(0xFFFFB300), R.string.leaderboard_memory_match, true, 8_000L..86_400_000L),
}
