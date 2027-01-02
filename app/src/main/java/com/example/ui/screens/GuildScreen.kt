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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BrasiliaTime
import com.example.data.ChallengeDoc
import com.example.data.GameCatalog
import com.example.data.HunterCard
import com.example.data.NpcHunters
import com.example.data.PlayerGameState
import com.example.data.RaidContributionDoc
import com.example.data.RaidDoc
import com.example.data.WorkoutEngine
import com.example.ui.components.GlowProgressBar
import com.example.ui.components.HunterAvatar
import com.example.ui.components.OnlineStatusDot
import com.example.ui.components.SystemHeaderRow
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors

@Composable
fun GuildScreen(
    state: PlayerGameState,
    nowMs: Long,
    currentUserId: String,
    hunters: List<HunterCard>,
    raid: RaidDoc?,
    contributions: List<RaidContributionDoc>,
    challenges: List<ChallengeDoc>,
    raidRoom: String,
    isAttackingBoss: Boolean,
    trialTimerLeft: Int?,
    onChangeRaidRoom: (String) -> Unit,
    onSelectTrialOption: (Int) -> Unit,
    onStartTrialTimer: (Int) -> Unit,
    onCompleteTrial: (String) -> Unit,
    onAttackBoss: () -> Unit,
    onClaimBossReward: () -> Unit,
    onAddFriendByCode: (String) -> Unit,
    onToggleFriend: (String) -> Unit,
    onSendChallenge: (HunterCard, GameCatalog.ChallengeTypeDef) -> Unit,
    onCompleteChallenge: (ChallengeDoc) -> Unit,
    onShowToast: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val clipboard = LocalClipboardManager.current
    val todayBr = BrasiliaTime.getDateString(nowMs)
    val myFriendCode = remember(currentUserId) { WorkoutEngine.getFriendCodeForUid(currentUserId) }

    var friendCodeInput by remember { mutableStateOf("") }
    var roomInput by remember(raidRoom) { mutableStateOf(raidRoom) }
    var showOnlyFriends by remember { mutableStateOf(false) }
    var challengeTarget by remember { mutableStateOf<HunterCard?>(null) }
    var visitedHunter by remember { mutableStateOf<Pair<HunterCard, Int>?>(null) }

    val bossIndex = raid?.bossIndex?.toInt() ?: 0
    val trialOptions = WorkoutEngine.buildBossTrialOptions(state, bossIndex, todayBr)
    val selectedIdx = state.bossTrial.selectedOptionIdx.coerceIn(0, trialOptions.lastIndex)
    val selectedOption = trialOptions[selectedIdx]
    val trialUnlocked = WorkoutEngine.isBossTrialUnlocked(state, todayBr)
    val (usedAttacks, limitAttacks) = WorkoutEngine.getDailyBossAttackLimit(state, todayBr)
    val projectedDamage = WorkoutEngine.calculateHunterBossDamage(state)
    val myPower = remember(state) { WorkoutEngine.getCombatPower(state).toLong() }

    val rankedHunters = remember(hunters) { NpcHunters.mergeAndRank(hunters) }
    val rankByUid = remember(rankedHunters) {
        rankedHunters.mapIndexed { idx, card -> card.uid.ifBlank { card.id } to (idx + 1) }.toMap()
    }

    val displayedHunters = remember(rankedHunters, state.friendUids, showOnlyFriends, currentUserId) {
        if (showOnlyFriends) {
            rankedHunters.filter {
                it.uid == currentUserId || NpcHunters.isNpc(it.uid) || state.friendUids.contains(it.uid)
            }
        } else {
            rankedHunters
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_weekly_boss_bg_1798648802887)
    } else null

    if (challengeTarget != null) {
        val target = challengeTarget!!
        AlertDialog(
            onDismissRequest = { challengeTarget = null },
            containerColor = sys.panelElevated,
            title = {
                Text("Desafiar ${target.name}", style = MaterialTheme.typography.titleMedium, color = Color.White)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Escolha o duelo em tempo real:",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textMuted
                    )
                    GameCatalog.CHALLENGE_TYPES.forEach { type ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = sys.backgroundBottom,
                            border = BorderStroke(1.dp, sys.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSendChallenge(target, type)
                                    challengeTarget = null
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(type.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    "+${type.xp} XP · +${type.gold} Ouro · +${type.honor} Honra",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = sys.gold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { challengeTarget = null }) {
                    Text("Fechar", color = sys.accent)
                }
            }
        )
    }

    if (visitedHunter != null) {
        val (target, rankPos) = visitedHunter!!
        val targetIsMe = target.uid == currentUserId
        val targetIsFriend = state.friendUids.contains(target.uid)
        HunterProfileDialog(
            hunter = target,
            rankPosition = rankPos,
            myPower = myPower,
            isMe = targetIsMe,
            isFriend = targetIsFriend,
            onDismiss = { visitedHunter = null },
            onToggleFriend = { uid -> onToggleFriend(uid) },
            onOpenChallenge = { hunter -> challengeTarget = hunter },
            onCopyCode = { code ->
                clipboard.setText(AnnotatedString(code))
                onShowToast("Código $code copiado!")
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. LIVE GOOGLE SYNC & FRIEND CODE CARD
        item {
            SystemWindowCard(borderColor = sys.success.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OnlineStatusDot(online = true)
                        Text(
                            text = "GUILDA SINCRONIZADA",
                            style = MaterialTheme.typography.titleSmall,
                            color = sys.success
                        )
                    }
                    Text(
                        text = "${hunters.size} real(is) + ${NpcHunters.ALL_CARDS.size} NPCs",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = sys.textMuted
                    )
                }
                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = sys.backgroundBottom.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, sys.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Seu Código de Amigo", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                            Text(
                                text = myFriendCode,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = sys.accent
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(myFriendCode))
                                onShowToast("Código $myFriendCode copiado!")
                            },
                            modifier = Modifier.testTag("copy_friend_code_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código", tint = sys.accent)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = friendCodeInput,
                        onValueChange = { friendCodeInput = it.uppercase().take(12) },
                        placeholder = { Text("Código do amigo (ex: ERG...)", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("friend_code_input")
                    )
                    Button(
                        onClick = {
                            onAddFriendByCode(friendCodeInput)
                            friendCodeInput = ""
                        },
                        enabled = friendCodeInput.trim().length >= 6,
                        colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F)),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("add_friend_button")
                    ) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = "Adicionar amigo", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // 2. COOPERATIVE WEEKLY BOSS
        item {
            val bossTemplates = GameCatalog.WEEKLY_BOSS_TEMPLATES
            val progressIdx = state.strArm.guildBossProgressIndex.coerceIn(0, bossTemplates.lastIndex)
            val fallbackBoss = bossTemplates[progressIdx]
            val maxHp = (raid?.maxHp ?: fallbackBoss.baseHp.toLong()).coerceAtLeast(1L)
            val hp = (raid?.hp ?: maxHp).coerceIn(0L, maxHp)
            val hpPct = hp.toFloat() / maxHp.toFloat()
            val bossName = raid?.name?.ifBlank { fallbackBoss.name } ?: fallbackBoss.name
            val bossTitle = raid?.title?.ifBlank { fallbackBoss.title } ?: fallbackBoss.title
            val myContrib = contributions.firstOrNull { it.playerId == currentUserId }
            var showBossLadder by remember { mutableStateOf(false) }

            SystemWindowCard(borderColor = sys.danger.copy(alpha = 0.7f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8f)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_weekly_boss_bg_1798648802887,
                        contentDescription = stringResource(R.string.cd_boss_banner),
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
                                    listOf(Color.Transparent, Color(0xE8130406))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = raid?.rankLabel ?: "BOSS SEMANAL · SALA $raidRoom",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = sys.danger
                        )
                        Text(bossName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(bossTitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFECACA))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "HP: $hp / $maxHp",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Ataques hoje: $usedAttacks/$limitAttacks",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = sys.accent
                    )
                }
                Spacer(Modifier.height(6.dp))
                GlowProgressBar(progress = hpPct, color = sys.danger)

                if (raid?.awaitingAllyFinisher == true) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "HP travado em 1! Outro amigo precisa golpear para derrotar o Boss.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.gold
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = roomInput,
                        onValueChange = { roomInput = it.uppercase().take(20) },
                        label = { Text("Sala Coop", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onChangeRaidRoom(roomInput) },
                        border = BorderStroke(1.dp, sys.border),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Trocar", color = Color.White)
                    }
                }

                if (raid?.defeated == true) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onClaimBossReward,
                        enabled = myContrib != null && !myContrib.claimed && myContrib.damage > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = sys.gold, contentColor = Color(0xFF221A00)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("claim_boss_reward_button")
                    ) {
                        Text(
                            text = if (myContrib?.claimed == true) "Recompensa Resgatada" else "Resgatar Recompensa da Raid",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "PROVA DO BOSS (Obrigatória antes de cada ataque)",
                        style = MaterialTheme.typography.titleSmall,
                        color = sys.gold,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        trialOptions.forEachIndexed { idx, opt ->
                            FilterChip(
                                selected = idx == selectedIdx,
                                onClick = { onSelectTrialOption(idx) },
                                label = {
                                    Text(
                                        text = opt.categoryLabel.substringBefore(" "),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = sys.gold.copy(alpha = 0.2f),
                                    selectedLabelColor = sys.gold
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = sys.backgroundBottom.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, if (trialUnlocked) sys.success else sys.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(selectedOption.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(selectedOption.prescription, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, color = sys.gold)
                            Text(selectedOption.rigorRule, style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onStartTrialTimer(selectedOption.timerSeconds) },
                                    border = BorderStroke(1.dp, sys.border),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, tint = sys.accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (trialTimerLeft != null) "${trialTimerLeft}s" else "${selectedOption.timerSeconds}s",
                                        color = sys.accent,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp
                                    )
                                }
                                Button(
                                    onClick = { onCompleteTrial(selectedOption.title) },
                                    enabled = !trialUnlocked,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = sys.success,
                                        contentColor = Color(0xFF041F0E)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("complete_boss_trial_button")
                                ) {
                                    Text(if (trialUnlocked) "Prova Liberada" else "Concluir Prova", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onAttackBoss,
                        enabled = trialUnlocked && usedAttacks < limitAttacks && !isAttackingBoss && !state.penaltyMode,
                        colors = ButtonDefaults.buttonColors(containerColor = sys.danger, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("attack_boss_button")
                    ) {
                        if (isAttackingBoss) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Atacar Boss (~$projectedDamage de dano)", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (contributions.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Contribuições da Sala", style = MaterialTheme.typography.titleSmall, color = sys.textMuted, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                    contributions.take(5).forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = c.playerName + if (c.playerId == currentUserId) " (Você)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = "${c.damage} dano · ${c.attacks}x",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = sys.danger
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showBossLadder = !showBossLadder },
                    border = BorderStroke(1.dp, sys.danger.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("toggle_boss_ladder_button")
                ) {
                    Text(
                        text = "Escala de Bosses (${progressIdx + 1}/${bossTemplates.size}) · " +
                            if (showBossLadder) "Ocultar" else "Ver todos os 20",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFECACA),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showBossLadder) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = sys.danger,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (showBossLadder) {
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        bossTemplates.forEachIndexed { idx, tpl ->
                            val isDefeated = idx < progressIdx
                            val isCurrent = idx == progressIdx
                            val isLocked = idx > progressIdx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isCurrent -> Color(0xFF2B0E16)
                                    isDefeated -> sys.success.copy(alpha = 0.10f)
                                    else -> sys.backgroundBottom.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (isCurrent) 1.5.dp else 1.dp,
                                    color = when {
                                        isCurrent -> sys.danger
                                        isDefeated -> sys.success.copy(alpha = 0.55f)
                                        else -> sys.border.copy(alpha = 0.5f)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isDefeated -> Icons.Filled.CheckCircle
                                                isLocked -> Icons.Filled.Lock
                                                else -> Icons.Filled.SportsMma
                                            },
                                            contentDescription = when {
                                                isDefeated -> "Derrotado"
                                                isLocked -> "Bloqueado"
                                                else -> "Boss atual"
                                            },
                                            tint = when {
                                                isDefeated -> sys.success
                                                isCurrent -> sys.danger
                                                else -> sys.textMuted
                                            },
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "#${idx + 1} · ${tpl.name}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLocked) sys.textMuted else Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = when {
                                                isDefeated -> "DERROTADO"
                                                isCurrent -> "ATUAL"
                                                else -> "BLOQ."
                                            },
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isDefeated -> sys.success
                                                isCurrent -> sys.danger
                                                else -> sys.textMuted
                                            }
                                        )
                                    }
                                    Text(
                                        text = "${tpl.title} · HP ${tpl.baseHp} · +${tpl.baseXp} XP / +${tpl.baseGold} G",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = if (isCurrent) sys.gold else sys.textMuted
                                    )
                                    Text(
                                        text = tpl.lore,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 11.sp,
                                        color = if (isLocked) sys.textMuted.copy(alpha = 0.85f) else Color(0xFFE2E8F0)
                                    )
                                    if (isLocked) {
                                        Text(
                                            text = "Desbloqueia ao derrotar #${idx} ${bossTemplates[idx - 1].name}.",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.5.sp,
                                            color = sys.danger.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. COMPETITIVE RANKING, OFFICIAL NPC ALLIES & SYNCED FRIENDS
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RANKING & AMIGOS",
                    style = MaterialTheme.typography.titleSmall,
                    color = sys.accent
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showOnlyFriends,
                        onClick = { showOnlyFriends = false },
                        label = { Text("Ranking", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = showOnlyFriends,
                        onClick = { showOnlyFriends = true },
                        label = { Text("Amigos", fontSize = 11.sp) }
                    )
                }
            }
        }

        if (displayedHunters.isEmpty()) {
            item {
                SystemWindowCard {
                    Text(
                        text = "Nenhum caçador encontrado neste filtro. Compartilhe seu código $myFriendCode com seus amigos!",
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textMuted
                    )
                }
            }
        } else {
            items(displayedHunters, key = { it.uid.ifBlank { it.id } }) { hunter ->
                val isMe = hunter.uid == currentUserId
                val isNpc = NpcHunters.isNpc(hunter.uid)
                val npcProfile = if (isNpc) NpcHunters.findByUid(hunter.uid) else null
                val isFriend = state.friendUids.contains(hunter.uid) || isNpc
                val rankPos = rankByUid[hunter.uid.ifBlank { hunter.id }] ?: 1
                val medalColor = when (rankPos) {
                    1 -> Color(0xFFFACC15)
                    2 -> Color(0xFFE2E8F0)
                    3 -> Color(0xFFFB923C)
                    else -> sys.textMuted
                }
                val cardBorder = when {
                    rankPos == 1 -> Color(0xFFFACC15).copy(alpha = 0.78f)
                    isMe -> sys.accent
                    isNpc && npcProfile != null -> Color(npcProfile.accentHex).copy(alpha = 0.65f)
                    isFriend -> sys.success.copy(alpha = 0.7f)
                    else -> sys.border
                }
                SystemWindowCard(
                    borderColor = cardBorder,
                    modifier = Modifier
                        .clickable { visitedHunter = hunter to rankPos }
                        .testTag("visit_profile_${hunter.uid}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Ranking Badge (#1, #2, #3...)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = medalColor.copy(alpha = if (rankPos <= 3) 0.18f else 0.10f),
                            border = BorderStroke(1.dp, medalColor.copy(alpha = if (rankPos <= 3) 0.75f else 0.35f)),
                            modifier = Modifier.width(34.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = "#$rankPos",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = medalColor,
                                    maxLines = 1
                                )
                            }
                        }
                        HunterAvatar(
                            photoUrl = hunter.photoUrl,
                            avatarPresetId = hunter.avatarPreset,
                            name = hunter.name,
                            size = 44.dp,
                            frameId = hunter.frameId
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = hunter.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val tagInfo: Pair<String, Color>? = when {
                                    isMe -> "VOCÊ" to sys.accent
                                    isNpc -> "NPC" to Color(npcProfile?.accentHex ?: 0xFF38BDF8L)
                                    isFriend -> "AMIGO" to sys.success
                                    else -> null
                                }
                                if (tagInfo != null) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = tagInfo.second.copy(alpha = 0.16f),
                                        border = BorderStroke(0.5.dp, tagInfo.second.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = tagInfo.first,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = tagInfo.second,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${hunter.rank} · Nv.${hunter.level} · Poder ${hunter.power}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = if (isNpc && npcProfile != null) Color(npcProfile.accentHex) else sys.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isNpc && npcProfile != null) {
                                    "${hunter.hunterClass} · Toque para visitar perfil"
                                } else {
                                    "Seq.: ${hunter.streak}d · Sombras: ${hunter.shadowsCount} · Toque p/ perfil"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = sys.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isMe && !isNpc) {
                            IconButton(
                                onClick = { onToggleFriend(hunter.uid) },
                                modifier = Modifier.testTag("toggle_friend_${hunter.uid}")
                            ) {
                                Icon(
                                    imageVector = if (state.friendUids.contains(hunter.uid)) Icons.Filled.PersonRemove else Icons.Filled.PersonAdd,
                                    contentDescription = if (state.friendUids.contains(hunter.uid)) "Remover amigo" else "Adicionar amigo",
                                    tint = if (state.friendUids.contains(hunter.uid)) sys.danger else sys.success
                                )
                            }
                            IconButton(
                                onClick = { challengeTarget = hunter },
                                modifier = Modifier.testTag("challenge_${hunter.uid}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsMma,
                                    contentDescription = "Desafiar ${hunter.name}",
                                    tint = sys.gold
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { visitedHunter = hunter to rankPos },
                                modifier = Modifier.testTag("open_profile_icon_${hunter.uid}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = "Visitar perfil de ${hunter.name}",
                                    tint = if (isNpc && npcProfile != null) Color(npcProfile.accentHex) else sys.accent
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. ACTIVE GUILD DUELS
        if (challenges.isNotEmpty()) {
            item {
                Text(
                    text = "DUELOS DA GUILDA",
                    style = MaterialTheme.typography.titleSmall,
                    color = sys.gold
                )
            }
            items(challenges, key = { it.id }) { ch ->
                val active = ch.status != "completed"
                SystemWindowCard(borderColor = if (active) sys.gold.copy(alpha = 0.7f) else sys.border) {
                    Text(ch.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        text = "${ch.fromName} vs ${ch.toName} · +${ch.xp} XP · +${ch.gold} Ouro",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = sys.gold
                    )
                    if (active) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onCompleteChallenge(ch) },
                            colors = ButtonDefaults.buttonColors(containerColor = sys.gold, contentColor = Color(0xFF221A00)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Concluir Duelo e Receber Recompensa", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                        Text("Duelo finalizado", style = MaterialTheme.typography.bodySmall, color = sys.success)
                    }
                }
            }
        }
    }
}
