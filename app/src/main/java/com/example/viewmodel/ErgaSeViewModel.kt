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
import com.example.data.PlayerGameState
import com.example.data.PortalTemplate
import com.example.data.RaidContributionDoc
import com.example.data.RaidDoc
import com.example.data.ShadowUnit
import com.example.data.StatKey
import com.example.data.UiSyncState
import com.example.data.WorkoutEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class ErgaSeViewModel(
    private val repository: ErgaSeRepository,
    val currentUserId: String,
    initialDisplayName: String,
    initialPhotoUrl: String
) : ViewModel() {

    private val _state = MutableStateFlow(
        WorkoutEngine.buildInitialState(currentUserId, initialDisplayName, initialPhotoUrl)
    )
    val state: StateFlow<PlayerGameState> = _state.asStateFlow()

    private val _syncState = MutableStateFlow<UiSyncState>(UiSyncState.Loading)
    val syncState: StateFlow<UiSyncState> = _syncState.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _restSecondsLeft = MutableStateFlow<Int?>(null)
    val restSecondsLeft: StateFlow<Int?> = _restSecondsLeft.asStateFlow()

    private val _restLabel = MutableStateFlow("")
    val restLabel: StateFlow<String> = _restLabel.asStateFlow()

    private val _trialTimerLeft = MutableStateFlow<Int?>(null)
    val trialTimerLeft: StateFlow<Int?> = _trialTimerLeft.asStateFlow()

    private val _raidRoom = MutableStateFlow("AHJIN")
    val raidRoom: StateFlow<String> = _raidRoom.asStateFlow()

    private val _isAttackingBoss = MutableStateFlow(false)
    val isAttackingBoss: StateFlow<Boolean> = _isAttackingBoss.asStateFlow()

    private var hasBootstrappedRemote = false

    val hunters: StateFlow<List<HunterCard>> = repository.observeHunters()
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeRaid: StateFlow<RaidDoc?> = _raidRoom
        .flatMapLatest { room ->
            repository.observeRaid(room, BrasiliaTime.getWeekKey())
        }
        .catch { error ->
            unwrapFirestoreError(error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val raidContributions: StateFlow<List<RaidContributionDoc>> = _raidRoom
        .flatMapLatest { room ->
            repository.observeRaidContributions(room, BrasiliaTime.getWeekKey())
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
                delay(1000L)
                val now = System.currentTimeMillis()
                _nowMs.value = now

                val rest = _restSecondsLeft.value
                if (rest != null) {
                    if (rest <= 1) {
                        _restSecondsLeft.value = null
                        showToast("Tempo de descanso finalizado! Próxima série.")
                    } else {
                        _restSecondsLeft.value = rest - 1
                    }
                }

                val trial = _trialTimerLeft.value
                if (trial != null) {
                    if (trial <= 1) {
                        _trialTimerLeft.value = null
                        showToast("Tempo da Prova do Boss finalizado!")
                    } else {
                        _trialTimerLeft.value = trial - 1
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
                        val merged = remote.copy(photoUrl = initialPhotoUrl.ifBlank { remote.photoUrl })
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
                next = next.copy(penaltyMode = true, streak = 0)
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
        mutateAndSync { cur ->
            val list = cur.dailyChecks.toMutableList()
            if (index in list.indices) {
                list[index] = !list[index]
            }
            cur.copy(dailyChecks = list)
        }
    }

    fun rotateWorkoutCycle() {
        mutateAndSync { it.copy(workoutVersion = it.workoutVersion + 1, dailyChecks = listOf(false, false, false, false)) }
        showToast("Ciclo de treino variado!")
    }

    fun startRestTimer(seconds: Int, label: String) {
        _restLabel.value = label
        _restSecondsLeft.value = seconds.coerceIn(5, 300)
    }

    fun cancelRestTimer() {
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
        val bonusGold = (WorkoutEngine.getEffectiveStats(cur).intStat - 10).coerceAtLeast(0) * 3
        val updated = cur.copy(
            dailyCompleted = true,
            dailyChecks = listOf(true, true, true, true),
            xp = cur.xp + 250,
            gold = cur.gold + 120 + bonusGold,
            streak = cur.streak + 1,
            promoProgress = cur.promoProgress + 1,
            shadows = addXpToEquippedShadows(cur.shadows, 45),
            dailyBossTracker = tracker.copy(bonusAttacksEarned = (tracker.bonusAttacksEarned + 1).coerceAtMost(2))
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        showToast(
            if (gained > 0) "Missão concluída! +$gained Nível(is), +250 XP e +1 ataque bônus no Boss!"
            else "Missão concluída! +250 XP, +${120 + bonusGold} Ouro e +1 ataque bônus no Boss!"
        )
    }

    fun triggerPenaltyMode() {
        mutateAndSync { it.copy(penaltyMode = true, streak = 0) }
        showToast("Zona de Penalidade ativada! Sobreviva para liberar a Loja e o Boss.")
    }

    fun completePenaltyMode() {
        val cur = _state.value
        val updated = cur.copy(
            penaltyMode = false,
            xp = cur.xp + 90,
            gold = cur.gold + 40
        )
        val (leveled, gained) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        showToast(if (gained > 0) "Penalidade superada! Subiu +$gained nível(is)!" else "Penalidade superada! Sistema restaurado.")
    }

    // --- STATUS & EQUIP ---
    fun allocateStat(key: StatKey) {
        val cur = _state.value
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
        showToast("Despertar concluído! Novo Rank e +5 Pontos de Atributo!")
    }

    fun toggleEquipItem(itemId: String) {
        val item = GameCatalog.findItem(itemId) ?: return
        val slot = item.slot ?: return
        mutateAndSync { cur ->
            val currentInSlot = cur.equipped[slot]
            val nextEquipped = if (currentInSlot == itemId) cur.equipped.setSlot(slot, null) else cur.equipped.setSlot(slot, itemId)
            cur.copy(equipped = nextEquipped)
        }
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
            showToast("${item.name} comprado!")
        } else {
            if (cur.inventory.contains(item.id)) {
                showToast("Você já possui ${item.name}.")
                return
            }
            mutateAndSync { it.copy(gold = it.gold - item.price, inventory = it.inventory + item.id) }
            showToast("${item.name} adicionado ao Inventário!")
        }
    }

    fun useConsumable(consumable: ConsumableId) {
        val cur = _state.value
        val qty = cur.consumables[consumable.key] ?: 0
        if (qty <= 0) return
        val base = cur.copy(consumables = cur.consumables + (consumable.key to (qty - 1)))
        val modified = when (consumable) {
            ConsumableId.POTION -> base.copy(penaltyMode = false)
            ConsumableId.PURIFIED_WATER -> base.copy(xp = base.xp + 35, gold = base.gold + 15)
            ConsumableId.MANA_STONE -> base.copy(xp = base.xp + 50, points = base.points + 1)
            ConsumableId.CRYSTAL_SHARD -> base.copy(stats = base.stats.plus(StatKey.FOR, 1).plus(StatKey.AGI, 1))
        }
        val (leveled, _) = WorkoutEngine.applyLevelUp(modified)
        _state.value = leveled
        persistState(leveled, false)
        showToast("Item usado com sucesso!")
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
        val today = BrasiliaTime.getDateString()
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

        val next = cur.copy(
            xp = cur.xp + session.rewardXp,
            gold = cur.gold + session.rewardGold,
            stats = nextStats,
            inventory = inv,
            shadows = addXpToEquippedShadows(shadows, 60),
            promoProgress = cur.promoProgress + 1,
            portalRotation = if (session.redPortal) cur.portalRotation else cur.portalRotation + 1,
            redPortalRotation = if (session.redPortal) cur.redPortalRotation + 1 else cur.redPortalRotation,
            nextPortalUnlockTs = System.currentTimeMillis() + 15 * 60 * 1000L,
            activePortal = null,
            dailyBossTracker = if (session.redPortal) {
                tracker.copy(bonusAttacksEarned = (tracker.bonusAttacksEarned + 1).coerceAtMost(2))
            } else tracker
        )
        val (leveled, _) = WorkoutEngine.applyLevelUp(next)
        _state.value = leveled
        persistState(leveled, false)
        showToast("Portal limpo! +${session.rewardXp} XP, +${session.rewardGold} Ouro$dropMsg")
    }

    fun conquerCastleFloor() {
        val cur = _state.value
        if (!cur.keyCastle) {
            showToast("Alcance o Nível 21 para obter a Chave do Castelo.")
            return
        }
        val floor = cur.castleFloor
        val updated = cur.copy(
            castleFloor = (floor + 1).coerceAtMost(100),
            xp = cur.xp + 220 + floor * 12,
            gold = cur.gold + 150 + floor * 8,
            keyGate = cur.keyGate || floor >= 1,
            keyCartenon = cur.keyCartenon || floor >= 75,
            shadows = addXpToEquippedShadows(cur.shadows, 80)
        )
        val (leveled, _) = WorkoutEngine.applyLevelUp(updated)
        _state.value = leveled
        persistState(leveled, false)
        showToast("Andar $floor conquistado! Avançou para o Andar ${leveled.castleFloor}.")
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
        _trialTimerLeft.value = seconds.coerceIn(10, 180)
    }

    fun completeBossTrial(optionTitle: String) {
        val today = BrasiliaTime.getDateString()
        val cur = _state.value
        val used = if (cur.dailyBossTracker.dateBr == today) cur.dailyBossTracker.attacksUsed else 0
        val nextUnlocked = max(
            if (cur.bossTrial.dateBr == today) cur.bossTrial.unlockedAttacksToday else 0,
            used + 1
        )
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
                val tracker = if (cur.dailyBossTracker.dateBr == today) cur.dailyBossTracker else DailyBossTracker(dateBr = today)
                mutateAndSync {
                    it.copy(dailyBossTracker = tracker.copy(attacksUsed = tracker.attacksUsed + 1))
                }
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
                    val updated = _state.value.copy(
                        xp = _state.value.xp + xpReward,
                        gold = _state.value.gold + goldReward,
                        guildHonor = _state.value.guildHonor + honorReward
                    )
                    val (leveled, _) = WorkoutEngine.applyLevelUp(updated)
                    _state.value = leveled
                    persistState(leveled, false)
                    showToast("Recompensa resgatada: +$xpReward XP, +$goldReward Ouro, +$honorReward Honra!")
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
        viewModelScope.launch {
            repository.completeChallenge(challenge)
                .onSuccess {
                    val updated = _state.value.copy(
                        xp = _state.value.xp + challenge.xp.toInt(),
                        gold = _state.value.gold + challenge.gold.toInt(),
                        guildHonor = _state.value.guildHonor + challenge.honor.toInt()
                    )
                    val (leveled, _) = WorkoutEngine.applyLevelUp(updated)
                    _state.value = leveled
                    persistState(leveled, false)
                    showToast("Duelo concluído! +${challenge.xp} XP, +${challenge.gold} Ouro!")
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Erro ao concluir duelo.")
                }
        }
    }

    // --- ACCOUNT & SETTINGS ---
    fun saveHunterName(newName: String) {
        val clean = newName.trim().take(40)
        if (clean.isEmpty()) return
        mutateAndSync { it.copy(name = clean) }
        showToast("Nome atualizado para $clean.")
    }

    fun selectAvatarPreset(presetId: String) {
        mutateAndSync { it.copy(avatarPreset = presetId) }
    }

    fun updateEquipment(config: EquipmentConfig, dumbbellKg: Int) {
        mutateAndSync {
            it.copy(
                equipment = config,
                hasDumbbells = config.dumbbells,
                dumbbellKg = dumbbellKg.coerceIn(2, 120)
            )
        }
        showToast("Equipamentos atualizados!")
    }

    fun toggleMuted() {
        mutateAndSync { it.copy(muted = !it.muted) }
    }

    fun resetProgress() {
        val cur = _state.value
        val fresh = WorkoutEngine.buildInitialState(currentUserId, cur.name, cur.photoUrl)
        _state.value = fresh
        persistState(fresh, false)
        showToast("Progresso reiniciado para Nível 1.")
    }
}
