package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.GameEngine
import com.example.model.Announcement
import com.example.model.CloudQuestion
import com.example.model.FriendRequest
import com.example.model.LeaderboardEntry
import com.example.model.MatchRecord
import com.example.model.MatchmakingEntry
import com.example.model.QuizRoom
import com.example.model.Report
import com.example.model.RoomMessage
import com.example.model.RoomPlayer
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class IqFirestoreRepository(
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
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("sobhybider@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    suspend fun checkAdminAccess(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email.equals("sobhybider@gmail.com", ignoreCase = true) && user.isEmailVerified) return true
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    // --- USER PROFILE & SYNC ---

    suspend fun ensureUserProfileExists(
        defaultUsername: String,
        avatarId: String,
        country: String,
        initialXp: Long = 0L,
        initialPoints: Long = 0L
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val existingSnap = userRef.get().await()
            val safeUsername = defaultUsername.trim().take(30).let { if (it.length >= 2) it else "لاعب_ذكي" }
            val safeCountry = country.trim().take(10).ifBlank { "EG" }
            val safeAvatar = avatarId.ifBlank { "avatar_brain" }

            if (!existingSnap.exists()) {
                val lvl = GameEngine.levelFromXp(initialXp).toLong()
                val today = GameEngine.todayKey()
                val userPayload = mapOf(
                    "userId" to uid,
                    "username" to safeUsername,
                    "avatarId" to safeAvatar,
                    "country" to safeCountry,
                    "xp" to initialXp.coerceAtLeast(0L),
                    "level" to lvl,
                    "totalPoints" to initialPoints.coerceAtLeast(0L),
                    "weeklyPoints" to initialPoints.coerceAtLeast(0L),
                    "monthlyPoints" to initialPoints.coerceAtLeast(0L),
                    "wins" to 0L,
                    "losses" to 0L,
                    "matchesPlayed" to 0L,
                    "correctAnswers" to 0L,
                    "totalAnswers" to 0L,
                    "bestStreak" to 0L,
                    "dailyStreak" to 1L,
                    "lastLoginDay" to today,
                    "banned" to false,
                    "blockedUids" to emptyList<String>(),
                    "unlockedBadges" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()

                val lbPayload = mapOf(
                    "userId" to uid,
                    "username" to safeUsername,
                    "avatarId" to safeAvatar,
                    "country" to safeCountry,
                    "xp" to initialXp.coerceAtLeast(0L),
                    "level" to lvl,
                    "totalPoints" to initialPoints.coerceAtLeast(0L),
                    "weeklyPoints" to initialPoints.coerceAtLeast(0L),
                    "monthlyPoints" to initialPoints.coerceAtLeast(0L),
                    "wins" to 0L,
                    "losses" to 0L,
                    "matchesPlayed" to 0L,
                    "correctAnswers" to 0L,
                    "totalAnswers" to 0L,
                    "bestStreak" to 0L,
                    "online" to true,
                    "banned" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("leaderboard").document(uid).set(lbPayload).await()
            } else {
                db.collection("leaderboard").document(uid)
                    .update(mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
            }
            val loaded = userRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid, username = safeUsername, avatarId = safeAvatar, country = safeCountry)
            Result.success(loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.GET, "users/$uid")
                }
                throw error
            }

    fun observeMatchHistory(uid: String): Flow<List<MatchRecord>> =
        db.collection("users").document(uid).collection("matches")
            .snapshots()
            .map { snap ->
                snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "users/$uid/matches")
                }
                throw error
            }

    suspend fun updateProfileIdentity(username: String, avatarId: String, country: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeName = username.trim().take(30)
        if (safeName.length < 2) return Result.failure(IllegalArgumentException("اسم المستخدم قصير جداً"))
        val safeCountry = country.trim().take(10).ifBlank { "EG" }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to safeName,
                    "avatarId" to avatarId,
                    "country" to safeCountry,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "username" to safeName,
                    "avatarId" to avatarId,
                    "country" to safeCountry,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun recordMatchToCloud(
        mode: String,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        maxStreak: Int,
        won: Boolean,
        xpEarned: Int,
        newBadges: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userRef = db.collection("users").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)
        return try {
            val matchRef = userRef.collection("matches").document()
            matchRef.set(
                mapOf(
                    "mode" to mode.take(40),
                    "score" to score.toLong().coerceAtLeast(0L),
                    "correctCount" to correctCount.toLong().coerceAtLeast(0L),
                    "totalQuestions" to totalQuestions.toLong().coerceIn(1L, 100L),
                    "maxStreak" to maxStreak.toLong().coerceAtLeast(0L),
                    "won" to won,
                    "xpEarned" to xpEarned.toLong().coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val snap = userRef.get().await()
            if (snap.exists()) {
                val oldXp = snap.getLong("xp") ?: 0L
                val newXp = oldXp + xpEarned
                val newLevel = GameEngine.levelFromXp(newXp).toLong()
                val oldBest = snap.getLong("bestStreak") ?: 0L
                val newBest = maxOf(oldBest, maxStreak.toLong())
                val existingBadges = (snap.get("unlockedBadges") as? List<*>)
                    ?.mapNotNull { it as? String } ?: emptyList()
                val mergedBadges = (existingBadges + newBadges).distinct().take(40)

                val profileUpdates = mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalPoints" to FieldValue.increment(score.toLong()),
                    "weeklyPoints" to FieldValue.increment(score.toLong()),
                    "monthlyPoints" to FieldValue.increment(score.toLong()),
                    "wins" to FieldValue.increment(if (won) 1L else 0L),
                    "losses" to FieldValue.increment(if (won) 0L else 1L),
                    "matchesPlayed" to FieldValue.increment(1L),
                    "correctAnswers" to FieldValue.increment(correctCount.toLong()),
                    "totalAnswers" to FieldValue.increment(totalQuestions.toLong()),
                    "bestStreak" to newBest,
                    "unlockedBadges" to mergedBadges,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(profileUpdates).await()

                lbRef.update(
                    mapOf(
                        "xp" to newXp,
                        "level" to newLevel,
                        "totalPoints" to FieldValue.increment(score.toLong()),
                        "weeklyPoints" to FieldValue.increment(score.toLong()),
                        "monthlyPoints" to FieldValue.increment(score.toLong()),
                        "wins" to FieldValue.increment(if (won) 1L else 0L),
                        "losses" to FieldValue.increment(if (won) 0L else 1L),
                        "matchesPlayed" to FieldValue.increment(1L),
                        "correctAnswers" to FieldValue.increment(correctCount.toLong()),
                        "totalAnswers" to FieldValue.increment(totalQuestions.toLong()),
                        "bestStreak" to newBest,
                        "online" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/matches")
            Result.failure(e)
        }
    }

    // --- LEADERBOARD & SOCIAL ---

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereEqualTo("banned", false)
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.totalPoints }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "leaderboard")
                throw error
            }

    fun observeFriendRequests(uid: String): Flow<List<FriendRequest>> =
        db.collection("friend_requests")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.LIST, "friend_requests")
                }
                throw error
            }

    suspend fun sendFriendRequest(
        fromProfile: UserProfile,
        targetUser: LeaderboardEntry
    ): Result<Unit> {
        val uid = requireUserId()
        if (targetUser.userId == uid) return Result.failure(IllegalArgumentException("لا يمكنك إضافة نفسك"))
        return try {
            val reqRef = db.collection("friend_requests").document()
            reqRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromUsername" to fromProfile.username.take(30),
                    "fromAvatarId" to fromProfile.avatarId,
                    "toUid" to targetUser.userId,
                    "toUsername" to targetUser.username.take(30),
                    "status" to "pending",
                    "memberUids" to listOf(uid, targetUser.userId),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friend_requests")
            Result.failure(e)
        }
    }

    suspend fun respondToFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        requireUserId()
        return try {
            db.collection("friend_requests").document(requestId).update(
                mapOf(
                    "status" to if (accept) "accepted" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUid: String): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "blockedUids" to FieldValue.arrayUnion(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun submitReport(reportedUid: String, reason: String, roomId: String? = null): Result<Unit> {
        val uid = requireUserId()
        val safeReason = reason.trim().take(300)
        if (safeReason.length < 3) return Result.failure(IllegalArgumentException("يرجى كتابة سبب الإبلاغ"))
        return try {
            val payload = buildMap<String, Any> {
                put("reporterId", uid)
                put("reportedUid", reportedUid)
                put("reason", safeReason)
                if (!roomId.isNullOrBlank()) put("roomId", roomId)
                put("status", "open")
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("reports").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    // --- MULTIPLAYER ROOMS & MATCHMAKING ---

    fun observePublicRooms(): Flow<List<QuizRoom>> =
        db.collection("rooms")
            .whereEqualTo("isPublic", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status != "finished" }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "rooms")
                throw error
            }

    fun observeRoom(roomId: String): Flow<QuizRoom?> =
        db.collection("rooms").document(roomId)
            .snapshots()
            .map { snap -> snap.toObject(QuizRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.GET, "rooms/$roomId")
                throw error
            }

    fun observeRoomPlayers(roomId: String): Flow<List<RoomPlayer>> =
        db.collection("rooms").document(roomId).collection("players")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.kicked }
                    .sortedByDescending { it.score }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "rooms/$roomId/players")
                throw error
            }

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> =
        db.collection("rooms").document(roomId).collection("messages")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "rooms/$roomId/messages")
                throw error
            }

    suspend fun createRoom(
        hostProfile: UserProfile,
        mode: String,
        isPublic: Boolean,
        maxPlayers: Int,
        questionCount: Int,
        categories: List<String>,
        difficulties: List<String>,
        timeLimitSec: Int,
        isSpeedPoints: Boolean,
        questionIds: List<String>
    ): Result<QuizRoom> {
        val uid = requireUserId()
        val roomRef = db.collection("rooms").document()
        val code = "IQ" + Random.nextInt(1000, 9999)
        return try {
            val payload = mapOf(
                "hostUid" to uid,
                "roomCode" to code,
                "mode" to mode,
                "isPublic" to isPublic,
                "allowJoin" to true,
                "status" to "waiting",
                "maxPlayers" to maxPlayers.coerceIn(2, 8).toLong(),
                "questionCount" to questionCount.coerceIn(1, 100).toLong(),
                "categories" to categories.take(18).ifEmpty { listOf("general") },
                "difficulties" to difficulties.take(4).ifEmpty { listOf("easy", "medium") },
                "timeLimitSec" to timeLimitSec.coerceIn(0, 60).toLong(),
                "pointsMode" to if (isSpeedPoints) "speed" else "standard",
                "currentQuestionIndex" to 0L,
                "questionIds" to questionIds.take(100),
                "memberUids" to listOf(uid),
                "spectatorUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()

            roomRef.collection("players").document(uid).set(
                mapOf(
                    "roomId" to roomRef.id,
                    "userId" to uid,
                    "username" to hostProfile.username.take(30),
                    "avatarId" to hostProfile.avatarId,
                    "ready" to true,
                    "score" to 0L,
                    "currentAnswerIndex" to -1L,
                    "lastQuestionAnswered" to -1L,
                    "streak" to 0L,
                    "correctCount" to 0L,
                    "kicked" to false,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val created = roomRef.get().await()
                .toObject(QuizRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: QuizRoom(id = roomRef.id, hostUid = uid, roomCode = code, mode = mode)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/${roomRef.id}")
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(code: String, profile: UserProfile, asSpectator: Boolean = false): Result<QuizRoom> {
        requireUserId()
        val normalized = code.trim().uppercase()
        return try {
            val snap = db.collection("rooms")
                .whereEqualTo("isPublic", true)
                .get()
                .await()
            // Also check my rooms or direct room lookup if private
            val matchedDoc = snap.documents.firstOrNull {
                it.getString("roomCode")?.equals(normalized, ignoreCase = true) == true
            }
            if (matchedDoc != null) {
                val room = matchedDoc.toObject(QuizRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return Result.failure(IllegalStateException("الغرفة غير صالحة"))
                return joinRoomById(room.id, profile, asSpectator)
            }
            Result.failure(IllegalStateException("لم يتم العثور على غرفة عامة بهذا الكود. أدخل معرف الغرفة مباشرة أو تأكد من أن الغرفة مفتوحة."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "rooms")
            Result.failure(e)
        }
    }

    suspend fun joinRoomById(roomId: String, profile: UserProfile, asSpectator: Boolean = false): Result<QuizRoom> {
        val uid = requireUserId()
        val roomRef = db.collection("rooms").document(roomId)
        return try {
            val snap = roomRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("الغرفة غير موجودة"))
            val room = snap.toObject(QuizRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("تعذر قراءة بيانات الغرفة"))

            if (asSpectator) {
                roomRef.update(
                    mapOf(
                        "spectatorUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(room)
            }

            if (uid !in room.memberUids) {
                if (!room.allowJoin || room.status != "waiting") {
                    return Result.failure(IllegalStateException("الغرفة مغلقة أو بدأت بالفعل"))
                }
                if (room.memberUids.size >= room.maxPlayers) {
                    return Result.failure(IllegalStateException("الغرفة مكتملة العدد"))
                }
                roomRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val playerRef = roomRef.collection("players").document(uid)
            val playerSnap = playerRef.get().await()
            if (!playerSnap.exists()) {
                playerRef.set(
                    mapOf(
                        "roomId" to roomId,
                        "userId" to uid,
                        "username" to profile.username.take(30),
                        "avatarId" to profile.avatarId,
                        "ready" to false,
                        "score" to 0L,
                        "currentAnswerIndex" to -1L,
                        "lastQuestionAnswered" to -1L,
                        "streak" to 0L,
                        "correctCount" to 0L,
                        "kicked" to false,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun setPlayerReady(roomId: String, ready: Boolean): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("rooms").document(roomId)
                .collection("players").document(uid)
                .update(mapOf("ready" to ready, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId/players/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateRoomHostSettings(
        roomId: String,
        allowJoin: Boolean,
        isPublic: Boolean,
        questionCount: Int,
        timeLimitSec: Int
    ): Result<Unit> {
        requireUserId()
        return try {
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "allowJoin" to allowJoin,
                    "isPublic" to isPublic,
                    "questionCount" to questionCount.coerceIn(1, 100).toLong(),
                    "timeLimitSec" to timeLimitSec.coerceIn(0, 60).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun startRoomMatch(roomId: String, questionIds: List<String>): Result<Unit> {
        requireUserId()
        return try {
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "status" to "playing",
                    "allowJoin" to false,
                    "currentQuestionIndex" to 0L,
                    "questionIds" to questionIds.take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun advanceRoomQuestion(roomId: String, nextIndex: Int): Result<Unit> {
        requireUserId()
        return try {
            db.collection("rooms").document(roomId).update(
                mapOf(
                    "currentQuestionIndex" to nextIndex.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun finishRoomMatch(roomId: String, winnerUid: String?): Result<Unit> {
        requireUserId()
        return try {
            val payload = buildMap<String, Any> {
                put("status", "finished")
                if (!winnerUid.isNullOrBlank()) put("winnerUid", winnerUid)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("rooms").document(roomId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun submitRoomAnswer(
        roomId: String,
        questionIndex: Int,
        chosenIndex: Int,
        newScore: Int,
        newStreak: Int,
        newCorrectCount: Int
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("rooms").document(roomId)
                .collection("players").document(uid)
                .update(
                    mapOf(
                        "currentAnswerIndex" to chosenIndex.coerceIn(-1, 3).toLong(),
                        "lastQuestionAnswered" to questionIndex.toLong(),
                        "score" to newScore.toLong().coerceAtLeast(0L),
                        "streak" to newStreak.toLong().coerceAtLeast(0L),
                        "correctCount" to newCorrectCount.toLong().coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId/players/$uid")
            Result.failure(e)
        }
    }

    suspend fun kickPlayerFromRoom(roomId: String, targetUid: String): Result<Unit> {
        requireUserId()
        return try {
            db.collection("rooms").document(roomId)
                .collection("players").document(targetUid)
                .update(mapOf("kicked" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId/players/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            db.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(
        roomId: String,
        profile: UserProfile,
        text: String,
        reaction: String? = null
    ): Result<Unit> {
        val uid = requireUserId()
        val safeText = text.trim().take(300)
        if (safeText.isBlank() && reaction.isNullOrBlank()) return Result.success(Unit)
        return try {
            val payload = buildMap<String, Any> {
                put("roomId", roomId)
                put("senderId", uid)
                put("senderName", profile.username.take(30))
                put("senderAvatar", profile.avatarId)
                put("text", safeText)
                if (!reaction.isNullOrBlank()) put("reaction", reaction.take(16))
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("rooms").document(roomId)
                .collection("messages").document()
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$roomId/messages")
            Result.failure(e)
        }
    }

    // --- MATCHMAKING QUEUE (1v1 RANDOM & QUICK DUEL) ---

    suspend fun findOrEnterMatchmaking(
        profile: UserProfile,
        isQuickDuel: Boolean,
        questionIds: List<String>
    ): Result<String> {
        val uid = requireUserId()
        return try {
            val waitingSnap = db.collection("matchmaking_queue")
                .whereEqualTo("status", "waiting")
                .get()
                .await()

            val candidate = waitingSnap.documents
                .mapNotNull { it.toObject(MatchmakingEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .filter { it.userId != uid && it.userId.isNotBlank() }
                .minByOrNull { kotlin.math.abs(it.level - profile.level) }

            if (candidate != null) {
                val roomRes = createRoom(
                    hostProfile = profile,
                    mode = if (isQuickDuel) "duel" else "random",
                    isPublic = true,
                    maxPlayers = 2,
                    questionCount = if (isQuickDuel) 5 else 10,
                    categories = listOf("general", "science", "logic", "history", "sports"),
                    difficulties = listOf("easy", "medium", "hard"),
                    timeLimitSec = 15,
                    isSpeedPoints = true,
                    questionIds = questionIds.take(if (isQuickDuel) 5 else 10)
                )
                val room = roomRes.getOrThrow()
                db.collection("matchmaking_queue").document(candidate.userId).update(
                    mapOf(
                        "status" to "matched",
                        "roomId" to room.id,
                        "opponentUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(room.id)
            }

            db.collection("matchmaking_queue").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "username" to profile.username.take(30),
                    "avatarId" to profile.avatarId,
                    "level" to profile.level.coerceIn(1L, 200L),
                    "totalPoints" to profile.totalPoints.coerceAtLeast(0L),
                    "status" to "waiting",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success("") // Empty string indicates waiting in queue
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "matchmaking_queue/$uid")
            Result.failure(e)
        }
    }

    fun observeMyMatchmaking(uid: String): Flow<MatchmakingEntry?> =
        db.collection("matchmaking_queue").document(uid)
            .snapshots()
            .map { it.toObject(MatchmakingEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(unwrapped, OperationType.GET, "matchmaking_queue/$uid")
                }
                throw error
            }

    suspend fun cancelMatchmaking(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            db.collection("matchmaking_queue").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "matchmaking_queue/$uid")
            Result.failure(e)
        }
    }

    // --- CLOUD QUESTIONS, ANNOUNCEMENTS & ADMIN PANEL ---

    fun observeApprovedCloudQuestions(): Flow<List<CloudQuestion>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        db.collection("questions")
            .whereEqualTo("approved", true)
            .snapshots()
            .map { snap -> snap.toObjects(CloudQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "questions")
                throw error
            }
            .collect { emit(it) }
    }

    fun observeActiveAnnouncements(): Flow<List<Announcement>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        db.collection("announcements")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val unwrapped = error.unwrapFirestoreException()
                handleFirestoreError(unwrapped, OperationType.LIST, "announcements")
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun adminFetchAllQuestions(): Result<List<CloudQuestion>> {
        requireUserId()
        return try {
            val snap = db.collection("questions").get().await()
            Result.success(snap.toObjects(CloudQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "questions")
            Result.failure(e)
        }
    }

    suspend fun adminSaveQuestion(question: CloudQuestion): Result<Unit> {
        val uid = requireUserId()
        return try {
            if (question.id.isBlank()) {
                db.collection("questions").document().set(question.toCreateMap(uid)).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("categoryId", question.categoryId)
                    put("difficulty", question.difficulty)
                    put("type", question.type)
                    put("promptAr", question.promptAr)
                    put("optionsAr", question.optionsAr)
                    put("correctIndex", question.correctIndex)
                    if (!question.explanationAr.isNullOrBlank()) put("explanationAr", question.explanationAr)
                    if (!question.imageUrl.isNullOrBlank()) put("imageUrl", question.imageUrl)
                    put("approved", question.approved)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                db.collection("questions").document(question.id).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "questions")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteQuestion(questionId: String): Result<Unit> {
        requireUserId()
        return try {
            db.collection("questions").document(questionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "questions/$questionId")
            Result.failure(e)
        }
    }

    suspend fun adminFetchAllUsers(): Result<List<UserProfile>> {
        requireUserId()
        return try {
            val snap = db.collection("users").get().await()
            Result.success(snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserBan(targetUid: String, banned: Boolean): Result<Unit> {
        requireUserId()
        return try {
            db.collection("users").document(targetUid)
                .update(mapOf("banned" to banned, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            db.collection("leaderboard").document(targetUid)
                .update(mapOf("banned" to banned, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun adminFetchReports(): Result<List<Report>> {
        requireUserId()
        return try {
            val snap = db.collection("reports").get().await()
            Result.success(snap.toObjects(Report::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "reports")
            Result.failure(e)
        }
    }

    suspend fun adminBroadcastAnnouncement(title: String, body: String): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.trim().take(100),
                    "body" to body.trim().take(500),
                    "createdBy" to uid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }
}
