package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.rememberCachedAvatarBitmap
import com.example.ui.i18n.APP_NAME
import com.example.viewmodel.SavedAuthAccount

@Composable
internal fun LoginSheetBody(
    isArabic: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    isLoading: Boolean,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    errorMessage: String?,
    onForgotPasswordClick: () -> Unit,
    onSwitchToRegister: () -> Unit,
    onSignInSubmit: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGuestModeClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val isEmailValid = remember(email) { isValidAuthEmail(email) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (isArabic) "مرحباً بعودتك" else "Welcome back",
            color = palette.textPrimary,
            fontFamily = font,
            fontSize = 27.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = if (isArabic) 0.sp else (-0.4).sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isArabic) {
                "سجّل دخولك لمتابعة إدارة أموالك من حيث توقفت."
            } else {
                "Sign in to pick up where your money left off."
            },
            color = palette.textMuted,
            fontFamily = font,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        AuraInputPillField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = if (isArabic) "البريد الإلكتروني" else "Email address",
            font = font,
            palette = palette,
            leadingIcon = Icons.Outlined.Email,
            showValidCheck = isEmailValid,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_login_email")
        )

        Spacer(modifier = Modifier.height(14.dp))

        AuraInputPillField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = if (isArabic) "كلمة السر" else "Password",
            font = font,
            palette = palette,
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            passwordVisible = passwordVisible,
            onTogglePasswordVisibility = onTogglePasswordVisible,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSignInSubmit() }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_login_password")
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (isArabic) "نسيت كلمة السر؟" else "Forgot password?",
                color = palette.linkViolet,
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onForgotPasswordClick)
                    .padding(horizontal = 6.dp, vertical = 10.dp)
                    .testTag("auth_forgot_password_button")
            )
        }

        AuthInlineBanner(
            message = errorMessage,
            isError = true,
            font = font,
            palette = palette,
            testTag = "auth_login_error"
        )

        Spacer(modifier = Modifier.height(14.dp))

        VioletGradientPillButton(
            text = if (isArabic) "تسجيل الدخول" else "Sign in",
            font = font,
            palette = palette,
            isLoading = isLoading,
            onClick = onSignInSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("auth_login_submit_button")
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Subtle "or" separator matching the exact centered divider rhythm
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.8.dp,
                color = palette.dividerColor
            )
            Text(
                text = if (isArabic) "أو" else "or",
                color = palette.textMuted,
                fontFamily = font,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                thickness = 0.8.dp,
                color = palette.dividerColor
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // High-contrast dark pill replacing Apple button -> Guest Mode
        GuestModeDarkPillButton(
            isArabic = isArabic,
            font = font,
            palette = palette,
            onClick = onGuestModeClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("auth_login_guest_button")
        )

        Spacer(modifier = Modifier.height(12.dp))

        ContinueWithGooglePillButton(
            isArabic = isArabic,
            font = font,
            palette = palette,
            isLoading = isLoading,
            onClick = onGoogleSignIn,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("auth_login_google_button")
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Footer: "New to Vaultix? Create an account"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isArabic) "جديد في $APP_NAME؟ " else "New to $APP_NAME? ",
                color = palette.textMuted,
                fontFamily = font,
                fontSize = 13.5.sp
            )
            Text(
                text = if (isArabic) "إنشاء حساب" else "Create an account",
                color = palette.linkViolet,
                fontFamily = font,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSwitchToRegister)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("auth_switch_to_register")
            )
        }
    }
}

@Composable
internal fun RegisterSheetBody(
    isArabic: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    isLoading: Boolean,
    firstName: String,
    onFirstNameChange: (String) -> Unit,
    lastName: String,
    onLastNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    confirmPasswordVisible: Boolean,
    onToggleConfirmPasswordVisible: () -> Unit,
    errorMessage: String?,
    onSwitchToLogin: () -> Unit,
    onSubmit: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val isEmailValid = remember(email) { isValidAuthEmail(email) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (isArabic) "إنشاء حساب جديد" else "Create your account",
            color = palette.textPrimary,
            fontFamily = font,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isArabic) {
                "ابدأ بمزامنة بطاقاتك ومعاملاتك المالية بأمان عبر السحابة."
            } else {
                "Set up your secure cloud vault for cards and expenses."
            },
            color = palette.textMuted,
            fontFamily = font,
            fontSize = 13.5.sp,
            lineHeight = 19.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AuraInputPillField(
                value = firstName,
                onValueChange = onFirstNameChange,
                placeholder = if (isArabic) "الاسم الأول" else "First name",
                font = font,
                palette = palette,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_signup_first_name")
            )
            AuraInputPillField(
                value = lastName,
                onValueChange = onLastNameChange,
                placeholder = if (isArabic) "اسم العائلة" else "Last name",
                font = font,
                palette = palette,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_signup_last_name")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AuraInputPillField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = if (isArabic) "البريد الإلكتروني" else "Email address",
            font = font,
            palette = palette,
            leadingIcon = Icons.Outlined.Email,
            showValidCheck = isEmailValid,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_signup_email")
        )

        Spacer(modifier = Modifier.height(12.dp))

        AuraInputPillField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = if (isArabic) "كلمة السر" else "Password",
            font = font,
            palette = palette,
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            passwordVisible = passwordVisible,
            onTogglePasswordVisibility = onTogglePasswordVisible,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_signup_password")
        )

        Spacer(modifier = Modifier.height(12.dp))

        AuraInputPillField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = if (isArabic) "تأكيد كلمة السر" else "Confirm password",
            font = font,
            palette = palette,
            leadingIcon = Icons.Outlined.Lock,
            isPassword = true,
            passwordVisible = confirmPasswordVisible,
            onTogglePasswordVisibility = onToggleConfirmPasswordVisible,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_signup_confirm_password")
        )

        AuthInlineBanner(
            message = errorMessage,
            isError = true,
            font = font,
            palette = palette,
            testTag = "auth_signup_error"
        )

        Spacer(modifier = Modifier.height(22.dp))

        VioletGradientPillButton(
            text = if (isArabic) "إنشاء حساب" else "Create account",
            font = font,
            palette = palette,
            isLoading = isLoading,
            onClick = onSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("auth_signup_submit_button")
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isArabic) "لديك حساب بالفعل؟ " else "Already have an account? ",
                color = palette.textMuted,
                fontFamily = font,
                fontSize = 13.5.sp
            )
            Text(
                text = if (isArabic) "تسجيل الدخول" else "Sign in",
                color = palette.linkViolet,
                fontFamily = font,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSwitchToLogin)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("auth_switch_to_login")
            )
        }
    }
}

@Composable
internal fun GuestModeSheetBody(
    isArabic: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    username: String,
    onUsernameChange: (String) -> Unit,
    validationError: String?,
    onBackToLogin: () -> Unit,
    onConfirm: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.infoCardBg)
                .border(1.dp, palette.infoCardBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = palette.linkViolet,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isArabic) "وضع الضيف (محلي)" else "Guest Mode",
            color = palette.textPrimary,
            fontFamily = font,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isArabic) {
                "أدخل اسماً لملفك الشخصي للبدء فوراً دون الحاجة لحساب سحابي."
            } else {
                "Enter a profile name to jump right in locally on this device."
            },
            color = palette.textMuted,
            fontFamily = font,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )

        Spacer(modifier = Modifier.height(22.dp))

        AuraInputPillField(
            value = username,
            onValueChange = onUsernameChange,
            placeholder = if (isArabic) "اسم المستخدم" else "Your name or alias",
            font = font,
            palette = palette,
            leadingIcon = Icons.Outlined.Person,
            showValidCheck = username.trim().length >= 2,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onConfirm() }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_guest_username")
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.infoCardBg)
                .border(1.dp, palette.infoCardBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Text(
                text = if (isArabic) {
                    "يتم حفظ بياناتك وبطاقاتك محلياً على هذا الجهاز، ويمكنك ربط حساب Google أو بريد إلكتروني لاحقاً من الإعدادات."
                } else {
                    "Your vault and cards are saved locally on this device. You can link Google or an email account anytime from Settings."
                },
                color = palette.textSecondary,
                fontFamily = font,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        }

        AuthInlineBanner(
            message = validationError,
            isError = true,
            font = font,
            palette = palette,
            testTag = "auth_guest_error"
        )

        Spacer(modifier = Modifier.height(24.dp))

        VioletGradientPillButton(
            text = if (isArabic) "المتابعة كضيف" else "Continue as Guest",
            font = font,
            palette = palette,
            onClick = onConfirm,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("auth_guest_confirm_button")
        )

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .heightIn(min = 48.dp)
                .testTag("auth_guest_back_button")
        ) {
            Text(
                text = if (isArabic) "العودة لتسجيل الدخول" else "Back to Sign in",
                color = palette.linkViolet,
                fontFamily = font,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun SignedInQuickBannerHero(
    isArabic: Boolean,
    font: FontFamily,
    savedAccount: SavedAuthAccount,
    onContinue: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val avatarBitmap = rememberCachedAvatarBitmap(savedAccount.photoUrl)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF0E0829).copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFF5628FA)),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = savedAccount.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = savedAccount.displayName.take(1).uppercase(),
                    color = Color.White,
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = savedAccount.displayName,
                color = Color.White,
                fontFamily = font,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (savedAccount.email.isNotBlank()) {
                Text(
                    text = savedAccount.email,
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = font,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Button(
            onClick = onContinue,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF22C55E),
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            modifier = Modifier
                .height(38.dp)
                .testTag("auth_continue_google_button")
        ) {
            Text(
                text = if (isArabic) "دخول" else "Resume",
                fontFamily = font,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(
            onClick = onSignOut,
            modifier = Modifier
                .size(40.dp)
                .testTag("auth_google_signout_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = if (isArabic) "تبديل الحساب" else "Switch account",
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
