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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BrasiliaTime
import com.example.data.PlayerGameState
import com.example.data.WorkoutEngine
import com.example.ui.components.GlowProgressBar
import com.example.ui.components.SystemHeaderRow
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
    onCompletePenalty: () -> Unit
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.penaltyMode) {
            item {
                SystemWindowCard(
                    borderColor = sys.danger,
                    backgroundColor = Color(0xFF24090D)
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
                            text = "ZONA DE PENALIDADE ATIVA",
                            style = MaterialTheme.typography.titleSmall,
                            color = sys.danger
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Loja, promoções e ataques ao Boss estão bloqueados até concluir a punição de sobrevivência.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFECACA)
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF140507),
                        border = BorderStroke(1.dp, sys.danger.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Corrida / Polichinelos", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("4 km ou 250 Polichinelos contínuos", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                            Spacer(Modifier.height(6.dp))
                            Text("Circuito de Punição", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("50 Flexões + 50 Agachamentos + 2 min Prancha", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onCompletePenalty,
                        colors = ButtonDefaults.buttonColors(containerColor = sys.danger),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("complete_penalty_button")
                    ) {
                        Text("Concluir Punição e Sair da Zona", color = Color.White)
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
                                text = "Equip.: $eqSummary",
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
                                maxLines = 1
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
                            .clickable { onStartRest(ex.restSec, ex.title) }
                            .testTag("rest_timer_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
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
                    onClick = onClaimDaily,
                    enabled = !state.dailyCompleted,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sys.accent,
                        contentColor = Color(0xFF04111F),
                        disabledContainerColor = sys.success.copy(alpha = 0.25f),
                        disabledContentColor = sys.success
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("claim_daily_button")
                ) {
                    Text(
                        text = if (state.dailyCompleted) "Missão Concluída" else "Concluir Missão (+250 XP)",
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!state.penaltyMode) {
                    OutlinedButton(
                        onClick = onTriggerPenalty,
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
