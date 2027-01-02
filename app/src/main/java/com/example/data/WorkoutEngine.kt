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

    fun migrateState(save: PlayerGameState): PlayerGameState =
        StrArmFormulas.migrateState(save)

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
                total = total.plus(meta.bonusStat, ClassRuneSystem.getShadowBonusValue(meta, sh.lvl))
                val allBoost = sh.lvl / 8
                if (allBoost > 0) {
                    StatKey.entries.forEach { k ->
                        total = total.plus(k, allBoost)
                    }
                }
            }
        }
        // Apply flat stat bonuses from equipped Normal Class, Hidden Class, and up to 2 Runes
        val buildFlat = ClassRuneSystem.computeActiveBuildBonuses(state).flatStats
        buildFlat.forEach { (k, v) ->
            total = total.plus(k, v)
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
        val manaBonus = if (ClassRuneSystem.isManaUnlocked(state)) state.strArm.manaStat * 2 + (if (ClassRuneSystem.hasMonarch(state)) 20 else 0) else 0
        return statGain + manaBonus + max(0, state.level - 1) * 5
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
        if (eq.dumbbells) labels.add("Halteres ${state.dumbbellKg}kg")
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
            safeLvl <= 10 -> TierProfile(
                0, "Rank E · Base Limpa", 3, 2,
                0.70 + (safeLvl - 1) * 0.025,
                min(35, 20 + (safeLvl - 1) + senBonus / 2),
                ((1.0 + (safeLvl - 1) * 0.12) * 10).roundToInt() / 10.0,
                0.25 + (safeLvl - 1) * 0.02
            )
            safeLvl <= 20 -> TierProfile(
                1, "Rank D · Top Set Simples", 3, 3,
                0.90 + (safeLvl - 11) * 0.02,
                min(45, 30 + (safeLvl - 11) + senBonus / 2),
                ((2.0 + (safeLvl - 11) * 0.10) * 10).roundToInt() / 10.0,
                0.42 + (safeLvl - 11) * 0.015
            )
            safeLvl <= 30 -> TierProfile(
                2, "Rank C · Rest-Pause & Transporte", min(4, 3 + if (vitBonus >= 2) 1 else 0), 3,
                1.08 + (safeLvl - 21) * 0.018,
                min(60, 42 + (safeLvl - 21) + (senBonus * 0.5).toInt()),
                ((3.0 + (safeLvl - 21) * 0.08 + agiBonus * 0.03) * 10).roundToInt() / 10.0,
                0.58 + (safeLvl - 21) * 0.012
            )
            safeLvl <= 40 -> TierProfile(
                3, "Rank B · Clusters Curtos", 4, 3,
                1.25 + (safeLvl - 31) * 0.016,
                min(75, 55 + (safeLvl - 31) + (senBonus * 0.5).toInt()),
                ((4.2 + (safeLvl - 31) * 0.08 + agiBonus * 0.03) * 10).roundToInt() / 10.0,
                0.70 + (safeLvl - 31) * 0.01
            )
            safeLvl <= 50 -> TierProfile(
                4, "Rank A · Back-off & Clusters", 4, 4,
                1.42 + (safeLvl - 41) * 0.015,
                min(90, 70 + (safeLvl - 41) + (senBonus * 0.5).toInt()),
                ((5.5 + (safeLvl - 41) * 0.1 + agiBonus * 0.04) * 10).roundToInt() / 10.0,
                0.82 + (safeLvl - 41) * 0.008
            )
            else -> TierProfile(
                5, "Rank S · STR–ARM Elite", 5, 4,
                1.58, 90, 8.0, 1.0
            )
        }
    }

    fun generateDailyWorkout(state: PlayerGameState, dateStr: String): DailyWorkoutPlan {
        val migrated = migrateState(state)
        val eff = getEffectiveStats(migrated)
        val sa = migrated.strArm
        val rankIdx = StrArmFormulas.rankIdxFromLevel(migrated.level)
        val lvlInRank = StrArmFormulas.levelInRank(migrated.level)
        val proto = StrArmFormulas.getRankProtocol(rankIdx)
        val mods = StrArmFormulas.computeStatusModifiers(migrated)
        val seed = BrasiliaTime.getDaySeed(dateStr) + migrated.workoutVersion
        val cycleIdx = seed % 3
        val eq = migrated.equipment
        val isBwOnly = !eq.dumbbells && !eq.pullupBar && !eq.dipBars
        val recoveryActive = sa.nextSessionRecovery && System.currentTimeMillis() < sa.recoveryUntilMs
        val effectiveWeek = if (recoveryActive) 4 else sa.mesoWeek

        val mainAnchorKey = when (cycleIdx) {
            0 -> "push"
            1 -> "pull"
            else -> "squat"
        }
        val mainAnchor = sa.anchorLoads[mainAnchorKey] ?: 40.0
        val hingeAnchor = sa.anchorLoads["hinge"] ?: 70.0
        val accAnchor = sa.anchorLoads["accessory"] ?: 12.0

        val mainRx = StrArmFormulas.calculatePrescription(
            anchorLoad = mainAnchor,
            bodyWeightKg = sa.bodyWeightKg,
            rankIdx = rankIdx,
            levelInRank = lvlInRank,
            week = effectiveWeek,
            rpeTargetOverride = sa.rpeTarget,
            isBodyweightOnly = isBwOnly,
            isCompound = true,
            enduranceBonusMeters = sa.enduranceBonusMeters,
            enduranceBonusSec = sa.enduranceBonusSec,
            statusMods = mods
        )
        val secRx = StrArmFormulas.calculatePrescription(
            anchorLoad = if (cycleIdx == 1) hingeAnchor else accAnchor,
            bodyWeightKg = sa.bodyWeightKg,
            rankIdx = rankIdx,
            levelInRank = lvlInRank,
            week = effectiveWeek,
            rpeTargetOverride = sa.rpeTarget,
            isBodyweightOnly = isBwOnly,
            useSmallPlate = !isBwOnly,
            isCompound = cycleIdx == 1,
            enduranceBonusMeters = sa.enduranceBonusMeters,
            enduranceBonusSec = sa.enduranceBonusSec,
            statusMods = mods
        )

        val strProtocolNote = when {
            recoveryActive -> "Recuperação pós-penalidade (RIR ≥ 4)"
            proto.allowsWaveLoading -> "Wave Loading / Clusters"
            proto.allowsTopSetBackOff -> "Top Set + Back-off / Cluster 4–5×[5×1]"
            proto.allowsShortClusters -> "Cluster 3–4×[3×1 @ 15s]"
            proto.allowsTopSet -> "Séries retas + Top Set RPE 7–8"
            else -> "Séries retas (limpo)"
        }
        val hypProtocolNote = when {
            recoveryActive -> "Mobilidade e tensão leve (sem falha)"
            proto.allowsRestPause -> "Rest-Pause (1×) no último set"
            else -> "Séries retas (foco hipertrofia)"
        }
        val carryProtocolNote = when {
            recoveryActive -> "Prancha leve RIR ≥ 3"
            proto.allowsSuitcaseCarry -> "Transporte Unilateral / Tronco travado"
            proto.allowsShortCarries -> "Transporte de Carga curto / Isometria"
            else -> "Isometria limpa (sem carga extra)"
        }

        val cycleLabel = when (cycleIdx) {
            0 -> "Ciclo A · Empurrar & Core (STR–ARM)"
            1 -> "Ciclo B · Puxar, Pernas & Transporte"
            else -> "Ciclo C · Compostos & Estabilidade"
        }
        val canUseUnilateralS = proto.allowsUnilateralStable && mods.agiStabilityScore >= 60

        val hypLoadStr = if (isBwOnly) "Peso Corporal" else StrArmFormulas.formatKg(mainRx.hypLoadKg)
        val strLoadStr = if (isBwOnly) "Peso Corporal" else StrArmFormulas.formatKg(mainRx.strLoadKg)
        val accLoadStr = if (isBwOnly) "Peso Corporal" else StrArmFormulas.formatKg(secRx.hypLoadKg)
        val endLoadStr = if (isBwOnly) "Peso Corporal" else StrArmFormulas.formatKg(mainRx.endLoadKg)
        val rirTxt = "RIR ${if (mainRx.rirTarget % 1.0 == 0.0) mainRx.rirTarget.toInt() else mainRx.rirTarget}"
        val endRestSec = getExerciseRestSeconds(migrated, "cardio")
        val enabledEx = ExerciseToggle.sanitize(sa.enabledExercises)
        val endExercise = { id: String, cycleVariant: Int ->
            buildPreferredEnduranceExercise(
                id = id,
                cycleVariant = cycleVariant,
                pref = sa.endurancePref,
                enabledEx = enabledEx,
                hasDumbbells = eq.dumbbells,
                allowsShortCarries = proto.allowsShortCarries,
                allowsSuitcaseCarry = proto.allowsSuitcaseCarry,
                mainRx = mainRx,
                endLoadStr = endLoadStr,
                isBwOnly = isBwOnly,
                carryProtocolNote = carryProtocolNote,
                restSec = endRestSec
            )
        }

        val exercises = when (cycleIdx) {
            0 -> listOf(
                WorkoutExercise(
                    "ex_push",
                    when {
                        canUseUnilateralS && eq.dumbbells -> "Supino / One-Arm Push Apoiado (tronco travado)"
                        eq.dumbbells -> "Supino / Flexão Lastrada (Halteres)"
                        eq.dipBars -> "Mergulho nas Paralelas (Streetlifting)"
                        else -> "Flexão Estrita Controlada"
                    },
                    "${mainRx.strSets}×${mainRx.strRepsLabel} @ $strLoadStr · $strProtocolNote",
                    "FORÇA · Powerlifting / Streetlifting ($rirTxt)",
                    strLoadStr,
                    mainRx.strRestSec
                ),
                WorkoutExercise(
                    "ex_shoulder",
                    if (eq.dumbbells) "Desenvolvimento Militar / Pike Controlado" else "Flexão Pike Estrita (Ombros)",
                    "${mainRx.hypSets}×${mainRx.hypRepsLabel} @ $hypLoadStr · $rirTxt",
                    "HIPERTROFIA (Prioridade) · Tensão mecânica e amplitude",
                    hypLoadStr,
                    mainRx.hypRestSec
                ),
                WorkoutExercise(
                    "ex_squat_a",
                    if (eq.dumbbells) "Agachamento Goblet / Acessório Empurrar" else "Agachamento Profundo Controlado",
                    "${secRx.hypSets}×${secRx.hypRepsLabel} @ $accLoadStr · $hypProtocolNote",
                    "HIPERTROFIA · Volume S${effectiveWeek} (Base salva preservada)",
                    accLoadStr,
                    secRx.hypRestSec
                ),
                endExercise("ex_core_a", 0)
            )
            1 -> listOf(
                WorkoutExercise(
                    "ex_pull",
                    when {
                        canUseUnilateralS && eq.dumbbells && "row" in enabledEx -> "Remada Unilateral One-Arm (tronco travado)"
                        eq.pullupBar && "pullup" in enabledEx -> "Barra Fixa Pronada (Streetlifting)"
                        eq.dumbbells && "row" in enabledEx -> "Remada Curvada Pesada (Halteres)"
                        eq.bands && "row" in enabledEx -> "Remada com Elástico Pesado"
                        else -> "Remada Invertida / Ponte Dorsal"
                    },
                    "${mainRx.strSets}×${mainRx.strRepsLabel} @ $strLoadStr · $strProtocolNote",
                    "FORÇA · Puxada Estrita ($rirTxt)",
                    strLoadStr,
                    mainRx.strRestSec
                ),
                WorkoutExercise(
                    "ex_hinge",
                    if (eq.dumbbells) "Stiff / RDL Pesado (Base Posterior)" else "Ponte Glútea Unilateral Controlada",
                    "${secRx.hypSets}×${secRx.hypRepsLabel} @ $accLoadStr · $rirTxt",
                    "HIPERTROFIA (Prioridade) · Posterior & Glúteos",
                    accLoadStr,
                    secRx.hypRestSec
                ),
                WorkoutExercise(
                    "ex_lunge",
                    if (eq.dumbbells) "Afundo / Búlgaro Controlado" else "Afundo Alternado Limpo",
                    "${mainRx.hypSets}×${mainRx.hypRepsLabel} cada lado @ $hypLoadStr · $hypProtocolNote",
                    "HIPERTROFIA · Unilateral Estável",
                    hypLoadStr,
                    mainRx.hypRestSec
                ),
                endExercise("ex_cond_b", 1)
            )
            else -> listOf(
                WorkoutExercise(
                    "ex_squat_c",
                    if (eq.dumbbells) "Agachamento Frontal / Goblet Pesado" else "Agachamento Búlgaro Estável",
                    "${mainRx.strSets}×${mainRx.strRepsLabel} @ $strLoadStr · $strProtocolNote",
                    "FORÇA · Pernas & Base Neural ($rirTxt)",
                    strLoadStr,
                    mainRx.strRestSec
                ),
                WorkoutExercise(
                    "ex_push_c",
                    if (eq.dumbbells) "Flexão Lastrada + Remada Renegade" else "Flexão Diamante Controlada",
                    "${mainRx.hypSets}×${mainRx.hypRepsLabel} @ $hypLoadStr · $rirTxt",
                    "HIPERTROFIA (Prioridade) · Tronco & Peitoral",
                    hypLoadStr,
                    mainRx.hypRestSec
                ),
                WorkoutExercise(
                    "ex_burpee",
                    if (eq.dumbbells) "Remada Alta / Acessório Costas" else "Remada Invertida / Ponte Dorsal",
                    "${secRx.hypSets}×${secRx.hypRepsLabel} @ $accLoadStr · $hypProtocolNote",
                    "HIPERTROFIA · Volume S${effectiveWeek} sem falha",
                    accLoadStr,
                    secRx.hypRestSec
                ),
                endExercise("ex_core_c", 2)
            )
        }

        val deloadNotice = if (mods.deloadWarning && effectiveWeek != 4) " · ⚠ Deload sugerido (fadiga alta)" else ""
        val lockNotice = proto.lockedSummary?.let { " · $it" } ?: ""
        val recoveryTag = if (recoveryActive) " · RECUPERAÇÃO 24H" else ""

        return DailyWorkoutPlan(
            cycleLabel = cycleLabel,
            tierLabel = "${mainRx.weekLabel}$recoveryTag · RPE ${mainRx.rpeTarget} ($rirTxt)$deloadNotice",
            focusLabel = "${getDominantFocusLabel(eff)}$lockNotice",
            exercises = exercises
        )
    }

    private fun buildPreferredEnduranceExercise(
        id: String,
        cycleVariant: Int,
        pref: EndurancePreference,
        enabledEx: Set<String>,
        hasDumbbells: Boolean,
        allowsShortCarries: Boolean,
        allowsSuitcaseCarry: Boolean,
        mainRx: StrArmFormulas.EssencePrescription,
        endLoadStr: String,
        isBwOnly: Boolean,
        carryProtocolNote: String,
        restSec: Int
    ): WorkoutExercise {
        val sets = mainRx.endSets
        val dist = mainRx.endDistanceMeters
        val sec = mainRx.endTimeSeconds
        val reps = (12 + (sec - 30) / 5).coerceIn(12, 22)
        val useCarryLoad = if (isBwOnly) "Peso Corporal" else endLoadStr

        // Safe fallback when user disabled the preferred exercise in multi-select toggles
        val effectivePref = when {
            pref == EndurancePreference.RUNNING && "run" !in enabledEx -> EndurancePreference.CALISTHENICS
            pref == EndurancePreference.ISOMETRIC && "plank" !in enabledEx -> EndurancePreference.CALISTHENICS
            pref == EndurancePreference.CARRY && "carry" !in enabledEx -> EndurancePreference.CALISTHENICS
            else -> pref
        }

        return when (effectivePref) {
            EndurancePreference.CARRY -> {
                val title = when {
                    cycleVariant == 2 && allowsSuitcaseCarry && hasDumbbells -> "Transporte Unilateral (tronco travado)"
                    allowsShortCarries && hasDumbbells -> "Caminhada com Carga (Strongman)"
                    hasDumbbells -> "Caminhada Controlada com Halteres"
                    else -> "Transporte com Mochila / Carga Adaptada"
                }
                WorkoutExercise(
                    id = id,
                    title = title,
                    detail = "${sets}×${dist}m @ $useCarryLoad · RIR ≥ 2",
                    focus = "RESISTÊNCIA · Strongman ($carryProtocolNote)",
                    equipmentTag = useCarryLoad,
                    restSec = restSec
                )
            }
            EndurancePreference.ISOMETRIC -> {
                val title = when (cycleVariant) {
                    0 -> "Prancha Isométrica RKC (Tronco)"
                    1 -> "Wall Sit + Dead Bug Isométrico"
                    else -> "Hollow Estático / Prancha Lateral"
                }
                WorkoutExercise(
                    id = id,
                    title = title,
                    detail = "${sets}×${sec}s tensão contínua · RIR ≥ 2",
                    focus = "ESTABILIDADE · Isometria (+SEN no tempo)",
                    equipmentTag = "Peso Corporal",
                    restSec = restSec
                )
            }
            EndurancePreference.RUNNING -> {
                val runDist = (dist * 4).coerceIn(100, 500)
                val title = when (cycleVariant) {
                    0 -> "Corrida Firme / Passada Forte"
                    1 -> "Tiros Controlados (Shuttle / Pista)"
                    else -> "Locomoção Acelerada Contínua"
                }
                WorkoutExercise(
                    id = id,
                    title = title,
                    detail = "${sets}×${runDist}m (RIR ≥ 2, +AGI distância)",
                    focus = "CONDICIONAMENTO · Corrida (+AGI/-Desc)",
                    equipmentTag = "Peso Corporal",
                    restSec = restSec
                )
            }
            EndurancePreference.DUMBBELL_ENDURANCE -> {
                val title = when {
                    !hasDumbbells -> "Agachamento Cadenciado c/ Mochila"
                    cycleVariant == 0 -> "Thruster Leve / Desenvolvimento Contínuo"
                    cycleVariant == 1 -> "Remada Contínua / RDL Cadenciado"
                    else -> "Agachamento Goblet de Resistência"
                }
                WorkoutExercise(
                    id = id,
                    title = title,
                    detail = "${sets}×${reps} reps @ $useCarryLoad · RIR ≥ 2",
                    focus = "RESISTÊNCIA · Carga Moderada (Fórmula STR–ARM)",
                    equipmentTag = useCarryLoad,
                    restSec = restSec
                )
            }
            EndurancePreference.CALISTHENICS -> {
                val title = when {
                    cycleVariant == 2 -> "Circuito Leve Especificado"
                    "jumping_jack" in enabledEx && "squat" in enabledEx -> "Polichinelo + Agachamento Cadenciado"
                    "lunge" in enabledEx -> "Afundo Alternado + Controle de Tronco"
                    else -> "Circuito Leve Especificado"
                }
                val detailText = if (title == "Circuito Leve Especificado") {
                    CONCRETE_CIRCUIT_SPEC
                } else {
                    "${sets}×${sec}s ritmo contínuo · RIR ≥ 2"
                }
                WorkoutExercise(
                    id = id,
                    title = title,
                    detail = detailText,
                    focus = "RESISTÊNCIA · Calistenia Limpa (sem acrobacia)",
                    equipmentTag = "Peso Corporal",
                    restSec = restSec
                )
            }
        }
    }

    fun calculateHunterBossDamage(state: PlayerGameState): Int {
        val eff = getEffectiveStats(state)
        val power = getCombatPower(state)
        val build = ClassRuneSystem.computeActiveBuildBonuses(state)
        val companion = if (state.strArm.shadowAidActive) {
            state.shadows.firstOrNull { it.equipped && it.id == state.strArm.activeCompanionShadowId }
                ?: state.shadows.firstOrNull { it.equipped }
        } else null
        val aidPct = ClassRuneSystem.getShadowAidBonusPct(companion)
        val base = 140 + power * 2.4 + eff.forStat * 4 + eff.agi * 2.5 + state.level * 14
        return max(120, (base * (1.0 + (build.bossDmgPct + aidPct) / 100.0)).roundToInt())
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
        val useDb = state.equipment.dumbbells
        val dbKg = max(4, (max(2, state.dumbbellKg) * (tier.dumbbellRatio + 0.12)).roundToInt())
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
            else -> "Agachamento Búlgaro Pesado c/ Pausa"
        }
        val condTitle = when (state.strArm.endurancePref) {
            EndurancePreference.RUNNING -> if (seed % 2 == 0) "Tiros HIIT: 30s Forte / 25s Recuperação" else "Corrida Firme em Blocos"
            EndurancePreference.CARRY -> if (tier.index >= 3) "Transporte Unilateral (tronco travado) + Pegada" else "Caminhada Contínua com Carga"
            EndurancePreference.ISOMETRIC -> "Prancha RKC / Wall Sit Isométrico"
            EndurancePreference.DUMBBELL_ENDURANCE -> if (useDb) "Goblet / Remada de Resistência (${dbKg}kg)" else "Circuito Cadenciado com Mochila"
            EndurancePreference.CALISTHENICS -> "Circuito Limpo: Agachamento + Escalador"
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
                prescription = when {
                    legsTitle.contains("Wall Sit") -> "$sets séries × ${holdSec}s em 90°"
                    legsTitle.contains("Búlgaro") -> "$sets séries × ${reps(10)} cada perna"
                    else -> "$sets séries × ${reps(11)} reps totais"
                },
                rigorRule = "Pausa de 2s no ponto de maior tensão sem travar o joelho no topo.",
                equipmentTag = if (useDb) "Halteres ${dbKg}kg" else "Peso Corporal",
                timerSeconds = holdSec
            ),
            BossTrialOption(
                id = "trial_cond_$slot",
                categoryLabel = "Resistência & Fôlego de Raid",
                title = condTitle,
                prescription = when {
                    condTitle.contains("HIIT") -> "${4 + tier.index * 2} tiros de 30s"
                    condTitle.contains("Transporte") || condTitle.contains("Caminhada") -> "$sets rounds × ${30 + tier.index * 10}m"
                    else -> "$sets rounds × ${holdSec}s contínuos"
                },
                rigorRule = "Core contraído do início ao fim; só confirme se completar sem quebrar a postura.",
                equipmentTag = when (state.strArm.endurancePref) {
                    EndurancePreference.RUNNING -> "Corrida / Espaço"
                    EndurancePreference.DUMBBELL_ENDURANCE, EndurancePreference.CARRY -> if (useDb) "Halteres ${dbKg}kg" else "Carga Adaptada"
                    else -> "Peso Corporal"
                },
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
            gold = 0,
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

    data class PortalDifficultySpec(
        val label: String,
        val setsBonus: Int,
        val repScale: Double,
        val holdScale: Double,
        val rpeLabel: String,
        val loadPct5Rm: Int,
        val restSec: Int,
        val summary: String
    )

    fun getPortalDifficultySpec(diffMult: Double): PortalDifficultySpec = when {
        diffMult >= 2.0 -> PortalDifficultySpec(
            label = "Pesadelo 2.2x",
            setsBonus = 2,
            repScale = 1.50,
            holdScale = 1.45,
            rpeLabel = "RPE 9",
            loadPct5Rm = 87,
            restSec = 40,
            summary = "+2 séries · +50% reps/tempo · 87% 5RM · Desc. 40s · RPE 9"
        )
        diffMult >= 1.4 -> PortalDifficultySpec(
            label = "Difícil 1.5x",
            setsBonus = 1,
            repScale = 1.25,
            holdScale = 1.25,
            rpeLabel = "RPE 8",
            loadPct5Rm = 80,
            restSec = 55,
            summary = "+1 série · +25% reps/tempo · 80% 5RM · Desc. 55s · RPE 8"
        )
        else -> PortalDifficultySpec(
            label = "Normal 1x",
            setsBonus = 0,
            repScale = 1.0,
            holdScale = 1.0,
            rpeLabel = "RPE 7",
            loadPct5Rm = 72,
            restSec = 75,
            summary = "Volume base · 72% 5RM · Desc. 75s · RPE 7"
        )
    }

    /**
     * Scales actual exercise prescription (sets, reps, hold times, rest, and 5RM/STR-ARM load)
     * based on the chosen dungeon difficulty so difficulty changes the REAL workout, not just rewards.
     */
    fun buildScaledPortalTasks(
        state: PlayerGameState,
        template: PortalTemplate,
        isRed: Boolean,
        diffMult: Double
    ): List<String> {
        val spec = getPortalDifficultySpec(diffMult)
        val tier = getTierProfile(state.level, getEffectiveStats(state))
        val useDb = state.equipment.dumbbells
        val pushAnchor = state.strArm.anchorLoads["push"] ?: 40.0
        val squatAnchor = state.strArm.anchorLoads["squat"] ?: 60.0
        val ref5Rm = if (template.title.contains("Besta", ignoreCase = true) || template.title.contains("Fogo", ignoreCase = true)) {
            squatAnchor
        } else {
            pushAnchor
        }
        val effectiveLoadPct = (spec.loadPct5Rm + if (isRed) 3 else 0).coerceAtMost(92)
        val loadKg = StrArmFormulas.roundToStep((ref5Rm * effectiveLoadPct / 100.0).coerceAtLeast(4.0), 2.0)
        val dbKg = if (useDb) {
            max(4, (max(2, state.dumbbellKg) * (tier.dumbbellRatio + (effectiveLoadPct - 70) / 100.0)).roundToInt())
        } else 0
        val loadHint = when {
            useDb -> " · Carga sugerida: ${dbKg}kg (${effectiveLoadPct}% 5RM)"
            isRed || diffMult >= 1.4 -> " · Ref. ${effectiveLoadPct}% 5RM (~${StrArmFormulas.formatKg(loadKg)})"
            else -> ""
        }

        val setsRepsRegex = Regex("""(\d+)x(\d+)""")
        val roundsRegex = Regex("""(\d+)\s*rounds?\s*de\s*(\d+)s""", RegexOption.IGNORE_CASE)
        val secRegex = Regex("""(\d+)x(\d+)s""")
        val plusRepsRegex = Regex("""\+\s*(\d+)\s*(Flexões|Agachamentos)""", RegexOption.IGNORE_CASE)

        return template.tasks.mapIndexed { idx, raw ->
            var scaled = raw
            // 1. Scale XxYs (duration sets) first so XxY doesn't partially match it
            val secMatch = secRegex.find(scaled)
            if (secMatch != null) {
                val baseSets = secMatch.groupValues[1].toInt()
                val baseSec = secMatch.groupValues[2].toInt()
                val newSets = (baseSets + spec.setsBonus).coerceIn(2, 7)
                val newSec = (baseSec * spec.holdScale).roundToInt().coerceIn(20, 120)
                scaled = scaled.replaceRange(secMatch.range, "${newSets}x${newSec}s")
            } else {
                // 2. Scale "N rounds de Ms" (may appear multiple times in same task, e.g. "+ 45s Prancha")
                val rMatch = roundsRegex.find(scaled)
                if (rMatch != null) {
                    val baseRounds = rMatch.groupValues[1].toInt()
                    val newRounds = (baseRounds + spec.setsBonus).coerceIn(2, 7)
                    scaled = scaled.replaceRange(
                        rMatch.range,
                        "$newRounds rounds de ${(rMatch.groupValues[2].toInt() * spec.holdScale).roundToInt().coerceIn(20, 90)}s"
                    )
                    // Also scale any trailing "+ 30s" inside the same string
                    val trailingSec = Regex("""\+\s*(\d+)s""")
                    scaled = trailingSec.replace(scaled) { m ->
                        val s = (m.groupValues[1].toInt() * spec.holdScale).roundToInt().coerceIn(20, 90)
                        "+ ${s}s"
                    }
                } else {
                    // 3. Scale XxY reps
                    val srMatch = setsRepsRegex.find(scaled)
                    if (srMatch != null) {
                        val baseSets = srMatch.groupValues[1].toInt()
                        val baseReps = srMatch.groupValues[2].toInt()
                        val newSets = (baseSets + spec.setsBonus).coerceIn(2, 7)
                        val newReps = (baseReps * spec.repScale).roundToInt().coerceIn(6, 40)
                        scaled = scaled.replaceRange(srMatch.range, "${newSets}x${newReps}")
                    }
                }
            }
            // Scale compound "+ 10 Flexões"
            scaled = plusRepsRegex.replace(scaled) { m ->
                val newR = (m.groupValues[1].toInt() * spec.repScale).roundToInt().coerceIn(6, 30)
                "+ $newR ${m.groupValues[2]}"
            }
            val cue = when {
                diffMult >= 2.0 -> "pausa 3s · desc. ${spec.restSec}s"
                diffMult >= 1.4 -> "cadência firme · desc. ${spec.restSec}s"
                else -> "desc. ${spec.restSec}s"
            }
            val extraLoad = if (idx == 1) loadHint else ""
            "$scaled (${spec.rpeLabel} · $cue$extraLoad)"
        }
    }

    fun createRaidTemplateForWeek(roomCode: String, weekKey: String, bossIndex: Int, creatorUid: String): Map<String, Any> {
        val total = GameCatalog.WEEKLY_BOSS_TEMPLATES.size
        val safeIdx = bossIndex.coerceIn(0, total - 1)
        val tpl = GameCatalog.WEEKLY_BOSS_TEMPLATES[safeIdx]
        val maxHp = tpl.baseHp.toLong().coerceIn(100L, 10_000_000L)
        val rankTier = when (safeIdx) {
            0 -> "POLÍTICO"
            1 -> "RANK C"
            2 -> "RANK B"
            3, 4 -> "RANK A"
            in 5..9 -> "RANK S"
            in 10..11 -> "CALAMIDADE"
            in 12..18 -> "MONARCA"
            else -> "FINAL"
        }
        return mapOf(
            "weekKey" to weekKey,
            "roomCode" to normalizeRoomCode(roomCode),
            "bossIndex" to safeIdx.toLong(),
            "templateId" to tpl.id,
            "name" to tpl.name.take(60),
            "title" to tpl.title.take(80),
            "rankLabel" to "#${safeIdx + 1}/$total · $rankTier".take(40),
            "maxHp" to maxHp,
            "hp" to maxHp,
            "defeated" to false,
            "awaitingAllyFinisher" to false,
            "contributorCount" to 0L,
            "totalDamage" to 0L,
            "createdBy" to creatorUid,
            "rewardPool" to mapOf(
                "xp" to tpl.baseXp.toLong(),
                "gold" to tpl.baseGold.toLong(),
                "honor" to tpl.baseHonor.toLong()
            )
        )
    }
}
