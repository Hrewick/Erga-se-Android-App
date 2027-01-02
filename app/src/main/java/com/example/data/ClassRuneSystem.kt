package com.example.data

import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Concrete specification replacing vague "Circuito Leve" text everywhere.
 */
const val CONCRETE_CIRCUIT_SPEC =
    "4× (12 polichinelos + 10 agachamentos livres + 20s mobilidade de ombro/quadril, 45s descanso)"

/**
 * Multi-select exercise toggles configurable by the user.
 * Users can enable multiple exercises or leave any exercise out.
 * Workouts always apply a safe fallback if all exercises in a category are unchecked.
 */
enum class ExerciseToggle(
    val key: String,
    val label: String,
    val isStrength: Boolean,
    val isEndurance: Boolean,
    val specialtyTag: String
) {
    PUSHUP("pushup", "Flexão", isStrength = true, isEndurance = false, specialtyTag = "FOR/AGI"),
    SQUAT("squat", "Agachamento", isStrength = true, isEndurance = true, specialtyTag = "FOR/VIT"),
    PULLUP("pullup", "Barra Fixa", isStrength = true, isEndurance = false, specialtyTag = "FOR/SEN"),
    RUN("run", "Corrida", isStrength = false, isEndurance = true, specialtyTag = "AGI/VIT"),
    JUMPING_JACK("jumping_jack", "Polichinelo", isStrength = false, isEndurance = true, specialtyTag = "AGI/SEN"),
    PLANK("plank", "Prancha", isStrength = false, isEndurance = true, specialtyTag = "VIT/SEN"),
    CARRY("carry", "Transporte de Carga", isStrength = true, isEndurance = true, specialtyTag = "FOR/VIT"),
    ROW("row", "Remada", isStrength = true, isEndurance = false, specialtyTag = "FOR/SEN"),
    LUNGE("lunge", "Afundo / Búlgaro", isStrength = true, isEndurance = true, specialtyTag = "AGI/FOR");

    companion object {
        val DEFAULT_KEYS: Set<String> = entries.map { it.key }.toSet()

        fun fromKey(raw: String?): ExerciseToggle? =
            entries.firstOrNull { it.key == raw?.lowercase() }

        fun sanitize(raw: Collection<String>?): Set<String> {
            val valid = raw?.mapNotNull { fromKey(it)?.key }?.toSet().orEmpty()
            return valid.ifEmpty { DEFAULT_KEYS }
        }
    }
}

enum class ItemRarity(
    val key: String,
    val label: String,
    val weight: Int,
    val colorHex: Long
) {
    COMMON("common", "Comum", 65, 0xFF94A3B8),
    RARE("rare", "Raro", 24, 0xFF38BDF8),
    EPIC("epic", "Épico", 9, 0xFFC084FC),
    LEGENDARY("legendary", "Lendário", 2, 0xFFFACC15);

    companion object {
        fun fromKey(raw: String?): ItemRarity =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: COMMON
    }
}

enum class LootSource(val label: String) {
    DAILY("Missão Diária"),
    PENALTY("Zona de Penalidade"),
    BLUE_PORTAL("Portal Azul"),
    RED_PORTAL("Portal Vermelho"),
    CASTLE("Castelo Demoníaco")
}

/**
 * Passive bonuses aggregated from equipped Title + Normal Class + Hidden Class + up to 2 Runes.
 * Applied directly in StrArmFormulas, WorkoutEngine, and ErgaSeViewModel.
 */
data class BuildBonuses(
    val loadPct: Double = 0.0,
    val restCutSec: Int = 0,
    val fatigueCutPct: Double = 0.0,
    val xpPct: Double = 0.0,
    val goldPct: Double = 0.0,
    val dropPct: Double = 0.0,
    val bossDmgPct: Double = 0.0,
    val isoBonusSec: Int = 0,
    val carryDistBonusM: Int = 0,
    val shadowXpPct: Double = 0.0,
    val extraShadowSlot: Int = 0,
    val penaltyShieldPct: Double = 0.0,
    val flatMana: Int = 0,
    val flatStats: Map<StatKey, Int> = emptyMap()
) {
    operator fun plus(other: BuildBonuses): BuildBonuses {
        val mergedStats = mutableMapOf<StatKey, Int>()
        StatKey.entries.forEach { k ->
            val v = (flatStats[k] ?: 0) + (other.flatStats[k] ?: 0)
            if (v != 0) mergedStats[k] = v
        }
        return BuildBonuses(
            loadPct = loadPct + other.loadPct,
            restCutSec = restCutSec + other.restCutSec,
            fatigueCutPct = fatigueCutPct + other.fatigueCutPct,
            xpPct = xpPct + other.xpPct,
            goldPct = goldPct + other.goldPct,
            dropPct = dropPct + other.dropPct,
            bossDmgPct = bossDmgPct + other.bossDmgPct,
            isoBonusSec = isoBonusSec + other.isoBonusSec,
            carryDistBonusM = carryDistBonusM + other.carryDistBonusM,
            shadowXpPct = shadowXpPct + other.shadowXpPct,
            extraShadowSlot = extraShadowSlot + other.extraShadowSlot,
            penaltyShieldPct = (penaltyShieldPct + other.penaltyShieldPct).coerceAtMost(50.0),
            flatMana = flatMana + other.flatMana,
            flatStats = mergedStats
        )
    }

    fun shortSummary(): String {
        val parts = mutableListOf<String>()
        if (flatMana > 0) parts.add("+$flatMana Mana")
        if (loadPct > 0) parts.add("+${loadPct.roundToInt()}% carga")
        if (restCutSec > 0) parts.add("-${restCutSec}s desc")
        if (fatigueCutPct > 0) parts.add("-${fatigueCutPct.roundToInt()}% fadiga")
        if (xpPct > 0) parts.add("+${xpPct.roundToInt()}% XP")
        if (goldPct > 0) parts.add("+${goldPct.roundToInt()}% Ouro")
        if (dropPct > 0) parts.add("+${dropPct.roundToInt()}% drop")
        if (bossDmgPct > 0) parts.add("+${bossDmgPct.roundToInt()}% Boss")
        if (isoBonusSec > 0) parts.add("+${isoBonusSec}s iso")
        if (carryDistBonusM > 0) parts.add("+${carryDistBonusM}m transp.")
        if (shadowXpPct > 0) parts.add("+${shadowXpPct.roundToInt()}% XP sombras")
        if (extraShadowSlot > 0) parts.add("+$extraShadowSlot slot sombra")
        if (penaltyShieldPct > 0) parts.add("-${penaltyShieldPct.roundToInt()}% vol. penal.")
        return parts.joinToString(" · ").ifEmpty { "Sem bônus passivo" }
    }
}

data class NormalClassDef(
    val id: String,
    val name: String,
    val minPoints: Int,
    val specialtyLabel: String,
    val desc: String,
    val bonuses: BuildBonuses,
    val primaryWeights: Map<StatKey, Int>
)

data class HiddenClassDef(
    val id: String,
    val name: String,
    val pullLabel: String,
    val desc: String,
    val bonuses: BuildBonuses
)

data class RuneDef(
    val id: String,
    val name: String,
    val rarity: ItemRarity,
    val price: Int,
    val desc: String,
    val bonuses: BuildBonuses
) {
    val sellPrice: Int get() = (price * 0.5).roundToInt().coerceAtLeast(15)
}

data class ClassTrialRound(
    val index: Int,
    val phase: String, // "STRENGTH" or "ENDURANCE"
    val title: String,
    val detail: String,
    val exerciseKey: String,
    val pointsReward: Int,
    val strPull: Int,
    val endPull: Int,
    val classTags: List<String>
)

data class ActiveClassTrial(
    val startedAtMs: Long,
    val deadlineMs: Long, // 20 min continuous (no pause)
    val currentRoundIdx: Int = 0,
    val rounds: List<ClassTrialRound> = emptyList(),
    val earnedPoints: Int = 0,
    val maxPoints: Int = 100,
    val strPoints: Int = 0,
    val endPoints: Int = 0,
    val classScores: Map<String, Int> = emptyMap(),
    val isHiddenTrial: Boolean = false,
    val hiddenTargetId: String? = null,
    val trialKind: String = "normal", // "normal", "necromancer", "monarch"
    val passThresholdPct: Int = 50
) {
    fun toMap(): Map<String, Any> = mapOf(
        "startedAtMs" to startedAtMs,
        "deadlineMs" to deadlineMs,
        "currentRoundIdx" to currentRoundIdx.toLong(),
        "earnedPoints" to earnedPoints.toLong(),
        "maxPoints" to maxPoints.toLong(),
        "strPoints" to strPoints.toLong(),
        "endPoints" to endPoints.toLong(),
        "classScores" to classScores.mapValues { it.value.toLong() },
        "isHiddenTrial" to isHiddenTrial,
        "hiddenTargetId" to (hiddenTargetId ?: ""),
        "trialKind" to trialKind,
        "passThresholdPct" to passThresholdPct.toLong(),
        "rounds" to rounds.map { r ->
            mapOf(
                "index" to r.index.toLong(),
                "phase" to r.phase,
                "title" to r.title,
                "detail" to r.detail,
                "exerciseKey" to r.exerciseKey,
                "pointsReward" to r.pointsReward.toLong(),
                "strPull" to r.strPull.toLong(),
                "endPull" to r.endPull.toLong(),
                "classTags" to r.classTags
            )
        }
    )

    companion object {
        fun fromRawMap(raw: Map<*, *>?): ActiveClassTrial? {
            if (raw == null) return null
            val started = (raw["startedAtMs"] as? Number)?.toLong() ?: return null
            val deadline = (raw["deadlineMs"] as? Number)?.toLong() ?: return null
            val rawRounds = (raw["rounds"] as? List<*>)?.mapNotNull { entry ->
                val m = entry as? Map<*, *> ?: return@mapNotNull null
                ClassTrialRound(
                    index = (m["index"] as? Number)?.toInt() ?: 0,
                    phase = m["phase"] as? String ?: "STRENGTH",
                    title = m["title"] as? String ?: "",
                    detail = m["detail"] as? String ?: "",
                    exerciseKey = m["exerciseKey"] as? String ?: "pushup",
                    pointsReward = (m["pointsReward"] as? Number)?.toInt() ?: 10,
                    strPull = (m["strPull"] as? Number)?.toInt() ?: 0,
                    endPull = (m["endPull"] as? Number)?.toInt() ?: 0,
                    classTags = (m["classTags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                )
            }.orEmpty()
            if (rawRounds.isEmpty()) return null
            val scores = (raw["classScores"] as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
                val key = k as? String ?: return@mapNotNull null
                val num = (v as? Number)?.toInt() ?: return@mapNotNull null
                key to num
            }?.toMap().orEmpty()
            val isHidden = raw["isHiddenTrial"] as? Boolean ?: false
            return ActiveClassTrial(
                startedAtMs = started,
                deadlineMs = deadline,
                currentRoundIdx = ((raw["currentRoundIdx"] as? Number)?.toInt() ?: 0).coerceIn(0, rawRounds.size),
                rounds = rawRounds,
                earnedPoints = ((raw["earnedPoints"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                maxPoints = ((raw["maxPoints"] as? Number)?.toInt() ?: 100).coerceAtLeast(1),
                strPoints = ((raw["strPoints"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                endPoints = ((raw["endPoints"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                classScores = scores,
                isHiddenTrial = isHidden,
                hiddenTargetId = (raw["hiddenTargetId"] as? String)?.takeIf { it.isNotBlank() },
                trialKind = (raw["trialKind"] as? String)?.takeIf { it.isNotBlank() } ?: if (isHidden) "necromancer" else "normal",
                passThresholdPct = ((raw["passThresholdPct"] as? Number)?.toInt() ?: if (isHidden) 85 else 50).coerceIn(50, 100)
            )
        }
    }
}

data class LootDropResult(
    val itemName: String,
    val rarity: ItemRarity,
    val isConsumable: Boolean,
    val isRune: Boolean,
    val itemId: String,
    val alreadyOwnedGoldBonus: Int = 0
)

object ClassRuneSystem {
    const val CLASS_TRIAL_DURATION_MS = 20L * 60L * 1000L // 20 min continuous (Lv.40 Normal)
    const val HIDDEN_TRIAL_DURATION_MS = 30L * 60L * 1000L // 30 min continuous (Lv.50 Necromante & Lv.100 Monarca)
    const val NECROMANCER_TRIAL_DURATION_MS = 30L * 60L * 1000L
    const val MONARCH_TRIAL_DURATION_MS = 30L * 60L * 1000L
    const val CLASS_TRIAL_COOLDOWN_MS = 60L * 60L * 1000L // 1 hour after penalty completion
    const val NORMAL_CLASS_UNLOCK_LEVEL = 40
    const val HIDDEN_CLASS_FALLBACK_LEVEL = 50 // Necromante trial if <100% at Lv.40
    const val MONARCH_EVOLUTION_LEVEL = 100 // Upgrade from Necromante -> Monarca das Sombras
    const val MAX_EQUIPPED_RUNES = 2

    // Mana & Shadow balanced limits
    const val BASE_NECROMANCER_MANA = 40
    const val MONARCH_BONUS_MANA = 60
    const val MANA_PER_STAT_POINT = 10
    const val SHADOW_USE_MANA_COST = 20
    const val PRE_MANA_DAILY_SHADOW_USES = 2
    const val MANA_REGEN_AMOUNT = 10
    const val MANA_REGEN_INTERVAL_MS = 30L * 60L * 1000L // +10 Mana every 30 min
    const val SHADOW_MAX_LEVEL = 25

    // Portal cooldown & balanced consumable caps
    const val PORTAL_COOLDOWN_MS = 60L * 60L * 1000L // 1 hour default cooldown
    const val PORTAL_ACCEL_REDUCTION_MS = 30L * 60L * 1000L // -30 min per Acelerador
    const val MAX_PORTAL_ACCEL_USES_PER_DAY = 3
    const val MAX_RIFT_KEY_USES_PER_DAY = 2

    // Exact 6 normal classes (ascending Lv. 40 point thresholds: easiest -> hardest)
    val NORMAL_CLASSES = listOf(
        NormalClassDef(
            id = "healer",
            name = "Curandeiro",
            minPoints = 50,
            specialtyLabel = "VIT + INT/SEN · Recuperação",
            desc = "-15% fadiga acumulada, -10% volume na Penalidade, +10% XP e +3 VIT/+2 INT.",
            bonuses = BuildBonuses(
                fatigueCutPct = 15.0,
                penaltyShieldPct = 10.0,
                xpPct = 10.0,
                flatStats = mapOf(StatKey.VIT to 3, StatKey.INT to 2)
            ),
            primaryWeights = mapOf(StatKey.VIT to 2, StatKey.INT to 2, StatKey.SEN to 1)
        ),
        NormalClassDef(
            id = "tank",
            name = "Tanque",
            minPoints = 62,
            specialtyLabel = "VIT + FOR · Resistência & Carga",
            desc = "-12% fadiga, +6% carga, +10m transporte e +5 VIT/+3 FOR.",
            bonuses = BuildBonuses(
                fatigueCutPct = 12.0,
                loadPct = 6.0,
                carryDistBonusM = 10,
                flatStats = mapOf(StatKey.VIT to 5, StatKey.FOR to 3)
            ),
            primaryWeights = mapOf(StatKey.VIT to 3, StatKey.FOR to 2)
        ),
        NormalClassDef(
            id = "ranger",
            name = "Atirador",
            minPoints = 72,
            specialtyLabel = "AGI + INT · Precisão & Drop",
            desc = "-8s descanso, +8% chance de drop, +8% Ouro e +4 AGI/+3 SEN.",
            bonuses = BuildBonuses(
                restCutSec = 8,
                dropPct = 8.0,
                goldPct = 8.0,
                flatStats = mapOf(StatKey.AGI to 4, StatKey.SEN to 3)
            ),
            primaryWeights = mapOf(StatKey.AGI to 2, StatKey.INT to 2, StatKey.SEN to 1)
        ),
        NormalClassDef(
            id = "fighter",
            name = "Lutador",
            minPoints = 82,
            specialtyLabel = "FOR + AGI · Combate Completo",
            desc = "+8% carga, +12% dano no Boss, -5s descanso e +5 FOR/+3 AGI.",
            bonuses = BuildBonuses(
                loadPct = 8.0,
                bossDmgPct = 12.0,
                restCutSec = 5,
                flatStats = mapOf(StatKey.FOR to 5, StatKey.AGI to 3)
            ),
            primaryWeights = mapOf(StatKey.FOR to 3, StatKey.AGI to 2)
        ),
        NormalClassDef(
            id = "mage",
            name = "Mago",
            minPoints = 90,
            specialtyLabel = "INT + SEN · Domínio do Sistema",
            desc = "+15% XP, +15% Ouro, +10s isometria e +6 INT/+4 SEN.",
            bonuses = BuildBonuses(
                xpPct = 15.0,
                goldPct = 15.0,
                isoBonusSec = 10,
                flatStats = mapOf(StatKey.INT to 6, StatKey.SEN to 4)
            ),
            primaryWeights = mapOf(StatKey.INT to 3, StatKey.SEN to 2)
        ),
        NormalClassDef(
            id = "assassin",
            name = "Assassino",
            minPoints = 95,
            specialtyLabel = "AGI + SEN · Velocidade & Crítico",
            desc = "-15s descanso, +18% dano no Boss, +10% drop e +6 AGI/+5 SEN.",
            bonuses = BuildBonuses(
                restCutSec = 15,
                bossDmgPct = 18.0,
                dropPct = 10.0,
                flatStats = mapOf(StatKey.AGI to 6, StatKey.SEN to 5)
            ),
            primaryWeights = mapOf(StatKey.AGI to 3, StatKey.SEN to 2)
        )
    )

    // Exact 2 exclusive/hidden classes: Monarca das Sombras is the Lv.100 EVOLUTION of Necromante
    val HIDDEN_CLASSES = listOf(
        HiddenClassDef(
            id = "necromancer",
            name = "Necromante",
            pullLabel = "Classe Oculta (100% Nv.40 ou Prova 30m Nv.50)",
            desc = "Desbloqueia o atributo roxo MANA (+40 Mana Máx), +35% XP de Sombras, -10% fadiga e +5 INT/+4 VIT.",
            bonuses = BuildBonuses(
                shadowXpPct = 35.0,
                fatigueCutPct = 10.0,
                flatStats = mapOf(StatKey.INT to 5, StatKey.VIT to 4)
            )
        ),
        HiddenClassDef(
            id = "shadow_monarch",
            name = "Monarca das Sombras",
            pullLabel = "Evolução do Necromante (Prova 30m Nv.100)",
            desc = "Evolução suprema: +3 em TODOS os atributos, foco em Mana (+60 Mana Máx extra), +25% Boss, +10% carga, +40% XP de Sombras e +12% Ouro.",
            bonuses = BuildBonuses(
                bossDmgPct = 25.0,
                loadPct = 10.0,
                shadowXpPct = 40.0,
                goldPct = 12.0,
                flatMana = MONARCH_BONUS_MANA,
                flatStats = mapOf(
                    StatKey.FOR to 3,
                    StatKey.AGI to 3,
                    StatKey.VIT to 3,
                    StatKey.SEN to 3,
                    StatKey.INT to 3
                )
            )
        )
    )

    // Exact 6 Runes (2 equippable slots simultaneously)
    val RUNES = listOf(
        RuneDef(
            id = "rune_stealth",
            name = "Furtividade",
            rarity = ItemRarity.RARE,
            price = 320,
            desc = "-15% fadiga e +10% chance de drop em Portais e Castelo.",
            bonuses = BuildBonuses(fatigueCutPct = 15.0, dropPct = 10.0, flatStats = mapOf(StatKey.AGI to 2))
        ),
        RuneDef(
            id = "rune_bloodlust",
            name = "Sede de Sangue",
            rarity = ItemRarity.EPIC,
            price = 520,
            desc = "+15% dano no Boss e +6% carga em exercícios de força.",
            bonuses = BuildBonuses(bossDmgPct = 15.0, loadPct = 6.0, flatStats = mapOf(StatKey.FOR to 3))
        ),
        RuneDef(
            id = "rune_sprint",
            name = "Corrida",
            rarity = ItemRarity.COMMON,
            price = 210,
            desc = "-12s descanso entre séries e +10m nos transportes/corridas.",
            bonuses = BuildBonuses(restCutSec = 12, carryDistBonusM = 10, flatStats = mapOf(StatKey.AGI to 2))
        ),
        RuneDef(
            id = "rune_rulers_authority",
            name = "Autoridade do Governante",
            rarity = ItemRarity.LEGENDARY,
            price = 880,
            desc = "+12% XP, +15% Ouro e +10s de estabilidade/isometria.",
            bonuses = BuildBonuses(
                xpPct = 12.0,
                goldPct = 15.0,
                isoBonusSec = 10,
                flatStats = mapOf(StatKey.INT to 3, StatKey.SEN to 2)
            )
        ),
        RuneDef(
            id = "rune_vital_strike",
            name = "Golpe Vital",
            rarity = ItemRarity.RARE,
            price = 390,
            desc = "+12% dano no Boss e +5% carga de trabalho.",
            bonuses = BuildBonuses(bossDmgPct = 12.0, loadPct = 5.0, flatStats = mapOf(StatKey.FOR to 2, StatKey.SEN to 2))
        ),
        RuneDef(
            id = "rune_shadow_exchange",
            name = "Troca de Sombra",
            rarity = ItemRarity.EPIC,
            price = 640,
            desc = "+25% XP de Sombras, -8s descanso e -12% volume na Penalidade.",
            bonuses = BuildBonuses(
                shadowXpPct = 25.0,
                restCutSec = 8,
                penaltyShieldPct = 12.0,
                flatStats = mapOf(StatKey.AGI to 2, StatKey.VIT to 2)
            )
        )
    )

    // Legacy title ID migration so existing saves never lose their unlocked title
    fun migrateLegacyTitleId(rawId: String?): String? = when (rawId) {
        "title_wolf" -> "title_wolf_slayer"
        "title_slayer", "title_castle_conqueror" -> "title_adversity"
        "title_monarch" -> "title_demon_hunter"
        else -> rawId
    }

    fun findNormalClass(id: String?): NormalClassDef? =
        id?.let { key -> NORMAL_CLASSES.firstOrNull { it.id == key } }

    fun findHiddenClass(id: String?): HiddenClassDef? =
        id?.let { key -> HIDDEN_CLASSES.firstOrNull { it.id == key } }

    fun findRune(id: String?): RuneDef? =
        id?.let { key -> RUNES.firstOrNull { it.id == key } }

    fun getTitleBonuses(titleId: String?): BuildBonuses = when (migrateLegacyTitleId(titleId)) {
        "title_wolf_slayer" -> BuildBonuses(
            bossDmgPct = 8.0,
            dropPct = 4.0,
            flatStats = mapOf(StatKey.AGI to 3, StatKey.SEN to 2)
        )
        "title_adversity" -> BuildBonuses(
            fatigueCutPct = 10.0,
            xpPct = 8.0,
            penaltyShieldPct = 15.0,
            flatStats = mapOf(StatKey.VIT to 6, StatKey.FOR to 4)
        )
        "title_demon_hunter" -> BuildBonuses(
            bossDmgPct = 15.0,
            goldPct = 12.0,
            dropPct = 8.0,
            flatStats = mapOf(StatKey.FOR to 8, StatKey.INT to 6, StatKey.SEN to 4)
        )
        else -> BuildBonuses()
    }

    fun computeActiveBuildBonuses(state: PlayerGameState): BuildBonuses {
        var total = BuildBonuses()
        total += getTitleBonuses(state.equipped.title)
        findNormalClass(state.strArm.activeNormalClass)?.let { total += it.bonuses }
        findHiddenClass(state.strArm.activeHiddenClass)?.let { total += it.bonuses }
        state.strArm.equippedRunes.take(MAX_EQUIPPED_RUNES).forEach { rid ->
            findRune(rid)?.let { total += it.bonuses }
        }
        return total
    }

    fun hasNecromancer(state: PlayerGameState): Boolean =
        "necromancer" in state.strArm.unlockedClasses ||
            "shadow_monarch" in state.strArm.unlockedClasses ||
            state.strArm.hiddenClassCompleted

    fun hasMonarch(state: PlayerGameState): Boolean =
        "shadow_monarch" in state.strArm.unlockedClasses || state.strArm.monarchEvolved

    fun isManaUnlocked(state: PlayerGameState): Boolean =
        hasNecromancer(state) || hasMonarch(state)

    fun getMaxMana(state: PlayerGameState): Int {
        if (!isManaUnlocked(state)) return 0
        val monarchFlat = if (hasMonarch(state) && state.strArm.activeHiddenClass != "shadow_monarch") {
            MONARCH_BONUS_MANA
        } else 0
        val bonusMana = computeActiveBuildBonuses(state).flatMana
        return (BASE_NECROMANCER_MANA + monarchFlat + bonusMana + state.strArm.manaStat * MANA_PER_STAT_POINT)
            .coerceIn(BASE_NECROMANCER_MANA, 9999)
    }

    fun getEffectiveCurrentMana(state: PlayerGameState, nowMs: Long = System.currentTimeMillis()): Int {
        val maxMana = getMaxMana(state)
        if (maxMana <= 0) return 0
        val last = state.strArm.manaLastRegenMs
        if (last <= 0L) return state.strArm.manaCurrent.coerceIn(0, maxMana)
        val ticks = ((nowMs - last).coerceAtLeast(0L) / MANA_REGEN_INTERVAL_MS).toInt()
        return (state.strArm.manaCurrent + ticks * MANA_REGEN_AMOUNT).coerceIn(0, maxMana)
    }

    fun getNextManaRegenSeconds(state: PlayerGameState, nowMs: Long): Int {
        val maxMana = getMaxMana(state)
        if (maxMana <= 0) return 0
        if (getEffectiveCurrentMana(state, nowMs) >= maxMana) return 0
        val last = state.strArm.manaLastRegenMs.takeIf { it > 0L } ?: nowMs
        val elapsed = (nowMs - last).coerceAtLeast(0L) % MANA_REGEN_INTERVAL_MS
        val remMs = (MANA_REGEN_INTERVAL_MS - elapsed).coerceAtLeast(0L)
        return kotlin.math.ceil(remMs / 1000.0).toInt()
    }

    const val MAX_SHADOW_SLOTS = 9

    data class ShadowSlotMilestone(
        val slotNumber: Int,
        val title: String,
        val requirementLabel: String,
        val checkProgress: (PlayerGameState) -> Pair<Boolean, String>
    )

    /**
     * 9 strictly sequential Shadow Slots (1..9).
     * Players CANNOT skip steps: Slot N requires Necromante AND Slot N-1 unlocked.
     */
    val SHADOW_SLOT_MILESTONES: List<ShadowSlotMilestone> = listOf(
        ShadowSlotMilestone(1, "1º Slot · Despertar", "Obter a classe Necromante (ou Monarca)") { s ->
            val ok = hasNecromancer(s)
            ok to if (ok) "Necromante ativo" else "Requer Necromante"
        },
        ShadowSlotMilestone(2, "2º Slot · Fendas", "Concluir 2 Portais (Azul ou Vermelho)") { s ->
            val done = s.portalRotation + s.redPortalRotation
            (done >= 2) to "$done/2 portais"
        },
        ShadowSlotMilestone(3, "3º Slot · Domínio", "Alcançar Nível 50") { s ->
            (s.level >= 50) to "Nv.${s.level}/50"
        },
        ShadowSlotMilestone(4, "4º Slot · Sangue", "Concluir 1 Portal Vermelho") { s ->
            (s.redPortalRotation >= 1) to "${s.redPortalRotation}/1 Portal Vermelho"
        },
        ShadowSlotMilestone(5, "5º Slot · Castelo", "Chegar ao Andar 5 do Castelo Demoníaco") { s ->
            (s.castleFloor >= 5) to "Andar ${s.castleFloor}/5"
        },
        ShadowSlotMilestone(6, "6º Slot · Guilda", "Nv. 60 + Progresso no Boss #4+") { s ->
            val ok = s.level >= 60 && s.strArm.guildBossProgressIndex >= 3
            ok to "Nv.${s.level}/60 · Boss ${s.strArm.guildBossProgressIndex}/3"
        },
        ShadowSlotMilestone(7, "7º Slot · Arcano", "Nv. 75 + 5 pontos extras em MANA") { s ->
            val ok = s.level >= 75 && s.strArm.manaStat >= 5
            ok to "Nv.${s.level}/75 · Mana +${s.strArm.manaStat}/5"
        },
        ShadowSlotMilestone(8, "8º Slot · Legião", "Nv. 90 + 10 pontos extras em MANA") { s ->
            val ok = s.level >= 90 && s.strArm.manaStat >= 10
            ok to "Nv.${s.level}/90 · Mana +${s.strArm.manaStat}/10"
        },
        ShadowSlotMilestone(9, "9º Slot · Monarca", "Evoluir para Monarca das Sombras (Nv. 100)") { s ->
            val ok = hasMonarch(s)
            ok to if (ok) "Monarca ativo" else "Requer Monarca (Nv.100)"
        }
    )

    fun getUnlockedShadowSlots(state: PlayerGameState): Int {
        if (!hasNecromancer(state)) return 0
        // Auto-grant Slot 1 upon obtaining Necromante even on legacy saves
        return state.strArm.unlockedShadowSlots.coerceIn(1, MAX_SHADOW_SLOTS)
    }

    fun getNextShadowSlotMilestone(state: PlayerGameState): ShadowSlotMilestone? {
        val current = getUnlockedShadowSlots(state)
        return SHADOW_SLOT_MILESTONES.getOrNull(current)
    }

    fun canUnlockNextShadowSlot(state: PlayerGameState): Boolean {
        if (!hasNecromancer(state)) return false
        val current = getUnlockedShadowSlots(state)
        if (current >= MAX_SHADOW_SLOTS) return false
        val next = SHADOW_SLOT_MILESTONES.getOrNull(current) ?: return false
        return next.checkProgress(state).first
    }

    /**
     * Shadow carry capacity strictly gated behind Necromante and sequential 1..9 slots.
     */
    fun getMaxActiveShadows(state: PlayerGameState): Int {
        if (!hasNecromancer(state)) return 0
        return getUnlockedShadowSlots(state)
    }

    /**
     * Daily limit for invoking companion shadow aid in workouts (0 before Necromante).
     */
    fun getMaxShadowUsesPerDay(state: PlayerGameState): Int {
        if (!hasNecromancer(state)) return 0
        return (3 + getMaxMana(state) / 30).coerceIn(3, 12)
    }

    fun getShadowUsesToday(state: PlayerGameState, todayBr: String): Int =
        if (state.strArm.shadowUsesDateBr == todayBr) state.strArm.shadowUsesToday else 0

    fun getShadowBonusValue(meta: ShadowMeta, lvl: Int): Int =
        meta.baseBonus + lvl.coerceIn(1, SHADOW_MAX_LEVEL) * 2

    fun getShadowAidBonusPct(shadow: ShadowUnit?): Double {
        if (shadow == null) return 0.0
        return (10.0 + shadow.lvl.coerceIn(1, SHADOW_MAX_LEVEL) * 1.2).coerceAtMost(40.0)
    }

    fun getPortalAccelUsesToday(state: PlayerGameState, todayBr: String): Int =
        if (state.strArm.portalAccelUsesDateBr == todayBr) state.strArm.portalAccelUsesToday else 0

    fun getRiftKeyUsesToday(state: PlayerGameState, todayBr: String): Int =
        if (state.strArm.portalAccelUsesDateBr == todayBr) state.strArm.riftKeyUsesToday else 0

    /**
     * Generates Class Change Missions:
     * - "normal" (Lv. 40, 20 min, 10 rounds × 10 pts = 100 pts; 100 pts unlocks Necromante immediately!)
     * - "necromancer" (Lv. 50, 30 min, 12 harder rounds × 10 pts = 120 pts; 85%+ required)
     * - "monarch" (Lv. 100, 30 min, 14 extreme rounds × 10 pts = 140 pts; 90%+ required)
     */
    fun generateClassTrial(
        state: PlayerGameState,
        isHiddenTrial: Boolean = false,
        hiddenTargetId: String? = null,
        trialKind: String = if (isHiddenTrial) "necromancer" else "normal",
        nowMs: Long = System.currentTimeMillis()
    ): ActiveClassTrial {
        val rankIdx = StrArmFormulas.rankIdxFromLevel(state.level)
        val enabled = ExerciseToggle.sanitize(state.strArm.enabledExercises)
            .mapNotNull { ExerciseToggle.fromKey(it) }
        val strPool = enabled.filter { it.isStrength }.ifEmpty {
            listOf(ExerciseToggle.PUSHUP, ExerciseToggle.SQUAT, ExerciseToggle.ROW)
        }
        val endPool = enabled.filter { it.isEndurance }.ifEmpty {
            listOf(ExerciseToggle.JUMPING_JACK, ExerciseToggle.SQUAT, ExerciseToggle.PLANK)
        }

        val roundsPerPhase = when (trialKind) {
            "monarch" -> 7 // 14 rounds total, 30 min extreme
            "necromancer" -> 6 // 12 rounds total, 30 min harder
            else -> 5 // 10 rounds total, 20 min
        }
        val diffBoost = when (trialKind) {
            "monarch" -> 1.38
            "necromancer" -> 1.20
            else -> 1.0
        }
        val scale = (1.0 + rankIdx * 0.14) * diffBoost
        val dbLoad = if (state.equipment.dumbbells) {
            " @ ${StrArmFormulas.formatKg((state.dumbbellKg * 0.7 * diffBoost).coerceAtLeast(6.0))}"
        } else ""
        val minPerRound = if (trialKind == "normal") "2 min" else "~2m10s"

        val rounds = mutableListOf<ClassTrialRound>()
        for (i in 0 until roundsPerPhase) {
            val ex = strPool[i % strPool.size]
            val reps = (10 * scale + i * 2).roundToInt().coerceIn(8, 36)
            val tags = when (ex) {
                ExerciseToggle.PUSHUP -> listOf("fighter", "tank")
                ExerciseToggle.SQUAT -> listOf("tank", "fighter")
                ExerciseToggle.PULLUP -> listOf("fighter", "assassin")
                ExerciseToggle.ROW -> listOf("tank", "mage")
                ExerciseToggle.CARRY -> listOf("tank", "healer")
                ExerciseToggle.LUNGE -> listOf("assassin", "ranger", "fighter")
                else -> listOf("fighter", "tank")
            }
            val title = when (ex) {
                ExerciseToggle.PUSHUP -> "Força ${i + 1}: Flexão Estrita c/ Pausa"
                ExerciseToggle.SQUAT -> "Força ${i + 1}: Agachamento Controlado$dbLoad"
                ExerciseToggle.PULLUP -> "Força ${i + 1}: Barra Fixa / Puxada Estrita"
                ExerciseToggle.ROW -> "Força ${i + 1}: Remada Pesada$dbLoad"
                ExerciseToggle.CARRY -> "Força ${i + 1}: Caminhada com Carga Travada$dbLoad"
                ExerciseToggle.LUNGE -> "Força ${i + 1}: Afundo / Búlgaro Firme$dbLoad"
                else -> "Força ${i + 1}: ${ex.label}"
            }
            val detail = when (ex) {
                ExerciseToggle.CARRY -> "${(25 + rankIdx * 6) + (if (trialKind == "monarch") 20 else if (trialKind == "necromancer") 10 else 0)}m ida e volta · sem pausa longa (meta: $minPerRound)"
                else -> "$reps reps limpas · cadência 2-1-1 (meta: $minPerRound)"
            }
            rounds.add(
                ClassTrialRound(
                    index = i,
                    phase = "STRENGTH",
                    title = title,
                    detail = detail,
                    exerciseKey = ex.key,
                    pointsReward = 10,
                    strPull = 20,
                    endPull = 5,
                    classTags = tags
                )
            )
        }
        for (i in 0 until roundsPerPhase) {
            val ex = endPool[i % endPool.size]
            val sec = ((45 + rankIdx * 8 + i * 5) * diffBoost).roundToInt().coerceIn(45, 130)
            val tags = when (ex) {
                ExerciseToggle.RUN -> listOf("ranger", "assassin")
                ExerciseToggle.JUMPING_JACK -> listOf("assassin", "ranger", "healer")
                ExerciseToggle.PLANK -> listOf("healer", "mage", "tank")
                ExerciseToggle.CARRY -> listOf("tank", "healer")
                ExerciseToggle.SQUAT -> listOf("healer", "tank")
                ExerciseToggle.LUNGE -> listOf("ranger", "fighter")
                else -> listOf("healer", "mage")
            }
            val title = when (ex) {
                ExerciseToggle.RUN -> "Resistência ${i + 1}: Corrida / Shuttle Contínuo"
                ExerciseToggle.JUMPING_JACK -> "Resistência ${i + 1}: Polichinelo Ritmado"
                ExerciseToggle.PLANK -> "Resistência ${i + 1}: Prancha RKC Isométrica"
                ExerciseToggle.CARRY -> "Resistência ${i + 1}: Transporte Contínuo de Fôlego$dbLoad"
                ExerciseToggle.SQUAT -> "Resistência ${i + 1}: Agachamento Contínuo"
                ExerciseToggle.LUNGE -> "Resistência ${i + 1}: Afundo Alternado Contínuo"
                else -> "Resistência ${i + 1}: ${ex.label}"
            }
            val detail = when (ex) {
                ExerciseToggle.RUN -> "${((200 + rankIdx * 50) * diffBoost).roundToInt()}m ritmo firme · sem parar (meta: $minPerRound)"
                ExerciseToggle.PLANK -> "${sec}s contínuos · core travado (meta: $minPerRound)"
                else -> "${sec}s contínuos · RIR ≥ 2 sem pausa (meta: $minPerRound)"
            }
            rounds.add(
                ClassTrialRound(
                    index = roundsPerPhase + i,
                    phase = "ENDURANCE",
                    title = title,
                    detail = detail,
                    exerciseKey = ex.key,
                    pointsReward = 10,
                    strPull = 5,
                    endPull = 20,
                    classTags = tags
                )
            )
        }

        val duration = when (trialKind) {
            "monarch" -> MONARCH_TRIAL_DURATION_MS
            "necromancer" -> NECROMANCER_TRIAL_DURATION_MS
            else -> CLASS_TRIAL_DURATION_MS
        }
        val maxPts = roundsPerPhase * 2 * 10
        val passPct = when (trialKind) {
            "monarch" -> 90
            "necromancer" -> 85
            else -> 50
        }
        return ActiveClassTrial(
            startedAtMs = nowMs,
            deadlineMs = nowMs + duration,
            currentRoundIdx = 0,
            rounds = rounds,
            earnedPoints = 0,
            maxPoints = maxPts,
            strPoints = 0,
            endPoints = 0,
            classScores = emptyMap(),
            isHiddenTrial = trialKind != "normal",
            hiddenTargetId = hiddenTargetId ?: when (trialKind) {
                "monarch" -> "shadow_monarch"
                "necromancer" -> "necromancer"
                else -> null
            },
            trialKind = trialKind,
            passThresholdPct = passPct
        )
    }

    /**
     * Exact drop probability (%) by source, Rank (0=E..5=S), and Demon Castle floor.
     * - Daily Mission: ALWAYS 0%
     * - Penalty Zone: small (3%..15% scaling with Rank)
     * - Blue Portal: moderate (18%..43%)
     * - Red Portal: clearly easier than Blue (38%..68%)
     * - Demon Castle: scales strongly with floor (22%..75%)
     */
    fun getBaseDropChancePct(
        source: LootSource,
        rankIdx: Int,
        castleFloor: Int = 1,
        dropBonusPct: Double = 0.0
    ): Double {
        if (source == LootSource.DAILY) return 0.0
        val r = rankIdx.coerceIn(0, 5)
        val f = castleFloor.coerceIn(1, 100)
        val base = when (source) {
            LootSource.DAILY -> 0.0
            LootSource.PENALTY -> when (r) {
                0 -> 3.0
                1 -> 5.0
                2 -> 7.0
                3 -> 9.0
                4 -> 12.0
                else -> 15.0
            }
            LootSource.BLUE_PORTAL -> 18.0 + r * 5.0
            LootSource.RED_PORTAL -> 38.0 + r * 6.0
            LootSource.CASTLE -> 22.0 + (f * 0.53)
        }
        val bonusScale = if (source == LootSource.PENALTY) dropBonusPct * 0.25 else dropBonusPct
        return (base + bonusScale).coerceIn(0.0, if (source == LootSource.PENALTY) 22.0 else 90.0)
    }

    /**
     * Computes rarity weights shifted upward by Rank / Red Portal / Demon Castle floor.
     * Worse items are always much easier to obtain than rarer items.
     */
    fun getRarityOddsPct(
        source: LootSource,
        rankIdx: Int,
        castleFloor: Int = 1
    ): Map<ItemRarity, Int> {
        val r = rankIdx.coerceIn(0, 5)
        val f = castleFloor.coerceIn(1, 100)
        val redBoost = if (source == LootSource.RED_PORTAL) 10 else 0
        val castleFloorBoost = if (source == LootSource.CASTLE) (f / 4) else 0
        val penaltyNerf = if (source == LootSource.PENALTY) -12 else 0

        val wCommon = max(18, 72 - r * 5 - redBoost - castleFloorBoost / 2 - penaltyNerf).toDouble()
        val wRare = max(8, 22 + r * 3 + redBoost / 2 + castleFloorBoost / 3).toDouble()
        val wEpic = max(2, 5 + r * 2 + redBoost / 3 + castleFloorBoost / 4).toDouble()
        val wLeg = max(1, 1 + (if (r >= 3) r - 2 else 0) + (if (source == LootSource.RED_PORTAL && r >= 2) 1 else 0) + f / 35).toDouble()

        val sum = wCommon + wRare + wEpic + wLeg
        val cPct = (wCommon / sum * 100).roundToInt()
        val rPct = (wRare / sum * 100).roundToInt()
        val ePct = (wEpic / sum * 100).roundToInt()
        val lPct = max(1, 100 - cPct - rPct - ePct)
        return mapOf(
            ItemRarity.COMMON to cPct,
            ItemRarity.RARE to rPct,
            ItemRarity.EPIC to ePct,
            ItemRarity.LEGENDARY to lPct
        )
    }

    fun formatDropSummary(source: LootSource, rankIdx: Int, castleFloor: Int = 1, dropBonusPct: Double = 0.0): String {
        if (source == LootSource.DAILY) return "Drops de item: 0% (Diária não dropa itens)"
        val chance = getBaseDropChancePct(source, rankIdx, castleFloor, dropBonusPct).roundToInt()
        val odds = getRarityOddsPct(source, rankIdx, castleFloor)
        return "Drop: $chance% (Com ${odds[ItemRarity.COMMON]}% · Raro ${odds[ItemRarity.RARE]}% · Épico ${odds[ItemRarity.EPIC]}% · Lend ${odds[ItemRarity.LEGENDARY]}%)"
    }

    /**
     * Rolls a loot drop from Consumables + Equipment + Runes using rarity weighting.
     * Returns null when the roll misses OR for LootSource.DAILY.
     */
    fun rollLootDrop(
        source: LootSource,
        rankIdx: Int,
        castleFloor: Int = 1,
        dropBonusPct: Double = 0.0,
        ownedInventory: List<String> = emptyList(),
        ownedRunes: List<String> = emptyList(),
        rng: Random = Random.Default
    ): LootDropResult? {
        if (source == LootSource.DAILY) return null
        val chance = getBaseDropChancePct(source, rankIdx, castleFloor, dropBonusPct)
        if (rng.nextDouble() * 100.0 >= chance) return null

        val odds = getRarityOddsPct(source, rankIdx, castleFloor)
        val roll = rng.nextInt(100)
        val cCut = odds[ItemRarity.COMMON] ?: 70
        val rCut = cCut + (odds[ItemRarity.RARE] ?: 20)
        val eCut = rCut + (odds[ItemRarity.EPIC] ?: 8)
        val pickedRarity = when {
            roll < cCut -> ItemRarity.COMMON
            roll < rCut -> ItemRarity.RARE
            roll < eCut -> ItemRarity.EPIC
            else -> ItemRarity.LEGENDARY
        }

        // Candidate pool: consumables + equipment (excluding titles) + runes of the rolled rarity
        val consumablePool = GameCatalog.CATALOG_ITEMS.filter { it.category == "consumable" && it.rarity == pickedRarity }
        val gearPool = GameCatalog.ALL_GEAR.filter { it.category == "equipment" && it.rarity == pickedRarity }
        val runePool = RUNES.filter { it.rarity == pickedRarity }

        val bucketRoll = rng.nextInt(100)
        val pickRune = runePool.isNotEmpty() && bucketRoll < 18
        val pickGear = !pickRune && gearPool.isNotEmpty() && bucketRoll < 60

        return when {
            pickRune -> {
                val r = runePool.random(rng)
                val dupGold = if (r.id in ownedRunes) r.sellPrice else 0
                LootDropResult(r.name, r.rarity, isConsumable = false, isRune = true, itemId = r.id, alreadyOwnedGoldBonus = dupGold)
            }
            pickGear -> {
                val g = gearPool.random(rng)
                val dupGold = if (g.id in ownedInventory) g.sellPrice else 0
                LootDropResult(g.name, g.rarity, isConsumable = false, isRune = false, itemId = g.id, alreadyOwnedGoldBonus = dupGold)
            }
            consumablePool.isNotEmpty() -> {
                val c = consumablePool.random(rng)
                LootDropResult(c.name, c.rarity, isConsumable = true, isRune = false, itemId = c.id)
            }
            gearPool.isNotEmpty() -> {
                val g = gearPool.random(rng)
                val dupGold = if (g.id in ownedInventory) g.sellPrice else 0
                LootDropResult(g.name, g.rarity, isConsumable = false, isRune = false, itemId = g.id, alreadyOwnedGoldBonus = dupGold)
            }
            else -> {
                val fallback = GameCatalog.CATALOG_ITEMS.first { it.category == "consumable" }
                LootDropResult(fallback.name, fallback.rarity, isConsumable = true, isRune = false, itemId = fallback.id)
            }
        }
    }
}
