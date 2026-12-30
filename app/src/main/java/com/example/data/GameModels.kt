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
    FOR("FOR", "Força Bruta · Carga & Empurrão"),
    AGI("AGI", "Agilidade · Explosão & Recuperação"),
    VIT("VIT", "Vitalidade · Volume & Resistência"),
    SEN("SEN", "Sentidos · Controle & Pegada"),
    INT("INT", "Inteligência · Ouro & Cadência Tática")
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
    CRYSTAL_SHARD;

    val key: String
        get() = name.lowercase()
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
    val desc: String
)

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
    val gold: Int = 100,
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
        "crystal_shard" to 0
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
    val alarmTime: String = "19:00",
    val activeRaidRoom: String = "AHJIN",
    val dailyBossTracker: DailyBossTracker = DailyBossTracker(),
    val bossTrial: BossTrialProgress = BossTrialProgress(),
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
