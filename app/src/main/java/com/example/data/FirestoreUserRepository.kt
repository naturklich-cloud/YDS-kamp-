package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.CustomQuestion
import com.example.model.DailyTaskLog
import com.example.model.ExamAttempt
import com.example.model.MistakeRecord
import com.example.model.ReadingArticle
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.model.VocabProgress
import com.example.model.VocabStatus
import com.example.model.YdsQuestion
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreUserRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(expectedUid: String? = null): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("Devam etmek için Google ile giriş yapmalısınız.")
    if (expectedUid != null) {
      check(uid == expectedUid) { "Oturum değişti; işlem güvenlik nedeniyle reddedildi." }
    }
    return uid
  }

  fun sanitizeQuestionDocId(raw: String): String = sanitizeDocId(raw)

  private fun sanitizeDocId(raw: String): String {
    val cleaned = raw.replace(DOC_ID_INVALID_CHARS, "_")
    return cleaned.take(120).ifBlank { "item_${System.currentTimeMillis()}" }
  }

  companion object {
    private val DOC_ID_INVALID_CHARS = Regex("[^a-zA-Z0-9_\\-]")
  }

  private fun userDoc(uid: String) = db.collection("users").document(uid)

  private fun sharedQuestionsCol() = db.collection("sharedQuestions")

  private fun sharedReadingArticlesCol() = db.collection("sharedReadingArticles")

  private suspend fun ensureUserProfileDocExists(uid: String, displayName: String? = null) {
    val docRef = userDoc(uid)
    val existing = docRef.get().await()
    if (!existing.exists()) {
      val resolvedName = displayName?.takeIf { it.isNotBlank() }
        ?: auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: "YDS Adayı"
      val profile = UserProfile(
        userId = uid,
        displayName = resolvedName,
        targetScore = 80L,
        reminderEnabled = true,
        reminderHour = 20L,
        reminderMinute = 0L,
        reminderIntervalDays = 1L,
        dailyStreak = 0L,
      )
      docRef.set(profile.toCreateMap(uid)).await()
    }
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid"
    emitAll(
      userDoc(uid).snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }.flowOn(Dispatchers.Default)

  suspend fun ensureUserProfile(userId: String, displayName: String?): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      ensureUserProfileDocExists(uid, displayName)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateTargetScore(userId: String, targetScore: Long): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      ensureUserProfileDocExists(uid)
      userDoc(uid).update(
        mapOf(
          "targetScore" to targetScore.coerceIn(50L, 100L),
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun updateReminderSettings(
    userId: String,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    intervalDays: Int,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      ensureUserProfileDocExists(uid)
      userDoc(uid).update(
        mapOf(
          "reminderEnabled" to enabled,
          "reminderHour" to hour.toLong().coerceIn(0L, 23L),
          "reminderMinute" to minute.toLong().coerceIn(0L, 59L),
          "reminderIntervalDays" to intervalDays.toLong().coerceIn(1L, 7L),
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun updateStudyPlanSettings(
    userId: String,
    targetScore: Long,
    examDateEpochMs: Long?,
    dailyPlanEnabled: Boolean,
    dailyPlanHour: Int,
    dailyPlanMinute: Int,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      ensureUserProfileDocExists(uid)
      val updates = buildMap<String, Any> {
        put("targetScore", targetScore.coerceIn(50L, 100L))
        if (examDateEpochMs != null && examDateEpochMs >= 0L) {
          put("examDateEpochMs", examDateEpochMs)
        } else {
          put("examDateEpochMs", FieldValue.delete())
        }
        put("dailyPlanEnabled", dailyPlanEnabled)
        put("dailyPlanHour", dailyPlanHour.toLong().coerceIn(0L, 23L))
        put("dailyPlanMinute", dailyPlanMinute.toLong().coerceIn(0L, 59L))
        put("updatedAt", FieldValue.serverTimestamp())
      }
      userDoc(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun savePlacementResult(
    userId: String,
    placementScore: Long,
    recommendedTargetScore: Long,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      ensureUserProfileDocExists(uid)
      userDoc(uid).update(
        mapOf(
          "lastPlacementScore" to placementScore.coerceIn(0L, 100L),
          "recommendedTargetScore" to recommendedTargetScore.coerceIn(50L, 100L),
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun setReadArticleIds(userId: String, articleIds: Set<String>): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      ensureUserProfileDocExists(uid)
      val safeList = articleIds
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .take(500)
      userDoc(uid).update(
        mapOf(
          "readArticleIds" to safeList,
          "updatedAt" to FieldValue.serverTimestamp(),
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

  fun observeDailyTaskLog(userId: String, dateKey: String): Flow<DailyTaskLog?> = flow {
    val uid = requireUserId(userId)
    val safeKey = sanitizeDocId(dateKey).take(10)
    val path = "users/$uid/dailyTaskLogs/$safeKey"
    emitAll(
      userDoc(uid).collection("dailyTaskLogs").document(safeKey)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(DailyTaskLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }.flowOn(Dispatchers.Default)

  fun observeDailyTaskLogs(userId: String): Flow<List<DailyTaskLog>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/dailyTaskLogs"
    emitAll(
      userDoc(uid).collection("dailyTaskLogs")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(DailyTaskLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.dateKey }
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
  }.flowOn(Dispatchers.Default)

  suspend fun toggleDailyTaskCompletion(
    userId: String,
    dateKey: String,
    taskId: String,
    completed: Boolean,
    targetQuestionCount: Int,
    targetVocabCount: Int,
  ): Result<Unit> {
    val safeKey = sanitizeDocId(dateKey).take(10)
    val docRef = userDoc(userId).collection("dailyTaskLogs").document(safeKey)
    val path = docRef.path
    return try {
      val uid = requireUserId(userId)
      val snap = docRef.get().await()
      val currentIds = if (snap.exists()) {
        (snap.get("completedTaskIds") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableSet()
          ?: mutableSetOf()
      } else {
        mutableSetOf()
      }
      if (completed) {
        currentIds.add(taskId)
      } else {
        currentIds.remove(taskId)
      }
      val safeList = currentIds.take(10)
      val safeQ = targetQuestionCount.toLong().coerceIn(5L, 100L)
      val safeV = targetVocabCount.toLong().coerceIn(5L, 100L)

      if (snap.exists()) {
        docRef.update(
          mapOf(
            "completedTaskIds" to safeList,
            "targetQuestionCount" to safeQ,
            "targetVocabCount" to safeV,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val log = DailyTaskLog(
          userId = uid,
          dateKey = safeKey,
          completedTaskIds = safeList,
          targetQuestionCount = safeQ,
          targetVocabCount = safeV,
        )
        docRef.set(log.toCreateMap(uid)).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeExamAttempts(userId: String): Flow<List<ExamAttempt>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/examAttempts"
    emitAll(
      userDoc(uid).collection("examAttempts")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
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
  }.flowOn(Dispatchers.Default)

  suspend fun recordExamAttempt(userId: String, attempt: ExamAttempt): Result<Unit> {
    val docRef = userDoc(userId).collection("examAttempts").document()
    val path = docRef.path
    return try {
      val uid = requireUserId(userId)
      docRef.set(attempt.toCreateMap(uid)).await()

      // Update study streak if today is a new study day
      val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
      val profileSnap = userDoc(uid).get().await()
      if (profileSnap.exists()) {
        val lastDay = profileSnap.getString("lastStudyDay")
        val currentStreak = profileSnap.getLong("dailyStreak") ?: 0L
        if (lastDay != todayStr) {
          userDoc(uid).update(
            mapOf(
              "dailyStreak" to (currentStreak + 1L).coerceAtMost(10000L),
              "lastStudyDay" to todayStr,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun setExamAttemptPinned(
    userId: String,
    attemptId: String,
    pinned: Boolean,
  ): Result<Unit> {
    val safeId = sanitizeDocId(attemptId)
    val docRef = userDoc(userId).collection("examAttempts").document(safeId)
    val path = docRef.path
    return try {
      requireUserId(userId)
      docRef.update(
        mapOf(
          "pinnedToActive" to pinned,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteExamAttempt(userId: String, attemptId: String): Result<Unit> {
    val safeId = sanitizeDocId(attemptId)
    val docRef = userDoc(userId).collection("examAttempts").document(safeId)
    val path = docRef.path
    return try {
      requireUserId(userId)
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteExamAttempts(userId: String, attemptIds: List<String>): Result<Int> {
    val validIds = attemptIds.map { sanitizeDocId(it) }.filter { it.isNotBlank() }.distinct()
    if (validIds.isEmpty()) return Result.success(0)
    val path = "users/$userId/examAttempts"
    return try {
      val uid = requireUserId(userId)
      var deleted = 0
      validIds.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { id ->
          batch.delete(userDoc(uid).collection("examAttempts").document(id))
          deleted++
        }
        batch.commit().await()
      }
      Result.success(deleted)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeMistakes(userId: String): Flow<List<MistakeRecord>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/mistakes"
    emitAll(
      userDoc(uid).collection("mistakes")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(MistakeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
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
  }.flowOn(Dispatchers.Default)

  suspend fun upsertMistake(
    userId: String,
    question: YdsQuestion,
    selectedIndex: Int,
  ): Result<Unit> {
    val safeId = sanitizeDocId(question.id)
    val docRef = userDoc(userId).collection("mistakes").document(safeId)
    val path = docRef.path
    return try {
      val uid = requireUserId(userId)
      val existing = docRef.get().await()
      val safeOptions = if (question.options.size == 5) {
        question.options
      } else {
        List(5) { idx -> question.options.getOrElse(idx) { "${'A' + idx})" } }
      }
      if (existing.exists()) {
        val currentWrongCount = existing.getLong("wrongCount") ?: 1L
        docRef.update(
          mapOf(
            "selectedIndex" to selectedIndex.toLong().coerceIn(0L, 4L),
            "wrongCount" to (currentWrongCount + 1L).coerceAtMost(1000L),
            "resolved" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val payload = buildMap<String, Any> {
          put("userId", uid)
          put("questionId", safeId)
          put("category", question.category.name)
          question.passage?.takeIf { it.isNotBlank() }?.take(6000)?.let { put("passage", it) }
          put("stem", question.stem.take(2000).ifBlank { "Soru" })
          question.examTag.takeIf { it.isNotBlank() }?.take(100)?.let { put("examTag", it) }
          put("options", safeOptions)
          put("correctIndex", question.correctIndex.toLong().coerceIn(0L, 4L))
          put("selectedIndex", selectedIndex.toLong().coerceIn(0L, 4L))
          question.explanation.takeIf { it.isNotBlank() }?.take(3000)?.let { put("explanation", it) }
          put("wrongCount", 1L)
          put("resolved", false)
          put("createdAt", FieldValue.serverTimestamp())
          put("updatedAt", FieldValue.serverTimestamp())
        }
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateMistakeExplanation(userId: String, mistakeId: String, explanation: String): Result<Unit> {
    val safeId = sanitizeDocId(mistakeId)
    val docRef = userDoc(userId).collection("mistakes").document(safeId)
    val path = docRef.path
    return try {
      requireUserId(userId)
      docRef.update(
        mapOf(
          "explanation" to explanation.take(3000),
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun updateRepairedMistakeIfPresent(userId: String, question: YdsQuestion): Result<Unit> {
    val safeId = sanitizeDocId(question.id)
    val docRef = userDoc(userId).collection("mistakes").document(safeId)
    val path = docRef.path
    return try {
      requireUserId(userId)
      val existing = docRef.get().await()
      if (!existing.exists()) return Result.success(Unit)
      val safeOptions = if (question.options.size == 5) {
        question.options
      } else {
        List(5) { idx -> question.options.getOrElse(idx) { "${'A' + idx})" } }
      }
      val updates = buildMap<String, Any> {
        put("category", question.category.name)
        val cleanPassage = question.cleanPassage()
        if (!cleanPassage.isNullOrBlank()) {
          put("passage", cleanPassage.take(6000))
        } else {
          put("passage", FieldValue.delete())
        }
        put("stem", question.stem.take(2000).ifBlank { "Soru" })
        put("options", safeOptions)
        put("correctIndex", question.correctIndex.toLong().coerceIn(0L, 4L))
        val cleanExplanation = question.cleanExplanation()
        if (cleanExplanation.isNotBlank()) {
          put("explanation", cleanExplanation.take(3000))
        }
        put("updatedAt", FieldValue.serverTimestamp())
      }
      docRef.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun setMistakeResolved(userId: String, mistakeId: String, resolved: Boolean): Result<Unit> {
    val safeId = sanitizeDocId(mistakeId)
    val docRef = userDoc(userId).collection("mistakes").document(safeId)
    val path = docRef.path
    return try {
      requireUserId(userId)
      docRef.update(
        mapOf(
          "resolved" to resolved,
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun deleteMistake(userId: String, mistakeId: String): Result<Unit> {
    val safeId = sanitizeDocId(mistakeId)
    val docRef = userDoc(userId).collection("mistakes").document(safeId)
    val path = docRef.path
    return try {
      requireUserId(userId)
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeVocabProgress(userId: String): Flow<Map<String, VocabProgress>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/vocabProgress"
    emitAll(
      userDoc(uid).collection("vocabProgress")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(VocabProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .associateBy { it.cardId.ifBlank { it.id } }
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
  }.flowOn(Dispatchers.Default)

  suspend fun setVocabStatus(
    userId: String,
    card: VocabCard,
    targetStatus: VocabStatus,
  ): Result<Unit> {
    val safeId = sanitizeDocId(card.id)
    val docRef = userDoc(userId).collection("vocabProgress").document(safeId)
    val path = docRef.path
    return try {
      val uid = requireUserId(userId)
      val existing = docRef.get().await()
      val prevCount = existing.getLong("reviewCount") ?: 0L
      val prevInterval = existing.getLong("intervalDays") ?: 0L

      val newReviewCount = (prevCount + 1L).coerceAtMost(10000L)
      val newIntervalDays = when (targetStatus) {
        VocabStatus.NEW -> 0L
        VocabStatus.REVIEW -> when {
          prevInterval <= 0L -> 1L
          prevInterval < 3L -> 3L
          else -> 7L
        }
        VocabStatus.LEARNED -> 30L
      }
      val nextReviewEpochMs = System.currentTimeMillis() + (newIntervalDays * 86_400_000L)

      if (existing.exists()) {
        docRef.update(
          mapOf(
            "status" to targetStatus.name,
            "reviewCount" to newReviewCount,
            "intervalDays" to newIntervalDays,
            "nextReviewEpochMs" to nextReviewEpochMs,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "cardId" to safeId,
            "word" to card.word.take(120),
            "status" to targetStatus.name,
            "reviewCount" to newReviewCount,
            "intervalDays" to newIntervalDays,
            "nextReviewEpochMs" to nextReviewEpochMs,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeSharedQuestions(userId: String): Flow<List<CustomQuestion>> = flow {
    val uid = requireUserId(userId)
    val path = "sharedQuestions"
    emitAll(
      sharedQuestionsCol()
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(CustomQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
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
  }.flowOn(Dispatchers.Default)

  fun observeCustomQuestions(userId: String): Flow<List<CustomQuestion>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/customQuestions"
    emitAll(
      userDoc(uid).collection("customQuestions")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(CustomQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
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
  }.flowOn(Dispatchers.Default)

  suspend fun fetchCustomQuestionIds(userId: String): Result<Set<String>> {
    val path = "sharedQuestions"
    return try {
      val uid = requireUserId(userId)
      val sharedSnap = sharedQuestionsCol().get().await()
      val personalSnap = userDoc(uid).collection("customQuestions").get().await()
      val ids = HashSet<String>(sharedSnap.size() + personalSnap.size())
      sharedSnap.documents.forEach { ids.add(it.id) }
      personalSnap.documents.forEach { ids.add(it.id) }
      Result.success(ids)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  suspend fun saveImportedPdfQuestions(userId: String, questions: List<YdsQuestion>): Result<Int> {
    if (questions.isEmpty()) return Result.success(0)
    var lastPath = "sharedQuestions"
    return try {
      val uid = requireUserId(userId)
      val existingSharedIds = if (questions.any { it.id.isNotBlank() }) {
        sharedQuestionsCol().get().await().documents.mapTo(HashSet()) { it.id }
      } else {
        emptySet()
      }
      var saved = 0
      questions.chunked(400).forEach { chunk ->
        val batch = db.batch()
        var chunkWrites = 0
        chunk.forEach { q ->
          val safeId = q.id.takeIf { it.isNotBlank() }?.let { sanitizeDocId(it) }
          if (safeId != null && safeId in existingSharedIds) {
            return@forEach
          }
          val docRef = if (safeId != null) {
            sharedQuestionsCol().document(safeId)
          } else {
            sharedQuestionsCol().document()
          }
          lastPath = docRef.path
          batch.set(docRef, buildCustomQuestionPayload(uid, q))
          saved++
          chunkWrites++
        }
        if (chunkWrites > 0) {
          batch.commit().await()
        }
      }
      Result.success(saved)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, lastPath)
      Result.failure(e)
    }
  }

  suspend fun saveCustomQuestions(userId: String, questions: List<YdsQuestion>): Result<Int> {
    if (questions.isEmpty()) return Result.success(0)
    var lastPath = "sharedQuestions"
    return try {
      val uid = requireUserId(userId)
      var saved = 0
      questions.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { q ->
          val docRef = sharedQuestionsCol().document()
          lastPath = docRef.path
          batch.set(docRef, buildCustomQuestionPayload(uid, q))
          saved++
        }
        batch.commit().await()
      }
      Result.success(saved)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, lastPath)
      Result.failure(e)
    }
  }

  private fun buildCustomQuestionPayload(uid: String, q: YdsQuestion): Map<String, Any> {
    val safeOptions = if (q.options.size == 5) {
      q.options
    } else {
      List(5) { idx -> q.options.getOrElse(idx) { "${'A' + idx})" } }
    }
    return buildMap {
      put("userId", uid)
      put("category", q.category.name)
      q.passageGroupId?.takeIf { it.isNotBlank() }?.take(128)?.let { put("passageGroupId", it) }
      q.passage?.takeIf { it.isNotBlank() }?.take(6000)?.let { put("passage", it) }
      put("stem", q.stem.take(2000).ifBlank { "Soru" })
      q.examTag.takeIf { it.isNotBlank() }?.take(100)?.let { put("examTag", it) }
      put("realOsym", q.realOsym && q.examTag.isNotBlank())
      put("options", safeOptions)
      put("correctIndex", q.correctIndex.toLong().coerceIn(0L, 4L))
      q.explanation.takeIf { it.isNotBlank() }?.take(3000)?.let { put("explanation", it) }
      put("sourceLabel", q.sourceLabel.take(80).ifBlank { "PDF İçe Aktarma" })
      put("createdAt", FieldValue.serverTimestamp())
      put("updatedAt", FieldValue.serverTimestamp())
    }
  }

  private fun buildRepairedQuestionUpdates(question: YdsQuestion): Map<String, Any> {
    val safeOptions = if (question.options.size == 5) {
      question.options
    } else {
      List(5) { idx -> question.options.getOrElse(idx) { "${'A' + idx})" } }
    }
    return buildMap {
      put("category", question.category.name)
      val cleanGroupId = question.passageGroupId?.trim()?.takeIf { it.isNotBlank() }
      if (cleanGroupId != null) {
        put("passageGroupId", cleanGroupId.take(128))
      } else {
        put("passageGroupId", FieldValue.delete())
      }
      val cleanPassage = question.cleanPassage()
      if (!cleanPassage.isNullOrBlank()) {
        put("passage", cleanPassage.take(6000))
      } else {
        put("passage", FieldValue.delete())
      }
      put("stem", question.stem.take(2000).ifBlank { "Soru" })
      val cleanTag = question.cleanExamTag()
      if (cleanTag.isNotBlank()) {
        put("examTag", cleanTag.take(100))
      } else {
        put("examTag", FieldValue.delete())
      }
      put("realOsym", question.realOsym && cleanTag.isNotBlank())
      put("options", safeOptions)
      put("correctIndex", question.correctIndex.toLong().coerceIn(0L, 4L))
      val cleanExplanation = question.cleanExplanation()
      if (cleanExplanation.isNotBlank()) {
        put("explanation", cleanExplanation.take(3000))
      } else {
        put("explanation", FieldValue.delete())
      }
      put("sourceLabel", question.sourceLabel.take(80).ifBlank { "Yapay Zeka Düzeltmesi" })
      put("updatedAt", FieldValue.serverTimestamp())
    }
  }

  suspend fun saveRepairedQuestion(userId: String, question: YdsQuestion): Result<Unit> {
    val safeId = sanitizeDocId(question.id)
    val sharedRef = sharedQuestionsCol().document(safeId)
    val legacyRef = userDoc(userId).collection("customQuestions").document(safeId)
    val path = sharedRef.path
    return try {
      val uid = requireUserId(userId)
      val sharedExisting = sharedRef.get().await()
      val updates = buildRepairedQuestionUpdates(question)
      if (sharedExisting.exists()) {
        sharedRef.update(updates).await()
      } else {
        sharedRef.set(buildCustomQuestionPayload(uid, question)).await()
      }
      val legacyExisting = legacyRef.get().await()
      if (legacyExisting.exists()) {
        legacyRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeSolvedQuestionIds(userId: String): Flow<Set<String>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/solvedQuestions"
    emitAll(
      userDoc(uid).collection("solvedQuestions")
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapTo(HashSet()) { doc ->
            doc.getString("questionId")?.takeIf { it.isNotBlank() } ?: doc.id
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
  }.flowOn(Dispatchers.Default)

  suspend fun markQuestionsSolved(userId: String, questions: List<YdsQuestion>): Result<Int> {
    if (questions.isEmpty()) return Result.success(0)
    val path = "users/$userId/solvedQuestions"
    return try {
      val uid = requireUserId(userId)
      val uniqueQuestions = questions.distinctBy { sanitizeDocId(it.id) }
      val existingSnap = userDoc(uid).collection("solvedQuestions").get().await()
      val existingCounts = existingSnap.documents.associate { doc ->
        doc.id to (doc.getLong("solvedCount") ?: 1L)
      }
      var saved = 0
      uniqueQuestions.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { q ->
          val safeId = sanitizeDocId(q.id)
          val docRef = userDoc(uid).collection("solvedQuestions").document(safeId)
          val prevCount = existingCounts[safeId]
          if (prevCount != null) {
            batch.update(
              docRef,
              mapOf(
                "category" to q.category.name,
                "solvedCount" to (prevCount + 1L).coerceAtMost(10000L),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          } else {
            batch.set(
              docRef,
              mapOf(
                "userId" to uid,
                "questionId" to safeId,
                "category" to q.category.name,
                "solvedCount" to 1L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          }
          saved++
        }
        batch.commit().await()
      }
      Result.success(saved)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteCustomQuestion(userId: String, questionId: String): Result<Unit> {
    val safeId = sanitizeDocId(questionId)
    val personalRef = userDoc(userId).collection("customQuestions").document(safeId)
    val sharedRef = sharedQuestionsCol().document(safeId)
    val path = sharedRef.path
    return try {
      val uid = requireUserId(userId)
      val personalSnap = personalRef.get().await()
      if (personalSnap.exists()) {
        personalRef.delete().await()
      }
      val sharedSnap = sharedRef.get().await()
      if (sharedSnap.exists() && sharedSnap.getString("userId") == uid) {
        sharedRef.delete().await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeSharedReadingArticles(userId: String): Flow<List<ReadingArticle>> = flow {
    val uid = requireUserId(userId)
    val path = "sharedReadingArticles"
    emitAll(
      sharedReadingArticlesCol()
        .snapshots()
        .map { snapshot ->
          snapshot.documents
            .sortedByDescending { doc ->
              doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.seconds ?: 0L
            }
            .mapNotNull { doc ->
              ReadingArticleCodec.decodeStoredArticle(
                id = doc.id,
                levelRaw = doc.getString("level"),
                domainRaw = doc.getString("domain"),
                title = doc.getString("title"),
                subtitleTr = doc.getString("subtitleTr"),
                estimatedMinutes = (doc.get("estimatedMinutes") as? Number)?.toInt() ?: 5,
                ydsStrategyTipTr = doc.getString("ydsStrategyTipTr"),
                payloadJson = doc.getString("payloadJson"),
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
  }.flowOn(Dispatchers.Default)

  fun observeCustomReadingArticles(userId: String): Flow<List<ReadingArticle>> = flow {
    val uid = requireUserId(userId)
    val path = "users/$uid/readingArticles"
    emitAll(
      userDoc(uid).collection("readingArticles")
        .snapshots()
        .map { snapshot ->
          snapshot.documents
            .sortedByDescending { doc ->
              doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.seconds ?: 0L
            }
            .mapNotNull { doc ->
              ReadingArticleCodec.decodeStoredArticle(
                id = doc.id,
                levelRaw = doc.getString("level"),
                domainRaw = doc.getString("domain"),
                title = doc.getString("title"),
                subtitleTr = doc.getString("subtitleTr"),
                estimatedMinutes = (doc.get("estimatedMinutes") as? Number)?.toInt() ?: 5,
                ydsStrategyTipTr = doc.getString("ydsStrategyTipTr"),
                payloadJson = doc.getString("payloadJson"),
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
  }.flowOn(Dispatchers.Default)

  private fun buildReadingArticlePayload(uid: String, article: ReadingArticle, encodedPayload: String): Map<String, Any> {
    return mapOf(
      "userId" to uid,
      "level" to article.level.name,
      "domain" to article.domain.name,
      "title" to article.title.trim().take(180).ifBlank { "Academic Reading" },
      "subtitleTr" to article.subtitleTr.trim().take(240).ifBlank { "${article.level.code} akademik metni" },
      "estimatedMinutes" to article.estimatedMinutes.toLong().coerceIn(1L, 30L),
      "ydsStrategyTipTr" to article.ydsStrategyTipTr.trim().take(1200).ifBlank { "Ana fiil ve bağlaç akışını izleyin." },
      "payloadJson" to encodedPayload,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
  }

  suspend fun saveReadingArticle(userId: String, article: ReadingArticle): Result<Unit> {
    val safeId = sanitizeDocId(article.id)
    val docRef = sharedReadingArticlesCol().document(safeId)
    val path = docRef.path
    return try {
      val uid = requireUserId(userId)
      val encodedPayload = ReadingArticleCodec.encodePayload(article)
      if (encodedPayload.length < 2 || encodedPayload.length > 40000) {
        return Result.failure(IllegalArgumentException("Okuma parçası boyutu sınırların dışında."))
      }
      val existing = docRef.get().await()
      if (existing.exists()) {
        if (existing.getString("userId") == uid) {
          docRef.update(
            mapOf(
              "level" to article.level.name,
              "domain" to article.domain.name,
              "title" to article.title.trim().take(180).ifBlank { "Academic Reading" },
              "subtitleTr" to article.subtitleTr.trim().take(240).ifBlank { "${article.level.code} akademik metni" },
              "estimatedMinutes" to article.estimatedMinutes.toLong().coerceIn(1L, 30L),
              "ydsStrategyTipTr" to article.ydsStrategyTipTr.trim().take(1200).ifBlank { "Ana fiil ve bağlaç akışını izleyin." },
              "payloadJson" to encodedPayload,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        } else {
          val uniqueRef = sharedReadingArticlesCol().document()
          uniqueRef.set(buildReadingArticlePayload(uid, article, encodedPayload)).await()
        }
      } else {
        docRef.set(buildReadingArticlePayload(uid, article, encodedPayload)).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  /**
   * Non-destructively publishes any legacy personal questions and reading articles stored under
   * /users/{uid}/customQuestions and /users/{uid}/readingArticles into the shared real-time pools
   * (/sharedQuestions and /sharedReadingArticles) so all signed-in devices & users stay in sync.
   */
  suspend fun syncPersonalPoolToSharedPool(userId: String): Result<Pair<Int, Int>> {
    val path = "sharedQuestions"
    return try {
      val uid = requireUserId(userId)
      var syncedQuestions = 0
      var syncedArticles = 0

      val personalQuestionsSnap = userDoc(uid).collection("customQuestions").get().await()
      if (!personalQuestionsSnap.isEmpty) {
        val existingSharedIds = sharedQuestionsCol().get().await().documents.mapTo(HashSet()) { it.id }
        val toPublish = personalQuestionsSnap.documents.mapNotNull { doc ->
          val safeId = sanitizeDocId(doc.id)
          if (safeId in existingSharedIds) return@mapNotNull null
          val customQ = doc.toObject(CustomQuestion::class.java) ?: return@mapNotNull null
          val ydsQ = customQ.toYdsQuestion()
          if (ydsQ.stem.isBlank() || ydsQ.options.size != 5) return@mapNotNull null
          safeId to ydsQ
        }
        toPublish.chunked(400).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { (safeId, ydsQ) ->
            batch.set(sharedQuestionsCol().document(safeId), buildCustomQuestionPayload(uid, ydsQ))
            syncedQuestions++
          }
          batch.commit().await()
        }
      }

      val personalArticlesSnap = userDoc(uid).collection("readingArticles").get().await()
      if (!personalArticlesSnap.isEmpty) {
        val existingSharedArticleIds = sharedReadingArticlesCol().get().await().documents.mapTo(HashSet()) { it.id }
        val articlesToPublish = personalArticlesSnap.documents.mapNotNull { doc ->
          val safeId = sanitizeDocId(doc.id)
          if (safeId in existingSharedArticleIds) return@mapNotNull null
          val article = ReadingArticleCodec.decodeStoredArticle(
            id = safeId,
            levelRaw = doc.getString("level"),
            domainRaw = doc.getString("domain"),
            title = doc.getString("title"),
            subtitleTr = doc.getString("subtitleTr"),
            estimatedMinutes = (doc.get("estimatedMinutes") as? Number)?.toInt() ?: 5,
            ydsStrategyTipTr = doc.getString("ydsStrategyTipTr"),
            payloadJson = doc.getString("payloadJson"),
          ) ?: return@mapNotNull null
          val encoded = ReadingArticleCodec.encodePayload(article)
          if (encoded.length < 2 || encoded.length > 40000) return@mapNotNull null
          Triple(safeId, article, encoded)
        }
        articlesToPublish.chunked(400).forEach { chunk ->
          val batch = db.batch()
          chunk.forEach { (safeId, article, encoded) ->
            batch.set(
              sharedReadingArticlesCol().document(safeId),
              buildReadingArticlePayload(uid, article, encoded),
            )
            syncedArticles++
          }
          batch.commit().await()
        }
      }

      Result.success(syncedQuestions to syncedArticles)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }
}
