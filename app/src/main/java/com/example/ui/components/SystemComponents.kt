package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cyclone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Cyclone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameCatalog
import com.example.data.MainTab
import com.example.data.PlayerGameState
import com.example.data.ProfileCustomization
import com.example.data.WorkoutEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors
import com.example.ui.util.AvatarImageUtils

@Composable
fun SystemBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val sys = LocalSystemColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(sys.backgroundTop, sys.backgroundBottom, sys.backgroundBottom)
                )
            )
    ) {
        content()
    }
}

@Composable
fun SystemWindowCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val sys = LocalSystemColors.current
    val resolvedBorder = borderColor ?: sys.border
    val resolvedBg = backgroundColor ?: sys.panel
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = resolvedBg.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, resolvedBorder.copy(alpha = 0.85f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            resolvedBorder.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun SystemHeaderRow(
    title: String,
    badge: String,
    badgeColor: Color? = null
) {
    val sys = LocalSystemColors.current
    val accent = badgeColor ?: sys.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = badge,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = accent
            )
        }
    }
}

@Composable
fun GlowProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color? = null,
    height: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val sys = LocalSystemColors.current
    val resolvedTrack = trackColor ?: sys.backgroundBottom
    val safeProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(resolvedTrack)
            .border(1.dp, sys.border.copy(alpha = 0.65f), RoundedCornerShape(999.dp))
    ) {
        if (safeProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(safeProgress)
                    .height(height)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(color.copy(alpha = 0.72f), color)
                        )
                    )
            )
        }
    }
}

@Composable
fun HunterAvatar(
    photoUrl: String,
    avatarPresetId: String,
    name: String,
    size: Dp = 40.dp,
    borderColor: Color? = null,
    frameId: String? = null
) {
    val sys = LocalSystemColors.current
    val preset = GameCatalog.AVATAR_PRESETS.firstOrNull { it.id == avatarPresetId }
        ?: GameCatalog.AVATAR_PRESETS.first()
    val stroke = borderColor ?: Color(preset.accentHex)
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
    val frame = if (!frameId.isNullOrBlank()) ProfileCustomization.findFrame(frameId) else null
    val outerPad = when {
        frame == null -> 0.dp
        frame.isDualRing -> 3.dp
        else -> 1.5.dp
    }
    val innerCorner = 10.dp
    val innerBorderBrush = if (frame != null) {
        Brush.linearGradient(listOf(Color(frame.primaryHex), Color(frame.secondaryHex), Color(frame.primaryHex)))
    } else {
        Brush.linearGradient(listOf(stroke.copy(alpha = 0.85f), stroke.copy(alpha = 0.85f)))
    }

    Box(
        modifier = Modifier
            .size(size + outerPad * 2)
            .then(
                if (frame != null && frame.isDualRing) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(frame.primaryHex).copy(alpha = 0.85f),
                                Color(frame.secondaryHex).copy(alpha = 0.45f),
                                Color(frame.primaryHex).copy(alpha = 0.85f)
                            )
                        ),
                        shape = RoundedCornerShape(innerCorner + outerPad)
                    )
                } else {
                    Modifier
                }
            )
            .padding(outerPad),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(innerCorner))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(preset.bgHex), sys.backgroundBottom)
                    )
                )
                .border(
                    width = if (frame != null) 1.75.dp else 1.5.dp,
                    brush = innerBorderBrush,
                    shape = RoundedCornerShape(innerCorner)
                ),
            contentAlignment = Alignment.Center
        ) {
            val localBitmap = remember(photoUrl) {
                if (photoUrl.startsWith("data:image/")) {
                    AvatarImageUtils.decodeDataUriToBitmap(photoUrl)?.asImageBitmap()
                } else {
                    null
                }
            }
            if (localBitmap != null) {
                Image(
                    bitmap = localBitmap,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else if (photoUrl.isNotBlank() && photoUrl.startsWith("http")) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    color = stroke,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TopSystemBar(
    state: PlayerGameState,
    brasiliaClock: String,
    onOpenAccount: () -> Unit,
    onToggleMute: () -> Unit
) {
    val sys = LocalSystemColors.current
    val rank = WorkoutEngine.getRank(state.level)

    Surface(
        color = sys.backgroundBottom.copy(alpha = 0.94f),
        border = BorderStroke(0.dp, Color.Transparent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenAccount)
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag("open_account_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HunterAvatar(
                        photoUrl = state.photoUrl,
                        avatarPresetId = state.avatarPreset,
                        name = state.name,
                        size = 40.dp,
                        borderColor = sys.accent,
                        frameId = state.strArm.selectedFrameId
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ERGA-SE",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${rank.name.uppercase()} · NV.${state.level} · BRT $brasiliaClock",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = sys.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Gold pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(sys.gold.copy(alpha = 0.12f))
                        .border(1.dp, sys.gold.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MonetizationOn,
                        contentDescription = "Ouro",
                        tint = sys.gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = state.gold.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = sys.gold
                    )
                }

                // Audio mute button (48dp touch target preserved)
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("toggle_audio_button")
                ) {
                    Icon(
                        imageVector = if (state.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_toggle_audio),
                        tint = if (state.muted) sys.textMuted else sys.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(sys.border.copy(alpha = 0.8f))
            )
        }
    }
}

private data class NavTabMeta(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_TABS = listOf(
    NavTabMeta(MainTab.DAILY, R.string.nav_daily, Icons.AutoMirrored.Filled.DirectionsRun, Icons.AutoMirrored.Filled.DirectionsRun),
    NavTabMeta(MainTab.STATUS, R.string.nav_status, Icons.Filled.Assessment, Icons.Outlined.Assessment),
    NavTabMeta(MainTab.PORTALS, R.string.nav_portals, Icons.Filled.Cyclone, Icons.Outlined.Cyclone),
    NavTabMeta(MainTab.GUILD, R.string.nav_guild, Icons.Filled.Shield, Icons.Outlined.Shield),
    NavTabMeta(MainTab.SHOP, R.string.nav_shop, Icons.Filled.Storefront, Icons.Outlined.Storefront)
)

@Composable
fun ErgaSeBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    val sys = LocalSystemColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(sys.border.copy(alpha = 0.85f))
        )
        NavigationBar(
            containerColor = sys.backgroundBottom.copy(alpha = 0.96f),
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            NAV_TABS.forEach { item ->
                val selected = item.tab == activeTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(item.tab) },
                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = stringResource(item.labelRes),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(item.labelRes),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = sys.accent,
                        selectedTextColor = sys.accent,
                        indicatorColor = sys.accent.copy(alpha = 0.16f),
                        unselectedIconColor = sys.textMuted,
                        unselectedTextColor = sys.textMuted
                    )
                )
            }
        }
    }
}

@Composable
fun SystemToastOverlay(
    message: String?,
    modifier: Modifier = Modifier,
    priority: com.example.viewmodel.NoticePriority = com.example.viewmodel.NoticePriority.INFO,
    onDismiss: () -> Unit = {}
) {
    val sys = LocalSystemColors.current
    val borderColor = when (priority) {
        com.example.viewmodel.NoticePriority.SUCCESS -> sys.success
        com.example.viewmodel.NoticePriority.WARNING -> sys.gold
        com.example.viewmodel.NoticePriority.BLOCKED -> sys.danger.copy(alpha = 0.85f)
        com.example.viewmodel.NoticePriority.INFO -> sys.accent.copy(alpha = 0.78f)
    }
    val iconVec = when (priority) {
        com.example.viewmodel.NoticePriority.SUCCESS -> androidx.compose.material.icons.Icons.Filled.CheckCircle
        com.example.viewmodel.NoticePriority.WARNING -> androidx.compose.material.icons.Icons.Filled.Warning
        com.example.viewmodel.NoticePriority.BLOCKED -> androidx.compose.material.icons.Icons.Filled.Lock
        com.example.viewmodel.NoticePriority.INFO -> Icons.Filled.AutoAwesome
    }
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut(),
        modifier = modifier
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = sys.panelElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.2.dp, borderColor),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(onClick = onDismiss)
                    .testTag("system_toast_banner")
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = iconVec,
                        contentDescription = null,
                        tint = borderColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("system_toast_dismiss")
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Filled.Close,
                            contentDescription = "Dispensar aviso",
                            tint = sys.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubTabSegmentedRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val sys = LocalSystemColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(sys.backgroundBottom.copy(alpha = 0.75f))
            .border(1.dp, sys.border, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tabs.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) sys.accent.copy(alpha = 0.2f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) sys.accent.copy(alpha = 0.7f) else Color.Transparent,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable { onSelect(idx) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 10.dp, horizontal = 8.dp)
                    .testTag("subtab_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.sp,
                    color = if (selected) Color.White else sys.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OnlineStatusDot(online: Boolean) {
    val sys = LocalSystemColors.current
    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(if (online) sys.success else sys.textMuted)
    )
}

@Composable
fun FeatureBulletRow(text: String) {
    val sys = LocalSystemColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = sys.accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = sys.textPrimary
        )
    }
}

@Composable
fun SystemHeroBanner(
    imageRes: Int,
    contentDescription: String,
    eyebrow: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String? = null,
    badgeIcon: ImageVector? = null,
    accentColor: Color? = null,
    badgeColor: Color? = null,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val sys = LocalSystemColors.current
    val resolvedAccent = accentColor ?: sys.accent
    val resolvedBadge = badgeColor ?: resolvedAccent
    val resolvedBorder = borderColor ?: resolvedAccent.copy(alpha = 0.55f)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(imageRes)
    } else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 7.2f)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, resolvedBorder, RoundedCornerShape(16.dp))
    ) {
        AsyncImage(
            model = imageRes,
            contentDescription = contentDescription,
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
                        0.58f to sys.backgroundBottom.copy(alpha = 0.76f),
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
                        1.0f to sys.backgroundBottom.copy(alpha = 0.70f)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = resolvedAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = eyebrow,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = resolvedAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!badgeText.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = sys.backgroundBottom.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, resolvedBadge.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (badgeIcon != null) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = resolvedBadge,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = badgeText,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = resolvedBadge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(0.76f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = sys.textPrimary.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

