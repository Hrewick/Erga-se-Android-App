package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MainTab {
    DAILY,
    STATUS,
    PORTALS,
    GUILD,
    SHOP
}

enum class StatKey(val label: String, val desc: String) {
    FOR("FOR", "Força · Carga, Empurrão & Dano Boss"),
    AGI("AGI", "Agilidade · -Descanso, Estabilidade & Transporte"),
    VIT("VIT", "Vitalidade · -Fadiga, +Volume & Resistência de Carga"),
    SEN("SEN", "Sentidos · +Isometria, Controle & XP"),
    INT("INT", "Inteligência · +Ouro, +XP & Alerta Deload")
}

enum class EquipSlot(val label: String) {
    WEAPON("ARMA"),
    ARMOR("ARMADURA"),
    ACCESSORY("ACESSÓRIO"),
    TITLE("TÍTULO")
}

enum class ConsumableId {
    POTION,
    PURIFIED_WATER,
    MANA_STONE,
    CRYSTAL_SHARD,
    PORTAL_ACCELERATOR,
    RIFT_KEY,
    ELIXIR_OF_LIFE;

    val key: String
        get() = name.lowercase()
}

enum class PenaltySeverity(val key: String, val label: String, val mult: Double) {
    LIGHT("light", "Leve", 1.0),
    MODERATE("moderate", "Moderada", 1.3),
    SEVERE("severe", "Severa", 1.6);

    companion object {
        fun fromKey(raw: String?): PenaltySeverity =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: MODERATE
    }
}

enum class EndurancePreference(val key: String, val label: String) {
    CARRY("carry", "Transporte de Carga"),
    ISOMETRIC("isometric", "Isometrias / Core"),
    RUNNING("running", "Corrida"),
    DUMBBELL_ENDURANCE("dumbbell_endurance", "Resistência c/ Carga"),
    CALISTHENICS("calisthenics", "Calistenia");

    companion object {
        fun fromKey(raw: String?): EndurancePreference =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: CARRY
    }
}

enum class LocomotionPreference(val key: String, val label: String) {
    WALK("walk", "Caminhada"),
    RUN("run", "Corrida"),
    BIKE("bike", "Bike"),
    CIRCUIT("circuit", "Circuito Leve");

    companion object {
        fun fromKey(raw: String?): LocomotionPreference =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: WALK
    }
}

data class StrArmTrainingState(
    val schemaVersion: Int = 1,
    val bodyWeightKg: Double = 75.0,
    val mesoWeek: Int = 1,
    val sessionsInWeek: Int = 0,
    val rpeTarget: Double = 7.0,
    val fatigueAccum: Double = 0.0,
    val enduranceBonusMeters: Int = 0,
    val enduranceBonusSec: Int = 0,
    val penaltySeverity: PenaltySeverity = PenaltySeverity.MODERATE,
    val endurancePref: EndurancePreference = EndurancePreference.CARRY,
    val locomotionPref: LocomotionPreference = LocomotionPreference.WALK,
    val nextSessionRecovery: Boolean = false,
    val recoveryUntilMs: Long = 0L,
    val heldXpBonus: Int = 0,
    val heldPoints: Int = 0,
    val anchorLoads: Map<String, Double> = mapOf(
        "push" to 40.0,
        "pull" to 40.0,
        "squat" to 60.0,
        "hinge" to 70.0,
        "accessory" to 12.0
    ),
    val enabledExercises: Set<String> = ExerciseToggle.DEFAULT_KEYS,
    val penaltyChecks: List<Boolean> = listOf(false, false, false),
    val unlockedClasses: List<String> = emptyList(),
    val activeNormalClass: String? = null,
    val activeHiddenClass: String? = null,
    val hiddenClassUnlocked: Boolean = false,
    val hiddenClassCompleted: Boolean = false,
    val hiddenClassSuggestedId: String? = null,
    val pendingClassTrialPenalty: Boolean = false,
    val classTrialCooldownUntilMs: Long = 0L,
    val activeClassTrial: ActiveClassTrial? = null,
    val ownedRunes: List<String> = emptyList(),
    val equippedRunes: List<String> = emptyList(),
    // Mana extra attribute (unlocked with Necromante / Monarca das Sombras)
    val manaStat: Int = 0,
    val manaCurrent: Int = 0,
    val manaLastRegenMs: Long = 0L,
    val monarchEvolved: Boolean = false,
    // Shadow companion & balanced daily use tracking
    val activeCompanionShadowId: String? = null,
    val shadowAidActive: Boolean = false,
    val shadowUsesDateBr: String = "",
    val shadowUsesToday: Int = 0,
    val unlockedShadowSlots: Int = 0,
    // Ordered Guild Boss progression (0..19 across 20 canonical bosses)
    val guildBossProgressIndex: Int = 0,
    // Daily limits for portal cooldown consumables
    val portalAccelUsesDateBr: String = "",
    val portalAccelUsesToday: Int = 0,
    val riftKeyUsesToday: Int = 0,
    // Public Hunter Card customization
    val selectedFrameId: String = ProfileCustomization.DEFAULT_FRAME_ID,
    val selectedBannerId: String = ProfileCustomization.DEFAULT_BANNER_ID,
    val bioQuoteId: String = ProfileCustomization.DEFAULT_BIO_ID
) {
    fun toMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "schemaVersion" to schemaVersion.toLong(),
            "bodyWeightKg" to bodyWeightKg.coerceIn(35.0, 220.0),
            "mesoWeek" to mesoWeek.coerceIn(1, 4).toLong(),
            "sessionsInWeek" to sessionsInWeek.coerceIn(0, 6).toLong(),
            "rpeTarget" to rpeTarget.coerceIn(6.5, 9.0),
            "fatigueAccum" to fatigueAccum.coerceIn(0.0, 100.0),
            "enduranceBonusMeters" to enduranceBonusMeters.coerceIn(0, 60).toLong(),
            "enduranceBonusSec" to enduranceBonusSec.coerceIn(0, 45).toLong(),
            "penaltySeverity" to penaltySeverity.key,
            "endurancePref" to endurancePref.key,
            "locomotionPref" to locomotionPref.key,
            "nextSessionRecovery" to nextSessionRecovery,
            "recoveryUntilMs" to recoveryUntilMs.coerceAtLeast(0L),
            "heldXpBonus" to heldXpBonus.coerceAtLeast(0).toLong(),
            "heldPoints" to heldPoints.coerceAtLeast(0).toLong(),
            "anchorLoads" to anchorLoads.mapValues { it.value.coerceIn(0.0, 500.0) },
            "enabledExercises" to ExerciseToggle.sanitize(enabledExercises).toList(),
            "penaltyChecks" to List(3) { penaltyChecks.getOrElse(it) { false } },
            "unlockedClasses" to unlockedClasses.distinct(),
            "activeNormalClass" to (activeNormalClass ?: ""),
            "activeHiddenClass" to (activeHiddenClass ?: ""),
            "hiddenClassUnlocked" to hiddenClassUnlocked,
            "hiddenClassCompleted" to hiddenClassCompleted,
            "hiddenClassSuggestedId" to (hiddenClassSuggestedId ?: ""),
            "pendingClassTrialPenalty" to pendingClassTrialPenalty,
            "classTrialCooldownUntilMs" to classTrialCooldownUntilMs.coerceAtLeast(0L),
            "ownedRunes" to ownedRunes.distinct(),
            "equippedRunes" to equippedRunes.distinct().take(ClassRuneSystem.MAX_EQUIPPED_RUNES),
            "manaStat" to manaStat.coerceIn(0, 999).toLong(),
            "manaCurrent" to manaCurrent.coerceIn(0, 9999).toLong(),
            "manaLastRegenMs" to manaLastRegenMs.coerceAtLeast(0L),
            "monarchEvolved" to monarchEvolved,
            "activeCompanionShadowId" to (activeCompanionShadowId ?: ""),
            "shadowAidActive" to shadowAidActive,
            "shadowUsesDateBr" to shadowUsesDateBr.take(16),
            "shadowUsesToday" to shadowUsesToday.coerceIn(0, 50).toLong(),
            "unlockedShadowSlots" to unlockedShadowSlots.coerceIn(0, 9).toLong(),
            "guildBossProgressIndex" to guildBossProgressIndex.coerceIn(0, 19).toLong(),
            "portalAccelUsesDateBr" to portalAccelUsesDateBr.take(16),
            "portalAccelUsesToday" to portalAccelUsesToday.coerceIn(0, 20).toLong(),
            "riftKeyUsesToday" to riftKeyUsesToday.coerceIn(0, 20).toLong(),
            "selectedFrameId" to selectedFrameId.take(40),
            "selectedBannerId" to selectedBannerId.take(40),
            "bioQuoteId" to bioQuoteId.take(40)
        )
        if (activeClassTrial != null) {
            base["activeClassTrial"] = activeClassTrial.toMap()
        }
        return base
    }

    companion object {
        fun fromRawMap(map: Map<*, *>?): StrArmTrainingState {
            if (map == null) return StrArmTrainingState()
            val rawAnchors = (map["anchorLoads"] as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
                val key = k as? String ?: return@mapNotNull null
                val num = (v as? Number)?.toDouble() ?: return@mapNotNull null
                if (num > 0.0) key to num.coerceIn(1.0, 500.0) else null
            }?.toMap().orEmpty()
            val rawEnabled = (map["enabledExercises"] as? List<*>)?.mapNotNull { it as? String }
            val rawPenaltyChecks = (map["penaltyChecks"] as? List<*>)?.map { it as? Boolean ?: false }
            val rawClasses = (map["unlockedClasses"] as? List<*>)?.mapNotNull { it as? String }?.distinct().orEmpty()
            val rawRunes = (map["ownedRunes"] as? List<*>)?.mapNotNull { it as? String }?.distinct().orEmpty()
            val rawEquippedRunes = (map["equippedRunes"] as? List<*>)?.mapNotNull { it as? String }
                ?.distinct()?.take(ClassRuneSystem.MAX_EQUIPPED_RUNES).orEmpty()
            return StrArmTrainingState(
                schemaVersion = ((map["schemaVersion"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                bodyWeightKg = ((map["bodyWeightKg"] as? Number)?.toDouble() ?: 75.0).coerceIn(35.0, 220.0),
                mesoWeek = ((map["mesoWeek"] as? Number)?.toInt() ?: 1).coerceIn(1, 4),
                sessionsInWeek = ((map["sessionsInWeek"] as? Number)?.toInt() ?: 0).coerceIn(0, 6),
                rpeTarget = ((map["rpeTarget"] as? Number)?.toDouble() ?: 7.0).coerceIn(6.5, 9.0),
                fatigueAccum = ((map["fatigueAccum"] as? Number)?.toDouble() ?: 0.0).coerceIn(0.0, 100.0),
                enduranceBonusMeters = ((map["enduranceBonusMeters"] as? Number)?.toInt() ?: 0).coerceIn(0, 60),
                enduranceBonusSec = ((map["enduranceBonusSec"] as? Number)?.toInt() ?: 0).coerceIn(0, 45),
                penaltySeverity = PenaltySeverity.fromKey(map["penaltySeverity"] as? String),
                endurancePref = EndurancePreference.fromKey(map["endurancePref"] as? String),
                locomotionPref = LocomotionPreference.fromKey(map["locomotionPref"] as? String),
                nextSessionRecovery = map["nextSessionRecovery"] as? Boolean ?: false,
                recoveryUntilMs = ((map["recoveryUntilMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                heldXpBonus = ((map["heldXpBonus"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                heldPoints = ((map["heldPoints"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                anchorLoads = rawAnchors.ifEmpty { StrArmTrainingState().anchorLoads },
                enabledExercises = ExerciseToggle.sanitize(rawEnabled),
                penaltyChecks = List(3) { rawPenaltyChecks?.getOrElse(it) { false } ?: false },
                unlockedClasses = rawClasses,
                activeNormalClass = (map["activeNormalClass"] as? String)?.takeIf { it.isNotBlank() },
                activeHiddenClass = (map["activeHiddenClass"] as? String)?.takeIf { it.isNotBlank() },
                hiddenClassUnlocked = map["hiddenClassUnlocked"] as? Boolean ?: false,
                hiddenClassCompleted = map["hiddenClassCompleted"] as? Boolean ?: false,
                hiddenClassSuggestedId = (map["hiddenClassSuggestedId"] as? String)?.takeIf { it.isNotBlank() },
                pendingClassTrialPenalty = map["pendingClassTrialPenalty"] as? Boolean ?: false,
                classTrialCooldownUntilMs = ((map["classTrialCooldownUntilMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                activeClassTrial = ActiveClassTrial.fromRawMap(map["activeClassTrial"] as? Map<*, *>),
                ownedRunes = rawRunes,
                equippedRunes = rawEquippedRunes,
                manaStat = ((map["manaStat"] as? Number)?.toInt() ?: 0).coerceIn(0, 999),
                manaCurrent = ((map["manaCurrent"] as? Number)?.toInt() ?: 0).coerceIn(0, 9999),
                manaLastRegenMs = ((map["manaLastRegenMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                monarchEvolved = map["monarchEvolved"] as? Boolean ?: false,
                activeCompanionShadowId = (map["activeCompanionShadowId"] as? String)?.takeIf { it.isNotBlank() },
                shadowAidActive = map["shadowAidActive"] as? Boolean ?: false,
                shadowUsesDateBr = (map["shadowUsesDateBr"] as? String ?: "").take(16),
                shadowUsesToday = ((map["shadowUsesToday"] as? Number)?.toInt() ?: 0).coerceIn(0, 50),
                unlockedShadowSlots = ((map["unlockedShadowSlots"] as? Number)?.toInt() ?: 0).coerceIn(0, 9),
                guildBossProgressIndex = ((map["guildBossProgressIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 19),
                portalAccelUsesDateBr = (map["portalAccelUsesDateBr"] as? String ?: "").take(16),
                portalAccelUsesToday = ((map["portalAccelUsesToday"] as? Number)?.toInt() ?: 0).coerceIn(0, 20),
                riftKeyUsesToday = ((map["riftKeyUsesToday"] as? Number)?.toInt() ?: 0).coerceIn(0, 20),
                selectedFrameId = (map["selectedFrameId"] as? String)?.takeIf { it.isNotBlank() } ?: ProfileCustomization.DEFAULT_FRAME_ID,
                selectedBannerId = (map["selectedBannerId"] as? String)?.takeIf { it.isNotBlank() } ?: ProfileCustomization.DEFAULT_BANNER_ID,
                bioQuoteId = (map["bioQuoteId"] as? String)?.takeIf { it.isNotBlank() } ?: ProfileCustomization.DEFAULT_BIO_ID
            )
        }
    }
}

data class HunterStats(
    val forStat: Int = 10,
    val agi: Int = 10,
    val vit: Int = 10,
    val sen: Int = 10,
    val intStat: Int = 10
) {
    operator fun get(key: StatKey): Int = when (key) {
        StatKey.FOR -> forStat
        StatKey.AGI -> agi
        StatKey.VIT -> vit
        StatKey.SEN -> sen
        StatKey.INT -> intStat
    }

    fun plus(key: StatKey, delta: Int): HunterStats = when (key) {
        StatKey.FOR -> copy(forStat = (forStat + delta).coerceIn(1, 999))
        StatKey.AGI -> copy(agi = (agi + delta).coerceIn(1, 999))
        StatKey.VIT -> copy(vit = (vit + delta).coerceIn(1, 999))
        StatKey.SEN -> copy(sen = (sen + delta).coerceIn(1, 999))
        StatKey.INT -> copy(intStat = (intStat + delta).coerceIn(1, 999))
    }

    fun toMap(): Map<String, Int> = mapOf(
        "FOR" to forStat,
        "AGI" to agi,
        "VIT" to vit,
        "SEN" to sen,
        "INT" to intStat
    )

    companion object {
        fun fromRawMap(map: Map<*, *>?): HunterStats {
            if (map == null) return HunterStats()
            return HunterStats(
                forStat = ((map["FOR"] as? Number)?.toInt() ?: 10).coerceIn(1, 999),
                agi = ((map["AGI"] as? Number)?.toInt() ?: 10).coerceIn(1, 999),
                vit = ((map["VIT"] as? Number)?.toInt() ?: 10).coerceIn(1, 999),
                sen = ((map["SEN"] as? Number)?.toInt() ?: 10).coerceIn(1, 999),
                intStat = ((map["INT"] as? Number)?.toInt() ?: 10).coerceIn(1, 999)
            )
        }
    }
}

data class EquipmentConfig(
    val bodyweight: Boolean = true,
    val dumbbells: Boolean = false,
    val pullupBar: Boolean = false,
    val dipBars: Boolean = false,
    val bands: Boolean = false,
    val grip: Boolean = false,
    val running: Boolean = false
) {
    fun toMap(): Map<String, Boolean> = mapOf(
        "bodyweight" to bodyweight,
        "dumbbells" to dumbbells,
        "pullupBar" to pullupBar,
        "dipBars" to dipBars,
        "bands" to bands,
        "grip" to grip,
        "running" to running
    )

    companion object {
        fun fromRawMap(map: Map<*, *>?): EquipmentConfig {
            if (map == null) return EquipmentConfig()
            return EquipmentConfig(
                bodyweight = map["bodyweight"] as? Boolean ?: true,
                dumbbells = map["dumbbells"] as? Boolean ?: false,
                pullupBar = map["pullupBar"] as? Boolean ?: false,
                dipBars = map["dipBars"] as? Boolean ?: false,
                bands = map["bands"] as? Boolean ?: false,
                grip = map["grip"] as? Boolean ?: false,
                running = map["running"] as? Boolean ?: false
            )
        }
    }
}

data class EquippedMap(
    val weapon: String? = null,
    val armor: String? = null,
    val accessory: String? = null,
    val title: String? = null
) {
    operator fun get(slot: EquipSlot): String? = when (slot) {
        EquipSlot.WEAPON -> weapon
        EquipSlot.ARMOR -> armor
        EquipSlot.ACCESSORY -> accessory
        EquipSlot.TITLE -> title
    }

    fun setSlot(slot: EquipSlot, value: String?): EquippedMap = when (slot) {
        EquipSlot.WEAPON -> copy(weapon = value)
        EquipSlot.ARMOR -> copy(armor = value)
        EquipSlot.ACCESSORY -> copy(accessory = value)
        EquipSlot.TITLE -> copy(title = value)
    }

    fun toMap(): Map<String, String> = mapOf(
        "weapon" to weapon,
        "armor" to armor,
        "accessory" to accessory,
        "title" to title
    ).filterValues { it != null }.mapValues { it.value!! }

    companion object {
        fun fromRawMap(map: Map<*, *>?): EquippedMap {
            if (map == null) return EquippedMap()
            return EquippedMap(
                weapon = map["weapon"] as? String,
                armor = map["armor"] as? String,
                accessory = map["accessory"] as? String,
                title = map["title"] as? String
            )
        }
    }
}

data class ShadowUnit(
    val id: String,
    val lvl: Int = 1,
    val xp: Int = 0,
    val equipped: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "lvl" to lvl,
        "xp" to xp,
        "equipped" to equipped
    )

    companion object {
        fun fromRawMap(map: Map<*, *>): ShadowUnit? {
            val id = map["id"] as? String ?: return null
            return ShadowUnit(
                id = id,
                lvl = ((map["lvl"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                xp = ((map["xp"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                equipped = map["equipped"] as? Boolean ?: false
            )
        }
    }
}

data class DailyBossTracker(
    val dateBr: String = "",
    val attacksUsed: Int = 0,
    val bonusAttacksEarned: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "dateBr" to dateBr,
        "attacksUsed" to attacksUsed,
        "bonusAttacksEarned" to bonusAttacksEarned
    )

    companion object {
        fun fromRawMap(map: Map<*, *>?): DailyBossTracker {
            if (map == null) return DailyBossTracker()
            return DailyBossTracker(
                dateBr = map["dateBr"] as? String ?: "",
                attacksUsed = ((map["attacksUsed"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                bonusAttacksEarned = ((map["bonusAttacksEarned"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
            )
        }
    }
}

data class BossTrialProgress(
    val dateBr: String = "",
    val unlockedAttacksToday: Int = 0,
    val selectedOptionIdx: Int = 0,
    val lastCompletedTitle: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "dateBr" to dateBr,
        "unlockedAttacksToday" to unlockedAttacksToday,
        "selectedOptionIdx" to selectedOptionIdx,
        "lastCompletedTitle" to lastCompletedTitle
    )

    companion object {
        fun fromRawMap(map: Map<*, *>?): BossTrialProgress {
            if (map == null) return BossTrialProgress()
            return BossTrialProgress(
                dateBr = map["dateBr"] as? String ?: "",
                unlockedAttacksToday = ((map["unlockedAttacksToday"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                selectedOptionIdx = ((map["selectedOptionIdx"] as? Number)?.toInt() ?: 0).coerceIn(0, 2),
                lastCompletedTitle = (map["lastCompletedTitle"] as? String ?: "").take(120)
            )
        }
    }
}

data class ActivePortalSession(
    val name: String,
    val boss: String,
    val desc: String,
    val redPortal: Boolean,
    val diffMult: Double,
    val tasks: List<String>,
    val checks: List<Boolean>,
    val rewardXp: Int,
    val rewardGold: Int,
    val rewardStatKey: StatKey,
    val rewardStatGain: Int,
    val startedAtMs: Long,
    val deadlineMs: Long
)

data class WorkoutExercise(
    val id: String,
    val title: String,
    val detail: String,
    val focus: String,
    val equipmentTag: String,
    val restSec: Int
)

data class DailyWorkoutPlan(
    val cycleLabel: String,
    val tierLabel: String,
    val focusLabel: String,
    val exercises: List<WorkoutExercise>
)

data class BossTrialOption(
    val id: String,
    val categoryLabel: String,
    val title: String,
    val prescription: String,
    val rigorRule: String,
    val equipmentTag: String,
    val timerSeconds: Int
)

data class RankDef(
    val id: String,
    val name: String,
    val minLvl: Int,
    val maxLvl: Int,
    val promoGoal: Int,
    val promoText: String
)

data class CatalogItem(
    val id: String,
    val category: String, // consumable, equipment, title
    val slot: EquipSlot?, // null for consumables
    val name: String,
    val price: Int,
    val bonus: Map<StatKey, Int> = emptyMap(),
    val desc: String,
    val rarity: ItemRarity = ItemRarity.COMMON
) {
    val sellPrice: Int
        get() = when {
            price > 0 -> (price * 0.5).toInt().coerceAtLeast(15)
            rarity == ItemRarity.LEGENDARY -> 320
            rarity == ItemRarity.EPIC -> 180
            rarity == ItemRarity.RARE -> 90
            else -> 40
        }
}

data class ShadowMeta(
    val id: String,
    val name: String,
    val bonusStat: StatKey,
    val baseBonus: Int
)

data class PortalTemplate(
    val title: String,
    val boss: String,
    val desc: String,
    val tasks: List<String>
)

data class WeeklyBossTemplate(
    val id: String,
    val name: String,
    val title: String,
    val lore: String,
    val baseHp: Int,
    val baseXp: Int,
    val baseGold: Int,
    val baseHonor: Int
)

data class AvatarPreset(
    val id: String,
    val label: String,
    val accentHex: Long,
    val bgHex: Long
)

data class PlayerGameState(
    val uid: String = "",
    val name: String = "Caçador",
    val photoUrl: String = "",
    val avatarPreset: String = "hunter",
    val level: Int = 1,
    val xp: Int = 0,
    val gold: Int = 0,
    val guildHonor: Int = 0,
    val points: Int = 3,
    val stats: HunterStats = HunterStats(),
    val hasDumbbells: Boolean = false,
    val dumbbellKg: Int = 10,
    val equipment: EquipmentConfig = EquipmentConfig(),
    val streak: Int = 1,
    val lastDailyDateBr: String = "",
    val workoutVersion: Int = 1,
    val dailyCompleted: Boolean = false,
    val dailyChecks: List<Boolean> = listOf(false, false, false, false),
    val penaltyMode: Boolean = false,
    val consumables: Map<String, Int> = mapOf(
        "potion" to 0,
        "purified_water" to 0,
        "mana_stone" to 0,
        "crystal_shard" to 0,
        "portal_accelerator" to 0,
        "rift_key" to 0,
        "elixir_of_life" to 0
    ),
    val portalRotation: Int = 0,
    val redPortalRotation: Int = 0,
    val nextPortalUnlockTs: Long = 0L,
    val activePortal: ActivePortalSession? = null,
    val inventory: List<String> = emptyList(),
    val equipped: EquippedMap = EquippedMap(),
    val promoProgress: Int = 0,
    val hunterClass: String = "Nenhuma",
    val castleFloor: Int = 1,
    val keyCastle: Boolean = false,
    val keyGate: Boolean = false,
    val keyCartenon: Boolean = false,
    val shadows: List<ShadowUnit> = emptyList(),
    val friendUids: List<String> = emptyList(),
    val muted: Boolean = false,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.45f,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val alarmTime: String = "19:00",
    val activeRaidRoom: String = "AHJIN",
    val dailyBossTracker: DailyBossTracker = DailyBossTracker(),
    val bossTrial: BossTrialProgress = BossTrialProgress(),
    val strArm: StrArmTrainingState = StrArmTrainingState(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// Public non-PII Hunter Card stored in /hunters/{uid}
@Keep
@IgnoreExtraProperties
data class HunterCard(
    @DocumentId val id: String = "",
    val uid: String = "",
    val name: String = "",
    val photoUrl: String = "",
    val avatarPreset: String = "hunter",
    val rank: String = "Rank E",
    val level: Long = 1L,
    val hunterClass: String = "Nenhuma",
    val power: Long = 0L,
    val streak: Long = 0L,
    val shadowsCount: Long = 0L,
    val friendCode: String = "",
    val frameId: String = ProfileCustomization.DEFAULT_FRAME_ID,
    val bannerId: String = ProfileCustomization.DEFAULT_BANNER_ID,
    val equippedTitle: String = "",
    val bioQuote: String = "",
    val updatedAt: Timestamp? = null
)

// Cooperative Weekly Boss raid room stored in /raids/{raidId}
@Keep
@IgnoreExtraProperties
data class RaidDoc(
    @DocumentId val id: String = "",
    val weekKey: String = "",
    val roomCode: String = "AHJIN",
    val bossIndex: Long = 0L,
    val templateId: String = "igris_crimson",
    val name: String = "",
    val title: String = "",
    val rankLabel: String = "",
    val maxHp: Long = 1200L,
    val hp: Long = 1200L,
    val defeated: Boolean = false,
    val awaitingAllyFinisher: Boolean = false,
    val contributorCount: Long = 0L,
    val totalDamage: Long = 0L,
    val lastAttackerId: String = "",
    val lastAttackerName: String = "",
    val createdBy: String = "",
    val rewardPool: Map<String, Long> = mapOf("xp" to 420L, "gold" to 260L, "honor" to 80L),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

// Contribution inside /raids/{raidId}/contributions/{playerId}
@Keep
@IgnoreExtraProperties
data class RaidContributionDoc(
    @DocumentId val id: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val damage: Long = 0L,
    val attacks: Long = 0L,
    val claimed: Boolean = false,
    val updatedAt: Timestamp? = null
)

// Guild duel stored in /challenges/{challengeId}
@Keep
@IgnoreExtraProperties
data class ChallengeDoc(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val toName: String = "",
    val participants: List<String> = emptyList(),
    val typeKey: String = "pushups",
    val title: String = "",
    val xp: Long = 120L,
    val gold: Long = 60L,
    val honor: Long = 15L,
    val status: String = "active",
    val winnerUid: String = "",
    val rewardedUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

sealed interface UiSyncState {
    data object Loading : UiSyncState
    data object Synced : UiSyncState
    data object Syncing : UiSyncState
    data class Error(val message: String) : UiSyncState
}
