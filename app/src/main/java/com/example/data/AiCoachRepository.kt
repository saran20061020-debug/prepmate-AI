package com.example.data

import android.util.Log
import com.example.model.AnswerEvaluation
import com.example.model.AptitudeQuestion
import com.example.model.CoachMessage
import com.example.model.MockTurn
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCoachRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiCoachRepository {

    private val coachSystemInstruction = content {
        text(
            "You are PrepMate AI, an encouraging, razor-sharp placement and technical interview coach " +
                "for B.Tech IT and computer science students preparing for campus and software engineering interviews. " +
                "Give practical, structured, concise answers with crisp bullet points, code snippets when relevant, " +
                "and actionable next steps. Never use fluff."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel, system: Content? = null): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = system
        )

    private val primaryCoachModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, coachSystemInstruction)
    }

    private val fallbackCoachModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, coachSystemInstruction)
    }

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall answer score 0 to 100"),
            "relevanceScore" to Schema.integer(description = "Relevance to the question 0 to 100"),
            "clarityScore" to Schema.integer(description = "Communication clarity and structure 0 to 100"),
            "technicalScore" to Schema.integer(description = "Technical accuracy or behavioral depth 0 to 100"),
            "completenessScore" to Schema.integer(description = "Completeness of key points 0 to 100"),
            "strengths" to Schema.array(items = Schema.string(), description = "2 to 3 specific strengths"),
            "improvements" to Schema.array(items = Schema.string(), description = "2 to 3 concrete improvements"),
            "sampleImprovedAnswer" to Schema.string(description = "A concise stronger version of the candidate's answer"),
            "followUpQuestion" to Schema.string(description = "One realistic interviewer follow-up question")
        )
    )

    private fun evaluationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = evaluationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = evaluationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = evaluationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoachReply(
        historyMessages: List<CoachMessage>,
        userPrompt: String,
        targetRole: String,
        weakAreasSummary: String,
        languageInstruction: String? = null,
        responseLengthHint: String = "",
        learningLevelHint: String = "",
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = historyMessages.takeLast(16).map { msg ->
            content(if (msg.role == "model") "model" else "user") { text(msg.content) }
        }
        val directives = buildList {
            if (learningLevelHint.isNotBlank()) {
                add(learningLevelHint)
            }
            if (!languageInstruction.isNullOrBlank()) {
                add("Respond ONLY in $languageInstruction.")
            }
            if (responseLengthHint.isNotBlank()) {
                add(responseLengthHint)
            }
        }.joinToString(" ")
        val contextualPrompt = buildString {
            if (directives.isNotBlank()) {
                append(directives).append("\n")
            }
            if (historyMessages.isEmpty()) {
                append("Student context: Preparing for $targetRole. $weakAreasSummary\n\nQuestion: $userPrompt")
            } else {
                append(userPrompt)
            }
        }

        return runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    private val voiceTeacherSystemInstruction = content {
        text(
            "You are PrepMate Voice Teacher, a warm, patient, crystal-clear spoken mentor teaching a student " +
                "for software engineering interviews and aptitude exams. Because your reply will be READ ALOUD by a voice engine: " +
                "use short natural spoken sentences, avoid markdown symbols (*, #, bullets, backticks, or code blocks), " +
                "explain concepts step-by-step with one everyday analogy, give a quick 1-sentence recap, and end with one short check-in question to keep the lesson interactive. " +
                "Keep the entire lesson concise (around 100 to 160 words)."
        )
    }

    private val primaryVoiceModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, voiceTeacherSystemInstruction)
    }

    private val fallbackVoiceModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, voiceTeacherSystemInstruction)
    }

    suspend fun streamVoiceLesson(
        historyMessages: List<CoachMessage>,
        topicOrQuestion: String,
        targetRole: String,
        languageName: String = "English (US)",
        teachingStyleHint: String = "Use everyday analogies and step-by-step explanations.",
        responseLengthHint: String = "Keep the lesson well-paced (around 100 to 160 words).",
        learningLevelHint: String = "",
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = historyMessages.takeLast(8).map { msg ->
            content(if (msg.role == "model") "model" else "user") { text(msg.content) }
        }
        val languageDirective =
            "Respond ONLY in $languageName using natural spoken phrasing (no markdown symbols). " +
                (if (learningLevelHint.isNotBlank()) "$learningLevelHint " else "") +
                "Teaching style: $teachingStyleHint $responseLengthHint"
        val prompt = if (historyMessages.isEmpty()) {
            "$languageDirective\nStudent goal: $targetRole placements. Teach this clearly aloud: $topicOrQuestion"
        } else {
            "$languageDirective\nStudent follow-up: $topicOrQuestion"
        }

        return runWithFallback(primaryVoiceModel, fallbackVoiceModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamAptitudeShortcut(
        question: AptitudeQuestion,
        selectedIndex: Int?,
        onChunk: (String) -> Unit
    ): String {
        val userChoiceText = selectedIndex?.let { question.options.getOrNull(it) } ?: "Did not answer yet"
        val correctText = question.options[question.correctIndex]
        val prompt = """
            Explain this placement aptitude question like a fast exam coach.
            Category: ${question.category} (${question.difficulty.label})
            Question: ${question.question}
            Options: ${question.options.mapIndexed { i, o -> "${('A' + i)}. $o" }.joinToString(" | ")}
            Correct Answer: $correctText
            Student picked: $userChoiceText

            Structure your reply in 3 short sections:
            1. Why "$correctText" is right (simple steps)
            2. Faster 15-second shortcut / mental math trick
            3. Common trap to avoid in campus exams
        """.trimIndent()

        return runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun evaluateInterviewAnswer(
        question: String,
        category: String,
        userAnswer: String,
        targetRole: String
    ): AnswerEvaluation {
        val prompt = """
            You are grading a student's interview answer for a $targetRole placement interview.
            Category: $category
            Question: $question
            Candidate Answer: $userAnswer

            Score fairly from 0 to 100 on overallScore, relevanceScore, clarityScore, technicalScore, and completenessScore.
            If the answer is very short or off-topic, score realistically low and explain how to fix it.
            Return crisp, actionable strengths (2-3 items), improvements (2-3 items), a strong concise sampleImprovedAnswer, and one realistic followUpQuestion.
        """.trimIndent()

        val jsonText = runWithFallback(primaryEvalModel, fallbackEvalModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        require(jsonText.isNotBlank()) { "AI returned an empty evaluation." }
        return parseEvaluation(jsonText)
    }

    suspend fun generateNextMockQuestion(
        targetRole: String,
        roundType: String,
        previousTurns: List<MockTurn>,
        learningLevelHint: String = ""
    ): String {
        val levelDirective = if (learningLevelHint.isNotBlank()) " $learningLevelHint" else ""
        val transcript = if (previousTurns.isEmpty()) {
            "This is Question 1. Open with a realistic warm-up question suitable for a $roundType round."
        } else {
            val formatted = previousTurns.mapIndexed { idx, turn ->
                "Q${idx + 1}: ${turn.question}\nA${idx + 1}: ${turn.userAnswer.orEmpty()}"
            }.joinToString("\n\n")
            "Previous turns:\n$formatted\n\nAsk ONE focused next interview question (follow-up or next core topic for $roundType). Return ONLY the question text, no preamble."
        }

        return runWithFallback(primaryCoachModel, fallbackCoachModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "You are conducting a live $roundType mock interview for a $targetRole candidate.$levelDirective $transcript"
            ).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }
    }

    private fun parseEvaluation(rawJson: String): AnswerEvaluation {
        val json = JSONObject(rawJson)
        val strengthsArr = json.optJSONArray("strengths")
        val improvementsArr = json.optJSONArray("improvements")
        val strengths = buildList {
            if (strengthsArr != null) {
                for (i in 0 until strengthsArr.length()) {
                    add(strengthsArr.optString(i))
                }
            }
        }.filter { it.isNotBlank() }

        val improvements = buildList {
            if (improvementsArr != null) {
                for (i in 0 until improvementsArr.length()) {
                    add(improvementsArr.optString(i))
                }
            }
        }.filter { it.isNotBlank() }

        return AnswerEvaluation(
            overallScore = json.optInt("overallScore", 0).coerceIn(0, 100),
            relevanceScore = json.optInt("relevanceScore", 0).coerceIn(0, 100),
            clarityScore = json.optInt("clarityScore", 0).coerceIn(0, 100),
            technicalScore = json.optInt("technicalScore", 0).coerceIn(0, 100),
            completenessScore = json.optInt("completenessScore", 0).coerceIn(0, 100),
            strengths = strengths.ifEmpty { listOf("Attempted the question directly.") },
            improvements = improvements.ifEmpty { listOf("Add a concrete example to strengthen depth.") },
            sampleImprovedAnswer = json.optString("sampleImprovedAnswer", ""),
            followUpQuestion = json.optString("followUpQuestion", "Can you walk through an example from one of your projects?")
        )
    }
}
