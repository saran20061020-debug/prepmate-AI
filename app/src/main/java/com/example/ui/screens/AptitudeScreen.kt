package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AiState
import com.example.data.DifficultyFilter
import com.example.data.QuestionBank
import com.example.model.AptitudeQuestion
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.ReadinessRing
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalTeal
import kotlinx.coroutines.delay

@Composable
fun AptitudeScreen(
    aptitudeAiState: AiState<String>,
    secondsPerQuestion: Int,
    defaultDifficulty: DifficultyFilter,
    hapticFeedbackEnabled: Boolean,
    onRequestShortcut: (AptitudeQuestion, Int?) -> Unit,
    onClearAiHint: () -> Unit,
    onSaveQuizResult: (category: String, total: Int, correct: Int, seconds: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var selectedCategory by remember { mutableStateOf("Mixed") }
    var questionCount by remember { mutableIntStateOf(5) }
    var quizActive by remember { mutableStateOf(false) }
    var quizFinished by remember { mutableStateOf(false) }
    var quizQuestions by remember { mutableStateOf<List<AptitudeQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var timeRemaining by remember { mutableIntStateOf(0) }

    val startQuiz = {
        val catPool = if (selectedCategory == "Mixed") {
            QuestionBank.aptitudeQuestions
        } else {
            QuestionBank.aptitudeQuestions.filter { it.category.equals(selectedCategory, true) }
        }
        val diffPool = if (defaultDifficulty == DifficultyFilter.ALL) {
            catPool
        } else {
            catPool.filter { it.difficulty.name.equals(defaultDifficulty.key, ignoreCase = true) }
                .ifEmpty { catPool }
        }
        val chosen = diffPool.shuffled().take(questionCount.coerceAtMost(diffPool.size))
        quizQuestions = chosen
        currentIndex = 0
        selectedOption = null
        correctCount = 0
        elapsedSeconds = 0
        timeRemaining = chosen.size * secondsPerQuestion
        quizFinished = false
        quizActive = chosen.isNotEmpty()
        onClearAiHint()
    }

    LaunchedEffect(quizActive, quizFinished) {
        if (quizActive && !quizFinished) {
            while (timeRemaining > 0 && quizActive && !quizFinished) {
                delay(1000L)
                timeRemaining -= 1
                elapsedSeconds += 1
            }
            if (timeRemaining == 0 && quizActive && !quizFinished) {
                quizFinished = true
                onSaveQuizResult(selectedCategory, quizQuestions.size, correctCount, elapsedSeconds)
            }
        }
    }

    BackHandler(enabled = quizActive) {
        quizActive = false
        quizFinished = false
        onClearAiHint()
    }

    if (!quizActive) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Aptitude Practice", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Sharpen speed and accuracy with timed campus-placement drills.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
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
                        Text("1. Choose Topic", style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuestionBank.aptitudeCategories.take(2).forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuestionBank.aptitudeCategories.drop(2).forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            text = if (defaultDifficulty == DifficultyFilter.ALL) {
                                "2. Quiz Length (${secondsPerQuestion}s/Q)"
                            } else {
                                "2. Quiz Length (${secondsPerQuestion}s/Q • ${defaultDifficulty.label})"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 8).forEach { count ->
                                val totalSecs = count * secondsPerQuestion
                                FilterChip(
                                    selected = questionCount == count,
                                    onClick = { questionCount = count },
                                    label = { Text("$count Qs (${totalSecs / 60}m ${totalSecs % 60}s)") }
                                )
                            }
                        }

                        Button(
                            onClick = startQuiz,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_aptitude_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Start Timed Quiz")
                        }
                    }
                }
            }

            item {
                Text("What's Inside", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopicInfoCard("Quantitative Aptitude", "Speed & distance, percentages, work & time, ratios, probability.")
                    TopicInfoCard("Logical Reasoning", "Number series, coding-decoding, blood relations, directions, syllogisms.")
                    TopicInfoCard("Verbal Ability", "Synonyms, antonyms, grammar, idioms, sentence completion.")
                }
            }
        }
        return
    }

    if (quizFinished) {
        val total = quizQuestions.size.coerceAtLeast(1)
        val pct = (correctCount * 100) / total
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Quiz Complete!", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$selectedCategory • ${elapsedSeconds}s elapsed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            ReadinessRing(
                score = pct,
                size = 132.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                progressColor = if (pct >= 60) SignalTeal else SignalAmber,
                textColor = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "$correctCount out of $total correct",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    pct >= 80 -> "Excellent pace and accuracy! Ready for placement rounds."
                    pct >= 50 -> "Good progress. Review shortcuts on missed questions."
                    else -> "Keep practicing with the AI shortcut tutor to build speed."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = startQuiz,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Practice Again")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    quizActive = false
                    quizFinished = false
                    onClearAiHint()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Back to Topics")
            }
        }
        return
    }

    val currentQ = quizQuestions[currentIndex]
    val answered = selectedOption != null
    val mins = timeRemaining / 60
    val secs = timeRemaining % 60
    val timerUrgent = timeRemaining <= 30

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = {
                quizActive = false
                onClearAiHint()
            }) {
                Text("Quit")
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (timerUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Filled.Timer,
                        null,
                        tint = if (timerUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "%d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (timerUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = "${currentIndex + 1}/${quizQuestions.size}",
                style = MaterialTheme.typography.titleSmall
            )
        }

        LinearProgressIndicator(
            progress = { (currentIndex + 1f) / quizQuestions.size.toFloat() },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = currentQ.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    DifficultyBadge(currentQ.difficulty)
                }
                Text(
                    text = currentQ.question,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            currentQ.options.forEachIndexed { idx, option ->
                val isSelected = selectedOption == idx
                val isCorrect = idx == currentQ.correctIndex
                val borderColor = when {
                    !answered -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> SignalTeal
                    isSelected -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                val bgColor = when {
                    !answered -> MaterialTheme.colorScheme.surface
                    isCorrect -> SignalTeal.copy(alpha = 0.12f)
                    isSelected -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.surface
                }
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(if (answered && (isCorrect || isSelected)) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                        .clickable(enabled = !answered) {
                            if (hapticFeedbackEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            selectedOption = idx
                            if (idx == currentQ.correctIndex) correctCount += 1
                        }
                        .testTag("aptitude_option_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${'A' + idx}.",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(option, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (answered && isCorrect) {
                            Icon(Icons.Filled.CheckCircle, null, tint = SignalTeal, modifier = Modifier.size(20.dp))
                        } else if (answered && isSelected) {
                            Icon(Icons.Filled.Close, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = answered) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Step-by-step Solution", style = MaterialTheme.typography.titleSmall, color = SignalTeal)
                        Text(currentQ.solution, style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.TipsAndUpdates, null, tint = SignalAmber, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Shortcut: ${currentQ.shortcutTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onRequestShortcut(currentQ, selectedOption) },
                    enabled = aptitudeAiState !is AiState.Loading,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ask_ai_shortcut_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ask AI Shortcut Tutor")
                }

                when (aptitudeAiState) {
                    is AiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Preparing shortcut breakdown...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is AiState.Streaming -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aptitudeAiState.partialText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is AiState.Success -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aptitudeAiState.data,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is AiState.Error -> {
                        Text(
                            text = aptitudeAiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    AiState.Idle -> Unit
                }

                Button(
                    onClick = {
                        onClearAiHint()
                        if (currentIndex + 1 < quizQuestions.size) {
                            currentIndex += 1
                            selectedOption = null
                        } else {
                            quizFinished = true
                            onSaveQuizResult(selectedCategory, quizQuestions.size, correctCount, elapsedSeconds)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("aptitude_next_button")
                ) {
                    Text(if (currentIndex + 1 < quizQuestions.size) "Next Question" else "Finish & Save Score")
                }
            }
        }
    }
}

@Composable
private fun TopicInfoCard(title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
