package com.example.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * STR–ARM 3-in-1 training & progression formulas (Streetlifting + Powerlifting + Strongman).
 * Primary focus: HYPERTROPHY, while preserving STRENGTH and ENDURANCE/CARRY.
 * Forbidden: freestyle/acrobatic calisthenics and armwrestling movements.
 */
object StrArmFormulas {
    private val RANK_MULTS = doubleArrayOf(0.85, 0.92, 1.00, 1.08, 1.16, 1.25)

    // Default saved anchors (kg) when migrating legacy saves without stored 5RMs.
    const val DEFAULT_BODY_WEIGHT_KG = 75.0
    const val DEFAULT_ANCHOR_PUSH_KG = 40.0
    const val DEFAULT_ANCHOR_PULL_KG = 40.0
    const val DEFAULT_ANCHOR_SQUAT_KG = 60.0
    const val DEFAULT_ANCHOR_HINGE_KG = 70.0
    const val DEFAULT_ANCHOR_ACCESSORY_KG = 12.0

    data class WeekLadderParams(
        val week: Int,
        val label: String,
        val loadMult: Double,
        val volMult: Double,
        val hypVolMult: Double,
        val rirTarget: Double,
        val defaultRpe: Double
    )

    data class EssencePrescription(
        val hypLoadKg: Double,
        val strLoadKg: Double,
        val endLoadKg: Double,
        val hypSets: Int,
        val strSets: Int,
        val endSets: Int,
        val hypRepsLabel: String,
        val strRepsLabel: String,
        val endDistanceMeters: Int,
        val endTimeSeconds: Int,
        val hypRestSec: Int,
        val strRestSec: Int,
        val rirTarget: Double,
        val rpeTarget: Double,
        val weekLabel: String,
        val rankIdx: Int,
        val rankMult: Double,
        val levelMult: Double,
        val rpeFactor: Double
    )

    data class StatusModifiers(
        val strCeilingBonusPct: Double,    // +0.5% per pt above 10, cap +15%
        val strLoadBonusPct: Double,       // +0.4% per pt above 10, cap +10% (applied over saved anchor)
        val agiRestReductionSec: Int,      // -1s rest per pt above 10, cap -25s
        val agiDistBonusMeters: Int,       // +1m carry every 2 pts above 10, cap +15m
        val agiStabilityScore: Int,        // 50..100 for Rank S unilateral validation (>= 60 / AGI 15)
        val vitFatigueReductionPct: Double,// -1% fatigue per pt above 10, cap -20%
        val vitVolToleranceBonus: Double,  // +0.5% vol tolerance per pt above 10, cap +10%
        val vitEndLoadBonusPct: Double,    // +0.5% carry load per pt above 10, cap +10%
        val senIsoBonusSec: Int,           // +2s isometric hold per pt above 10, cap +30s
        val intDailyGoldBonus: Int,        // +3 gold per INT pt above 10 on Daily
        val intQuestGoldBonus: Int,        // +2 gold per INT pt above 10 on Portals/Castle/Raid/Duels
        val intPerXpBonusPct: Double,      // +1% consistency XP per INT+SEN pt above 10, cap +25%
        val deloadThreshold: Double,       // lowered earlier by INT/SEN
        val deloadWarning: Boolean
    )

    data class PenaltyPlan(
        val severity: PenaltySeverity,
        val severityMult: Double,
        val penaltyLoadKg: Double,
        val penaltyVolumeMult: Double,
        val locomotionMinutes: Int,
        val locomotionTitle: String,
        val locomotionDetail: String,
        val calisthenicsBlock: String,
        val trunkTitle: String,
        val trunkBlock: String,
        val triggersNextSessionRecovery: Boolean
    )

    data class RankProtocolInfo(
        val rankIdx: Int,
        val rankId: String,
        val label: String,
        val allowsTopSet: Boolean,
        val allowsRestPause: Boolean,
        val allowsShortCarries: Boolean,
        val allowsShortClusters: Boolean,
        val allowsSuitcaseCarry: Boolean,
        val allowsHeavyClusters: Boolean,
        val allowsTopSetBackOff: Boolean,
        val allowsWaveLoading: Boolean,
        val allowsUnilateralStable: Boolean,
        val lockedSummary: String?
    )

    fun clamp(value: Double, minVal: Double, maxVal: Double): Double =
        value.coerceIn(minVal, maxVal)

    fun roundToStep(value: Double, step: Double): Double {
        val safeStep = if (step <= 0.0) 1.0 else step
        val rounded = round(value / safeStep) * safeStep
        return (round(rounded * 100.0) / 100.0).coerceAtLeast(0.0)
    }

    fun formatKg(kg: Double): String {
        val rounded = round(kg * 100.0) / 100.0
        return if (rounded % 1.0 == 0.0) "${rounded.toInt()}kg"
        else if ((rounded * 10.0) % 1.0 == 0.0) "${"%.1f".format(rounded)}kg"
        else "${"%.2f".format(rounded)}kg"
    }

    fun rankIdxFromLevel(level: Int): Int {
        val safe = max(1, level)
        return when {
            safe <= 10 -> 0 // E (1–10)
            safe <= 20 -> 1 // D (11–20)
            safe <= 30 -> 2 // C (21–30)
            safe <= 40 -> 3 // B (31–40)
            safe <= 50 -> 4 // A (41–50)
            else -> 5       // S (51+)
        }
    }

    fun rankMultForIdx(rankIdx: Int): Double =
        RANK_MULTS[rankIdx.coerceIn(0, RANK_MULTS.lastIndex)]

    fun levelInRank(level: Int): Double {
        val idx = rankIdxFromLevel(level)
        return when (idx) {
            0 -> clamp((level - 1) / 9.0, 0.0, 1.0)
            1 -> clamp((level - 11) / 9.0, 0.0, 1.0)
            2 -> clamp((level - 21) / 9.0, 0.0, 1.0)
            3 -> clamp((level - 31) / 9.0, 0.0, 1.0)
            4 -> clamp((level - 41) / 9.0, 0.0, 1.0)
            else -> clamp((level - 51) / 69.0, 0.0, 1.0)
        }
    }

    fun getLevelMult(levelInRank: Double): Double =
        0.96 + (0.08 * clamp(levelInRank, 0.0, 1.0))

    fun getRpeFactor(rpeTarget: Double): Double =
        1.0 + ((rpeTarget.coerceIn(6.0, 9.5) - 8.0) * 0.03)

    fun getWeekParams(week: Int): WeekLadderParams = when (week.coerceIn(1, 4)) {
        1 -> WeekLadderParams(1, "S1 · Entrada/Calibração", 0.90, 0.90, 0.92, 3.0, 7.0)
        2 -> WeekLadderParams(2, "S2 · Construção/Base", 0.95, 1.08, 1.12, 2.0, 8.0)
        3 -> WeekLadderParams(3, "S3 · Pico Funcional", 1.00, 1.15, 1.20, 1.5, 8.5)
        else -> WeekLadderParams(4, "S4 · Deload", 0.75, 0.55, 0.55, 4.0, 6.5)
    }

    fun getRankProtocol(rankIdx: Int): RankProtocolInfo {
        val safe = rankIdx.coerceIn(0, 5)
        return RankProtocolInfo(
            rankIdx = safe,
            rankId = listOf("E", "D", "C", "B", "A", "S")[safe],
            label = when (safe) {
                0 -> "Séries retas 3–5×5–8 (básico limpo)"
                1 -> "Séries retas + Top Set simples (RPE 7–8)"
                2 -> "Rest-Pause (1×) acessórios + Transporte de Carga curto"
                3 -> "Cluster Sets curtos + Transporte Unilateral"
                4 -> "Clusters 4–5×[5×1] + Top Set/Back-off"
                else -> "Clusters pesados, Wave Loading & One-Arm estável"
            },
            allowsTopSet = safe >= 1,
            allowsRestPause = safe >= 2,
            allowsShortCarries = safe >= 2,
            allowsShortClusters = safe >= 3,
            allowsSuitcaseCarry = safe >= 3,
            allowsHeavyClusters = safe >= 4,
            allowsTopSetBackOff = safe >= 4,
            allowsWaveLoading = safe >= 5,
            allowsUnilateralStable = safe >= 5,
            lockedSummary = when (safe) {
                0 -> "Bloqueado: Top Set (Req. Rank D) · Rest-Pause (Req. Rank C) · Clusters (Req. Rank B)"
                1 -> "Bloqueado: Rest-Pause/Transporte de Carga (Req. Rank C) · Clusters (Req. Rank B)"
                2 -> "Bloqueado: Clusters/Transporte Unilateral (Req. Rank B)"
                3 -> "Bloqueado: Back-off/Clusters 4–5×[5×1] (Req. Rank A)"
                4 -> "Bloqueado: Wave Loading/Unilateral One-Arm (Req. Rank S)"
                else -> null
            }
        )
    }

    /**
     * Computes all 3 essence outputs (HYPERTROPHY priority, STRENGTH, ENDURANCE/CARRY)
     * strictly from the player's saved anchorLoad (never using estimated 1RM as working load).
     */
    fun calculatePrescription(
        anchorLoad: Double,
        bodyWeightKg: Double,
        rankIdx: Int,
        levelInRank: Double,
        week: Int,
        rpeTargetOverride: Double? = null,
        isBodyweightOnly: Boolean = false,
        useSmallPlate: Boolean = false,
        isCompound: Boolean = true,
        enduranceBonusMeters: Int = 0,
        enduranceBonusSec: Int = 0,
        statusMods: StatusModifiers? = null
    ): EssencePrescription {
        val safeRank = rankIdx.coerceIn(0, 5)
        val safeWeek = week.coerceIn(1, 4)
        val wp = getWeekParams(safeWeek)
        val effectiveRpe = (rpeTargetOverride ?: wp.defaultRpe).let {
            if (safeWeek == 4) min(it, 7.0) else it.coerceIn(7.0, 9.0)
        }
        val step = if (isBodyweightOnly) 1.0 else if (useSmallPlate) 1.25 else 2.5
        val safeAnchor = max(if (isBodyweightOnly) 10.0 else 5.0, anchorLoad)
        val safeBw = bodyWeightKg.coerceIn(35.0, 220.0)

        val rankMult = rankMultForIdx(safeRank)
        val levelMult = getLevelMult(levelInRank)
        val rpeFactor = getRpeFactor(effectiveRpe)
        val strLoadFactor = 1.0 + ((statusMods?.strLoadBonusPct ?: 0.0) / 100.0)
        val vitEndFactor = 1.0 + ((statusMods?.vitEndLoadBonusPct ?: 0.0) / 100.0)
        val vitVolFactor = 1.0 + (statusMods?.vitVolToleranceBonus ?: 0.0)
        val agiRestCut = statusMods?.agiRestReductionSec ?: 0
        val agiDistBonus = statusMods?.agiDistBonusMeters ?: 0
        val senIsoBonus = statusMods?.senIsoBonusSec ?: 0

        // 1. HYPERTROPHY (primary focus: volume, ROM, mechanical tension)
        val hypLoad = roundToStep(
            safeAnchor * (0.74 + 0.02 * safeRank) * (0.94 + 0.03 * safeWeek) * rpeFactor * strLoadFactor,
            step
        )

        // 2. STRENGTH (Powerlifting / Streetlifting — neural base preserved)
        val strLoad = roundToStep(
            safeAnchor * wp.loadMult * clamp(levelMult, 0.96, 1.04) * rpeFactor * strLoadFactor,
            step
        )

        // 3. ENDURANCE / CARRY (Strongman — decoupled from peak max)
        val endLoad = roundToStep(
            safeBw * (0.45 + 0.10 * safeRank) * (0.92 + 0.04 * safeWeek) * vitEndFactor,
            2.5
        )
        val baseDist = round(25.0 + 5.0 * safeRank + (if (safeWeek == 3) 10.0 else 0.0)).toInt()
        val endDist = (round(baseDist * vitVolFactor).toInt() + enduranceBonusMeters + agiDistBonus)
            .coerceIn(20, 140)
        val baseSec = 30 + (if (safeWeek == 3) 15 else if (safeWeek == 2) 10 else 0)
        val endSec = (baseSec + enduranceBonusSec + senIsoBonus)
            .coerceIn(25, 120)

        val hypSets = max(3, round((if (safeRank <= 1) 3 else 4) * wp.hypVolMult * vitVolFactor).toInt())
        val strSets = max(2, round((if (safeRank <= 1) 2 else 3) * wp.volMult).toInt())
        val endSets = max(2, round(3 * wp.volMult * vitVolFactor).toInt())

        val baseHypRest = if (isCompound) 120 else 90
        val baseStrRest = if (safeRank <= 1) 180 else 210

        return EssencePrescription(
            hypLoadKg = hypLoad,
            strLoadKg = strLoad,
            endLoadKg = endLoad,
            hypSets = hypSets,
            strSets = strSets,
            endSets = endSets,
            hypRepsLabel = if (isCompound) "6–10 reps" else "8–12 reps",
            strRepsLabel = if (safeRank == 0) "5–8 reps" else "3–5 reps",
            endDistanceMeters = endDist,
            endTimeSeconds = endSec,
            hypRestSec = (baseHypRest - agiRestCut).coerceIn(60, 180),
            strRestSec = (baseStrRest - agiRestCut).coerceIn(90, 300),
            rirTarget = wp.rirTarget,
            rpeTarget = effectiveRpe,
            weekLabel = wp.label,
            rankIdx = safeRank,
            rankMult = rankMult,
            levelMult = levelMult,
            rpeFactor = rpeFactor
        )
    }

    /**
     * Progression rule applied strictly at the end of Week 3 (S3 → S4 Deload).
     */
    fun advanceAnchorLoad(
        anchorLoad: Double,
        essence: String,
        isCompound: Boolean,
        isBodyweightOnly: Boolean,
        hitTopRepsGoodRom: Boolean = true,
        rir: Double = 2.0,
        cleanStrengthSets: Boolean = true
    ): Double {
        val inc = when {
            isBodyweightOnly -> 1.0
            isCompound -> 2.5
            else -> 1.25
        }
        return when (essence.lowercase()) {
            "hypertrophy" -> if (hitTopRepsGoodRom && rir <= 2.0) roundToStep(anchorLoad + inc, inc) else anchorLoad
            "strength" -> if (cleanStrengthSets) roundToStep(anchorLoad + inc, inc) else anchorLoad
            else -> anchorLoad // Endurance progresses distance/time first before raising load
        }
    }

    /**
     * Status integration using EFFECTIVE stats (base + equipment + titles + shadows).
     * Never overwrites saved anchorLoads; applies bounded modifiers to prescribed load,
     * rest timers, carry distance, isometric hold, volume tolerance, fatigue, XP, and gold.
     */
    fun computeStatusModifiers(state: PlayerGameState): StatusModifiers {
        val eff = WorkoutEngine.getEffectiveStats(state)
        val build = ClassRuneSystem.computeActiveBuildBonuses(state)
        val strPts = max(0, eff.forStat - 10)
        val vitPts = max(0, eff.vit - 10)
        val agiPts = max(0, eff.agi - 10)
        val senPts = max(0, eff.sen - 10)
        val intPts = max(0, eff.intStat - 10)
        val intPerPts = intPts + senPts

        val strCeilingBonusPct = (strPts * 0.5).coerceAtMost(15.0)
        val strLoadBonusPct = (strPts * 0.4 + build.loadPct).coerceAtMost(28.0)
        val agiRestReductionSec = (agiPts + build.restCutSec).coerceAtMost(50)
        val agiDistBonusMeters = ((agiPts / 2) + build.carryDistBonusM).coerceAtMost(35)
        val agiStabilityScore = (50 + agiPts * 2).coerceIn(50, 100)
        val vitFatigueReductionPct = (vitPts * 1.0 + build.fatigueCutPct).coerceAtMost(45.0)
        val vitVolToleranceBonus = (vitPts * 0.005).coerceAtMost(0.10)
        val vitEndLoadBonusPct = (vitPts * 0.5).coerceAtMost(10.0)
        val senIsoBonusSec = (senPts * 2 + build.isoBonusSec).coerceAtMost(55)
        val intDailyGoldBonus = intPts * 3
        val intQuestGoldBonus = intPts * 2
        val intPerXpBonusPct = (intPerPts * 1.0 + build.xpPct).coerceAtMost(60.0)
        // Higher INT/SEN anticipates deload warning slightly earlier (lower fatigue threshold).
        val deloadThreshold = (75.0 - intPerPts * 0.5).coerceIn(55.0, 75.0)
        val effectiveFatigue = state.strArm.fatigueAccum * (1.0 - vitFatigueReductionPct / 100.0)

        return StatusModifiers(
            strCeilingBonusPct = strCeilingBonusPct,
            strLoadBonusPct = strLoadBonusPct,
            agiRestReductionSec = agiRestReductionSec,
            agiDistBonusMeters = agiDistBonusMeters,
            agiStabilityScore = agiStabilityScore,
            vitFatigueReductionPct = vitFatigueReductionPct,
            vitVolToleranceBonus = vitVolToleranceBonus,
            vitEndLoadBonusPct = vitEndLoadBonusPct,
            senIsoBonusSec = senIsoBonusSec,
            intDailyGoldBonus = intDailyGoldBonus,
            intQuestGoldBonus = intQuestGoldBonus,
            intPerXpBonusPct = intPerXpBonusPct,
            deloadThreshold = deloadThreshold,
            deloadWarning = effectiveFatigue >= deloadThreshold
        )
    }

    /**
     * Penalty Zone own formula + 3 mandatory non-acrobatic blocks.
     */
    fun buildPenaltyPlan(
        state: PlayerGameState,
        severity: PenaltySeverity = state.strArm.penaltySeverity
    ): PenaltyPlan {
        val rankIdx = rankIdxFromLevel(state.level)
        val anchor = state.strArm.anchorLoads["squat"]
            ?: if (state.equipment.dumbbells) state.dumbbellKg.toDouble().coerceAtLeast(10.0) else DEFAULT_ANCHOR_SQUAT_KG
        val isBwOnly = !state.equipment.dumbbells && !state.equipment.pullupBar
        val step = if (isBwOnly) 1.0 else 2.5

        val rawPenaltyLoad = anchor * 0.60 * clamp(1.0 / (0.95 + 0.03 * rankIdx), 0.78, 1.05)
        val clampedLoad = rawPenaltyLoad.coerceIn(anchor * 0.55, anchor * 0.65)
        val penaltyLoad = if (isBwOnly) 0.0 else roundToStep(clampedLoad, step)
        val build = ClassRuneSystem.computeActiveBuildBonuses(state)
        val enabled = ExerciseToggle.sanitize(state.strArm.enabledExercises)
        val shieldFactor = (1.0 - build.penaltyShieldPct / 100.0).coerceIn(0.5, 1.0)
        val penaltyVolMult = round(((0.70 + 0.10 * rankIdx) * severity.mult * shieldFactor) * 100.0) / 100.0

        val locoMin = when (severity) {
            PenaltySeverity.LIGHT -> 15
            PenaltySeverity.MODERATE -> 20
            PenaltySeverity.SEVERE -> 30
        }
        val effectiveLocoPref = if (state.strArm.locomotionPref == LocomotionPreference.RUN && "run" !in enabled) {
            LocomotionPreference.CIRCUIT
        } else state.strArm.locomotionPref

        val (locoTitle, locoDetail) = when (effectiveLocoPref) {
            LocomotionPreference.WALK -> "1. Caminhada firme contínua" to "$locoMin min em ritmo constante (zona aeróbia leve)"
            LocomotionPreference.RUN -> "1. Corrida leve contínua" to "$locoMin min contínuos (ritmo conversacional, sem tiro)"
            LocomotionPreference.BIKE -> "1. Bike / Ergômetro contínuo" to "$locoMin min com cadência firme e baixa carga"
            LocomotionPreference.CIRCUIT -> "1. Circuito Leve especificado" to "$CONCRETE_CIRCUIT_SPEC (repita até fechar $locoMin min)"
        }
        val hasPush = "pushup" in enabled
        val hasSquat = "squat" in enabled
        val hasRow = "row" in enabled || "pullup" in enabled
        val caliLabel = when {
            rankIdx == 5 && hasPush && hasRow -> "One-arm push/row apoiado (tronco travado, sem rotação)"
            hasPush && hasSquat -> "Flexão + Agachamento limpos"
            hasPush -> "Flexão estrita + Desenvolvimento leve"
            hasSquat -> "Agachamento + Afundo controlados"
            hasRow -> "Remada + Barra/Puxada controlada"
            else -> "Circuito leve: $CONCRETE_CIRCUIT_SPEC"
        }
        val caliBlock = "$caliLabel (RIR ≥ 2, sem falha) · vol ×$penaltyVolMult" +
            if (penaltyLoad > 0.0) " · Carga máx. ${formatKg(penaltyLoad)}" else ""

        val mods = computeStatusModifiers(state)
        val trunkSec = (when (severity) {
            PenaltySeverity.LIGHT -> 30
            PenaltySeverity.MODERATE -> 35
            PenaltySeverity.SEVERE -> 45
        } + (mods.senIsoBonusSec / 2)).coerceIn(30, 75)
        val carryDist = (25 + rankIdx * 5 + mods.agiDistBonusMeters).coerceIn(25, 65)
        val loadTag = if (penaltyLoad > 0.0) " @ ${formatKg(penaltyLoad)}" else ""

        val effectiveEndPref = when {
            state.strArm.endurancePref == EndurancePreference.RUNNING && "run" !in enabled -> EndurancePreference.CALISTHENICS
            state.strArm.endurancePref == EndurancePreference.ISOMETRIC && "plank" !in enabled -> EndurancePreference.CARRY
            else -> state.strArm.endurancePref
        }
        val (trunkTitle, trunkBlock) = when (effectiveEndPref) {
            EndurancePreference.CARRY -> "3. Transporte de Carga (tronco travado)" to "Caminhada com Carga / Transporte Unilateral$loadTag · 3×${carryDist}m (RIR ≥ 2)"
            EndurancePreference.ISOMETRIC -> "3. Isometria de tronco" to "Prancha RKC ou Dead Bug isométrico · 3×${trunkSec}s"
            EndurancePreference.RUNNING -> "3. Deslocamento firme de fechamento" to "Corrida leve / Shuttle controlado · 3×${carryDist * 2}m (sem falha)"
            EndurancePreference.DUMBBELL_ENDURANCE -> "3. Resistência metabólica com carga" to "Agachamento Goblet / Remada cadenciada$loadTag · 3×${trunkSec}s (RIR ≥ 2)"
            EndurancePreference.CALISTHENICS -> "3. Resistência calistênica limpa" to
                if ("jumping_jack" in enabled && "squat" in enabled) "3× (12 polichinelos + 10 agachamentos livres, 45s descanso)"
                else "Afundo alternado + postura controlada · 3×${trunkSec}s (RIR ≥ 2)"
        }

        return PenaltyPlan(
            severity = severity,
            severityMult = severity.mult,
            penaltyLoadKg = penaltyLoad,
            penaltyVolumeMult = penaltyVolMult,
            locomotionMinutes = locoMin,
            locomotionTitle = locoTitle,
            locomotionDetail = locoDetail,
            calisthenicsBlock = caliBlock,
            trunkTitle = trunkTitle,
            trunkBlock = trunkBlock,
            triggersNextSessionRecovery = severity == PenaltySeverity.SEVERE
        )
    }

    /**
     * Non-destructive migration executed on load: fills only missing STR–ARM fields
     * and migrates legacy Title IDs to the exact 3 Titles without losing player progress.
     */
    fun migrateState(save: PlayerGameState): PlayerGameState {
        val dbFallback = max(10.0, save.dumbbellKg.toDouble())
        val existingAnchors = save.strArm.anchorLoads
        val mergedAnchors = buildMap<String, Double> {
            put("push", (existingAnchors["push"] ?: if (save.equipment.dumbbells) dbFallback else DEFAULT_ANCHOR_PUSH_KG).coerceAtLeast(10.0))
            put("pull", (existingAnchors["pull"] ?: if (save.equipment.dumbbells) dbFallback else DEFAULT_ANCHOR_PULL_KG).coerceAtLeast(10.0))
            put("squat", (existingAnchors["squat"] ?: if (save.equipment.dumbbells) dbFallback * 1.3 else DEFAULT_ANCHOR_SQUAT_KG).coerceAtLeast(10.0))
            put("hinge", (existingAnchors["hinge"] ?: if (save.equipment.dumbbells) dbFallback * 1.5 else DEFAULT_ANCHOR_HINGE_KG).coerceAtLeast(10.0))
            put("accessory", (existingAnchors["accessory"] ?: if (save.equipment.dumbbells) (dbFallback * 0.5).coerceAtLeast(5.0) else DEFAULT_ANCHOR_ACCESSORY_KG).coerceAtLeast(4.0))
            existingAnchors.forEach { (k, v) -> if (k !in this && v > 0.0) put(k, v) }
        }
        val migratedInventory = save.inventory.mapNotNull { id ->
            ClassRuneSystem.migrateLegacyTitleId(id)
        }.distinct()
        val migratedTitle = ClassRuneSystem.migrateLegacyTitleId(save.equipped.title)
        val migrated = save.strArm.copy(
            schemaVersion = 2,
            bodyWeightKg = if (save.strArm.bodyWeightKg in 35.0..220.0) save.strArm.bodyWeightKg else DEFAULT_BODY_WEIGHT_KG,
            mesoWeek = save.strArm.mesoWeek.coerceIn(1, 4),
            sessionsInWeek = save.strArm.sessionsInWeek.coerceIn(0, 6),
            rpeTarget = if (save.strArm.rpeTarget in 6.5..9.0) save.strArm.rpeTarget else getWeekParams(save.strArm.mesoWeek).defaultRpe,
            fatigueAccum = save.strArm.fatigueAccum.coerceIn(0.0, 100.0),
            enduranceBonusMeters = save.strArm.enduranceBonusMeters.coerceIn(0, 60),
            enduranceBonusSec = save.strArm.enduranceBonusSec.coerceIn(0, 45),
            heldXpBonus = save.strArm.heldXpBonus.coerceAtLeast(0),
            heldPoints = save.strArm.heldPoints.coerceAtLeast(0),
            anchorLoads = mergedAnchors,
            enabledExercises = ExerciseToggle.sanitize(save.strArm.enabledExercises),
            penaltyChecks = List(3) { save.strArm.penaltyChecks.getOrElse(it) { false } },
            equippedRunes = save.strArm.equippedRunes.distinct().take(ClassRuneSystem.MAX_EQUIPPED_RUNES)
        )
        return save.copy(
            inventory = migratedInventory,
            equipped = save.equipped.copy(title = migratedTitle),
            strArm = migrated
        )
    }

    /**
     * Advances S1–S4 ladder after completing a daily workout, evaluates end-of-S3 anchor progression,
     * and applies VIT-mitigated fatigue accumulation (resetting on S4 deload).
     */
    fun advanceMesocycleOnWorkoutComplete(
        state: PlayerGameState,
        completedClean: Boolean = true
    ): PlayerGameState {
        val mods = computeStatusModifiers(state)
        val cur = state.strArm
        val nextSessions = cur.sessionsInWeek + 1
        var nextWeek = cur.mesoWeek
        var nextAnchors = cur.anchorLoads
        var nextEndMeters = cur.enduranceBonusMeters
        var nextEndSec = cur.enduranceBonusSec
        var nextFatigue = cur.fatigueAccum + when (cur.mesoWeek) {
            1 -> 10.0
            2 -> 14.0
            3 -> 18.0
            else -> -35.0 // Deload recovers fatigue sharply
        } * if (cur.mesoWeek == 4) 1.0 else (1.0 - mods.vitFatigueReductionPct / 100.0)

        var sessionsRemainder = nextSessions
        if (nextSessions >= 4) {
            sessionsRemainder = 0
            if (cur.mesoWeek == 3 && completedClean) {
                nextAnchors = cur.anchorLoads.mapValues { (key, load) ->
                    val isCompound = key != "accessory"
                    val isBwOnly = !state.equipment.dumbbells && !state.equipment.pullupBar
                    advanceAnchorLoad(
                        anchorLoad = load,
                        essence = "hypertrophy",
                        isCompound = isCompound,
                        isBodyweightOnly = isBwOnly,
                        hitTopRepsGoodRom = true,
                        rir = 2.0,
                        cleanStrengthSets = true
                    )
                }
                nextEndMeters = (nextEndMeters + 5).coerceAtMost(40)
                nextEndSec = (nextEndSec + 5).coerceAtMost(30)
            }
            nextWeek = if (cur.mesoWeek >= 4) 1 else cur.mesoWeek + 1
            if (nextWeek == 1) {
                nextFatigue = 0.0
            }
        }

        val wp = getWeekParams(nextWeek)
        return state.copy(
            strArm = cur.copy(
                mesoWeek = nextWeek,
                sessionsInWeek = sessionsRemainder,
                rpeTarget = wp.defaultRpe,
                fatigueAccum = nextFatigue.coerceIn(0.0, 100.0),
                anchorLoads = nextAnchors,
                enduranceBonusMeters = nextEndMeters,
                enduranceBonusSec = nextEndSec
            )
        )
    }
}
