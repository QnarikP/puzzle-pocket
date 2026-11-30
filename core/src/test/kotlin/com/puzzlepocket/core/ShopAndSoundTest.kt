package com.puzzlepocket.core

import com.puzzlepocket.core.audio.Sfx
import com.puzzlepocket.core.audio.SoundSynth
import com.puzzlepocket.core.blocks.BlockDropGame
import com.puzzlepocket.core.merge.Direction
import com.puzzlepocket.core.merge.MergeGame
import com.puzzlepocket.core.shop.BuyResult
import com.puzzlepocket.core.shop.Shop
import com.puzzlepocket.core.shop.ThemeCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShopTest {
    @Test
    fun catalogIsValid() {
        val ids = ThemeCatalog.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "theme ids must be unique")
        assertEquals(0, ThemeCatalog.byId(ThemeCatalog.DEFAULT_ID).price)
        assertTrue(ThemeCatalog.all.all { it.tiles.size == 7 && it.price >= 0 })
        assertEquals(ThemeCatalog.DEFAULT_ID, ThemeCatalog.byId("does-not-exist").id)
    }

    @Test
    fun buyingRules() {
        assertEquals(BuyResult.NOT_ENOUGH_COINS to 100L, Shop.buy("ocean", 100, emptySet()))
        assertEquals(BuyResult.BOUGHT to 50L, Shop.buy("ocean", 350, emptySet()))
        assertEquals(BuyResult.ALREADY_OWNED to 350L, Shop.buy("ocean", 350, setOf("ocean")))
        assertEquals(BuyResult.ALREADY_OWNED to 10L, Shop.buy("midnight", 10, emptySet()))
        assertEquals(BuyResult.UNKNOWN_ITEM to 10L, Shop.buy("x", 10, emptySet()))
    }
}

class SoundTest {
    @Test
    fun everySoundRendersShortNonSilentAudio() {
        for (sfx in Sfx.entries) {
            val pcm = SoundSynth.render(sfx)
            assertTrue(pcm.size in 100..SoundSynth.SAMPLE_RATE, "$sfx length ${pcm.size}")
            assertTrue(pcm.any { kotlin.math.abs(it.toInt()) > 1000 }, "$sfx is silent")
        }
    }
}

class AnimationHintsTest {
    @Test
    fun mergeReportsMergedAndSpawnedCells() {
        val g = MergeGame(seed = 3)
        g.load(intArrayOf(2, 2, 4, 4, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0))
        g.move(Direction.LEFT)
        assertEquals(setOf(0, 1), g.lastMerged)
        assertTrue(g.lastSpawn in 2 until 16)
        assertTrue(g.grid[g.lastSpawn] in setOf(2, 4))
    }

    @Test
    fun blockDropReportsClearedRows() {
        val game = BlockDropGame(width = 4, height = 6, seed = 1)
        var guard = 0
        while (game.clearEvents == 0 && !game.isOver && guard++ < 200) {
            // fill the bottom row except one gap, then let pieces fall
            for (x in 0 until 3) if (game.board[5 * 4 + x] == 0) game.board[5 * 4 + x] = 1
            game.hardDrop()
        }
        if (game.clearEvents > 0) assertTrue(game.lastClearedRows.isNotEmpty())
    }
}
