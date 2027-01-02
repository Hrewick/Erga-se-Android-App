package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivePortalSession
import com.example.data.BrasiliaTime
import com.example.data.ChallengeDoc
import com.example.data.ClassRuneSystem
import com.example.data.ConsumableId
import com.example.data.DailyBossTracker
import com.example.data.EquipSlot
import com.example.data.EquipmentConfig
import com.example.data.ErgaSeRepository
import com.example.data.ExerciseToggle
import com.example.data.GameCatalog
import com.example.data.HunterCard
import com.example.data.LootDropResult
import com.example.data.LootSource
import com.example.data.PenaltySeverity
import com.example.data.PlayerGameState
import com.example.data.PortalTemplate
import com.example.data.ProfileCustomization
import com.example.data.RaidContributionDoc
import com.example.data.RaidDoc
import com.example.data.ShadowUnit
import com.example.data.StatKey
import com.example.data.StrArmFormulas
import com.example.data.UiSyncState
import com.example.data.WorkoutEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

sealed interface SystemFeedbackEvent {
    data object Check : SystemFeedbackEvent
    data object LevelUp : SystemFeedbackEvent
    data object BossHit : SystemFeedbackEvent
    data object Purchase : SystemFeedbackEvent
    data object Alert : SystemFeedbackEvent
    data class TimerDone(val label: String, val isBossTrial: Boolean) : SystemFeedbackEvent
}

enum class NoticePriority(val rank: Int, val defaultDurationMs: Long) {
    INFO(1, 2600L),
    BLOCKED(2, 2800L),
    WARNING(3, 3400L),
    SUCCESS(4, 3400L)
}

data class SystemNotice(
    val id: Long,
    val message: String,
    val priority: NoticePriority,
    val durationMs: Long = priority.defaultDurationMs
)

@OptIn(ExperimentalCoroutinesApi::class)
class ErgaSeViewModel(
    private val repository: ErgaSeRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialPhotoUrl: String
) : ViewModel() {

    private val _state = MutableStateFlow(
        WorkoutEngine.buildInitialState(currentUserId, initialDisplayName, initialPhotoUrl)
    )
    val state: StateFlow<PlayerGameState> = _state.asStateFlow()

    private val _syncState = MutableStateFlow<UiSyncState>(UiSyncState.Loading)
    val syncState: StateFlow<UiSyncState> = _syncState.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _activeNotice = MutableStateFlow<SystemNotice?>(null)
    val activeNotice: StateFlow<SystemNotice?> = _activeNotice.asStateFlow()
    private val noticeQueue = ArrayDeque<SystemNotice>()
    private var nextNoticeId = 1L

    private val _feedback = MutableSharedFlow<SystemFeedbackEvent>(extraBufferCapacity = 16)
    val feedback: SharedFlow<SystemFeedbackEvent> = _feedback.asSharedFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _restSecondsLeft = MutableStateFlow<Int?>(null)
    val restSecondsLeft: StateFlow<Int?> = _restSecondsLeft.asStateFlow()

    private val _restLabel = MutableStateFlow("")
    val restLabel: StateFlow<String> = _restLabel.asStateFlow()

    private val _trialTimerLeft = MutableStateFlow<Int?>(null)
    val trialTimerLeft: StateFlow<Int?> = _trialTimerLeft.asStateFlow()

    private var restEndMs: Long? = null
    private var trialEndMs: Long? = null

    private val _raidRoom = MutableStateFlow("AHJIN")
    val raidRoom: StateFlow<String> = _raidRoom.asStateFlow()

    private val _isAttackingBoss = MutableStateFlow(false)
    val isAttackingBoss: StateFlow<Boolean> = _isAttackingBoss.asStateFlow()

    private var hasBootstrappedRemote = false

    private val currentWeekKeyFlow = _nowMs
        .map { BrasiliaTime.getWeekKey(it) }
        .distinctUntilChanged()

    val hunters: StateFlow<List<HunterCard>> = repository.observeHunters()
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeRaid: StateFlow<RaidDoc?> = combine(_raidRoom, currentWeekKeyFlow) { room, weekKey ->
        room to weekKey
    }
        .flatMapLatest { (room, weekKey) ->
            repository.observeRaid(room, weekKey)
        }
        .catch { error ->
            unwrapFirestoreError(error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val raidContributions: StateFlow<List<RaidContributionDoc>> = combine(_raidRoom, currentWeekKeyFlow) { room, weekKey ->
        room to weekKey
    }
        .flatMapLatest { (room, weekKey) ->
            repository.observeRaidContributions(room, weekKey)
        }
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val challenges: StateFlow<List<ChallengeDoc>> = repository.observeChallenges(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        startTimers()
        observeCloudProfile(initialDisplayName, initialPhotoUrl)
    }

    private fun unwrapFirestoreError(error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        _syncState.value = UiSyncState.Error((fsError ?: error).localizedMessage ?: "Erro de sincronização")
    }

    private fun startTimers() {
        viewModelScope.launch {
            while (true) {
                delay(500L)
                val now = System.currentTimeMillis()
                _nowMs.value = now

                // Live 00:00 BRT rollover if the app stays open across midnight
                if (hasBootstrappedRemote) {
                    val today = BrasiliaTime.getDateString(now)
                    val cur = _state.value
                    if (cur.lastDailyDateBr != today) {
                        val rolled = syncDailyRollover(cur, today)
                        _state.value = rolled
                        persistState(rolled, isInitialCreate = false)
                        showToast("Novo dia em Brasília! Missão Diária resetada.")
                    }
                }

                // Deadline-based rest timer (accurate even across backgrounding/doze)
                val rEnd = restEndMs
                if (rEnd != null) {
                    val remMs = rEnd - now
                    if (remMs <= 0L) {
                        val doneLabel = _restLabel.value
                        restEndMs = null
                        _restSecondsLeft.value = null
                        _feedback.tryEmit(SystemFeedbackEvent.TimerDone(doneLabel, isBossTrial = false))
                        showToast("Tempo de descanso finalizado! Próxima série.")
                    } else {
                        val sec = ceil(remMs / 1000.0).toInt()
                        if (_restSecondsLeft.value != sec) {
                            _restSecondsLeft.value = sec
                        }
                    }
                }

                // Deadline-based boss trial timer
                val tEnd = trialEndMs
                if (tEnd != null) {
                    val remMs = tEnd - now
                    if (remMs <= 0L) {
                        trialEndMs = null
                        _trialTimerLeft.value = null
                        _feedback.tryEmit(SystemFeedbackEvent.TimerDone("Prova do Boss", isBossTrial = true))
                        showToast("Tempo da Prova do Boss finalizado!")
                    } else {
                        val sec = ceil(remMs / 1000.0).toInt()
                        if (_trialTimerLeft.value != sec) {
                            _trialTimerLeft.value = sec
                        }
                    }
                }

                // Auto-fail continuous Class Change Mission if deadline expires
                val activeClassTrial = _state.value.strArm.activeClassTrial
                if (activeClassTrial != null && now > activeClassTrial.deadlineMs) {
                    val mins = if (activeClassTrial.trialKind == "normal") 20 else 30
                    failClassTrial("Tempo limite de $mins minutos esgotado na Missão de Classe!")
                }
            }
        }
    }

    private fun observeCloudProfile(initialDisplayName: String, initialPhotoUrl: String) {
        viewModelScope.launch {
            repository.observeUserSave(currentUserId)
                .catch { error ->
                    unwrapFirestoreError(error)
                }
                .collect { remote ->
                    if (remote == null && !hasBootstrappedRemote) {
                        hasBootstrappedRemote = true
                        val fresh = WorkoutEngine.buildInitialState(
                            currentUserId,
                            initialDisplayName,
                            initialPhotoUrl
                        )
                        _state.value = fresh
                        _raidRoom.value = fresh.activeRaidRoom
                        persistState(fresh, isInitialCreate = true)
                        repository.ensureRaidExists(fresh.activeRaidRoom, BrasiliaTime.getWeekKey(), fresh.strArm.guildBossProgressIndex)
                    } else if (remote != null) {
                        val today = BrasiliaTime.getDateString()
                        val merged = WorkoutEngine.migrateState(
                            remote.copy(photoUrl = remote.photoUrl.ifBlank { initialPhotoUrl })
                        )
                        val synced = syncDailyRollover(merged, today)
                        val keepPortal = _state.value.activePortal
                        _state.value = synced.copy(activePortal = keepPortal)
                        _raidRoom.value = synced.activeRaidRoom
                        _syncState.value = UiSyncState.Synced
                        if (!hasBootstrappedRemote) {
                            hasBootstrappedRemote = true
                            repository.publishHunterCardAndFriendCode(synced)
                            repository.ensureRaidExists(synced.activeRaidRoom, BrasiliaTime.getWeekKey(), synced.strArm.guildBossProgressIndex)
                            if (synced.lastDailyDateBr != remote.lastDailyDateBr) {
                                persistState(synced, isInitialCreate = false)
                            }
                        }
                    }
                }
        }
    }

    private fun syncDailyRollover(cur: PlayerGameState, today: String): PlayerGameState {
        if (cur.lastDailyDateBr == today) return cur
        val missedDaily = !cur.dailyCompleted && !cur.penaltyMode
        var next = cur.copy(
            lastDailyDateBr = today,
            dailyCompleted = false,
            dailyChecks = listOf(false, false, false, false),
            dailyBossTracker = DailyBossTracker(dateBr = today),
            bossTrial = cur.bossTrial.copy(dateBr = today, unlockedAttacksToday = 0)
        )
        if (missedDaily) {
            val potions = next.consumables["potion"] ?: 0
            if (potions > 0) {
                next = next.copy(
                    consumables = next.consumables + ("potion" to (potions - 1))
                )
            } else {
                next = next.copy(
                    penaltyMode = true,
                    streak = 0,
                    strArm = next.strArm.copy(penaltySeverity = PenaltySeverity.MODERATE)
                )
            }
        }
        return next
    }

    private fun mutateAndSync(transform: (PlayerGameState) -> PlayerGameState) {
        val updated = transform(_state.value)
        _state.value = updated
        persistState(updated, isInitialCreate = false)
    }

    private fun persistState(target: PlayerGameState, isInitialCreate: Boolean) {
        viewModelScope.launch {
            _syncState.value = UiSyncState.Syncing
            val res = repository.saveUserState(target, isInitialCreate)
            _syncState.value = if (res.isSuccess) {
                UiSyncState.Synced
            } else {
                UiSyncState.Error(res.exceptionOrNull()?.localizedMessage ?: "Falha ao salvar na nuvem")
            }
        }
    }

    fun syncNow() {
        persistState(_state.value, isInitialCreate = false)
        viewModelScope.launch {
            repository.ensureRaidExists(
                _raidRoom.value,
                BrasiliaTime.getWeekKey(),
                _state.value.strArm.guildBossProgressIndex
            )
        }
        showNotice("Sincronizando com o Google / Firebase...", NoticePriority.INFO)
    }

    fun clearToast() {
        dismissNotice()
    }

    fun dismissNotice() {
        val next = noticeQueue.removeFirstOrNull()
        _activeNotice.value = next
        _toast.value = next?.message
    }

    private fun inferNoticePriority(msg: String): NoticePriority {
        val low = msg.lowercase()
        return when {
            low.contains("bloquead") || low.contains("aguarde") || low.contains("insuficiente") ||
                low.contains("limite") || low.contains("requer ") || low.contains("alcance ") ||
                low.contains("conclua ") || low.contains("não está") || low.contains("somente ") ||
                low.contains("antes de") || low.contains("primeiro") -> NoticePriority.BLOCKED
            low.contains("erro") || low.contains("expirou") || low.contains("falhou") ||
                low.contains("penalidade ativada") || low.contains("recuou") -> NoticePriority.WARNING
            low.contains("desbloquead") || low.contains("evolução completa") || low.contains("subiu +") ||
                low.contains("conquistado") || low.contains("portal limpo") || low.contains("comprado") ||
                low.contains("elixir da vida") || low.contains("derrotado") || low.contains("salvo") ||
                low.contains("extraída") -> NoticePriority.SUCCESS
            else -> NoticePriority.INFO
        }
    }

    fun showToast(msg: String) {
        showNotice(msg, inferNoticePriority(msg))
    }

    fun showNotice(msg: String, priority: NoticePriority) {
        val clean = msg.trim()
        if (clean.isEmpty()) return
        val current = _activeNotice.value
        // Deduplicate identical active or queued message so repeated taps never flood the UI
        if (current?.message == clean) return
        if (noticeQueue.any { it.message == clean }) return

        val notice = SystemNotice(
            id = nextNoticeId++,
            message = clean,
            priority = priority
        )
        if (current == null) {
            _activeNotice.value = notice
            _toast.value = notice.message
            return
        }
        // Higher-priority success/warning replaces stale lower-priority info/blocked notice immediately
        if (priority.rank > current.priority.rank && current.priority == NoticePriority.INFO) {
            _activeNotice.value = notice
            _toast.value = notice.message
            return
        }
        // Keep queue bounded (max 2 waiting notices) to prevent stale backlog
        if (priority == NoticePriority.BLOCKED) {
            noticeQueue.removeAll { it.priority == NoticePriority.BLOCKED }
        }
        while (noticeQueue.size >= 2) {
            noticeQueue.removeFirst()
        }
        noticeQueue.addLast(notice)
    }

    // --- DAILY ACTIONS ---
    fun toggleDailyCheck(index: Int) {
        var checkedNow = false
        mutateAndSync { cur ->
            val list = cur.dailyChecks.toMutableList()
            if (index in list.indices) {
                list[index] = !list[index]
                checkedNow = list[index]
            }
            cur.copy(dailyChecks = list)
        }
        if (checkedNow) _feedback.tryEmit(SystemFeedbackEvent.Check)
    }

    fun rotateWorkoutCycle() {
        mutateAndSync { it.copy(workoutVersion = it.workoutVersion + 1, dailyChecks = listOf(false, false, false, false)) }
        showToast("Ciclo de treino variado!")
    }

    fun startRestTimer(seconds: Int, label: String) {
        val clamped = seconds.coerceIn(5, 300)
        _restLabel.value = label
        restEndMs = System.currentTimeMillis() + clamped * 1000L
        _restSecondsLeft.value = clamped
    }

    fun cancelRestTimer() {
        restEndMs = null
        _restSecondsLeft.value = null
    }

    fun claimDailyMission() {
        val cur = _state.value
        if (cur.dailyCompleted) return
        if (cur.penaltyMode) {
            showToast("Conclua a Zona de Penalidade primeiro!")
            return
        }
        val today = BrasiliaTime.getDateString()
        val tracker = if (cur.dailyBossTracker.dateBr == today) cur.dailyBossTracker else DailyBossTracker(dateBr = today)
        val mods = StrArmFormulas.computeStatusModifiers(cur)
        val build = ClassRuneSystem.computeActiveBuildBonuses(cur)
        val now = System.currentTimeMillis()
        val aidActive = cur.strArm.shadowAidActive
        val companion = if (aidActive) {
            cur.shadows.firstOrNull { it.equipped && it.id == cur.strArm.activeCompanionShadowId }
                ?: cur.shadows.firstOrNull { it.equipped }
        } else null
        val aidBonusPct = ClassRuneSystem.getShadowAidBonusPct(companion)
        val baseXp = 250
        val totalXp = (baseXp * (1.0 + (mods.intPerXpBonusPct + aidBonusPct) / 100.0)).roundToInt()
        val rawGold = 120 + mods.intDailyGoldBonus
        val totalGold = (rawGold * (1.0 + build.goldPct / 100.0)).roundToInt()
        val shadowXp = (55 * (1.0 + build.shadowXpPct / 100.0)).roundToInt()
        val progressed = StrArmFormulas.advanceMesocycleOnWorkoutComplete(cur, completedClean = true)
        val nextMana = if (ClassRuneSystem.isManaUnlocked(progressed)) {
            val maxMana = ClassRuneSystem.getMaxMana(progressed)
            val curMana = ClassRuneSystem.getEffectiveCurrentMana(progressed, now)
            (curMana + ((maxMana - curMana) * 0.5).roundToInt()).coerceIn(0, maxMana)
        } else progressed.strArm.manaCurrent
        val updated = progressed.copy(
            dailyCompleted = true,
            dailyChecks = listOf(true, true, true, true),
            xp = progressed.xp + totalXp,
            gold = progressed.gold + totalGold,
            streak = progressed.streak + 1,
            promoProgress = progressed.promoProgress + 1,
            shadows = addXpToEquippedShadows(progressed.shadows, shadowXp, if (aidActive) companion?.id else null),
            dailyBossTracker = tracker.copy(bonusAttacksEarned = (tracker.bonusAttacksEarned + 1).coerceAtMost(2)),
            strArm = progressed.strArm.copy(
                shadowAidActive = false,
                manaCurrent = nextMana,
                manaLastRegenMs = if (ClassRuneSystem.isManaUnlocked(progressed)) now else progressed.strArm.manaLastRegenMs
            )
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val weekTag = "S${leveled.strArm.mesoWeek}"
        val shMsg = if (companion != null && aidActive) " (Sombra ajudou +${aidBonusPct.roundToInt()}% XP)" else ""
        showToast(
            if (gained > 0) "Missão concluída! +$gained Nível(is), +$totalXp XP, +$totalGold Ouro ($weekTag)$shMsg e +1 ataque Boss!"
            else "Missão concluída! +$totalXp XP, +$totalGold Ouro ($weekTag)$shMsg e +1 ataque Boss!"
        )
    }

    fun triggerPenaltyMode(severity: PenaltySeverity = PenaltySeverity.MODERATE) {
        val cur = _state.value
        if (cur.penaltyMode) return
        val potions = cur.consumables["potion"] ?: 0
        if (potions > 0) {
            mutateAndSync {
                it.copy(consumables = it.consumables + ("potion" to (potions - 1)))
            }
            _feedback.tryEmit(SystemFeedbackEvent.Check)
            showToast("Poção de Recuperação consumida automaticamente! Sua sequência foi protegida.")
            return
        }
        mutateAndSync {
            it.copy(
                penaltyMode = true,
                streak = 0,
                strArm = it.strArm.copy(
                    penaltySeverity = severity,
                    penaltyChecks = listOf(false, false, false)
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Alert)
        showToast("Zona de Penalidade (${severity.label}) ativada! Conclua os 3 blocos para sair.")
    }

    fun togglePenaltyCheck(index: Int) {
        if (!_state.value.penaltyMode) return
        var checkedNow = false
        mutateAndSync { cur ->
            val list = List(3) { cur.strArm.penaltyChecks.getOrElse(it) { false } }.toMutableList()
            if (index in list.indices) {
                list[index] = !list[index]
                checkedNow = list[index]
            }
            cur.copy(strArm = cur.strArm.copy(penaltyChecks = list))
        }
        if (checkedNow) _feedback.tryEmit(SystemFeedbackEvent.Check)
    }

    fun completePenaltyMode() {
        val cur = _state.value
        if (!cur.penaltyMode) return
        if (!cur.strArm.penaltyChecks.all { it }) {
            showToast("Marque os 3 blocos obrigatórios da Penalidade antes de concluir!")
            return
        }
        val wasSevere = cur.strArm.penaltySeverity == PenaltySeverity.SEVERE
        val wasClassTrialPenalty = cur.strArm.pendingClassTrialPenalty
        val releasedXp = cur.strArm.heldXpBonus
        val now = System.currentTimeMillis()
        val rankIdx = StrArmFormulas.rankIdxFromLevel(cur.level)
        val mods = StrArmFormulas.computeStatusModifiers(cur)
        val build = ClassRuneSystem.computeActiveBuildBonuses(cur)
        val goldGain = ((45 + rankIdx * 12 + mods.intQuestGoldBonus) * (1.0 + build.goldPct / 100.0)).roundToInt()

        val drop = ClassRuneSystem.rollLootDrop(
            source = LootSource.PENALTY,
            rankIdx = rankIdx,
            dropBonusPct = build.dropPct,
            ownedInventory = cur.inventory,
            ownedRunes = cur.strArm.ownedRunes
        )
        val (withDrop, dropMsg) = applyLootDrop(cur, drop)

        val updated = withDrop.copy(
            penaltyMode = false,
            xp = withDrop.xp + 90 + releasedXp,
            gold = withDrop.gold + goldGain,
            strArm = withDrop.strArm.copy(
                heldXpBonus = 0,
                heldPoints = 0,
                penaltyChecks = listOf(false, false, false),
                pendingClassTrialPenalty = false,
                classTrialCooldownUntilMs = if (wasClassTrialPenalty) now + ClassRuneSystem.CLASS_TRIAL_COOLDOWN_MS else withDrop.strArm.classTrialCooldownUntilMs,
                nextSessionRecovery = wasSevere || withDrop.strArm.nextSessionRecovery,
                recoveryUntilMs = if (wasSevere) now + 24L * 60L * 60L * 1000L else withDrop.strArm.recoveryUntilMs
            )
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val recMsg = if (wasSevere) " Recuperação 24h ativa." else ""
        val cdMsg = if (wasClassTrialPenalty) " Nova tentativa de Classe em 1h." else ""
        val xpMsg = if (releasedXp > 0) " (+$releasedXp XP retidos)" else ""
        showToast(
            if (gained > 0) "Penalidade superada! +$gained nível(is), +$goldGain Ouro$xpMsg$dropMsg$cdMsg$recMsg"
            else "Penalidade superada! +90 XP, +$goldGain Ouro$xpMsg$dropMsg$cdMsg$recMsg"
        )
    }

    private fun applyLootDrop(base: PlayerGameState, drop: LootDropResult?): Pair<PlayerGameState, String> {
        if (drop == null) return base to ""
        return when {
            drop.alreadyOwnedGoldBonus > 0 -> {
                base.copy(gold = base.gold + drop.alreadyOwnedGoldBonus) to
                    " · Drop repetido (${drop.itemName}) convertido em +${drop.alreadyOwnedGoldBonus} Ouro!"
            }
            drop.isConsumable -> {
                val qty = (base.consumables[drop.itemId] ?: 0) + 1
                base.copy(consumables = base.consumables + (drop.itemId to qty)) to
                    " · Drop [${drop.rarity.label}]: ${drop.itemName}!"
            }
            drop.isRune -> {
                val nextRunes = (base.strArm.ownedRunes + drop.itemId).distinct()
                base.copy(strArm = base.strArm.copy(ownedRunes = nextRunes)) to
                    " · Runa [${drop.rarity.label}]: ${drop.itemName}!"
            }
            else -> {
                val nextInv = (base.inventory + drop.itemId).distinct()
                base.copy(inventory = nextInv) to
                    " · Drop [${drop.rarity.label}]: ${drop.itemName}!"
            }
        }
    }

    // --- STATUS & EQUIP ---
    fun allocateStat(key: StatKey) {
        val cur = _state.value
        if (cur.penaltyMode) {
            showToast("Alocação pausada na Zona de Penalidade; seus pontos consolidados estão preservados.")
            return
        }
        if (cur.points <= 0) return
        mutateAndSync { it.copy(points = it.points - 1, stats = it.stats.plus(key, 1)) }
    }

    fun allocateManaStat() {
        val cur = _state.value
        if (!ClassRuneSystem.isManaUnlocked(cur)) {
            showToast("Desbloqueie Necromante (100% no Nv.40 ou Missão no Nv.50) para liberar a MANA.")
            return
        }
        if (cur.penaltyMode) {
            showToast("Alocação pausada na Zona de Penalidade.")
            return
        }
        if (cur.points <= 0) return
        val now = System.currentTimeMillis()
        mutateAndSync { stateNow ->
            val maxNow = ClassRuneSystem.getMaxMana(stateNow)
            val effCur = ClassRuneSystem.getEffectiveCurrentMana(stateNow, now)
            stateNow.copy(
                points = stateNow.points - 1,
                strArm = stateNow.strArm.copy(
                    manaStat = (stateNow.strArm.manaStat + 1).coerceAtMost(999),
                    manaCurrent = (effCur + ClassRuneSystem.MANA_PER_STAT_POINT).coerceAtMost(maxNow + ClassRuneSystem.MANA_PER_STAT_POINT),
                    manaLastRegenMs = now
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("+${ClassRuneSystem.MANA_PER_STAT_POINT} Mana Máx! Mais capacidade e usos de sombras.")
    }

    fun attemptRankPromotion() {
        val cur = _state.value
        val rank = WorkoutEngine.getRank(cur.level)
        if (cur.penaltyMode) {
            showToast("Saia da Zona de Penalidade antes de ser promovido.")
            return
        }
        if (rank.id == "S" || cur.promoProgress < rank.promoGoal) {
            showToast("Progresso insuficiente para promoção.")
            return
        }
        if (cur.level < rank.maxLvl) {
            showToast("Alcance o Nível ${rank.maxLvl} para solicitar a promoção de Rank.")
            return
        }
        val next = cur.copy(
            level = (cur.level + 1).coerceAtMost(120),
            promoProgress = 0,
            points = cur.points + 5,
            gold = cur.gold + 200,
            keyCastle = cur.keyCastle || (cur.level + 1 >= 21)
        )
        _state.value = next
        persistState(next, false)
        _feedback.tryEmit(SystemFeedbackEvent.LevelUp)
        showToast("Despertar concluído! Novo Rank, +200 Ouro e +5 Pontos de Atributo!")
    }

    fun toggleEquipItem(itemId: String) {
        val item = GameCatalog.findItem(itemId) ?: return
        val slot = item.slot ?: return
        val cur = _state.value
        if (itemId !in cur.inventory) return
        mutateAndSync { now ->
            val currentInSlot = now.equipped[slot]
            val nextEquipped = if (currentInSlot == itemId) now.equipped.setSlot(slot, null) else now.equipped.setSlot(slot, itemId)
            now.copy(equipped = nextEquipped)
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
    }

    fun sellItem(itemId: String) {
        val cur = _state.value
        if (itemId !in cur.inventory) return
        val item = GameCatalog.findItem(itemId) ?: return
        val sellGold = item.sellPrice
        mutateAndSync { now ->
            val slot = item.slot
            val nextEquipped = if (slot != null && now.equipped[slot] == itemId) {
                now.equipped.setSlot(slot, null)
            } else now.equipped
            now.copy(
                gold = now.gold + sellGold,
                inventory = now.inventory - itemId,
                equipped = nextEquipped
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Purchase)
        showToast("${item.name} vendido por +$sellGold Ouro!")
    }

    fun sellConsumable(consumableId: String) {
        val cur = _state.value
        val qty = cur.consumables[consumableId] ?: 0
        if (qty <= 0) return
        val item = GameCatalog.findItem(consumableId) ?: return
        val sellGold = item.sellPrice
        mutateAndSync { now ->
            val currentQty = now.consumables[consumableId] ?: 0
            now.copy(
                gold = now.gold + sellGold,
                consumables = now.consumables + (consumableId to (currentQty - 1).coerceAtLeast(0))
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Purchase)
        showToast("1× ${item.name} vendido por +$sellGold Ouro!")
    }

    fun buyRune(runeId: String) {
        val cur = _state.value
        if (cur.penaltyMode) {
            showToast("Loja bloqueada durante a Zona de Penalidade.")
            return
        }
        val rune = ClassRuneSystem.findRune(runeId) ?: return
        if (runeId in cur.strArm.ownedRunes) {
            showToast("Você já possui a Runa ${rune.name}.")
            return
        }
        if (cur.gold < rune.price) {
            showToast("Ouro insuficiente.")
            return
        }
        mutateAndSync {
            it.copy(
                gold = it.gold - rune.price,
                strArm = it.strArm.copy(ownedRunes = (it.strArm.ownedRunes + runeId).distinct())
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Purchase)
        showToast("Runa ${rune.name} adquirida!")
    }

    fun sellRune(runeId: String) {
        val cur = _state.value
        if (runeId !in cur.strArm.ownedRunes) return
        val rune = ClassRuneSystem.findRune(runeId) ?: return
        mutateAndSync {
            it.copy(
                gold = it.gold + rune.sellPrice,
                strArm = it.strArm.copy(
                    ownedRunes = it.strArm.ownedRunes - runeId,
                    equippedRunes = it.strArm.equippedRunes - runeId
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Purchase)
        showToast("Runa ${rune.name} vendida por +${rune.sellPrice} Ouro!")
    }

    fun toggleEquipRune(runeId: String) {
        val cur = _state.value
        if (runeId !in cur.strArm.ownedRunes) return
        val equipped = cur.strArm.equippedRunes
        if (runeId in equipped) {
            mutateAndSync { it.copy(strArm = it.strArm.copy(equippedRunes = it.strArm.equippedRunes - runeId)) }
            _feedback.tryEmit(SystemFeedbackEvent.Check)
        } else {
            if (equipped.size >= ClassRuneSystem.MAX_EQUIPPED_RUNES) {
                showToast("Você só pode equipar até 2 Runas ao mesmo tempo.")
                return
            }
            mutateAndSync {
                it.copy(
                    strArm = it.strArm.copy(
                        equippedRunes = (it.strArm.equippedRunes + runeId).distinct().take(ClassRuneSystem.MAX_EQUIPPED_RUNES)
                    )
                )
            }
            _feedback.tryEmit(SystemFeedbackEvent.Check)
        }
    }

    fun equipNormalClass(classId: String) {
        val cur = _state.value
        if (classId !in cur.strArm.unlockedClasses) return
        val def = ClassRuneSystem.findNormalClass(classId) ?: return
        val nextClass = if (cur.strArm.activeNormalClass == classId) null else classId
        val label = buildClassDisplayLabel(nextClass, cur.strArm.activeHiddenClass)
        mutateAndSync {
            it.copy(
                hunterClass = label,
                strArm = it.strArm.copy(activeNormalClass = nextClass)
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast(if (nextClass != null) "Classe ${def.name} equipada!" else "Classe desequipada.")
    }

    fun equipHiddenClass(classId: String) {
        val cur = _state.value
        if (classId !in cur.strArm.unlockedClasses) return
        val def = ClassRuneSystem.findHiddenClass(classId) ?: return
        val nextHidden = if (cur.strArm.activeHiddenClass == classId) null else classId
        val label = buildClassDisplayLabel(cur.strArm.activeNormalClass, nextHidden)
        mutateAndSync {
            it.copy(
                hunterClass = label,
                strArm = it.strArm.copy(activeHiddenClass = nextHidden)
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast(if (nextHidden != null) "Classe Exclusiva ${def.name} equipada!" else "Classe Exclusiva desequipada.")
    }

    private fun buildClassDisplayLabel(normalId: String?, hiddenId: String?): String {
        val n = ClassRuneSystem.findNormalClass(normalId)?.name
        val h = ClassRuneSystem.findHiddenClass(hiddenId)?.name
        return when {
            n != null && h != null -> "$n · $h"
            n != null -> n
            h != null -> h
            else -> "Nenhuma"
        }
    }

    // --- CLASS CHANGE MISSION (LV. 40+ NORMAL 20m / LV. 50 NECROMANTE 30m / LV. 100 MONARCA 30m) ---
    fun startClassTrial() {
        val cur = _state.value
        val now = System.currentTimeMillis()
        if (cur.level < ClassRuneSystem.NORMAL_CLASS_UNLOCK_LEVEL) {
            showToast("A Missão de Mudança de Classe libera apenas no Nível 40.")
            return
        }
        if (cur.penaltyMode) {
            showToast("Conclua a Zona de Penalidade antes de iniciar a prova.")
            return
        }
        if (cur.strArm.classTrialCooldownUntilMs > now) {
            val remMin = ceil((cur.strArm.classTrialCooldownUntilMs - now) / 60000.0).toInt()
            showToast("Aguarde $remMin min para refazer a Missão de Classe.")
            return
        }
        val trial = ClassRuneSystem.generateClassTrial(cur, trialKind = "normal", nowMs = now)
        mutateAndSync { it.copy(strArm = it.strArm.copy(activeClassTrial = trial)) }
        _feedback.tryEmit(SystemFeedbackEvent.Alert)
        showToast("Prova de 20 min iniciada! 100 pts liberam Necromante e a MANA automaticamente!")
    }

    fun startHiddenClassTrial(chosenId: String? = null) {
        val cur = _state.value
        val now = System.currentTimeMillis()
        if (cur.penaltyMode) {
            showToast("Conclua a Zona de Penalidade antes de iniciar a prova oculta.")
            return
        }
        if (cur.strArm.classTrialCooldownUntilMs > now) {
            val remMin = ceil((cur.strArm.classTrialCooldownUntilMs - now) / 60000.0).toInt()
            showToast("Aguarde $remMin min após a penalidade para refazer a Prova Oculta.")
            return
        }
        val hasNecro = ClassRuneSystem.hasNecromancer(cur)
        val hasMonarch = ClassRuneSystem.hasMonarch(cur)

        // Requesting Monarca evolution (Lv. 100, requires Necromante unlocked first)
        if (chosenId == "shadow_monarch" || (hasNecro && !hasMonarch)) {
            if (!hasNecro) {
                showToast("Conquiste primeiro a classe Necromante para evoluir ao Monarca das Sombras!")
                return
            }
            if (hasMonarch) {
                showToast("Você já evoluiu para o Monarca das Sombras!")
                return
            }
            if (cur.level < ClassRuneSystem.MONARCH_EVOLUTION_LEVEL) {
                showToast("A evolução para Monarca das Sombras libera no Nível 100 (prova de 30 min).")
                return
            }
            val trial = ClassRuneSystem.generateClassTrial(
                cur,
                isHiddenTrial = true,
                hiddenTargetId = "shadow_monarch",
                trialKind = "monarch",
                nowMs = now
            )
            mutateAndSync { it.copy(strArm = it.strArm.copy(activeClassTrial = trial)) }
            _feedback.tryEmit(SystemFeedbackEvent.Alert)
            showToast("Prova Suprema de Evolução iniciada (30 min · meta 90%)!")
            return
        }

        // Requesting Necromante unlock (Lv. 50 fallback if 100% wasn't reached at Lv. 40)
        if (hasNecro) {
            showToast("Você já desbloqueou Necromante! No Nv.100 libera a evolução para Monarca das Sombras.")
            return
        }
        if (cur.level < ClassRuneSystem.HIDDEN_CLASS_FALLBACK_LEVEL) {
            showToast("Faça 100% na prova do Nv.40 ou alcance o Nível 50 para liberar a Missão de Necromante (30 min).")
            return
        }
        val trial = ClassRuneSystem.generateClassTrial(
            cur,
            isHiddenTrial = true,
            hiddenTargetId = "necromancer",
            trialKind = "necromancer",
            nowMs = now
        )
        mutateAndSync { it.copy(strArm = it.strArm.copy(activeClassTrial = trial)) }
        _feedback.tryEmit(SystemFeedbackEvent.Alert)
        showToast("Missão Oculta de Necromante iniciada (30 min · meta 85%)!")
    }

    fun completeClassTrialRound() {
        val cur = _state.value
        val trial = cur.strArm.activeClassTrial ?: return
        val now = System.currentTimeMillis()
        if (now > trial.deadlineMs) {
            val mins = if (trial.trialKind == "normal") 20 else 30
            failClassTrial("Tempo de $mins minutos esgotado!")
            return
        }
        val idx = trial.currentRoundIdx
        if (idx >= trial.rounds.size) return
        val round = trial.rounds[idx]
        val nextScores = trial.classScores.toMutableMap()
        round.classTags.forEach { tag ->
            nextScores[tag] = (nextScores[tag] ?: 0) + round.pointsReward
        }
        val nextTrial = trial.copy(
            currentRoundIdx = idx + 1,
            earnedPoints = (trial.earnedPoints + round.pointsReward).coerceAtMost(trial.maxPoints),
            strPoints = trial.strPoints + round.strPull,
            endPoints = trial.endPoints + round.endPull,
            classScores = nextScores
        )
        if (nextTrial.currentRoundIdx >= nextTrial.rounds.size) {
            finishClassTrial(nextTrial)
        } else {
            mutateAndSync { it.copy(strArm = it.strArm.copy(activeClassTrial = nextTrial)) }
            _feedback.tryEmit(SystemFeedbackEvent.Check)
        }
    }

    private fun finishClassTrial(completed: com.example.data.ActiveClassTrial) {
        val cur = _state.value
        val now = System.currentTimeMillis()
        val pct = (completed.earnedPoints * 100) / completed.maxPoints.coerceAtLeast(1)
        val build = ClassRuneSystem.computeActiveBuildBonuses(cur)
        val goldGain = ((if (completed.trialKind == "monarch") 600 else if (completed.trialKind == "necromancer") 420 else 300) * (1.0 + build.goldPct / 100.0)).roundToInt()

        if (completed.trialKind == "monarch") {
            if (pct < completed.passThresholdPct) {
                failClassTrial("Pontuação insuficiente para Evolução ($pct% · meta ${completed.passThresholdPct}%).")
                return
            }
            val unlocked = (cur.strArm.unlockedClasses + listOf("necromancer", "shadow_monarch")).distinct()
            val tmpStrArm = cur.strArm.copy(
                unlockedClasses = unlocked,
                activeHiddenClass = "shadow_monarch",
                hiddenClassUnlocked = true,
                hiddenClassCompleted = true,
                monarchEvolved = true,
                activeClassTrial = null,
                manaLastRegenMs = now,
                unlockedShadowSlots = max(1, cur.strArm.unlockedShadowSlots)
            )
            val tmpState = cur.copy(strArm = tmpStrArm)
            val newMaxMana = ClassRuneSystem.getMaxMana(tmpState)
            val updated = tmpState.copy(
                gold = cur.gold + goldGain,
                hunterClass = buildClassDisplayLabel(cur.strArm.activeNormalClass, "shadow_monarch"),
                strArm = tmpStrArm.copy(manaCurrent = newMaxMana)
            )
            _state.value = updated
            persistState(updated, false)
            _feedback.tryEmit(SystemFeedbackEvent.LevelUp)
            showToast("EVOLUÇÃO COMPLETA: Monarca das Sombras! +3 em todos os atributos, +60 Mana Máx ($newMaxMana total) e +$goldGain Ouro!")
            return
        }

        if (completed.trialKind == "necromancer" || completed.isHiddenTrial) {
            if (pct < completed.passThresholdPct) {
                failClassTrial("Pontuação insuficiente para Necromante ($pct% · meta ${completed.passThresholdPct}%).")
                return
            }
            val unlocked = (cur.strArm.unlockedClasses + "necromancer").distinct()
            val tmpStrArm = cur.strArm.copy(
                unlockedClasses = unlocked,
                activeHiddenClass = "necromancer",
                hiddenClassUnlocked = true,
                hiddenClassCompleted = true,
                activeClassTrial = null,
                manaLastRegenMs = now,
                unlockedShadowSlots = max(1, cur.strArm.unlockedShadowSlots)
            )
            val tmpState = cur.copy(strArm = tmpStrArm)
            val newMaxMana = ClassRuneSystem.getMaxMana(tmpState)
            val updated = tmpState.copy(
                gold = cur.gold + goldGain,
                hunterClass = buildClassDisplayLabel(cur.strArm.activeNormalClass, "necromancer"),
                strArm = tmpStrArm.copy(manaCurrent = newMaxMana)
            )
            _state.value = updated
            persistState(updated, false)
            _feedback.tryEmit(SystemFeedbackEvent.LevelUp)
            showToast("Classe Oculta Desbloqueada: Necromante! MANA, 1º Slot de Sombra e +$goldGain Ouro liberados!")
            return
        }

        // Normal Class Trial (Lv. 40, 20m): >=100% unlocks Necromante directly + MANA immediately!
        val eligible = ClassRuneSystem.NORMAL_CLASSES.filter { completed.earnedPoints >= it.minPoints }
        if (eligible.isEmpty()) {
            failClassTrial("Pontuação insuficiente (${completed.earnedPoints}/${completed.maxPoints}).")
            return
        }
        val bestMatch = eligible.maxByOrNull { def ->
            (completed.classScores[def.id] ?: 0) * 10 + def.minPoints
        } ?: eligible.first()

        val reached100 = pct >= 100
        val unlockedBase = (cur.strArm.unlockedClasses + eligible.map { it.id }).toMutableList()
        val unlockedNecroNow = reached100 && !ClassRuneSystem.hasNecromancer(cur)
        if (unlockedNecroNow) unlockedBase.add("necromancer")
        val nextHidden = if (unlockedNecroNow) "necromancer" else cur.strArm.activeHiddenClass

        val tmpStrArm = cur.strArm.copy(
            unlockedClasses = unlockedBase.distinct(),
            activeNormalClass = bestMatch.id,
            activeHiddenClass = nextHidden,
            hiddenClassUnlocked = cur.strArm.hiddenClassUnlocked || reached100,
            hiddenClassCompleted = cur.strArm.hiddenClassCompleted || unlockedNecroNow,
            activeClassTrial = null,
            manaLastRegenMs = if (unlockedNecroNow) now else cur.strArm.manaLastRegenMs,
            unlockedShadowSlots = if (unlockedNecroNow) max(1, cur.strArm.unlockedShadowSlots) else cur.strArm.unlockedShadowSlots
        )
        val tmpState = cur.copy(strArm = tmpStrArm)
        val nextManaCur = if (unlockedNecroNow) ClassRuneSystem.getMaxMana(tmpState) else cur.strArm.manaCurrent
        val updated = tmpState.copy(
            gold = cur.gold + goldGain,
            hunterClass = buildClassDisplayLabel(bestMatch.id, nextHidden),
            strArm = tmpStrArm.copy(manaCurrent = nextManaCur)
        )
        _state.value = updated
        persistState(updated, false)
        _feedback.tryEmit(SystemFeedbackEvent.LevelUp)
        val hiddenMsg = if (unlockedNecroNow) {
            " 100%! Necromante + atributo roxo MANA desbloqueados!"
        } else ""
        showToast("Classe obtida: ${bestMatch.name}! (${eligible.size} classe(s) liberada(s), +$goldGain Ouro)$hiddenMsg")
    }

    fun failClassTrial(reason: String = "Você abandonou a Missão de Mudança de Classe.") {
        mutateAndSync { cur ->
            cur.copy(
                penaltyMode = true,
                streak = 0,
                strArm = cur.strArm.copy(
                    penaltySeverity = PenaltySeverity.MODERATE,
                    penaltyChecks = listOf(false, false, false),
                    pendingClassTrialPenalty = true,
                    activeClassTrial = null
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Alert)
        showToast("$reason Zona de Penalidade ativada (nova tentativa 1h após concluir).")
    }

    fun unlockNextShadowSlot() {
        val cur = _state.value
        if (!ClassRuneSystem.hasNecromancer(cur)) {
            showNotice("Requer o título/classe Necromante para desbloquear slots de Sombra.", NoticePriority.BLOCKED)
            return
        }
        val unlockedCount = ClassRuneSystem.getUnlockedShadowSlots(cur)
        if (unlockedCount >= ClassRuneSystem.MAX_SHADOW_SLOTS) {
            showNotice("Todos os 9 slots de Sombra já estão desbloqueados!", NoticePriority.INFO)
            return
        }
        val nextMilestone = ClassRuneSystem.SHADOW_SLOT_MILESTONES.getOrNull(unlockedCount) ?: return
        val (met, progressLabel) = nextMilestone.checkProgress(cur)
        if (!met) {
            showNotice("Slot ${nextMilestone.slotNumber} bloqueado: ${nextMilestone.requirementLabel} ($progressLabel).", NoticePriority.BLOCKED)
            return
        }
        val newCount = (unlockedCount + 1).coerceIn(1, ClassRuneSystem.MAX_SHADOW_SLOTS)
        mutateAndSync { latest ->
            latest.copy(
                strArm = latest.strArm.copy(
                    unlockedShadowSlots = max(latest.strArm.unlockedShadowSlots, newCount)
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.LevelUp)
        showNotice("${nextMilestone.title} desbloqueado! ($newCount/${ClassRuneSystem.MAX_SHADOW_SLOTS} slots)", NoticePriority.SUCCESS)
    }

    fun toggleEquipShadow(shadowId: String) {
        val cur = _state.value
        if (!ClassRuneSystem.hasNecromancer(cur)) {
            showNotice("Sombras bloqueadas! Obtenha a classe Necromante para equipar e invocar sombras.", NoticePriority.BLOCKED)
            return
        }
        val target = cur.shadows.firstOrNull { it.id == shadowId } ?: return
        val maxSlots = ClassRuneSystem.getMaxActiveShadows(cur)
        if (!target.equipped && cur.shadows.count { it.equipped } >= maxSlots) {
            val next = ClassRuneSystem.getNextShadowSlotMilestone(cur)
            val tip = if (next != null) {
                "Libere o ${next.slotNumber}º slot (${next.requirementLabel})."
            } else {
                "Todos os 9 slots estão ocupados."
            }
            showNotice("Limite atual: $maxSlots/${ClassRuneSystem.MAX_SHADOW_SLOTS} sombra(s) ativa(s). $tip", NoticePriority.BLOCKED)
            return
        }
        mutateAndSync { stateNow ->
            val nextShadows = stateNow.shadows.map {
                if (it.id == shadowId) it.copy(equipped = !it.equipped) else it
            }
            val nextComp = when {
                target.equipped && stateNow.strArm.activeCompanionShadowId == shadowId -> null
                !target.equipped && stateNow.strArm.activeCompanionShadowId == null -> shadowId
                else -> stateNow.strArm.activeCompanionShadowId
            }
            stateNow.copy(
                shadows = nextShadows,
                strArm = stateNow.strArm.copy(
                    activeCompanionShadowId = nextComp,
                    shadowAidActive = if (nextComp == null) false else stateNow.strArm.shadowAidActive
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
    }

    fun selectCompanionShadow(shadowId: String) {
        val cur = _state.value
        if (!ClassRuneSystem.hasNecromancer(cur)) {
            showNotice("Sombras bloqueadas! Obtenha Necromante primeiro.", NoticePriority.BLOCKED)
            return
        }
        val target = cur.shadows.firstOrNull { it.id == shadowId } ?: return
        if (!target.equipped) {
            showNotice("Equipe a sombra primeiro para selecioná-la como companheira.", NoticePriority.BLOCKED)
            return
        }
        val meta = GameCatalog.findShadowMeta(shadowId)
        mutateAndSync { it.copy(strArm = it.strArm.copy(activeCompanionShadowId = shadowId)) }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showNotice("${meta?.name ?: "Sombra"} definida como Companheira de Treino!", NoticePriority.SUCCESS)
    }

    fun activateShadowAid() {
        val cur = _state.value
        val now = System.currentTimeMillis()
        val today = BrasiliaTime.getDateString(now)
        if (!ClassRuneSystem.hasNecromancer(cur)) {
            showNotice("Requer Necromante para invocar sombras nos treinos.", NoticePriority.BLOCKED)
            return
        }
        if (cur.penaltyMode) {
            showNotice("Conclua a Zona de Penalidade antes de invocar sombras.", NoticePriority.BLOCKED)
            return
        }
        if (cur.strArm.shadowAidActive) {
            showNotice("Sua sombra companheira já está ativa para o próximo treino!", NoticePriority.INFO)
            return
        }
        val companion = cur.shadows.firstOrNull { it.equipped && it.id == cur.strArm.activeCompanionShadowId }
            ?: cur.shadows.firstOrNull { it.equipped }
        if (companion == null) {
            showNotice("Equipe ao menos 1 sombra para pedir ajuda no treino.", NoticePriority.BLOCKED)
            return
        }
        val usesToday = ClassRuneSystem.getShadowUsesToday(cur, today)
        val maxUses = ClassRuneSystem.getMaxShadowUsesPerDay(cur)
        if (usesToday >= maxUses) {
            showToast("Limite diário atingido ($usesToday/$maxUses usos). Aumente sua MANA ou aguarde o reset!")
            return
        }
        val manaUnlocked = ClassRuneSystem.isManaUnlocked(cur)
        val effMana = ClassRuneSystem.getEffectiveCurrentMana(cur, now)
        if (manaUnlocked && effMana < ClassRuneSystem.SHADOW_USE_MANA_COST) {
            showToast("Mana insuficiente (${effMana}/${ClassRuneSystem.SHADOW_USE_MANA_COST}). Recarrega +10 a cada 30 min ou com Pedra de Mana!")
            return
        }
        val meta = GameCatalog.findShadowMeta(companion.id)
        val bonusPct = ClassRuneSystem.getShadowAidBonusPct(companion).roundToInt()
        mutateAndSync { stateNow ->
            stateNow.copy(
                strArm = stateNow.strArm.copy(
                    activeCompanionShadowId = companion.id,
                    shadowAidActive = true,
                    shadowUsesDateBr = today,
                    shadowUsesToday = usesToday + 1,
                    manaCurrent = if (manaUnlocked) (effMana - ClassRuneSystem.SHADOW_USE_MANA_COST).coerceAtLeast(0) else stateNow.strArm.manaCurrent,
                    manaLastRegenMs = if (manaUnlocked) now else stateNow.strArm.manaLastRegenMs
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.BossHit)
        val costTxt = if (manaUnlocked) " (-${ClassRuneSystem.SHADOW_USE_MANA_COST} Mana)" else " (${usesToday + 1}/$maxUses hoje)"
        showToast("${meta?.name ?: "Sombra"} invocada!$costTxt +$bonusPct% XP/Dano Boss e +60% XP p/ ela no próximo treino!")
    }

    private fun addXpToEquippedShadows(
        shadows: List<ShadowUnit>,
        xpGain: Int,
        boostedCompanionId: String? = null
    ): List<ShadowUnit> =
        shadows.map { sh ->
            if (!sh.equipped) sh
            else {
                val gain = if (boostedCompanionId != null && sh.id == boostedCompanionId) {
                    (xpGain * 1.6).roundToInt()
                } else xpGain
                var newXp = sh.xp + gain
                var newLvl = sh.lvl
                while (newXp >= newLvl * 100 && newLvl < ClassRuneSystem.SHADOW_MAX_LEVEL) {
                    newXp -= newLvl * 100
                    newLvl++
                }
                if (newLvl >= ClassRuneSystem.SHADOW_MAX_LEVEL) {
                    newXp = 0
                }
                sh.copy(xp = newXp, lvl = newLvl)
            }
        }

    // --- SHOP ---
    fun buyItem(itemId: String) {
        val cur = _state.value
        if (cur.penaltyMode) {
            showToast("Loja bloqueada durante a Zona de Penalidade.")
            return
        }
        val item = GameCatalog.findItem(itemId) ?: return
        if (cur.gold < item.price) {
            showToast("Ouro insuficiente.")
            return
        }
        if (item.category == "consumable") {
            val qty = (cur.consumables[item.id] ?: 0) + 1
            mutateAndSync { it.copy(gold = it.gold - item.price, consumables = it.consumables + (item.id to qty)) }
            _feedback.tryEmit(SystemFeedbackEvent.Purchase)
            showToast("${item.name} comprado!")
        } else {
            if (cur.inventory.contains(item.id)) {
                showToast("Você já possui ${item.name}.")
                return
            }
            mutateAndSync { it.copy(gold = it.gold - item.price, inventory = it.inventory + item.id) }
            _feedback.tryEmit(SystemFeedbackEvent.Purchase)
            showToast("${item.name} adicionado ao Inventário!")
        }
    }

    fun useConsumable(consumable: ConsumableId) {
        val cur = _state.value
        val now = System.currentTimeMillis()
        val today = BrasiliaTime.getDateString(now)
        val qty = cur.consumables[consumable.key] ?: 0
        if (qty <= 0) return
        if (consumable == ConsumableId.POTION && !cur.penaltyMode) {
            showToast("Você não está na Zona de Penalidade; a Poção protege automaticamente em caso de falha.")
            return
        }
        if (consumable == ConsumableId.PORTAL_ACCELERATOR) {
            val remMs = (cur.nextPortalUnlockTs - now).coerceAtLeast(0L)
            if (remMs <= 0L) {
                showToast("Nenhum portal está em espera agora!")
                return
            }
            val used = ClassRuneSystem.getPortalAccelUsesToday(cur, today)
            if (used >= ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY) {
                showToast("Limite diário atingido ($used/${ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY} Aceleradores hoje).")
                return
            }
            val nextUnlock = (cur.nextPortalUnlockTs - ClassRuneSystem.PORTAL_ACCEL_REDUCTION_MS).coerceAtLeast(now)
            val prevRiftUsed = ClassRuneSystem.getRiftKeyUsesToday(cur, today)
            mutateAndSync {
                it.copy(
                    consumables = it.consumables + (consumable.key to (qty - 1)),
                    nextPortalUnlockTs = nextUnlock,
                    strArm = it.strArm.copy(
                        portalAccelUsesDateBr = today,
                        portalAccelUsesToday = used + 1,
                        riftKeyUsesToday = prevRiftUsed
                    )
                )
            }
            _feedback.tryEmit(SystemFeedbackEvent.Check)
            val remMin = ceil(((nextUnlock - now).coerceAtLeast(0L)) / 60000.0).toInt()
            showToast(
                if (remMin <= 0) "Acelerador usado! Portal liberado imediatamente! (${used + 1}/${ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY} hoje)"
                else "Acelerador usado! -30 min na espera (restam ${remMin}m · ${used + 1}/${ClassRuneSystem.MAX_PORTAL_ACCEL_USES_PER_DAY} hoje)."
            )
            return
        }
        if (consumable == ConsumableId.RIFT_KEY) {
            val remMs = (cur.nextPortalUnlockTs - now).coerceAtLeast(0L)
            if (remMs <= 0L) {
                showToast("Nenhum portal está em espera agora!")
                return
            }
            val used = ClassRuneSystem.getRiftKeyUsesToday(cur, today)
            if (used >= ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY) {
                showToast("Limite diário atingido ($used/${ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY} Chaves Dimensionais hoje).")
                return
            }
            val prevAccelUsed = ClassRuneSystem.getPortalAccelUsesToday(cur, today)
            mutateAndSync {
                it.copy(
                    consumables = it.consumables + (consumable.key to (qty - 1)),
                    nextPortalUnlockTs = 0L,
                    strArm = it.strArm.copy(
                        portalAccelUsesDateBr = today,
                        portalAccelUsesToday = prevAccelUsed,
                        riftKeyUsesToday = used + 1
                    )
                )
            }
            _feedback.tryEmit(SystemFeedbackEvent.LevelUp)
            showToast("Chave Dimensional usada! Espera removida — entre no próximo portal agora! (${used + 1}/${ClassRuneSystem.MAX_RIFT_KEY_USES_PER_DAY} hoje)")
            return
        }
        val base = cur.copy(consumables = cur.consumables + (consumable.key to (qty - 1)))
        val manaUnlocked = ClassRuneSystem.isManaUnlocked(base)
        val restoredMana = if (manaUnlocked && consumable == ConsumableId.MANA_STONE) {
            val maxMana = ClassRuneSystem.getMaxMana(base)
            (ClassRuneSystem.getEffectiveCurrentMana(base, now) + 40).coerceAtMost(maxMana)
        } else base.strArm.manaCurrent
        val modified = when (consumable) {
            ConsumableId.POTION -> base.copy(
                penaltyMode = false,
                xp = base.xp + base.strArm.heldXpBonus,
                strArm = base.strArm.copy(heldXpBonus = 0, heldPoints = 0)
            )
            ConsumableId.PURIFIED_WATER -> base.copy(xp = base.xp + 35, gold = base.gold + 15)
            ConsumableId.MANA_STONE -> base.copy(
                xp = base.xp + 50,
                points = base.points + 1,
                strArm = base.strArm.copy(
                    manaCurrent = restoredMana,
                    manaLastRegenMs = if (manaUnlocked) now else base.strArm.manaLastRegenMs
                )
            )
            ConsumableId.CRYSTAL_SHARD -> base.copy(stats = base.stats.plus(StatKey.FOR, 1).plus(StatKey.AGI, 1))
            ConsumableId.ELIXIR_OF_LIFE -> {
                val fullMana = if (manaUnlocked) ClassRuneSystem.getMaxMana(base) else base.strArm.manaCurrent
                base.copy(
                    penaltyMode = false,
                    xp = base.xp + 120 + base.strArm.heldXpBonus,
                    points = base.points + 2 + base.strArm.heldPoints,
                    strArm = base.strArm.copy(
                        fatigueAccum = 0.0,
                        nextSessionRecovery = false,
                        heldXpBonus = 0,
                        heldPoints = 0,
                        manaCurrent = fullMana,
                        manaLastRegenMs = if (manaUnlocked) now else base.strArm.manaLastRegenMs
                    )
                )
            }
            ConsumableId.PORTAL_ACCELERATOR, ConsumableId.RIFT_KEY -> base
        }
        val (leveled, gained) = WorkoutEngine.applyLevelUp(modified)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0 || consumable == ConsumableId.ELIXIR_OF_LIFE) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val effectMsg = when (consumable) {
            ConsumableId.POTION -> "Poção usada! Você saiu da Zona de Penalidade."
            ConsumableId.PURIFIED_WATER -> "Elixir usado: +35 XP e +15 Ouro!"
            ConsumableId.MANA_STONE -> if (manaUnlocked) "Pedra de Mana: +50 XP, +1 Ponto e +40 Mana!" else "Pedra de Mana usada: +50 XP e +1 Ponto de Atributo!"
            ConsumableId.CRYSTAL_SHARD -> "Fragmento usado: +1 FOR e +1 AGI permanentes!"
            ConsumableId.ELIXIR_OF_LIFE -> {
                val manaTxt = if (manaUnlocked) ", Mana 100%" else ""
                val penTxt = if (cur.penaltyMode) ", Penalidade curada" else ""
                "Elixir da Vida consumido! Fadiga zerada$penTxt$manaTxt, +120 XP e +2 Pontos livres!"
            }
            ConsumableId.PORTAL_ACCELERATOR, ConsumableId.RIFT_KEY -> ""
        }
        showNotice(
            if (gained > 0) "$effectMsg Subiu +$gained nível(is)!" else effectMsg,
            NoticePriority.SUCCESS
        )
    }

    // --- PORTALS & CASTLE ---
    fun enterPortal(template: PortalTemplate, isRed: Boolean, diffMult: Double) {
        val cur = _state.value
        val now = System.currentTimeMillis()
        if (cur.nextPortalUnlockTs > now) {
            showToast("Aguarde o intervalo do portal.")
            return
        }
        val rank = WorkoutEngine.getRank(cur.level)
        val baseXp = if (isRed) 260 else 150
        val baseGold = if (isRed) 140 else 80
        val statGain = if (isRed || diffMult >= 1.5) (if (diffMult >= 2.0) 2 else 1) else 0
        val statKey = StatKey.entries[Random.nextInt(StatKey.entries.size)]
        val scaledTasks = WorkoutEngine.buildScaledPortalTasks(cur, template, isRed, diffMult)
        val diffSpec = WorkoutEngine.getPortalDifficultySpec(diffMult)
        val session = ActivePortalSession(
            name = "${template.title} (${rank.name} · ${diffSpec.label})",
            boss = template.boss,
            desc = "${template.desc} · ${diffSpec.summary}",
            redPortal = isRed,
            diffMult = diffMult,
            tasks = scaledTasks,
            checks = List(scaledTasks.size) { false },
            rewardXp = (baseXp * diffMult).roundToInt(),
            rewardGold = (baseGold * diffMult).roundToInt(),
            rewardStatKey = statKey,
            rewardStatGain = statGain,
            startedAtMs = now,
            deadlineMs = now + 60 * 60 * 1000L
        )
        _state.value = cur.copy(activePortal = session)
        showNotice("Portal aberto (${diffSpec.label})! Conclua as tarefas em até 1h.", NoticePriority.INFO)
    }

    fun togglePortalCheck(idx: Int) {
        val active = _state.value.activePortal ?: return
        val next = active.checks.toMutableList()
        if (idx in next.indices) next[idx] = !next[idx]
        _state.value = _state.value.copy(activePortal = active.copy(checks = next))
    }

    fun abandonPortal() {
        _state.value = _state.value.copy(activePortal = null)
        showToast("Você recuou do Portal.")
    }

    fun completeActivePortal() {
        val cur = _state.value
        val session = cur.activePortal ?: return
        val now = System.currentTimeMillis()
        if (now > session.deadlineMs) {
            _state.value = cur.copy(activePortal = null)
            showToast("O prazo de 1h do portal expirou e a fenda se fechou.")
            return
        }
        val today = BrasiliaTime.getDateString(now)
        val tracker = if (cur.dailyBossTracker.dateBr == today) cur.dailyBossTracker else DailyBossTracker(dateBr = today)

        var nextStats = cur.stats
        if (session.rewardStatGain > 0) {
            nextStats = nextStats.plus(session.rewardStatKey, session.rewardStatGain)
        }

        val mods = StrArmFormulas.computeStatusModifiers(cur)
        val build = ClassRuneSystem.computeActiveBuildBonuses(cur)
        val rankIdx = StrArmFormulas.rankIdxFromLevel(cur.level)
        val lootSource = if (session.redPortal) LootSource.RED_PORTAL else LootSource.BLUE_PORTAL
        val drop = ClassRuneSystem.rollLootDrop(
            source = lootSource,
            rankIdx = rankIdx,
            dropBonusPct = build.dropPct,
            ownedInventory = cur.inventory,
            ownedRunes = cur.strArm.ownedRunes
        )
        val (withDrop, dropTxt) = applyLootDrop(cur, drop)
        var dropMsg = dropTxt

        val shadows = withDrop.shadows.toMutableList()
        val hasNecromancer = ClassRuneSystem.hasNecromancer(cur)
        if (hasNecromancer && shadows.size < GameCatalog.ALL_SHADOWS.size && Random.nextFloat() < (if (session.redPortal) 0.65f else 0.35f)) {
            val nextMeta = GameCatalog.ALL_SHADOWS.firstOrNull { m -> shadows.none { it.id == m.id } }
            if (nextMeta != null) {
                val maxSh = ClassRuneSystem.getMaxActiveShadows(cur)
                shadows.add(ShadowUnit(nextMeta.id, 1, 0, shadows.count { it.equipped } < maxSh))
                dropMsg += " · Sombra extraída: ${nextMeta.name}!"
            }
        }

        val aidActive = cur.strArm.shadowAidActive
        val companion = if (aidActive) {
            shadows.firstOrNull { it.equipped && it.id == cur.strArm.activeCompanionShadowId }
                ?: shadows.firstOrNull { it.equipped }
        } else null
        val aidBonusPct = ClassRuneSystem.getShadowAidBonusPct(companion)
        val portalXp = (session.rewardXp * (1.0 + (mods.intPerXpBonusPct + aidBonusPct) / 100.0)).roundToInt()
        val portalGold = ((session.rewardGold + mods.intQuestGoldBonus) * (1.0 + build.goldPct / 100.0)).roundToInt()
        val shXp = (65 * (1.0 + build.shadowXpPct / 100.0)).roundToInt()
        val next = withDrop.copy(
            xp = if (cur.penaltyMode) withDrop.xp else withDrop.xp + portalXp,
            gold = withDrop.gold + portalGold,
            stats = nextStats,
            shadows = addXpToEquippedShadows(shadows, shXp, if (aidActive) companion?.id else null),
            promoProgress = withDrop.promoProgress + 1,
            portalRotation = if (session.redPortal) withDrop.portalRotation else withDrop.portalRotation + 1,
            redPortalRotation = if (session.redPortal) withDrop.redPortalRotation + 1 else withDrop.redPortalRotation,
            nextPortalUnlockTs = now + ClassRuneSystem.PORTAL_COOLDOWN_MS,
            activePortal = null,
            dailyBossTracker = if (session.redPortal) {
                tracker.copy(bonusAttacksEarned = (tracker.bonusAttacksEarned + 1).coerceAtMost(2))
            } else tracker,
            strArm = withDrop.strArm.copy(
                shadowAidActive = false,
                heldXpBonus = if (cur.penaltyMode) withDrop.strArm.heldXpBonus + portalXp else withDrop.strArm.heldXpBonus
            )
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(next)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val lvlMsg = if (gained > 0) " · +$gained Nível(is)!" else ""
        val xpTag = if (cur.penaltyMode) "+$portalXp XP (retido)" else "+$portalXp XP"
        showToast("Portal limpo! $xpTag, +$portalGold Ouro$lvlMsg$dropMsg · Espera 1h (use Acelerador/Chave).")
    }

    fun conquerCastleFloor() {
        val cur = _state.value
        if (!cur.keyCastle) {
            showToast("Alcance o Nível 21 para obter a Chave do Castelo.")
            return
        }
        val floor = cur.castleFloor
        val rankIdx = StrArmFormulas.rankIdxFromLevel(cur.level)
        val mods = StrArmFormulas.computeStatusModifiers(cur)
        val build = ClassRuneSystem.computeActiveBuildBonuses(cur)
        val aidActive = cur.strArm.shadowAidActive
        val companion = if (aidActive) {
            cur.shadows.firstOrNull { it.equipped && it.id == cur.strArm.activeCompanionShadowId }
                ?: cur.shadows.firstOrNull { it.equipped }
        } else null
        val aidBonusPct = ClassRuneSystem.getShadowAidBonusPct(companion)
        val xpGain = ((220 + floor * 12) * (1.0 + (mods.intPerXpBonusPct + aidBonusPct) / 100.0)).roundToInt()
        val goldGain = ((150 + floor * 8 + mods.intQuestGoldBonus) * (1.0 + build.goldPct / 100.0)).roundToInt()
        val shXp = (85 * (1.0 + build.shadowXpPct / 100.0)).roundToInt()

        val drop = ClassRuneSystem.rollLootDrop(
            source = LootSource.CASTLE,
            rankIdx = rankIdx,
            castleFloor = floor,
            dropBonusPct = build.dropPct,
            ownedInventory = cur.inventory,
            ownedRunes = cur.strArm.ownedRunes
        )
        val (withDrop, dropMsg) = applyLootDrop(cur, drop)

        val updated = withDrop.copy(
            castleFloor = (floor + 1).coerceAtMost(100),
            xp = if (cur.penaltyMode) withDrop.xp else withDrop.xp + xpGain,
            gold = withDrop.gold + goldGain,
            keyGate = withDrop.keyGate || floor >= 1,
            keyCartenon = withDrop.keyCartenon || floor >= 75,
            shadows = addXpToEquippedShadows(withDrop.shadows, shXp, if (aidActive) companion?.id else null),
            strArm = withDrop.strArm.copy(
                shadowAidActive = false,
                heldXpBonus = if (cur.penaltyMode) withDrop.strArm.heldXpBonus + xpGain else withDrop.strArm.heldXpBonus
            )
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val lvlMsg = if (gained > 0) " Subiu +$gained nível(is)!" else ""
        val xpTag = if (cur.penaltyMode) "+$xpGain XP (retido)" else "+$xpGain XP"
        showToast("Andar $floor conquistado! $xpTag, +$goldGain Ouro.$dropMsg Andar ${leveled.castleFloor}.$lvlMsg")
    }

    // --- GUILD, FRIENDS, BOSS RAID & DUELS ---
    fun changeRaidRoom(rawRoom: String) {
        val normalized = WorkoutEngine.normalizeRoomCode(rawRoom)
        _raidRoom.value = normalized
        mutateAndSync { it.copy(activeRaidRoom = normalized) }
        viewModelScope.launch {
            repository.ensureRaidExists(
                normalized,
                BrasiliaTime.getWeekKey(),
                _state.value.strArm.guildBossProgressIndex
            )
        }
        showNotice("Sala de Raid alterada para $normalized.", NoticePriority.INFO)
    }

    fun selectBossTrialOption(index: Int) {
        val today = BrasiliaTime.getDateString()
        mutateAndSync {
            it.copy(
                bossTrial = it.bossTrial.copy(
                    dateBr = today,
                    selectedOptionIdx = index.coerceIn(0, 2)
                )
            )
        }
    }

    fun startBossTrialTimer(seconds: Int) {
        val clamped = seconds.coerceIn(10, 180)
        trialEndMs = System.currentTimeMillis() + clamped * 1000L
        _trialTimerLeft.value = clamped
    }

    fun completeBossTrial(optionTitle: String) {
        val today = BrasiliaTime.getDateString()
        val cur = _state.value
        val used = if (cur.dailyBossTracker.dateBr == today) cur.dailyBossTracker.attacksUsed else 0
        val nextUnlocked = max(
            if (cur.bossTrial.dateBr == today) cur.bossTrial.unlockedAttacksToday else 0,
            used + 1
        )
        trialEndMs = null
        _trialTimerLeft.value = null
        mutateAndSync {
            it.copy(
                bossTrial = it.bossTrial.copy(
                    dateBr = today,
                    unlockedAttacksToday = nextUnlocked,
                    lastCompletedTitle = optionTitle.take(100)
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("Prova concluída! Ataque ao Boss desbloqueado.")
    }

    fun attackWeeklyBoss() {
        val cur = _state.value
        val today = BrasiliaTime.getDateString()
        if (cur.penaltyMode) {
            showToast("Saia da Zona de Penalidade antes de atacar o Boss!")
            return
        }
        val (used, limit) = WorkoutEngine.getDailyBossAttackLimit(cur, today)
        if (used >= limit) {
            showToast("Limite diário atingido ($used/$limit). Conclua Missão Diária ou Portal Vermelho!")
            return
        }
        if (!WorkoutEngine.isBossTrialUnlocked(cur, today)) {
            showToast("Conclua 1 Prova do Boss antes de atacar!")
            return
        }
        val dmg = WorkoutEngine.calculateHunterBossDamage(cur).toLong()
        _isAttackingBoss.value = true
        viewModelScope.launch {
            val res = repository.attackRaidBoss(
                roomCode = _raidRoom.value,
                weekKey = BrasiliaTime.getWeekKey(),
                playerName = cur.name,
                rawDamage = dmg
            )
            _isAttackingBoss.value = false
            res.onSuccess { outcome ->
                val aidWasActive = cur.strArm.shadowAidActive
                val companionId = if (aidWasActive) {
                    cur.shadows.firstOrNull { it.equipped && it.id == cur.strArm.activeCompanionShadowId }?.id
                        ?: cur.shadows.firstOrNull { it.equipped }?.id
                } else null
                mutateAndSync { latest ->
                    val tracker = if (latest.dailyBossTracker.dateBr == today) latest.dailyBossTracker else DailyBossTracker(dateBr = today)
                    val build = ClassRuneSystem.computeActiveBuildBonuses(latest)
                    val shXp = (50 * (1.0 + build.shadowXpPct / 100.0)).roundToInt()
                    latest.copy(
                        dailyBossTracker = tracker.copy(attacksUsed = tracker.attacksUsed + 1),
                        shadows = addXpToEquippedShadows(latest.shadows, shXp, companionId),
                        strArm = latest.strArm.copy(shadowAidActive = false)
                    )
                }
                _feedback.tryEmit(if (outcome.defeatedNow) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.BossHit)
                showToast(
                    when {
                        outcome.lockedAtOneHp -> "Você causou ${outcome.dealtDamage} de dano! HP travado em 1 — chame 1 amigo!"
                        outcome.defeatedNow -> "${outcome.bossName} derrotado em cooperação! Resgate sua recompensa."
                        else -> "Você causou ${outcome.dealtDamage} de dano em ${outcome.bossName}!"
                    }
                )
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Não foi possível atacar o Boss.")
            }
        }
    }

    fun claimWeeklyBossReward() {
        val raid = activeRaid.value ?: return
        if (!raid.defeated) return
        val myContrib = raidContributions.value.firstOrNull { it.playerId == currentUserId } ?: return
        if (myContrib.claimed || myContrib.damage <= 0L) return

        val totalDmg = raid.totalDamage.coerceAtLeast(1L)
        val ratio = myContrib.damage.toDouble() / totalDmg.toDouble()
        val xpReward = ((raid.rewardPool["xp"] ?: 420L) * ratio).roundToInt().coerceAtLeast(30)
        val goldReward = ((raid.rewardPool["gold"] ?: 260L) * ratio).roundToInt().coerceAtLeast(20)
        val honorReward = ((raid.rewardPool["honor"] ?: 80L) * ratio).roundToInt().coerceAtLeast(10)

        viewModelScope.launch {
            repository.markRaidContributionClaimed(_raidRoom.value, BrasiliaTime.getWeekKey(), myContrib)
                .onSuccess {
                    val cur = _state.value
                    val mods = StrArmFormulas.computeStatusModifiers(cur)
                    val build = ClassRuneSystem.computeActiveBuildBonuses(cur)
                    val totalXp = (xpReward * (1.0 + mods.intPerXpBonusPct / 100.0)).roundToInt()
                    val totalGold = ((goldReward + mods.intQuestGoldBonus) * (1.0 + build.goldPct / 100.0)).roundToInt()
                    val raidIdx = raid.bossIndex.toInt().coerceIn(0, GameCatalog.WEEKLY_BOSS_TEMPLATES.lastIndex)
                    val curProg = cur.strArm.guildBossProgressIndex.coerceIn(0, GameCatalog.WEEKLY_BOSS_TEMPLATES.lastIndex)
                    val nextBossProg = if (raidIdx == curProg) {
                        (curProg + 1).coerceAtMost(GameCatalog.WEEKLY_BOSS_TEMPLATES.lastIndex)
                    } else curProg
                    val advanced = nextBossProg > curProg
                    val updated = cur.copy(
                        xp = if (cur.penaltyMode) cur.xp else cur.xp + totalXp,
                        gold = cur.gold + totalGold,
                        guildHonor = cur.guildHonor + honorReward,
                        strArm = cur.strArm.copy(
                            heldXpBonus = if (cur.penaltyMode) cur.strArm.heldXpBonus + totalXp else cur.strArm.heldXpBonus,
                            guildBossProgressIndex = nextBossProg
                        )
                    )
                    val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
                    _state.value = leveled
                    persistState(leveled, false)
                    _feedback.tryEmit(if (gained > 0 || advanced) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
                    val lvlMsg = if (gained > 0) " Subiu +$gained nível(is)!" else ""
                    val bossMsg = if (advanced) {
                        val nextBossName = GameCatalog.WEEKLY_BOSS_TEMPLATES[nextBossProg].name
                        " · Próximo Boss liberado: #${nextBossProg + 1} $nextBossName!"
                    } else ""
                    val xpTag = if (cur.penaltyMode) "+$totalXp XP (retido)" else "+$totalXp XP"
                    showNotice("Recompensa resgatada: $xpTag, +$totalGold Ouro, +$honorReward Honra!$lvlMsg$bossMsg", NoticePriority.SUCCESS)
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Erro ao resgatar recompensa.")
                }
        }
    }

    fun addFriendByCode(rawCode: String) {
        viewModelScope.launch {
            repository.lookupFriendByCode(rawCode)
                .onSuccess { friendUid ->
                    if (friendUid == currentUserId) {
                        showToast("Esse é o seu próprio código de amigo!")
                        return@onSuccess
                    }
                    if (_state.value.friendUids.contains(friendUid)) {
                        showToast("Esse caçador já está na sua lista de amigos.")
                        return@onSuccess
                    }
                    mutateAndSync { it.copy(friendUids = (it.friendUids + friendUid).distinct()) }
                    showToast("Amigo adicionado à sua Guilda!")
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Código não encontrado.")
                }
        }
    }

    fun toggleFriend(targetUid: String) {
        if (targetUid == currentUserId) return
        val cur = _state.value
        val already = cur.friendUids.contains(targetUid)
        mutateAndSync {
            it.copy(
                friendUids = if (already) it.friendUids - targetUid else (it.friendUids + targetUid).distinct()
            )
        }
        showToast(if (already) "Amigo removido da lista." else "Amigo adicionado à sua Guilda!")
    }

    fun sendChallenge(target: HunterCard, type: GameCatalog.ChallengeTypeDef) {
        viewModelScope.launch {
            repository.createChallenge(_state.value.name, target, type)
                .onSuccess {
                    showToast("Desafio enviado para ${target.name}!")
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Falha ao enviar desafio.")
                }
        }
    }

    fun completeChallenge(challenge: ChallengeDoc) {
        if (challenge.status == "completed" || currentUserId in challenge.rewardedUids) {
            showToast("Este duelo já foi concluído.")
            return
        }
        viewModelScope.launch {
            repository.completeChallenge(challenge)
                .onSuccess {
                    val cur = _state.value
                    val mods = StrArmFormulas.computeStatusModifiers(cur)
                    val build = ClassRuneSystem.computeActiveBuildBonuses(cur)
                    val duelXp = (challenge.xp.toInt() * (1.0 + mods.intPerXpBonusPct / 100.0)).roundToInt()
                    val duelGold = ((challenge.gold.toInt() + mods.intQuestGoldBonus) * (1.0 + build.goldPct / 100.0)).roundToInt()
                    val updated = cur.copy(
                        xp = if (cur.penaltyMode) cur.xp else cur.xp + duelXp,
                        gold = cur.gold + duelGold,
                        guildHonor = cur.guildHonor + challenge.honor.toInt(),
                        strArm = if (cur.penaltyMode) cur.strArm.copy(heldXpBonus = cur.strArm.heldXpBonus + duelXp) else cur.strArm
                    )
                    val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
                    _state.value = leveled
                    persistState(leveled, false)
                    _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
                    val lvlMsg = if (gained > 0) " Subiu +$gained nível(is)!" else ""
                    val xpTag = if (cur.penaltyMode) "+$duelXp XP (retido)" else "+$duelXp XP"
                    showToast("Duelo concluído! $xpTag, +$duelGold Ouro!$lvlMsg")
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Erro ao concluir duelo.")
                }
        }
    }

    // --- ACCOUNT & SETTINGS ---
    fun saveHunterName(newName: String) {
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) {
            showToast("Digite um nome válido.")
            return
        }
        mutateAndSync { it.copy(name = clean) }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("Nome atualizado para $clean.")
    }

    fun updateProfilePhoto(dataUri: String) {
        if (dataUri.isBlank()) return
        mutateAndSync { it.copy(photoUrl = dataUri) }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("Foto de perfil atualizada e sincronizada!")
    }

    fun resetProfilePhotoToGoogle() {
        mutateAndSync { it.copy(photoUrl = initialPhotoUrl) }
        showToast(if (initialPhotoUrl.isNotBlank()) "Foto restaurada para a conta Google." else "Foto removida.")
    }

    fun selectAvatarPreset(presetId: String) {
        mutateAndSync { it.copy(avatarPreset = presetId) }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
    }

    fun selectAvatarFrame(frameId: String) {
        val frame = ProfileCustomization.findFrame(frameId)
        val cur = _state.value
        if (!ProfileCustomization.isFrameUnlocked(frame, cur.level)) {
            showToast("Moldura bloqueada! Alcance o Nível ${frame.requiredLevel} para liberar.")
            return
        }
        mutateAndSync { it.copy(strArm = it.strArm.copy(selectedFrameId = frame.id)) }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("Moldura \"${frame.name}\" equipada!")
    }

    fun selectProfileBanner(bannerId: String) {
        val banner = ProfileCustomization.findBanner(bannerId)
        val cur = _state.value
        if (!ProfileCustomization.isBannerUnlocked(banner, cur)) {
            showToast("Banner bloqueado! Requisito: ${banner.unlockLabel}.")
            return
        }
        mutateAndSync { it.copy(strArm = it.strArm.copy(selectedBannerId = banner.id)) }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("Banner \"${banner.name}\" equipado!")
    }

    fun selectBioQuote(bioId: String) {
        val quote = ProfileCustomization.findBioQuote(bioId)
        mutateAndSync { it.copy(strArm = it.strArm.copy(bioQuoteId = quote.id)) }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("Biografia do cartão atualizada!")
    }

    fun updateEquipment(
        config: EquipmentConfig,
        dumbbellKg: Int,
        endurancePref: com.example.data.EndurancePreference = _state.value.strArm.endurancePref,
        locomotionPref: com.example.data.LocomotionPreference = _state.value.strArm.locomotionPref,
        enabledExercises: Set<String> = _state.value.strArm.enabledExercises
    ) {
        mutateAndSync {
            it.copy(
                equipment = config,
                hasDumbbells = config.dumbbells,
                dumbbellKg = dumbbellKg.coerceIn(2, 120),
                strArm = it.strArm.copy(
                    endurancePref = endurancePref,
                    locomotionPref = locomotionPref,
                    enabledExercises = ExerciseToggle.sanitize(enabledExercises)
                )
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
        showToast("Equipamentos e preferências atualizados!")
    }

    fun toggleMuted() {
        mutateAndSync { it.copy(muted = !it.muted) }
    }

    fun setMusicEnabled(enabled: Boolean) {
        mutateAndSync { it.copy(musicEnabled = enabled) }
        showToast(if (enabled) "Trilha sonora de treino ativada." else "Trilha sonora pausada.")
    }

    fun setMusicVolume(volume: Float) {
        _state.value = _state.value.copy(musicVolume = volume.coerceIn(0f, 1f))
    }

    fun persistMusicVolume(volume: Float) {
        mutateAndSync { it.copy(musicVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        mutateAndSync { it.copy(sfxEnabled = enabled) }
        if (enabled) _feedback.tryEmit(SystemFeedbackEvent.Check)
    }

    fun setVibrationEnabled(enabled: Boolean) {
        mutateAndSync { it.copy(vibrationEnabled = enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        mutateAndSync { it.copy(notificationsEnabled = enabled) }
        showToast(if (enabled) "Lembretes diários ativados para ${_state.value.alarmTime}!" else "Lembretes diários desativados.")
    }

    fun setAlarmTime(time: String) {
        val clean = time.trim().take(5)
        mutateAndSync { it.copy(alarmTime = clean) }
        showToast("Horário do lembrete ajustado para $clean.")
    }

    fun triggerTestAlert() {
        _feedback.tryEmit(SystemFeedbackEvent.Alert)
        showToast("Alerta de teste disparado!")
    }

    fun resetProgress() {
        val cur = _state.value
        val fresh = WorkoutEngine.buildInitialState(currentUserId, cur.name, cur.photoUrl)
        _state.value = fresh
        persistState(fresh, false)
        showToast("Progresso reiniciado para Nível 1.")
    }
}
