package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.UiState
import com.example.core.VoiceTeacherEngine
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.core.buildWelcomeBackMessage
import com.example.core.signOut
import com.example.data.AiCoachRepository
import com.example.data.AppSettings
import com.example.data.AppSettingsStore
import com.example.data.PrepMateRepository
import com.example.data.ThemeMode
import com.example.ui.screens.AptitudeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CoachScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InterviewScreen
import com.example.ui.screens.MockInterviewScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VoiceTutorScreen
import com.example.ui.theme.PrepMateTheme
import com.example.viewmodel.PrepMateViewModel
import kotlinx.coroutines.launch
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    NavTab("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavTab("interview", R.string.nav_interview, Icons.Filled.QuestionAnswer, Icons.Outlined.QuestionAnswer),
    NavTab("aptitude", R.string.nav_aptitude, Icons.Filled.Calculate, Icons.Outlined.Calculate),
    NavTab("mock", R.string.nav_mock, Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
    NavTab("coach", R.string.nav_coach, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settingsStore = remember(context) { AppSettingsStore(context.applicationContext) }
            val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            PrepMateTheme(darkTheme = isDark) {
                PrepMateRoot(
                    settings = settings,
                    settingsStore = settingsStore
                )
            }
        }
    }
}

@Composable
private fun PrepMateRoot(
    settings: AppSettings,
    settingsStore: AppSettingsStore,
    auth: FirebaseAuth = Firebase.auth
) {
    val authFlowUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var refreshTick by remember { mutableStateOf(0) }
    val user = remember(authFlowUser, refreshTick) { authFlowUser ?: auth.currentUser }
    if (user == null) {
        val scope = rememberCoroutineScope()
        AuthScreen(
            settings = settings,
            onToggleMute = { muted -> scope.launch { settingsStore.setVoiceMuted(muted) } },
            onAuthSuccess = { refreshTick += 1 }
        )
    } else {
        key(user.uid) {
            AuthenticatedApp(
                currentUserId = user.uid,
                userEmail = user.email,
                initialDisplayName = user.displayName ?: "Student",
                settings = settings,
                settingsStore = settingsStore
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userEmail: String?,
    initialDisplayName: String,
    settings: AppSettings,
    settingsStore: AppSettingsStore
) {
    val viewModel: PrepMateViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PrepMateViewModel(
                    repository = PrepMateRepository(db),
                    aiRepository = AiCoachRepository(),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val voiceEngine = remember(context) { VoiceTeacherEngine(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, voiceEngine) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                voiceEngine.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            voiceEngine.release()
        }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val recordsState by viewModel.recordsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val coachMessagesState by viewModel.coachMessagesState.collectAsStateWithLifecycle()
    val coachAiState by viewModel.coachAiState.collectAsStateWithLifecycle()
    val evalAiState by viewModel.evalAiState.collectAsStateWithLifecycle()
    val aptitudeAiState by viewModel.aptitudeAiState.collectAsStateWithLifecycle()
    val mockRoundType by viewModel.mockRoundType.collectAsStateWithLifecycle()
    val mockTurns by viewModel.mockTurns.collectAsStateWithLifecycle()
    val mockActive by viewModel.mockActive.collectAsStateWithLifecycle()
    val mockAiState by viewModel.mockAiState.collectAsStateWithLifecycle()
    val voiceLessonState by viewModel.voiceLessonState.collectAsStateWithLifecycle()
    val lastVoiceQuestion by viewModel.lastVoiceQuestion.collectAsStateWithLifecycle()
    val isSpeaking by voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val ttsError by voiceEngine.error.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    LaunchedEffect(settings.voiceLanguage.code, settings.speechRate, settings.voicePitch, settings.isVoiceMuted) {
        voiceEngine.setLanguage(settings.voiceLanguage.code)
        voiceEngine.setSpeechRate(settings.speechRate)
        voiceEngine.setPitch(settings.voicePitch)
        voiceEngine.setMuted(settings.isVoiceMuted)
    }

    var hasSpokenWelcomeBack by rememberSaveable(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(currentUserId, settings.autoSpeakLessons, settings.isVoiceMuted) {
        if (!hasSpokenWelcomeBack && settings.autoSpeakLessons && !settings.isVoiceMuted) {
            hasSpokenWelcomeBack = true
            voiceEngine.speak(buildWelcomeBackMessage(initialDisplayName, settings.voiceLanguage))
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf("home") }
    var showProfile by remember { mutableStateOf(false) }
    var showVoiceTutor by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMsg) {
        val msg = snackbarMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val records = (recordsState as? UiState.Success)?.data.orEmpty()
    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.questionId }.toSet() }
    val coachMessages = (coachMessagesState as? UiState.Success)?.data.orEmpty()

    if (showSettings) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            SettingsScreen(
                settings = settings,
                isSpeaking = isSpeaking,
                ttsError = ttsError,
                onSelectLanguage = { lang -> scope.launch { settingsStore.setVoiceLanguage(lang) } },
                onSelectLearningLevel = { level -> scope.launch { settingsStore.setLearningLevel(level) } },
                onSelectTeachingStyle = { style -> scope.launch { settingsStore.setTeachingStyle(style) } },
                onSelectResponseLength = { len -> scope.launch { settingsStore.setResponseLength(len) } },
                onSpeechRateChange = { rate -> scope.launch { settingsStore.setSpeechRate(rate) } },
                onVoicePitchChange = { pitch -> scope.launch { settingsStore.setVoicePitch(pitch) } },
                onToggleAutoSpeak = { enabled -> scope.launch { settingsStore.setAutoSpeakLessons(enabled) } },
                onToggleMute = { muted ->
                    voiceEngine.setMuted(muted)
                    scope.launch { settingsStore.setVoiceMuted(muted) }
                },
                onToggleKeepScreenOn = { enabled -> scope.launch { settingsStore.setKeepScreenOnDuringVoice(enabled) } },
                onToggleCoachLanguage = { enabled -> scope.launch { settingsStore.setCoachUseVoiceLanguage(enabled) } },
                onToggleAutoReadCoach = { enabled -> scope.launch { settingsStore.setAutoReadCoachReplies(enabled) } },
                onToggleAutoReadMock = { enabled -> scope.launch { settingsStore.setAutoReadMockQuestions(enabled) } },
                onSelectAptitudeTimer = { secs -> scope.launch { settingsStore.setAptitudeSecondsPerQuestion(secs) } },
                onSelectDefaultDifficulty = { diff -> scope.launch { settingsStore.setDefaultDifficulty(diff) } },
                onToggleHaptics = { enabled -> scope.launch { settingsStore.setHapticFeedbackEnabled(enabled) } },
                onSelectThemeMode = { mode -> scope.launch { settingsStore.setThemeMode(mode) } },
                onTestVoice = { sample -> voiceEngine.speak(sample) },
                onStopVoice = { voiceEngine.stop() },
                onResetSettings = {
                    scope.launch {
                        settingsStore.resetToDefaults()
                        snackbarHostState.showSnackbar("Settings reset to defaults")
                    }
                },
                onBack = { showSettings = false },
                modifier = Modifier.padding(padding)
            )
        }
        return
    }

    if (showVoiceTutor) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            VoiceTutorScreen(
                lessonState = voiceLessonState,
                lastQuestion = lastVoiceQuestion,
                isSpeaking = isSpeaking,
                speechRate = settings.speechRate,
                selectedLanguage = settings.voiceLanguage,
                learningLevel = settings.learningLevel,
                teachingStyle = settings.teachingStyle,
                autoSpeak = settings.autoSpeakLessons,
                keepScreenOn = settings.keepScreenOnDuringVoice,
                hapticFeedbackEnabled = settings.hapticFeedbackEnabled,
                ttsError = ttsError,
                onSetSpeechRate = { rate -> scope.launch { settingsStore.setSpeechRate(rate) } },
                onSelectLearningLevel = { level -> scope.launch { settingsStore.setLearningLevel(level) } },
                onToggleAutoSpeak = { enabled -> scope.launch { settingsStore.setAutoSpeakLessons(enabled) } },
                onOpenSettings = { showSettings = true },
                onAskTeacher = { question, autoSpeak ->
                    voiceEngine.stop()
                    viewModel.askVoiceTeacher(
                        topicOrQuestion = question,
                        languageName = settings.voiceLanguage.promptInstruction,
                        teachingStyleHint = settings.teachingStyle.promptHint,
                        responseLengthHint = settings.responseLength.voiceWordHint,
                        learningLevelHint = settings.learningLevel.promptDirective
                    ) { lesson ->
                        if (autoSpeak) voiceEngine.speak(lesson)
                    }
                },
                onSpeakText = { voiceEngine.speak(it) },
                onStopSpeaking = { voiceEngine.stop() },
                onBack = { showVoiceTutor = false },
                modifier = Modifier.padding(padding)
            )
        }
        return
    }

    if (showProfile) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            ProfileScreen(
                userEmail = userEmail,
                profile = profile,
                records = records,
                onBack = { showProfile = false },
                onOpenSettings = { showSettings = true },
                onSaveProfile = { name, role, goal -> viewModel.updateProfile(name, role, goal) },
                onDeleteRecord = { id -> viewModel.deleteRecord(id) },
                onSignOut = {
                    signOut(credentialManager, scope)
                },
                modifier = Modifier.padding(padding)
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        mainTabs.forEach { tab ->
                            val selected = activeTab == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab.route },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        mainTabs.forEach { tab ->
                            val selected = activeTab == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab.route },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        "home" -> HomeScreen(
                            profile = profile,
                            records = records,
                            bookmarkCount = bookmarks.size,
                            learningLevel = settings.learningLevel,
                            onSelectLearningLevel = { level -> scope.launch { settingsStore.setLearningLevel(level) } },
                            onPracticeLevel = { level ->
                                scope.launch { settingsStore.setDefaultDifficulty(level.mappedDifficulty) }
                                activeTab = "interview"
                            },
                            onNavigateToTab = { activeTab = it },
                            onOpenProfile = { showProfile = true },
                            onOpenSettings = { showSettings = true },
                            onOpenVoiceTutor = { showVoiceTutor = true },
                            isVoiceMuted = settings.isVoiceMuted,
                            onToggleVoiceMute = {
                                val nextMuted = !settings.isVoiceMuted
                                voiceEngine.setMuted(nextMuted)
                                scope.launch { settingsStore.setVoiceMuted(nextMuted) }
                            }
                        )
                        "interview" -> InterviewScreen(
                            bookmarkedIds = bookmarkedIds,
                            evalState = evalAiState,
                            defaultDifficulty = settings.defaultDifficulty,
                            onToggleBookmark = { q, isSaved ->
                                viewModel.toggleBookmark(
                                    questionId = q.id,
                                    questionType = "INTERVIEW",
                                    category = q.category,
                                    prompt = q.question,
                                    isSaved = isSaved
                                )
                            },
                            onEvaluateAnswer = { q, ans -> viewModel.evaluateInterviewPracticeAnswer(q, ans) },
                            onResetEval = { viewModel.resetInterviewEval() }
                        )
                        "aptitude" -> AptitudeScreen(
                            aptitudeAiState = aptitudeAiState,
                            secondsPerQuestion = settings.aptitudeSecondsPerQuestion,
                            defaultDifficulty = settings.defaultDifficulty,
                            hapticFeedbackEnabled = settings.hapticFeedbackEnabled,
                            onRequestShortcut = { q, idx -> viewModel.requestAptitudeShortcut(q, idx) },
                            onClearAiHint = { viewModel.clearAptitudeAiHint() },
                            onSaveQuizResult = { cat, total, correct, secs ->
                                viewModel.saveAptitudeResult(cat, total, correct, secs)
                            }
                        )
                        "mock" -> MockInterviewScreen(
                            selectedRound = mockRoundType,
                            isActive = mockActive,
                            turns = mockTurns,
                            mockAiState = mockAiState,
                            isSpeaking = isSpeaking,
                            voiceLanguageCode = settings.voiceLanguage.code,
                            learningLevel = settings.learningLevel,
                            autoReadQuestions = settings.autoReadMockQuestions,
                            keepScreenOn = settings.keepScreenOnDuringVoice,
                            hapticFeedbackEnabled = settings.hapticFeedbackEnabled,
                            onSelectRound = { viewModel.setMockRoundType(it) },
                            onSelectLearningLevel = { level -> scope.launch { settingsStore.setLearningLevel(level) } },
                            onStartSession = { viewModel.startMockSession(settings.learningLevel.promptDirective) },
                            onSubmitAnswer = { viewModel.submitMockAnswer(it, settings.learningLevel.promptDirective) },
                            onFinishSession = {
                                voiceEngine.stop()
                                viewModel.finishAndSaveMockSession()
                            },
                            onSpeakText = { voiceEngine.speak(it) },
                            onStopSpeaking = { voiceEngine.stop() }
                        )
                        "coach" -> CoachScreen(
                            messages = coachMessages,
                            coachAiState = coachAiState,
                            isSpeaking = isSpeaking,
                            activeLanguageLabel = if (settings.coachUseVoiceLanguage) {
                                "${settings.learningLevel.shortLabel} • ${settings.voiceLanguage.displayName}"
                            } else {
                                settings.learningLevel.shortLabel
                            },
                            onSendMessage = { prompt ->
                                viewModel.sendCoachMessage(
                                    prompt = prompt,
                                    languageInstruction = if (settings.coachUseVoiceLanguage) {
                                        settings.voiceLanguage.promptInstruction
                                    } else {
                                        null
                                    },
                                    responseLengthHint = settings.responseLength.coachHint,
                                    learningLevelHint = settings.learningLevel.promptDirective,
                                    onReplyComplete = if (settings.autoReadCoachReplies) {
                                        { reply -> voiceEngine.speak(reply) }
                                    } else {
                                        null
                                    }
                                )
                            },
                            onClearChat = { viewModel.clearCoachConversation() },
                            onSpeakText = { voiceEngine.speak(it) },
                            onStopSpeaking = { voiceEngine.stop() },
                            onOpenVoiceTutor = { showVoiceTutor = true },
                            onOpenSettings = { showSettings = true }
                        )
                    }
                }
            }
        }
    }
}
