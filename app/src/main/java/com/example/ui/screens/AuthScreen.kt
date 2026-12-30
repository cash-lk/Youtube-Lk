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
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppStrings
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.YouTubeLkBrandBadge
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald

private enum class PrivateAuthMode { MAIN, RESET }

@Composable
fun AuthScreen(
    strings: AppStrings,
    busy: Boolean,
    errorMessage: String?,
    resetBanner: Pair<String, String>?,
    hasOwnerAccount: Boolean,
    onToggleLanguage: () -> Unit,
    onClearMessages: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onRegisterOwner: (String, String, String, String) -> Unit,
    onRequestReset: (String) -> Unit,
    onApplyReset: (String, String, String, () -> Unit) -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(PrivateAuthMode.MAIN) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var resetCode by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    val isSetupMode = !hasOwnerAccount && mode != PrivateAuthMode.RESET

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_creator_hero_1798656456494)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YouTubeLkBrandBadge()
                LanguageTogglePill(
                    currentCode = strings.langCode,
                    onToggle = onToggleLanguage,
                )
            }

            // Hero Studio Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_creator_hero_1798656456494,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (isSetupMode) {
                            if (strings.isSinhala) "පෞද්ගලික හිමිකරු ගිණුම සකසන්න" else "Private Owner Vault Setup"
                        } else {
                            if (strings.isSinhala) "හිමිකරු පිවිසුම" else "Private Owner Sign In"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (strings.isSinhala) {
                            "එක් බලයලත් හිමිකරුවෙකුට පමණි • පොදු ලියාපදිංචිය අක්‍රියයි"
                        } else {
                            "Authorized single owner only • Public registration disabled"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }

            // Private Owner Security Pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hasOwnerAccount) StudioEmerald.copy(alpha = 0.12f) else CrimsonRed.copy(alpha = 0.10f),
                border = BorderStroke(
                    1.dp,
                    if (hasOwnerAccount) StudioEmerald.copy(alpha = 0.35f) else CrimsonRed.copy(alpha = 0.35f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (hasOwnerAccount) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (hasOwnerAccount) StudioEmerald else CrimsonRed,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasOwnerAccount) {
                                if (strings.isSinhala) "පෞද්ගලික හිමිකරුට පමණි • පොදු ලියාපදිංචිය අක්‍රියයි" else "Private Owner Only • Public registration disabled"
                            } else {
                                if (strings.isSinhala) "එක් වරක් පමණක් කළ හැකි හිමිකරු සැකසීම" else "One-Time Owner Vault Initialization"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (hasOwnerAccount) {
                                "Brute-force protection active (locks 60s after 5 failed attempts)."
                            } else {
                                "Creates the sole owner account with full Admin + AI Studio access and permanently locks registration."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (mode == PrivateAuthMode.RESET) {
                        Text(
                            text = strings.resetPasswordTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    AnimatedVisibility(visible = isSetupMode) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(if (strings.isSinhala) "හිමිකරුගේ නම" else "Owner Full Name") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_name_input"),
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(if (strings.isSinhala) "හිමිකරුගේ විද්‍යුත් තැපෑල" else "Owner Email") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input"),
                    )

                    if (mode != PrivateAuthMode.RESET) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(strings.password) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password",
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input"),
                        )
                    }

                    AnimatedVisibility(visible = isSetupMode) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(strings.confirmPassword) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_confirm_password_input"),
                        )
                    }

                    if (mode == PrivateAuthMode.RESET) {
                        Button(
                            onClick = { onRequestReset(email) },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auth_request_reset_button"),
                        ) {
                            Text(strings.generateResetCode)
                        }

                        if (resetBanner != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioAmber.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.35f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Recovery code: ${resetBanner.first}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = StudioAmber,
                                    )
                                    Text(
                                        text = resetBanner.second,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = resetCode,
                            onValueChange = { resetCode = it },
                            label = { Text(strings.resetCodeLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_reset_code_input"),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(strings.newPassword) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_new_password_input"),
                        )
                        Button(
                            onClick = {
                                onApplyReset(email, resetCode, password) {
                                    mode = PrivateAuthMode.MAIN
                                    resetCode = ""
                                    password = ""
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auth_apply_reset_button"),
                        ) {
                            Text(strings.applyReset)
                        }
                        TextButton(
                            onClick = {
                                mode = PrivateAuthMode.MAIN
                                onClearMessages()
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text(strings.backToLogin)
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                            )
                        }
                    }

                    if (mode != PrivateAuthMode.RESET) {
                        Button(
                            onClick = {
                                if (isSetupMode) {
                                    onRegisterOwner(fullName, email, password, confirmPassword)
                                } else {
                                    onSignIn(email, password)
                                }
                            },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonRed,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_submit_button"),
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isSetupMode) {
                                        if (strings.isSinhala) "පෞද්ගලික හිමිකරු ගිණුම සාදන්න" else "Create Private Owner Account"
                                    } else {
                                        if (strings.isSinhala) "හිමිකරු වෝල්ට් විවෘත කරන්න" else "Unlock Owner Studio"
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (hasOwnerAccount) {
                            TextButton(
                                onClick = {
                                    mode = PrivateAuthMode.RESET
                                    onClearMessages()
                                },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("auth_forgot_password_button"),
                            ) {
                                Text(strings.forgotPassword)
                            }
                        }
                    }
                }
            }

            // Transparent security status notice
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (strings.isSinhala) "ආරක්ෂාව සහ දත්ත සටහන" else "Private Security & Storage Notice",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Credentials are stored exclusively on-device using salted PBKDF2-HMAC-SHA256 hashing. Zero API keys are packaged inside this APK. ${strings.noDataNotice}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
