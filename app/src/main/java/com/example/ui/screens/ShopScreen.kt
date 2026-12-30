package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogItem
import com.example.data.ConsumableId
import com.example.data.GameCatalog
import com.example.data.PlayerGameState
import com.example.ui.components.SystemHeaderRow
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors

@Composable
fun ShopScreen(
    state: PlayerGameState,
    onBuyItem: (String) -> Unit,
    onUseConsumable: (ConsumableId) -> Unit
) {
    val sys = LocalSystemColors.current
    val consumables = GameCatalog.CATALOG_ITEMS.filter { it.category == "consumable" }
    val gear = GameCatalog.CATALOG_ITEMS.filter { it.category == "equipment" }
    val titles = GameCatalog.CATALOG_ITEMS.filter { it.category == "title" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SystemWindowCard {
                SystemHeaderRow(
                    title = "[LOJA DO SISTEMA]",
                    badge = "OURO: ${state.gold}",
                    badgeColor = sys.gold
                )
                if (state.penaltyMode) {
                    Text(
                        text = "Loja bloqueada durante a Zona de Penalidade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.danger
                    )
                } else {
                    Text(
                        text = "Invista seu Ouro em poções de recuperação, relíquias e títulos de soberano.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textMuted
                    )
                }
            }
        }

        item {
            Text("CONSUMÍVEIS", style = MaterialTheme.typography.titleSmall, color = sys.accent)
        }
        items(consumables, key = { it.id }) { item ->
            ShopItemCard(state, item, onBuyItem, onUseConsumable)
        }

        item {
            Text("EQUIPAMENTOS", style = MaterialTheme.typography.titleSmall, color = sys.accent)
        }
        items(gear, key = { it.id }) { item ->
            ShopItemCard(state, item, onBuyItem, onUseConsumable)
        }

        item {
            Text("TÍTULOS", style = MaterialTheme.typography.titleSmall, color = sys.purple)
        }
        items(titles, key = { it.id }) { item ->
            ShopItemCard(state, item, onBuyItem, onUseConsumable)
        }
    }
}

@Composable
private fun ShopItemCard(
    state: PlayerGameState,
    item: CatalogItem,
    onBuyItem: (String) -> Unit,
    onUseConsumable: (ConsumableId) -> Unit
) {
    val sys = LocalSystemColors.current
    val isConsumable = item.category == "consumable"
    val owned = !isConsumable && state.inventory.contains(item.id)
    val qty = if (isConsumable) state.consumables[item.id] ?: 0 else 0
    val consumableEnum = ConsumableId.entries.firstOrNull { it.key == item.id }
    val canBuy = !owned && !state.penaltyMode && state.gold >= item.price
    val categoryBadge = item.slot?.label?.uppercase() ?: "CONSUMÍVEL"
    val buyBorderColor = when {
        canBuy -> sys.gold.copy(alpha = 0.75f)
        owned -> sys.success.copy(alpha = 0.45f)
        else -> sys.border
    }

    SystemWindowCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryBadge,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (item.category == "title") sys.purple else sys.accent
                )
                Text(
                    text = item.name + if (isConsumable && qty > 0) " (×$qty)" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(item.desc, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
            }
            Spacer(Modifier.width(8.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Button(
                    onClick = { onBuyItem(item.id) },
                    enabled = canBuy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sys.gold.copy(alpha = 0.2f),
                        contentColor = sys.gold,
                        disabledContainerColor = if (owned) sys.success.copy(alpha = 0.14f) else sys.backgroundBottom.copy(alpha = 0.6f),
                        disabledContentColor = if (owned) sys.success else sys.textMuted
                    ),
                    border = BorderStroke(1.dp, buyBorderColor),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buy_${item.id}")
                ) {
                    Text(
                        text = when {
                            owned -> "Obtido"
                            state.penaltyMode -> "Bloqueado"
                            else -> "${item.price} G"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                if (isConsumable && qty > 0 && consumableEnum != null) {
                    val isAutoPotionOutsidePenalty = consumableEnum == ConsumableId.POTION && !state.penaltyMode
                    OutlinedButton(
                        onClick = { onUseConsumable(consumableEnum) },
                        border = BorderStroke(
                            1.dp,
                            if (isAutoPotionOutsidePenalty) sys.border else sys.success
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            text = if (isAutoPotionOutsidePenalty) "Auto-Proteção" else "Usar",
                            color = if (isAutoPotionOutsidePenalty) sys.textMuted else sys.success,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
