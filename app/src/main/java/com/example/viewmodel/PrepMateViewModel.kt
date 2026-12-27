package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiState
import com.example.core.UiState
import com.example.data.AiCoachRepository
import com.example.data.PrepMateRepository
import com.example.model.AnswerEvaluation
import com.example.model.AptitudeQuestion
import com.example.model.Bookmark
import com.example.model.CategoryStat
import com.example.model.CoachMessage
import com.example.model.InterviewQuestion
import com.example.model.MockTurn
import com.example.model.PracticeRecord
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "PrepMateVM"
private const val STOP_TIMEOUT_MS = 5000L

class PrepMateViewModel(
    private val repository: PrepMateRepository,
    private val aiRepository: AiCoachRepository,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fs = unwrapFirestoreError(error)
                if (fs == null && error is CancellationException) throw error
                emit(UiState.Error((fs ?: error).message ?: "Could not load profile."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val recordsState: StateFlow<UiState<List<PracticeRecord>>> =
        repository.observePracticeRecords(currentUserId)
            .map<List<PracticeRecord>, UiState<List<PracticeRecord>>> { UiState.Success(it) }
            .catch { error ->
                val fs = unwrapFirestoreError(error)
                if (fs == null && error is CancellationException) throw error
                emit(UiState.Error((fs ?: error).message ?: "Could not load history."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val bookmarksState: StateFlow<UiState<List<Bookmark>>> =
        repository.observeBookmarks(currentUserId)
            .map<List<Bookmark>, UiState<List<Bookmark>>> { UiState.Success(it) }
            .catch { error ->
                val fs = unwrapFirestoreError(error)
                if (fs == null && error is CancellationException) throw error
                emit(UiState.Error((fs ?: error).message ?: "Could not load bookmarks."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val coachMessagesState: StateFlow<UiState<List<CoachMessage>>> =
        repository.observeCoachMessages(currentUserId)
            .map<List<CoachMessage>, UiState<List<CoachMessage>>> { UiState.Success(it) }
            .catch { error ->
                val fs = unwrapFirestoreError(error)
                if (fs == null && error is CancellationException) throw error
                emit(UiState.Error((fs ?: error).message ?: "Could not load messages."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _coachAiState = MutableStateFlow<AiState<String>>(AiState.Idle)
    val coachAiState: StateFlow<AiState<String>> = _coachAiState.asStateFlow()

    private val _evalAiState = MutableStateFlow<AiState<AnswerEvaluation>>(AiState.Idle)
    val evalAiState: StateFlow<AiState<AnswerEvaluation>> = _evalAiState.asStateFlow()

    private val _aptitudeAiState = MutableStateFlow<AiState<String>>(AiState.Idle)
    val aptitudeAiState: StateFlow<AiState<String>> = _aptitudeAiState.asStateFlow()

    private val _mockRoundType = MutableStateFlow("Technical")
    val mockRoundType: StateFlow<String> = _mockRoundType.asStateFlow()

    private val _mockTurns = MutableStateFlow<List<MockTurn>>(emptyList())
    val mockTurns: StateFlow<List<MockTurn>> = _mockTurns.asStateFlow()

    private val _mockActive = MutableStateFlow(false)
    val mockActive: StateFlow<Boolean> = _mockActive.asStateFlow()

    private val _mockAiState = MutableStateFlow<AiState<Unit>>(AiState.Idle)
    val mockAiState: StateFlow<AiState<Unit>> = _mockAiState.asStateFlow()

    private val _voiceLessonState = MutableStateFlow<AiState<String>>(AiState.Idle)
    val voiceLessonState: StateFlow<AiState<String>> = _voiceLessonState.asStateFlow()

    private val _lastVoiceQuestion = MutableStateFlow("")
    val lastVoiceQuestion: StateFlow<String> = _lastVoiceQuestion.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var mockStartMs = 0L

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(initialDisplayName).onFailure {
                Log.w(TAG, "Profile initialization pending: ${it.message}")
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun updateProfile(name: String, role: String, dailyGoal: Long) {
        viewModelScope.launch {
            repository.updateProfile(name, role, dailyGoal)
                .onSuccess { _snackbarMessage.value = "Profile saved" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun toggleBookmark(
        questionId: String,
        questionType: String,
        category: String,
        prompt: String,
        isSaved: Boolean
    ) {
        viewModelScope.launch {
            repository.toggleBookmark(questionId, questionType, category, prompt, isSaved)
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Bookmark update failed" }
        }
    }

    fun deleteRecord(recordId: String) {
        viewModelScope.launch {
            repository.deletePracticeRecord(recordId)
                .onSuccess { _snackbarMessage.value = "Record deleted" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun saveAptitudeResult(category: String, total: Int, correct: Int, seconds: Int) {
        val score = if (total > 0) ((correct * 100f) / total).toInt() else 0
        viewModelScope.launch {
            repository.logPracticeRecord(
                recordType = "APTITUDE",
                category = category,
                topicTitle = "$category Test ($total questions)",
                score = score,
                totalItems = total,
                correctItems = correct,
                durationSeconds = seconds,
                feedbackSummary = "$correct of $total correct in ${seconds}s"
            ).onSuccess {
                _snackbarMessage.value = "Score saved: $score%"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not save score"
            }
        }
    }

    fun clearAptitudeAiHint() {
        _aptitudeAiState.value = AiState.Idle
    }

    fun requestAptitudeShortcut(question: AptitudeQuestion, selectedIndex: Int?) {
        viewModelScope.launch {
            _aptitudeAiState.value = AiState.Loading
            try {
                val text = aiRepository.streamAptitudeShortcut(question, selectedIndex) { partial ->
                    _aptitudeAiState.value = AiState.Streaming(partial)
                }
                _aptitudeAiState.value = if (text.isNotBlank()) {
                    AiState.Success(text)
                } else {
                    AiState.Error("Empty explanation received.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Aptitude tutor timeout", e)
                _aptitudeAiState.value = AiState.Error("AI tutor timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Aptitude tutor error", e)
                _aptitudeAiState.value = AiState.Error(e.localizedMessage ?: "Could not explain question.")
            }
        }
    }

    fun resetInterviewEval() {
        _evalAiState.value = AiState.Idle
    }

    fun evaluateInterviewPracticeAnswer(question: InterviewQuestion, userAnswer: String) {
        val trimmed = userAnswer.trim()
        if (trimmed.length < 8) {
            _evalAiState.value = AiState.Error("Enter at least a short sentence before evaluating.")
            return
        }
        val role = (profileState.value as? UiState.Success)?.data?.targetRole ?: "Software Engineer"
        viewModelScope.launch {
            _evalAiState.value = AiState.Loading
            try {
                val eval = aiRepository.evaluateInterviewAnswer(
                    question = question.question,
                    category = question.category,
                    userAnswer = trimmed,
                    targetRole = role
                )
                _evalAiState.value = AiState.Success(eval)
                repository.logPracticeRecord(
                    recordType = "INTERVIEW",
                    category = question.category,
                    topicTitle = question.question.take(120),
                    score = eval.overallScore,
                    totalItems = 1,
                    correctItems = if (eval.overallScore >= 60) 1 else 0,
                    durationSeconds = 60,
                    feedbackSummary = eval.improvements.firstOrNull() ?: "Reviewed by AI Coach"
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Eval timeout", e)
                _evalAiState.value = AiState.Error("Evaluation timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Eval error", e)
                _evalAiState.value = AiState.Error(e.localizedMessage ?: "Evaluation failed.")
            }
        }
    }

    fun setMockRoundType(round: String) {
        _mockRoundType.value = round
    }

    fun startMockSession(learningLevelHint: String = "") {
        val role = (profileState.value as? UiState.Success)?.data?.targetRole ?: "Software Engineer"
        val round = _mockRoundType.value
        mockStartMs = System.currentTimeMillis()
        _mockTurns.value = emptyList()
        _mockActive.value = true
        viewModelScope.launch {
            _mockAiState.value = AiState.Loading
            try {
                val q1 = aiRepository.generateNextMockQuestion(role, round, emptyList(), learningLevelHint)
                _mockTurns.value = listOf(MockTurn(q1.ifBlank { "Walk me through a project you are proud of." }))
                _mockAiState.value = AiState.Success(Unit)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mock start timeout", e)
                _mockAiState.value = AiState.Error("Timed out starting session. Retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mock start error", e)
                _mockAiState.value = AiState.Error(e.localizedMessage ?: "Could not start mock session.")
            }
        }
    }

    fun submitMockAnswer(answer: String, learningLevelHint: String = "") {
        val clean = answer.trim()
        if (clean.length < 6) {
            _mockAiState.value = AiState.Error("Please share a fuller response before submitting.")
            return
        }
        val list = _mockTurns.value
        val active = list.lastOrNull() ?: return
        val role = (profileState.value as? UiState.Success)?.data?.targetRole ?: "Software Engineer"
        val round = _mockRoundType.value

        viewModelScope.launch {
            _mockAiState.value = AiState.Loading
            try {
                val eval = aiRepository.evaluateInterviewAnswer(active.question, round, clean, role)
                val updated = list.dropLast(1) + active.copy(userAnswer = clean, evaluation = eval)
                _mockTurns.value = updated
                if (updated.size < 5) {
                    val nextQ = eval.followUpQuestion.ifBlank {
                        aiRepository.generateNextMockQuestion(role, round, updated, learningLevelHint)
                    }
                    _mockTurns.value = updated + MockTurn(nextQ)
                }
                _mockAiState.value = AiState.Success(Unit)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mock submit timeout", e)
                _mockAiState.value = AiState.Error("Evaluation timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mock submit error", e)
                _mockAiState.value = AiState.Error(e.localizedMessage ?: "Could not evaluate response.")
            }
        }
    }

    fun finishAndSaveMockSession() {
        val scored = _mockTurns.value.mapNotNull { it.evaluation }
        if (scored.isNotEmpty()) {
            val avg = scored.map { it.overallScore }.average().toInt().coerceIn(0, 100)
            val strong = scored.count { it.overallScore >= 60 }
            val seconds = ((System.currentTimeMillis() - mockStartMs) / 1000L).toInt().coerceIn(10, 7200)
            viewModelScope.launch {
                repository.logPracticeRecord(
                    recordType = "MOCK",
                    category = _mockRoundType.value,
                    topicTitle = "${_mockRoundType.value} Mock (${scored.size} Qs)",
                    score = avg,
                    totalItems = scored.size,
                    correctItems = strong,
                    durationSeconds = seconds,
                    feedbackSummary = scored.lastOrNull()?.improvements?.firstOrNull() ?: "Completed session."
                ).onSuccess {
                    _snackbarMessage.value = "Mock session saved ($avg%)"
                }.onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Failed to save mock session"
                }
            }
        }
        _mockActive.value = false
        _mockAiState.value = AiState.Idle
    }

    fun sendCoachMessage(
        prompt: String,
        languageInstruction: String? = null,
        responseLengthHint: String = "",
        learningLevelHint: String = "",
        onReplyComplete: ((String) -> Unit)? = null
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val history = (coachMessagesState.value as? UiState.Success)?.data ?: emptyList()
        val role = (profileState.value as? UiState.Success)?.data?.targetRole ?: "Software Engineer"
        val records = (recordsState.value as? UiState.Success)?.data ?: emptyList()
        val weakSummary = buildWeakAreasSummary(records)

        viewModelScope.launch {
            _coachAiState.value = AiState.Loading
            repository.addCoachMessage("user", clean)
            try {
                val reply = aiRepository.streamCoachReply(
                    historyMessages = history,
                    userPrompt = clean,
                    targetRole = role,
                    weakAreasSummary = weakSummary,
                    languageInstruction = languageInstruction,
                    responseLengthHint = responseLengthHint,
                    learningLevelHint = learningLevelHint
                ) { partial ->
                    _coachAiState.value = AiState.Streaming(partial)
                }
                if (reply.isNotBlank()) {
                    repository.addCoachMessage("model", reply)
                    _coachAiState.value = AiState.Idle
                    onReplyComplete?.invoke(reply)
                } else {
                    _coachAiState.value = AiState.Error("Empty reply from coach.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach timeout", e)
                _coachAiState.value = AiState.Error("Coach timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach error", e)
                _coachAiState.value = AiState.Error(e.localizedMessage ?: "Coach reply failed.")
            }
        }
    }

    fun clearCoachConversation() {
        val ids = (coachMessagesState.value as? UiState.Success)?.data?.map { it.id } ?: return
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.clearCoachMessages(ids)
                .onSuccess {
                    _coachAiState.value = AiState.Idle
                    _snackbarMessage.value = "Conversation cleared"
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Clear failed" }
        }
    }

    fun askVoiceTeacher(
        topicOrQuestion: String,
        languageName: String = "English (US)",
        teachingStyleHint: String = "Use everyday analogies, beginner-friendly language, and crystal-clear step-by-step explanations.",
        responseLengthHint: String = "Keep the lesson well-paced (around 100 to 160 words).",
        learningLevelHint: String = "",
        onSpeakLesson: (String) -> Unit
    ) {
        val clean = topicOrQuestion.trim()
        if (clean.isEmpty()) return
        _lastVoiceQuestion.value = clean
        val history = (coachMessagesState.value as? UiState.Success)?.data ?: emptyList()
        val role = (profileState.value as? UiState.Success)?.data?.targetRole ?: "Software Engineer"

        viewModelScope.launch {
            _voiceLessonState.value = AiState.Loading
            repository.addCoachMessage("user", clean)
            try {
                val lesson = aiRepository.streamVoiceLesson(
                    historyMessages = history,
                    topicOrQuestion = clean,
                    targetRole = role,
                    languageName = languageName,
                    teachingStyleHint = teachingStyleHint,
                    responseLengthHint = responseLengthHint,
                    learningLevelHint = learningLevelHint
                ) { partial ->
                    _voiceLessonState.value = AiState.Streaming(partial)
                }
                if (lesson.isNotBlank()) {
                    _voiceLessonState.value = AiState.Success(lesson)
                    repository.addCoachMessage("model", lesson)
                    onSpeakLesson(lesson)
                } else {
                    _voiceLessonState.value = AiState.Error("Empty lesson received. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice lesson timeout", e)
                _voiceLessonState.value = AiState.Error("Voice teacher timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice lesson error", e)
                _voiceLessonState.value = AiState.Error(e.localizedMessage ?: "Could not generate voice lesson.")
            }
        }
    }

    companion object {
        private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        fun computeReadinessScore(records: List<PracticeRecord>): Int {
            if (records.isEmpty()) return 0
            val avg = records.take(20).map { it.score.toInt() }.average()
            val bonus = records.size.coerceAtMost(10) * 1.5
            return (avg * 0.85 + bonus).toInt().coerceIn(0, 100)
        }

        fun countPracticedToday(records: List<PracticeRecord>): Int {
            val today = isoFormat.format(Date())
            return records.filter { rec ->
                val date = rec.createdAt?.toDate() ?: return@filter false
                isoFormat.format(date) == today
            }.sumOf { it.totalItems.toInt() }
        }

        fun computeCategoryStats(records: List<PracticeRecord>): List<CategoryStat> {
            return records
                .groupBy { it.category.ifBlank { "General" } }
                .map { (cat, list) ->
                    CategoryStat(
                        category = cat,
                        averageScore = list.map { it.score.toInt() }.average().toInt(),
                        attempts = list.size
                    )
                }
                .sortedBy { it.averageScore }
        }

        fun buildWeakAreasSummary(records: List<PracticeRecord>): String {
            val stats = computeCategoryStats(records)
            if (stats.isEmpty()) return "No completed sessions yet."
            val weakest = stats.take(2).joinToString(", ") { "${it.category} (${it.averageScore}%)" }
            return "Weakest topics: $weakest across ${records.size} sessions."
        }
    }
}
