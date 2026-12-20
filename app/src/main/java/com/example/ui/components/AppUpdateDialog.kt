package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.i18n.APP_NAME
import com.example.ui.i18n.APP_VERSION
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.formatPercent
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.solidOver
import com.example.update.AppUpdateUiState
import com.example.update.ReleaseChangelogProvider
import com.example.update.formatBytesToMb

internal val UpdateCrimsonStart = Color(0xFFE11D48)
private val UpdateCrimsonEnd = Color(0xFFDC2626)

@Composable
fun AppUpdateDialog(
    state: AppUpdateUiState,
    canInstallPackages: Boolean,
    onDismiss: () -> Unit,
    onStartDownload: () -> Unit,
    onInstallApk: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onRetryCheck: () -> Unit
) {
    val strings = AppStrings.current
    val colors = LiquidGlassTheme.colors
    val context = LocalContext.current
    val isArabic = strings is ArabicStrings
    val isDark = colors.isDark

    val isDownloading = state is AppUpdateUiState.Downloading
    var appeared by remember { mutableStateOf(false) }
    var showWhatsNew by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val cardScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "update_dialog_scale"
    )

    val reduceOrPowerSaving = com.example.ui.theme.LocalReduceMotionEnabled.current ||
        com.example.ui.theme.LocalPowerSavingMode.current
    val ambientPulse: Float
    val sheenProgress: Float
    if (reduceOrPowerSaving) {
        ambientPulse = 1.0f
        sheenProgress = -0.4f
    } else {
        val ambientTransition = rememberInfiniteTransition(label = "update_ambient")
        val animPulse by ambientTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambient_pulse"
        )
        val animSheen by ambientTransition.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "button_sheen"
        )
        ambientPulse = animPulse
        sheenProgress = animSheen
    }

    val release = when (state) {
        is AppUpdateUiState.Available -> state.release
        is AppUpdateUiState.Downloading -> state.release
        is AppUpdateUiState.ReadyToInstall -> state.release
        is AppUpdateUiState.Error -> state.release
        else -> null
    }

    val latestChangelog = remember(release?.tagName, release?.releaseNotes) {
        ReleaseChangelogProvider.resolveForUpdateDialog(context, release)
    }

    val isScreenshotProtected = LocalScreenshotProtection.current
    VaultixEdgeToEdgeDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        dismissOnBackPress = true,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            val dialogBg = colors.dialogBackground
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    dismissEnabled = !isDownloading,
                    horizontalPadding = 20.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 370.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(cardScale)
                            .testTag("app_update_dialog"),
                        shape = RoundedCornerShape(30.dp),
                        backgroundColor = dialogBg,
                        borderColor = colors.glassBorder
                    ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            // Subtle dynamic cosmic/aurora aura behind the rocket medallion
                            val topCenter = Offset(size.width * 0.5f, size.height * 0.25f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        UpdateCrimsonStart.copy(alpha = (if (isDark) 0.16f else 0.10f) * ambientPulse),
                                        colors.primaryNeon.copy(alpha = (if (isDark) 0.08f else 0.05f)),
                                        Color.Transparent
                                    ),
                                    center = topCenter,
                                    radius = size.width * 0.58f * ambientPulse
                                )
                            )
                        }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Row: Close Button (left), Version Pill (center), and "New / الجديد" Toggle Pill (top right)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("close_update_dialog_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.glassCard)
                                            .border(0.8.dp, colors.glassBorderSubtle, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.cancel,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                if (release != null) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .padding(horizontal = 6.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.primaryNeon.copy(alpha = 0.12f).solidOver(dialogBg))
                                            .border(0.8.dp, colors.primaryNeon.copy(alpha = 0.35f).solidOver(dialogBg), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "v$APP_VERSION → ${release.tagName}",
                                            color = colors.primaryNeon,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }

                                // "الجديد" / "New" button positioned at top-right (in previous/new version pill slot)
                                CompositionLocalProvider(
                                    LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(bounded = false, radius = 28.dp, color = colors.adaptiveAmber),
                                                onClick = { showWhatsNew = !showWhatsNew }
                                            )
                                            .testTag("update_whats_new_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (showWhatsNew) colors.adaptiveAmber.copy(alpha = 0.24f).solidOver(dialogBg)
                                                    else colors.adaptiveCyan.copy(alpha = 0.14f).solidOver(dialogBg)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (showWhatsNew) colors.adaptiveAmber.copy(alpha = 0.70f).solidOver(dialogBg)
                                                    else colors.adaptiveCyan.copy(alpha = 0.45f).solidOver(dialogBg),
                                                    shape = RoundedCornerShape(50)
                                                )
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (showWhatsNew) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.AutoAwesome,
                                                contentDescription = if (isArabic) "الجديد" else "New",
                                                tint = if (showWhatsNew) colors.adaptiveAmber else colors.adaptiveCyan,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = if (isArabic) "الجديد" else "New",
                                                color = if (showWhatsNew) colors.adaptiveAmber else colors.adaptiveCyan,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = showWhatsNew,
                            label = "update_dialog_content_switch"
                        ) { showingWhatsNew ->
                            if (showingWhatsNew) {
                                WhatsNewLatestOnlyPanel(
                                    bundle = latestChangelog,
                                    fallbackVersion = release?.tagName ?: "v$APP_VERSION",
                                    isArabic = isArabic,
                                    sheenProgress = sheenProgress,
                                    onBack = { showWhatsNew = false }
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {

                        // Artistic Dynamic Animated Rocket Emblem (inspired by reference image)
                        UpdateRocketEmblem(
                            isLaunching = isDownloading || state is AppUpdateUiState.ReadyToInstall,
                            isUpToDate = state is AppUpdateUiState.UpToDate,
                            isChecking = state is AppUpdateUiState.Checking,
                            isDark = isDark
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Main Bold Title
                        val mainTitle = when (state) {
                            is AppUpdateUiState.Checking -> strings.checkingForUpdates
                            is AppUpdateUiState.UpToDate -> strings.alreadyUpToDate
                            is AppUpdateUiState.Downloading -> strings.downloadingUpdate
                            is AppUpdateUiState.ReadyToInstall -> if (isArabic) "التحديث جاهز للتثبيت" else "Update Ready to Install"
                            is AppUpdateUiState.Error -> if (state.isRetrying) {
                                if (isArabic) "جارٍ إعادة التحميل تلقائياً" else "Retrying Download Automatically"
                            } else {
                                strings.updateCheckFailed
                            }
                            else -> if (isArabic) "يتوفر تحديث جديد" else "New Update Available"
                        }
                        Text(
                            text = mainTitle,
                            color = colors.textPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 27.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Vibrant Accent Subtitle (e.g. "تحديث جديد • 14.2 MB")
                        val accentSub = when (state) {
                            is AppUpdateUiState.UpToDate -> isolateLtr("v${state.currentVersion}")
                            is AppUpdateUiState.Checking -> if (isArabic) "غيت هاب • $APP_NAME" else "GitHub • $APP_NAME"
                            is AppUpdateUiState.Error -> state.message
                            else -> {
                                val verText = release?.tagName?.let { if (isArabic) isolateLtr(it) else it } ?: ""
                                val sizeText = release?.apkSizeBytes?.takeIf { it > 0L }?.let { bytes ->
                                    val raw = formatBytesToMb(bytes)
                                    if (isArabic) isolateLtr(raw.replace("MB", "م.ب")) else raw
                                }
                                listOfNotNull(
                                    strings.updateBadgeLabel,
                                    verText.takeIf { it.isNotBlank() },
                                    sizeText
                                ).joinToString(" • ")
                            }
                        }
                        Text(
                            text = accentSub,
                            color = when (state) {
                                is AppUpdateUiState.UpToDate -> colors.adaptiveEmerald
                                is AppUpdateUiState.ReadyToInstall -> colors.adaptiveEmerald
                                is AppUpdateUiState.Error -> if (state.isRetrying) colors.adaptiveAmber else colors.adaptiveRose
                                else -> Color(0xFFEF4444)
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Concise Subtitle / Permission Guidance / Release Summary
                        val bodyText = when (state) {
                            is AppUpdateUiState.ReadyToInstall -> {
                                if (!canInstallPackages) strings.updateInstallPermNote
                                else if (isArabic) "تم تحميل التحديث في الخلفية بنجاح. يمكنك تثبيته الآن أو لاحقاً."
                                else "Update downloaded in the background. Install it now or maybe later."
                            }
                            is AppUpdateUiState.UpToDate -> {
                                if (isArabic) "كل المميزات والتحسينات محدثة على جهازك."
                                else "All latest Vaultix features are already installed."
                            }
                            is AppUpdateUiState.Checking -> {
                                if (isArabic) "يتم الاتصال بإصدارات غيت هاب للتحقق من أحدث نسخة..."
                                else "Connecting to GitHub Releases..."
                            }
                            is AppUpdateUiState.Error -> {
                                if (state.isRetrying) {
                                    if (isArabic) "سيستمر التطبيق في محاولة التحميل تلقائياً عند توفر الاتصال."
                                    else "The app will keep retrying the download automatically."
                                } else {
                                    if (isArabic) "تأكد من اتصالك بالإنترنت وحاول مرة أخرى."
                                    else "Check your internet connection and try again."
                                }
                            }
                            else -> {
                                val firstFeatureSummary = latestChangelog.features.firstOrNull()?.let { f ->
                                    val t = if (isArabic) f.titleAr.ifBlank { f.titleEn } else f.titleEn.ifBlank { f.titleAr }
                                    val d = if (isArabic) f.descAr.ifBlank { f.descEn } else f.descEn.ifBlank { f.descAr }
                                    when {
                                        t.isNotBlank() && d.isNotBlank() -> "$t — $d"
                                        t.isNotBlank() -> t
                                        else -> d
                                    }
                                }?.takeIf { release != null && !release.releaseNotes.isNullOrBlank() }
                                val cleanedNotes = release?.releaseNotes
                                    ?.replace(Regex("<!--[\\s\\S]*?-->"), "")
                                    ?.lines()
                                    ?.map { it.trim().removePrefix("-").removePrefix("*").removePrefix("#").trim() }
                                    ?.firstOrNull { it.isNotBlank() && !it.startsWith("###") }
                                firstFeatureSummary ?: cleanedNotes ?: if (isArabic) {
                                    "يتوفر إصدار جديد بتحسينات ومزايا جديدة. يمكنك التحديث الآن أو التخطي والمتابعة لاحقاً."
                                } else {
                                    "A new version with improvements is available. You can update now or skip and continue."
                                }
                            }
                        }
                        Text(
                            text = bodyText,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        // Animated Live Download Progress Section
                        AnimatedVisibility(
                            visible = state is AppUpdateUiState.Downloading,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            if (state is AppUpdateUiState.Downloading) {
                                val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Smooth glowing track bar
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(colors.glassCard)
                                            .border(0.7.dp, colors.glassBorderSubtle, RoundedCornerShape(50))
                                    ) {
                                        val animatedProgress by animateFloatAsState(
                                            targetValue = state.progress,
                                            animationSpec = tween(220),
                                            label = "dl_bar"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.04f))
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(UpdateCrimsonStart, colors.adaptiveAmber, colors.adaptiveCyan)
                                                    )
                                                )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            val downloadedStr = formatBytesToMb(state.bytesDownloaded).let {
                                                if (isArabic) it.replace("MB", "م.ب") else it
                                            }
                                            val totalStr = formatBytesToMb(state.totalBytes).let {
                                                if (isArabic) it.replace("MB", "م.ب") else it
                                            }
                                            Text(
                                                text = if (state.totalBytes > 0L) {
                                                    "$downloadedStr / $totalStr"
                                                } else {
                                                    downloadedStr
                                                },
                                                color = colors.textMuted,
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                        Text(
                                            text = formatPercent(pct, isArabic),
                                            color = colors.adaptiveCyan,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Signature Wide Capsule Action Button (with Glass Shimmer Sweep)
                        when (state) {
                            is AppUpdateUiState.Checking -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(colors.glassCard)
                                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(50)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = colors.primaryNeon,
                                        strokeWidth = 2.4.dp
                                    )
                                }
                            }
                            is AppUpdateUiState.UpToDate -> {
                                CapsuleShimmerButton(
                                    text = strings.backToCards.takeIf { false } ?: (if (isArabic) "حسناً" else "Done"),
                                    gradientColors = listOf(colors.adaptiveEmerald, colors.adaptiveCyan),
                                    sheenProgress = sheenProgress,
                                    onClick = onDismiss,
                                    testTag = "update_done_button"
                                )
                            }
                            is AppUpdateUiState.Downloading -> {
                                val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                                CapsuleShimmerButton(
                                    text = "${strings.downloadingUpdate} ${formatPercent(pct, isArabic)}",
                                    gradientColors = listOf(
                                        UpdateCrimsonStart.copy(alpha = 0.72f).solidOver(dialogBg),
                                        Color(0xFF2563EB).copy(alpha = 0.85f).solidOver(dialogBg)
                                    ),
                                    sheenProgress = sheenProgress,
                                    enabled = false,
                                    onClick = {},
                                    testTag = "update_downloading_button"
                                )
                            }
                            is AppUpdateUiState.ReadyToInstall -> {
                                if (!canInstallPackages) {
                                    CapsuleShimmerButton(
                                        text = strings.grantInstallPermButton,
                                        gradientColors = listOf(colors.adaptiveAmber, UpdateCrimsonStart),
                                        sheenProgress = sheenProgress,
                                        onClick = onRequestInstallPermission,
                                        testTag = "grant_install_perm_button"
                                    )
                                } else {
                                    CapsuleShimmerButton(
                                        text = strings.installUpdateButton,
                                        gradientColors = listOf(colors.adaptiveEmerald, colors.adaptiveCyan),
                                        sheenProgress = sheenProgress,
                                        onClick = onInstallApk,
                                        testTag = "install_update_button"
                                    )
                                }
                            }
                            is AppUpdateUiState.Error -> {
                                CapsuleShimmerButton(
                                    text = if (state.isRetrying) {
                                        if (isArabic) "إعادة المحاولة الآن" else "Retry Now"
                                    } else {
                                        strings.retryUpdateButton
                                    },
                                    gradientColors = if (state.isRetrying) {
                                        listOf(colors.adaptiveAmber, Color(0xFFEA580C))
                                    } else {
                                        listOf(UpdateCrimsonStart, UpdateCrimsonEnd)
                                    },
                                    sheenProgress = sheenProgress,
                                    onClick = {
                                        if (!state.release?.apkDownloadUrl.isNullOrBlank()) {
                                            onStartDownload()
                                        } else {
                                            onRetryCheck()
                                        }
                                    },
                                    testTag = "retry_update_button"
                                )
                            }
                            else -> {
                                CapsuleShimmerButton(
                                    text = strings.updateActionButton,
                                    gradientColors = listOf(colors.adaptiveCyan, colors.adaptiveBlue),
                                    sheenProgress = sheenProgress,
                                    onClick = onStartDownload,
                                    testTag = "start_update_button"
                                )
                            }
                        }

                        if (state is AppUpdateUiState.Available ||
                            state is AppUpdateUiState.Downloading ||
                            state is AppUpdateUiState.ReadyToInstall ||
                            state is AppUpdateUiState.Error
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.glassSurface)
                                    .border(0.9.dp, colors.glassBorderSubtle, RoundedCornerShape(50))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(color = colors.textSecondary),
                                        onClick = onDismiss
                                    )
                                    .testTag("skip_update_later_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.updateMaybeLater,
                                    color = colors.textSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                                } // End Column inside AnimatedContent else branch
                            }
                        } // End AnimatedContent
                    }
                }
                }
            }
        }
        }
    }
}
