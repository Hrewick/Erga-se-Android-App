package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BrasiliaTime
import com.example.data.ClassRuneSystem
import com.example.data.PlayerGameState
import com.example.ui.components.GlowProgressBar
import com.example.ui.components.SystemHeaderRow
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors
import kotlin.math.ceil

@Composable
fun ClassChangeMissionCard(
    state: PlayerGameState,
    nowMs: Long,
    onStartClassTrial: () -> Unit,
    onStartHiddenClassTrial: (String?) -> Unit,
    onCompleteTrialRound: () -> Unit,
    onFailClassTrial: () -> Unit,
    onEquipNormalClass: (String) -> Unit,
    onEquipHiddenClass: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val sa = state.strArm
    val activeTrial = sa.activeClassTrial
    val cdRemMs = (sa.classTrialCooldownUntilMs - nowMs).coerceAtLeast(0L)
    val normalUnlocked = state.level >= ClassRuneSystem.NORMAL_CLASS_UNLOCK_LEVEL
    val hasNecro = ClassRuneSystem.hasNecromancer(state)
    val hasMonarch = ClassRuneSystem.hasMonarch(state)
    val necroTrialEligible = !hasNecro && state.level >= ClassRuneSystem.HIDDEN_CLASS_FALLBACK_LEVEL
    val monarchTrialEligible = hasNecro && !hasMonarch && state.level >= ClassRuneSystem.MONARCH_EVOLUTION_LEVEL

    SystemWindowCard(borderColor = if (activeTrial != null || monarchTrialEligible) sys.gold else if (necroTrialEligible) sys.purple else sys.accent.copy(alpha = 0.65f)) {
        SystemHeaderRow(
            title = when (activeTrial?.trialKind) {
                "monarch" -> "[EVOLUÇÃO: MONARCA DAS SOMBRAS]"
                "necromancer" -> "[MISSÃO OCULTA: NECROMANTE]"
                else -> "[MUDANÇA DE CLASSE]"
            },
            badge = when {
                activeTrial != null -> "EM ANDAMENTO"
                !normalUnlocked -> "REQ. NV. 40"
                hasMonarch -> "MONARCA ATIVO"
                monarchTrialEligible -> "EVOLUÇÃO NV.100"
                necroTrialEligible -> "NECROMANTE NV.50"
                hasNecro -> "MANA LIBERADA"
                else -> "NV. 40+"
            },
            badgeColor = if (activeTrial != null || monarchTrialEligible || hasMonarch) sys.gold else if (necroTrialEligible || hasNecro) sys.purple else sys.accent
        )

        if (activeTrial != null) {
            val remSec = ((activeTrial.deadlineMs - nowMs) / 1000L).toInt().coerceAtLeast(0)
            val pct = (activeTrial.earnedPoints.toFloat() / activeTrial.maxPoints.coerceAtLeast(1)).coerceIn(0f, 1f)
            val curRound = activeTrial.rounds.getOrNull(activeTrial.currentRoundIdx)
            val isStrengthPhase = curRound?.phase == "STRENGTH"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = if (remSec < 180) sys.danger else sys.gold, modifier = Modifier.size(18.dp))
                    Text(
                        text = BrasiliaTime.formatCountdown(remSec),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (remSec < 180) sys.danger else sys.gold
                    )
                }
                Text(
                    text = "${activeTrial.earnedPoints}/${activeTrial.maxPoints} pts · R${activeTrial.currentRoundIdx + 1}/${activeTrial.rounds.size}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = sys.accent
                )
            }
            Spacer(Modifier.height(6.dp))
            GlowProgressBar(progress = pct, color = if (isStrengthPhase) sys.danger else sys.accent)
            Spacer(Modifier.height(6.dp))
            Text(
                text = when (activeTrial.trialKind) {
                    "monarch" -> "Prova Suprema (30 min) · Meta: ${activeTrial.passThresholdPct}% para evoluir ao Monarca das Sombras"
                    "necromancer" -> "Prova Oculta (30 min) · Meta: ${activeTrial.passThresholdPct}% para desbloquear Necromante e MANA"
                    else -> "Meta 100 pts (100%): libera Necromante + MANA direto!"
                },
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = sys.textMuted
            )
            Spacer(Modifier.height(10.dp))

            if (curRound != null) {
                val blockLabel = if (activeTrial.trialKind == "normal") "10 MIN" else "15 MIN"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = sys.backgroundBottom.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, if (isStrengthPhase) sys.danger.copy(alpha = 0.6f) else sys.accent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isStrengthPhase) "BLOCO 1 ($blockLabel) · FORÇA" else "BLOCO 2 ($blockLabel) · RESISTÊNCIA",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isStrengthPhase) sys.danger else sys.accent
                        )
                        Text(curRound.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(curRound.detail, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCompleteTrialRound,
                        colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("complete_class_round_button")
                    ) {
                        Text("Concluir Round (+${curRound.pointsReward} pts)", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onFailClassTrial,
                        border = BorderStroke(1.dp, sys.danger),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("fail_class_trial_button")
                    ) {
                        Text("Desistir", color = sys.danger)
                    }
                }
            }
        } else {
            if (!normalUnlocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = sys.textMuted, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Prova de 20 min contínuos (10 min Força + 10 min Resistência) libera no Nível 40.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textMuted
                    )
                }
            } else {
                Text(
                    text = "Prova de 20 min sem pausa (10 min Força + 10 min Resistência). Mínimos: Curandeiro 50 · Tanque 62 · Atirador 72 · Lutador 82 · Mago 90 · Assassino 95. Fazer 100 pts libera Necromante + MANA na hora!",
                    style = MaterialTheme.typography.bodySmall,
                    color = sys.textPrimary
                )
                if (cdRemMs > 0L) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Intervalo após penalidade: ${ceil(cdRemMs / 60000.0).toInt()} min",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = sys.danger
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onStartClassTrial,
                    enabled = !state.penaltyMode && cdRemMs <= 0L,
                    colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_class_trial_button")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Iniciar Prova de Classe (20 min)", fontWeight = FontWeight.Bold)
                }
            }

            // Hidden Class Evolution Path: Necromante (Lv.50, 30m) -> Monarca das Sombras (Lv.100, 30m)
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = sys.purple.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, (if (monarchTrialEligible) sys.gold else sys.purple).copy(alpha = 0.78f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = if (hasNecro || necroTrialEligible) Icons.Filled.AutoAwesome else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (monarchTrialEligible || hasMonarch) sys.gold else Color(0xFFC084FC),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                hasMonarch -> "EVOLUÇÃO COMPLETA · MONARCA DAS SOMBRAS"
                                monarchTrialEligible -> "EVOLUÇÃO DISPONÍVEL (NV.100 · 30 MIN)"
                                hasNecro -> "NECROMANTE ATIVO · EVOLUÇÃO NO NV.100"
                                necroTrialEligible -> "MISSÃO OCULTA: NECROMANTE (NV.50 · 30 MIN)"
                                else -> "EVOLUÇÃO OCULTA (NV.50 → NV.100)"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (monarchTrialEligible || hasMonarch) sys.gold else Color(0xFFC084FC)
                        )
                    }
                    Text(
                        text = when {
                            hasMonarch -> "Você atingiu o auge: +3 em todos os atributos, +60 Mana Máx extra e poder total das Sombras!"
                            hasNecro -> "Sua MANA está liberada! Ao chegar no Nível 100, enfrente a prova extrema de 30 min (meta 90%) para evoluir ao Monarca das Sombras."
                            necroTrialEligible -> "Você não fez 100% no Nv.40, então esta prova mais difícil de 30 min (12 rounds, meta 85%) desbloqueia Necromante e a MANA!"
                            else -> "100% na prova do Nv.40 libera Necromante direto. Caso contrário, libera uma prova de 30 min no Nv.50. No Nv.100: upgrade para Monarca das Sombras!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textPrimary
                    )
                    if (necroTrialEligible || monarchTrialEligible) {
                        if (cdRemMs > 0L) {
                            Text(
                                text = "Intervalo após penalidade: ${ceil(cdRemMs / 60000.0).toInt()} min",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = sys.danger
                            )
                        }
                    }
                    if (necroTrialEligible) {
                        Button(
                            onClick = { onStartHiddenClassTrial("necromancer") },
                            enabled = !state.penaltyMode && cdRemMs <= 0L,
                            colors = ButtonDefaults.buttonColors(containerColor = sys.purple, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_necromancer_trial_button")
                        ) {
                            Text("Iniciar Prova de Necromante (30 min)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    } else if (monarchTrialEligible) {
                        Button(
                            onClick = { onStartHiddenClassTrial("shadow_monarch") },
                            enabled = !state.penaltyMode && cdRemMs <= 0L,
                            colors = ButtonDefaults.buttonColors(containerColor = sys.gold, contentColor = Color(0xFF221A00)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("start_monarch_trial_button")
                        ) {
                            Text("Iniciar Evolução: Monarca das Sombras (30 min)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Equipped & Unlocked Normal / Hidden Classes selector
        val unlockedNormals = ClassRuneSystem.NORMAL_CLASSES.filter { it.id in sa.unlockedClasses }
        val unlockedHiddens = ClassRuneSystem.HIDDEN_CLASSES.filter { it.id in sa.unlockedClasses }
        if (unlockedNormals.isNotEmpty() || unlockedHiddens.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            if (unlockedNormals.isNotEmpty()) {
                Text("CLASSES NORMAIS (1 ativa)", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = sys.textMuted)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    unlockedNormals.forEach { cls ->
                        val active = sa.activeNormalClass == cls.id
                        ClassSelectorRow(
                            title = cls.name,
                            subtitle = cls.desc,
                            active = active,
                            accent = sys.accent,
                            onClick = { onEquipNormalClass(cls.id) }
                        )
                    }
                }
            }
            if (unlockedHiddens.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("CLASSES EXCLUSIVAS (1 ativa simultânea)", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = sys.purple)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    unlockedHiddens.forEach { cls ->
                        val active = sa.activeHiddenClass == cls.id
                        ClassSelectorRow(
                            title = cls.name,
                            subtitle = cls.desc,
                            active = active,
                            accent = sys.purple,
                            onClick = { onEquipHiddenClass(cls.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassSelectorRow(
    title: String,
    subtitle: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val sys = LocalSystemColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) accent.copy(alpha = 0.16f) else sys.backgroundBottom.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (active) accent else sys.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = sys.textMuted, fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = onClick,
                border = BorderStroke(1.dp, if (active) accent else sys.border),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (active) "Ativa" else "Equipar", color = if (active) accent else Color.White, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun RunesEquipSection(
    state: PlayerGameState,
    onToggleEquipRune: (String) -> Unit,
    onSellRune: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val owned = ClassRuneSystem.RUNES.filter { it.id in state.strArm.ownedRunes }
    val equippedCount = state.strArm.equippedRunes.size

    SystemWindowCard(borderColor = sys.accent.copy(alpha = 0.55f)) {
        SystemHeaderRow(
            title = "[RUNAS EQUIPÁVEIS]",
            badge = "$equippedCount/2 ATIVAS",
            badgeColor = sys.accent
        )
        Text(
            text = "Equipe até 2 Runas simultaneamente. Adquira na Loja ou encontre como drop em Portais e Castelo.",
            style = MaterialTheme.typography.bodySmall,
            color = sys.textMuted
        )
        Spacer(Modifier.height(8.dp))
        if (owned.isEmpty()) {
            Text(
                text = "Nenhuma runa obtida ainda. Visite a Loja ou conclua Portais!",
                style = MaterialTheme.typography.bodySmall,
                color = sys.accent.copy(alpha = 0.85f)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                owned.forEach { rune ->
                    val isEq = rune.id in state.strArm.equippedRunes
                    val rarityColor = Color(rune.rarity.colorHex)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isEq) rarityColor.copy(alpha = 0.14f) else sys.backgroundBottom.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, if (isEq) rarityColor else sys.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(rune.name, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f))
                                Text(rune.rarity.label.uppercase(), fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = rarityColor)
                            }
                            Text(rune.desc, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleEquipRune(rune.id) },
                                    border = BorderStroke(1.dp, if (isEq) rarityColor else sys.accent),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(if (isEq) "Equipada" else "Equipar", color = if (isEq) rarityColor else sys.accent, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onSellRune(rune.id) },
                                    border = BorderStroke(1.dp, sys.gold.copy(alpha = 0.7f)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Sell, contentDescription = null, tint = sys.gold, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+${rune.sellPrice} G", fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = sys.gold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
