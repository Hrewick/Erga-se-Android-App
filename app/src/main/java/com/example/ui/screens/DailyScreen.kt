package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.data.GameCatalog
import com.example.data.LootSource
import com.example.data.PlayerGameState
import com.example.data.StrArmFormulas
import com.example.data.WorkoutEngine
import com.example.ui.components.GlowProgressBar
import com.example.ui.components.SystemHeaderRow
import com.example.ui.components.SystemHeroBanner
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors

@Composable
fun DailyScreen(
    state: PlayerGameState,
    nowMs: Long,
    restSecondsLeft: Int?,
    restLabel: String,
    onToggleCheck: (Int) -> Unit,
    onRotateCycle: () -> Unit,
    onStartRest: (Int, String) -> Unit,
    onCancelRest: () -> Unit,
    onClaimDaily: () -> Unit,
    onTriggerPenalty: () -> Unit,
    onTogglePenaltyCheck: (Int) -> Unit,
    onCompletePenalty: () -> Unit,
    onActivateShadowAid: () -> Unit
) {
    val sys = LocalSystemColors.current
    val todayBr = BrasiliaTime.getDateString(nowMs)
    val countdown = BrasiliaTime.formatCountdown(BrasiliaTime.getSecondsUntilMidnight(nowMs))
    val rank = WorkoutEngine.getRank(state.level)
    val xpNeeded = WorkoutEngine.getXpNeeded(state.level)
    val xpPct = (state.xp.toFloat() / xpNeeded.coerceAtLeast(1)).coerceIn(0f, 1f)
    val rankLocked = state.level >= rank.maxLvl && state.promoProgress < rank.promoGoal && rank.id != "S"
    val workout = WorkoutEngine.generateDailyWorkout(state, todayBr)
    val eqSummary = WorkoutEngine.getActiveEquipmentSummary(state)
    val potionsOwned = state.consumables["potion"] ?: 0
    val mods = StrArmFormulas.computeStatusModifiers(state)
    val aidCompanion = if (state.strArm.shadowAidActive) {
        state.shadows.firstOrNull { it.equipped && it.id == state.strArm.activeCompanionShadowId }
            ?: state.shadows.firstOrNull { it.equipped }
    } else null
    val aidBonusPct = ClassRuneSystem.getShadowAidBonusPct(aidCompanion)
    val computedDailyXp = kotlin.math.round(250.0 * (1.0 + (mods.intPerXpBonusPct + aidBonusPct) / 100.0)).toInt()
    val allDailyChecked = state.dailyChecks.all { it }
    var showPenaltyConfirm by remember { mutableStateOf(false) }
    var showIncompleteDailyConfirm by remember { mutableStateOf(false) }

    if (showIncompleteDailyConfirm) {
        val checkedCount = state.dailyChecks.count { it }
        AlertDialog(
            onDismissRequest = { showIncompleteDailyConfirm = false },
            containerColor = sys.panelElevated,
            title = { Text("Exercícios pendentes", color = Color.White) },
            text = {
                Text(
                    "Você marcou $checkedCount de ${state.dailyChecks.size} exercícios da Missão Diária. Deseja concluir mesmo assim?",
                    style = MaterialTheme.typography.bodySmall,
                    color = sys.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showIncompleteDailyConfirm = false
                        onClaimDaily()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F))
                ) { Text("Concluir") }
            },
            dismissButton = {
                TextButton(onClick = { showIncompleteDailyConfirm = false }) {
                    Text("Voltar", color = sys.accent)
                }
            }
        )
    }

    if (showPenaltyConfirm) {
        AlertDialog(
            onDismissRequest = { showPenaltyConfirm = false },
            containerColor = sys.panelElevated,
            title = { Text("Registrar falha na missão?", color = Color.White) },
            text = {
                Text(
                    text = if (potionsOwned > 0) {
                        "Você possui $potionsOwned Poção(ões) de Recuperação. Ao confirmar, 1 Poção será consumida automaticamente para proteger sua sequência e evitar a Zona de Penalidade."
                    } else {
                        "Você não possui Poção de Recuperação. Confirmar ativará a Zona de Penalidade, zerará sua sequência e bloqueará a Loja, promoções e ataques ao Boss até concluir a punição."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = sys.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPenaltyConfirm = false
                        onTriggerPenalty()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (potionsOwned > 0) sys.gold else sys.danger,
                        contentColor = if (potionsOwned > 0) Color(0xFF221A00) else Color.White
                    )
                ) {
                    Text(if (potionsOwned > 0) "Usar Poção e Proteger" else "Entrar na Penalidade")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPenaltyConfirm = false }) {
                    Text("Cancelar", color = sys.accent)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SystemHeroBanner(
                imageRes = R.drawable.img_daily_banner_1798663141725,
                contentDescription = stringResource(R.string.cd_daily_banner),
                eyebrow = if (state.penaltyMode) "ZONA DE PENALIDADE" else "STR–ARM · SEMANA ${state.strArm.mesoWeek}",
                title = if (state.penaltyMode) "Punição Ativa" else "Missão Diária",
                subtitle = if (state.penaltyMode) {
                    "Conclua os 3 blocos para liberar sua progressão."
                } else {
                    workout.cycleLabel
                },
                icon = if (state.penaltyMode) Icons.Filled.Warning else Icons.Filled.FitnessCenter,
                badgeText = countdown,
                badgeIcon = Icons.Filled.Timer,
                accentColor = if (state.penaltyMode) sys.danger else sys.accent,
                badgeColor = if (state.penaltyMode) sys.danger else sys.gold,
                borderColor = if (state.penaltyMode) sys.danger.copy(alpha = 0.7f) else sys.accent.copy(alpha = 0.55f)
            )
        }

        if (state.penaltyMode) {
            item {
                val penaltyPlan = StrArmFormulas.buildPenaltyPlan(state)
                val rankIdx = StrArmFormulas.rankIdxFromLevel(state.level)
                val build = ClassRuneSystem.computeActiveBuildBonuses(state)
                val checks = List(3) { state.strArm.penaltyChecks.getOrElse(it) { false } }
                val allDone = checks.all { it }
                val doneCount = checks.count { it }
                val penaltyGold = 45 + rankIdx * 12 + StrArmFormulas.computeStatusModifiers(state).intQuestGoldBonus
                val dropOdds = ClassRuneSystem.formatDropSummary(LootSource.PENALTY, rankIdx, dropBonusPct = build.dropPct)
                val blocks = listOf(
                    penaltyPlan.locomotionTitle to penaltyPlan.locomotionDetail,
                    "2. Calistenia de resistência limpa" to penaltyPlan.calisthenicsBlock,
                    penaltyPlan.trunkTitle to penaltyPlan.trunkBlock
                )
                SystemWindowCard(
                    borderColor = sys.danger,
                    backgroundColor = sys.panel
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = sys.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "ZONA DE PENALIDADE · ${penaltyPlan.severity.label.uppercase()} (×${penaltyPlan.severityMult})",
                            style = MaterialTheme.typography.titleSmall,
                            color = sys.danger
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Marque os 3 blocos concluídos ($doneCount/3) para sair. Recompensa: +90 XP, +$penaltyGold G · $dropOdds",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFECACA)
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        blocks.forEachIndexed { idx, (title, detail) ->
                            val isDone = checks[idx]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDone) sys.success.copy(alpha = 0.14f) else sys.backgroundBottom,
                                border = BorderStroke(1.dp, if (isDone) sys.success else sys.danger.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onTogglePenaltyCheck(idx) }
                                    .testTag("penalty_block_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (isDone) "Concluído" else "Pendente",
                                        tint = if (isDone) sys.success else sys.danger,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(detail, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onCompletePenalty,
                        enabled = allDone,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = sys.danger,
                            disabledContainerColor = sys.danger.copy(alpha = 0.25f),
                            disabledContentColor = sys.textMuted
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("complete_penalty_button")
                    ) {
                        Text(
                            text = if (allDone) "Concluir Punição e Sair da Zona" else "Conclua os 3 blocos ($doneCount/3)",
                            color = if (allDone) Color.White else sys.textMuted
                        )
                    }
                }
            }
        }

        item {
            SystemWindowCard {
                SystemHeaderRow(
                    title = "[MISSÃO DIÁRIA: PREPARAÇÃO]",
                    badge = countdown
                )
                Text(
                    text = "Data Brasília: ${BrasiliaTime.getReadableDate(todayBr)} · Reset 00:00 BRT",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = sys.textMuted
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Nível ${state.level} (${rank.name})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "XP: ${state.xp} / $xpNeeded",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = sys.textPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                GlowProgressBar(progress = xpPct, color = sys.accent)

                if (rankLocked) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Trava de Rank ativa: conclua a promoção na aba Status para avançar além do Nível ${rank.maxLvl}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.gold
                    )
                }

                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = sys.backgroundBottom.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, sys.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${workout.cycleLabel} · ${workout.tierLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = sys.accent
                            )
                            Text(
                                text = workout.focusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = sys.textPrimary
                            )
                            Text(
                                text = "Equip.: $eqSummary · Sem drop de itens na Diária",
                                style = MaterialTheme.typography.bodySmall,
                                color = sys.textMuted
                            )
                        }
                        if (!state.dailyCompleted) {
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onRotateCycle,
                                border = BorderStroke(1.dp, sys.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("rotate_workout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Variar ciclo",
                                    tint = sys.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Companion Shadow summon bar during training (requires Necromante)
        val hasNecromancerDaily = ClassRuneSystem.hasNecromancer(state)
        val equippedCompanion = if (hasNecromancerDaily) {
            state.shadows.firstOrNull { it.equipped && it.id == state.strArm.activeCompanionShadowId }
                ?: state.shadows.firstOrNull { it.equipped }
        } else null
        if (equippedCompanion != null && !state.penaltyMode && !state.dailyCompleted) {
            item {
                val meta = GameCatalog.findShadowMeta(equippedCompanion.id)
                val manaUnlocked = ClassRuneSystem.isManaUnlocked(state)
                val curMana = ClassRuneSystem.getEffectiveCurrentMana(state, nowMs)
                val usesToday = ClassRuneSystem.getShadowUsesToday(state, todayBr)
                val maxUses = ClassRuneSystem.getMaxShadowUsesPerDay(state)
                val aidActive = state.strArm.shadowAidActive
                val bonusPct = ClassRuneSystem.getShadowAidBonusPct(equippedCompanion).toInt()
                SystemWindowCard(borderColor = if (aidActive) Color(0xFFC084FC) else sys.purple.copy(alpha = 0.55f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (aidActive) Color(0xFFC084FC) else sys.purple,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${meta?.name ?: "Sombra"} (Nv.${equippedCompanion.lvl}) · Companheira",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (aidActive) {
                                    "Ativa! +$bonusPct% XP e +60% XP p/ ela ao concluir."
                                } else {
                                    (if (manaUnlocked) "Mana $curMana · Custo ${ClassRuneSystem.SHADOW_USE_MANA_COST}" else "Grátis ($usesToday/$maxUses hoje)") +
                                        " · +$bonusPct% XP"
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = Color(0xFFD8B4FE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onActivateShadowAid,
                            enabled = !aidActive && usesToday < maxUses && (!manaUnlocked || curMana >= ClassRuneSystem.SHADOW_USE_MANA_COST),
                            border = BorderStroke(1.dp, if (aidActive) sys.success else Color(0xFFC084FC)),
                            modifier = Modifier.height(48.dp).testTag("daily_shadow_aid_button")
                        ) {
                            Text(
                                text = if (aidActive) "Ativa" else "Invocar",
                                color = if (aidActive) sys.success else Color(0xFFC084FC),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (restSecondsLeft != null) {
            item {
                SystemWindowCard(borderColor = sys.accent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RECUPERAÇÃO ATIVA",
                                style = MaterialTheme.typography.titleSmall,
                                color = sys.accent
                            )
                            Text(
                                text = restLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = sys.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${restSecondsLeft}s",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = onCancelRest,
                            border = BorderStroke(1.dp, sys.danger),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Parar", color = sys.danger)
                        }
                    }
                }
            }
        }

        itemsIndexed(workout.exercises, key = { _, ex -> ex.id }) { idx, ex ->
            val done = state.dailyChecks.getOrElse(idx) { false }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (done) sys.success.copy(alpha = 0.12f) else sys.panel,
                border = BorderStroke(
                    1.dp,
                    if (done) sys.success.copy(alpha = 0.7f) else sys.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleCheck(idx) }
                    .testTag("daily_exercise_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (done) "Concluído" else "Pendente",
                        tint = if (done) sys.success else sys.textMuted,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ex.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "${ex.detail} · Descanso ${ex.restSec}s",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = sys.textPrimary
                        )
                        Text(
                            text = "${ex.focus} · ${ex.equipmentTag}",
                            style = MaterialTheme.typography.bodySmall,
                            color = sys.accent
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = sys.panelElevated,
                        border = BorderStroke(1.dp, sys.border),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onStartRest(ex.restSec, ex.title) }
                            .testTag("rest_timer_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "Iniciar descanso",
                                tint = sys.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${ex.restSec}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = sys.accent
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (allDailyChecked) {
                            onClaimDaily()
                        } else {
                            showIncompleteDailyConfirm = true
                        }
                    },
                    enabled = !state.dailyCompleted && !state.penaltyMode,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sys.accent,
                        contentColor = Color(0xFF04111F),
                        disabledContainerColor = if (state.penaltyMode) sys.danger.copy(alpha = 0.22f) else sys.success.copy(alpha = 0.25f),
                        disabledContentColor = if (state.penaltyMode) sys.danger else sys.success
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("claim_daily_button")
                ) {
                    Text(
                        text = when {
                            state.dailyCompleted -> "Missão Concluída"
                            state.penaltyMode -> "Bloqueado na Penalidade"
                            else -> "Concluir Missão (+$computedDailyXp XP)"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!state.penaltyMode) {
                    OutlinedButton(
                        onClick = { showPenaltyConfirm = true },
                        border = BorderStroke(1.dp, sys.danger.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("simulate_penalty_button")
                    ) {
                        Text("Falhar", color = sys.danger, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
