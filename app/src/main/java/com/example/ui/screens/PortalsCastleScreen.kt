package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BrasiliaTime
import com.example.data.ClassRuneSystem
import com.example.data.ConsumableId
import com.example.data.GameCatalog
import com.example.data.LootSource
import com.example.data.PlayerGameState
import com.example.data.PortalTemplate
import com.example.data.StrArmFormulas
import com.example.data.WorkoutEngine
import com.example.ui.components.SubTabSegmentedRow
import com.example.ui.components.SystemHeaderRow
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors
import kotlin.math.ceil

@Composable
fun PortalsCastleScreen(
    state: PlayerGameState,
    nowMs: Long,
    onEnterPortal: (PortalTemplate, Boolean, Double) -> Unit,
    onTogglePortalCheck: (Int) -> Unit,
    onCompletePortal: () -> Unit,
    onAbandonPortal: () -> Unit,
    onConquerCastleFloor: () -> Unit,
    onUseConsumable: (ConsumableId) -> Unit,
    onActivateShadowAid: () -> Unit
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) }
    var diffMult by rememberSaveable { mutableDoubleStateOf(1.0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        SubTabSegmentedRow(
            tabs = listOf("Portais", "Castelo Demoníaco"),
            selectedIndex = subTab,
            onSelect = { subTab = it }
        )
        Spacer(Modifier.height(12.dp))

        if (subTab == 0) {
            PortalsContent(
                state = state,
                nowMs = nowMs,
                diffMult = diffMult,
                onChangeDiff = { diffMult = it },
                onEnterPortal = onEnterPortal,
                onTogglePortalCheck = onTogglePortalCheck,
                onCompletePortal = onCompletePortal,
                onAbandonPortal = onAbandonPortal,
                onUseConsumable = onUseConsumable,
                onActivateShadowAid = onActivateShadowAid
            )
        } else {
            CastleContent(
                state = state,
                nowMs = nowMs,
                onConquerCastleFloor = onConquerCastleFloor,
                onActivateShadowAid = onActivateShadowAid
            )
        }
    }
}

@Composable
private fun PortalsContent(
    state: PlayerGameState,
    nowMs: Long,
    diffMult: Double,
    onChangeDiff: (Double) -> Unit,
    onEnterPortal: (PortalTemplate, Boolean, Double) -> Unit,
    onTogglePortalCheck: (Int) -> Unit,
    onCompletePortal: () -> Unit,
    onAbandonPortal: () -> Unit,
    onUseConsumable: (ConsumableId) -> Unit,
    onActivateShadowAid: () -> Unit
) {
    val sys = LocalSystemColors.current
    val rank = WorkoutEngine.getRank(state.level)
    val cdRemMs = (state.nextPortalUnlockTs - nowMs).coerceAtLeast(0L)
    val cdLabel = when {
        cdRemMs in 1L..59_999L -> "Intervalo: ${ceil(cdRemMs / 1000.0).toInt()}s"
        cdRemMs > 0L -> "Intervalo: ${ceil(cdRemMs / 60000.0).toInt()} min"
        else -> "Pronto · Espera padrão: 1h"
    }
    val active = state.activePortal
    var showIncompleteConfirm by remember { mutableStateOf(false) }

    if (showIncompleteConfirm && active != null) {
        val checkedCount = active.checks.count { it }
        AlertDialog(
            onDismissRequest = { showIncompleteConfirm = false },
            containerColor = sys.panelElevated,
            title = { Text("Tarefas pendentes no portal", color = Color.White) },
            text = {
                Text(
                    "Você marcou $checkedCount de ${active.tasks.size} tarefas. Deseja concluir o portal mesmo assim?",
                    style = MaterialTheme.typography.bodySmall,
                    color = sys.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showIncompleteConfirm = false
                        onCompletePortal()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F))
                ) { Text("Concluir") }
            },
            dismissButton = {
                TextButton(onClick = { showIncompleteConfirm = false }) {
                    Text("Voltar", color = sys.accent)
                }
            }
        )
    }

    val idx1 = state.portalRotation % GameCatalog.PORTAL_TEMPLATES.size
    val idx2 = (state.portalRotation + 1) % GameCatalog.PORTAL_TEMPLATES.size
    val redIdx = state.redPortalRotation % GameCatalog.RED_PORTAL_TEMPLATES.size

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_portal_rift_1798648804518)
    } else null

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7f)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_portal_rift_1798648804518,
                    contentDescription = stringResource(R.string.cd_portal_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, sys.backgroundBottom.copy(alpha = 0.88f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "FENDAS DIMENSIONAIS · ${rank.name.uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = sys.accent
                    )
                    Text(
                        text = cdLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }
        }

        val hasNecromancer = ClassRuneSystem.hasNecromancer(state)
        val equippedCompanion = if (hasNecromancer) {
            state.shadows.firstOrNull { it.equipped && it.id == state.strArm.activeCompanionShadowId }
                ?: state.shadows.firstOrNull { it.equipped }
        } else null
        if (equippedCompanion != null && !state.penaltyMode) {
            item {
                PortalShadowAidRow(state, nowMs, equippedCompanion, onActivateShadowAid)
            }
        }

        if (active != null) {
            item {
                val accentColor = if (active.redPortal) sys.danger else sys.accent
                val remSec = ((active.deadlineMs - nowMs) / 1000L).toInt()
                val deadlineText = if (remSec > 0) "Prazo: ${BrasiliaTime.formatCountdown(remSec)}" else "PRAZO EXPIRADO"
                val doneCount = active.checks.count { it }
                SystemWindowCard(borderColor = accentColor) {
                    SystemHeaderRow(
                        title = if (active.redPortal) "[PORTAL VERMELHO ATIVO]" else "[PORTAL ATIVO]",
                        badge = "${active.rewardXp} XP",
                        badgeColor = accentColor
                    )
                    Text(active.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        text = "Chefe: ${active.boss} · $doneCount/${active.tasks.size} tarefas",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textMuted
                    )
                    Text(
                        text = deadlineText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (remSec in 1..600) sys.gold else if (remSec <= 0) sys.danger else sys.accent
                    )
                    Spacer(Modifier.height(10.dp))
                    active.tasks.forEachIndexed { idx, task ->
                        val checked = active.checks.getOrElse(idx) { false }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (checked) sys.success.copy(alpha = 0.14f) else sys.backgroundBottom.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (checked) sys.success else sys.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .heightIn(min = 48.dp)
                                .clickable { onTogglePortalCheck(idx) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (checked) sys.success else sys.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(task, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (active.checks.all { it } || remSec <= 0) {
                                    onCompletePortal()
                                } else {
                                    showIncompleteConfirm = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = if (active.redPortal) Color.White else Color(0xFF04111F)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("complete_portal_button")
                        ) {
                            Text(if (remSec <= 0) "Fechar Portal" else "Concluir Portal", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onAbandonPortal,
                            border = BorderStroke(1.dp, sys.danger),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Recuar", color = sys.danger)
                        }
                    }
                }
            }
        } else {
            if (cdRemMs > 0L) {
                item {
                    val todayBr = BrasiliaTime.getDateString(nowMs)
                    val accelQty = state.consumables[ConsumableId.PORTAL_ACCELERATOR.key] ?: 0
                    val riftQty = state.consumables[ConsumableId.RIFT_KEY.key] ?: 0
                    val accelUsed = ClassRuneSystem.getPortalAccelUsesToday(state, todayBr)
                    val riftUsed = ClassRuneSystem.getRiftKeyUsesToday(state, todayBr)
                    val accelLeft = (ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY - accelUsed).coerceAtLeast(0)
                    val riftLeft = (ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY - riftUsed).coerceAtLeast(0)
                    val canUseAccel = accelQty > 0 && accelLeft > 0
                    val canUseRift = riftQty > 0 && riftLeft > 0

                    SystemWindowCard(
                        borderColor = sys.accent.copy(alpha = 0.75f),
                        backgroundColor = sys.panelElevated
                    ) {
                        SystemHeaderRow(
                            title = "[INTERVALO DE FENDA ATIVO]",
                            badge = cdLabel,
                            badgeColor = sys.gold
                        )
                        Text(
                            text = "Aguarde 1 hora entre portais ou use um consumível da Loja para acelerar ou liberar imediatamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = sys.textMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onUseConsumable(ConsumableId.PORTAL_ACCELERATOR) },
                                enabled = canUseAccel,
                                border = BorderStroke(1.dp, if (canUseAccel) sys.accent else sys.border),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("use_portal_accelerator_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = if (canUseAccel) sys.accent else sys.textMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Acelerador -30m",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (canUseAccel) sys.accent else sys.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "Possui: $accelQty · $accelLeft/${ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY}/dia",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.5.sp,
                                        color = sys.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                            Button(
                                onClick = { onUseConsumable(ConsumableId.RIFT_KEY) },
                                enabled = canUseRift,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sys.purple,
                                    contentColor = Color.White,
                                    disabledContainerColor = sys.backgroundBottom.copy(alpha = 0.65f),
                                    disabledContentColor = sys.textMuted
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("use_rift_key_button")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VpnKey,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Chave · Abrir Já",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "Possui: $riftQty · $riftLeft/${ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY}/dia",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.5.sp,
                                        color = if (canUseRift) Color.White.copy(alpha = 0.85f) else sys.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val diffSpec = WorkoutEngine.getPortalDifficultySpec(diffMult)
            item {
                SystemWindowCard(borderColor = sys.accent.copy(alpha = 0.45f)) {
                    Text(
                        text = "Dificuldade da Masmorra (Treino Real)",
                        style = MaterialTheme.typography.titleSmall,
                        color = sys.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1.0 to "Normal 1x", 1.5 to "Difícil 1.5x", 2.2 to "Pesadelo 2.2x").forEach { (mult, label) ->
                            FilterChip(
                                selected = diffMult == mult,
                                onClick = { onChangeDiff(mult) },
                                label = {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when {
                                        mult >= 2.0 -> sys.danger.copy(alpha = 0.22f)
                                        mult >= 1.4 -> sys.gold.copy(alpha = 0.2f)
                                        else -> sys.accent.copy(alpha = 0.2f)
                                    },
                                    selectedLabelColor = when {
                                        mult >= 2.0 -> sys.danger
                                        mult >= 1.4 -> sys.gold
                                        else -> sys.accent
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("portal_diff_${mult}")
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = sys.backgroundBottom.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, sys.border.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Prescrição: ${diffSpec.summary}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.5.sp,
                            color = when {
                                diffMult >= 2.0 -> Color(0xFFFCA5A5)
                                diffMult >= 1.4 -> sys.gold
                                else -> sys.accent
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            val rankIdx = StrArmFormulas.rankIdxFromLevel(state.level)
            val build = ClassRuneSystem.computeActiveBuildBonuses(state)
            val intQuestGold = StrArmFormulas.computeStatusModifiers(state).intQuestGoldBonus
            val blueXp = (150 * diffMult).toInt()
            val redXp = (260 * diffMult).toInt()
            val blueGold = (((80 * diffMult).toInt() + intQuestGold) * (1.0 + build.goldPct / 100.0)).toInt()
            val redGold = (((140 * diffMult).toInt() + intQuestGold) * (1.0 + build.goldPct / 100.0)).toInt()
            val blueOdds = ClassRuneSystem.formatDropSummary(LootSource.BLUE_PORTAL, rankIdx, dropBonusPct = build.dropPct)
            val redOdds = ClassRuneSystem.formatDropSummary(LootSource.RED_PORTAL, rankIdx, dropBonusPct = build.dropPct)

            listOf(GameCatalog.PORTAL_TEMPLATES[idx1], GameCatalog.PORTAL_TEMPLATES[idx2]).forEachIndexed { idx, tpl ->
                item {
                    val previewTasks = WorkoutEngine.buildScaledPortalTasks(state, tpl, isRed = false, diffMult = diffMult)
                    PortalCard(
                        title = "${tpl.title} (${rank.name})",
                        boss = tpl.boss,
                        desc = "${tpl.desc}\nRecompensa: +$blueXp XP · +$blueGold G · $blueOdds",
                        tasksPreview = previewTasks,
                        isRed = false,
                        enabled = cdRemMs <= 0L,
                        onEnter = { onEnterPortal(tpl, false, diffMult) },
                        testTag = "enter_portal_$idx"
                    )
                }
            }

            item {
                val redTpl = GameCatalog.RED_PORTAL_TEMPLATES[redIdx]
                val previewRedTasks = WorkoutEngine.buildScaledPortalTasks(state, redTpl, isRed = true, diffMult = diffMult)
                PortalCard(
                    title = "${redTpl.title} [${rank.name}]",
                    boss = redTpl.boss,
                    desc = "${redTpl.desc} +1 ataque Boss.\nRecompensa: +$redXp XP · +$redGold G · $redOdds",
                    tasksPreview = previewRedTasks,
                    isRed = true,
                    enabled = cdRemMs <= 0L,
                    onEnter = { onEnterPortal(redTpl, true, diffMult) },
                    testTag = "enter_red_portal"
                )
            }
        }
    }
}

@Composable
private fun PortalCard(
    title: String,
    boss: String,
    desc: String,
    tasksPreview: List<String> = emptyList(),
    isRed: Boolean,
    enabled: Boolean,
    onEnter: () -> Unit,
    testTag: String
) {
    val sys = LocalSystemColors.current
    val accent = if (isRed) sys.danger else sys.accent
    SystemWindowCard(
        borderColor = if (isRed) sys.danger.copy(alpha = 0.8f) else sys.border,
        backgroundColor = if (isRed) Color(0xFF19070B) else sys.panel
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isRed) Color(0xFFFECACA) else Color.White
        )
        Text(
            text = "Chefe: $boss",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            color = accent
        )
        Spacer(Modifier.height(4.dp))
        Text(desc, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
        if (tasksPreview.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = sys.backgroundBottom.copy(alpha = 0.68f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Treino da Masmorra:",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    tasksPreview.forEach { task ->
                        Text(
                            text = "• $task",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onEnter,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRed) sys.danger else sys.accent,
                contentColor = if (isRed) Color.White else Color(0xFF04111F)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(testTag)
        ) {
            Text(if (isRed) "Entrar no Portal Vermelho" else "Entrar no Portal", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CastleContent(
    state: PlayerGameState,
    nowMs: Long,
    onConquerCastleFloor: () -> Unit,
    onActivateShadowAid: () -> Unit
) {
    val sys = LocalSystemColors.current
    val floor = state.castleFloor
    val bossLabel = when (floor) {
        1 -> "Cérbero, Guardião do Portão"
        75 -> "Guardião do 75º Andar"
        100 -> "Baran, Rei dos Demônios"
        else -> "Demônio do Andar $floor"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SystemWindowCard(borderColor = sys.purple.copy(alpha = 0.75f)) {
                SystemHeaderRow(
                    title = "[CASTELO DEMONÍACO — 100 ANDARES]",
                    badge = "ANDAR $floor",
                    badgeColor = sys.purple
                )
                if (!state.keyCastle) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = sys.gold,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Acesso bloqueado: a Chave do Castelo Demoníaco é concedida pelo Sistema ao atingir o Nível 21.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = sys.textPrimary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("• Andar 1 — Cérbero (Chave da Porta)", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                    Text("• Andar 75 — Chave Misteriosa (Cartenon)", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                    Text("• Andar 100 — Baran, Rei dos Demônios", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                } else {
                    Text(
                        text = "Chave do Castelo: Obtida · Porta: ${if (state.keyGate) "Obtida" else "Pendente"} · Cartenon: ${if (state.keyCartenon) "Obtida" else "Andar 75"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.success
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Castle, contentDescription = null, tint = sys.purple)
                        Text("Desafio: $bossLabel", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Spacer(Modifier.height(4.dp))
                    val rankIdx = StrArmFormulas.rankIdxFromLevel(state.level)
                    val build = ClassRuneSystem.computeActiveBuildBonuses(state)
                    val castleGold = ((150 + floor * 8 + StrArmFormulas.computeStatusModifiers(state).intQuestGoldBonus) * (1.0 + build.goldPct / 100.0)).toInt()
                    val castleOdds = ClassRuneSystem.formatDropSummary(LootSource.CASTLE, rankIdx, castleFloor = floor, dropBonusPct = build.dropPct)
                    Text(
                        text = "Protocolo extremo: +${10 + floor}% de volume · Recompensa: +$castleGold G",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.gold
                    )
                    Text(
                        text = castleOdds,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp,
                        color = sys.textMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onConquerCastleFloor,
                        colors = ButtonDefaults.buttonColors(containerColor = sys.purple, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("conquer_castle_floor_button")
                    ) {
                        Text(
                            text = if (floor >= 100) "Repetir Andar 100 (MÁX)" else "Conquistar Andar $floor",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        val hasNecroCastle = ClassRuneSystem.hasNecromancer(state)
        val castleCompanion = if (hasNecroCastle) {
            state.shadows.firstOrNull { it.equipped && it.id == state.strArm.activeCompanionShadowId }
                ?: state.shadows.firstOrNull { it.equipped }
        } else null
        if (state.keyCastle && castleCompanion != null && !state.penaltyMode) {
            item {
                PortalShadowAidRow(state, nowMs, castleCompanion, onActivateShadowAid)
            }
        }
    }
}

@Composable
private fun PortalShadowAidRow(
    state: PlayerGameState,
    nowMs: Long,
    companion: com.example.data.ShadowUnit,
    onActivateShadowAid: () -> Unit
) {
    val sys = LocalSystemColors.current
    val todayBr = BrasiliaTime.getDateString(nowMs)
    val meta = GameCatalog.findShadowMeta(companion.id)
    val manaUnlocked = ClassRuneSystem.isManaUnlocked(state)
    val curMana = ClassRuneSystem.getEffectiveCurrentMana(state, nowMs)
    val usesToday = ClassRuneSystem.getShadowUsesToday(state, todayBr)
    val maxUses = ClassRuneSystem.getMaxShadowUsesPerDay(state)
    val aidActive = state.strArm.shadowAidActive
    val bonusPct = ClassRuneSystem.getShadowAidBonusPct(companion).toInt()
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
                    text = "${meta?.name ?: "Sombra"} (Nv.${companion.lvl}) · Companheira",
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
                modifier = Modifier.height(48.dp)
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
