package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import com.example.ui.components.rememberCachedAvatarBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.R
import com.example.cloud.GoogleAuthUiState
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.i18n.APP_NAME
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.ui.theme.LocalScreenshotProtection
import com.example.viewmodel.SavedAuthAccount

private val VaultixSansFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

private val VaultixArabicFont = FontFamily(
    Font(R.font.cairo, FontWeight.Normal)
)

private val AUTH_EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

internal fun isValidAuthEmail(email: String): Boolean = AUTH_EMAIL_REGEX.matches(email.trim())

internal enum class AuthPageMode {
    WELCOME,
    LOGIN,
    REGISTER,
    GUEST_MODE
}

internal data class AuraAuthPalette(
    val isDark: Boolean,
    val heroTop: Color,
    val heroMid: Color,
    val heroBottom: Color,
    val sheetBg: Color,
    val fieldBg: Color,
    val fieldFocusedBg: Color,
    val fieldBorderFocused: Color,
    val fieldBorderIdle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val violetStart: Color,
    val violetEnd: Color,
    val linkViolet: Color,
    val dividerColor: Color,
    val guestPillBg: Color,
    val guestPillContent: Color,
    val googlePillBg: Color,
    val googlePillBorder: Color,
    val successGreen: Color,
    val errorRed: Color,
    val infoCardBg: Color,
    val infoCardBorder: Color
)

@Composable
private fun rememberAuraAuthPalette(isDarkTheme: Boolean): AuraAuthPalette {
    return remember(isDarkTheme) {
        if (isDarkTheme) {
            AuraAuthPalette(
                isDark = true,
                heroTop = Color(0xFF280EA2),
                heroMid = Color(0xFF190868),
                heroBottom = Color(0xFF0B042B),
                sheetBg = Color(0xFF101322),
                fieldBg = Color(0xFF191D31),
                fieldFocusedBg = Color(0xFF1F243D),
                fieldBorderFocused = Color(0xFF7C5CFF),
                fieldBorderIdle = Color(0xFF2B314E),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFFCBD5E1),
                textMuted = Color(0xFF94A3B8),
                violetStart = Color(0xFF5A2BFF),
                violetEnd = Color(0xFF3310BA),
                linkViolet = Color(0xFF9E82FF),
                dividerColor = Color(0xFF272C45),
                guestPillBg = Color(0xFFF3F4F8),
                guestPillContent = Color(0xFF0B0D14),
                googlePillBg = Color(0xFF171B2E),
                googlePillBorder = Color(0xFF2E3454),
                successGreen = Color(0xFF22C55E),
                errorRed = Color(0xFFFB7185),
                infoCardBg = Color(0xFF171B30),
                infoCardBorder = Color(0xFF363D63)
            )
        } else {
            AuraAuthPalette(
                isDark = false,
                heroTop = Color(0xFF3410BE),
                heroMid = Color(0xFF24098E),
                heroBottom = Color(0xFF12044D),
                sheetBg = Color(0xFFFFFFFF),
                fieldBg = Color(0xFFF3F4F8),
                fieldFocusedBg = Color(0xFFFFFFFF),
                fieldBorderFocused = Color(0xFF471BE0),
                fieldBorderIdle = Color(0xFFE9EBF2),
                textPrimary = Color(0xFF11131D),
                textSecondary = Color(0xFF4B5563),
                textMuted = Color(0xFF6B7280),
                violetStart = Color(0xFF5628FA),
                violetEnd = Color(0xFF2D0DA8),
                linkViolet = Color(0xFF471BE0),
                dividerColor = Color(0xFFE5E7EB),
                guestPillBg = Color(0xFF0B0C10),
                guestPillContent = Color(0xFFFFFFFF),
                googlePillBg = Color(0xFFFFFFFF),
                googlePillBorder = Color(0xFFE2E5EE),
                successGreen = Color(0xFF16A34A),
                errorRed = Color(0xFFDC2626),
                infoCardBg = Color(0xFFF5F3FF),
                infoCardBorder = Color(0xFFE0D7FF)
            )
        }
    }
}

@Composable
fun AuthWelcomeScreen(
    isArabic: Boolean,
    isDarkTheme: Boolean = true,
    googleAuthState: GoogleAuthUiState = GoogleAuthUiState.SignedOut,
    savedAccount: SavedAuthAccount? = null,
    onToggleLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit = {},
    onGoogleSignIn: () -> Unit = {},
    onEmailSignIn: (email: String, password: String) -> Unit = { _, _ -> },
    onEmailSignUp: (firstName: String, lastName: String, username: String, email: String, password: String) -> Unit = { _, _, _, _, _ -> },
    onSendPasswordReset: (email: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "") },
    onClearAuthError: () -> Unit = {},
    onContinueSignedInGoogle: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
    onCreateGuestAccount: (username: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = rememberAuraAuthPalette(isDarkTheme)
    val font = if (isArabic) VaultixArabicFont else VaultixSansFont
    val isLoading = googleAuthState is GoogleAuthUiState.Loading
    val signedInState = googleAuthState as? GoogleAuthUiState.SignedIn
    val resolvedSavedAccount = remember(signedInState, savedAccount) {
        signedInState?.let {
            SavedAuthAccount(
                displayName = it.displayName,
                email = it.email,
                photoUrl = it.photoUrl,
                isCloudLinked = true
            )
        } ?: savedAccount
    }
    val errorState = googleAuthState as? GoogleAuthUiState.Error

    var pageMode by rememberSaveable { mutableStateOf(AuthPageMode.WELCOME) }

    var loginEmail by rememberSaveable { mutableStateOf("") }
    var loginPassword by rememberSaveable { mutableStateOf("") }
    var loginPasswordVisible by rememberSaveable { mutableStateOf(false) }

    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var signUpEmail by rememberSaveable { mutableStateOf("") }
    var signUpPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var signUpPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    var guestUsername by rememberSaveable { mutableStateOf("") }

    var localValidationError by rememberSaveable { mutableStateOf<String?>(null) }
    var showForgotPasswordDialog by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current

    val navigateTo: (AuthPageMode) -> Unit = { target ->
        focusManager.clearFocus()
        localValidationError = null
        onClearAuthError()
        if (target == AuthPageMode.REGISTER && loginEmail.isNotBlank() && signUpEmail.isBlank()) {
            signUpEmail = loginEmail.trim()
        }
        if (target == AuthPageMode.LOGIN && signUpEmail.isNotBlank() && loginEmail.isBlank()) {
            loginEmail = signUpEmail.trim()
        }
        pageMode = target
    }

    BackHandler(enabled = pageMode != AuthPageMode.WELCOME) {
        navigateTo(AuthPageMode.WELCOME)
    }

    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.heroTop, palette.heroMid, palette.heroBottom)
                )
            )
    ) {
        AnimatedContent(
            targetState = pageMode == AuthPageMode.WELCOME,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else if (!targetState) {
                    (fadeIn(tween(340)) + slideInVertically(
                        animationSpec = tween(420, easing = FastOutSlowInEasing),
                        initialOffsetY = { it / 5 }
                    )).togetherWith(fadeOut(tween(220)))
                } else {
                    fadeIn(tween(300)).togetherWith(
                        fadeOut(tween(240)) + slideOutVertically(
                            animationSpec = tween(320, easing = FastOutSlowInEasing),
                            targetOffsetY = { it / 6 }
                        )
                    )
                }
            },
            label = "auth_root_welcome_vs_sheet"
        ) { isWelcome ->
            if (isWelcome) {
                WelcomeHeroStage(
                    isArabic = isArabic,
                    isDarkTheme = isDarkTheme,
                    font = font,
                    palette = palette,
                    savedAccount = resolvedSavedAccount,
                    errorMessage = errorState?.message,
                    onToggleLanguage = onToggleLanguage,
                    onToggleTheme = onToggleTheme,
                    onGetStarted = { navigateTo(AuthPageMode.LOGIN) },
                    onContinueSignedInGoogle = onContinueSignedInGoogle,
                    onGoogleSignOut = onGoogleSignOut
                )
            } else {
                SheetAuthStage(
                    pageMode = pageMode,
                    isArabic = isArabic,
                    isDarkTheme = isDarkTheme,
                    font = font,
                    palette = palette,
                    isLoading = isLoading,
                    reduceMotion = reduceMotion,
                    onBackToWelcome = { navigateTo(AuthPageMode.WELCOME) },
                    onToggleLanguage = onToggleLanguage,
                    onToggleTheme = onToggleTheme,
                    onNavigate = navigateTo
                ) { activeMode ->
                    when (activeMode) {
                        AuthPageMode.LOGIN -> {
                            LoginSheetBody(
                                isArabic = isArabic,
                                font = font,
                                palette = palette,
                                isLoading = isLoading,
                                email = loginEmail,
                                onEmailChange = {
                                    loginEmail = it
                                    localValidationError = null
                                    onClearAuthError()
                                },
                                password = loginPassword,
                                onPasswordChange = {
                                    loginPassword = it
                                    localValidationError = null
                                    onClearAuthError()
                                },
                                passwordVisible = loginPasswordVisible,
                                onTogglePasswordVisible = { loginPasswordVisible = !loginPasswordVisible },
                                errorMessage = localValidationError ?: errorState?.message,
                                onForgotPasswordClick = { showForgotPasswordDialog = true },
                                onSwitchToRegister = { navigateTo(AuthPageMode.REGISTER) },
                                onSignInSubmit = {
                                    focusManager.clearFocus()
                                    val cleanEmail = loginEmail.trim()
                                    when {
                                        cleanEmail.isEmpty() || !isValidAuthEmail(cleanEmail) -> {
                                            localValidationError = if (isArabic) {
                                                "يرجى إدخال بريد إلكتروني صحيح"
                                            } else {
                                                "Please enter a valid email address"
                                            }
                                        }
                                        loginPassword.isEmpty() -> {
                                            localValidationError = if (isArabic) {
                                                "يرجى إدخال كلمة السر"
                                            } else {
                                                "Please enter your password"
                                            }
                                        }
                                        else -> {
                                            localValidationError = null
                                            onEmailSignIn(cleanEmail, loginPassword)
                                        }
                                    }
                                },
                                onGoogleSignIn = {
                                    localValidationError = null
                                    onClearAuthError()
                                    onGoogleSignIn()
                                },
                                onGuestModeClick = { navigateTo(AuthPageMode.GUEST_MODE) }
                            )
                        }

                        AuthPageMode.REGISTER -> {
                            RegisterSheetBody(
                                isArabic = isArabic,
                                font = font,
                                palette = palette,
                                isLoading = isLoading,
                                firstName = firstName,
                                onFirstNameChange = {
                                    firstName = it
                                    localValidationError = null
                                    onClearAuthError()
                                },
                                lastName = lastName,
                                onLastNameChange = {
                                    lastName = it
                                    localValidationError = null
                                    onClearAuthError()
                                },
                                email = signUpEmail,
                                onEmailChange = {
                                    signUpEmail = it
                                    localValidationError = null
                                    onClearAuthError()
                                },
                                password = signUpPassword,
                                onPasswordChange = {
                                    signUpPassword = it
                                    localValidationError = null
                                    onClearAuthError()
                                },
                                confirmPassword = confirmPassword,
                                onConfirmPasswordChange = {
                                    confirmPassword = it
                                    localValidationError = null
                                    onClearAuthError()
                                },
                                passwordVisible = signUpPasswordVisible,
                                onTogglePasswordVisible = { signUpPasswordVisible = !signUpPasswordVisible },
                                confirmPasswordVisible = confirmPasswordVisible,
                                onToggleConfirmPasswordVisible = { confirmPasswordVisible = !confirmPasswordVisible },
                                errorMessage = localValidationError ?: errorState?.message,
                                onSwitchToLogin = { navigateTo(AuthPageMode.LOGIN) },
                                onSubmit = {
                                    focusManager.clearFocus()
                                    val cleanFirst = firstName.trim()
                                    val cleanLast = lastName.trim()
                                    val cleanEmail = signUpEmail.trim()
                                    when {
                                        cleanFirst.isEmpty() -> {
                                            localValidationError = if (isArabic) "يرجى إدخال الاسم الأول" else "Please enter your first name"
                                        }
                                        cleanLast.isEmpty() -> {
                                            localValidationError = if (isArabic) "يرجى إدخال اسم العائلة" else "Please enter your last name"
                                        }
                                        cleanEmail.isEmpty() || !isValidAuthEmail(cleanEmail) -> {
                                            localValidationError = if (isArabic) "يرجى إدخال بريد إلكتروني صحيح" else "Please enter a valid email address"
                                        }
                                        signUpPassword.length < 6 -> {
                                            localValidationError = if (isArabic) "كلمة السر يجب أن تحتوي على 6 أحرف على الأقل" else "Password must be at least 6 characters"
                                        }
                                        confirmPassword != signUpPassword -> {
                                            localValidationError = if (isArabic) "كلمتا السر غير متطابقتين" else "Passwords do not match"
                                        }
                                        else -> {
                                            val derivedUsername = cleanEmail
                                                .substringBefore('@')
                                                .trim()
                                                .ifBlank { "$cleanFirst $cleanLast" }
                                            localValidationError = null
                                            onEmailSignUp(cleanFirst, cleanLast, derivedUsername, cleanEmail, signUpPassword)
                                        }
                                    }
                                }
                            )
                        }

                        AuthPageMode.GUEST_MODE -> {
                            GuestModeSheetBody(
                                isArabic = isArabic,
                                font = font,
                                palette = palette,
                                username = guestUsername,
                                onUsernameChange = {
                                    guestUsername = it
                                    localValidationError = null
                                },
                                validationError = localValidationError,
                                onBackToLogin = { navigateTo(AuthPageMode.LOGIN) },
                                onConfirm = {
                                    focusManager.clearFocus()
                                    val clean = guestUsername.trim()
                                    if (clean.isEmpty()) {
                                        localValidationError = if (isArabic) {
                                            "يرجى إدخال اسم المستخدم للمتابعة"
                                        } else {
                                            "Please enter a username to continue"
                                        }
                                    } else {
                                        onCreateGuestAccount(clean)
                                    }
                                }
                            )
                        }

                        AuthPageMode.WELCOME -> Unit
                    }
                }
            }
        }

        if (showForgotPasswordDialog) {
            ForgotPasswordDialog(
                isArabic = isArabic,
                font = font,
                palette = palette,
                initialEmail = loginEmail.trim(),
                onDismiss = { showForgotPasswordDialog = false },
                onSendReset = onSendPasswordReset
            )
        }
    }
}
