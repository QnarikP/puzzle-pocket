package com.puzzlepocket.core.shop

/**
 * A colour theme sold in the shop. Colours are ARGB longs (0xFFRRGGBB) so this stays pure Kotlin.
 * [tiles] is a 7-colour palette games use for pieces/balls/cards.
 */
data class ThemeSpec(
    val id: String,
    val name: String,
    val price: Int,
    val background: Long,
    val card: Long,
    val cardHigh: Long,
    val primary: Long,
    val accent: Long,
    val text: Long,
    val tiles: List<Long>,
)

object ThemeCatalog {
    const val DEFAULT_ID = "midnight"

    val all: List<ThemeSpec> = listOf(
        ThemeSpec("midnight", "Midnight", 0, 0xFF1B1F3B, 0xFF272C52, 0xFF343A6B, 0xFF8C9EFF, 0xFFFFD54F, 0xFFE8EAF6,
            listOf(0xFF4DD0E1, 0xFFFFD54F, 0xFFBA68C8, 0xFF81C784, 0xFFE57373, 0xFF64B5F6, 0xFFFFB74D)),
        ThemeSpec("ocean", "Deep Ocean", 300, 0xFF06283D, 0xFF0B3C5D, 0xFF145374, 0xFF4FC3F7, 0xFFFFCA28, 0xFFE1F5FE,
            listOf(0xFF26C6DA, 0xFFFFCA28, 0xFF7E57C2, 0xFF66BB6A, 0xFFEF5350, 0xFF29B6F6, 0xFFFFA726)),
        ThemeSpec("forest", "Forest Walk", 500, 0xFF1B2A1F, 0xFF27402D, 0xFF33563B, 0xFF9CCC65, 0xFFFFE082, 0xFFF1F8E9,
            listOf(0xFF80CBC4, 0xFFFFE082, 0xFFCE93D8, 0xFFAED581, 0xFFFF8A65, 0xFF81D4FA, 0xFFFFCC80)),
        ThemeSpec("sunset", "Sunset Glow", 800, 0xFF2D1B2E, 0xFF45283C, 0xFF5E3450, 0xFFFF8A65, 0xFFFFD180, 0xFFFFF3E0,
            listOf(0xFFFFAB91, 0xFFFFD180, 0xFFF48FB1, 0xFFC5E1A5, 0xFFEF5350, 0xFF9FA8DA, 0xFFFFB74D)),
        ThemeSpec("candy", "Candy Pop", 1200, 0xFF3A1E4A, 0xFF52306A, 0xFF6A3F88, 0xFFFF80AB, 0xFF80DEEA, 0xFFFCE4EC,
            listOf(0xFF80DEEA, 0xFFFFF59D, 0xFFEA80FC, 0xFFB9F6CA, 0xFFFF80AB, 0xFF82B1FF, 0xFFFFD180)),
        ThemeSpec("neon", "Neon Arcade", 2000, 0xFF0A0A12, 0xFF161626, 0xFF22223A, 0xFF00E5FF, 0xFFFF4081, 0xFFFFFFFF,
            listOf(0xFF00E5FF, 0xFFFFEA00, 0xFFD500F9, 0xFF76FF03, 0xFFFF1744, 0xFF2979FF, 0xFFFF9100)),
        ThemeSpec("paper", "Paper Light", 1500, 0xFFF5F1E8, 0xFFFFFFFF, 0xFFE8E2D4, 0xFF3D5AFE, 0xFFE65100, 0xFF212121,
            listOf(0xFF0097A7, 0xFFF9A825, 0xFF8E24AA, 0xFF43A047, 0xFFE53935, 0xFF1E88E5, 0xFFEF6C00)),
    )

    fun byId(id: String): ThemeSpec = all.firstOrNull { it.id == id } ?: all.first()
}

/** Result of a purchase attempt. */
enum class BuyResult { BOUGHT, ALREADY_OWNED, NOT_ENOUGH_COINS, UNKNOWN_ITEM }

/** Pure shop rules (the app stores the result). */
object Shop {
    /** Coins a player gets for watching an optional rewarded ad, and how many times per day. */
    const val AD_COINS = 50
    const val AD_COINS_PER_DAY = 3

    fun buy(themeId: String, coins: Long, owned: Set<String>): Pair<BuyResult, Long> {
        val theme = ThemeCatalog.all.firstOrNull { it.id == themeId } ?: return BuyResult.UNKNOWN_ITEM to coins
        if (themeId in owned || theme.price == 0) return BuyResult.ALREADY_OWNED to coins
        if (coins < theme.price) return BuyResult.NOT_ENOUGH_COINS to coins
        return BuyResult.BOUGHT to coins - theme.price
    }
}
