package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BrasiliaTime
import com.example.data.ClassRuneSystem
import com.example.data.EquipSlot
import com.example.data.GameCatalog
import com.example.data.PlayerGameState
import com.example.data.StatKey
import com.example.data.StrArmFormulas
import com.example.data.WorkoutEngine
import com.example.ui.components.GlowProgressBar
import com.example.ui.components.SubTabSegmentedRow
import com.example.ui.components.SystemHeaderRow
import com.example.ui.components.SystemHeroBanner
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors

@Composable
fun StatusEquipScreen(
    state: PlayerGameState,
    nowMs: Long,
    onAllocateStat: (StatKey) -> Unit,
    onAllocateMana: () -> Unit,
    onAttemptPromotion: () -> Unit,
    onToggleEquipItem: (String) -> Unit,
    onSellItem: (String) -> Unit,
    onToggleShadow: (String) -> Unit,
    onSelectCompanionShadow: (String) -> Unit,
    onActivateShadowAid: () -> Unit,
    onToggleEquipRune: (String) -> Unit,
    onSellRune: (String) -> Unit,
    onStartClassTrial: () -> Unit,
    onStartHiddenClassTrial: (String?) -> Unit,
    onCompleteTrialRound: () -> Unit,
    onFailClassTrial: () -> Unit,
    onEquipNormalClass: (String) -> Unit,
    onEquipHiddenClass: (String) -> Unit
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        SubTabSegmentedRow(
            tabs = listOf("Status", "Equip. & Sombras"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )
        Spacer(Modifier.height(12.dp))

        if (subTab == 0) {
            StatusContent(
                state = state,
                nowMs = nowMs,
                onAllocateStat = onAllocateStat,
                onAllocateMana = onAllocateMana,
                onAttemptPromotion = onAttemptPromotion,
                onStartClassTrial = onStartClassTrial,
                onStartHiddenClassTrial = onStartHiddenClassTrial,
                onCompleteTrialRound = onCompleteTrialRound,
                onFailClassTrial = onFailClassTrial,
                onEquipNormalClass = onEquipNormalClass,
                onEquipHiddenClass = onEquipHiddenClass
            )
        } else {
            EquipAndShadowsContent(
                state = state,
                nowMs = nowMs,
                onToggleEquipItem = onToggleEquipItem,
                onSellItem = onSellItem,
                onToggleShadow = onToggleShadow,
                onSelectCompanionShadow = onSelectCompanionShadow,
                onActivateShadowAid = onActivateShadowAid,
                onToggleEquipRune = onToggleEquipRune,
                onSellRune = onSellRune
            )
        }
    }
}

@Composable
private fun StatusContent(
    state: PlayerGameState,
    nowMs: Long,
    onAllocateStat: (StatKey) -> Unit,
    onAllocateMana: () -> Unit,
    onAttemptPromotion: () -> Unit,
    onStartClassTrial: () -> Unit,
    onStartHiddenClassTrial: (String?) -> Unit,
    onCompleteTrialRound: () -> Unit,
    onFailClassTrial: () -> Unit,
    onEquipNormalClass: (String) -> Unit,
    onEquipHiddenClass: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val eff = WorkoutEngine.getEffectiveStats(state)
    val dominant = WorkoutEngine.getDominantStat(eff)
    val power = WorkoutEngine.getCombatPower(state)
    val rank = WorkoutEngine.getRank(state.level)
    val titleItem = GameCatalog.findItem(state.equipped.title)
    val mods = StrArmFormulas.computeStatusModifiers(state)
    val promoPct = (state.promoProgress.toFloat() / rank.promoGoal.coerceAtLeast(1)).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SystemHeroBanner(
                imageRes = R.drawable.img_status_banner_1798663140431,
                contentDescription = stringResource(R.string.cd_status_banner),
                eyebrow = "PERFIL DO CAÇADOR · ${rank.name.uppercase()}",
                title = "Janela de Status",
                subtitle = WorkoutEngine.getDominantFocusLabel(eff),
                icon = Icons.Filled.Bolt,
                badgeText = "${state.points} PTS",
                badgeIcon = Icons.Filled.Star,
                accentColor = sys.accent,
                badgeColor = sys.gold
            )
        }

        item {
            SystemWindowCard {
                SystemHeaderRow(
                    title = "[JANELA DE STATUS]",
                    badge = "PONTOS: ${state.points}",
                    badgeColor = sys.gold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryChip("Classe", state.hunterClass, sys.purple, Modifier.weight(1f))
                    SummaryChip("Título", titleItem?.name ?: "O Mais Fraco", sys.gold, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryChip("Sequência", "${state.streak} dias", Color.White, Modifier.weight(1f))
                    SummaryChip("Poder Total", power.toString(), sys.accent, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))

                // Minimalist 2x3 formula bonus grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BÔNUS ATIVOS (BASE + EQUIP.)",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = sys.textMuted
                    )
                    if (mods.deloadWarning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = null,
                                tint = sys.gold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "DELOAD",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = sys.gold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FormulaStatPill(
                            tag = "FOR",
                            value = "+${"%.1f".format(mods.strLoadBonusPct)}% carga",
                            accent = sys.accent,
                            modifier = Modifier.weight(1f)
                        )
                        FormulaStatPill(
                            tag = "AGI",
                            value = "-${mods.agiRestReductionSec}s desc",
                            accent = sys.accent,
                            modifier = Modifier.weight(1f)
                        )
                        FormulaStatPill(
                            tag = "VIT",
                            value = "-${mods.vitFatigueReductionPct.toInt()}% fad.",
                            accent = sys.success,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FormulaStatPill(
                            tag = "SEN",
                            value = "+${mods.senIsoBonusSec}s iso",
                            accent = sys.purple,
                            modifier = Modifier.weight(1f)
                        )
                        FormulaStatPill(
                            tag = "INT",
                            value = "+${mods.intDailyGoldBonus} G",
                            accent = sys.gold,
                            modifier = Modifier.weight(1f)
                        )
                        FormulaStatPill(
                            tag = "XP",
                            value = "+${mods.intPerXpBonusPct.toInt()}% bônus",
                            accent = sys.gold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        items(StatKey.entries) { key ->
            val isDominant = dominant == key
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDominant) sys.accent.copy(alpha = 0.11f) else sys.panel,
                border = BorderStroke(
                    1.dp,
                    if (isDominant) sys.accent.copy(alpha = 0.7f) else sys.border
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${key.label} (Base ${state.stats[key]})" + if (isDominant) " · Dominante" else "",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = key.desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = sys.textMuted
                        )
                    }
                    Text(
                        text = eff[key].toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = sys.accent
                    )
                    FilledTonalIconButton(
                        onClick = { onAllocateStat(key) },
                        enabled = state.points > 0 && !state.penaltyMode,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = sys.gold.copy(alpha = 0.18f),
                            contentColor = sys.gold
                        ),
                        modifier = Modifier.testTag("add_stat_${key.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Aumentar ${key.label}",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Extra purple MANA attribute slot (distinct styling, unlocked with Necromante / Monarca das Sombras)
        item {
            ManaAttributeSlotCard(
                state = state,
                nowMs = nowMs,
                onAllocateMana = onAllocateMana
            )
        }

        item {
            ClassChangeMissionCard(
                state = state,
                nowMs = nowMs,
                onStartClassTrial = onStartClassTrial,
                onStartHiddenClassTrial = onStartHiddenClassTrial,
                onCompleteTrialRound = onCompleteTrialRound,
                onFailClassTrial = onFailClassTrial,
                onEquipNormalClass = onEquipNormalClass,
                onEquipHiddenClass = onEquipHiddenClass
            )
        }

        item {
            SystemWindowCard(borderColor = sys.purple.copy(alpha = 0.7f)) {
                SystemHeaderRow(
                    title = "[PROMOÇÃO DE RANK]",
                    badge = rank.name.uppercase(),
                    badgeColor = sys.purple
                )
                Text(
                    text = rank.promoText,
                    style = MaterialTheme.typography.bodySmall,
                    color = sys.textPrimary
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Progresso de Desafios", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                    Text(
                        text = "${state.promoProgress} / ${rank.promoGoal}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = sys.purple
                    )
                }
                Spacer(Modifier.height(6.dp))
                GlowProgressBar(progress = promoPct, color = sys.purple)
                Spacer(Modifier.height(12.dp))
                val atRankCap = state.level >= rank.maxLvl
                val canPromote = rank.id != "S" && atRankCap && state.promoProgress >= rank.promoGoal && !state.penaltyMode
                Button(
                    onClick = onAttemptPromotion,
                    enabled = canPromote,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sys.purple,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rank_promote_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = when {
                            rank.id == "S" -> "Rank Máximo Alcançado"
                            !atRankCap -> "Alcance Nv. ${rank.maxLvl} (${state.level}/${rank.maxLvl})"
                            else -> "Solicitar Promoção"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryChip(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val sys = LocalSystemColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = sys.backgroundBottom.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, sys.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FormulaStatPill(
    tag: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val sys = LocalSystemColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = sys.backgroundBottom.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = tag,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = accent,
                maxLines = 1
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ManaAttributeSlotCard(
    state: PlayerGameState,
    nowMs: Long,
    onAllocateMana: () -> Unit
) {
    val sys = LocalSystemColors.current
    val unlocked = ClassRuneSystem.isManaUnlocked(state)
    val maxMana = ClassRuneSystem.getMaxMana(state)
    val curMana = ClassRuneSystem.getEffectiveCurrentMana(state, nowMs)
    val regenSec = ClassRuneSystem.getNextManaRegenSeconds(state, nowMs)
    val maxShadows = ClassRuneSystem.getMaxActiveShadows(state)
    val maxUses = ClassRuneSystem.getMaxShadowUsesPerDay(state)
    val purpleBright = Color(0xFFC084FC)
    val purpleDeep = Color(0xFF2E1065)
    val purpleDark = Color(0xFF140729)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.5.dp,
            color = if (unlocked) purpleBright.copy(alpha = 0.9f) else purpleBright.copy(alpha = 0.38f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mana_attribute_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            purpleDeep.copy(alpha = if (unlocked) 0.95f else 0.55f),
                            purpleDark.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (!unlocked) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = purpleBright.copy(alpha = 0.7f),
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MANA · ATRIBUTO OCULTO (BLOQUEADO)",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = purpleBright.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "Desbloqueie Necromante (100% na Prova Nv.40 ou Missão 30m Nv.50) para liberar o slot de MANA e ampliar seu Exército das Sombras.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE9D5FF).copy(alpha = 0.75f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = purpleBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "MANA (Extra +${state.strArm.manaStat})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF3E8FF)
                                )
                            }
                            Text(
                                text = "Carrega até $maxShadows sombras · Até $maxUses usos/dia" +
                                    if (regenSec > 0) " · +10 em ${BrasiliaTime.formatCountdown(regenSec)}" else " · Cheia",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD8B4FE)
                            )
                        }
                        Text(
                            text = "$maxMana",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = purpleBright
                        )
                        FilledTonalIconButton(
                            onClick = onAllocateMana,
                            enabled = state.points > 0 && !state.penaltyMode,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = purpleBright.copy(alpha = 0.28f),
                                contentColor = Color.White,
                                disabledContainerColor = purpleDeep.copy(alpha = 0.5f),
                                disabledContentColor = Color(0xFFD8B4FE).copy(alpha = 0.4f)
                            ),
                            modifier = Modifier.testTag("add_stat_mana")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Aumentar MANA (+10 Mana Máx)",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Energia Atual (custo: ${ClassRuneSystem.SHADOW_USE_MANA_COST}/uso)",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = Color(0xFFD8B4FE)
                        )
                        Text(
                            text = "$curMana / $maxMana",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = Color.White
                        )
                    }
                    GlowProgressBar(
                        progress = if (maxMana > 0) (curMana.toFloat() / maxMana.toFloat()).coerceIn(0f, 1f) else 0f,
                        color = purpleBright,
                        height = 8.dp
                    )
                    Text(
                        text = "+1 ponto de poder = +${ClassRuneSystem.MANA_PER_STAT_POINT} Mana Máx · Recarga: +10/30 min, +50% na Diária e +40 na Pedra de Mana.",
                        fontSize = 10.sp,
                        color = sys.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun EquipAndShadowsContent(
    state: PlayerGameState,
    nowMs: Long,
    onToggleEquipItem: (String) -> Unit,
    onSellItem: (String) -> Unit,
    onToggleShadow: (String) -> Unit,
    onSelectCompanionShadow: (String) -> Unit,
    onActivateShadowAid: () -> Unit,
    onToggleEquipRune: (String) -> Unit,
    onSellRune: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val todayBr = BrasiliaTime.getDateString(nowMs)
    val ownedGear = GameCatalog.ALL_GEAR.filter { state.inventory.contains(it.id) }
    val activeShadowsCount = state.shadows.count { it.equipped }
    val maxShadows = ClassRuneSystem.getMaxActiveShadows(state)
    val manaUnlocked = ClassRuneSystem.isManaUnlocked(state)
    val maxMana = ClassRuneSystem.getMaxMana(state)
    val curMana = ClassRuneSystem.getEffectiveCurrentMana(state, nowMs)
    val usesToday = ClassRuneSystem.getShadowUsesToday(state, todayBr)
    val maxUses = ClassRuneSystem.getMaxShadowUsesPerDay(state)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SystemHeroBanner(
                imageRes = R.drawable.img_equip_banner_1798663140869,
                contentDescription = stringResource(R.string.cd_equip_banner),
                eyebrow = "EXÉRCITO & RELÍQUIAS",
                title = "Equip. & Sombras",
                subtitle = "Bônus aplicados diretamente nas fórmulas de treino e recompensas.",
                icon = Icons.Filled.Shield,
                badgeText = "$activeShadowsCount/$maxShadows ATIVAS",
                accentColor = sys.purple,
                badgeColor = sys.purple
            )
        }

        item {
            SystemWindowCard {
                SystemHeaderRow(title = "[ARSENAL DO CAÇADOR]", badge = "4 SLOTS")
                val slots = EquipSlot.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    slots.forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSlots.forEach { slot ->
                                val item = GameCatalog.findItem(state.equipped[slot])
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (item != null) sys.purple.copy(alpha = 0.14f) else sys.backgroundBottom.copy(alpha = 0.7f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (item != null) sys.purple.copy(alpha = 0.8f) else sys.border
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = slot.label,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            color = sys.textMuted
                                        )
                                        Text(
                                            text = item?.name ?: "Vazio",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            RunesEquipSection(
                state = state,
                onToggleEquipRune = onToggleEquipRune,
                onSellRune = onSellRune
            )
        }

        item {
            Text(
                text = "Inventário (Loja & Drops de Chefes)",
                style = MaterialTheme.typography.titleSmall,
                color = sys.textMuted
            )
        }

        if (ownedGear.isEmpty()) {
            item {
                SystemWindowCard {
                    Text(
                        text = "Nenhum equipamento no inventário ainda. Visite a Loja ou vença Portais!",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textMuted
                    )
                }
            }
        } else {
            items(ownedGear, key = { it.id }) { item ->
                val isEquipped = item.slot != null && state.equipped[item.slot] == item.id
                val rarityColor = Color(item.rarity.colorHex)
                SystemWindowCard(borderColor = if (isEquipped) sys.purple else sys.border) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column {
                            Text(
                                text = "${item.slot?.label?.uppercase() ?: "ITEM"} · ${item.rarity.label.uppercase()}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = rarityColor
                            )
                            Text(item.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(item.desc, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isEquipped) {
                                OutlinedButton(
                                    onClick = { onToggleEquipItem(item.id) },
                                    border = BorderStroke(1.dp, sys.purple),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Equipado", color = sys.purple, fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = { onToggleEquipItem(item.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F)),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Equipar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = { onSellItem(item.id) },
                                border = BorderStroke(1.dp, sys.gold.copy(alpha = 0.7f)),
                                modifier = Modifier.height(48.dp).testTag("sell_inv_${item.id}")
                            ) {
                                Icon(Icons.Filled.Sell, contentDescription = null, tint = sys.gold, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("+${item.sellPrice} G", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = sys.gold)
                            }
                        }
                    }
                }
            }
        }

        item {
            SystemWindowCard(borderColor = sys.purple.copy(alpha = 0.72f)) {
                SystemHeaderRow(
                    title = "[EXÉRCITO DAS SOMBRAS]",
                    badge = "$activeShadowsCount/$maxShadows ATIVAS",
                    badgeColor = sys.purple
                )
                Text(
                    text = if (manaUnlocked) {
                        "Mana: $curMana/$maxMana · Usos hoje: $usesToday/$maxUses (custo ${ClassRuneSystem.SHADOW_USE_MANA_COST} Mana/ajuda). Selecione 1 Companheira equipada para ajudar nos treinos!"
                    } else {
                        "Sem Mana desbloqueada: limite de 1 sombra ativa e $usesToday/$maxUses usos/dia. Desbloqueie Necromante para liberar MANA!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD8B4FE)
                )
                if (state.shadows.any { it.equipped }) {
                    val comp = state.shadows.firstOrNull { it.equipped && it.id == state.strArm.activeCompanionShadowId }
                        ?: state.shadows.firstOrNull { it.equipped }
                    val compMeta = GameCatalog.findShadowMeta(comp?.id)
                    val aidActive = state.strArm.shadowAidActive
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onActivateShadowAid,
                        enabled = !aidActive && !state.penaltyMode && usesToday < maxUses && (!manaUnlocked || curMana >= ClassRuneSystem.SHADOW_USE_MANA_COST),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sys.purple,
                            contentColor = Color.White,
                            disabledContainerColor = if (aidActive) sys.success.copy(alpha = 0.22f) else sys.backgroundBottom.copy(alpha = 0.7f),
                            disabledContentColor = if (aidActive) sys.success else sys.textMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("activate_shadow_aid_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (aidActive) {
                                "Ajuda Ativa: ${compMeta?.name ?: "Sombra"} (+${ClassRuneSystem.getShadowAidBonusPct(comp).toInt()}% XP/Boss)"
                            } else {
                                "Invocar ${compMeta?.name ?: "Companheira"} " +
                                    if (manaUnlocked) "(-${ClassRuneSystem.SHADOW_USE_MANA_COST} Mana)" else "(1 uso grátis)"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (state.shadows.isEmpty()) {
                    Text(
                        text = "Vença Portais Vermelhos ou evolua ao Nível 15 para extrair suas primeiras sombras.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.purple.copy(alpha = 0.85f)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.shadows.forEach { sh ->
                            val meta = GameCatalog.findShadowMeta(sh.id)
                            val isCompanion = sh.equipped && sh.id == state.strArm.activeCompanionShadowId
                            val isMaxLvl = sh.lvl >= ClassRuneSystem.SHADOW_MAX_LEVEL
                            val xpNeeded = (sh.lvl * 100).coerceAtLeast(1)
                            val xpPct = if (isMaxLvl) 1f else (sh.xp.toFloat() / xpNeeded).coerceIn(0f, 1f)
                            val bonusVal = if (meta != null) ClassRuneSystem.getShadowBonusValue(meta, sh.lvl) else 4 + sh.lvl * 2
                            val allBoost = sh.lvl / 8
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCompanion) sys.purple.copy(alpha = 0.22f) else if (sh.equipped) sys.purple.copy(alpha = 0.12f) else sys.backgroundBottom.copy(alpha = 0.7f),
                                border = BorderStroke(if (isCompanion) 1.5.dp else 1.dp, if (isCompanion) Color(0xFFC084FC) else if (sh.equipped) sys.purple else sys.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column {
                                        Text(
                                            text = "${meta?.name ?: sh.id} · Nv.${sh.lvl}" +
                                                (if (isMaxLvl) " (MÁX)" else "") +
                                                (if (isCompanion) " · COMPANHEIRA" else ""),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "+$bonusVal ${meta?.bonusStat?.label ?: "FOR"}" +
                                                (if (allBoost > 0) " · +$allBoost todos" else "") +
                                                " · " + if (isMaxLvl) "Nível Máximo" else "XP ${sh.xp}/$xpNeeded",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                            color = Color(0xFFD8B4FE)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        GlowProgressBar(
                                            progress = xpPct,
                                            color = sys.purple,
                                            height = 6.dp
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onToggleShadow(sh.id) },
                                            border = BorderStroke(1.dp, if (sh.equipped) sys.purple else sys.border),
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text(
                                                text = if (sh.equipped) "Equipada" else "Equipar",
                                                color = if (sh.equipped) Color(0xFFD8B4FE) else Color.White,
                                                fontSize = 12.sp
                                            )
                                        }
                                        if (sh.equipped) {
                                            OutlinedButton(
                                                onClick = { onSelectCompanionShadow(sh.id) },
                                                border = BorderStroke(1.dp, if (isCompanion) sys.gold else sys.accent.copy(alpha = 0.6f)),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("companion_shadow_${sh.id}")
                                            ) {
                                                Text(
                                                    text = if (isCompanion) "★ Companheira" else "Usar no Treino",
                                                    color = if (isCompanion) sys.gold else sys.accent,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
