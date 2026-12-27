package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.theme.solidOver
import com.example.update.AppUpdateManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PermissionsOnboardingDialog(
    onRequestInstallSourcesSettings: () -> Unit,
    onCompleted: (enableSmsSync: Boolean) -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val strings = AppStrings.current
    val colors = LiquidGlassTheme.colors
    val isArabic = strings is ArabicStrings
    val isDark = colors.isDark

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val contactsGranted = remember(refreshTick) {
        hasPerm(context, Manifest.permission.READ_CONTACTS)
    }
    val smsGranted = remember(refreshTick) {
        hasPerm(context, Manifest.permission.READ_SMS) &&
            hasPerm(context, Manifest.permission.RECEIVE_SMS)
    }
    val notificationsGranted = remember(refreshTick) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPerm(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
    }
    val installSourcesAllowed = remember(refreshTick) {
        AppUpdateManager.canRequestPackageInstalls(context)
    }

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.RECEIVE_SMS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
        onCompleted(hasPerm(context, Manifest.permission.READ_SMS))
    }

    val cardScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "onboarding_card_scale"
    )

    val reduceOrPowerSaving = com.example.ui.theme.LocalReduceMotionEnabled.current ||
        com.example.ui.theme.LocalPowerSavingMode.current
    val ambientPulse: Float
    val sheenProgress: Float
    if (reduceOrPowerSaving) {
        ambientPulse = 1.0f
        sheenProgress = -0.35f
    } else {
        val infinite = rememberInfiniteTransition(label = "onboarding_security_anim")
        val animPulse by infinite.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "onboarding_ambient_pulse"
        )
        val animSheen by infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(2500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "onboarding_btn_sheen"
        )
        ambientPulse = animPulse
        sheenProgress = animSheen
    }

    val isScreenshotProtected = LocalScreenshotProtection.current
    VaultixEdgeToEdgeDialog(
        onDismissRequest = onSkip,
        dismissOnBackPress = true,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff,
        useFallbackScrim = false
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            val dialogBg = if (isDark) Color(0xFF0A111D) else colors.dialogBackground
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onSkip,
                    dismissEnabled = false,
                    horizontalPadding = 18.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 410.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(cardScale)
                            .testTag("permissions_onboarding_dialog"),
                        shape = RoundedCornerShape(30.dp),
                        backgroundColor = dialogBg,
                        borderColor = colors.adaptiveCyan.copy(alpha = 0.55f).solidOver(dialogBg)
                    ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val topCenter = Offset(size.width * 0.5f, size.height * 0.16f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        colors.adaptiveEmerald.copy(alpha = (if (isDark) 0.16f else 0.10f) * ambientPulse),
                                        colors.adaptiveCyan.copy(alpha = (if (isDark) 0.12f else 0.08f) * ambientPulse),
                                        colors.adaptiveIndigo.copy(alpha = if (isDark) 0.07f else 0.04f),
                                        Color.Transparent
                                    ),
                                    center = topCenter,
                                    radius = size.width * 0.62f * ambientPulse
                                )
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top privacy shield tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(dialogBg))
                                .border(0.9.dp, colors.adaptiveEmerald.copy(alpha = 0.45f).solidOver(dialogBg), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = colors.adaptiveEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "تشفير محلي 100٪ • خصوصية مطلقة"
                                    else "100% On-Device • Zero Cloud Tracking",
                                    color = colors.adaptiveEmerald,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Animated High-Craft Security Shield Vault Emblem
                        SecurityVaultHeroEmblem()

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (isArabic) "إعداد الأمان والصلاحيات الذكية"
                            else "Smart Security & Permissions Setup",
                            color = colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 26.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (isArabic) {
                                "لتفعيل مزامنة رسائل بريد الجزائر وجهات الاتصال والتنبيهات الآمنة، يرجى تفعيل الصلاحيات التالية:"
                            } else {
                                "Enable these essential permissions for ALG Poste SMS sync, contact linking, and instant alerts:"
                            },
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Permission Cards
                        PermissionHighlightRow(
                            icon = Icons.Default.Sms,
                            accent = colors.adaptiveIndigo,
                            title = if (isArabic) "رسائل بريدي موب / بريد الجزائر" else "ALG Poste / BaridiMob SMS",
                            desc = if (isArabic) "قراءة رسائل السحب والدخل واقتراح إضافتها لحسابك"
                            else "Analyze ALG Poste alerts and suggest Expenses & Income",
                            isGranted = smsGranted,
                            isArabic = isArabic
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        PermissionHighlightRow(
                            icon = Icons.Default.ContactPhone,
                            accent = colors.adaptiveCyan,
                            title = if (isArabic) "الوصول إلى جهات الاتصال" else "Contacts Access",
                            desc = if (isArabic) "ربط ملفات الحساب البريدي والديون بأسماء وأرقام جهات اتصالك"
                            else "Link CCP profiles and debts directly from phone contacts",
                            isGranted = contactsGranted,
                            isArabic = isArabic
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        PermissionHighlightRow(
                            icon = Icons.Default.NotificationsActive,
                            accent = colors.adaptiveEmerald,
                            title = if (isArabic) "التنبيهات المالية الفورية" else "Instant Financial Alerts",
                            desc = if (isArabic) "تذكير بمواعيد الديون واقتراحات المعاملات الواردة"
                            else "Reminders for due debts and newly detected SMS alerts",
                            isGranted = notificationsGranted,
                            isArabic = isArabic
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Optional direct shortcut to enable Install Unknown Apps for seamless in-app updates
                        PermissionHighlightRow(
                            icon = Icons.Default.SystemUpdate,
                            accent = colors.adaptiveAmber,
                            title = if (isArabic) "تثبيت التحديثات داخل التطبيق" else "In-App Update Installer",
                            desc = if (isArabic) {
                                if (installSourcesAllowed) "مفعّل — التحديثات تثبّت تلقائياً من داخل التطبيق"
                                else "اضغط هنا لتفعيل خيار التثبيت من مصادر غير معروفة للتحديث السلس"
                            } else {
                                if (installSourcesAllowed) "Enabled — ready for seamless in-app APK updates"
                                else "Tap here to allow 'Install unknown apps' in Settings"
                            },
                            isGranted = installSourcesAllowed,
                            isArabic = isArabic,
                            onClick = if (!installSourcesAllowed) onRequestInstallSourcesSettings else null
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        val ctaTextColor = if (isDark) Color(0xFF041C24) else Color.White

                        // Primary Shimmer CTA Button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = RoundedCornerShape(50),
                                    spotColor = colors.adaptiveCyan.copy(alpha = 0.55f),
                                    ambientColor = colors.adaptiveEmerald.copy(alpha = 0.45f)
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(colors.adaptiveEmerald, colors.adaptiveCyan, colors.adaptiveIndigo)
                                    )
                                )
                                .drawBehind {
                                    val sheenW = size.width * 0.34f
                                    val startX = (size.width + sheenW) * sheenProgress - sheenW
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = 0.30f),
                                                Color.Transparent
                                            ),
                                            start = Offset(startX, 0f),
                                            end = Offset(startX + sheenW, size.height)
                                        )
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = Color.White),
                                    onClick = {
                                        val allGranted = smsGranted && contactsGranted && notificationsGranted
                                        if (allGranted) {
                                            onCompleted(true)
                                        } else {
                                            multiPermissionLauncher.launch(permissionsToRequest)
                                        }
                                    }
                                )
                                .testTag("onboarding_grant_permissions_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = ctaTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isArabic) "تفعيل الصلاحيات الآن" else "Enable Permissions Now",
                                    color = ctaTextColor,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onSkip)
                                .testTag("onboarding_skip_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "متابعة الآن وتفعيلها لاحقاً" else "Continue and set up later",
                                color = colors.textMuted,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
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
private fun PermissionHighlightRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    desc: String,
    isGranted: Boolean,
    isArabic: Boolean,
    onClick: (() -> Unit)? = null
) {
    val colors = LiquidGlassTheme.colors
    val cardBg = if (isGranted) {
        colors.adaptiveEmerald.copy(alpha = 0.08f).solidOver(colors.dialogBackground)
    } else {
        colors.glassCard
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(
                width = 1.dp,
                color = if (isGranted) {
                    colors.adaptiveEmerald.copy(alpha = 0.45f).solidOver(cardBg)
                } else {
                    accent.copy(alpha = 0.30f).solidOver(cardBg)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f).solidOver(cardBg)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = desc,
                color = colors.textMuted,
                fontSize = 10.8.sp,
                lineHeight = 14.sp
            )
        }
        if (isGranted) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = if (isArabic) "ممنوح" else "Granted",
                tint = colors.adaptiveEmerald,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * High-craft animated Cyber-Security Vault Shield Emblem:
 * - Expanding sonar radar waves
 * - Rotating orbital cyber-ring with glowing energy arc
 * - Sculpted multi-stop neon shield with live laser scanner sweep & orbiting security particles
 */
@Composable
private fun SecurityVaultHeroEmblem() {
    val colors = LiquidGlassTheme.colors
    val emblemEmerald = colors.adaptiveEmerald
    val emblemCyan = colors.adaptiveCyan
    val emblemIndigo = colors.adaptiveIndigo
    val reduceOrPowerSaving = com.example.ui.theme.LocalReduceMotionEnabled.current ||
        com.example.ui.theme.LocalPowerSavingMode.current
    val sonarExpand: Float
    val orbitDeg: Float
    val scanPhase: Float
    val pulse: Float
    if (reduceOrPowerSaving) {
        sonarExpand = 0f
        orbitDeg = 0f
        scanPhase = 0.5f
        pulse = 0.90f
    } else {
        val infinite = rememberInfiniteTransition(label = "security_vault_hero")
        val animSonar by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sonar_wave"
        )
        val animOrbit by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(6500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_ring"
        )
        val animScan by infinite.animateFloat(
            initialValue = 0.15f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "laser_scan"
        )
        val animPulse by infinite.animateFloat(
            initialValue = 0.80f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emblem_pulse"
        )
        sonarExpand = animSonar
        orbitDeg = animOrbit
        scanPhase = animScan
        pulse = animPulse
    }

    Box(
        modifier = Modifier.size(126.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.34f

            // Expanding sonar security pulses
            drawCircle(
                color = emblemEmerald.copy(alpha = (1f - sonarExpand) * 0.42f),
                radius = r + (size.minDimension * 0.17f * sonarExpand),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
            val secondWave = (sonarExpand + 0.5f) % 1f
            drawCircle(
                color = emblemCyan.copy(alpha = (1f - secondWave) * 0.30f),
                radius = r + (size.minDimension * 0.17f * secondWave),
                center = Offset(cx, cy),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Backlit aurora glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        emblemCyan.copy(alpha = (if (colors.isDark) 0.48f else 0.24f) * pulse),
                        emblemEmerald.copy(alpha = (if (colors.isDark) 0.28f else 0.15f) * pulse),
                        emblemIndigo.copy(alpha = (if (colors.isDark) 0.18f else 0.10f) * pulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.48f
                ),
                radius = r * 1.48f,
                center = Offset(cx, cy)
            )

            // Rotating orbital security arc + orbiting node particles
            rotate(degrees = orbitDeg, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            emblemEmerald,
                            emblemCyan,
                            Color.White,
                            Color.Transparent
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.18f, cy - r * 1.18f),
                    size = Size(r * 2.36f, r * 2.36f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Orbiting particles
            val particleCount = 4
            for (i in 0 until particleCount) {
                val angleRad = ((orbitDeg + i * (360f / particleCount)) * PI / 180.0)
                val px = cx + (r * 1.18f) * cos(angleRad).toFloat()
                val py = cy + (r * 1.18f) * sin(angleRad).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) emblemCyan else emblemEmerald,
                    radius = 2.6.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // Core shield geometry
            val shieldW = r * 1.16f
            val shieldH = r * 1.38f
            val top = cy - shieldH * 0.50f
            val shieldPath = Path().apply {
                moveTo(cx, top)
                lineTo(cx + shieldW * 0.52f, top + shieldH * 0.18f)
                cubicTo(
                    cx + shieldW * 0.52f, top + shieldH * 0.56f,
                    cx + shieldW * 0.34f, top + shieldH * 0.82f,
                    cx, top + shieldH
                )
                cubicTo(
                    cx - shieldW * 0.34f, top + shieldH * 0.82f,
                    cx - shieldW * 0.52f, top + shieldH * 0.56f,
                    cx - shieldW * 0.52f, top + shieldH * 0.18f
                )
                close()
            }

            drawPath(
                path = shieldPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        emblemEmerald,
                        emblemCyan,
                        emblemIndigo
                    ),
                    start = Offset(cx - shieldW * 0.4f, top),
                    end = Offset(cx + shieldW * 0.4f, top + shieldH)
                )
            )

            drawPath(
                path = shieldPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.92f), emblemCyan, emblemEmerald)
                ),
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
            )

            // Center crisp checkmark emblem inside the security shield
            val check = Path().apply {
                moveTo(cx - shieldW * 0.20f, cy + shieldH * 0.02f)
                lineTo(cx - shieldW * 0.04f, cy + shieldH * 0.16f)
                lineTo(cx + shieldW * 0.22f, cy - shieldH * 0.12f)
            }
            drawPath(
                path = check,
                color = Color.Black.copy(alpha = 0.38f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = check,
                color = Color.White,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Live cyber laser scan beam sweeping vertically across the shield
            val laserY = top + shieldH * scanPhase
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.88f),
                        emblemCyan,
                        Color.White.copy(alpha = 0.88f),
                        Color.Transparent
                    ),
                    startX = cx - shieldW * 0.48f,
                    endX = cx + shieldW * 0.48f
                ),
                start = Offset(cx - shieldW * 0.46f, laserY),
                end = Offset(cx + shieldW * 0.46f, laserY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun hasPerm(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
