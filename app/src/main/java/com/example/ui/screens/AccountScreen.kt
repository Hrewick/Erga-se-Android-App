package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.WorkoutReminderManager
import com.example.ui.util.AvatarImageUtils
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.CONCRETE_CIRCUIT_SPEC
import com.example.data.EndurancePreference
import com.example.data.EquipmentConfig
import com.example.data.ExerciseToggle
import com.example.data.GameCatalog
import com.example.data.LocomotionPreference
import com.example.data.PlayerGameState
import com.example.data.UiSyncState
import com.example.data.WorkoutEngine
import com.example.ui.components.HunterAvatar
import com.example.ui.components.OnlineStatusDot
import com.example.ui.components.SystemBackground
import com.example.ui.components.SystemHeaderRow
import com.example.ui.components.SystemWindowCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSystemColors

@Composable
fun AccountScreen(
    state: PlayerGameState,
    userEmail: String,
    syncState: UiSyncState,
    onBack: () -> Unit,
    onSaveName: (String) -> Unit,
    onUpdatePhoto: (String) -> Unit,
    onResetPhoto: () -> Unit,
    onSelectAvatarPreset: (String) -> Unit,
    onUpdateEquipment: (EquipmentConfig, Int, EndurancePreference, LocomotionPreference, Set<String>) -> Unit,
    onSetMusicEnabled: (Boolean) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onPersistMusicVolume: (Float) -> Unit,
    onSetSfxEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetAlarmTime: (String) -> Unit,
    onTestAlert: () -> Unit,
    onSyncNow: () -> Unit,
    onResetProgress: () -> Unit,
    onSignOut: () -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val sys = LocalSystemColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val friendCode = remember(state.uid) { WorkoutEngine.getFriendCodeForUid(state.uid) }

    var nameInput by remember(state.name) { mutableStateOf(state.name) }
    var eq by remember(state.equipment) { mutableStateOf(state.equipment) }
    var dbKg by remember(state.dumbbellKg) { mutableFloatStateOf(state.dumbbellKg.toFloat()) }
    var endPref by remember(state.strArm.endurancePref) { mutableStateOf(state.strArm.endurancePref) }
    var locoPref by remember(state.strArm.locomotionPref) { mutableStateOf(state.strArm.locomotionPref) }
    var enabledEx by remember(state.strArm.enabledExercises) { mutableStateOf(ExerciseToggle.sanitize(state.strArm.enabledExercises)) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            scope.launch {
                val res = AvatarImageUtils.uriToAvatarDataUri(context, uri)
                isProcessingPhoto = false
                res.onSuccess { dataUri ->
                    onUpdatePhoto(dataUri)
                }.onFailure { err ->
                    onShowToast(err.localizedMessage ?: "Não foi possível carregar a foto.")
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetNotificationsEnabled(true)
        } else {
            onSetNotificationsEnabled(false)
            onShowToast("Permissão de notificações negada. Ative nas configurações do Android para receber lembretes.")
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = sys.panelElevated,
            title = { Text("Reiniciar progresso?", color = Color.White) },
            text = { Text("Isso voltará seu nível, XP, ouro e sombras para o Nível 1 na nuvem.", color = sys.textMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = sys.danger)
                ) { Text("Reiniciar") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancelar", color = sys.accent) }
            }
        )
    }

    SystemBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("account_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White
                    )
                }
                Text(
                    text = "LICENÇA & CONTA",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontSize = 18.sp
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SystemWindowCard(borderColor = sys.accent.copy(alpha = 0.6f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clickable(enabled = !isProcessingPhoto) {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("change_avatar_box"),
                                contentAlignment = Alignment.Center
                            ) {
                                HunterAvatar(
                                    photoUrl = state.photoUrl,
                                    avatarPresetId = state.avatarPreset,
                                    name = state.name,
                                    size = 60.dp
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(sys.accent)
                                        .border(1.dp, sys.backgroundBottom, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoCamera,
                                        contentDescription = stringResource(R.string.cd_change_photo),
                                        tint = Color(0xFF04111F),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(state.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    text = userEmail.ifBlank { "Conta Google conectada" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = sys.textMuted
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OnlineStatusDot(online = syncState !is UiSyncState.Error)
                                    Text(
                                        text = when (syncState) {
                                            UiSyncState.Loading -> "Carregando..."
                                            UiSyncState.Syncing -> "Sincronizando..."
                                            UiSyncState.Synced -> "Sincronizado com o Google"
                                            is UiSyncState.Error -> syncState.message
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (syncState is UiSyncState.Error) sys.danger else sys.success,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onSyncNow,
                                colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sync_now_button")
                            ) {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sincronizar", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(friendCode))
                                    onShowToast("Código $friendCode copiado!")
                                },
                                border = BorderStroke(1.dp, sys.border),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = sys.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(friendCode, fontFamily = JetBrainsMonoFontFamily, color = sys.accent, fontSize = 11.sp)
                            }
                        }
                    }
                }

                item {
                    SystemWindowCard {
                        SystemHeaderRow(title = "[PERFIL DO CAÇADOR]", badge = "PÚBLICO")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it.take(40) },
                                label = { Text("Nome na Guilda") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_name_input")
                            )
                            Button(
                                onClick = { onSaveName(nameInput) },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("save_name_button")
                            ) { Text("Salvar") }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isProcessingPhoto,
                                border = BorderStroke(1.dp, sys.accent.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_photo_button")
                            ) {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = sys.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isProcessingPhoto) "Processando..." else "Mudar Foto", color = sys.accent)
                            }
                            OutlinedButton(
                                onClick = onResetPhoto,
                                border = BorderStroke(1.dp, sys.border),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reset_photo_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = sys.textMuted, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Padrão", color = sys.textMuted)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Cor do Emblema", style = MaterialTheme.typography.bodySmall, color = sys.textMuted)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GameCatalog.AVATAR_PRESETS) { preset ->
                                val selected = state.avatarPreset == preset.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(preset.bgHex))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) Color(preset.accentHex) else sys.border,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectAvatarPreset(preset.id) }
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset.label,
                                        color = Color(preset.accentHex),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SystemWindowCard(borderColor = sys.purple.copy(alpha = 0.5f)) {
                        SystemHeaderRow(title = "[ÁUDIO, ALERTAS & LEMBRETES]", badge = "128 BPM")
                        EqToggleRow("Trilha de Fundo (Treino 128 BPM)", state.musicEnabled, onSetMusicEnabled)
                        if (state.musicEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = sys.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Slider(
                                    value = state.musicVolume,
                                    onValueChange = onSetMusicVolume,
                                    onValueChangeFinished = { onPersistMusicVolume(state.musicVolume) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = sys.accent,
                                        activeTrackColor = sys.accent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("music_volume_slider")
                                )
                                Text(
                                    text = "${(state.musicVolume * 100).toInt()}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = sys.accent
                                )
                            }
                        }
                        EqToggleRow("Efeitos Sonoros do Sistema", state.sfxEnabled, onSetSfxEnabled)
                        EqToggleRow("Vibração e Alertas de Descanso", state.vibrationEnabled, onSetVibrationEnabled)
                        EqToggleRow("Lembrete Diário de Treino", state.notificationsEnabled) { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !WorkoutReminderManager.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetNotificationsEnabled(enable)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val (h, m) = WorkoutReminderManager.parseAlarmTime(state.alarmTime)
                                    TimePickerDialog(
                                        context,
                                        { _, hourOfDay, minute ->
                                            onSetAlarmTime("%02d:%02d".format(hourOfDay, minute))
                                        },
                                        h,
                                        m,
                                        true
                                    ).show()
                                },
                                border = BorderStroke(1.dp, sys.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("alarm_time_button")
                            ) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = sys.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Horário: ${state.alarmTime}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !WorkoutReminderManager.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onTestAlert()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = sys.purple, contentColor = Color.White),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("test_alert_button")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Testar", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    SystemWindowCard {
                        SystemHeaderRow(title = "[EQUIPAMENTOS DE TREINO]", badge = "ADAPTATIVO")
                        EqToggleRow("Halteres", eq.dumbbells) { eq = eq.copy(dumbbells = it) }
                        if (eq.dumbbells) {
                            Text(
                                text = "Carga máxima dos halteres: ${dbKg.toInt()} kg",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = sys.accent
                            )
                            Slider(
                                value = dbKg,
                                onValueChange = { dbKg = it },
                                valueRange = 2f..80f,
                                colors = SliderDefaults.colors(thumbColor = sys.accent, activeTrackColor = sys.accent)
                            )
                        }
                        EqToggleRow("Barra Fixa", eq.pullupBar) { eq = eq.copy(pullupBar = it) }
                        EqToggleRow("Paralelas", eq.dipBars) { eq = eq.copy(dipBars = it) }
                        EqToggleRow("Elásticos", eq.bands) { eq = eq.copy(bands = it) }
                        EqToggleRow("Treino de Pegada", eq.grip) { eq = eq.copy(grip = it) }
                        EqToggleRow("Corrida ao Ar Livre", eq.running) { eq = eq.copy(running = it) }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Preferência de Resistência / Core (Diária, Boss e Penalidade)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = sys.accent
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EndurancePreference.entries) { pref ->
                                val selected = endPref == pref
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) sys.accent.copy(alpha = 0.2f) else sys.backgroundBottom.copy(alpha = 0.7f))
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) sys.accent else sys.border,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { endPref = pref }
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("pref_end_${pref.key}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pref.label,
                                        color = if (selected) Color.White else sys.textMuted,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Preferência de Cardio / Locomoção (Zona de Penalidade)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = sys.purple
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LocomotionPreference.entries) { pref ->
                                val selected = locoPref == pref
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) sys.purple.copy(alpha = 0.22f) else sys.backgroundBottom.copy(alpha = 0.7f))
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) sys.purple else sys.border,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { locoPref = pref }
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("pref_loco_${pref.key}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pref.label,
                                        color = if (selected) Color.White else sys.textMuted,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Exercícios Ativos (múltipla escolha — deixe de fora o que não quiser)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = sys.success
                        )
                        Spacer(Modifier.height(6.dp))
                        ExerciseToggle.entries.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowItems.forEach { ex ->
                                    val selected = ex.key in enabledEx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) sys.success.copy(alpha = 0.2f)
                                                else sys.backgroundBottom.copy(alpha = 0.7f)
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) sys.success else sys.border,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                enabledEx = if (selected && enabledEx.size > 1) {
                                                    enabledEx - ex.key
                                                } else if (!selected) {
                                                    enabledEx + ex.key
                                                } else enabledEx
                                            }
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 6.dp, vertical = 10.dp)
                                            .testTag("ex_toggle_${ex.key}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ex.label,
                                            color = if (selected) Color.White else sys.textMuted,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        if (locoPref == LocomotionPreference.CIRCUIT) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = sys.purple.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, sys.purple.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Circuito Leve: $CONCRETE_CIRCUIT_SPEC",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onUpdateEquipment(eq, dbKg.toInt(), endPref, locoPref, enabledEx) },
                            colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("apply_equipment_button")
                        ) { Text("Aplicar Equipamentos e Preferências", fontWeight = FontWeight.Bold) }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            border = BorderStroke(1.dp, sys.danger.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) { Text("Resetar Nível", color = sys.danger) }
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = sys.danger, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sair do Google", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
