package com.example.model

enum class Difficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

data class InterviewQuestion(
    val id: String,
    val category: String,
    val difficulty: Difficulty,
    val question: String,
    val modelAnswer: String,
    val keyPoints: List<String>,
    val followUpHint: String
)

data class AptitudeQuestion(
    val id: String,
    val category: String,
    val difficulty: Difficulty,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val solution: String,
    val shortcutTip: String
)

data class AnswerEvaluation(
    val overallScore: Int,
    val relevanceScore: Int,
    val clarityScore: Int,
    val technicalScore: Int,
    val completenessScore: Int,
    val strengths: List<String>,
    val improvements: List<String>,
    val sampleImprovedAnswer: String,
    val followUpQuestion: String
)

data class MockTurn(
    val question: String,
    val userAnswer: String? = null,
    val evaluation: AnswerEvaluation? = null
)

data class CategoryStat(
    val category: String,
    val averageScore: Int,
    val attempts: Int
)
