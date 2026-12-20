package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.material.icons.outlined.Person
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.i18n.APP_NAME
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection

@Composable
internal fun ForgotPasswordDialog(
    isArabic: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    initialEmail: String,
    onDismiss: () -> Unit,
    onSendReset: (email: String, onResult: (Boolean, String) -> Unit) -> Unit
) {
    var resetEmail by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    var isSending by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }
    val isScreenshotProtected = LocalScreenshotProtection.current

    VaultixEdgeToEdgeDialog(
        onDismissRequest = { if (!isSending) onDismiss() },
        dismissOnBackPress = !isSending,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val modalColors = LiquidGlassTheme.colors
            SafeCenteredDialogBackdrop(
                onDismiss = onDismiss,
                dismissEnabled = !isSending,
                horizontalPadding = 16.dp,
                verticalPadding = 16.dp,
                maxWidth = 440.dp
            ) { _ ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.sheetBg,
                    border = BorderStroke(1.dp, modalColors.glassBorderSubtle),
                    shadowElevation = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(22.dp)
                    ) {
                        Text(
                            text = if (isArabic) "استرجاع كلمة السر" else "Reset Password",
                            color = palette.textPrimary,
                            fontFamily = font,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isArabic) {
                                "أدخل بريدك الإلكتروني وسنرسل لك رابطاً لإعادة تعيين كلمة السر."
                            } else {
                                "Enter your email address and we'll send you a password reset link."
                            },
                            color = palette.textMuted,
                            fontFamily = font,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        AuraInputPillField(
                            value = resetEmail,
                            onValueChange = {
                                resetEmail = it
                                feedbackMessage = null
                            },
                            placeholder = if (isArabic) "بريدك الإلكتروني" else "Email address",
                            font = font,
                            palette = palette,
                            leadingIcon = Icons.Outlined.Email,
                            showValidCheck = isValidAuthEmail(resetEmail),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        AuthInlineBanner(
                            message = feedbackMessage,
                            isError = !isSuccess,
                            font = font,
                            palette = palette,
                            testTag = "auth_forgot_password_feedback"
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onDismiss,
                                enabled = !isSending,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "إغلاق" else "Close",
                                    color = palette.textMuted,
                                    fontFamily = font,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            VioletGradientPillButton(
                                text = if (isArabic) "إرسال الرابط" else "Send Link",
                                font = font,
                                palette = palette,
                                isLoading = isSending,
                                onClick = {
                                    val clean = resetEmail.trim()
                                    if (clean.isEmpty() || !isValidAuthEmail(clean)) {
                                        isSuccess = false
                                        feedbackMessage = if (isArabic) {
                                            "يرجى إدخال بريد إلكتروني صحيح"
                                        } else {
                                            "Please enter a valid email address"
                                        }
                                    } else {
                                        isSending = true
                                        feedbackMessage = null
                                        onSendReset(clean) { ok, msg ->
                                            isSending = false
                                            isSuccess = ok
                                            feedbackMessage = msg
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .widthIn(min = 132.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AuraBrandWordmark(
    font: FontFamily,
    iconSize: Dp = 26.dp,
    textSizeSp: Float = 22f,
    textColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AuraGeometricMark(modifier = Modifier.size(iconSize))
        Text(
            text = APP_NAME,
            color = textColor,
            fontFamily = font,
            fontSize = textSizeSp.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp
        )
    }
}

@Composable
internal fun AuraGeometricMark(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left sharp white blade (matching geometric ribbon/chevron mark from the reference)
        val leftBlade = Path().apply {
            moveTo(w * 0.44f, h * 0.12f)
            lineTo(w * 0.62f, h * 0.12f)
            lineTo(w * 0.28f, h * 0.88f)
            lineTo(w * 0.10f, h * 0.88f)
            close()
        }
        drawPath(path = leftBlade, color = Color.White)

        // Right layered translucent-violet facet
        val rightFacet = Path().apply {
            moveTo(w * 0.60f, h * 0.24f)
            lineTo(w * 0.90f, h * 0.88f)
            lineTo(w * 0.42f, h * 0.88f)
            close()
        }
        drawPath(
            path = rightFacet,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFA78BFA),
                    Color(0xFF6D4AFF)
                ),
                start = Offset(w * 0.55f, h * 0.24f),
                end = Offset(w * 0.88f, h * 0.88f)
            )
        )
    }
}

@Composable
internal fun VioletGradientPillButton(
    text: String,
    font: FontFamily,
    palette: AuraAuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.7f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = CircleShape,
                ambientColor = palette.violetStart.copy(alpha = 0.35f),
                spotColor = palette.violetEnd.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(palette.violetStart, palette.violetEnd)
                )
            )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = text,
                color = Color.White,
                fontFamily = font,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
internal fun GuestModeDarkPillButton(
    isArabic: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.guestPillBg,
            contentColor = palette.guestPillContent
        ),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Outlined.Person,
            contentDescription = null,
            tint = palette.guestPillContent,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isArabic) "المتابعة كضيف (الوضع المحلي)" else "Continue in Guest Mode",
            color = palette.guestPillContent,
            fontFamily = font,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ContinueWithGooglePillButton(
    isArabic: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isLoading,
        shape = CircleShape,
        border = BorderStroke(1.dp, palette.googlePillBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.googlePillBg,
            contentColor = palette.textPrimary
        ),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = modifier
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = palette.linkViolet,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            GoogleColorLogo(modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isArabic) "المتابعة عبر Google" else "Continue with Google",
            color = palette.textPrimary,
            fontFamily = font,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GoogleColorLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth * 0.5f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -148f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 148f,
            sweepAngle = 66f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 38f,
            sweepAngle = 112f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -12f,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.6f, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
internal fun AuraInputPillField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    font: FontFamily,
    palette: AuraAuthPalette,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showValidCheck: Boolean = false,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePasswordVisibility: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) palette.fieldBorderFocused else palette.fieldBorderIdle,
        animationSpec = tween(180),
        label = "aura_field_border"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isFocused) palette.fieldFocusedBg else palette.fieldBg,
        animationSpec = tween(180),
        label = "aura_field_bg"
    )

    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(containerColor)
            .border(if (isFocused) 1.5.dp else 1.dp, borderColor, shape)
            .padding(
                start = if (leadingIcon != null) 16.dp else 18.dp,
                end = if (isPassword && onTogglePasswordVisibility != null) 4.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (isFocused) palette.linkViolet else palette.textMuted,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 15.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = palette.textMuted,
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = palette.textPrimary,
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(palette.linkViolet),
                visualTransformation = if (isPassword && !passwordVisible) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }

        AnimatedVisibility(
            visible = showValidCheck && !isPassword,
            enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.7f, animationSpec = spring(0.75f, 500f)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.7f)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = palette.successGreen,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(20.dp)
            )
        }

        if (isPassword && onTogglePasswordVisibility != null) {
            IconButton(
                onClick = onTogglePasswordVisibility,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    tint = palette.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
internal fun AuthInlineBanner(
    message: String?,
    isError: Boolean,
    font: FontFamily,
    palette: AuraAuthPalette,
    testTag: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(150)),
        modifier = modifier
    ) {
        if (!message.isNullOrBlank()) {
            val tone = if (isError) palette.errorRed else palette.successGreen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tone.copy(alpha = 0.12f))
                    .border(1.dp, tone.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    color = tone,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 17.sp
                )
            }
        }
    }
}
