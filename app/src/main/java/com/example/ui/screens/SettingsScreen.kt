package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppSettings
import com.example.data.DifficultyFilter
import com.example.data.LearningLevel
import com.example.data.ResponseLength
import com.example.data.TeachingStyle
import com.example.data.ThemeMode
import com.example.data.VoiceLanguage
import com.example.ui.theme.SignalTeal
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    isSpeaking: Boolean,
    ttsError: String?,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onSelectLearningLevel: (LearningLevel) -> Unit,
    onSelectTeachingStyle: (TeachingStyle) -> Unit,
    onSelectResponseLength: (ResponseLength) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onVoicePitchChange: (Float) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleMute: (Boolean) -> Unit = {},
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleCoachLanguage: (Boolean) -> Unit,
    onToggleAutoReadCoach: (Boolean) -> Unit,
    onToggleAutoReadMock: (Boolean) -> Unit,
    onSelectAptitudeTimer: (Int) -> Unit,
    onSelectDefaultDifficulty: (DifficultyFilter) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onTestVoice: (String) -> Unit,
    onStopVoice: () -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onStopVoice()
        onBack()
    }

    val haptic = LocalHapticFeedback.current
    var showResetDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title)) },
            navigationIcon = {
                IconButton(
                    onClick = {
                        onStopVoice()
                        onBack()
                    },
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // AI Voice Teacher Language, Style, Length & Pacing
            item {
                SettingsSectionCard(
                    title = "AI Voice Teacher",
                    subtitle = "Language, teaching style, length, and voice pacing.",
                    icon = Icons.Filled.Translate
                ) {
                    Text(
                        text = "Teacher Language",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceLanguage.entries.forEach { lang ->
                            val selected = settings.voiceLanguage == lang
                            val label = when {
                                lang == VoiceLanguage.TANGLISH -> "Tanglish (தமிழ் in EN)"
                                lang.nativeLabel == lang.displayName -> lang.displayName
                                else -> "${lang.nativeLabel} · ${lang.displayName}"
                            }
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (settings.hapticFeedbackEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectLanguage(lang)
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("lang_chip_${lang.key}")
                            )
                        }
                    }

                    if (settings.voiceLanguage == VoiceLanguage.TANGLISH) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tanglish mode teaches in friendly Tamil using English letters mixed with tech terms, spoken clearly with an Indian English voice.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Teaching Style", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TeachingStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.teachingStyle == style,
                                onClick = { onSelectTeachingStyle(style) },
                                label = { Text(style.label) },
                                modifier = Modifier.testTag("style_chip_${style.key.lowercase(Locale.US)}")
                            )
                        }
                    }
                    Text(
                        text = settings.teachingStyle.promptHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Response Length", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ResponseLength.entries.forEach { len ->
                            FilterChip(
                                selected = settings.responseLength == len,
                                onClick = { onSelectResponseLength(len) },
                                label = { Text(len.label) },
                                modifier = Modifier.testTag("length_chip_${len.key.lowercase(Locale.US)}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Speech Speed Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Speech Speed", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = String.format(Locale.US, "%.2fx", settings.speechRate),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.speechRate,
                            onValueChange = onSpeechRateChange,
                            valueRange = 0.7f..1.4f,
                            steps = 13,
                            modifier = Modifier.testTag("settings_speech_rate_slider")
                        )
                    }

                    // Voice Pitch Slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Voice Pitch", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = String.format(Locale.US, "%.2f", settings.voicePitch),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.voicePitch,
                            onValueChange = onVoicePitchChange,
                            valueRange = 0.75f..1.3f,
                            steps = 10,
                            modifier = Modifier.testTag("settings_voice_pitch_slider")
                        )
                    }

                    SettingsSwitchRow(
                        title = "Mute all voice",
                        subtitle = "Silence welcome greetings, lessons, mock questions, and coach replies",
                        checked = settings.isVoiceMuted,
                        onCheckedChange = onToggleMute,
                        testTag = "settings_mute_voice_switch"
                    )

                    SettingsSwitchRow(
                        title = "Auto-speak voice lessons",
                        subtitle = "Read each AI Voice Teacher lesson aloud automatically",
                        checked = settings.autoSpeakLessons,
                        onCheckedChange = onToggleAutoSpeak,
                        testTag = "settings_autospeak_switch"
                    )

                    SettingsSwitchRow(
                        title = "Keep screen awake",
                        subtitle = "Prevent sleep during Voice Teacher and Mock sessions",
                        checked = settings.keepScreenOnDuringVoice,
                        onCheckedChange = onToggleKeepScreenOn,
                        testTag = "settings_keep_screen_on_switch"
                    )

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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onTestVoice(samplePhraseFor(settings.voiceLanguage)) },
                            enabled = !settings.isVoiceMuted,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalTeal,
                                contentColor = MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_test_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (settings.isVoiceMuted) "Voice Muted" else "Test Voice",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isSpeaking) {
                            OutlinedButton(
                                onClick = onStopVoice,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("settings_stop_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = stringResource(R.string.cd_stop_audio),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Stop")
                            }
                        }
                    }
                }
            }

            // AI Coach & Mock Interview Settings
            item {
                SettingsSectionCard(
                    title = "AI Coach & Mock Interview",
                    subtitle = "Control chat language and hands-free spoken prompts.",
                    icon = Icons.Filled.RecordVoiceOver
                ) {
                    SettingsSwitchRow(
                        title = "Use teacher language in Coach chat",
                        subtitle = "Reply in ${settings.voiceLanguage.displayName} when chatting with AI Coach",
                        checked = settings.coachUseVoiceLanguage,
                        onCheckedChange = onToggleCoachLanguage,
                        testTag = "settings_coach_lang_switch"
                    )
                    SettingsSwitchRow(
                        title = "Auto-read AI Coach replies",
                        subtitle = "Speak new Coach messages aloud automatically",
                        checked = settings.autoReadCoachReplies,
                        onCheckedChange = onToggleAutoReadCoach,
                        testTag = "settings_autoread_coach_switch"
                    )
                    SettingsSwitchRow(
                        title = "Auto-read mock questions",
                        subtitle = "Speak each new interview question when it appears",
                        checked = settings.autoReadMockQuestions,
                        onCheckedChange = onToggleAutoReadMock,
                        testTag = "settings_autoread_mock_switch"
                    )
                }
            }

            // Practice & Quiz Settings
            item {
                SettingsSectionCard(
                    title = "Practice & Quizzes",
                    subtitle = "Choose your learning step, timer pace, and difficulty filters.",
                    icon = Icons.Filled.Timer
                ) {
                    Text("Step-by-Step Learning Level", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LearningLevel.entries.forEach { level ->
                            FilterChip(
                                selected = settings.learningLevel == level,
                                onClick = { onSelectLearningLevel(level) },
                                label = { Text("${level.stepNumber}. ${level.shortLabel}") },
                                modifier = Modifier.testTag("settings_level_${level.key.lowercase(Locale.US)}")
                            )
                        }
                    }
                    Text(
                        text = settings.learningLevel.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Aptitude Timer per Question", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(30, 45, 60, 90).forEach { seconds ->
                            FilterChip(
                                selected = settings.aptitudeSecondsPerQuestion == seconds,
                                onClick = { onSelectAptitudeTimer(seconds) },
                                label = { Text("${seconds}s") },
                                modifier = Modifier.testTag("timer_chip_${seconds}")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text("Default Difficulty", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DifficultyFilter.entries.forEach { diff ->
                            FilterChip(
                                selected = settings.defaultDifficulty == diff,
                                onClick = { onSelectDefaultDifficulty(diff) },
                                label = { Text(diff.label) },
                                modifier = Modifier.testTag("diff_chip_${diff.key.lowercase(Locale.US)}")
                            )
                        }
                    }
                }
            }

            // Appearance & Feedback
            item {
                SettingsSectionCard(
                    title = "Appearance & Feedback",
                    subtitle = "Personalize theme mode and touch feedback.",
                    icon = Icons.Filled.GraphicEq
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                ThemeMode.LIGHT -> Icons.Filled.LightMode
                                ThemeMode.DARK -> Icons.Filled.DarkMode
                            }
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.key.lowercase(Locale.US)}")
                            )
                        }
                    }
                    SettingsSwitchRow(
                        title = "Haptic feedback",
                        subtitle = "Subtle vibration when tapping quiz choices and voice buttons",
                        checked = settings.hapticFeedbackEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "settings_haptics_switch"
                    )
                }
            }

            // App Info & Reset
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("PrepMate AI", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Reset All Settings")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset settings?") },
            text = { Text("This restores voice language, teaching style, timer pace, and appearance to their defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onStopVoice()
                        onResetSettings()
                    },
                    modifier = Modifier.testTag("settings_reset_confirm_button")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun samplePhraseFor(language: VoiceLanguage): String = when (language) {
    VoiceLanguage.EN_US, VoiceLanguage.EN_GB ->
        "Hello! I am your PrepMate AI voice teacher. Ready to master your next interview?"
    VoiceLanguage.EN_IN ->
        "Hi there! I am your PrepMate AI voice teacher. Let us prepare for your placement interview together."
    VoiceLanguage.TANGLISH ->
        "Vanakkam! Naan unga PrepMate AI voice teacher. Interview-ku easy-a prepare pannalam!"
    VoiceLanguage.TA_IN ->
        "வணக்கம்! நான் உங்கள் ப்ரெப்மேட் ஏஐ ஆசிரியர். நேர்காணலுக்கு தயாராகலாம்."
    VoiceLanguage.HI_IN ->
        "नमस्ते! मैं आपका प्रेपमेट एआई शिक्षक हूं। चलिए इंटरव्यू की तैयारी शुरू करते हैं।"
    VoiceLanguage.TE_IN ->
        "నమస్కారం! నేను మీ ప్రెప్‌మేట్ ఏఐ టీచర్. ఇంటర్వ్యూ కోసం సిద్ధమవుదాం."
    VoiceLanguage.ML_IN ->
        "നമസ്കാരം! ഞാൻ നിങ്ങളുടെ പ്രെപ്പ്മേറ്റ് എഐ അധ്യാപകനാണ്. ഇന്റർവ്യൂ തയ്യാറാകാം."
    VoiceLanguage.KN_IN ->
        "ನಮಸ್ಕಾರ! ನಾನು ನಿಮ್ಮ ಪ್ರೆಪ್‌ಮೇಟ್ ಎಐ ಶಿಕ್ಷಕ. ಸಂದರ್ಶನಕ್ಕೆ ಸಿದ್ಧರಾಗೋಣ."
    VoiceLanguage.ES_ES ->
        "Hola! Soy tu profesor de voz PrepMate AI. Listo para practicar tu entrevista?"
    VoiceLanguage.FR_FR ->
        "Bonjour! Je suis votre professeur vocal PrepMate AI. Pret pour votre entretien?"
}
