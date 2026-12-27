package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AiState
import com.example.data.LearningLevel
import com.example.data.TeachingStyle
import com.example.data.VoiceLanguage
import com.example.ui.components.AiCoachAvatar
import com.example.ui.theme.HeroNavy
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalTeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceTutorScreen(
    lessonState: AiState<String>,
    lastQuestion: String,
    isSpeaking: Boolean,
    speechRate: Float,
    selectedLanguage: VoiceLanguage,
    learningLevel: LearningLevel,
    teachingStyle: TeachingStyle,
    autoSpeak: Boolean,
    keepScreenOn: Boolean,
    hapticFeedbackEnabled: Boolean,
    ttsError: String?,
    onSetSpeechRate: (Float) -> Unit,
    onSelectLearningLevel: (LearningLevel) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onAskTeacher: (question: String, autoSpeak: Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onStopSpeaking()
        onBack()
    }
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    DisposableEffect(view, keepScreenOn) {
        val previous = view.keepScreenOn
        view.keepScreenOn = keepScreenOn
        onDispose {
            view.keepScreenOn = previous
        }
    }
    DisposableEffect(Unit) {
        onDispose { onStopSpeaking() }
    }

    var typedQuestion by remember { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val quickTopics = learningLevel.quickTopics

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                micNotice = null
                onAskTeacher(spoken, autoSpeak)
            }
        }
    }

    val isThinking = lessonState is AiState.Loading
    val isStreaming = lessonState is AiState.Streaming
    val lessonText = when (lessonState) {
        is AiState.Streaming -> lessonState.partialText
        is AiState.Success -> lessonState.data
        else -> ""
    }

    val statusText = when {
        isSpeaking -> "Speaking lesson..."
        isThinking -> "Preparing your lesson..."
        isStreaming -> "Teaching..."
        else -> "Tap the mic to learn aloud"
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("AI Voice Teacher") },
            navigationIcon = {
                IconButton(
                    onClick = {
                        onStopSpeaking()
                        onBack()
                    },
                    modifier = Modifier.testTag("voice_tutor_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        onStopSpeaking()
                        onOpenSettings()
                    },
                    modifier = Modifier.testTag("voice_tutor_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.cd_settings)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = if (autoSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = if (autoSpeak) SignalTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Switch(
                        checked = autoSpeak,
                        onCheckedChange = {
                            onToggleAutoSpeak(it)
                            if (!it) onStopSpeaking()
                        },
                        modifier = Modifier.testTag("voice_autospeak_switch")
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Animated Voice Orb Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(HeroNavy, Color(0xFF152850))
                        )
                    )
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VoicePulseOrb(isActive = isSpeaking || isThinking || isStreaming)

                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )

                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "${learningLevel.shortLabel}  •  ${selectedLanguage.displayName}  •  ${teachingStyle.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onStopSpeaking()
                                try {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE,
                                            selectedLanguage.code
                                        )
                                        putExtra(
                                            RecognizerIntent.EXTRA_PROMPT,
                                            "Ask your AI Voice Teacher in ${selectedLanguage.displayName}"
                                        )
                                    }
                                    speechLauncher.launch(intent)
                                } catch (_: Exception) {
                                    micNotice = "Voice mic unavailable on this device — tap a topic chip or type below."
                                }
                            },
                            enabled = !isThinking,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalTeal,
                                contentColor = HeroNavy
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("voice_tutor_mic_button")
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = stringResource(R.string.cd_voice_input))
                            Spacer(Modifier.width(8.dp))
                            Text("Ask by Voice", fontWeight = FontWeight.Bold)
                        }

                        if (isSpeaking) {
                            OutlinedButton(
                                onClick = onStopSpeaking,
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("voice_tutor_stop_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = stringResource(R.string.cd_stop_audio), tint = Color.White)
                                Spacer(Modifier.width(4.dp))
                                Text("Stop", color = Color.White)
                            }
                        } else if (lessonState is AiState.Success) {
                            OutlinedButton(
                                onClick = { onSpeakText(lessonState.data) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("voice_tutor_replay_button")
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = stringResource(R.string.cd_replay_audio), tint = Color.White)
                                Spacer(Modifier.width(4.dp))
                                Text("Replay", color = Color.White)
                            }
                        }
                    }

                    // Speaking speed controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(0.85f to "Slow", 1.0f to "Normal", 1.2f to "Fast").forEach { (rate, label) ->
                            val selected = kotlin.math.abs(speechRate - rate) < 0.05f
                            FilterChip(
                                selected = selected,
                                onClick = { onSetSpeechRate(rate) },
                                label = {
                                    Text(
                                        text = label,
                                        color = if (selected) HeroNavy else Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            if (!micNotice.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = micNotice.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!ttsError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ttsError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Step-by-Step Level Selector
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Step-by-Step Level",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                                .testTag("voice_level_${level.key.lowercase()}")
                        )
                    }
                }
            }

            // Quick Teach Topics
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Quick ${learningLevel.shortLabel} Lessons",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    contentPadding = PaddingValues(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickTopics) { topic ->
                        AssistChip(
                            onClick = { onAskTeacher(topic, autoSpeak) },
                            enabled = !isThinking && !isStreaming,
                            leadingIcon = {
                                Icon(Icons.Filled.GraphicEq, null, tint = SignalTeal, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(topic) }
                        )
                    }
                }
            }

            // Transcript Card
            if (lastQuestion.isNotBlank() || lessonText.isNotBlank() || isThinking || lessonState is AiState.Error) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (lastQuestion.isNotBlank()) {
                            Text(
                                text = "You asked: \"$lastQuestion\"",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        when {
                            isThinking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text(
                                        "Putting together a clear explanation...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            lessonState is AiState.Error -> {
                                Text(
                                    text = lessonState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            lessonText.isNotBlank() -> {
                                Text(
                                    text = lessonText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Pick any topic above or tap \"Ask by Voice\" to hear a short, story-based lesson with a quick check-in question at the end.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // Typed fallback bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = typedQuestion,
                    onValueChange = { typedQuestion = it },
                    placeholder = { Text("Or type a topic to teach aloud...") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_tutor_text_input")
                )
                IconButton(
                    onClick = {
                        val q = typedQuestion.trim()
                        if (q.isNotEmpty()) {
                            typedQuestion = ""
                            onAskTeacher(q, autoSpeak)
                        }
                    },
                    enabled = typedQuestion.isNotBlank() && !isThinking && !isStreaming,
                    modifier = Modifier.testTag("voice_tutor_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun VoicePulseOrb(isActive: Boolean) {
    val transition = rememberInfiniteTransition(label = "voice_pulse")
    val pulse by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isActive) 1.38f else 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 850 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val outerAlpha by transition.animateFloat(
        initialValue = if (isActive) 0.42f else 0.16f,
        targetValue = 0.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 850 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(140.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension * 0.34f
            drawCircle(
                color = (if (isActive) SignalTeal else SignalAmber).copy(alpha = outerAlpha),
                radius = baseRadius * pulse * 1.15f
            )
            drawCircle(
                color = SignalTeal.copy(alpha = if (isActive) 0.30f else 0.12f),
                radius = baseRadius * pulse
            )
        }
        AiCoachAvatar(size = 80.dp)
    }
}
