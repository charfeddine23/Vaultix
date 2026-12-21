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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import kotlin.math.abs
import kotlin.math.roundToInt

internal val LuxuryCardRevealEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)

internal fun smoothstepFraction(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal val HubSansFont = FontFamily(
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
                    val spendPct = monthlyDeltaPercent.coerceAtLeast(0.0)
                    val tintColor = when {
                        spendPct > 100.0 -> Color(0xFFFCA5A5)
                        spendPct >= 80.0 -> Color(0xFFFDE68A)
                        else -> Color(0xFF6EE7B7)
                    }
                    val formattedPct = String.format(Locale.US, "%.2f%%", spendPct)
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
                            imageVector = if (spendPct > 100.0) {
                                Icons.AutoMirrored.Filled.TrendingUp
                            } else {
                                Icons.AutoMirrored.Filled.TrendingDown
                            },
                            contentDescription = null,
                            tint = tintColor,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Text(
                            text = if (isArabic) {
                                "إنفاق $formattedPct من الدخل"
                            } else {
                                "$formattedPct of income"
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
