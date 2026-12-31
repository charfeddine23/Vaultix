package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DebtEntity
import com.example.data.DebtType
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.StringsBundle
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.AdaptiveDimens
import com.example.ui.theme.AdaptiveTypography
import com.example.ui.theme.DebtColors
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalBreathingGlowEnabled
import com.example.ui.theme.breathingGlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class DebtStatusFilter {
    ALL,
    ACTIVE,
    OVERDUE,
    SETTLED
}

enum class DebtSortMode {
    SOONEST,
    HIGHEST,
    RECENT
}

@Composable
fun DebtBreathingHeroCard(
    activeTab: DebtType,
    onTabSelect: (DebtType) -> Unit,
    payableRemaining: Double,
    payableCount: Int,
    receivableRemaining: Double,
    receivableCount: Int,
    totalPaidInTab: Double,
    totalOriginalInTab: Double,
    tabProgress: Float,
    overdueCountInTab: Int,
    settledCountInTab: Int,
    strings: StringsBundle,
    colors: LiquidGlassColors,
    dimens: AdaptiveDimens,
    typo: AdaptiveTypography,
    onAddDebtClick: () -> Unit,
    onClearSettledClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = colors.isDark
    val isArabic = strings is ArabicStrings
    val breathingEnabled = LocalBreathingGlowEnabled.current

    val payableColor = DebtColors.payable(isDark)
    val receivableColor = DebtColors.receivable(isDark)
    val settledColor = DebtColors.settled(isDark)
    val dangerColor = DebtColors.danger(isDark)

    val targetAccent = if (activeTab == DebtType.OWED_BY_ME) payableColor else receivableColor
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(320),
        label = "hero_accent"
    )

    // Organic dual-phase breathing cycle
    val breathPhase: Float
    val secondaryPhase: Float
    if (breathingEnabled) {
        val transition = rememberInfiniteTransition(label = "debt_hero_breathing")
        val primary by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "primary_breath"
        )
        val secondary by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "secondary_breath"
        )
        breathPhase = primary
        secondaryPhase = secondary
    } else {
        breathPhase = 0.45f
        secondaryPhase = 0.45f
    }

    val activeRemaining = if (activeTab == DebtType.OWED_BY_ME) payableRemaining else receivableRemaining
    val netBalance = receivableRemaining - payableRemaining

    val animatedProgress by animateFloatAsState(
        targetValue = tabProgress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.85f),
        label = "tab_progress"
    )

    val font = hubDisplayFont(isArabic)

    AuraHeroSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .breathingGlow(
                enabled = true,
                glowColor = accentColor,
                secondaryGlowColor = settledColor,
                cornerRadius = 26.dp,
                minAlpha = 0.08f,
                maxAlpha = 0.22f,
                minScale = 0.985f,
                maxScale = 1.03f,
                animateContainerScale = false,
                durationMillis = 3000
            ),
        contentPadding = PaddingValues(0.dp)
    ) {
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val orb1Radius = size.minDimension * (0.65f + 0.16f * breathPhase)
                    val orb2Radius = size.minDimension * (0.52f + 0.14f * (1f - secondaryPhase))

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f * (0.7f + 0.3f * breathPhase)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (if (isRtl) 0.14f else 0.86f), size.height * 0.18f),
                            radius = orb1Radius.coerceAtLeast(1f)
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.16f * (0.6f + 0.4f * secondaryPhase)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (if (isRtl) 0.86f else 0.14f), size.height * 0.85f),
                            radius = orb2Radius.coerceAtLeast(1f)
                        )
                    )
                }
        ) {
            Column(modifier = Modifier.padding(dimens.cardPadding)) {
                // Top Row: Breathing Live Pill + Net Debt Position
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val badgeTint = if (activeTab == DebtType.OWED_BY_ME) Color(0xFFFCA5A5) else Color(0xFF93C5FD)
                    // Live breathing title pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.15f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .graphicsLayer {
                                        val s = 0.85f + breathPhase * 0.75f
                                        scaleX = s
                                        scaleY = s
                                        alpha = 0.55f - breathPhase * 0.35f
                                    }
                                    .clip(CircleShape)
                                    .background(badgeTint)
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(badgeTint)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeTab == DebtType.OWED_BY_ME) strings.debtsOwedByMe else strings.debtsOwedToMe,
                            color = Color.White,
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        if (overdueCountInTab > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444).copy(alpha = 0.28f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "$overdueCountInTab متأخر" else "$overdueCountInTab late",
                                    color = Color(0xFFFECACA),
                                    fontFamily = font,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Net Position Pill
                    val isStealth = LocalStealthMode.current
                    val netLabel = when {
                        isStealth -> if (isArabic) "صافي: ••••••" else "Net: ••••••"
                        abs(netBalance) <= 0.5 -> if (isArabic) "صافي: متوازن" else "Net: Balanced"
                        netBalance > 0 -> {
                            val amt = isolateLtr(formatDzd(netBalance, strings.currencyCode))
                            if (isArabic) "صافي لك: +$amt" else "Net: +$amt"
                        }
                        else -> {
                            val amt = isolateLtr(formatDzd(abs(netBalance), strings.currencyCode))
                            if (isArabic) "صافي عليك: -$amt" else "Net: -$amt"
                        }
                    }
                    val netTextCol = when {
                        isStealth -> Color.White.copy(alpha = 0.85f)
                        netBalance > 0.5 -> Color(0xFFA7F3D0)
                        netBalance < -0.5 -> Color(0xFFFECACA)
                        else -> Color.White
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = netLabel,
                            color = netTextCol,
                            fontFamily = font,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Main Balance + Breathing Progress Ring
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.remainingBalance,
                            color = Color.White.copy(alpha = 0.78f),
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = isolateLtr(formatDzd(activeRemaining, strings.currencyCode)),
                            color = Color.White,
                            fontFamily = font,
                            fontSize = typo.display,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${strings.paidAmount}: ${isolateLtr(formatDzd(totalPaidInTab, strings.currencyCode))}",
                                color = Color(0xFFA7F3D0),
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "•",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${strings.totalAmount}: ${isolateLtr(formatDzd(totalOriginalInTab, strings.currencyCode))}",
                                color = Color.White.copy(alpha = 0.75f),
                                fontFamily = font,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    DebtBreathingProgressRing(
                        progress = animatedProgress,
                        accentColor = Color(0xFFC4B5FD),
                        settledColor = Color(0xFF6EE7B7),
                        trackColor = Color.White.copy(alpha = 0.22f),
                        textColor = Color.White,
                        subTextColor = Color.White.copy(alpha = 0.75f),
                        breathPhase = breathPhase,
                        isArabic = isArabic,
                        isDark = true
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Dual-Ledger Instant Switcher (both sides visible at once)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LedgerSwitchTile(
                        title = strings.debtsOwedByMe,
                        amountText = isolateLtr(formatDzd(payableRemaining, strings.currencyCode)),
                        count = payableCount,
                        selected = activeTab == DebtType.OWED_BY_ME,
                        accentColor = Color(0xFFFCA5A5),
                        breathPhase = breathPhase,
                        colors = colors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("debt_tab_owed_by_me"),
                        onClick = { onTabSelect(DebtType.OWED_BY_ME) }
                    )

                    LedgerSwitchTile(
                        title = strings.debtsOwedToMe,
                        amountText = isolateLtr(formatDzd(receivableRemaining, strings.currencyCode)),
                        count = receivableCount,
                        selected = activeTab == DebtType.OWED_TO_ME,
                        accentColor = Color(0xFF93C5FD),
                        breathPhase = breathPhase,
                        colors = colors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("debt_tab_owed_to_me"),
                        onClick = { onTabSelect(DebtType.OWED_TO_ME) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = dimens.buttonHeight)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = Color(0xFF471BE0)),
                                onClick = onAddDebtClick
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("debt_add_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color(0xFF471BE0),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.addDebt,
                                color = Color(0xFF11131D),
                                fontFamily = font,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (settledCountInTab > 0) {
                        Box(
                            modifier = Modifier
                                .height(dimens.buttonHeight)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = Color.White),
                                    onClick = onClearSettledClick
                                )
                                .padding(horizontal = 14.dp)
                                .testTag("debt_clear_settled_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = strings.deleteSettledDebts,
                                    tint = Color(0xFFFECACA),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "$settledCountInTab",
                                    color = Color.White,
                                    fontFamily = font,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

