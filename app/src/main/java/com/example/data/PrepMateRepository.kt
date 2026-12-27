package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.Bookmark
import com.example.model.CoachMessage
import com.example.model.PracticeRecord
import com.example.model.UserProfile
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PrepMateRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    )
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePracticeRecords(userId: String): Flow<List<PracticeRecord>> = flow {
        val path = "users/$userId/practiceRecords"
        emitAll(
            userDoc(userId).collection("practiceRecords")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PracticeRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<Bookmark>> = flow {
        val path = "users/$userId/bookmarks"
        emitAll(
            userDoc(userId).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Bookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCoachMessages(userId: String): Flow<List<CoachMessage>> = flow {
        val path = "users/$userId/coachMessages"
        emitAll(
            userDoc(userId).collection("coachMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CoachMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(displayNameFallback: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayNameFallback.trim().ifBlank { "Student" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "targetRole" to "Software Engineer",
                    "dailyGoal" to 10L,
                    "currentStreak" to 0L,
                    "longestStreak" to 0L,
                    "lastPracticeDate" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        targetRole: String,
        dailyGoal: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val cleanName = displayName.trim().ifBlank { "Student" }.take(80)
            val cleanRole = targetRole.trim().ifBlank { "Software Engineer" }.take(80)
            val clampedGoal = dailyGoal.coerceIn(1L, 50L)
            ref.update(
                mapOf(
                    "displayName" to cleanName,
                    "targetRole" to cleanRole,
                    "dailyGoal" to clampedGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logPracticeRecord(
        recordType: String,
        category: String,
        topicTitle: String,
        score: Int,
        totalItems: Int,
        correctItems: Int,
        durationSeconds: Int,
        feedbackSummary: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/practiceRecords"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("practiceRecords")
            val docRef = col.document()
            docPath = docRef.path

            val safeType = if (recordType in listOf("INTERVIEW", "APTITUDE", "MOCK")) recordType else "APTITUDE"
            val safeTotal = totalItems.coerceIn(1, 100)
            val safeCorrect = correctItems.coerceIn(0, safeTotal)
            val safeScore = score.coerceIn(0, 100)
            val safeDuration = durationSeconds.coerceIn(0, 7200)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "recordType" to safeType,
                "category" to category.trim().ifBlank { "General" }.take(60),
                "topicTitle" to topicTitle.trim().ifBlank { "Practice Session" }.take(160),
                "score" to safeScore.toLong(),
                "totalItems" to safeTotal.toLong(),
                "correctItems" to safeCorrect.toLong(),
                "durationSeconds" to safeDuration.toLong(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (!feedbackSummary.isNullOrBlank()) {
                payload["feedbackSummary"] = feedbackSummary.trim().take(1000)
            }
            docRef.set(payload).await()
            bumpStreak(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun bumpStreak(uid: String) {
        try {
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) return
            val today = todayIso()
            val lastDate = snap.getString("lastPracticeDate").orEmpty()
            if (lastDate == today) return

            val currentStreak = (snap.getLong("currentStreak") ?: 0L)
            val longestStreak = (snap.getLong("longestStreak") ?: 0L)
            val yesterday = yesterdayIso()
            val nextStreak = if (lastDate == yesterday) currentStreak + 1L else 1L
            val nextLongest = maxOf(longestStreak, nextStreak)
            ref.update(
                mapOf(
                    "currentStreak" to nextStreak,
                    "longestStreak" to nextLongest,
                    "lastPracticeDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        }
    }

    suspend fun deletePracticeRecord(recordId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/practiceRecords/$recordId"
        return try {
            val uid = requireUserId()
            require(recordId.isNotBlank()) { "Record ID must not be blank." }
            val ref = userDoc(uid).collection("practiceRecords").document(recordId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(
        questionId: String,
        questionType: String,
        category: String,
        prompt: String,
        currentlyBookmarked: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$questionId"
        return try {
            val uid = requireUserId()
            require(questionId.isNotBlank()) { "Question ID must not be blank." }
            val ref = userDoc(uid).collection("bookmarks").document(questionId)
            docPath = ref.path
            if (currentlyBookmarked) {
                ref.delete().await()
            } else {
                val safeType = if (questionType == "APTITUDE") "APTITUDE" else "INTERVIEW"
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "questionId" to questionId.take(128),
                        "questionType" to safeType,
                        "category" to category.trim().ifBlank { "General" }.take(60),
                        "prompt" to prompt.trim().take(400),
                        "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun addCoachMessage(role: String, content: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/coachMessages"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("coachMessages").document()
            docPath = ref.path
            val safeRole = if (role == "model") "model" else "user"
            val cleanContent = content.trim().take(8000)
            require(cleanContent.isNotEmpty()) { "Message content cannot be empty." }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "role" to safeRole,
                    "content" to cleanContent,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCoachMessages(messageIds: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/coachMessages"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("coachMessages")
            docPath = col.path
            messageIds.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id ->
                    if (id.isNotBlank()) batch.delete(col.document(id))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun todayIso(): String = dateFormat.format(Date())

        fun yesterdayIso(): String {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            return dateFormat.format(cal.time)
        }
    }
}
