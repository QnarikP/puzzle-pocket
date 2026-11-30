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
) {
    BLOCK_DROP("Block Drop", "Stack falling shapes, clear lines", "▦", Color(0xFF7C4DFF), R.string.leaderboard_block_drop, false),
    SUDOKU("Sudoku", "Classic 9×9 logic puzzle", "9", Color(0xFF26A69A), R.string.leaderboard_daily_sudoku, true),
    MERGE_TILES("Merge Tiles", "Swipe, merge, reach 2048", "⧉", Color(0xFFFF7043), R.string.leaderboard_merge_tiles, false),
    COLOR_SORT("Color Sort", "Pour balls until each tube is one color", "◍", Color(0xFFEC407A), R.string.leaderboard_color_sort, false),
    SLIDE_PUZZLE("Slide Puzzle", "Slide the tiles back in order", "⇄", Color(0xFF42A5F5), R.string.leaderboard_slide_puzzle, true),
    MEMORY_MATCH("Memory Match", "Find all the pairs", "◆", Color(0xFFFFB300), R.string.leaderboard_memory_match, true),
}
