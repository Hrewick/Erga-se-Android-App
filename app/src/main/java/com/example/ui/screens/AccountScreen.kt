package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.EquipmentConfig
import com.example.data.GameCatalog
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
    onSelectAvatarPreset: (String) -> Unit,
    onUpdateEquipment: (EquipmentConfig, Int) -> Unit,
    onSyncNow: () -> Unit,
    onResetProgress: () -> Unit,
    onSignOut: () -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val sys = LocalSystemColors.current
    val clipboard = LocalClipboardManager.current
    val friendCode = remember(state.uid) { WorkoutEngine.getFriendCodeForUid(state.uid) }

    var nameInput by remember(state.name) { mutableStateOf(state.name) }
    var eq by remember(state.equipment) { mutableStateOf(state.equipment) }
    var dbKg by remember(state.dumbbellKg) { mutableFloatStateOf(state.dumbbellKg.toFloat()) }
    var showResetDialog by remember { mutableStateOf(false) }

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
                            HunterAvatar(
                                photoUrl = state.photoUrl,
                                avatarPresetId = state.avatarPreset,
                                name = state.name,
                                size = 56.dp
                            )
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
                                        color = if (syncState is UiSyncState.Error) sys.danger else sys.success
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
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onSaveName(nameInput) },
                                modifier = Modifier.height(52.dp)
                            ) { Text("Salvar") }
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
                                        .padding(horizontal = 14.dp, vertical = 14.dp)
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
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onUpdateEquipment(eq, dbKg.toInt()) },
                            colors = ButtonDefaults.buttonColors(containerColor = sys.accent, contentColor = Color(0xFF04111F)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) { Text("Aplicar Equipamentos", fontWeight = FontWeight.Bold) }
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
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
