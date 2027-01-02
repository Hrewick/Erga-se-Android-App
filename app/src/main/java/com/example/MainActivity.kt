package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.ErgaSeAudioEngine
import com.example.auth.signOutGoogle
import com.example.data.AppUpdateChecker
import com.example.data.AppVersionInfo
import com.example.data.BrasiliaTime
import com.example.data.ErgaSeRepository
import com.example.data.MainTab
import com.example.data.UiSyncState
import com.example.notifications.WorkoutReminderManager
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.ErgaSeBottomBar
import com.example.ui.components.SystemBackground
import com.example.ui.components.SystemToastOverlay
import com.example.ui.components.SystemWindowCard
import com.example.ui.components.TopSystemBar
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DailyScreen
import com.example.ui.screens.GuildScreen
import com.example.ui.screens.LaunchIntroScreen
import com.example.ui.screens.PortalsCastleScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.StatusEquipScreen
import com.example.ui.theme.ErgaSeTheme
import com.example.viewmodel.ErgaSeViewModel
import com.example.viewmodel.SystemFeedbackEvent
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WorkoutReminderManager.ensureChannels(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            ErgaSeTheme {
                AppNavigation()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            ErgaSeAudioEngine.releaseMusic()
        }
    }
}

@Composable
private fun AppNavigation() {
    val context = LocalContext.current
    val isFirebaseInitialized = remember { FirebaseApp.getApps(context).isNotEmpty() }
    if (!isFirebaseInitialized) {
        MissingFirebaseConfigScreen()
        return
    }

    val auth = Firebase.auth
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var introDone by rememberSaveable { mutableStateOf(false) }
    var shellDataReady by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<AppVersionInfo?>(null) }
    var dismissedUpdateCode by rememberSaveable { mutableStateOf(0L) }
    var lastUpdateCheckMs by rememberSaveable { mutableStateOf(0L) }
    val appScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun triggerVersionCheck(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdateCheckMs < 60_000L) return
        lastUpdateCheckMs = now
        appScope.launch {
            val found = AppUpdateChecker.checkForUpdate(context)
            if (found != null) {
                availableUpdate = found
            }
        }
    }

    LaunchedEffect(Unit) {
        triggerVersionCheck(force = true)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                triggerVersionCheck(force = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    val isDataReady = user == null || shellDataReady

    Box(modifier = Modifier.fillMaxSize()) {
        if (user == null) {
            AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
        } else {
            key(user.uid) {
                ErgaSeAuthenticatedShell(
                    currentUserId = user.uid,
                    userEmail = user.email ?: "",
                    displayName = user.displayName ?: "Caçador",
                    photoUrl = user.photoUrl?.toString() ?: "",
                    onSignedOut = {
                        shellDataReady = false
                        currentUser = null
                    },
                    onSyncReadyChanged = { ready -> shellDataReady = ready }
                )
            }
        }

        AnimatedVisibility(
            visible = !introDone,
            exit = fadeOut(tween(420, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 1.05f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        ) {
            LaunchIntroScreen(
                isDataReady = isDataReady,
                onFinished = { introDone = true }
            )
        }

        val updateInfo = availableUpdate
        val hasValidDownload = updateInfo != null && com.example.data.AppUpdateChecker.isValidHttpsUrl(updateInfo.downloadUrl)
        if (introDone && updateInfo != null && ((updateInfo.forceUpdate && hasValidDownload) || dismissedUpdateCode != updateInfo.latestVersionCode)) {
            AppUpdateDialog(
                info = updateInfo,
                onDismiss = { dismissedUpdateCode = updateInfo.latestVersionCode }
            )
        }
    }
}

@Composable
private fun MissingFirebaseConfigScreen() {
    SystemBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            SystemWindowCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.firebase_missing_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.firebase_missing_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ErgaSeAuthenticatedShell(
    currentUserId: String,
    userEmail: String,
    displayName: String,
    photoUrl: String,
    onSignedOut: () -> Unit,
    onSyncReadyChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: ErgaSeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ErgaSeViewModel(
                    repository = ErgaSeRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialPhotoUrl = photoUrl
                )
            }
        }
    )

    val state by viewModel.state.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    LaunchedEffect(syncState) {
        onSyncReadyChanged(syncState !is UiSyncState.Loading)
    }
    val activeNotice by viewModel.activeNotice.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val restSecondsLeft by viewModel.restSecondsLeft.collectAsStateWithLifecycle()
    val restLabel by viewModel.restLabel.collectAsStateWithLifecycle()
    val trialTimerLeft by viewModel.trialTimerLeft.collectAsStateWithLifecycle()
    val raidRoom by viewModel.raidRoom.collectAsStateWithLifecycle()
    val isAttackingBoss by viewModel.isAttackingBoss.collectAsStateWithLifecycle()
    val hunters by viewModel.hunters.collectAsStateWithLifecycle()
    val activeRaid by viewModel.activeRaid.collectAsStateWithLifecycle()
    val raidContributions by viewModel.raidContributions.collectAsStateWithLifecycle()
    val challenges by viewModel.challenges.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(MainTab.DAILY) }
    var showAccount by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isInForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isInForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isInForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            ErgaSeAudioEngine.updateMusicState(muted = true, musicEnabled = false, volume = 0f, inForeground = false)
        }
    }

    LaunchedEffect(state.muted, state.musicEnabled, state.musicVolume, isInForeground) {
        ErgaSeAudioEngine.updateMusicState(
            muted = state.muted,
            musicEnabled = state.musicEnabled,
            volume = state.musicVolume,
            inForeground = isInForeground
        )
    }

    LaunchedEffect(state.notificationsEnabled, state.alarmTime) {
        WorkoutReminderManager.scheduleDailyReminder(context, state.alarmTime, state.notificationsEnabled)
    }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { event ->
            val cur = viewModel.state.value
            when (event) {
                SystemFeedbackEvent.Check -> {
                    ErgaSeAudioEngine.playCheck(cur.muted, cur.sfxEnabled)
                    ErgaSeAudioEngine.vibrate(context, cur.vibrationEnabled)
                }
                SystemFeedbackEvent.LevelUp -> {
                    ErgaSeAudioEngine.playLevelUp(cur.muted, cur.sfxEnabled)
                    ErgaSeAudioEngine.vibrate(context, cur.vibrationEnabled, strong = true)
                }
                SystemFeedbackEvent.BossHit -> {
                    ErgaSeAudioEngine.playBossHit(cur.muted, cur.sfxEnabled)
                    ErgaSeAudioEngine.vibrate(context, cur.vibrationEnabled, strong = true)
                }
                SystemFeedbackEvent.Purchase -> {
                    ErgaSeAudioEngine.playPurchase(cur.muted, cur.sfxEnabled)
                    ErgaSeAudioEngine.vibrate(context, cur.vibrationEnabled)
                }
                SystemFeedbackEvent.Alert -> {
                    ErgaSeAudioEngine.playAlert(cur.muted, cur.sfxEnabled)
                    ErgaSeAudioEngine.vibrate(context, cur.vibrationEnabled, strong = true)
                    WorkoutReminderManager.postTestAlert(context)
                }
                is SystemFeedbackEvent.TimerDone -> {
                    ErgaSeAudioEngine.playTimerDone(cur.muted, cur.sfxEnabled)
                    ErgaSeAudioEngine.vibrate(context, cur.vibrationEnabled, strong = true)
                    WorkoutReminderManager.postTimerFinished(context, event.label, event.isBossTrial)
                }
            }
        }
    }

    LaunchedEffect(activeNotice?.id) {
        val current = activeNotice
        if (current != null) {
            delay(current.durationMs)
            viewModel.dismissNotice()
        }
    }

    ErgaSeTheme(penaltyMode = state.penaltyMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showAccount) {
                AccountScreen(
                    state = state,
                    userEmail = userEmail,
                    syncState = syncState,
                    onBack = { showAccount = false },
                    onSaveName = viewModel::saveHunterName,
                    onUpdatePhoto = viewModel::updateProfilePhoto,
                    onResetPhoto = viewModel::resetProfilePhotoToGoogle,
                    onSelectAvatarPreset = viewModel::selectAvatarPreset,
                    onSelectFrame = viewModel::selectAvatarFrame,
                    onSelectBanner = viewModel::selectProfileBanner,
                    onSelectBioQuote = viewModel::selectBioQuote,
                    onUpdateEquipment = viewModel::updateEquipment,
                    onSetMusicEnabled = viewModel::setMusicEnabled,
                    onSetMusicVolume = viewModel::setMusicVolume,
                    onPersistMusicVolume = viewModel::persistMusicVolume,
                    onSetSfxEnabled = viewModel::setSfxEnabled,
                    onSetVibrationEnabled = viewModel::setVibrationEnabled,
                    onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                    onSetAlarmTime = viewModel::setAlarmTime,
                    onTestAlert = viewModel::triggerTestAlert,
                    onSyncNow = viewModel::syncNow,
                    onResetProgress = viewModel::resetProgress,
                    onSignOut = {
                        ErgaSeAudioEngine.releaseMusic()
                        signOutGoogle(credentialManager, scope, onComplete = onSignedOut)
                    },
                    onShowToast = viewModel::showToast
                )
            } else {
                SystemBackground {
                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            TopSystemBar(
                                state = state,
                                brasiliaClock = BrasiliaTime.getClockString(nowMs),
                                onOpenAccount = { showAccount = true },
                                onToggleMute = viewModel::toggleMuted
                            )
                        },
                        bottomBar = {
                            ErgaSeBottomBar(
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it }
                            )
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (activeTab) {
                                MainTab.DAILY -> DailyScreen(
                                    state = state,
                                    nowMs = nowMs,
                                    restSecondsLeft = restSecondsLeft,
                                    restLabel = restLabel,
                                    onToggleCheck = viewModel::toggleDailyCheck,
                                    onRotateCycle = viewModel::rotateWorkoutCycle,
                                    onStartRest = viewModel::startRestTimer,
                                    onCancelRest = viewModel::cancelRestTimer,
                                    onClaimDaily = viewModel::claimDailyMission,
                                    onTriggerPenalty = { viewModel.triggerPenaltyMode() },
                                    onTogglePenaltyCheck = viewModel::togglePenaltyCheck,
                                    onCompletePenalty = viewModel::completePenaltyMode,
                                    onActivateShadowAid = viewModel::activateShadowAid
                                )
                                MainTab.STATUS -> StatusEquipScreen(
                                    state = state,
                                    nowMs = nowMs,
                                    onAllocateStat = viewModel::allocateStat,
                                    onAllocateMana = viewModel::allocateManaStat,
                                    onAttemptPromotion = viewModel::attemptRankPromotion,
                                    onToggleEquipItem = viewModel::toggleEquipItem,
                                    onSellItem = viewModel::sellItem,
                                    onToggleShadow = viewModel::toggleEquipShadow,
                                    onSelectCompanionShadow = viewModel::selectCompanionShadow,
                                    onActivateShadowAid = viewModel::activateShadowAid,
                                    onUnlockShadowSlot = viewModel::unlockNextShadowSlot,
                                    onToggleEquipRune = viewModel::toggleEquipRune,
                                    onSellRune = viewModel::sellRune,
                                    onStartClassTrial = viewModel::startClassTrial,
                                    onStartHiddenClassTrial = viewModel::startHiddenClassTrial,
                                    onCompleteTrialRound = viewModel::completeClassTrialRound,
                                    onFailClassTrial = { viewModel.failClassTrial() },
                                    onEquipNormalClass = viewModel::equipNormalClass,
                                    onEquipHiddenClass = viewModel::equipHiddenClass
                                )
                                MainTab.PORTALS -> PortalsCastleScreen(
                                    state = state,
                                    nowMs = nowMs,
                                    onEnterPortal = viewModel::enterPortal,
                                    onTogglePortalCheck = viewModel::togglePortalCheck,
                                    onCompletePortal = viewModel::completeActivePortal,
                                    onAbandonPortal = viewModel::abandonPortal,
                                    onConquerCastleFloor = viewModel::conquerCastleFloor,
                                    onUseConsumable = viewModel::useConsumable,
                                    onActivateShadowAid = viewModel::activateShadowAid
                                )
                                MainTab.GUILD -> GuildScreen(
                                    state = state,
                                    nowMs = nowMs,
                                    currentUserId = currentUserId,
                                    hunters = hunters,
                                    raid = activeRaid,
                                    contributions = raidContributions,
                                    challenges = challenges,
                                    raidRoom = raidRoom,
                                    isAttackingBoss = isAttackingBoss,
                                    trialTimerLeft = trialTimerLeft,
                                    onChangeRaidRoom = viewModel::changeRaidRoom,
                                    onSelectTrialOption = viewModel::selectBossTrialOption,
                                    onStartTrialTimer = viewModel::startBossTrialTimer,
                                    onCompleteTrial = viewModel::completeBossTrial,
                                    onAttackBoss = viewModel::attackWeeklyBoss,
                                    onClaimBossReward = viewModel::claimWeeklyBossReward,
                                    onAddFriendByCode = viewModel::addFriendByCode,
                                    onToggleFriend = viewModel::toggleFriend,
                                    onSendChallenge = viewModel::sendChallenge,
                                    onCompleteChallenge = viewModel::completeChallenge,
                                    onShowToast = viewModel::showToast
                                )
                                MainTab.SHOP -> ShopScreen(
                                    state = state,
                                    nowMs = nowMs,
                                    onBuyItem = viewModel::buyItem,
                                    onUseConsumable = viewModel::useConsumable,
                                    onSellConsumable = viewModel::sellConsumable,
                                    onBuyRune = viewModel::buyRune,
                                    onSellRune = viewModel::sellRune
                                )
                            }
                        }
                    }
                }
            }

            SystemToastOverlay(
                message = activeNotice?.message,
                priority = activeNotice?.priority ?: com.example.viewmodel.NoticePriority.INFO,
                onDismiss = viewModel::dismissNotice,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showAccount) 16.dp else 86.dp)
            )
        }
    }
}
