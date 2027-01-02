package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BrasiliaTime
import com.example.data.CatalogItem
import com.example.data.ClassRuneSystem
import com.example.data.ConsumableId
import com.example.data.GameCatalog
import com.example.data.PlayerGameState
import com.example.data.RuneDef
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors

@Composable
fun ShopScreen(
    state: PlayerGameState,
    nowMs: Long,
    onBuyItem: (String) -> Unit,
    onUseConsumable: (ConsumableId) -> Unit,
    onSellConsumable: (String) -> Unit,
    onBuyRune: (String) -> Unit,
    onSellRune: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val consumables = GameCatalog.CATALOG_ITEMS.filter { it.category == "consumable" }
    val gear = GameCatalog.CATALOG_ITEMS.filter { it.category == "equipment" }
    val titles = GameCatalog.CATALOG_ITEMS.filter { it.category == "title" }
    val runes = ClassRuneSystem.RUNES
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_shop_banner_1798660577374)
    } else null
    val bannerBorder = if (state.penaltyMode) sys.danger.copy(alpha = 0.7f) else sys.gold.copy(alpha = 0.5f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, bannerBorder, RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_shop_banner_1798660577374,
                    contentDescription = stringResource(R.string.cd_shop_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to sys.backgroundBottom.copy(alpha = 0.94f),
                                0.58f to sys.backgroundBottom.copy(alpha = 0.78f),
                                1.0f to Color.Transparent
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                1.0f to sys.backgroundBottom.copy(alpha = 0.72f)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (state.penaltyMode) Icons.Filled.Lock else Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = if (state.penaltyMode) sys.danger else sys.gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (state.penaltyMode) "ACESSO RESTRITO" else "ARSENAL DO CAÇADOR",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                                color = if (state.penaltyMode) sys.danger else sys.accent
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = sys.backgroundBottom.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, sys.gold.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = sys.gold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${state.gold} G",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = sys.gold
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(0.72f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Loja do Sistema",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (state.penaltyMode) {
                                "Compras bloqueadas até concluir a Zona de Penalidade."
                            } else {
                                "Poções, relíquias e títulos para evoluir seus status."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.penaltyMode) sys.danger else sys.textPrimary.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        item {
            Text("CONSUMÍVEIS", style = MaterialTheme.typography.titleSmall, color = sys.accent)
        }
        items(consumables, key = { it.id }) { item ->
            ShopItemCard(state, nowMs, item, onBuyItem, onUseConsumable, onSellConsumable)
        }

        item {
            Text("EQUIPAMENTOS", style = MaterialTheme.typography.titleSmall, color = sys.accent)
        }
        items(gear, key = { it.id }) { item ->
            ShopItemCard(state, nowMs, item, onBuyItem, onUseConsumable, onSellConsumable)
        }

        item {
            Text("RUNAS (2 SLOTS)", style = MaterialTheme.typography.titleSmall, color = sys.gold)
        }
        items(runes, key = { it.id }) { rune ->
            ShopRuneCard(state, rune, onBuyRune, onSellRune)
        }

        item {
            Text("TÍTULOS (3 EXCLUSIVOS)", style = MaterialTheme.typography.titleSmall, color = sys.purple)
        }
        items(titles, key = { it.id }) { item ->
            ShopItemCard(state, nowMs, item, onBuyItem, onUseConsumable, onSellConsumable)
        }
    }
}

@Composable
private fun ShopRuneCard(
    state: PlayerGameState,
    rune: RuneDef,
    onBuyRune: (String) -> Unit,
    onSellRune: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val owned = rune.id in state.strArm.ownedRunes
    val canBuy = !owned && !state.penaltyMode && state.gold >= rune.price
    val rarityColor = Color(rune.rarity.colorHex)
    SystemWindowCard(borderColor = if (owned) rarityColor.copy(alpha = 0.65f) else sys.border) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RUNA · ${rune.rarity.label.uppercase()}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = rarityColor
                )
                Text(rune.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(rune.desc, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { onBuyRune(rune.id) },
                    enabled = canBuy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sys.gold.copy(alpha = 0.2f),
                        contentColor = sys.gold,
                        disabledContainerColor = if (owned) sys.success.copy(alpha = 0.14f) else sys.backgroundBottom.copy(alpha = 0.6f),
                        disabledContentColor = if (owned) sys.success else sys.textMuted
                    ),
                    border = BorderStroke(1.dp, if (canBuy) sys.gold.copy(alpha = 0.75f) else sys.border),
                    modifier = Modifier.height(48.dp).testTag("buy_${rune.id}")
                ) {
                    Text(
                        text = when {
                            owned -> "Obtida"
                            state.penaltyMode -> "Bloqueado"
                            else -> "${rune.price} G"
                        },
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
                if (owned) {
                    OutlinedButton(
                        onClick = { onSellRune(rune.id) },
                        border = BorderStroke(1.dp, sys.gold.copy(alpha = 0.65f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Vender +${rune.sellPrice}G", color = sys.gold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    state: PlayerGameState,
    nowMs: Long,
    item: CatalogItem,
    onBuyItem: (String) -> Unit,
    onUseConsumable: (ConsumableId) -> Unit,
    onSellConsumable: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val todayBr = BrasiliaTime.getDateString(nowMs)
    val portalOnCooldown = state.nextPortalUnlockTs > nowMs
    val isConsumable = item.category == "consumable"
    val owned = !isConsumable && state.inventory.contains(item.id)
    val qty = if (isConsumable) state.consumables[item.id] ?: 0 else 0
    val consumableEnum = ConsumableId.entries.firstOrNull { it.key == item.id }
    val portalLimitNote = when (consumableEnum) {
        ConsumableId.PORTAL_ACCELERATOR -> {
            val left = (ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY - ClassRuneSystem.getPortalAccelUsesToday(state, todayBr)).coerceAtLeast(0)
            "Usos hoje: $left/${ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY} restantes" +
                if (!portalOnCooldown) " · Sem espera ativa" else ""
        }
        ConsumableId.RIFT_KEY -> {
            val left = (ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY - ClassRuneSystem.getRiftKeyUsesToday(state, todayBr)).coerceAtLeast(0)
            "Usos hoje: $left/${ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY} restantes" +
                if (!portalOnCooldown) " · Sem espera ativa" else ""
        }
        else -> null
    }
    val canBuy = !owned && !state.penaltyMode && state.gold >= item.price
    val categoryBadge = item.slot?.label?.uppercase() ?: "CONSUMÍVEL"
    val buyBorderColor = when {
        canBuy -> sys.gold.copy(alpha = 0.75f)
        owned -> sys.success.copy(alpha = 0.45f)
        else -> sys.border
    }

    SystemWindowCard(
        borderColor = if (item.rarity == com.example.data.ItemRarity.LEGENDARY) Color(item.rarity.colorHex).copy(alpha = 0.72f) else sys.border
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$categoryBadge · ${item.rarity.label.uppercase()}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = Color(item.rarity.colorHex)
                )
                Text(
                    text = item.name + if (isConsumable && qty > 0) " (×$qty)" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(item.desc, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                if (portalLimitNote != null) {
                    Text(
                        text = portalLimitNote,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (portalOnCooldown) sys.accent else sys.textMuted
                    )
                }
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
                    val accelUsed = ClassRuneSystem.getPortalAccelUsesToday(state, todayBr)
                    val riftUsed = ClassRuneSystem.getRiftKeyUsesToday(state, todayBr)
                    val useEnabled = when (consumableEnum) {
                        ConsumableId.PORTAL_ACCELERATOR -> portalOnCooldown && accelUsed < ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY
                        ConsumableId.RIFT_KEY -> portalOnCooldown && riftUsed < ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY
                        ConsumableId.POTION -> state.penaltyMode
                        else -> true
                    }
                    val useLabel = when {
                        isAutoPotionOutsidePenalty -> "Auto-Proteção"
                        consumableEnum == ConsumableId.PORTAL_ACCELERATOR ->
                            if (!portalOnCooldown) "Sem espera" else "Usar (-30m)"
                        consumableEnum == ConsumableId.RIFT_KEY ->
                            if (!portalOnCooldown) "Sem espera" else "Abrir Agora"
                        else -> "Usar"
                    }
                    OutlinedButton(
                        onClick = { onUseConsumable(consumableEnum) },
                        enabled = useEnabled,
                        border = BorderStroke(
                            1.dp,
                            if (!useEnabled || isAutoPotionOutsidePenalty) sys.border else sys.success
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("use_${item.id}")
                    ) {
                        Text(
                            text = useLabel,
                            color = if (!useEnabled || isAutoPotionOutsidePenalty) sys.textMuted else sys.success,
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = { onSellConsumable(item.id) },
                        border = BorderStroke(1.dp, sys.gold.copy(alpha = 0.65f)),
                        modifier = Modifier.height(48.dp).testTag("sell_${item.id}")
                    ) {
                        Text("Vender +${item.sellPrice}G", color = sys.gold, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
