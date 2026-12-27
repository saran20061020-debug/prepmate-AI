package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Student",
    val targetRole: String = "Software Engineer",
    val dailyGoal: Long = 10L,
    val currentStreak: Long = 0L,
    val longestStreak: Long = 0L,
    val lastPracticeDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PracticeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val recordType: String = "APTITUDE", // INTERVIEW, APTITUDE, MOCK
    val category: String = "",
    val topicTitle: String = "",
    val score: Long = 0L,
    val totalItems: Long = 1L,
    val correctItems: Long = 0L,
    val durationSeconds: Long = 0L,
    val feedbackSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questionId: String = "",
    val questionType: String = "INTERVIEW", // INTERVIEW, APTITUDE
    val category: String = "",
    val prompt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoachMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user", // user, model
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
