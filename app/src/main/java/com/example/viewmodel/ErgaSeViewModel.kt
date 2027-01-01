package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivePortalSession
import com.example.data.BrasiliaTime
import com.example.data.ChallengeDoc
import com.example.data.ConsumableId
import com.example.data.DailyBossTracker
import com.example.data.EquipSlot
import com.example.data.EquipmentConfig
import com.example.data.ErgaSeRepository
import com.example.data.GameCatalog
import com.example.data.HunterCard
import com.example.data.PenaltySeverity
import com.example.data.PlayerGameState
import com.example.data.PortalTemplate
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
                        repository.ensureRaidExists(fresh.activeRaidRoom, BrasiliaTime.getWeekKey())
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
                            repository.ensureRaidExists(synced.activeRaidRoom, BrasiliaTime.getWeekKey())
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
            repository.ensureRaidExists(_raidRoom.value, BrasiliaTime.getWeekKey())
        }
        showToast("Sincronizando com o Google / Firebase...")
    }

    fun clearToast() {
        _toast.value = null
    }

    fun showToast(msg: String) {
        _toast.value = msg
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
        val baseXp = 250
        val totalXp = (baseXp * (1.0 + mods.intPerXpBonusPct / 100.0)).roundToInt()
        val bonusGold = mods.intDailyGoldBonus
        val progressed = StrArmFormulas.advanceMesocycleOnWorkoutComplete(cur, completedClean = true)
        val updated = progressed.copy(
            dailyCompleted = true,
            dailyChecks = listOf(true, true, true, true),
            xp = progressed.xp + totalXp,
            gold = progressed.gold + 120 + bonusGold,
            streak = progressed.streak + 1,
            promoProgress = progressed.promoProgress + 1,
            shadows = addXpToEquippedShadows(progressed.shadows, 45),
            dailyBossTracker = tracker.copy(bonusAttacksEarned = (tracker.bonusAttacksEarned + 1).coerceAtMost(2))
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val weekTag = "S${leveled.strArm.mesoWeek}"
        showToast(
            if (gained > 0) "Missão concluída! +$gained Nível(is), +$totalXp XP ($weekTag) e +1 ataque Boss!"
            else "Missão concluída! +$totalXp XP, +${120 + bonusGold} Ouro ($weekTag) e +1 ataque Boss!"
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
                strArm = it.strArm.copy(penaltySeverity = severity)
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Alert)
        showToast("Zona de Penalidade (${severity.label}) ativada! Bônus de XP e alocação ficam retidos até concluir.")
    }

    fun completePenaltyMode() {
        val cur = _state.value
        val wasSevere = cur.strArm.penaltySeverity == PenaltySeverity.SEVERE
        val releasedXp = cur.strArm.heldXpBonus
        val now = System.currentTimeMillis()
        val updated = cur.copy(
            penaltyMode = false,
            xp = cur.xp + 90 + releasedXp,
            gold = cur.gold + 40,
            strArm = cur.strArm.copy(
                heldXpBonus = 0,
                heldPoints = 0,
                nextSessionRecovery = wasSevere || cur.strArm.nextSessionRecovery,
                recoveryUntilMs = if (wasSevere) now + 24L * 60L * 60L * 1000L else cur.strArm.recoveryUntilMs
            )
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val recMsg = if (wasSevere) " Recuperação de 24h ativa." else ""
        val xpMsg = if (releasedXp > 0) " (+$releasedXp XP retidos liberados)" else ""
        showToast(
            if (gained > 0) "Penalidade superada! Subiu +$gained nível(is)!$xpMsg$recMsg"
            else "Penalidade superada! Sistema restaurado.$xpMsg$recMsg"
        )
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
        val nextClass = if (rank.id == "C") "Necromante" else cur.hunterClass
        val next = cur.copy(
            level = (cur.level + 1).coerceAtMost(120),
            promoProgress = 0,
            points = cur.points + 5,
            gold = cur.gold + 200,
            hunterClass = nextClass,
            keyCastle = cur.keyCastle || (cur.level + 1 >= 21)
        )
        _state.value = next
        persistState(next, false)
        _feedback.tryEmit(SystemFeedbackEvent.LevelUp)
        showToast("Despertar concluído! Novo Rank e +5 Pontos de Atributo!")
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

    fun toggleEquipShadow(shadowId: String) {
        val cur = _state.value
        val target = cur.shadows.firstOrNull { it.id == shadowId } ?: return
        if (!target.equipped && cur.shadows.count { it.equipped } >= 3) {
            showToast("Você só pode equipar até 3 sombras ativas.")
            return
        }
        mutateAndSync { stateNow ->
            stateNow.copy(
                shadows = stateNow.shadows.map {
                    if (it.id == shadowId) it.copy(equipped = !it.equipped) else it
                }
            )
        }
        _feedback.tryEmit(SystemFeedbackEvent.Check)
    }

    private fun addXpToEquippedShadows(shadows: List<ShadowUnit>, xpGain: Int): List<ShadowUnit> =
        shadows.map { sh ->
            if (!sh.equipped) sh
            else {
                var newXp = sh.xp + xpGain
                var newLvl = sh.lvl
                while (newXp >= newLvl * 100 && newLvl < 20) {
                    newXp -= newLvl * 100
                    newLvl++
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
        val qty = cur.consumables[consumable.key] ?: 0
        if (qty <= 0) return
        if (consumable == ConsumableId.POTION && !cur.penaltyMode) {
            showToast("Você não está na Zona de Penalidade; a Poção protege automaticamente em caso de falha.")
            return
        }
        val base = cur.copy(consumables = cur.consumables + (consumable.key to (qty - 1)))
        val modified = when (consumable) {
            ConsumableId.POTION -> base.copy(
                penaltyMode = false,
                xp = base.xp + base.strArm.heldXpBonus,
                strArm = base.strArm.copy(heldXpBonus = 0, heldPoints = 0)
            )
            ConsumableId.PURIFIED_WATER -> base.copy(xp = base.xp + 35, gold = base.gold + 15)
            ConsumableId.MANA_STONE -> base.copy(xp = base.xp + 50, points = base.points + 1)
            ConsumableId.CRYSTAL_SHARD -> base.copy(stats = base.stats.plus(StatKey.FOR, 1).plus(StatKey.AGI, 1))
        }
        val (leveled, gained) = WorkoutEngine.applyLevelUp(modified)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val effectMsg = when (consumable) {
            ConsumableId.POTION -> "Poção usada! Você saiu da Zona de Penalidade."
            ConsumableId.PURIFIED_WATER -> "Elixir usado: +35 XP e +15 Ouro!"
            ConsumableId.MANA_STONE -> "Pedra de Mana usada: +50 XP e +1 Ponto de Atributo!"
            ConsumableId.CRYSTAL_SHARD -> "Fragmento usado: +1 FOR e +1 AGI permanentes!"
        }
        showToast(if (gained > 0) "$effectMsg Subiu +$gained nível(is)!" else effectMsg)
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
        val session = ActivePortalSession(
            name = "${template.title} (${rank.name})",
            boss = template.boss,
            desc = template.desc,
            redPortal = isRed,
            diffMult = diffMult,
            tasks = template.tasks,
            checks = List(template.tasks.size) { false },
            rewardXp = (baseXp * diffMult).roundToInt(),
            rewardGold = (baseGold * diffMult).roundToInt(),
            rewardStatKey = statKey,
            rewardStatGain = statGain,
            startedAtMs = now,
            deadlineMs = now + 60 * 60 * 1000L
        )
        _state.value = cur.copy(activePortal = session)
        showToast("Portal aberto! Conclua as tarefas em até 1h.")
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

        val inv = cur.inventory.toMutableList()
        var dropMsg = ""
        if (Random.nextFloat() < (if (session.redPortal) 0.55f else 0.25f)) {
            val missingDrop = GameCatalog.BOSS_DROPS.firstOrNull { it.id !in inv }
            if (missingDrop != null) {
                inv.add(missingDrop.id)
                dropMsg = " · Drop: ${missingDrop.name}!"
            }
        }

        val shadows = cur.shadows.toMutableList()
        if ((session.redPortal || cur.level >= 15) && shadows.size < GameCatalog.ALL_SHADOWS.size && Random.nextFloat() < (if (session.redPortal) 0.65f else 0.35f)) {
            val nextMeta = GameCatalog.ALL_SHADOWS.firstOrNull { m -> shadows.none { it.id == m.id } }
            if (nextMeta != null) {
                shadows.add(ShadowUnit(nextMeta.id, 1, 0, shadows.count { it.equipped } < 3))
                dropMsg += " · Sombra extraída: ${nextMeta.name}!"
            }
        }

        val mods = StrArmFormulas.computeStatusModifiers(cur)
        val portalXp = (session.rewardXp * (1.0 + mods.intPerXpBonusPct / 100.0)).roundToInt()
        val portalGold = session.rewardGold + mods.intQuestGoldBonus
        val next = cur.copy(
            xp = if (cur.penaltyMode) cur.xp else cur.xp + portalXp,
            gold = cur.gold + portalGold,
            stats = nextStats,
            inventory = inv,
            shadows = addXpToEquippedShadows(shadows, 60),
            promoProgress = cur.promoProgress + 1,
            portalRotation = if (session.redPortal) cur.portalRotation else cur.portalRotation + 1,
            redPortalRotation = if (session.redPortal) cur.redPortalRotation + 1 else cur.redPortalRotation,
            nextPortalUnlockTs = now + 15 * 60 * 1000L,
            activePortal = null,
            dailyBossTracker = if (session.redPortal) {
                tracker.copy(bonusAttacksEarned = (tracker.bonusAttacksEarned + 1).coerceAtMost(2))
            } else tracker,
            strArm = if (cur.penaltyMode) cur.strArm.copy(heldXpBonus = cur.strArm.heldXpBonus + portalXp) else cur.strArm
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(next)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val lvlMsg = if (gained > 0) " · +$gained Nível(is)!" else ""
        val xpTag = if (cur.penaltyMode) "+$portalXp XP (retido)" else "+$portalXp XP"
        showToast("Portal limpo! $xpTag, +$portalGold Ouro$lvlMsg$dropMsg")
    }

    fun conquerCastleFloor() {
        val cur = _state.value
        if (!cur.keyCastle) {
            showToast("Alcance o Nível 21 para obter a Chave do Castelo.")
            return
        }
        val floor = cur.castleFloor
        val mods = StrArmFormulas.computeStatusModifiers(cur)
        val xpGain = ((220 + floor * 12) * (1.0 + mods.intPerXpBonusPct / 100.0)).roundToInt()
        val goldGain = 150 + floor * 8 + mods.intQuestGoldBonus
        val updated = cur.copy(
            castleFloor = (floor + 1).coerceAtMost(100),
            xp = if (cur.penaltyMode) cur.xp else cur.xp + xpGain,
            gold = cur.gold + goldGain,
            keyGate = cur.keyGate || floor >= 1,
            keyCartenon = cur.keyCartenon || floor >= 75,
            shadows = addXpToEquippedShadows(cur.shadows, 80),
            strArm = if (cur.penaltyMode) cur.strArm.copy(heldXpBonus = cur.strArm.heldXpBonus + xpGain) else cur.strArm
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
        val lvlMsg = if (gained > 0) " Subiu +$gained nível(is)!" else ""
        val xpTag = if (cur.penaltyMode) "+$xpGain XP (retido)" else "+$xpGain XP"
        showToast("Andar $floor conquistado! $xpTag, +$goldGain Ouro. Andar ${leveled.castleFloor}.$lvlMsg")
    }

    // --- GUILD, FRIENDS, BOSS RAID & DUELS ---
    fun changeRaidRoom(rawRoom: String) {
        val normalized = WorkoutEngine.normalizeRoomCode(rawRoom)
        _raidRoom.value = normalized
        mutateAndSync { it.copy(activeRaidRoom = normalized) }
        viewModelScope.launch {
            repository.ensureRaidExists(normalized, BrasiliaTime.getWeekKey())
        }
        showToast("Sala de Raid alterada para $normalized.")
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
                mutateAndSync { latest ->
                    val tracker = if (latest.dailyBossTracker.dateBr == today) latest.dailyBossTracker else DailyBossTracker(dateBr = today)
                    latest.copy(dailyBossTracker = tracker.copy(attacksUsed = tracker.attacksUsed + 1))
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
                    val totalXp = (xpReward * (1.0 + mods.intPerXpBonusPct / 100.0)).roundToInt()
                    val totalGold = goldReward + mods.intQuestGoldBonus
                    val updated = cur.copy(
                        xp = if (cur.penaltyMode) cur.xp else cur.xp + totalXp,
                        gold = cur.gold + totalGold,
                        guildHonor = cur.guildHonor + honorReward,
                        strArm = if (cur.penaltyMode) cur.strArm.copy(heldXpBonus = cur.strArm.heldXpBonus + totalXp) else cur.strArm
                    )
                    val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
                    _state.value = leveled
                    persistState(leveled, false)
                    _feedback.tryEmit(if (gained > 0) SystemFeedbackEvent.LevelUp else SystemFeedbackEvent.Check)
                    val lvlMsg = if (gained > 0) " Subiu +$gained nível(is)!" else ""
                    val xpTag = if (cur.penaltyMode) "+$totalXp XP (retido)" else "+$totalXp XP"
                    showToast("Recompensa resgatada: $xpTag, +$totalGold Ouro, +$honorReward Honra!$lvlMsg")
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
                    val duelXp = (challenge.xp.toInt() * (1.0 + mods.intPerXpBonusPct / 100.0)).roundToInt()
                    val duelGold = challenge.gold.toInt() + mods.intQuestGoldBonus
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

    fun updateEquipment(
        config: EquipmentConfig,
        dumbbellKg: Int,
        endurancePref: com.example.data.EndurancePreference = _state.value.strArm.endurancePref,
        locomotionPref: com.example.data.LocomotionPreference = _state.value.strArm.locomotionPref
    ) {
        mutateAndSync {
            it.copy(
                equipment = config,
                hasDumbbells = config.dumbbells,
                dumbbellKg = dumbbellKg.coerceIn(2, 120),
                strArm = it.strArm.copy(
                    endurancePref = endurancePref,
                    locomotionPref = locomotionPref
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
