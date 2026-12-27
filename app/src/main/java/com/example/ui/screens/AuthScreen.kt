package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.VoiceTeacherEngine
import com.example.core.attemptAutoSignIn
import com.example.core.buildWelcomeMessage
import com.example.core.getAppSigningSha1
import com.example.core.onGoogleSignInClicked
import com.example.core.openCreateGoogleAccount
import com.example.data.AppSettings
import com.example.ui.theme.HeroNavy
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalTeal

@Composable
fun AuthScreen(
    settings: AppSettings = AppSettings(),
    onToggleMute: (Boolean) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showShaHelp by remember { mutableStateOf(false) }
    var copiedSha by remember { mutableStateOf(false) }
    val appSha1 = remember(context) { getAppSigningSha1(context) }

    val isPreview = LocalInspectionMode.current
    val voiceEngine = remember(context, isPreview) {
        if (isPreview) null else VoiceTeacherEngine(context)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, voiceEngine) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                voiceEngine?.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            voiceEngine?.release()
        }
    }
    val isWelcomeSpeaking by (voiceEngine?.isSpeaking?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) })
    var hasPlayedWelcome by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(voiceEngine, settings.voiceLanguage.code, settings.speechRate, settings.voicePitch, settings.isVoiceMuted) {
        voiceEngine?.setLanguage(settings.voiceLanguage.code)
        voiceEngine?.setSpeechRate(settings.speechRate)
        voiceEngine?.setPitch(settings.voicePitch)
        voiceEngine?.setMuted(settings.isVoiceMuted)
    }

    LaunchedEffect(voiceEngine, settings.isVoiceMuted) {
        if (voiceEngine != null && !hasPlayedWelcome && !settings.isVoiceMuted) {
            hasPlayedWelcome = true
            voiceEngine.speak(buildWelcomeMessage(settings.voiceLanguage))
        }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val previewHero = if (isPreview) painterResource(R.drawable.img_auth_hero) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HeroNavy, Color(0xFF152850), HeroNavy)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = SignalTeal.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "PLACEMENT STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (settings.isVoiceMuted) {
                                    onToggleMute(false)
                                    voiceEngine?.setMuted(false)
                                    voiceEngine?.speak(buildWelcomeMessage(settings.voiceLanguage))
                                } else if (isWelcomeSpeaking) {
                                    voiceEngine?.stop()
                                } else {
                                    voiceEngine?.speak(buildWelcomeMessage(settings.voiceLanguage))
                                }
                            },
                            color = when {
                                settings.isVoiceMuted -> Color.White.copy(alpha = 0.08f)
                                isWelcomeSpeaking -> SignalTeal.copy(alpha = 0.24f)
                                else -> Color.White.copy(alpha = 0.12f)
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("auth_welcome_voice_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        settings.isVoiceMuted -> Icons.AutoMirrored.Filled.VolumeOff
                                        isWelcomeSpeaking -> Icons.Filled.Stop
                                        else -> Icons.AutoMirrored.Filled.VolumeUp
                                    },
                                    contentDescription = stringResource(
                                        when {
                                            settings.isVoiceMuted -> R.string.cd_unmute_voice
                                            isWelcomeSpeaking -> R.string.cd_stop_welcome_voice
                                            else -> R.string.cd_play_welcome_voice
                                        }
                                    ),
                                    tint = when {
                                        settings.isVoiceMuted -> Color.White.copy(alpha = 0.65f)
                                        isWelcomeSpeaking -> SignalTeal
                                        else -> Color.White
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        when {
                                            settings.isVoiceMuted -> R.string.voice_muted_label
                                            isWelcomeSpeaking -> R.string.welcome_voice_playing
                                            else -> R.string.welcome_voice_label
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        settings.isVoiceMuted -> Color.White.copy(alpha = 0.65f)
                                        isWelcomeSpeaking -> SignalTeal
                                        else -> Color.White
                                    }
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val nextMuted = !settings.isVoiceMuted
                                onToggleMute(nextMuted)
                                voiceEngine?.setMuted(nextMuted)
                            },
                            modifier = Modifier.testTag("auth_mute_voice_button")
                        ) {
                            Icon(
                                imageVector = if (settings.isVoiceMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(
                                    if (settings.isVoiceMuted) R.string.cd_unmute_voice else R.string.cd_mute_voice
                                ),
                                tint = if (settings.isVoiceMuted) SignalAmber else Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PrepMate AI",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Your personal coach for technical interviews, timed aptitude tests, and voice-driven mock rounds.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                }

                AsyncImage(
                    model = R.drawable.img_auth_hero,
                    contentDescription = stringResource(R.string.cd_auth_hero),
                    placeholder = previewHero,
                    error = previewHero,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(20.dp))
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureLine(
                        icon = Icons.Filled.RecordVoiceOver,
                        tint = SignalTeal,
                        title = "AI Mock Interviews",
                        subtitle = "Live follow-up questions with rubric scoring"
                    )
                    FeatureLine(
                        icon = Icons.Filled.Calculate,
                        tint = SignalAmber,
                        title = "Timed Aptitude Drills",
                        subtitle = "Quantitative, logical & verbal shortcut tricks"
                    )
                    FeatureLine(
                        icon = Icons.Filled.AutoAwesome,
                        tint = Color(0xFF60A5FA),
                        title = "Curated Q&A Bank + Coach",
                        subtitle = "Java, Python, C, SQL, React, JS & HR topics"
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_error_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            val showCopyButton = !appSha1.isNullOrBlank() &&
                                (errorMessage.orEmpty().contains("SHA-1", ignoreCase = true) ||
                                    errorMessage.orEmpty().contains("fingerprint", ignoreCase = true) ||
                                    errorMessage.orEmpty().contains("28444"))
                            if (showCopyButton && appSha1 != null) {
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("App SHA-1", appSha1))
                                        copiedSha = true
                                    },
                                    modifier = Modifier.testTag("auth_copy_sha1_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (copiedSha) "SHA-1 Copied!" else "Copy SHA-1")
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        errorMessage = null
                        copiedSha = false
                        voiceEngine?.stop()
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = HeroNavy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = HeroNavy,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sign_in_with_google),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        errorMessage = null
                        val opened = openCreateGoogleAccount(context)
                        if (!opened) {
                            errorMessage = "Couldn't open Google account setup on this device."
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_google_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.create_google_account),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Text(
                    text = "Sign in with Google or create a new Google account to sync your streaks, bookmarks, scores, and AI coaching history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.62f)
                )

                if (!appSha1.isNullOrBlank()) {
                    TextButton(
                        onClick = { showShaHelp = !showShaHelp },
                        modifier = Modifier.testTag("auth_trouble_signing_in_button")
                    ) {
                        Text(
                            text = if (showShaHelp) "Hide signing key (SHA-1)" else "Trouble signing in? View APK SHA-1",
                            style = MaterialTheme.typography.labelMedium,
                            color = SignalTeal
                        )
                    }
                    if (showShaHelp) {
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Add this SHA-1 in Firebase Console → Project Settings → Your Android app:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = appSha1,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SignalTeal
                                )
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("App SHA-1", appSha1))
                                        copiedSha = true
                                    },
                                    modifier = Modifier.testTag("auth_help_copy_sha1_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (copiedSha) "SHA-1 Copied!" else "Copy SHA-1",
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureLine(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    Surface(
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.18f))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
            }
        }
    }
}
