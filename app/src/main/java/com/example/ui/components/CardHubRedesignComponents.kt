package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ExpenseCategories
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAppearanceVisualConfig
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.viewmodel.SyncState
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val LuxuryCardRevealEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

private fun smoothstepFraction(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private val HubSansFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

private val HubArabicFont = FontFamily(
    Font(R.font.cairo, FontWeight.Normal)
)

@Composable
fun hubDisplayFont(isArabic: Boolean): FontFamily = if (isArabic) HubArabicFont else HubSansFont

internal data class CardHubSurfacePalette(
    val isDark: Boolean,
    val heroTop: Color,
    val heroMid: Color,
    val heroBottom: Color,
    val sheetBg: Color,
    val sheetCardBg: Color,
    val actionPillBg: Color,
    val actionPillContent: Color,
    val iconTileBg: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val linkViolet: Color,
    val viewAllLink: Color,
    val editActionBg: Color,
    val deleteActionBg: Color,
    val dividerColor: Color
)

@Composable
internal fun rememberCardHubPalette(isDark: Boolean): CardHubSurfacePalette {
    return remember(isDark) {
        if (isDark) {
            CardHubSurfacePalette(
                isDark = true,
                heroTop = Color(0xFF060512),
                heroMid = Color(0xFF150A54),
                heroBottom = Color(0xFF4721DB),
                sheetBg = Color(0xFF0E111E),
                sheetCardBg = Color(0xFF0E111E),
                actionPillBg = Color(0xFF1B2036),
                actionPillContent = Color(0xFFF1F5F9),
                iconTileBg = Color(0xFF1C2138),
                textPrimary = Color(0xFFF8FAFC),
                textSecondary = Color(0xFFCBD5E1),
                textMuted = Color(0xFF94A3B8),
                linkViolet = Color(0xFFA78BFA),
                viewAllLink = Color(0xFF94A3B8),
                editActionBg = Color(0xFF5B3DF5),
                deleteActionBg = Color(0xFFEF4444),
                dividerColor = Color(0xFF232842)
            )
        } else {
            CardHubSurfacePalette(
                isDark = false,
                heroTop = Color(0xFF070615),
                heroMid = Color(0xFF1A0D6A),
                heroBottom = Color(0xFF562CF6),
                sheetBg = Color(0xFFFFFFFF),
                sheetCardBg = Color(0xFFFFFFFF),
                actionPillBg = Color(0xFFF3F4F8),
                actionPillContent = Color(0xFF11131D),
                iconTileBg = Color(0xFFF3F4F8),
                textPrimary = Color(0xFF11131D),
                textSecondary = Color(0xFF4B5563),
                textMuted = Color(0xFF6B7280),
                linkViolet = Color(0xFF4E22E8),
                viewAllLink = Color(0xFF6B7280),
                editActionBg = Color(0xFF5628FA),
                deleteActionBg = Color(0xFFEF4444),
                dividerColor = Color(0xFFF1F2F6)
            )
        }
    }
}

@Composable
fun WalletTopBarGlassButton(
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = com.example.ui.theme.LiquidGlassTheme.colors.isDark,
    contentTag: String = "top_bar_assets_saving_button"
) {
    val colors = com.example.ui.theme.LiquidGlassTheme.colors
    val fillColor = if (darkSurface) {
        Color.White.copy(alpha = 0.08f)
    } else {
        colors.textPrimary.copy(alpha = 0.06f)
    }
    val borderColor = if (darkSurface) {
        Color.White.copy(alpha = 0.14f)
    } else {
        colors.textPrimary.copy(alpha = 0.14f)
    }
    val iconTint = if (darkSurface) {
        Color.White.copy(alpha = 0.92f)
    } else {
        colors.textPrimary.copy(alpha = 0.88f)
    }
    val rippleColor = if (darkSurface) Color.White else colors.primaryNeon
    val desc = if (isArabic) "الأصول والادخار" else "Assets & Saving"

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 24.dp, color = rippleColor),
                onClick = onClick
            )
            .testTag(contentTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(fillColor)
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = desc,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun CardHubHeroTopBar(
    avatarUrl: String?,
    displayName: String,
    isArabic: Boolean,
    pendingAlertsCount: Int,
    hasUpdateAvailable: Boolean,
    onAvatarClick: () -> Unit,
    onOpenInsightsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onUpdateClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val avatarBitmap = rememberCachedAvatarBitmap(avatarUrl)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: User Avatar (opens Drawer / Settings & Account)
        Box(
            modifier = Modifier
                .size(44.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 24.dp, color = Color.White),
                    onClick = onAvatarClick
                )
                .testTag("top_bar_logo_menu_button"),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = if (isArabic) "القائمة والحساب" else "Account and menu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"
                Text(
                    text = initial,
                    color = Color.White,
                    fontFamily = font,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Right: Dark translucent utility buttons (Assets & Saving Wallet, optional Update, Bell)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasUpdateAvailable) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.45f), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 22.dp, color = Color.White),
                            onClick = onUpdateClick
                        )
                        .testTag("cards_hub_update_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = if (isArabic) "تحديث التطبيق متاح" else "App update available",
                        tint = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.size(19.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                            .border(1.dp, Color(0xFF0A081E), CircleShape)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp, color = Color.White),
                        onClick = onOpenInsightsClick
                    )
                    .testTag("cards_hub_assets_saving_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = if (isArabic) "الأصول والادخار" else "Assets & Saving",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp, color = Color.White),
                        onClick = onNotificationsClick
                    )
                    .testTag("cards_hub_notifications_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = if (isArabic) "مزامنة الرسائل والتنبيهات" else "SMS Sync & notifications",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp)
                )
                if (pendingAlertsCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 9.dp, end = 9.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                            .border(1.dp, Color(0xFF0A081E), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
internal fun AnimatedHeroBalanceDisplay(
    balance: Double,
    currencyCode: String,
    monthlyDeltaPercent: Double?,
    isArabic: Boolean,
    collapseFraction: Float,
    onToggleStealth: () -> Unit,
    modifier: Modifier = Modifier,
    balanceLabel: String? = null,
    secondaryStatusText: String? = null,
    onSecondaryStatusClick: (() -> Unit)? = null,
    revealFraction: Float = 0f
) {
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current
    val revealSpotlight = revealFraction.coerceIn(0f, 1f)

    val animatedBalance by animateFloatAsState(
        targetValue = balance.toFloat(),
        animationSpec = if (reduceMotion) tween(0) else tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "hub_hero_balance_countup"
    )

    val displayAmount = animatedBalance.toDouble()
    val integerPart = displayAmount.toLong()
    val decimalPart = ((abs(displayAmount) - abs(integerPart).toDouble()) * 100.0).roundToInt().coerceIn(0, 99)

    val formattedInt = remember(integerPart) {
        val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
        DecimalFormat("#,##0", symbols).format(integerPart)
    }
    val decimalString = remember(decimalPart) {
        String.format(Locale.US, ".%02d", decimalPart)
    }

    val displayCurrency = currencyCode.ifBlank { "DZD" }
    val heroCollapseAlpha = (1f - collapseFraction * 2.25f).coerceIn(0f, 1f)
    val heroTranslationPx = with(LocalDensity.current) { -14.dp.toPx() } * collapseFraction
    val expandedAlpha = (1f - collapseFraction * 1.65f).coerceIn(0f, 1f)
    val baseBalanceSp = when {
        formattedInt.length <= 7 -> 52f
        formattedInt.length <= 9 -> 45f
        else -> 39f
    }
    val targetFontSp = (baseBalanceSp - collapseFraction * 20f).coerceAtLeast(24f)
    val textMeasurer = rememberTextMeasurer()
    val resolvedLabel = balanceLabel?.takeIf { it.isNotBlank() } ?: if (isArabic) "الرصيد" else "Balance"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = heroCollapseAlpha * (1f - 0.16f * revealSpotlight)
                translationY = heroTranslationPx
                if (!reduceMotion) {
                    val s = 1f - 0.04f * revealSpotlight
                    scaleX = s
                    scaleY = s
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .heightIn(min = 24.dp)
                .clip(CircleShape)
                .clickable(enabled = heroCollapseAlpha > 0.2f, onClick = onToggleStealth)
                .padding(horizontal = 10.dp, vertical = 2.dp)
                .testTag("cards_hub_balance_stealth")
        ) {
            AnimatedContent(
                targetState = resolvedLabel,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "hub_hero_balance_label"
            ) { labelText ->
                Text(
                    text = labelText,
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = font,
                    fontSize = (14f - collapseFraction * 1.5f).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isStealth) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (isArabic) "إخفاء أو إظهار الرصيد" else "Toggle balance visibility",
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(13.dp)
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((72f - collapseFraction * 32f).dp)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

                if (isStealth) {
                    val stealthText = "•••••• $displayCurrency"
                    val measuredStealth = textMeasurer.measure(
                        text = stealthText,
                        style = TextStyle(
                            fontFamily = font,
                            fontSize = targetFontSp.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    val stealthWidth = measuredStealth.size.width.toFloat()
                    val fittedStealthSp = if (stealthWidth > maxWidthPx * 0.96f) {
                        (targetFontSp * (maxWidthPx * 0.96f / stealthWidth)).coerceIn(20f, targetFontSp)
                    } else {
                        targetFontSp
                    }
                    Text(
                        text = stealthText,
                        color = Color.White,
                        fontFamily = font,
                        fontSize = fittedStealthSp.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    fun buildBalanceAnnotated(baseSp: Float) = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.1).sp
                            )
                        ) {
                            append(formattedInt)
                        }
                        withStyle(
                            SpanStyle(
                                color = Color.White.copy(alpha = 0.62f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (baseSp * 0.70f).sp
                            )
                        ) {
                            append(decimalString)
                        }
                        withStyle(
                            SpanStyle(
                                color = Color.White.copy(alpha = 0.84f),
                                fontWeight = FontWeight.Bold,
                                fontSize = (baseSp * 0.42f).coerceAtLeast(14f).sp,
                                letterSpacing = 0.4.sp
                            )
                        ) {
                            append(" ")
                            append(displayCurrency)
                        }
                    }

                    val probeAnnotated = buildBalanceAnnotated(targetFontSp)
                    val measuredWidth = textMeasurer.measure(
                        text = probeAnnotated,
                        style = TextStyle(
                            fontFamily = font,
                            fontSize = targetFontSp.sp,
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.width.toFloat()

                    val fittedFontSp = if (measuredWidth > maxWidthPx * 0.96f) {
                        (targetFontSp * (maxWidthPx * 0.96f / measuredWidth)).coerceIn(22f, targetFontSp)
                    } else {
                        targetFontSp
                    }

                    Text(
                        text = if (fittedFontSp == targetFontSp) probeAnnotated else buildBalanceAnnotated(fittedFontSp),
                        fontFamily = font,
                        fontSize = fittedFontSp.sp,
                        style = TextStyle(
                            fontFeatureSettings = "tnum",
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (expandedAlpha > 0.04f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((40f * expandedAlpha).dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (monthlyDeltaPercent != null) {
                    val isPositive = monthlyDeltaPercent >= 0.0
                    val formattedPct = String.format(Locale.US, "%.2f%%", abs(monthlyDeltaPercent))
                    Row(
                        modifier = Modifier
                            .graphicsLayer { alpha = expandedAlpha }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.11f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isPositive) {
                                Icons.AutoMirrored.Filled.TrendingUp
                            } else {
                                Icons.AutoMirrored.Filled.TrendingDown
                            },
                            contentDescription = null,
                            tint = if (isPositive) Color.White.copy(alpha = 0.88f) else Color(0xFFFCA5A5),
                            modifier = Modifier.size(13.5.dp)
                        )
                        Text(
                            text = if (isArabic) {
                                "$formattedPct هذا الشهر"
                            } else {
                                "$formattedPct this month"
                            },
                            color = Color.White.copy(alpha = 0.94f),
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                } else if (!secondaryStatusText.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .graphicsLayer { alpha = expandedAlpha }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.11f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .then(
                                if (onSecondaryStatusClick != null) {
                                    Modifier.clickable(
                                        enabled = heroCollapseAlpha > 0.2f,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true, color = Color.White),
                                        onClick = onSecondaryStatusClick
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                            .testTag("cards_hub_balance_status_pill"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.86f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = secondaryStatusText,
                            color = Color.White.copy(alpha = 0.94f),
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

internal data class StackedCardDisplayModel(
    val last4Display: String,
    val expiryDisplay: String,
    val brandLabel: String,
    val testTag: String,
    val isAddSlot: Boolean = false
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StackedAuraHeroCardDeck(
    pagerState: PagerState,
    pageCount: Int,
    isArabic: Boolean,
    revealFraction: Float = 0f,
    cardModelForPage: (Int) -> StackedCardDisplayModel,
    officialCardAccentForPage: (Int) -> Color = { Color(0xFF60A5FA) },
    officialContentForPage: @Composable (Int) -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragSettle: (velocityY: Float) -> Unit = {},
    onFoldRequest: () -> Unit = {},
    onCardClick: (Int) -> Unit,
    onCardLongPress: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current

    val clampedP = revealFraction.coerceIn(0f, 1f)
    val overshootRaw = (revealFraction - 1f).coerceAtLeast(0f)
    val overshootDp = (overshootRaw * 12f).dp
    val easedP = LuxuryCardRevealEasing.transform(clampedP)
    val currentCardHeight = lerp(106.dp, 222.dp, easedP) + overshootDp
    val pagerTopPadding = lerp(26.dp, 4.dp, easedP)

    // Multi-stage choreographed reveal curves (calm, velvety cross-dissolve)
    val backPeekProgress = smoothstepFraction(0f, 0.56f, clampedP)
    val backPeekAlpha = (1f - backPeekProgress).coerceIn(0f, 1f)
    val auraSurfaceAlpha = (1f - smoothstepFraction(0.16f, 0.76f, clampedP)).coerceIn(0f, 1f)
    val auraContentAlpha = (1f - smoothstepFraction(0f, 0.46f, clampedP)).coerceIn(0f, 1f)
    val officialLayerAlpha = smoothstepFraction(0.10f, 0.62f, clampedP)
    val outerAuraBorderAlpha = (1f - smoothstepFraction(0.36f, 0.88f, clampedP)).coerceIn(0f, 1f)
    val liftWave = if (reduceMotion) 0f else sin(easedP * PI).toFloat().coerceIn(0f, 1f)
    val sheenPulse = if (reduceMotion) 0f else sin(clampedP * PI).toFloat().coerceIn(0f, 1f)
    val hintAlpha = smoothstepFraction(0.54f, 0.94f, clampedP)

    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragSettle by rememberUpdatedState(onDragSettle)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .wrapContentHeight()
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var claimed = false
                    val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                        change.consume()
                        claimed = true
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        latestOnDragDelta(over)
                    }
                    if (drag != null && claimed) {
                        var pointerId = drag.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull { it.pressed }
                            if (change == null || !change.pressed) {
                                break
                            }
                            pointerId = change.id
                            val dy = change.position.y - change.previousPosition.y
                            if (dy != 0f) {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                latestOnDragDelta(dy)
                            }
                        }
                        val vy = velocityTracker.calculateVelocity().y
                        latestOnDragSettle(vy)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (backPeekAlpha > 0.01f) {
                // Back Card Layer 2 (topmost translucent frosted peek tucks smoothly behind focal card)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 46.dp)
                        .height(40.dp)
                        .graphicsLayer {
                            alpha = backPeekAlpha
                            if (!reduceMotion) {
                                val sX = 1f - 0.11f * backPeekProgress
                                val sY = 1f - 0.06f * backPeekProgress
                                scaleX = sX
                                scaleY = sY
                                translationY = 24f * backPeekProgress
                            }
                        }
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF8368FF).copy(alpha = 0.25f),
                                    Color(0xFF6B4BF5).copy(alpha = 0.14f)
                                )
                            )
                        )
                        .border(
                            width = 0.8.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                        )
                )

                // Middle Card Layer 1 (mid translucent frosted peek recedes into depth)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp, start = 32.dp, end = 32.dp)
                        .height(42.dp)
                        .graphicsLayer {
                            alpha = backPeekAlpha
                            if (!reduceMotion) {
                                val sX = 1f - 0.08f * backPeekProgress
                                val sY = 1f - 0.04f * backPeekProgress
                                scaleX = sX
                                scaleY = sY
                                translationY = 16f * backPeekProgress
                            }
                        }
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF8C72FF).copy(alpha = 0.42f),
                                    Color(0xFF7253F7).copy(alpha = 0.28f)
                                )
                            )
                        )
                        .border(
                            width = 0.8.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                )
            }

            // Front Focal Card Pager (smoothly morphs into full official card on downward pull)
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 18.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = pagerTopPadding)
            ) { page ->
                val model = cardModelForPage(page)
                val officialAccent = officialCardAccentForPage(page)
                val cardShape = RoundedCornerShape(22.dp)
                val blendedGlow = lerp(Color(0xFF471FE6), officialAccent, easedP)
                val blendedBorderTop = lerp(
                    Color.White.copy(alpha = 0.46f),
                    officialAccent.copy(alpha = 0.78f),
                    easedP
                ).let { it.copy(alpha = it.alpha * outerAuraBorderAlpha) }
                val blendedBorderBottom = lerp(
                    Color.White.copy(alpha = 0.16f),
                    officialAccent.copy(alpha = 0.34f),
                    easedP
                ).let { it.copy(alpha = it.alpha * outerAuraBorderAlpha) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(currentCardHeight)
                        .graphicsLayer {
                            cameraDistance = 20f * density.density
                            if (!reduceMotion) {
                                rotationX = -4.2f * liftWave
                                val focusScale = 1f + 0.016f * liftWave + overshootRaw * 0.010f
                                scaleX = focusScale
                                scaleY = focusScale
                            }
                        }
                        .shadow(
                            elevation = lerp(16.dp, 28.dp, easedP),
                            shape = cardShape,
                            ambientColor = blendedGlow.copy(alpha = 0.42f + 0.14f * easedP),
                            spotColor = blendedGlow.copy(alpha = 0.48f + 0.16f * easedP)
                        )
                        .clip(cardShape)
                        .then(
                            if (outerAuraBorderAlpha > 0.02f) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(blendedBorderTop, blendedBorderBottom)
                                    ),
                                    shape = cardShape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .testTag(model.testTag)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White),
                            onClick = { onCardClick(page) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCardLongPress(page)
                            }
                        )
                ) {
                    if (auraSurfaceAlpha < 0.99f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(0xFF0A0D1A).copy(alpha = (1f - auraSurfaceAlpha).coerceIn(0f, 1f)))
                        )
                    }

                    // Base Aura Violet frosted backdrop that dissolves seamlessly into the official card material
                    if (auraSurfaceAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = auraSurfaceAlpha }
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF6B4CF6).copy(alpha = 0.96f),
                                            Color(0xFF8368FC).copy(alpha = 0.94f),
                                            Color(0xFF9F88FF).copy(alpha = 0.92f)
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(900f, 260f)
                                    )
                                )
                        )
                    }

                    // Layer 1: Full Official Card Face measured at 222.dp and revealed continuously
                    if (officialLayerAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .requiredHeight(222.dp)
                                .align(Alignment.TopCenter)
                                .graphicsLayer {
                                    alpha = officialLayerAlpha
                                    if (!reduceMotion) {
                                        val s = 0.955f + 0.045f * easedP
                                        scaleX = s
                                        scaleY = s
                                        translationY = -(1f - easedP) * 16f
                                    }
                                }
                        ) {
                            officialContentForPage(page)
                        }
                    }

                    // Layer 2: Compact Aura Card Strip (fades & glides cleanly out before official text overlaps)
                    if (auraContentAlpha > 0.01f) {
                        val compactDismiss = smoothstepFraction(0f, 0.46f, clampedP)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                                .align(Alignment.TopCenter)
                                .graphicsLayer {
                                    alpha = auraContentAlpha
                                    if (!reduceMotion) {
                                        val s = 1f - 0.035f * compactDismiss
                                        scaleX = s
                                        scaleY = s
                                        translationY = -16f * compactDismiss
                                    }
                                }
                                .padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (model.isAddSlot) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = if (isArabic) "إضافة بطاقة" else "Add card",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isArabic) "إضافة بطاقة ثالثة" else "Add Third Card",
                                            color = Color.White,
                                            fontFamily = font,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (isArabic) "+ إعداد" else "+ Setup",
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontFamily = font,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = if (isStealth) "•••• ••••" else "••••  ${model.last4Display}",
                                                color = Color.White.copy(alpha = 0.92f),
                                                fontFamily = font,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 0.6.sp,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = if (isStealth) "•• / ••" else model.expiryDisplay,
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontFamily = font,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }

                                        Text(
                                            text = model.brandLabel,
                                            color = Color.White,
                                            fontFamily = HubSansFont,
                                            fontSize = if (model.brandLabel.length <= 5) 21.sp else 16.sp,
                                            fontWeight = FontWeight.Black,
                                            fontStyle = FontStyle.Italic,
                                            letterSpacing = 0.4.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Subtle bottom pull-down indicator handle that widens slightly on engagement
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                                    .width(lerp(34.dp, 46.dp, smoothstepFraction(0f, 0.25f, clampedP)))
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.36f))
                            )
                        }
                    }

                    // Layer 3: Dual-Pass Luxury Metallic Specular Sheen & Top Hinge Rim Highlight
                    if (sheenPulse > 0.01f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    alpha = sheenPulse * 0.28f
                                    translationX = (clampedP - 0.5f) * 380f
                                }
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.50f),
                                            officialAccent.copy(alpha = 0.22f),
                                            Color.Transparent
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(440f, 440f)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.4.dp)
                                .align(Alignment.TopCenter)
                                .graphicsLayer { alpha = sheenPulse * 0.55f }
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.85f),
                                            officialAccent.copy(alpha = 0.65f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Tactile Fold Handle Pill shown smoothly below expanded official card
        if (hintAlpha > 0.02f) {
            Spacer(modifier = Modifier.height((8f * hintAlpha).dp))
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = hintAlpha
                        if (!reduceMotion) {
                            val s = 0.90f + 0.10f * hintAlpha
                            scaleX = s
                            scaleY = s
                            translationY = (1f - hintAlpha) * 10f
                        }
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                    .clickable(onClick = onFoldRequest)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("cards_hub_fold_card_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = if (isArabic) "طي البطاقة" else "Fold card",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isArabic) "اسحب للأعلى للطي • اضغط مطولاً للتعديل" else "Swipe up to fold • Hold card to edit",
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = font,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun CompactPeekingCardStrip(
    cardLabel: String,
    maskedDigits: String,
    gradientColors: List<Color>,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val last4 = remember(maskedDigits) {
        val digitsOnly = maskedDigits.filter { it.isDigit() }
        if (digitsOnly.length >= 4) digitsOnly.takeLast(4) else "••••"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(Color(0xFF0A0D1A))
            .background(
                Brush.horizontalGradient(
                    colors = if (gradientColors.size >= 2) gradientColors else listOf(Color(0xFF4B21EA), Color(0xFF7B4DFF))
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.24f),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = if (isStealth) "•••• ••••" else "•••• $last4",
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = cardLabel,
                color = Color.White,
                fontFamily = font,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CardHubQuickActionsRow(
    isArabic: Boolean,
    palette: CardHubSurfacePalette,
    onDepositClick: () -> Unit,
    onSwitchCardsClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Deposit Pill
        Surface(
            onClick = onDepositClick,
            shape = CircleShape,
            color = palette.actionPillBg,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cards_hub_deposit_btn")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.NorthEast,
                    contentDescription = null,
                    tint = palette.actionPillContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "إيداع" else "Deposit",
                    color = palette.actionPillContent,
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        // Center Swap / Manage Circle Button
        Surface(
            onClick = onSwitchCardsClick,
            shape = CircleShape,
            color = palette.actionPillBg,
            modifier = Modifier
                .size(48.dp)
                .testTag("cards_hub_transfer_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = if (isArabic) "تبديل البطاقات والمزامنة" else "Switch cards & sync",
                    tint = palette.actionPillContent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Withdraw Pill
        Surface(
            onClick = onWithdrawClick,
            shape = CircleShape,
            color = palette.actionPillBg,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cards_hub_withdraw_btn")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SouthWest,
                    contentDescription = null,
                    tint = palette.actionPillContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "سحب" else "Withdraw",
                    color = palette.actionPillContent,
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun SwipeableHubTransactionRow(
    transaction: TransactionEntity,
    currencyCode: String,
    isArabic: Boolean,
    palette: CardHubSurfacePalette,
    isOpened: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val revealWidthDp = 148.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }
    val swipeSign = if (isRtl) 1f else -1f
    val maxOffsetPx = swipeSign * revealWidthPx

    val offsetX = remember(transaction.id) { Animatable(0f) }

    LaunchedEffect(isOpened, isRtl) {
        val target = if (isOpened) maxOffsetPx else 0f
        if (abs(offsetX.value - target) > 1f) {
            offsetX.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
            )
        }
    }

    val openProgress = (abs(offsetX.value) / revealWidthPx).coerceIn(0f, 1f)
    val isIncome = transaction.type == TransactionType.INCOME
    val amountColor = if (isIncome) Color(0xFF16A34A) else palette.textPrimary
    val prefix = if (isIncome) "+" else "-"
    val categoryIcon = ExpenseCategories.getIcon(transaction.category)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Background Action Tray (Edit + Delete revealed on swipe, matching 00:20-00:23)
        if (openProgress > 0.02f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = 3.dp)
                    .graphicsLayer { alpha = (openProgress * 1.4f).coerceIn(0f, 1f) },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.editActionBg)
                        .clickable {
                            onRevealChange(false)
                            onEdit()
                        }
                        .testTag("cards_hub_tx_edit_${transaction.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isArabic) "تعديل المعاملة" else "Edit transaction",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isArabic) "تعديل" else "Edit",
                            color = Color.White,
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.deleteActionBg)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRevealChange(false)
                            onDelete()
                        }
                        .testTag("cards_hub_tx_delete_${transaction.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = if (isArabic) "حذف المعاملة" else "Delete transaction",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = if (isArabic) "حذف" else "Delete",
                            color = Color.White,
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Foreground Transaction Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(16.dp))
                .background(palette.sheetCardBg)
                .pointerInput(transaction.id, isRtl) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val openThreshold = revealWidthPx * 0.42f
                                val shouldOpen = abs(offsetX.value) >= openThreshold
                                if (shouldOpen != isOpened) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onRevealChange(shouldOpen)
                                offsetX.animateTo(
                                    targetValue = if (shouldOpen) maxOffsetPx else 0f,
                                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                val target = if (isOpened) maxOffsetPx else 0f
                                offsetX.animateTo(target, spring(dampingRatio = 0.85f, stiffness = 420f))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                val next = offsetX.value + dragAmount
                                val clamped = if (isRtl) {
                                    next.coerceIn(0f, revealWidthPx)
                                } else {
                                    next.coerceIn(-revealWidthPx, 0f)
                                }
                                offsetX.snapTo(clamped)
                            }
                        }
                    )
                }
                .clickable {
                    if (isOpened) {
                        onRevealChange(false)
                    } else {
                        onEdit()
                    }
                }
                .padding(horizontal = 4.dp, vertical = 10.dp)
                .testTag("cards_hub_tx_row_${transaction.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.iconTileBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = if (isIncome) Color(0xFF16A34A) else palette.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title.ifBlank { strings.categoryName(transaction.category) },
                    color = palette.textPrimary,
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = isolateLtr(formatHubRelativeTimestamp(transaction.dateMillis, isArabic)),
                    color = palette.textMuted,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = if (isStealth) "••••••" else "$prefix${formatDzd(transaction.amount, currencyCode)}",
                    color = amountColor,
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun EmptyHubTransactionsCard(
    isArabic: Boolean,
    palette: CardHubSurfacePalette,
    onAddDeposit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.actionPillBg.copy(alpha = 0.65f))
            .border(1.dp, palette.dividerColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.linkViolet.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                contentDescription = null,
                tint = palette.linkViolet,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (isArabic) "لا توجد معاملات بعد" else "No transactions yet",
            color = palette.textPrimary,
            fontFamily = font,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isArabic) {
                "ابدأ بتسجيل أول إيداع أو سحب لتظهر هنا مع السحب للتعديل والحذف."
            } else {
                "Record your first deposit or withdrawal to track it here."
            },
            color = palette.textMuted,
            fontFamily = font,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onAddDeposit,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.editActionBg,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            modifier = Modifier.height(44.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isArabic) "إضافة معاملة" else "Add Transaction",
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatHubRelativeTimestamp(dateMillis: Long, isArabic: Boolean): String {
    if (dateMillis <= 0L) return if (isArabic) "الآن" else "Just now"
    val nowCal = Calendar.getInstance()
    val txCal = Calendar.getInstance().apply { timeInMillis = dateMillis }
    val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(Date(dateMillis))

    val sameYear = nowCal.get(Calendar.YEAR) == txCal.get(Calendar.YEAR)
    val nowDay = nowCal.get(Calendar.DAY_OF_YEAR)
    val txDay = txCal.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && nowDay == txDay -> {
            if (isArabic) "اليوم، $timeStr" else "Today, $timeStr"
        }
        sameYear && nowDay - txDay == 1 -> {
            if (isArabic) "أمس، $timeStr" else "Yesterday, $timeStr"
        }
        else -> {
            val dateFmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)
            dateFmt.format(Date(dateMillis))
        }
    }
}

@Composable
internal fun rememberHomeSkeletonBrush(
    onDarkHero: Boolean,
    palette: CardHubSurfacePalette
): Brush {
    val colors = LiquidGlassTheme.colors
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics
    val reduceOrPowerSaving = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current

    val progress = if (reduceOrPowerSaving) {
        0.48f
    } else {
        val infinite = rememberInfiniteTransition(label = "home_skeleton_shimmer")
        val anim by infinite.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1280, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "home_skeleton_sweep"
        )
        anim
    }

    val baseColor: Color
    val highlightColor: Color
    when {
        onDarkHero -> {
            baseColor = if (colors.isNeumorphic) {
                Color(0xFF281974).copy(alpha = 0.62f)
            } else {
                Color.White.copy(alpha = if (optics.enabled) 0.14f else 0.12f)
            }
            highlightColor = Color.White.copy(alpha = if (optics.enabled) 0.32f else 0.24f)
        }
        colors.isNeumorphic -> {
            baseColor = if (palette.isDark) Color(0xFF1A2036) else Color(0xFFE6EAF3)
            highlightColor = if (palette.isDark) Color(0xFF262E4D) else Color(0xFFF6F8FC)
        }
        else -> {
            baseColor = if (palette.isDark) Color(0xFF191E33) else Color(0xFFEEF1F7)
            highlightColor = if (palette.isDark) {
                colors.adaptiveCyan.copy(alpha = 0.22f)
            } else {
                Color(0xFFFFFFFF).copy(alpha = 0.92f)
            }
        }
    }

    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset((progress - 0.38f) * 760f, 0f),
        end = Offset((progress + 0.38f) * 760f, 360f)
    )
}

@Composable
internal fun HomeHeroBalanceSkeleton(
    isArabic: Boolean,
    collapseFraction: Float,
    syncState: SyncState,
    isOnline: Boolean,
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current
    val heroCollapseAlpha = (1f - collapseFraction * 2.25f).coerceIn(0f, 1f)
    val heroTranslationPx = with(LocalDensity.current) { -14.dp.toPx() } * collapseFraction
    val expandedAlpha = (1f - collapseFraction * 1.65f).coerceIn(0f, 1f)
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = true, palette = palette)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = heroCollapseAlpha
                    translationY = heroTranslationPx
                    if (!reduceMotion && collapseFraction > 0.01f) {
                        val s = (1f - collapseFraction * 0.04f).coerceAtLeast(0.95f)
                        scaleX = s
                        scaleY = s
                    }
                }
                .testTag("cards_hub_balance_skeleton"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(16.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
                    .border(0.7.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width(214.dp)
                    .height((52f - collapseFraction * 20f).coerceAtLeast(28f).dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(shimmerBrush)
                    .border(0.8.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(118.dp)
                            .height(18.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    )
                }
            }

            if (expandedAlpha > 0.04f) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .height((34f * expandedAlpha).dp)
                        .graphicsLayer { alpha = expandedAlpha },
                    contentAlignment = Alignment.Center
                ) {
                    if (!isOnline || syncState == SyncState.NO_SYNC_OFFLINE) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                                .border(0.8.dp, Color(0xFFFBBF24).copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(13.5.dp)
                            )
                            Text(
                                text = if (isArabic) "غير متصل • في انتظار المزامنة" else "Offline • Waiting for sync",
                                color = Color(0xFFFEF3C7),
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(26.dp)
                                .clip(CircleShape)
                                .background(shimmerBrush)
                                .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StackedEdahabiaCardSkeleton(
    revealFraction: Float = 0f,
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = true, palette = palette)
    val clampedP = revealFraction.coerceIn(0f, 1f)
    val easedP = LuxuryCardRevealEasing.transform(clampedP)
    val currentCardHeight = lerp(106.dp, 222.dp, easedP)
    val pagerTopPadding = lerp(26.dp, 4.dp, easedP)
    val backPeekAlpha = (1f - smoothstepFraction(0f, 0.56f, clampedP)).coerceIn(0f, 1f)

    val cardBaseGradient = if (colors.isNeumorphic) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF23175E), Color(0xFF39239A))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1E135B).copy(alpha = if (optics.enabled) 0.88f else 0.94f),
                Color(0xFF4721DB).copy(alpha = if (optics.enabled) 0.82f else 0.90f)
            )
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .wrapContentHeight()
                .testTag("cards_hub_card_skeleton"),
            contentAlignment = Alignment.TopCenter
        ) {
            if (backPeekAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 46.dp)
                        .height(40.dp)
                        .graphicsLayer { alpha = backPeekAlpha }
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .background(Color(0xFF8368FF).copy(alpha = 0.24f))
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.20f),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp, start = 32.dp, end = 32.dp)
                        .height(42.dp)
                        .graphicsLayer { alpha = backPeekAlpha }
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(Color(0xFF8C72FF).copy(alpha = 0.36f))
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.26f),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = pagerTopPadding, start = 18.dp, end = 18.dp)
                    .height(currentCardHeight)
                    .shadow(
                        elevation = if (colors.isNeumorphic) 12.dp else 18.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = Color(0xFF0A0628).copy(alpha = 0.40f),
                        spotColor = Color(0xFF3F1FD6).copy(alpha = 0.36f)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBaseGradient)
                    .background(shimmerBrush)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                        )
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(142.dp)
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f))
                        )
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeQuickActionsSkeletonRow(
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = false, palette = palette)
    val pillBorder = when {
        colors.isNeumorphic -> palette.dividerColor.copy(alpha = 0.9f)
        optics.enabled -> Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.72f)
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cards_hub_actions_skeleton"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(palette.actionPillBg)
                .background(shimmerBrush)
                .border(0.9.dp, pillBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.18f))
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.actionPillBg)
                .background(shimmerBrush)
                .border(0.9.dp, pillBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.18f))
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(palette.actionPillBg)
                .background(shimmerBrush)
                .border(0.9.dp, pillBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.18f))
            )
        }
    }
}

@Composable
internal fun HomeRecentTransactionsHeaderSkeleton(
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = false, palette = palette)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(154.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(shimmerBrush)
        )
        Box(
            modifier = Modifier
                .width(62.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(shimmerBrush)
        )
    }
}

@Composable
internal fun HomeRecentTransactionRowSkeleton(
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = false, palette = palette)
    val rowBg = if (colors.isNeumorphic) {
        palette.actionPillBg.copy(alpha = 0.42f)
    } else {
        palette.sheetCardBg
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.iconTileBg)
                .background(shimmerBrush)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.36f)
                    .height(11.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(15.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
            )
        }
    }
}

@Composable
internal fun HomeOfflineSyncBanner(
    isArabic: Boolean,
    isOnline: Boolean,
    syncState: SyncState,
    isSyncing: Boolean,
    palette: CardHubSurfacePalette,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val font = hubDisplayFont(isArabic)
    val isOffline = !isOnline
    val titleText = when {
        isSyncing -> if (isArabic) "جاري مزامنة البيانات السحابية..." else "Syncing cloud vault..."
        isOffline -> if (isArabic) "غير متصل بالإنترنت" else "You're offline"
        else -> if (isArabic) "المزامنة معلّقة" else "Unsynced session"
    }
    val subtitleText = when {
        isSyncing -> if (isArabic) "يتم التحقق من آخر رصيد ومعاملات" else "Fetching latest balance & activity"
        syncState == SyncState.NO_SYNC_OFFLINE -> if (isArabic) "تحقق من الاتصال ثم أعد المحاولة" else "Reconnect to load vault data"
        isOffline -> if (isArabic) "التغييرات محفوظة حتى يعود الاتصال" else "Changes saved until reconnected"
        else -> if (isArabic) "آخر تحديث محلي فقط" else "Waiting for connection"
    }
    val accent = if (isSyncing) palette.linkViolet else Color(0xFFD97706)
    val bannerBg = if (colors.isNeumorphic) {
        palette.actionPillBg
    } else {
        accent.copy(alpha = if (palette.isDark) 0.14f else 0.08f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bannerBg)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            .testTag("cards_hub_offline_sync_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                color = palette.textPrimary,
                fontFamily = font,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                color = palette.textMuted,
                fontFamily = font,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onRetrySync,
            enabled = !isSyncing,
            shape = CircleShape,
            color = accent.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.38f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cards_hub_retry_sync_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = if (isArabic) "إعادة المحاولة" else "Retry sync",
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isArabic) "إعادة" else "Retry",
                    color = accent,
                    fontFamily = font,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

