package com.example.data

import java.security.MessageDigest
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

object WorkoutEngine {
    const val BASE_DAILY_BOSS_ATTACKS = 2
    const val MAX_DAILY_BOSS_ATTACKS = 4

    fun getRank(level: Int): RankDef =
        GameCatalog.RANKS.firstOrNull { level in it.minLvl..it.maxLvl } ?: GameCatalog.RANKS.last()

    fun getXpNeeded(level: Int): Int =
        (100.0 + max(1, level).toDouble().pow(1.65) * 28.0).roundToInt()

    fun getFriendCodeForUid(uid: String): String {
        if (uid.isBlank()) return "ERG00000"
        val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02X".format(it) }
        return "ERG${hex.take(6)}"
    }

    fun normalizeRoomCode(raw: String?): String {
        val cleaned = (raw ?: "AHJIN").uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9_-]"), "")
        return if (cleaned.length >= 2) cleaned.take(20) else "AHJIN"
    }

    fun getRaidId(roomCode: String, weekKey: String): String {
        val cleanRoom = normalizeRoomCode(roomCode)
        val cleanWeek = weekKey.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return "${cleanRoom}_${cleanWeek}"
    }

    fun getEffectiveStats(state: PlayerGameState): HunterStats {
        var total = state.stats
        EquipSlot.entries.forEach { slot ->
            val item = GameCatalog.findItem(state.equipped[slot])
            item?.bonus?.forEach { (k, v) ->
                total = total.plus(k, v)
            }
        }
        state.shadows.filter { it.equipped }.forEach { sh ->
            val meta = GameCatalog.findShadowMeta(sh.id)
            if (meta != null) {
                total = total.plus(meta.bonusStat, meta.baseBonus + (sh.lvl * 1.5).toInt())
            }
        }
        return total
    }

    fun getCombatPower(state: PlayerGameState): Int {
        val eff = getEffectiveStats(state)
        val statGain = max(0, eff.forStat - 10) +
            max(0, eff.agi - 10) +
            max(0, eff.vit - 10) +
            max(0, eff.sen - 10) +
            max(0, eff.intStat - 10)
        return statGain + max(0, state.level - 1) * 5
    }

    fun getDominantStat(stats: HunterStats): StatKey? {
        val entries = StatKey.entries.map { it to max(0, stats[it]) }
        val maxVal = entries.maxOfOrNull { it.second } ?: 0
        if (maxVal <= 0) return null
        val leaders = entries.filter { it.second == maxVal }
        return if (leaders.size == 1) leaders.first().first else null
    }

    fun getDominantFocusLabel(stats: HunterStats): String = when (getDominantStat(stats)) {
        StatKey.FOR -> "Dominante FOR · Força Bruta & Alavancas"
        StatKey.AGI -> "Dominante AGI · Explosão, Velocidade & Corrida"
        StatKey.VIT -> "Dominante VIT · Volume, Resistência & Core"
        StatKey.SEN -> "Dominante SEN · Controle Unilateral & Pegada"
        StatKey.INT -> "Dominante INT · Cadência Tática & Tempo Sob Tensão"
        null -> "Modo Equilibrado · Condicionamento Completo"
    }

    fun getActiveEquipmentSummary(state: PlayerGameState): String {
        val eq = state.equipment
        val labels = mutableListOf<String>()
        if (eq.dumbbells && state.hasDumbbells) labels.add("Halteres ${state.dumbbellKg}kg")
        if (eq.pullupBar) labels.add("Barra Fixa")
        if (eq.dipBars) labels.add("Paralelas")
        if (eq.bands) labels.add("Elásticos")
        if (eq.grip) labels.add("Pegada")
        if (eq.running) labels.add("Corrida")
        if (eq.bodyweight || labels.isEmpty()) labels.add(0, "Peso Corporal")
        return labels.joinToString(" · ")
    }

    fun getExerciseRestSeconds(state: PlayerGameState, category: String): Int {
        val eff = getEffectiveStats(state)
        val base = when (category) {
            "cardio" -> 35
            "heavy" -> 95
            else -> 60
        }
        val bonus = ((eff.agi - 10) * 0.85 + (eff.sen - 10) * 0.25).roundToInt()
        val load = if (category == "heavy") ((eff.forStat - 10) * 0.35).roundToInt() else ((eff.vit - 10) * 0.2).roundToInt()
        return (base + load - bonus).coerceIn(20, 180)
    }

    private data class TierProfile(
        val index: Int,
        val label: String,
        val sets: Int,
        val condSets: Int,
        val repScale: Double,
        val plankSec: Int,
        val runKm: Double,
        val dumbbellRatio: Double
    )

    private fun getTierProfile(level: Int, eff: HunterStats): TierProfile {
        val safeLvl = max(1, level)
        val vitBonus = max(0, eff.vit - 10) / 14
        val senBonus = max(0, eff.sen - 10)
        val agiBonus = max(0, eff.agi - 10)
        return when {
            safeLvl <= 5 -> TierProfile(
                0, "Iniciante Leve (Rank E)", 2, 2,
                0.55 + (safeLvl - 1) * 0.06,
                min(25, 15 + (safeLvl - 1) * 2 + senBonus / 2),
                ((0.8 + (safeLvl - 1) * 0.15) * 10).roundToInt() / 10.0,
                0.14 + (safeLvl - 1) * 0.02
            )
            safeLvl <= 15 -> TierProfile(
                1, "Iniciante Progressivo (Rank E)", if (safeLvl >= 10) 3 else 2, 2,
                0.8 + (safeLvl - 6) * 0.03,
                min(40, 24 + ((safeLvl - 6) * 1.5).toInt() + senBonus / 2),
                ((1.5 + (safeLvl - 6) * 0.12) * 10).roundToInt() / 10.0,
                0.24 + (safeLvl - 6) * 0.018
            )
            safeLvl <= 32 -> TierProfile(
                2, "Base Sólida (Rank D)", min(4, 3 + if (vitBonus >= 2) 1 else 0), 3,
                1.05 + (safeLvl - 16) * 0.018,
                min(60, 40 + (safeLvl - 16) + (senBonus * 0.6).toInt()),
                ((2.6 + (safeLvl - 16) * 0.08 + agiBonus * 0.03) * 10).roundToInt() / 10.0,
                0.42 + (safeLvl - 16) * 0.012
            )
            safeLvl <= 50 -> TierProfile(
                3, "Intermediário (Rank C)", if (safeLvl >= 40) 4 else 3, 3,
                1.32 + (safeLvl - 33) * 0.015,
                min(78, 55 + (safeLvl - 33) + (senBonus * 0.6).toInt()),
                ((4.0 + (safeLvl - 33) * 0.08 + agiBonus * 0.03) * 10).roundToInt() / 10.0,
                0.62 + (safeLvl - 33) * 0.008
            )
            safeLvl <= 68 -> TierProfile(
                4, "Avançado (Rank B)", 4, 4,
                1.55 + (safeLvl - 51) * 0.012,
                min(95, 72 + ((safeLvl - 51) * 0.9).toInt() + (senBonus * 0.6).toInt()),
                ((5.5 + (safeLvl - 51) * 0.1 + agiBonus * 0.04) * 10).roundToInt() / 10.0,
                0.78 + (safeLvl - 51) * 0.006
            )
            safeLvl <= 84 -> TierProfile(
                5, "Elite (Rank A)", 5, 4,
                1.78 + (safeLvl - 69) * 0.014,
                min(115, 90 + (safeLvl - 69) + (senBonus * 0.5).toInt()),
                ((7.5 + (safeLvl - 69) * 0.12 + agiBonus * 0.05) * 10).roundToInt() / 10.0,
                0.90 + (safeLvl - 69) * 0.006
            )
            else -> TierProfile(
                6, "Monarca (Rank S)", 5, 5,
                2.05, 130, 10.0, 1.0
            )
        }
    }

    fun generateDailyWorkout(state: PlayerGameState, dateStr: String): DailyWorkoutPlan {
        val eff = getEffectiveStats(state)
        val tier = getTierProfile(state.level, eff)
        val seed = BrasiliaTime.getDaySeed(dateStr) + state.workoutVersion
        val cycleIdx = seed % 3
        val eq = state.equipment
        val useDb = eq.dumbbells && state.hasDumbbells
        val dbKg = max(2, (state.dumbbellKg * tier.dumbbellRatio).roundToInt())

        fun reps(base: Int, minR: Int = 5, maxR: Int = 35): Int =
            (base * tier.repScale).roundToInt().coerceIn(minR, maxR)

        val cycleLabel = when (cycleIdx) {
            0 -> "Ciclo A · Empurrar & Core"
            1 -> "Ciclo B · Puxar & Pernas"
            else -> "Ciclo C · Full Body & Explosão"
        }

        val exercises = when (cycleIdx) {
            0 -> listOf(
                WorkoutExercise(
                    "ex_push",
                    when {
                        useDb -> "Supino / Flexão com Halteres (${dbKg}kg)"
                        eq.dipBars -> "Mergulho nas Paralelas"
                        tier.index == 0 -> "Flexão Inclinada Controlada"
                        tier.index <= 2 -> "Flexão de Braço Estrita"
                        else -> "Flexão Declinada / Diamante"
                    },
                    "${tier.sets} séries × ${reps(10, 6, 28)} reps",
                    "Peito, Ombros & Tríceps",
                    if (useDb) "Halteres ${dbKg}kg" else if (eq.dipBars) "Paralelas" else "Peso Corporal",
                    getExerciseRestSeconds(state, "heavy")
                ),
                WorkoutExercise(
                    "ex_shoulder",
                    if (useDb) "Desenvolvimento Militar c/ Halteres (${dbKg}kg)" else "Flexão Pike (Ombros)",
                    "${tier.sets} séries × ${reps(10, 6, 24)} reps",
                    "Ombros & Estabilidade Escapular",
                    if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                    getExerciseRestSeconds(state, "standard")
                ),
                WorkoutExercise(
                    "ex_squat_a",
                    if (useDb) "Agachamento Goblet (${dbKg}kg)" else "Agachamento Livre Profundo",
                    "${tier.sets} séries × ${reps(14, 8, 32)} reps",
                    "Quadríceps & Glúteos",
                    if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                    getExerciseRestSeconds(state, "standard")
                ),
                WorkoutExercise(
                    "ex_core_a",
                    "Prancha Isométrica RKC",
                    "${tier.condSets} séries × ${tier.plankSec}s",
                    "Core & Postura",
                    "Peso Corporal",
                    getExerciseRestSeconds(state, "cardio")
                )
            )
            1 -> listOf(
                WorkoutExercise(
                    "ex_pull",
                    when {
                        eq.pullupBar -> "Barra Fixa Pronada (ou Negativa)"
                        useDb -> "Remada Curvada c/ Halteres (${dbKg}kg)"
                        eq.bands -> "Remada com Elástico Controlada"
                        else -> "Remada Invertida / Superman"
                    },
                    "${tier.sets} séries × ${reps(9, 5, 22)} reps",
                    "Dorsais & Bíceps",
                    when {
                        eq.pullupBar -> "Barra Fixa"
                        useDb -> "Halteres ${dbKg}kg"
                        eq.bands -> "Elásticos"
                        else -> "Peso Corporal"
                    },
                    getExerciseRestSeconds(state, "heavy")
                ),
                WorkoutExercise(
                    "ex_hinge",
                    if (useDb) "Stiff / RDL c/ Halteres (${dbKg}kg)" else "Ponte Glútea Unilateral",
                    "${tier.sets} séries × ${reps(12, 8, 24)} reps",
                    "Posterior de Coxa & Glúteos",
                    if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                    getExerciseRestSeconds(state, "standard")
                ),
                WorkoutExercise(
                    "ex_lunge",
                    "Afundo Alternado Controlado",
                    "${tier.sets} séries × ${reps(10, 6, 22)} cada perna",
                    "Equilíbrio & Potência Unilateral",
                    if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                    getExerciseRestSeconds(state, "standard")
                ),
                WorkoutExercise(
                    "ex_cond_b",
                    if (eq.running) "Trote / Corrida Contínua" else "Polichinelos + Escalada",
                    if (eq.running) "${tier.runKm} km ritmo firme" else "${tier.condSets} rounds × 40s ativos",
                    "Condicionamento Cardiorrespiratório",
                    if (eq.running) "Corrida" else "Peso Corporal",
                    getExerciseRestSeconds(state, "cardio")
                )
            )
            else -> listOf(
                WorkoutExercise(
                    "ex_burpee",
                    if (tier.index == 0) "Sprawl (Burpee sem Flexão)" else "Burpee Padrão Controlado",
                    "${tier.condSets} séries × ${reps(8, 5, 20)} reps",
                    "Explosão & Fôlego Total",
                    "Peso Corporal",
                    getExerciseRestSeconds(state, "cardio")
                ),
                WorkoutExercise(
                    "ex_push_c",
                    if (useDb) "Flexão + Remada Renegade (${dbKg}kg)" else "Flexão c/ Toque no Ombro",
                    "${tier.sets} séries × ${reps(10, 6, 22)} reps",
                    "Upper Body & Anti-Rotação",
                    if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                    getExerciseRestSeconds(state, "heavy")
                ),
                WorkoutExercise(
                    "ex_squat_c",
                    if (tier.index <= 1) "Agachamento Sumô com Pausa" else "Agachamento Búlgaro",
                    "${tier.sets} séries × ${reps(11, 6, 24)} reps",
                    "Pernas & Mobilidade de Quadril",
                    "Peso Corporal",
                    getExerciseRestSeconds(state, "standard")
                ),
                WorkoutExercise(
                    "ex_core_c",
                    "Abdominal Remador / Hollow Hold",
                    "${tier.condSets} séries × ${reps(14, 10, 30)} reps",
                    "Core Anterior & Controle",
                    "Peso Corporal",
                    getExerciseRestSeconds(state, "cardio")
                )
            )
        }

        return DailyWorkoutPlan(
            cycleLabel = cycleLabel,
            tierLabel = tier.label,
            focusLabel = getDominantFocusLabel(eff),
            exercises = exercises
        )
    }

    fun calculateHunterBossDamage(state: PlayerGameState): Int {
        val eff = getEffectiveStats(state)
        val power = getCombatPower(state)
        return max(120, (140 + power * 2.4 + eff.forStat * 4 + eff.agi * 2.5 + state.level * 14).roundToInt())
    }

    fun getDailyBossAttackLimit(state: PlayerGameState, dateStr: String): Pair<Int, Int> {
        val tracker = if (state.dailyBossTracker.dateBr == dateStr) {
            state.dailyBossTracker
        } else {
            DailyBossTracker(dateBr = dateStr)
        }
        val limit = min(MAX_DAILY_BOSS_ATTACKS, BASE_DAILY_BOSS_ATTACKS + tracker.bonusAttacksEarned)
        return tracker.attacksUsed to limit
    }

    fun isBossTrialUnlocked(state: PlayerGameState, dateStr: String): Boolean {
        val used = if (state.dailyBossTracker.dateBr == dateStr) state.dailyBossTracker.attacksUsed else 0
        val unlocked = if (state.bossTrial.dateBr == dateStr) state.bossTrial.unlockedAttacksToday else 0
        return unlocked > used
    }

    fun buildBossTrialOptions(state: PlayerGameState, bossIndex: Int, dateStr: String): List<BossTrialOption> {
        val eff = getEffectiveStats(state)
        val tier = getTierProfile(state.level, eff)
        val (used, _) = getDailyBossAttackLimit(state, dateStr)
        val slot = used + 1
        val seed = BrasiliaTime.getDaySeed(dateStr) + slot * 7 + bossIndex * 3
        val useDb = state.equipment.dumbbells && state.hasDumbbells
        val dbKg = max(4, (state.dumbbellKg * (tier.dumbbellRatio + 0.12)).roundToInt())
        val sets = min(5, tier.sets + 1)
        val holdSec = min(120, (tier.plankSec * 1.25).roundToInt())

        fun reps(base: Int): Int = (base * tier.repScale * 1.15).roundToInt().coerceIn(6, 30)

        val upperTitle = when {
            useDb -> "Flexão / Supino c/ Pausa 3s (${dbKg}kg)"
            state.equipment.pullupBar && seed % 2 == 0 -> "Barra Fixa Lenta (Descida 4s)"
            tier.index == 0 -> "Flexão Controlada c/ Pausa no Fundo"
            tier.index <= 2 -> "Flexão Diamante / Arqueiro"
            else -> "Flexão Explosiva + Pausa Isométrica"
        }
        val legsTitle = when {
            useDb -> "Agachamento Búlgaro c/ Halteres (${dbKg}kg)"
            tier.index == 0 -> "Cadeira Isométrica na Parede (Wall Sit)"
            tier.index <= 2 -> "Agachamento Búlgaro sem Pausa"
            else -> "Pistol Squat Alternado Profundo"
        }
        val condTitle = when {
            state.equipment.running && seed % 2 == 0 -> "Tiros HIIT: 30s Forte / 25s Recuperação"
            tier.index == 0 -> "Burpee Sem Flexão em Ritmo Firme"
            tier.index <= 2 -> "Burpee + Prancha Comando Contínua"
            else -> "Hollow Body Rock + V-Up Explosivo"
        }

        return listOf(
            BossTrialOption(
                id = "trial_upper_$slot",
                categoryLabel = "Força Bruta / Superiores",
                title = upperTitle,
                prescription = "$sets séries × ${reps(10)} reps",
                rigorRule = "Descida em 3 segundos com amplitude total; descanso máx. 45s.",
                equipmentTag = if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                timerSeconds = 45
            ),
            BossTrialOption(
                id = "trial_legs_$slot",
                categoryLabel = "Pernas & Potência",
                title = legsTitle,
                prescription = if (legsTitle.contains("Wall Sit")) "$sets séries × ${holdSec}s em 90°" else "$sets séries × ${reps(11)} reps",
                rigorRule = "Pausa de 2s no ponto de maior tensão sem travar o joelho no topo.",
                equipmentTag = if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                timerSeconds = holdSec
            ),
            BossTrialOption(
                id = "trial_cond_$slot",
                categoryLabel = "Core & Fôlego de Raid",
                title = condTitle,
                prescription = if (condTitle.contains("HIIT")) "${4 + tier.index * 2} tiros de 30s" else "$sets rounds × ${holdSec}s de tensão",
                rigorRule = "Core contraído do início ao fim; só confirme se completar sem quebrar a postura.",
                equipmentTag = if (state.equipment.running) "Corrida / Espaço" else "Peso Corporal",
                timerSeconds = if (condTitle.contains("HIIT")) 30 else holdSec
            )
        )
    }

    fun applyLevelUp(state: PlayerGameState): Pair<PlayerGameState, Int> {
        var cur = state
        var gainedLevels = 0
        while (true) {
            val rank = getRank(cur.level)
            val needed = getXpNeeded(cur.level)
            val rankLocked = cur.level >= rank.maxLvl && cur.promoProgress < rank.promoGoal && rank.id != "S"
            if (cur.xp < needed || rankLocked || cur.level >= 120) break
            cur = cur.copy(
                xp = cur.xp - needed,
                level = cur.level + 1,
                points = cur.points + 3,
                keyCastle = cur.keyCastle || (cur.level + 1 >= 21)
            )
            gainedLevels++
        }
        return cur to gainedLevels
    }

    fun buildInitialState(uid: String, displayName: String, photoUrl: String): PlayerGameState {
        val today = BrasiliaTime.getDateString()
        val safeName = displayName.trim().ifBlank { "Caçador" }.take(40)
        return PlayerGameState(
            uid = uid,
            name = safeName,
            photoUrl = photoUrl,
            avatarPreset = "hunter",
            level = 1,
            xp = 0,
            gold = 100,
            guildHonor = 0,
            points = 3,
            stats = HunterStats(),
            hasDumbbells = false,
            dumbbellKg = 10,
            equipment = EquipmentConfig(bodyweight = true),
            streak = 1,
            lastDailyDateBr = today,
            workoutVersion = 1,
            dailyCompleted = false,
            dailyChecks = listOf(false, false, false, false),
            penaltyMode = false,
            portalRotation = 0,
            redPortalRotation = 0,
            nextPortalUnlockTs = 0L,
            promoProgress = 0,
            hunterClass = "Nenhuma",
            castleFloor = 1,
            activeRaidRoom = "AHJIN",
            dailyBossTracker = DailyBossTracker(dateBr = today),
            bossTrial = BossTrialProgress(dateBr = today)
        )
    }

    fun createRaidTemplateForWeek(roomCode: String, weekKey: String, bossIndex: Int, creatorUid: String): Map<String, Any> {
        val safeIdx = max(0, bossIndex)
        val tpl = GameCatalog.WEEKLY_BOSS_TEMPLATES[safeIdx % GameCatalog.WEEKLY_BOSS_TEMPLATES.size]
        val hpScale = 1.0 + safeIdx * 0.35
        val rewardScale = 1.0 + safeIdx * 0.25
        val maxHp = (tpl.baseHp * hpScale).roundToInt().toLong()
        val rankTier = when (safeIdx) {
            0 -> "RANK C"
            1 -> "RANK B"
            2 -> "RANK A"
            else -> "RANK S"
        }
        return mapOf(
            "weekKey" to weekKey,
            "roomCode" to normalizeRoomCode(roomCode),
            "bossIndex" to safeIdx.toLong(),
            "templateId" to tpl.id,
            "name" to tpl.name,
            "title" to tpl.title,
            "rankLabel" to "$rankTier · CICLO #${safeIdx + 1}",
            "maxHp" to maxHp,
            "hp" to maxHp,
            "defeated" to false,
            "awaitingAllyFinisher" to false,
            "contributorCount" to 0L,
            "totalDamage" to 0L,
            "createdBy" to creatorUid,
            "rewardPool" to mapOf(
                "xp" to (tpl.baseXp * rewardScale).roundToInt().toLong(),
                "gold" to (tpl.baseGold * rewardScale).roundToInt().toLong(),
                "honor" to (tpl.baseHonor * (1.0 + safeIdx * 0.2)).roundToInt().toLong()
            )
        )
    }
}
