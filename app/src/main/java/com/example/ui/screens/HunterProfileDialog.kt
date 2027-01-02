package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.HunterCard
import com.example.data.NpcHunters
import com.example.data.ProfileCustomization
import com.example.data.StatKey
import com.example.ui.components.GlowProgressBar
import com.example.ui.components.HunterAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors

@Composable
fun HunterProfileDialog(
    hunter: HunterCard,
    rankPosition: Int,
    myPower: Long,
    isMe: Boolean,
    isFriend: Boolean,
    onDismiss: () -> Unit,
    onToggleFriend: (String) -> Unit,
    onOpenChallenge: (HunterCard) -> Unit,
    onCopyCode: (String) -> Unit
) {
    val sys = LocalSystemColors.current
    val npc = NpcHunters.findByUid(hunter.uid)
    val accentColor = when {
        npc != null -> Color(npc.accentHex)
        rankPosition == 1 -> sys.gold
        isMe -> sys.accent
        isFriend -> sys.success
        else -> sys.accent
    }
    val rankBadgeColor = when (rankPosition) {
        1 -> Color(0xFFFACC15)
        2 -> Color(0xFFE2E8F0)
        3 -> Color(0xFFFB923C)
        else -> sys.textMuted
    }
    val powerDiff = hunter.power - myPower

    val bannerDef = ProfileCustomization.findBanner(hunter.bannerId)
    val equippedTitleDisplay = npc?.title ?: hunter.equippedTitle.ifBlank { "O Mais Fraco" }
    val bioQuoteDisplay = npc?.quote?.trim()?.removePrefix("“")?.removeSuffix("”")
        ?: hunter.bioQuote.ifBlank { ProfileCustomization.findBioQuote(null).text }
    val bannerAccent = Color(bannerDef.accentHex)
    val previewBannerPainter = if (LocalInspectionMode.current) {
        painterResource(bannerDef.drawableRes)
    } else null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = sys.panelElevated,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(bannerDef.fallbackStartHex),
                                    Color(bannerDef.fallbackEndHex)
                                )
                            )
                        )
                ) {
                    AsyncImage(
                        model = bannerDef.drawableRes,
                        contentDescription = null,
                        placeholder = previewBannerPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.48f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        sys.panelElevated.copy(alpha = 0.80f),
                                        sys.panelElevated.copy(alpha = 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        accentColor.copy(alpha = 0.14f),
                                        sys.panelElevated.copy(alpha = 0.72f),
                                        sys.panelElevated
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HunterAvatar(
                                photoUrl = hunter.photoUrl,
                                avatarPresetId = hunter.avatarPreset,
                                name = hunter.name,
                                size = 60.dp,
                                frameId = hunter.frameId
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = rankBadgeColor.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, rankBadgeColor.copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = "#$rankPosition",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = rankBadgeColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accentColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = when {
                                                npc != null -> "NPC OFICIAL"
                                                isMe -> "VOCÊ"
                                                isFriend -> "AMIGO"
                                                else -> "CAÇADOR"
                                            },
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = accentColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = hunter.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (npc != null) npc.guildRole else "${hunter.rank} · Nv. ${hunter.level}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = bannerAccent.copy(alpha = 0.16f),
                                    border = BorderStroke(0.5.dp, bannerAccent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "«$equippedTitleDisplay»",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        color = bannerAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_profile_dialog_icon")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Fechar perfil",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Core Stats Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileMetricTile("RANK", hunter.rank, accentColor, Modifier.weight(1f))
                    ProfileMetricTile("NÍVEL", "${hunter.level}", Color.White, Modifier.weight(1f))
                    ProfileMetricTile("PODER", "${hunter.power}", sys.gold, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileMetricTile(
                        label = "CLASSE",
                        value = hunter.hunterClass.ifBlank { "Nenhuma" },
                        color = sys.accent,
                        modifier = Modifier.weight(1.6f)
                    )
                    ProfileMetricTile(
                        label = "SEQ.",
                        value = "${hunter.streak}d",
                        color = sys.success,
                        modifier = Modifier.weight(0.7f)
                    )
                    ProfileMetricTile(
                        label = "SOMBRAS",
                        value = "${hunter.shadowsCount}",
                        color = Color(0xFFC084FC),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                // Comparison chip vs current user
                if (!isMe) {
                    val compText = when {
                        powerDiff > 0 -> "+$powerDiff de Poder acima de você — supere esse rank!"
                        powerDiff < 0 -> "Você está ${-powerDiff} de Poder à frente."
                        else -> "Empate técnico de Poder com você!"
                    }
                    val compColor = if (powerDiff > 0) sys.gold else sys.success
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = compColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, compColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (powerDiff > 0) Icons.Filled.EmojiEvents else Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = compColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = compText,
                                style = MaterialTheme.typography.bodySmall,
                                color = compColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (npc != null) {
                    HorizontalDivider(color = sys.border.copy(alpha = 0.6f))

                    // Title & Lore
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "TÍTULO",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = sys.textMuted
                        )
                        Text(
                            text = npc.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = npc.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE2E8F0)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = sys.backgroundBottom.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, sys.border.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Text(
                                text = npc.quote,
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = sys.textMuted,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Canonical Attributes
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ATRIBUTOS DO CAÇADOR",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = sys.textMuted
                        )
                        val maxStat = maxOf(
                            npc.stats.forStat,
                            npc.stats.agi,
                            npc.stats.vit,
                            npc.stats.sen,
                            npc.stats.intStat,
                            100
                        ).toFloat()
                        listOf(
                            StatKey.FOR to npc.stats.forStat,
                            StatKey.AGI to npc.stats.agi,
                            StatKey.VIT to npc.stats.vit,
                            StatKey.SEN to npc.stats.sen,
                            StatKey.INT to npc.stats.intStat
                        ).forEach { (key, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = key.label,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = accentColor,
                                    modifier = Modifier.width(34.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    GlowProgressBar(
                                        progress = (value.toFloat() / maxStat).coerceIn(0.05f, 1f),
                                        color = accentColor
                                    )
                                }
                                Text(
                                    text = value.toString(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.width(28.dp)
                                )
                            }
                        }
                    }

                    // Equipment & Runes
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "EQUIPAMENTO & RUNAS",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = sys.textMuted
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = sys.backgroundBottom.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, sys.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                ProfileEquipRow("Arma", npc.weapon)
                                ProfileEquipRow("Armadura", npc.armor)
                                ProfileEquipRow("Acessório", npc.accessory)
                                if (npc.runes.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = sys.gold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Runas: ${npc.runes.joinToString(" · ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = sys.gold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    HorizontalDivider(color = sys.border.copy(alpha = 0.6f))
                    // Real player Title & Bio Quote Box (mirrors Cha / Yoo style)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "BIOGRAFIA & TÍTULO",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = sys.textMuted
                        )
                        Text(
                            text = equippedTitleDisplay,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = bannerAccent
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = sys.backgroundBottom.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, sys.border.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        ) {
                            Text(
                                text = "“$bioQuoteDisplay”",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    // Real synced friend code & quick actions
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = sys.backgroundBottom.copy(alpha = 0.75f),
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
                                Text(
                                    text = "Código de Amigo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sys.textMuted
                                )
                                Text(
                                    text = hunter.friendCode.ifBlank { "—" },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = sys.accent
                                )
                            }
                            if (hunter.friendCode.isNotBlank()) {
                                IconButton(
                                    onClick = { onCopyCode(hunter.friendCode) },
                                    modifier = Modifier.testTag("copy_profile_code_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copiar código do caçador",
                                        tint = sys.accent
                                    )
                                }
                            }
                        }
                    }

                    if (!isMe) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleFriend(hunter.uid) },
                                border = BorderStroke(1.dp, if (isFriend) sys.danger else sys.success),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_toggle_friend_button")
                            ) {
                                Icon(
                                    imageVector = if (isFriend) Icons.Filled.PersonRemove else Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    tint = if (isFriend) sys.danger else sys.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isFriend) "Remover" else "Adicionar",
                                    color = if (isFriend) sys.danger else sys.success,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenChallenge(hunter)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sys.gold,
                                    contentColor = Color(0xFF221A00)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_challenge_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SportsMma,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Desafiar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = sys.border.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_profile_dialog")
                ) {
                    Text("Fechar", color = sys.accent, fontWeight = FontWeight.Bold)
                }
            }
            }
        }
    }
}

@Composable
private fun ProfileMetricTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val sys = LocalSystemColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = sys.backgroundBottom.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, sys.border.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                color = sys.textMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileEquipRow(slot: String, itemName: String) {
    val sys = LocalSystemColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = null,
            tint = sys.accent,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "$slot:",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            color = sys.textMuted,
            modifier = Modifier.width(68.dp)
        )
        Text(
            text = itemName,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
