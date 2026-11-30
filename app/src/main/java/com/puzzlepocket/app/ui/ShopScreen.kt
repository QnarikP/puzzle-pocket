package com.puzzlepocket.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.puzzlepocket.app.AppServices
import com.puzzlepocket.app.ui.common.GameScaffold
import com.puzzlepocket.app.ui.common.popOnChange
import com.puzzlepocket.app.ui.common.shakeOnChange
import com.puzzlepocket.core.audio.Sfx
import com.puzzlepocket.core.shop.BuyResult
import com.puzzlepocket.core.shop.Shop
import com.puzzlepocket.core.shop.ThemeCatalog
import com.puzzlepocket.core.shop.ThemeSpec

/** Colour themes bought with coins (earned by playing). Real-money items come later via Play Billing. */
@Composable
fun ShopScreen(services: AppServices, onBack: () -> Unit) {
    val progress by services.store.state.collectAsState()
    val rewardedReady by services.ads.rewardedReady.collectAsState()
    var message by remember { mutableStateOf<String?>(null) }
    var coinPop by remember { mutableStateOf(0) }
    var failShake by remember { mutableStateOf(0) }

    GameScaffold(title = "Shop", onBack = onBack) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "● ${progress.coins} coins",
                    fontSize = 24.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.popOnChange(coinPop, from = 1.3f).shakeOnChange(failShake),
                )
            }
            Text("Every point you earn in a game is also a coin.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            val left = services.store.adCoinsLeftToday()
            if (rewardedReady && left > 0) {
                OutlinedButton(
                    onClick = {
                        services.ads.showRewarded {
                            if (services.store.claimAdCoins()) {
                                services.sfx(Sfx.COIN); coinPop++
                                message = "+${Shop.AD_COINS} coins!"
                            }
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp),
                ) { Text("▶ Watch an ad: +${Shop.AD_COINS} coins ($left left today)") }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp)) }
            Spacer(Modifier.height(16.dp))
            Text("Color themes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            ThemeCatalog.all.forEach { theme ->
                ThemeRow(
                    theme = theme,
                    owned = theme.id in progress.ownedThemes || theme.price == 0,
                    selected = theme.id == progress.themeId,
                    canAfford = progress.coins >= theme.price,
                    onBuy = {
                        when (services.store.buyTheme(theme.id)) {
                            BuyResult.BOUGHT -> { services.sfx(Sfx.BUY); coinPop++; message = "${theme.name} unlocked and applied!" }
                            BuyResult.NOT_ENOUGH_COINS -> { services.sfx(Sfx.ERROR); failShake++; message = "You need ${theme.price - progress.coins} more coins." }
                            else -> Unit
                        }
                    },
                    onUse = { services.store.selectTheme(theme.id); services.sfx(Sfx.TAP) },
                )
            }
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Remove ads", fontWeight = FontWeight.Bold)
                    Text("One-time purchase. Coming soon.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ThemeRow(theme: ThemeSpec, owned: Boolean, selected: Boolean, canAfford: Boolean, onBuy: () -> Unit, onUse: () -> Unit) {
    val border by animateColorAsState(if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent, label = "sel")
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(theme.card)),
        border = BorderStroke(3.dp, border),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        Row(Modifier.background(Color(theme.background).copy(alpha = 0.6f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(theme.name, fontWeight = FontWeight.Bold, color = Color(theme.text))
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (listOf(theme.primary, theme.accent) + theme.tiles.take(5)).forEach {
                        Box(Modifier.size(18.dp).background(Color(it), CircleShape))
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            when {
                selected -> Text("In use ✓", color = Color(theme.accent), fontWeight = FontWeight.Bold)
                owned -> OutlinedButton(onClick = onUse) { Text("Use", color = Color(theme.text)) }
                else -> Button(
                    onClick = onBuy,
                    shape = RoundedCornerShape(12.dp),
                    // still enabled when too expensive, so the player gets a clear "need more coins" message
                    colors = if (canAfford) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColors(containerColor = Color.Gray),
                ) { Text("● ${theme.price}") }
            }
        }
    }
}
