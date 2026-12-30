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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Timer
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

    val bossIndex = raid?.bossIndex?.toInt() ?: 0
    val trialOptions = WorkoutEngine.buildBossTrialOptions(state, bossIndex, todayBr)
    val selectedIdx = state.bossTrial.selectedOptionIdx.coerceIn(0, trialOptions.lastIndex)
    val selectedOption = trialOptions[selectedIdx]
    val trialUnlocked = WorkoutEngine.isBossTrialUnlocked(state, todayBr)
    val (usedAttacks, limitAttacks) = WorkoutEngine.getDailyBossAttackLimit(state, todayBr)
    val projectedDamage = WorkoutEngine.calculateHunterBossDamage(state)

    val displayedHunters = remember(hunters, state.friendUids, showOnlyFriends) {
        if (showOnlyFriends) {
            hunters.filter { it.uid == currentUserId || state.friendUids.contains(it.uid) }
        } else {
            hunters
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
                        text = "${hunters.size} caçador(es)",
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
            val maxHp = (raid?.maxHp ?: 1200L).coerceAtLeast(1L)
            val hp = (raid?.hp ?: maxHp).coerceIn(0L, maxHp)
            val hpPct = hp.toFloat() / maxHp.toFloat()
            val bossName = raid?.name ?: GameCatalog.WEEKLY_BOSS_TEMPLATES.first().name
            val bossTitle = raid?.title ?: GameCatalog.WEEKLY_BOSS_TEMPLATES.first().title
            val myContrib = contributions.firstOrNull { it.playerId == currentUserId }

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
            }
        }

        // 3. LIVE FRIENDS & HUNTERS USING THE APP
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CAÇADORES NO APP",
                    style = MaterialTheme.typography.titleSmall,
                    color = sys.accent
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !showOnlyFriends,
                        onClick = { showOnlyFriends = false },
                        label = { Text("Todos", fontSize = 11.sp) }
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
                        text = if (showOnlyFriends) {
                            "Você ainda não adicionou amigos. Toque no ícone '+' em qualquer caçador ou use o código de amigo."
                        } else {
                            "Nenhum outro caçador sincronizado ainda. Compartilhe seu código $myFriendCode com seus amigos!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = sys.textMuted
                    )
                }
            }
        } else {
            items(displayedHunters, key = { it.uid.ifBlank { it.id } }) { hunter ->
                val isMe = hunter.uid == currentUserId
                val isFriend = state.friendUids.contains(hunter.uid)
                SystemWindowCard(
                    borderColor = when {
                        isMe -> sys.accent
                        isFriend -> sys.success.copy(alpha = 0.7f)
                        else -> sys.border
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HunterAvatar(
                            photoUrl = hunter.photoUrl,
                            avatarPresetId = hunter.avatarPreset,
                            name = hunter.name,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hunter.name + when {
                                    isMe -> " (VOCÊ)"
                                    isFriend -> " · AMIGO"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${hunter.rank} · Nv.${hunter.level} · Poder ${hunter.power}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = sys.accent
                            )
                            Text(
                                text = "Seq.: ${hunter.streak}d · Sombras: ${hunter.shadowsCount} · Cód.: ${hunter.friendCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = sys.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isMe) {
                            IconButton(
                                onClick = { onToggleFriend(hunter.uid) },
                                modifier = Modifier.testTag("toggle_friend_${hunter.uid}")
                            ) {
                                Icon(
                                    imageVector = if (isFriend) Icons.Filled.PersonRemove else Icons.Filled.PersonAdd,
                                    contentDescription = if (isFriend) "Remover amigo" else "Adicionar amigo",
                                    tint = if (isFriend) sys.danger else sys.success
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
