package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AiState
import com.example.data.LearningLevel
import com.example.model.MockTurn
import com.example.ui.components.AiCoachAvatar
import com.example.ui.components.EvaluationBreakdownCard
import com.example.ui.theme.SignalTeal

@Composable
fun MockInterviewScreen(
    selectedRound: String,
    isActive: Boolean,
    turns: List<MockTurn>,
    mockAiState: AiState<Unit>,
    isSpeaking: Boolean,
    voiceLanguageCode: String,
    learningLevel: LearningLevel,
    autoReadQuestions: Boolean,
    keepScreenOn: Boolean,
    hapticFeedbackEnabled: Boolean,
    onSelectRound: (String) -> Unit,
    onSelectLearningLevel: (LearningLevel) -> Unit,
    onStartSession: () -> Unit,
    onSubmitAnswer: (String) -> Unit,
    onFinishSession: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rounds = listOf("Technical", "HR", "Java", "SQL", "React")
    var draftAnswer by remember { mutableStateOf("") }
    var voiceHint by remember { mutableStateOf<String?>(null) }
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    DisposableEffect(view, isActive, keepScreenOn) {
        val previous = view.keepScreenOn
        view.keepScreenOn = isActive && keepScreenOn
        onDispose {
            view.keepScreenOn = previous
        }
    }

    val latestTurn = turns.lastOrNull()
    LaunchedEffect(turns.size, autoReadQuestions, isActive) {
        if (isActive && autoReadQuestions && latestTurn != null && latestTurn.evaluation == null) {
            onSpeakText(latestTurn.question)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                draftAnswer = if (draftAnswer.isBlank()) spoken else "$draftAnswer $spoken"
                voiceHint = null
            }
        }
    }

    if (!isActive) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AiCoachAvatar(size = 56.dp)
                Column {
                    Text("AI Mock Interviewer", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Practice up to 5 adaptive questions with instant scoring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Select Interview Round", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rounds.take(3).forEach { round ->
                            FilterChip(
                                selected = selectedRound == round,
                                onClick = { onSelectRound(round) },
                                label = { Text(round) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rounds.drop(3).forEach { round ->
                            FilterChip(
                                selected = selectedRound == round,
                                onClick = { onSelectRound(round) },
                                label = { Text(round) }
                            )
                        }
                    }
                    Text("Step-by-Step Level", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LearningLevel.entries.forEach { level ->
                            FilterChip(
                                selected = learningLevel == level,
                                onClick = { onSelectLearningLevel(level) },
                                label = { Text("${level.stepNumber}. ${level.shortLabel}") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mock_level_${level.key.lowercase()}")
                            )
                        }
                    }
                    Text(
                        text = learningLevel.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            draftAnswer = ""
                            voiceHint = null
                            onStartSession()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_mock_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Start $selectedRound Mock Round")
                    }
                }
            }
        }
        return
    }

    val awaitingAnswer = turns.lastOrNull()?.evaluation == null && turns.isNotEmpty()
    val answeredCount = turns.count { it.evaluation != null }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AiCoachAvatar(size = 38.dp)
                Column {
                    Text("$selectedRound Mock • ${learningLevel.shortLabel}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$answeredCount / 5 answered",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalTeal
                    )
                }
            }
            OutlinedButton(
                onClick = onFinishSession,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("finish_mock_button")
            ) {
                Icon(Icons.Filled.Stop, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("End & Save")
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(turns) { index, turn ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "QUESTION ${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { if (isSpeaking) onStopSpeaking() else onSpeakText(turn.question) }
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = stringResource(R.string.cd_speak_question),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = turn.question,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }

                    if (!turn.userAnswer.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Your Answer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(turn.userAnswer, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    if (turn.evaluation != null) {
                        EvaluationBreakdownCard(evaluation = turn.evaluation)
                    }
                }
            }

            if (mockAiState is AiState.Loading) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Interviewer is reviewing your response...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (mockAiState is AiState.Error) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mockAiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        if (awaitingAnswer) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!voiceHint.isNullOrBlank()) {
                        Text(
                            text = voiceHint.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftAnswer,
                            onValueChange = { draftAnswer = it },
                            placeholder = { Text("Type or tap mic to answer...") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mock_answer_input")
                        )
                        IconButton(
                            onClick = {
                                if (hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                try {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE,
                                            voiceLanguageCode
                                        )
                                        putExtra(
                                            RecognizerIntent.EXTRA_PROMPT,
                                            "Speak your interview answer"
                                        )
                                    }
                                    speechLauncher.launch(intent)
                                } catch (_: Exception) {
                                    voiceHint = "Voice input is unavailable on this device. Please type your answer."
                                }
                            },
                            modifier = Modifier.testTag("mock_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = stringResource(R.string.cd_voice_input),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            val reply = draftAnswer
                            draftAnswer = ""
                            onSubmitAnswer(reply)
                        },
                        enabled = mockAiState !is AiState.Loading && draftAnswer.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("submit_mock_answer_button")
                    ) {
                        Text("Submit Answer")
                    }
                }
            }
        } else if (answeredCount >= 5) {
            Surface(
                color = SignalTeal.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, null, tint = SignalTeal)
                        Spacer(Modifier.width(8.dp))
                        Text("All 5 questions complete!", style = MaterialTheme.typography.titleSmall)
                    }
                    Button(onClick = onFinishSession) {
                        Text("Save Round")
                    }
                }
            }
        }
    }
}
