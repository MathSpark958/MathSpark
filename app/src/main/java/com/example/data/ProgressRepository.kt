package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AgeTier
import com.example.model.GameSession
import com.example.model.TierProgress
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

interface MathProgressRepository {
  val isCloudSynced: Boolean
  fun observeTierProgress(): Flow<Map<AgeTier, TierProgress>>
  fun observeRecentSessions(): Flow<List<GameSession>>
  suspend fun recordRoundResult(
    tier: AgeTier,
    level: Int,
    score: Int,
    correctCount: Int,
    totalAnswered: Int,
    bestStreak: Int,
    starsEarned: Int,
  ): Result<Unit>
}

class FirestoreProgressRepository(
  private val db: FirebaseFirestore,
  private val currentUserId: String,
  private val auth: FirebaseAuth = Firebase.auth,
) : MathProgressRepository {

  constructor(context: Context, currentUserId: String) : this(
    db = FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    currentUserId = currentUserId,
  )

  override val isCloudSynced: Boolean = true

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    check(uid == currentUserId) { "Signed-in user changed; refusing cross-user Firestore access." }
    return uid
  }

  override fun observeTierProgress(): Flow<Map<AgeTier, TierProgress>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/tier_progress"
    emitAll(
      db.collection("users").document(uid).collection("tier_progress")
        .snapshots()
        .map { snapshot ->
          val docs = snapshot.toObjects(
            TierProgress::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
          val byTier = docs.associateBy { AgeTier.fromId(it.tierId) }
          AgeTier.entries.associateWith { tier ->
            byTier[tier] ?: TierProgress(
              id = tier.id,
              userId = uid,
              tierId = tier.id,
              unlockedLevel = 1L,
            )
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  override fun observeRecentSessions(): Flow<List<GameSession>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/sessions"
    emitAll(
      db.collection("users").document(uid).collection("sessions")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .limit(20)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            GameSession::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  override suspend fun recordRoundResult(
    tier: AgeTier,
    level: Int,
    score: Int,
    correctCount: Int,
    totalAnswered: Int,
    bestStreak: Int,
    starsEarned: Int,
  ): Result<Unit> {
    val safeLevel = level.coerceIn(1, 5)
    val safeScore = score.coerceIn(0, 100000)
    val safeTotal = totalAnswered.coerceIn(0, 500)
    val safeCorrect = correctCount.coerceIn(0, safeTotal)
    val safeStreak = bestStreak.coerceIn(0, 500)
    val safeStars = starsEarned.coerceIn(0, 3)

    var currentPath = "users/$currentUserId/tier_progress/${tier.id}"
    return try {
      val uid = requireUserId()
      val tierDocRef = db.collection("users").document(uid)
        .collection("tier_progress").document(tier.id)
      currentPath = tierDocRef.path

      val existingSnap = tierDocRef.get().await()
      val nextUnlockCandidate = if (safeStars >= 1 && safeLevel < 5) safeLevel + 1 else safeLevel

      if (!existingSnap.exists()) {
        val createPayload = mapOf(
          "userId" to uid,
          "tierId" to tier.id,
          "unlockedLevel" to nextUnlockCandidate.toLong(),
          "highScore" to safeScore.toLong(),
          "bestStreak" to safeStreak.toLong(),
          "l1Stars" to (if (safeLevel == 1) safeStars.toLong() else 0L),
          "l2Stars" to (if (safeLevel == 2) safeStars.toLong() else 0L),
          "l3Stars" to (if (safeLevel == 3) safeStars.toLong() else 0L),
          "l4Stars" to (if (safeLevel == 4) safeStars.toLong() else 0L),
          "l5Stars" to (if (safeLevel == 5) safeStars.toLong() else 0L),
          "gamesPlayed" to 1L,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        tierDocRef.set(createPayload).await()
      } else {
        val currentUnlocked = (existingSnap.getLong("unlockedLevel") ?: 1L).toInt().coerceIn(1, 5)
        val currentHigh = (existingSnap.getLong("highScore") ?: 0L).toInt().coerceIn(0, 100000)
        val currentBestStreak = (existingSnap.getLong("bestStreak") ?: 0L).toInt().coerceIn(0, 500)
        val currentGames = (existingSnap.getLong("gamesPlayed") ?: 0L).toInt().coerceIn(0, 99999)
        val l1 = (existingSnap.getLong("l1Stars") ?: 0L).toInt().coerceIn(0, 3)
        val l2 = (existingSnap.getLong("l2Stars") ?: 0L).toInt().coerceIn(0, 3)
        val l3 = (existingSnap.getLong("l3Stars") ?: 0L).toInt().coerceIn(0, 3)
        val l4 = (existingSnap.getLong("l4Stars") ?: 0L).toInt().coerceIn(0, 3)
        val l5 = (existingSnap.getLong("l5Stars") ?: 0L).toInt().coerceIn(0, 3)

        val updatePayload = mapOf(
          "unlockedLevel" to maxOf(currentUnlocked, nextUnlockCandidate).toLong(),
          "highScore" to maxOf(currentHigh, safeScore).toLong(),
          "bestStreak" to maxOf(currentBestStreak, safeStreak).toLong(),
          "l1Stars" to (if (safeLevel == 1) maxOf(l1, safeStars) else l1).toLong(),
          "l2Stars" to (if (safeLevel == 2) maxOf(l2, safeStars) else l2).toLong(),
          "l3Stars" to (if (safeLevel == 3) maxOf(l3, safeStars) else l3).toLong(),
          "l4Stars" to (if (safeLevel == 4) maxOf(l4, safeStars) else l4).toLong(),
          "l5Stars" to (if (safeLevel == 5) maxOf(l5, safeStars) else l5).toLong(),
          "gamesPlayed" to (currentGames + 1).toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        tierDocRef.update(updatePayload).await()
      }

      val sessionDocRef = db.collection("users").document(uid)
        .collection("sessions").document()
      currentPath = sessionDocRef.path
      val sessionPayload = mapOf(
        "userId" to uid,
        "tierId" to tier.id,
        "level" to safeLevel.toLong(),
        "score" to safeScore.toLong(),
        "correctCount" to safeCorrect.toLong(),
        "totalAnswered" to safeTotal.toLong(),
        "bestStreak" to safeStreak.toLong(),
        "starsEarned" to safeStars.toLong(),
        "createdAt" to FieldValue.serverTimestamp(),
      )
      sessionDocRef.set(sessionPayload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, currentPath)
      Result.failure(e)
    }
  }
}

class GuestProgressRepository : MathProgressRepository {
  override val isCloudSynced: Boolean = false

  private val progressFlow = MutableStateFlow(
    AgeTier.entries.associateWith { tier ->
      TierProgress(id = tier.id, userId = "guest", tierId = tier.id, unlockedLevel = 1L)
    }
  )
  private val sessionsFlow = MutableStateFlow<List<GameSession>>(emptyList())

  override fun observeTierProgress(): Flow<Map<AgeTier, TierProgress>> = progressFlow

  override fun observeRecentSessions(): Flow<List<GameSession>> = sessionsFlow

  override suspend fun recordRoundResult(
    tier: AgeTier,
    level: Int,
    score: Int,
    correctCount: Int,
    totalAnswered: Int,
    bestStreak: Int,
    starsEarned: Int,
  ): Result<Unit> {
    val safeLevel = level.coerceIn(1, 5)
    val currentMap = progressFlow.value.toMutableMap()
    val existing = currentMap[tier] ?: TierProgress(id = tier.id, userId = "guest", tierId = tier.id)
    val nextUnlock = if (starsEarned >= 1 && safeLevel < 5) safeLevel + 1 else safeLevel
    currentMap[tier] = existing.copy(
      unlockedLevel = maxOf(existing.unlockedLevel, nextUnlock.toLong()),
      highScore = maxOf(existing.highScore, score.toLong()),
      bestStreak = maxOf(existing.bestStreak, bestStreak.toLong()),
      l1Stars = if (safeLevel == 1) maxOf(existing.l1Stars, starsEarned.toLong()) else existing.l1Stars,
      l2Stars = if (safeLevel == 2) maxOf(existing.l2Stars, starsEarned.toLong()) else existing.l2Stars,
      l3Stars = if (safeLevel == 3) maxOf(existing.l3Stars, starsEarned.toLong()) else existing.l3Stars,
      l4Stars = if (safeLevel == 4) maxOf(existing.l4Stars, starsEarned.toLong()) else existing.l4Stars,
      l5Stars = if (safeLevel == 5) maxOf(existing.l5Stars, starsEarned.toLong()) else existing.l5Stars,
      gamesPlayed = existing.gamesPlayed + 1L,
    )
    progressFlow.value = currentMap

    val newSession = GameSession(
      id = UUID.randomUUID().toString(),
      userId = "guest",
      tierId = tier.id,
      level = safeLevel.toLong(),
      score = score.toLong(),
      correctCount = correctCount.toLong(),
      totalAnswered = totalAnswered.toLong(),
      bestStreak = bestStreak.toLong(),
      starsEarned = starsEarned.toLong(),
      createdAt = Timestamp.now(),
    )
    sessionsFlow.value = (listOf(newSession) + sessionsFlow.value).take(20)
    return Result.success(Unit)
  }
}
