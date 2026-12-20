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

private enum class AuthPageMode {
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

@Composable
private fun WelcomeHeroStage(
    isArabic: Boolean,
    isDarkTheme: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    savedAccount: SavedAuthAccount?,
    errorMessage: String?,
    onToggleLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onGetStarted: () -> Unit,
    onContinueSignedInGoogle: () -> Unit,
    onGoogleSignOut: () -> Unit
) {
    val driftPhase: Float = if (LocalReduceMotionEnabled.current || LocalPowerSavingMode.current) {
        0.5f
    } else {
        val infinite = rememberInfiniteTransition(label = "hero_glow")
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_glow_phase"
        )
        phase
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.heroTop, palette.heroMid, palette.heroBottom)
                )
            )
    ) {
        // High-definition studio-restored Hero Portrait Layer with seamless top/bottom feathering
        val heroRes = LocalContext.current.resources
        val heroBitmap = remember(heroRes) {
            ImageBitmap.imageResource(heroRes, R.drawable.img_auth_hero_hd_1796748959815)
        }
        val heroPainter = remember(heroBitmap) {
            BitmapPainter(heroBitmap, filterQuality = FilterQuality.High)
        }
        Image(
            painter = heroPainter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 96.dp, bottom = 52.dp)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.14f to Color.Black,
                            0.84f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        )

        // Seamless indigo atmospheric gradient blending top headline & bottom CTA
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to palette.heroTop,
                    0.24f to palette.heroTop.copy(alpha = 0.85f),
                    0.40f to palette.heroMid.copy(alpha = 0.14f),
                    0.76f to Color.Transparent,
                    0.90f to palette.heroBottom.copy(alpha = 0.68f),
                    1.0f to palette.heroBottom.copy(alpha = 0.96f)
                )
            )
            // Soft luminous violet spotlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF7B5CFF).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * (0.4f + driftPhase * 0.2f), size.height * 0.18f),
                    radius = size.maxDimension * 0.55f
                ),
                center = Offset(size.width * (0.4f + driftPhase * 0.2f), size.height * 0.18f),
                radius = size.maxDimension * 0.55f
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        val heroAvailableHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = heroAvailableHeight)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Top Utility Bar (Theme toggle + Centered Brand + Language toggle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable(onClick = onToggleTheme)
                        .testTag("auth_theme_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) {
                            if (isArabic) "التبديل إلى الوضع الفاتح" else "Switch to Light Mode"
                        } else {
                            if (isArabic) "التبديل إلى الوضع الداكن" else "Switch to Dark Mode"
                        },
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                AuraBrandWordmark(font = font, iconSize = 26.dp, textSizeSp = 22f)

                Row(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { onToggleLanguage(if (isArabic) "en" else "ar") }
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                        .testTag("auth_lang_toggle"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "EN" else "عربي",
                        color = Color.White,
                        fontFamily = font,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (heroAvailableHeight < 520.dp) 18.dp else 28.dp))

            Text(
                text = if (isArabic) {
                    "أدوات حديثة\nلماليتك الذكية"
                } else {
                    "Modern Tools\nfor Modern Finance"
                },
                color = Color.White,
                fontFamily = font,
                fontSize = if (isArabic) 31.sp else 34.sp,
                lineHeight = if (isArabic) 40.sp else 40.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                letterSpacing = if (isArabic) 0.sp else (-0.6).sp,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 8.dp)
            )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

            if (savedAccount != null) {
                SignedInQuickBannerHero(
                    isArabic = isArabic,
                    font = font,
                    savedAccount = savedAccount,
                    onContinue = onContinueSignedInGoogle,
                    onSignOut = onGoogleSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(bottom = 14.dp)
                )
            }

            AuthInlineBanner(
                message = errorMessage,
                isError = true,
                font = font,
                palette = palette,
                testTag = "auth_welcome_error",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(bottom = 12.dp)
            )

            // Bottom CTA Row: Wide white "Get Started" pill + Circular frosted Arrow button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onGetStarted,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0E101A)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("auth_welcome_login_button")
                ) {
                    Text(
                        text = if (isArabic) "ابدأ الآن" else "Get Started",
                        color = Color(0xFF0E101A),
                        fontFamily = font,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable(onClick = onGetStarted)
                        .testTag("auth_welcome_register_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = if (isArabic) "متابعة" else "Continue",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            }
        }
        }
    }
}

@Composable
private fun SheetAuthStage(
    pageMode: AuthPageMode,
    isArabic: Boolean,
    isDarkTheme: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    isLoading: Boolean,
    reduceMotion: Boolean,
    onBackToWelcome: () -> Unit,
    onToggleLanguage: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onNavigate: (AuthPageMode) -> Unit,
    content: @Composable (AuthPageMode) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val totalHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(palette.heroTop, palette.heroMid)
                    )
                )
        ) {
            // Top Indigo Header Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable(enabled = !isLoading) {
                                if (pageMode == AuthPageMode.LOGIN) {
                                    onBackToWelcome()
                                } else {
                                    onNavigate(AuthPageMode.LOGIN)
                                }
                            }
                            .testTag("auth_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                .clickable(onClick = onToggleTheme)
                                .testTag("auth_theme_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.WbSunny else Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                .clickable { onToggleLanguage(if (isArabic) "en" else "ar") }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("auth_lang_toggle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) "EN" else "عربي",
                                color = Color.White,
                                fontFamily = font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                AuraBrandWordmark(font = font, iconSize = 28.dp, textSizeSp = 24f)
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Large Rounded White Sheet Container filling the rest of the viewport
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = palette.sheetBg,
                shadowElevation = 24.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .imePadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 500.dp)
                            .heightIn(min = (totalHeight - 160.dp).coerceAtLeast(360.dp))
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                    ) {
                        AnimatedContent(
                            targetState = pageMode,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                } else {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    (fadeIn(tween(160, delayMillis = 80, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(180, delayMillis = 80, easing = FastOutSlowInEasing)) { w ->
                                            if (forward) w / 12 else -w / 12
                                        }).togetherWith(
                                        fadeOut(tween(80, easing = FastOutSlowInEasing))
                                    )
                                }
                            },
                            label = "auth_sheet_mode"
                        ) { mode ->
                            content(mode)
                        }
                    }
                }
            }
        }
    }
}
