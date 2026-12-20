package com.example.ui.screens

import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.BiometricAuthManager
import com.example.ui.components.hubDisplayFont
import com.example.ui.i18n.APP_NAME
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled

@Composable
fun LockScreen(
    onBiometricUnlock: () -> Unit = {},
    onFallbackDisableLock: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val layoutInfo = LocalAdaptiveLayoutInfo.current
    val haptic = LocalHapticFeedback.current
    val font = hubDisplayFont(isArabic)

    val activity = remember(context) {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is FragmentActivity) return@remember ctx
            ctx = ctx.baseContext
        }
        null
    }

    val canUseBiometrics = activity != null && BiometricAuthManager.isBiometricAvailable(activity)
    val canUseAnyDeviceAuth = activity != null && BiometricAuthManager.canAuthenticateWithDeviceFallback(activity)

    var isVerifying by remember { mutableStateOf(false) }
    var hasFailedAttempt by remember { mutableStateOf(false) }
    var promptMessage by remember(isArabic, canUseBiometrics, canUseAnyDeviceAuth) {
        mutableStateOf(
            when {
                canUseBiometrics -> if (isArabic) "اضغط لفتح الخزنة" else "Tap to unlock"
                canUseAnyDeviceAuth -> if (isArabic) "افتح بقفل الجهاز" else "Unlock with device passcode"
                else -> if (isArabic) "قفل الجهاز غير مفعّل" else "Device screen lock is off"
            }
        )
    }

    fun launchBiometricPrompt() {
        if (activity == null) return
        if (!canUseAnyDeviceAuth) {
            isVerifying = false
            hasFailedAttempt = false
            onFallbackDisableLock()
            return
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        isVerifying = true
        hasFailedAttempt = false
        promptMessage = if (isArabic) "جاري التحقق..." else "Verify to continue"
        BiometricAuthManager.authenticate(
            activity = activity,
            title = strings.biometricPromptTitle,
            subtitle = strings.biometricPromptSubtitle,
            negativeButtonText = strings.cancel,
            allowDeviceCredential = true,
            onSuccess = {
                isVerifying = false
                hasFailedAttempt = false
                onBiometricUnlock()
            },
            onUserCanceled = {
                isVerifying = false
                hasFailedAttempt = false
                promptMessage = when {
                    canUseBiometrics -> if (isArabic) "اضغط لفتح الخزنة" else "Tap to unlock"
                    canUseAnyDeviceAuth -> if (isArabic) "افتح بقفل الجهاز" else "Unlock with device passcode"
                    else -> if (isArabic) "قفل الجهاز غير مفعّل" else "Device screen lock is off"
                }
            },
            onError = { err ->
                isVerifying = false
                hasFailedAttempt = true
                promptMessage = err.trim().ifBlank {
                    if (isArabic) "تعذّر التحقق الآن — أعد المحاولة" else "Verification unavailable — try again"
                }
            },
            onFailed = {
                isVerifying = false
                hasFailedAttempt = true
                promptMessage = if (isArabic) "لم يتم التعرّف — أعد المحاولة" else "Not recognized — try again"
            }
        )
    }

    LaunchedEffect(canUseAnyDeviceAuth) {
        if (canUseAnyDeviceAuth) {
            launchBiometricPrompt()
        }
    }

    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current
    val pulseScale = if (reduceMotion) {
        1f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "lock_breath")
        val animatedScale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = if (isVerifying) 1.07f else 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isVerifying) 1100 else 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lock_breath_scale"
        )
        animatedScale
    }

    val ringAccent = if (hasFailedAttempt) Color(0xFFFBBF24) else Color(0xFF9F88FF)
    val outerRingSize = if (layoutInfo.isCompactPhone) 136.dp else 152.dp
    val innerRingSize = if (layoutInfo.isCompactPhone) 94.dp else 106.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF070615),
                    0.42f to Color(0xFF140C47),
                    0.78f to Color(0xFF0B0724),
                    1.0f to Color(0xFF05040D)
                )
            )
    ) {
        // Soft radial atmospheric spotlight behind sensor emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.46f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringAccent.copy(alpha = 0.20f),
                        Color(0xFF4721DB).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.68f
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.68f
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Minimalist Top Brand Wordmark (zero clutter, single focal signature)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                AuraGeometricMark(modifier = Modifier.size(22.dp))
                Text(
                    text = APP_NAME,
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = font,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
            }

            // 2. Centered Minimal Interactive Biometric Medallion + Single Short Cue
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(outerRingSize)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    ringAccent.copy(alpha = 0.16f),
                                    ringAccent.copy(alpha = 0.04f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    ringAccent.copy(alpha = 0.22f)
                                )
                            ),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 72.dp, color = Color.White),
                            role = Role.Button,
                            onClick = { launchBiometricPrompt() }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .size(innerRingSize)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.18f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = if (isArabic) "مستشعر البصمة" else "Fingerprint Sensor",
                            tint = if (hasFailedAttempt) Color(0xFFFDE68A) else Color.White,
                            modifier = Modifier.size(if (layoutInfo.isCompactPhone) 46.dp else 52.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                AnimatedContent(
                    targetState = promptMessage,
                    transitionSpec = { fadeIn(tween(120, delayMillis = 60)) togetherWith fadeOut(tween(60)) },
                    label = "lock_prompt_msg"
                ) { msg ->
                    Text(
                        text = msg,
                        color = if (hasFailedAttempt) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.72f),
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 3. Single Minimal Pill Action at Bottom (clean breathing space, no noisy metadata)
            Surface(
                onClick = {
                    if (canUseAnyDeviceAuth) launchBiometricPrompt() else onFallbackDisableLock()
                },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .padding(bottom = 18.dp)
                    .fillMaxWidth()
                    .widthIn(max = 260.dp)
                    .height(52.dp)
                    .minimumInteractiveComponentSize()
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.22f),
                        shape = CircleShape
                    )
                    .testTag("biometric_unlock_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (canUseAnyDeviceAuth) {
                            if (isArabic) "فتح القفل" else "Unlock"
                        } else if (isArabic) {
                            "متابعة وتعطيل القفل"
                        } else {
                            "Disable Lock"
                        },
                        color = Color.White,
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
        }
    }
}
