package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.completePhoneSignIn
import com.example.core.normalizePhoneNumber
import com.example.core.onGoogleSignInClicked
import com.example.core.startPhoneVerification
import com.example.core.validateDisplayName
import com.example.core.validateOtpCode
import com.example.ui.theme.HeroNavy
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalTeal
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

private enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT
}

@Composable
fun AuthScreen(
    onPendingDisplayName: (String?) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var fullName by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+91") }
    var phoneInput by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var sentPhoneE164 by remember { mutableStateOf<String?>(null) }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldown by remember { mutableIntStateOf(0) }

    var isPhoneLoading by remember { mutableStateOf(false) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val anyLoading = isPhoneLoading || isGoogleLoading
    val otpSent = verificationId != null
    val otpSentPrefix = stringResource(R.string.auth_otp_sent_prefix)

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000L)
            resendCooldown -= 1
        }
    }

    fun sendOtp(isResend: Boolean) {
        errorMessage = null
        statusMessage = null
        val nameToUse = if (authMode == AuthMode.CREATE_ACCOUNT) {
            validateDisplayName(fullName) ?: run {
                errorMessage = "Please enter your full name (1–80 characters)."
                return
            }
        } else {
            null
        }
        val e164 = if (isResend && sentPhoneE164 != null) {
            sentPhoneE164!!
        } else {
            normalizePhoneNumber(countryCode, phoneInput) ?: run {
                errorMessage = "Enter a valid phone number with country code (e.g., +91 9876543210)."
                return
            }
        }

        onPendingDisplayName(nameToUse)
        isPhoneLoading = true
        startPhoneVerification(
            context = context,
            e164PhoneNumber = e164,
            resendToken = if (isResend) resendToken else null,
            onCodeSent = { vId, token ->
                isPhoneLoading = false
                verificationId = vId
                resendToken = token
                sentPhoneE164 = e164
                resendCooldown = 30
                statusMessage = "$otpSentPrefix $e164"
            },
            onAutoVerified = { credential ->
                completePhoneSignIn(
                    credential = credential,
                    displayNameForNewAccount = nameToUse,
                    onAuthSuccess = {
                        isPhoneLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isPhoneLoading = false
                        onPendingDisplayName(null)
                        errorMessage = msg
                    },
                    scope = scope
                )
            },
            onError = { msg ->
                isPhoneLoading = false
                onPendingDisplayName(null)
                errorMessage = msg
            }
        )
    }

    fun verifyOtp() {
        errorMessage = null
        val vId = verificationId ?: run {
            errorMessage = "Please request an OTP code first."
            return
        }
        val code = validateOtpCode(otpInput) ?: run {
            errorMessage = "Enter the 6-digit OTP code from your SMS."
            return
        }
        val nameToUse = if (authMode == AuthMode.CREATE_ACCOUNT) validateDisplayName(fullName) else null
        onPendingDisplayName(nameToUse)
        isPhoneLoading = true
        val credential = PhoneAuthProvider.getCredential(vId, code)
        completePhoneSignIn(
            credential = credential,
            displayNameForNewAccount = nameToUse,
            onAuthSuccess = {
                isPhoneLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isPhoneLoading = false
                onPendingDisplayName(null)
                errorMessage = msg
            },
            scope = scope
        )
    }

    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_auth_hero) else null
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SignalTeal,
        unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
        focusedLabelColor = SignalTeal,
        unfocusedLabelColor = Color.White.copy(alpha = 0.72f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = SignalTeal,
        focusedLeadingIconColor = SignalTeal,
        unfocusedLeadingIconColor = Color.White.copy(alpha = 0.65f),
        focusedPlaceholderColor = Color.White.copy(alpha = 0.4f),
        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.4f),
        disabledTextColor = Color.White.copy(alpha = 0.6f),
        disabledBorderColor = Color.White.copy(alpha = 0.16f),
        disabledLabelColor = Color.White.copy(alpha = 0.45f)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(HeroNavy, Color(0xFF152850), HeroNavy)
                )
            )
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PrepMate AI",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                Text(
                    text = "Your personal coach for technical interviews, timed aptitude tests, and voice-driven mock rounds.",
                    style = MaterialTheme.typography.bodyMedium,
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
                    .aspectRatio(16f / 7.4f)
                    .clip(RoundedCornerShape(18.dp))
            )

            // Main Auth Card (Sign In / Create Account with Phone OTP + Google)
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AuthModeSelector(
                        selectedMode = authMode,
                        enabled = !anyLoading,
                        onSelectMode = { mode ->
                            if (authMode != mode) {
                                authMode = mode
                                errorMessage = null
                                statusMessage = null
                                verificationId = null
                                otpInput = ""
                                resendCooldown = 0
                                onPendingDisplayName(null)
                            }
                        }
                    )

                    AnimatedVisibility(visible = authMode == AuthMode.CREATE_ACCOUNT) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { if (it.length <= 80) fullName = it },
                            label = { Text(stringResource(R.string.auth_full_name_label)) },
                            placeholder = { Text(stringResource(R.string.auth_full_name_hint)) },
                            leadingIcon = {
                                Icon(Icons.Filled.Person, contentDescription = null)
                            },
                            singleLine = true,
                            enabled = !anyLoading && !otpSent,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_name_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = countryCode,
                            onValueChange = { raw ->
                                val sanitized = raw.filter { it.isDigit() || it == '+' }.take(5)
                                countryCode = if (sanitized.isEmpty() || sanitized.startsWith("+")) sanitized else "+$sanitized"
                            },
                            label = { Text(stringResource(R.string.auth_country_code_label)) },
                            singleLine = true,
                            enabled = !anyLoading && !otpSent,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .width(92.dp)
                                .testTag("auth_country_code_input")
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { raw ->
                                phoneInput = raw.filter { it.isDigit() || it == ' ' || it == '-' || it == '+' }.take(16)
                            },
                            label = { Text(stringResource(R.string.auth_phone_label)) },
                            placeholder = { Text(stringResource(R.string.auth_phone_hint)) },
                            leadingIcon = {
                                Icon(Icons.Filled.Phone, contentDescription = null)
                            },
                            singleLine = true,
                            enabled = !anyLoading && !otpSent,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auth_phone_input")
                        )
                    }

                    AnimatedVisibility(visible = otpSent) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = statusMessage ?: "$otpSentPrefix ${sentPhoneE164.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SignalTeal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        verificationId = null
                                        otpInput = ""
                                        statusMessage = null
                                        errorMessage = null
                                        resendCooldown = 0
                                    },
                                    enabled = !anyLoading,
                                    modifier = Modifier.testTag("auth_change_number_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.auth_change_number),
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { raw -> otpInput = raw.filter { it.isDigit() }.take(6) },
                                label = { Text(stringResource(R.string.auth_otp_label)) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Pin, contentDescription = null)
                                },
                                singleLine = true,
                                enabled = !anyLoading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_otp_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { sendOtp(isResend = true) },
                                    enabled = !anyLoading && resendCooldown == 0,
                                    modifier = Modifier.testTag("auth_resend_otp_button")
                                ) {
                                    val resendLabel = if (resendCooldown > 0) {
                                        "${stringResource(R.string.auth_resend_otp)} (${resendCooldown}s)"
                                    } else {
                                        stringResource(R.string.auth_resend_otp)
                                    }
                                    Text(
                                        text = resendLabel,
                                        color = if (resendCooldown > 0) Color.White.copy(alpha = 0.48f) else SignalTeal
                                    )
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner")
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { if (otpSent) verifyOtp() else sendOtp(isResend = false) },
                        enabled = !anyLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalTeal,
                            contentColor = HeroNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag(if (otpSent) "auth_verify_otp_button" else "auth_send_otp_button")
                    ) {
                        if (isPhoneLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = HeroNavy,
                                strokeWidth = 2.dp
                            )
                        } else {
                            val labelRes = when {
                                !otpSent -> R.string.auth_send_otp
                                authMode == AuthMode.CREATE_ACCOUNT -> R.string.auth_verify_and_create
                                else -> R.string.auth_verify_and_sign_in
                            }
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.2f)
                        )
                        Text(
                            text = stringResource(R.string.auth_or_divider),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = Color.White.copy(alpha = 0.2f)
                        )
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            statusMessage = null
                            onPendingDisplayName(null)
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isGoogleLoading = false }
                            )
                        },
                        enabled = !anyLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = HeroNavy
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isGoogleLoading) {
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
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            Text(
                text = stringResource(R.string.auth_footer_note),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.62f)
            )
        }
    }
}

@Composable
private fun AuthModeSelector(
    selectedMode: AuthMode,
    enabled: Boolean,
    onSelectMode: (AuthMode) -> Unit
) {
    Surface(
        color = HeroNavy.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AuthModeTab(
                label = stringResource(R.string.auth_tab_sign_in),
                selected = selectedMode == AuthMode.SIGN_IN,
                enabled = enabled,
                tag = "auth_tab_sign_in",
                onClick = { onSelectMode(AuthMode.SIGN_IN) },
                modifier = Modifier.weight(1f)
            )
            AuthModeTab(
                label = stringResource(R.string.auth_tab_create_account),
                selected = selectedMode == AuthMode.CREATE_ACCOUNT,
                enabled = enabled,
                tag = "auth_tab_create_account",
                onClick = { onSelectMode(AuthMode.CREATE_ACCOUNT) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) SignalTeal else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) HeroNavy else Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
        color = Color.White.copy(alpha = 0.06f),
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
