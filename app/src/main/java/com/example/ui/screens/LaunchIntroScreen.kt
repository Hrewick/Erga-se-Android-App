package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class LaunchPhase {
    SPLASH,
    LOADING,
    TITLE
}

private val LAUNCH_TIPS = listOf(
    "Conclua a Missão Diária antes de 00:00 BRT para evitar a Zona de Penalidade.",
    "FOR eleva carga e dano no Boss. AGI reduz descanso e melhora estabilidade.",
    "VIT reduz fadiga na escada S1–S4 e aumenta sua tolerância de volume.",
    "INT aumenta o Ouro ganho e soma com SEN para acelerar seu XP.",
    "Poção de Cura na Loja protege sua sequência automaticamente em faltas.",
    "A Semana 4 é Deload real: recupere energia antes de iniciar o próximo ciclo."
)

@Composable
fun LaunchIntroScreen(
    isDataReady: Boolean,
    onFinished: () -> Unit
) {
    val sys = LocalSystemColors.current
    val latestReady by rememberUpdatedState(isDataReady)

    var phase by remember { mutableStateOf(LaunchPhase.SPLASH) }
    var progress by remember { mutableFloatStateOf(0f) }
    var tipIndex by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("Despertando o Sistema...") }

    // Rotate tips smoothly while loading
    LaunchedEffect(phase) {
        if (phase == LaunchPhase.LOADING) {
            while (isActive) {
                delay(2400L)
                tipIndex = (tipIndex + 1) % LAUNCH_TIPS.size
            }
        }
    }

    // Sequence: fast Logo Splash -> Key Art Loading (0..100%) -> Title Screen with animated "Entrar"
    LaunchedEffect(Unit) {
        delay(680L)
        phase = LaunchPhase.LOADING

        val startMs = System.currentTimeMillis()
        val minDisplayMs = 1550L
        val maxWaitMs = 3600L // Offline-safe cap so app never stalls on launch

        while (progress < 1f) {
            val elapsed = System.currentTimeMillis() - startMs
            val readyToComplete = (latestReady && elapsed >= minDisplayMs) || elapsed >= maxWaitMs

            val target = when {
                readyToComplete -> 1f
                elapsed < 500L -> 0.28f
                elapsed < 1050L -> 0.64f
                else -> 0.88f
            }

            val step = if (readyToComplete) 0.055f else 0.022f
            progress = (progress + step).coerceAtMost(target)

            statusText = when {
                progress < 0.30f -> "Despertando o Sistema..."
                progress < 0.65f -> "Sincronizando caçador e guilda..."
                progress < 0.99f -> "Calibrando treinos STR–ARM..."
                else -> "Sistema pronto!"
            }

            delay(28L)
        }

        delay(220L)
        phase = LaunchPhase.TITLE
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(sys.backgroundBottom)
            .testTag("launch_intro_screen")
    ) {
        // Key Art backdrop stays mounted across LOADING and TITLE phases for zero flicker
        AnimatedVisibility(
            visible = phase != LaunchPhase.SPLASH,
            enter = fadeIn(tween(380, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(240))
        ) {
            KeyArtStage(
                phase = phase,
                progress = progress,
                statusText = statusText,
                tipText = LAUNCH_TIPS[tipIndex],
                onStartClick = onFinished
            )
        }

        // Fast Logo Splash Screen
        AnimatedVisibility(
            visible = phase == LaunchPhase.SPLASH,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(320, easing = FastOutSlowInEasing))
        ) {
            LogoSplashContent()
        }
    }
}

@Composable
private fun LogoSplashContent() {
    val sys = LocalSystemColors.current
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.app_icon_ergase_1798648803020)
    } else null

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        sys.accent.copy(alpha = 0.22f),
                        sys.backgroundTop,
                        sys.backgroundBottom
                    )
                )
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = appeared,
            enter = fadeIn(tween(300)) + scaleIn(
                initialScale = 0.82f,
                animationSpec = tween(420, easing = FastOutSlowInEasing)
            )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(24.dp, CircleShape, ambientColor = sys.accent, spotColor = sys.accent)
                        .clip(CircleShape)
                        .border(2.dp, sys.accent.copy(alpha = 0.85f), CircleShape)
                        .background(sys.panel)
                ) {
                    AsyncImage(
                        model = R.drawable.app_icon_ergase_1798648803020,
                        contentDescription = stringResource(R.string.cd_launch_logo),
                        placeholder = logoPreview,
                        error = logoPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "ERGA-SE",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 5.sp,
                        color = Color.White
                    )
                    Text(
                        text = "SISTEMA DE EVOLUÇÃO",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 2.6.sp,
                        color = sys.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyArtStage(
    phase: LaunchPhase,
    progress: Float,
    statusText: String,
    tipText: String,
    onStartClick: () -> Unit
) {
    val sys = LocalSystemColors.current
    val keyArtPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_launch_key_art_clean_1798662132256)
    } else null

    val motion = rememberInfiniteTransition(label = "key_art_motion")
    val zoom by motion.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zoom"
    )
    val buttonPulse by motion.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "btn_pulse"
    )
    val glowAlpha by motion.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val pct = (progress * 100f).toInt().coerceIn(0, 100)

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_launch_key_art_clean_1798662132256,
            contentDescription = stringResource(R.string.cd_launch_key_art),
            placeholder = keyArtPreview,
            error = keyArtPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                }
        )

        // Top dark scrim for crisp title readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.36f)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to sys.backgroundBottom.copy(alpha = 0.90f),
                        0.55f to sys.backgroundBottom.copy(alpha = 0.45f),
                        1.0f to Color.Transparent
                    )
                )
        )

        // Bottom dark scrim for loading bar or Title Screen CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.42f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to sys.backgroundBottom.copy(alpha = 0.72f),
                        1.0f to sys.backgroundBottom.copy(alpha = 0.97f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Prominent Key Art Title Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = sys.backgroundBottom.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, sys.accent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = if (phase == LaunchPhase.TITLE) "SISTEMA PRONTO · STR–ARM" else "STR–ARM · SYSTEM ONLINE",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 2.sp,
                        color = if (phase == LaunchPhase.TITLE) sys.gold else sys.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "ERGA-SE",
                    style = MaterialTheme.typography.displayMedium.copy(
                        shadow = Shadow(
                            color = sys.accent.copy(alpha = 0.85f),
                            offset = Offset(0f, 0f),
                            blurRadius = 28f
                        )
                    ),
                    fontWeight = FontWeight.Black,
                    letterSpacing = 6.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "DESPERTE SEU PODER REAL",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    color = sys.gold.copy(alpha = 0.95f),
                    textAlign = TextAlign.Center
                )
            }

            // Bottom Region: switches smoothly from Loading Bar (0-100%) to Title Screen "ENTRAR" Button
            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    (fadeIn(tween(340)) + slideInVertically(tween(340)) { it / 3 }) togetherWith
                        fadeOut(tween(220))
                },
                label = "launch_bottom_phase"
            ) { currentPhase ->
                if (currentPhase == LaunchPhase.TITLE) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onStartClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = sys.accent,
                                contentColor = sys.backgroundBottom
                            ),
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = Color.White.copy(alpha = glowAlpha * 0.7f)
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 10.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .graphicsLayer {
                                    scaleX = buttonPulse
                                    scaleY = buttonPulse
                                }
                                .shadow(
                                    elevation = 18.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = sys.accent.copy(alpha = glowAlpha),
                                    spotColor = sys.accent.copy(alpha = glowAlpha)
                                )
                                .testTag("title_start_button")
                        ) {
                            Text(
                                text = "ENTRAR",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                letterSpacing = 3.sp
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "TOQUE PARA INICIAR SUA JORNADA",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.8.sp,
                            color = sys.textPrimary.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Text(
                                text = "$pct%",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = sys.accent,
                                modifier = Modifier.testTag("launch_progress_pct")
                            )
                        }

                        // Glowing smooth 0-100% progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(sys.backgroundBottom.copy(alpha = 0.9f))
                                .border(1.dp, sys.accent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(sys.accent, sys.purple, sys.gold)
                                        )
                                    )
                            )
                        }

                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = "DICA: $tipText",
                            style = MaterialTheme.typography.bodySmall,
                            color = sys.textPrimary.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            modifier = Modifier
                                .alpha(0.95f)
                                .padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
