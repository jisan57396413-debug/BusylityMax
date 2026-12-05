package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class CloudMatchDto(
    val userId: String = "",
    val mode: String = GameModeType.BR_RANKED.name,
    val placement: Long = 1L,
    val totalTeams: Long = 25L,
    val kills: Long = 0L,
    val damage: Long = 0L,
    val goldEarned: Long = 0L,
    val diamondsEarned: Long = 0L,
    val rankDelta: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMissionDto(
    val userId: String = "",
    val missionId: String = "",
    val progress: Long = 0L,
    val target: Long = 1L,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RestoredCloudAccount(
    val profile: PlayerProfileEntity,
    val unlockedItemIds: Set<String>,
    val matches: List<MatchHistoryEntity>,
    val missions: List<MissionProgressEntity>
)

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isGoogleSignedIn(): Boolean = !auth.currentUser?.uid.isNullOrBlank()

    suspend fun fetchAccountForCurrentUser(
        emailFallback: String,
        nicknameFallback: String
    ): Result<RestoredCloudAccount?> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val snapshot = userRef.get().await()
            if (!snapshot.exists()) {
                return Result.success(null)
            }

            val data = snapshot.data ?: emptyMap()
            val restoredProfile = PlayerProfileEntity(
                id = 1,
                nickname = ((data["nickname"] as? String)?.take(16)?.ifBlank { nicknameFallback }) ?: nicknameFallback,
                level = ((data["level"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                xp = ((data["xp"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                gold = ((data["gold"] as? Number)?.toInt() ?: 3500).coerceAtLeast(0),
                diamonds = ((data["diamonds"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                brRankPoints = ((data["brRankPoints"] as? Number)?.toInt() ?: 1000).coerceAtLeast(0),
                csRankStars = ((data["csRankStars"] as? Number)?.toInt() ?: 2).coerceAtLeast(0),
                totalKills = ((data["totalKills"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                totalBooyahs = ((data["totalBooyahs"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                totalMatches = ((data["totalMatches"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                equippedCharacterId = (data["equippedCharacterId"] as? String)?.ifBlank { "char_spiderman" } ?: "char_spiderman",
                equippedBundleId = (data["equippedBundleId"] as? String)?.ifBlank { "bundle_rookie" } ?: "bundle_rookie",
                equippedWeaponId = (data["equippedWeaponId"] as? String)?.ifBlank { "wpn_scar_titan" } ?: "wpn_scar_titan",
                selectedMode = (data["selectedMode"] as? String)?.ifBlank { GameModeType.BR_RANKED.name } ?: GameModeType.BR_RANKED.name,
                selectedSquadSize = (data["selectedSquadSize"] as? String)?.ifBlank { "SOLO" } ?: "SOLO",
                luckPoints = ((data["luckPoints"] as? Number)?.toInt() ?: 0).coerceIn(0, 99),
                lastDailyClaimDay = ((data["lastDailyClaimDay"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                soundEnabled = (data["soundEnabled"] as? Boolean) ?: true,
                topUpDiamondsTotal = ((data["topUpDiamondsTotal"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
                weeklyMemberActive = (data["weeklyMemberActive"] as? Boolean) ?: false,
                monthlyMemberActive = (data["monthlyMemberActive"] as? Boolean) ?: false,
                isSignedIn = true,
                authProvider = "GOOGLE",
                accountEmail = (data["email"] as? String)?.ifBlank { emailFallback } ?: emailFallback
            )

            val rawUnlocked = (data["unlockedItemIds"] as? List<*>)?.mapNotNull { it as? String }?.toSet() ?: emptySet()

            val matchesPath = "users/$uid/matches"
            val matchSnap = userRef.collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            val restoredMatches = matchSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(CloudMatchDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return@mapNotNull null
                MatchHistoryEntity(
                    mode = dto.mode,
                    placement = dto.placement.toInt(),
                    totalTeams = dto.totalTeams.toInt(),
                    kills = dto.kills.toInt(),
                    damage = dto.damage.toInt(),
                    goldEarned = dto.goldEarned.toInt(),
                    diamondsEarned = dto.diamondsEarned.toInt(),
                    rankDelta = dto.rankDelta.toInt(),
                    playedAt = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }

            val missionSnap = userRef.collection("missions").get().await()
            val restoredMissions = missionSnap.documents.mapNotNull { doc ->
                val dto = doc.toObject(CloudMissionDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return@mapNotNull null
                MissionProgressEntity(
                    missionId = dto.missionId.ifBlank { doc.id },
                    progress = dto.progress.toInt().coerceAtLeast(0),
                    target = dto.target.toInt().coerceAtLeast(1),
                    claimed = dto.claimed
                )
            }

            Result.success(
                RestoredCloudAccount(
                    profile = restoredProfile,
                    unlockedItemIds = rawUnlocked,
                    matches = restoredMatches,
                    missions = restoredMissions
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun createInitialAccount(
        profile: PlayerProfileEntity,
        unlockedIds: Set<String>,
        missions: List<MissionProgressEntity>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val safeNickname = profile.nickname.trim().take(16).ifEmpty { "MAX_HERO" }
            val boundedUnlocked = unlockedIds.take(200)
            val payload = mapOf(
                "userId" to uid,
                "email" to profile.accountEmail.take(200),
                "nickname" to safeNickname,
                "level" to profile.level.coerceIn(1, 999),
                "xp" to profile.xp.coerceAtLeast(0),
                "gold" to profile.gold.coerceAtLeast(0),
                "diamonds" to profile.diamonds.coerceAtLeast(0),
                "brRankPoints" to profile.brRankPoints.coerceAtLeast(0),
                "csRankStars" to profile.csRankStars.coerceAtLeast(0),
                "totalKills" to profile.totalKills.coerceAtLeast(0),
                "totalBooyahs" to profile.totalBooyahs.coerceAtLeast(0),
                "totalMatches" to profile.totalMatches.coerceAtLeast(0),
                "equippedCharacterId" to profile.equippedCharacterId.take(64),
                "equippedBundleId" to profile.equippedBundleId.take(64),
                "equippedWeaponId" to profile.equippedWeaponId.take(64),
                "selectedMode" to profile.selectedMode.take(32),
                "selectedSquadSize" to profile.selectedSquadSize.take(16),
                "luckPoints" to profile.luckPoints.coerceIn(0, 99),
                "lastDailyClaimDay" to profile.lastDailyClaimDay.coerceAtLeast(0L),
                "soundEnabled" to profile.soundEnabled,
                "topUpDiamondsTotal" to profile.topUpDiamondsTotal.coerceAtLeast(0),
                "weeklyMemberActive" to profile.weeklyMemberActive,
                "monthlyMemberActive" to profile.monthlyMemberActive,
                "unlockedItemIds" to boundedUnlocked,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(payload).await()

            missions.forEach { m ->
                val missionRef = userRef.collection("missions").document(m.missionId)
                missionRef.set(
                    mapOf(
                        "userId" to uid,
                        "missionId" to m.missionId,
                        "progress" to m.progress.coerceAtLeast(0),
                        "target" to m.target.coerceAtLeast(1),
                        "claimed" to m.claimed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncProfileState(
        profile: PlayerProfileEntity,
        unlockedIds: Set<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val safeNickname = profile.nickname.trim().take(16).ifEmpty { "MAX_HERO" }
            val boundedUnlocked = unlockedIds.take(200)
            val updates = mapOf(
                "email" to profile.accountEmail.take(200),
                "nickname" to safeNickname,
                "level" to profile.level.coerceIn(1, 999),
                "xp" to profile.xp.coerceAtLeast(0),
                "gold" to profile.gold.coerceAtLeast(0),
                "diamonds" to profile.diamonds.coerceAtLeast(0),
                "brRankPoints" to profile.brRankPoints.coerceAtLeast(0),
                "csRankStars" to profile.csRankStars.coerceAtLeast(0),
                "totalKills" to profile.totalKills.coerceAtLeast(0),
                "totalBooyahs" to profile.totalBooyahs.coerceAtLeast(0),
                "totalMatches" to profile.totalMatches.coerceAtLeast(0),
                "equippedCharacterId" to profile.equippedCharacterId.take(64),
                "equippedBundleId" to profile.equippedBundleId.take(64),
                "equippedWeaponId" to profile.equippedWeaponId.take(64),
                "selectedMode" to profile.selectedMode.take(32),
                "selectedSquadSize" to profile.selectedSquadSize.take(16),
                "luckPoints" to profile.luckPoints.coerceIn(0, 99),
                "lastDailyClaimDay" to profile.lastDailyClaimDay.coerceAtLeast(0L),
                "soundEnabled" to profile.soundEnabled,
                "topUpDiamondsTotal" to profile.topUpDiamondsTotal.coerceAtLeast(0),
                "weeklyMemberActive" to profile.weeklyMemberActive,
                "monthlyMemberActive" to profile.monthlyMemberActive,
                "unlockedItemIds" to boundedUnlocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMatchRecord(entry: MatchHistoryEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/matches"
        return try {
            val uid = requireUserId()
            val matchRef = db.collection("users").document(uid).collection("matches").document()
            docPath = matchRef.path
            val payload = mapOf(
                "userId" to uid,
                "mode" to entry.mode.take(32),
                "placement" to entry.placement.coerceAtLeast(1),
                "totalTeams" to entry.totalTeams.coerceAtLeast(1),
                "kills" to entry.kills.coerceAtLeast(0),
                "damage" to entry.damage.coerceAtLeast(0),
                "goldEarned" to entry.goldEarned.coerceAtLeast(0),
                "diamondsEarned" to entry.diamondsEarned.coerceAtLeast(0),
                "rankDelta" to entry.rankDelta,
                "createdAt" to FieldValue.serverTimestamp()
            )
            matchRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMission(mission: MissionProgressEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/missions/${mission.missionId}"
        return try {
            val uid = requireUserId()
            val missionRef = db.collection("users").document(uid)
                .collection("missions").document(mission.missionId)
            docPath = missionRef.path
            val existingSnap = missionRef.get().await()
            if (existingSnap.exists()) {
                missionRef.update(
                    mapOf(
                        "progress" to mission.progress.coerceAtLeast(0),
                        "target" to mission.target.coerceAtLeast(1),
                        "claimed" to mission.claimed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                missionRef.set(
                    mapOf(
                        "userId" to uid,
                        "missionId" to mission.missionId,
                        "progress" to mission.progress.coerceAtLeast(0),
                        "target" to mission.target.coerceAtLeast(1),
                        "claimed" to mission.claimed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
