package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ErgaSeRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário precisa estar autenticado com o Google.")

    private fun sanitizePhotoUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val allowed = trimmed.startsWith("https://") || trimmed.startsWith("data:image/jpeg;base64,")
        return if (allowed && trimmed.length <= 50_000) trimmed else ""
    }

    fun observeUserSave(userId: String): Flow<PlayerGameState?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) return@map null
                parseUserSave(snapshot, userId)
            }

    fun observeHunters(): Flow<List<HunterCard>> =
        db.collection("hunters")
            .whereGreaterThanOrEqualTo("power", 0L)
            .orderBy("power", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    HunterCard::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeRaid(roomCode: String, weekKey: String): Flow<RaidDoc?> {
        val raidId = WorkoutEngine.getRaidId(roomCode, weekKey)
        return db.collection("raids").document(raidId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(
                    RaidDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
    }

    fun observeRaidContributions(roomCode: String, weekKey: String): Flow<List<RaidContributionDoc>> {
        val raidId = WorkoutEngine.getRaidId(roomCode, weekKey)
        return db.collection("raids").document(raidId)
            .collection("contributions")
            .orderBy("damage", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    RaidContributionDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
    }

    fun observeChallenges(userId: String): Flow<List<ChallengeDoc>> =
        db.collection("challenges")
            .whereArrayContains("participants", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ChallengeDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun saveUserState(state: PlayerGameState, isInitialCreate: Boolean): Result<Unit> {
        val path = "users/${state.uid.ifBlank { "unauthenticated" }}"
        return try {
            val uid = requireUserId()
            check(uid == state.uid) { "Usuário autenticado mudou." }

            val safeName = state.name.trim().ifBlank { "Caçador" }.take(40)
            val payload = mutableMapOf<String, Any>(
                "uid" to uid,
                "name" to safeName,
                "avatarPreset" to state.avatarPreset.take(24),
                "level" to state.level.coerceIn(1, 200).toLong(),
                "xp" to state.xp.coerceIn(0, 10_000_000).toLong(),
                "gold" to state.gold.coerceIn(0, 100_000_000).toLong(),
                "guildHonor" to state.guildHonor.coerceIn(0, 10_000_000).toLong(),
                "points" to state.points.coerceIn(0, 10_000).toLong(),
                "stats" to state.stats.toMap(),
                "hasDumbbells" to state.hasDumbbells,
                "dumbbellKg" to state.dumbbellKg.coerceIn(1, 200).toLong(),
                "equipment" to state.equipment.toMap(),
                "streak" to state.streak.coerceIn(0, 10_000).toLong(),
                "lastDailyDateBr" to state.lastDailyDateBr.take(16),
                "workoutVersion" to state.workoutVersion.coerceIn(0, 10_000).toLong(),
                "dailyCompleted" to state.dailyCompleted,
                "dailyChecks" to state.dailyChecks.take(12),
                "penaltyMode" to state.penaltyMode,
                "consumables" to state.consumables.mapValues { it.value.coerceAtLeast(0).toLong() },
                "portalRotation" to state.portalRotation.coerceIn(0, 10_000).toLong(),
                "redPortalRotation" to state.redPortalRotation.coerceIn(0, 10_000).toLong(),
                "nextPortalUnlockTs" to state.nextPortalUnlockTs.coerceAtLeast(0L),
                "inventory" to state.inventory.take(100),
                "equipped" to state.equipped.toMap(),
                "promoProgress" to state.promoProgress.coerceIn(0, 10_000).toLong(),
                "hunterClass" to state.hunterClass.take(40),
                "castleFloor" to state.castleFloor.coerceIn(1, 100).toLong(),
                "keyCastle" to state.keyCastle,
                "keyGate" to state.keyGate,
                "keyCartenon" to state.keyCartenon,
                "shadows" to state.shadows.take(20).map { it.toMap() },
                "friendUids" to state.friendUids.take(100),
                "muted" to state.muted,
                "musicEnabled" to state.musicEnabled,
                "musicVolume" to state.musicVolume.coerceIn(0f, 1f).toDouble(),
                "sfxEnabled" to state.sfxEnabled,
                "vibrationEnabled" to state.vibrationEnabled,
                "notificationsEnabled" to state.notificationsEnabled,
                "alarmTime" to state.alarmTime.take(10),
                "activeRaidRoom" to WorkoutEngine.normalizeRoomCode(state.activeRaidRoom),
                "dailyBossTracker" to state.dailyBossTracker.toMap(),
                "bossTrial" to state.bossTrial.toMap(),
                "strArmState" to state.strArm.toMap(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val safePhoto = sanitizePhotoUrl(state.photoUrl)
            if (safePhoto.isNotEmpty()) {
                payload["photoUrl"] = safePhoto
            } else {
                payload["photoUrl"] = ""
            }
            if (isInitialCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            val ref = db.collection("users").document(uid)
            if (isInitialCreate) {
                ref.set(payload).await()
            } else {
                ref.set(payload, SetOptions.merge()).await()
            }
            publishHunterCardAndFriendCode(state)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishHunterCardAndFriendCode(state: PlayerGameState): Result<Unit> {
        val path = "hunters/${state.uid}"
        return try {
            val uid = requireUserId()
            check(uid == state.uid)
            val safeName = state.name.trim().ifBlank { "Caçador" }.take(40)
            val friendCode = WorkoutEngine.getFriendCodeForUid(uid)
            val rank = WorkoutEngine.getRank(state.level)
            val power = WorkoutEngine.getCombatPower(state)

            val resolvedFrame = ProfileCustomization.findFrame(state.strArm.selectedFrameId)
            val safeFrameId = if (ProfileCustomization.isFrameUnlocked(resolvedFrame, state.level)) {
                resolvedFrame.id
            } else {
                ProfileCustomization.DEFAULT_FRAME_ID
            }
            val resolvedBanner = ProfileCustomization.findBanner(state.strArm.selectedBannerId)
            val safeBannerId = if (ProfileCustomization.isBannerUnlocked(resolvedBanner, state)) {
                resolvedBanner.id
            } else {
                ProfileCustomization.DEFAULT_BANNER_ID
            }
            val equippedTitleName = GameCatalog.findItem(state.equipped.title)?.name ?: "O Mais Fraco"
            val bioQuoteText = ProfileCustomization.findBioQuote(state.strArm.bioQuoteId).text

            val cardMap = mutableMapOf<String, Any>(
                "uid" to uid,
                "name" to safeName,
                "avatarPreset" to state.avatarPreset.take(24),
                "rank" to rank.name,
                "level" to state.level.coerceIn(1, 200).toLong(),
                "hunterClass" to state.hunterClass.ifBlank { "Nenhuma" }.take(40),
                "power" to power.coerceIn(0, 100_000).toLong(),
                "streak" to state.streak.coerceIn(0, 10_000).toLong(),
                "shadowsCount" to state.shadows.size.coerceIn(0, 50).toLong(),
                "friendCode" to friendCode,
                "frameId" to safeFrameId.take(40),
                "bannerId" to safeBannerId.take(40),
                "equippedTitle" to equippedTitleName.take(60),
                "bioQuote" to bioQuoteText.take(140),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val safePhoto = sanitizePhotoUrl(state.photoUrl)
            if (safePhoto.isNotEmpty()) {
                cardMap["photoUrl"] = safePhoto
            }
            db.collection("hunters").document(uid).set(cardMap).await()

            val codeMap = mapOf(
                "uid" to uid,
                "name" to safeName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("friendCodes").document(friendCode).set(codeMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun lookupFriendByCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (code.length < 6 || code.length > 12) {
            return Result.failure(IllegalArgumentException("Código inválido. Ex: ERG1A2B3C"))
        }
        val path = "friendCodes/$code"
        return try {
            requireUserId()
            val snap = db.collection("friendCodes").document(code).get().await()
            val targetUid = snap.getString("uid")
                ?: return Result.failure(NoSuchElementException("Nenhum caçador encontrado com o código $code."))
            Result.success(targetUid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun ensureRaidExists(roomCode: String, weekKey: String, bossIndex: Int = 0): Result<Unit> {
        val raidId = WorkoutEngine.getRaidId(roomCode, weekKey)
        val path = "raids/$raidId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("raids").document(raidId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeIdx = bossIndex.coerceIn(0, GameCatalog.WEEKLY_BOSS_TEMPLATES.lastIndex)
                val data = WorkoutEngine.createRaidTemplateForWeek(roomCode, weekKey, safeIdx, uid).toMutableMap()
                data["createdAt"] = FieldValue.serverTimestamp()
                data["updatedAt"] = FieldValue.serverTimestamp()
                ref.set(data).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    data class RaidAttackResult(
        val dealtDamage: Long,
        val lockedAtOneHp: Boolean,
        val defeatedNow: Boolean,
        val bossName: String
    )

    suspend fun attackRaidBoss(
        roomCode: String,
        weekKey: String,
        playerName: String,
        rawDamage: Long
    ): Result<RaidAttackResult> {
        val raidId = WorkoutEngine.getRaidId(roomCode, weekKey)
        val raidRef = db.collection("raids").document(raidId)
        val path = "raids/$raidId"
        return try {
            val uid = requireUserId()
            val safeName = playerName.trim().ifBlank { "Caçador" }.take(40)
            // Ensure raid exists first outside transaction
            ensureRaidExists(roomCode, weekKey).getOrThrow()

            val contribsSnap = raidRef.collection("contributions").get().await()
            val existingContribs = contribsSnap.documents.mapNotNull { it.id }.toSet()
            val myContribRef = raidRef.collection("contributions").document(uid)
            val myPrev = contribsSnap.documents.firstOrNull { it.id == uid }
            val prevDamage = myPrev?.getLong("damage") ?: 0L
            val prevAttacks = myPrev?.getLong("attacks") ?: 0L
            val prevClaimed = myPrev?.getBoolean("claimed") ?: false

            val result = db.runTransaction { tx ->
                val snap = tx.get(raidRef)
                val defeated = snap.getBoolean("defeated") ?: false
                if (defeated) {
                    throw IllegalStateException("O Boss desta semana já foi derrotado!")
                }
                val currentHp = snap.getLong("hp") ?: 1200L
                val totalDamage = snap.getLong("totalDamage") ?: 0L
                val bossName = snap.getString("name") ?: "Boss da Guilda"
                val effectiveDmg = rawDamage.coerceIn(1L, currentHp.coerceAtLeast(1L))
                val uniqueCount = if (uid in existingContribs) existingContribs.size else existingContribs.size + 1

                val projectedHp = currentHp - effectiveDmg
                val lockedAtOneHp = projectedHp <= 0L && uniqueCount < 2
                val defeatedNow = projectedHp <= 0L && uniqueCount >= 2
                val nextHp = when {
                    lockedAtOneHp -> 1L
                    defeatedNow -> 0L
                    else -> projectedHp
                }

                tx.update(
                    raidRef,
                    mapOf(
                        "hp" to nextHp,
                        "defeated" to defeatedNow,
                        "awaitingAllyFinisher" to lockedAtOneHp,
                        "contributorCount" to uniqueCount.toLong(),
                        "totalDamage" to (totalDamage + effectiveDmg),
                        "lastAttackerId" to uid,
                        "lastAttackerName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    myContribRef,
                    mapOf(
                        "playerId" to uid,
                        "playerName" to safeName,
                        "damage" to (prevDamage + effectiveDmg),
                        "attacks" to (prevAttacks + 1L),
                        "claimed" to prevClaimed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                RaidAttackResult(effectiveDmg, lockedAtOneHp, defeatedNow, bossName)
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markRaidContributionClaimed(
        roomCode: String,
        weekKey: String,
        existing: RaidContributionDoc
    ): Result<Unit> {
        val raidId = WorkoutEngine.getRaidId(roomCode, weekKey)
        val path = "raids/$raidId/contributions/${existing.playerId}"
        return try {
            val uid = requireUserId()
            check(uid == existing.playerId)
            db.collection("raids").document(raidId)
                .collection("contributions").document(uid)
                .update(
                    mapOf(
                        "claimed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createChallenge(
        fromName: String,
        target: HunterCard,
        type: GameCatalog.ChallengeTypeDef
    ): Result<Unit> {
        val path = "challenges"
        return try {
            val uid = requireUserId()
            if (target.uid == uid) {
                return Result.failure(IllegalArgumentException("Escolha outro caçador para desafiar."))
            }
            val payload = mapOf(
                "fromUid" to uid,
                "fromName" to fromName.trim().ifBlank { "Caçador" }.take(40),
                "toUid" to target.uid,
                "toName" to target.name.trim().ifBlank { "Aliado" }.take(40),
                "participants" to listOf(uid, target.uid),
                "typeKey" to type.key,
                "title" to type.title.take(100),
                "xp" to type.xp.toLong(),
                "gold" to type.gold.toLong(),
                "honor" to type.honor.toLong(),
                "status" to "active",
                "winnerUid" to "",
                "rewardedUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("challenges").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeChallenge(challenge: ChallengeDoc): Result<Unit> {
        val path = "challenges/${challenge.id}"
        return try {
            val uid = requireUserId()
            if (challenge.id.isBlank()) return Result.failure(IllegalArgumentException("ID inválido"))
            val updatedRewards = (challenge.rewardedUids + uid).distinct().take(2)
            db.collection("challenges").document(challenge.id)
                .update(
                    mapOf(
                        "status" to "completed",
                        "winnerUid" to challenge.winnerUid.ifBlank { uid },
                        "rewardedUids" to updatedRewards,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun parseUserSave(doc: DocumentSnapshot, uid: String): PlayerGameState {
        val data = doc.data ?: emptyMap()
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        val checksRaw = (data["dailyChecks"] as? List<*>)?.map { it as? Boolean ?: false }
            ?: listOf(false, false, false, false)
        val consumablesRaw = (data["consumables"] as? Map<*, *>)?.entries?.associate { (k, v) ->
            (k as? String ?: "") to ((v as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        } ?: mapOf(
            "potion" to 0,
            "purified_water" to 0,
            "mana_stone" to 0,
            "crystal_shard" to 0,
            "portal_accelerator" to 0,
            "rift_key" to 0,
            "elixir_of_life" to 0
        )
        val shadowsRaw = (data["shadows"] as? List<*>)?.mapNotNull { entry ->
            (entry as? Map<*, *>)?.let { ShadowUnit.fromRawMap(it) }
        } ?: emptyList()
        val inventoryRaw = (data["inventory"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val friendsRaw = (data["friendUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

        return PlayerGameState(
            uid = uid,
            name = (data["name"] as? String ?: "Caçador").take(40),
            photoUrl = sanitizePhotoUrl(data["photoUrl"] as? String ?: ""),
            avatarPreset = (data["avatarPreset"] as? String ?: "hunter").take(24),
            level = ((data["level"] as? Number)?.toInt() ?: 1).coerceIn(1, 120),
            xp = ((data["xp"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            gold = ((data["gold"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            guildHonor = ((data["guildHonor"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            points = ((data["points"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            stats = HunterStats.fromRawMap(data["stats"] as? Map<*, *>),
            hasDumbbells = data["hasDumbbells"] as? Boolean ?: false,
            dumbbellKg = ((data["dumbbellKg"] as? Number)?.toInt() ?: 10).coerceIn(1, 200),
            equipment = EquipmentConfig.fromRawMap(data["equipment"] as? Map<*, *>),
            streak = ((data["streak"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            lastDailyDateBr = data["lastDailyDateBr"] as? String ?: BrasiliaTime.getDateString(),
            workoutVersion = ((data["workoutVersion"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
            dailyCompleted = data["dailyCompleted"] as? Boolean ?: false,
            dailyChecks = if (checksRaw.size == 4) checksRaw else List(4) { checksRaw.getOrElse(it) { false } },
            penaltyMode = data["penaltyMode"] as? Boolean ?: false,
            consumables = consumablesRaw,
            portalRotation = ((data["portalRotation"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            redPortalRotation = ((data["redPortalRotation"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            nextPortalUnlockTs = (data["nextPortalUnlockTs"] as? Number)?.toLong() ?: 0L,
            inventory = inventoryRaw,
            equipped = EquippedMap.fromRawMap(data["equipped"] as? Map<*, *>),
            promoProgress = ((data["promoProgress"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            hunterClass = data["hunterClass"] as? String ?: "Nenhuma",
            castleFloor = ((data["castleFloor"] as? Number)?.toInt() ?: 1).coerceIn(1, 100),
            keyCastle = data["keyCastle"] as? Boolean ?: false,
            keyGate = data["keyGate"] as? Boolean ?: false,
            keyCartenon = data["keyCartenon"] as? Boolean ?: false,
            shadows = shadowsRaw,
            friendUids = friendsRaw,
            muted = data["muted"] as? Boolean ?: false,
            musicEnabled = data["musicEnabled"] as? Boolean ?: true,
            musicVolume = ((data["musicVolume"] as? Number)?.toFloat() ?: 0.45f).coerceIn(0f, 1f),
            sfxEnabled = data["sfxEnabled"] as? Boolean ?: true,
            vibrationEnabled = data["vibrationEnabled"] as? Boolean ?: true,
            notificationsEnabled = data["notificationsEnabled"] as? Boolean ?: false,
            alarmTime = data["alarmTime"] as? String ?: "19:00",
            activeRaidRoom = WorkoutEngine.normalizeRoomCode(data["activeRaidRoom"] as? String),
            dailyBossTracker = DailyBossTracker.fromRawMap(data["dailyBossTracker"] as? Map<*, *>),
            bossTrial = BossTrialProgress.fromRawMap(data["bossTrial"] as? Map<*, *>),
            strArm = StrArmTrainingState.fromRawMap(data["strArmState"] as? Map<*, *>),
            createdAt = doc.getTimestamp("createdAt", est),
            updatedAt = doc.getTimestamp("updatedAt", est)
        ).let { WorkoutEngine.migrateState(it) }
    }
}
