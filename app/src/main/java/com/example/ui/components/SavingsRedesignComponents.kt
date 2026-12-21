package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.ExpenseCategories
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.LocalBreathingGlowEnabled
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver
import com.example.ui.theme.breathingGlow
import kotlin.math.roundToLong

enum class SavingsTransferMode {
    DEPOSIT,
    WITHDRAW,
    SPEND
}

/**
 * Sovereign Vault Hero Card with organic breathing aurora glow, animated tabular balance,
 * Available vs Savings liquidity ratio, and interactive Savings Goal progress bar.
 */
@Composable
fun SovereignSavingsHeroCard(
    savingsBalance: Double,
    availableBalance: Double,
    savingsGoalAmount: Double,
    isArabic: Boolean,
    isStealth: Boolean,
    onEditGoalClick: () -> Unit,
    assetsTotalDzd: Double = 0.0,
    goldValueDzd: Double = 0.0,
    cryptoValueDzd: Double = 0.0,
    includeAssetsInTotal: Boolean = false,
    onToggleIncludeAssets: (Boolean) -> Unit = {},
    canResetSavings: Boolean = savingsBalance > 0.0,
    onResetSavings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    var showResetConfirm by remember { mutableStateOf(false) }
    val strings = AppStrings.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val breathingEnabled = LocalBreathingGlowEnabled.current
    val tnumStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

    val vaultGold = colors.warningColor
    val vaultEmerald = colors.successColor

    val breathPhase: Float
    if (breathingEnabled) {
        val transition = rememberInfiniteTransition(label = "savings_vault_breath")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath_val"
        )
        breathPhase = anim
    } else {
        breathPhase = 0.45f
    }

    val heroTargetValue = if (includeAssetsInTotal) {
        (savingsBalance + assetsTotalDzd).coerceAtLeast(0.0)
    } else {
        savingsBalance.coerceAtLeast(0.0)
    }

    var animStartValue by remember { mutableDoubleStateOf(heroTargetValue) }
    var animEndValue by remember { mutableDoubleStateOf(heroTargetValue) }
    val animProgress = remember { Animatable(1f) }
    LaunchedEffect(heroTargetValue) {
        val currentDisplayed = animStartValue + (animEndValue - animStartValue) * animProgress.value.toDouble()
        animStartValue = currentDisplayed
        animEndValue = heroTargetValue
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(stiffness = 260f, dampingRatio = 0.88f)
        )
    }
    val animatedSavingsValue = if (animProgress.value >= 1f) {
        heroTargetValue
    } else {
        animStartValue + (animEndValue - animStartValue) * animProgress.value.toDouble()
    }

    val totalLiquidity = (availableBalance.coerceAtLeast(0.0) + savingsBalance.coerceAtLeast(0.0))
    val reserveRatio = if (totalLiquidity > 0.0) {
        (savingsBalance.coerceAtLeast(0.0) / totalLiquidity).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val goalProgress = if (savingsGoalAmount > 0.0) {
        (savingsBalance / savingsGoalAmount).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedGoalProgress by animateFloatAsState(
        targetValue = goalProgress,
        animationSpec = spring(stiffness = 240f, dampingRatio = 0.85f),
        label = "goal_progress"
    )

    val font = hubDisplayFont(isArabic)
    val goldAccent = Color(0xFFFDE68A)
    val emeraldAccent = Color(0xFF6EE7B7)

    AuraHeroSurfaceCard(
        modifier = modifier
            .fillMaxWidth()
            .breathingGlow(
                enabled = true,
                glowColor = vaultGold,
                secondaryGlowColor = vaultEmerald,
                cornerRadius = 26.dp,
                minAlpha = 0.08f,
                maxAlpha = 0.22f,
                animateContainerScale = false,
                durationMillis = 3200
            )
            .testTag("sovereign_savings_hero_card"),
        contentPadding = PaddingValues(0.dp)
    ) {
        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val r1 = size.minDimension * (0.62f + 0.15f * breathPhase)
                    val r2 = size.minDimension * (0.48f + 0.14f * (1f - breathPhase))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.13f * (0.7f + 0.3f * breathPhase)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (if (isRtl) 0.12f else 0.88f), size.height * 0.18f),
                            radius = r1.coerceAtLeast(1f)
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                vaultGold.copy(alpha = 0.15f * (0.65f + 0.35f * breathPhase)),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (if (isRtl) 0.88f else 0.12f), size.height * 0.88f),
                            radius = r2.coerceAtLeast(1f)
                        )
                    )
                }
        ) {
            Column(modifier = Modifier.padding(dimens.cardPaddingLarge)) {
                // Top Row: Subtle Vault Label + Include Assets Toggle Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = goldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (includeAssetsInTotal) {
                                if (isArabic) "إجمالي المدخرات والأصول" else "Total Savings & Assets"
                            } else {
                                if (isArabic) "إجمالي الرصيد المدّخر" else "Total Reserved Savings"
                            },
                            color = Color.White.copy(alpha = 0.85f),
                            fontFamily = font,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(CircleShape)
                            .background(
                                if (includeAssetsInTotal) emeraldAccent.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.15f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (includeAssetsInTotal) emeraldAccent.copy(alpha = 0.7f)
                                else Color.White.copy(alpha = 0.26f),
                                shape = CircleShape
                            )
                            .clickable { onToggleIncludeAssets(!includeAssetsInTotal) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("hero_include_assets_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (includeAssetsInTotal) emeraldAccent else Color.White.copy(alpha = 0.65f))
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) {
                                    if (includeAssetsInTotal) "مع الأصول ✓" else "+ دمج الأصول"
                                } else {
                                    if (includeAssetsInTotal) "With Assets ✓" else "+ Include Assets"
                                },
                                color = if (includeAssetsInTotal) Color(0xFFA7F3D0) else Color.White,
                                fontFamily = font,
                                fontSize = typo.caption,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Hero Monetary Figure + Reset Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = isolateLtr(formatDzd(animatedSavingsValue, strings.currencyCode, isStealth)),
                        color = Color.White,
                        fontFamily = font,
                        fontSize = typo.hero,
                        fontWeight = FontWeight.ExtraBold,
                        style = tnumStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (canResetSavings) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .defaultMinSize(minHeight = 36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF43F5E).copy(alpha = 0.24f))
                                .border(
                                    width = 1.dp,
                                    color = Color(0xFFFDA4AF).copy(alpha = 0.55f),
                                    shape = CircleShape
                                )
                                .clickable { showResetConfirm = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("reset_savings_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = if (isArabic) "تصفير الادخار" else "Reset savings",
                                    tint = Color(0xFFFECDD3),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isArabic) "تصفير" else "Reset",
                                    color = Color(0xFFFFE4E6),
                                    fontFamily = font,
                                    fontSize = typo.caption,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Airy Hairline Breakdown when Assets are Combined (no cluttered inner boxes)
                AnimatedVisibility(visible = includeAssetsInTotal) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "نقد مدّخر" else "Cash",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontFamily = font,
                                    fontSize = typo.caption
                                )
                                Text(
                                    text = isolateLtr(formatDzd(savingsBalance, strings.currencyCode, isStealth)),
                                    color = Color.White,
                                    fontFamily = font,
                                    fontSize = typo.bodyXs,
                                    fontWeight = FontWeight.Bold,
                                    style = tnumStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            VerticalDivider(
                                modifier = Modifier
                                    .height(24.dp)
                                    .padding(horizontal = 6.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "ذهب" else "Gold",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontFamily = font,
                                    fontSize = typo.caption
                                )
                                Text(
                                    text = isolateLtr(formatDzd(goldValueDzd, strings.currencyCode, isStealth)),
                                    color = goldAccent,
                                    fontFamily = font,
                                    fontSize = typo.bodyXs,
                                    fontWeight = FontWeight.Bold,
                                    style = tnumStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            VerticalDivider(
                                modifier = Modifier
                                    .height(24.dp)
                                    .padding(horizontal = 6.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "عملات رقمية" else "Crypto",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontFamily = font,
                                    fontSize = typo.caption
                                )
                                Text(
                                    text = isolateLtr(formatDzd(cryptoValueDzd, strings.currencyCode, isStealth)),
                                    color = Color(0xFF93C5FD),
                                    fontFamily = font,
                                    fontSize = typo.bodyXs,
                                    fontWeight = FontWeight.Bold,
                                    style = tnumStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.22f), thickness = 0.8.dp)
                Spacer(modifier = Modifier.height(12.dp))

                // Sleek Single-Row Goal Progress + Edit Trigger (no nested card rectangle)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEditGoalClick)
                        .padding(vertical = 4.dp)
                        .testTag("savings_goal_button"),
                    verticalArrangement = Arrangement.Center
                ) {
                    val pct = (goalProgress * 100f).toInt().coerceIn(0, 100)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = if (isArabic) "تحديد هدف الادخار" else "Set Savings Goal",
                                tint = if (savingsGoalAmount > 0.0) emeraldAccent else goldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (savingsGoalAmount > 0.0) {
                                    (if (isArabic) "هدف الادخار ($pct٪)" else "Savings Goal ($pct%)")
                                } else {
                                    if (isArabic) "تحديد هدف ادخار +" else "Set Savings Goal +"
                                },
                                color = Color.White.copy(alpha = 0.88f),
                                fontFamily = font,
                                fontSize = typo.bodyXs,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (savingsGoalAmount > 0.0) {
                            Text(
                                text = isolateLtr(formatDzd(savingsGoalAmount, strings.currencyCode, isStealth)),
                                color = goldAccent,
                                fontFamily = font,
                                fontSize = typo.bodyXs,
                                fontWeight = FontWeight.Bold,
                                style = tnumStyle
                            )
                        }
                    }
                    if (savingsGoalAmount > 0.0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedGoalProgress.coerceAtLeast(0.02f))
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(listOf(goldAccent, emeraldAccent))
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Airy Bottom Liquidity Strip (Available vs Reserve %)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = (if (isArabic) "المتاح: " else "Available: ") +
                                isolateLtr(formatDzd(availableBalance, strings.currencyCode, isStealth)),
                            color = Color.White.copy(alpha = 0.78f),
                            fontFamily = font,
                            fontSize = typo.caption,
                            style = tnumStyle,
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = null,
                            tint = emeraldAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isArabic) "محصّن ${isolateLtr("${(reserveRatio * 100).toInt()}٪")}"
                            else "${(reserveRatio * 100).toInt()}% Secured",
                            color = emeraldAccent,
                            fontFamily = font,
                            fontSize = typo.caption,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        val formattedTotal = isolateLtr(formatDzd(savingsBalance, strings.currencyCode, false))
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.bgStart,
            title = {
                Text(
                    text = if (isArabic) "تصفير إجمالي الرصيد المدّخر؟" else "Reset Total Reserved Savings?",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isArabic) {
                        "سيتم تصفير إجمالي الرصيد المدّخر ($formattedTotal) ومسح سجل حركات الادخار. ستعود المبالغ المحولة من المحفظة إلى الرصيد المتاح دون التأثير على الذهب أو الكريبتو."
                    } else {
                        "This will reset Total Reserved Savings ($formattedTotal) to 0 and clear the savings ledger history. Wallet-funded savings will return to your available balance. Gold & Crypto assets are unaffected."
                    },
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetSavings()
                    },
                    modifier = Modifier.testTag("confirm_reset_savings_button")
                ) {
                    Text(
                        text = if (isArabic) "تصفير" else "Reset",
                        color = colors.errorColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(
                        text = if (isArabic) "إلغاء" else "Cancel",
                        color = colors.textSecondary
                    )
                }
            }
        )
    }
}

/**
 * Sleek 3-button luxury quick-action bar positioned right below the Sovereign Hero card.
 * Keeps the Saving workspace calm and clutter-free while opening focused transfer modals on tap.
 */
@Composable
fun SavingsQuickActionDock(
    isArabic: Boolean,
    onActionClick: (SavingsTransferMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm)
    ) {
        QuickActionPill(
            title = if (isArabic) "إيداع" else "Deposit",
            icon = Icons.Default.ArrowDownward,
            accent = colors.adaptiveEmerald,
            tag = "quick_action_deposit",
            onClick = { onActionClick(SavingsTransferMode.DEPOSIT) },
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            title = if (isArabic) "سحب" else "Withdraw",
            icon = Icons.Default.ArrowUpward,
            accent = colors.adaptiveAmber,
            tag = "quick_action_withdraw",
            onClick = { onActionClick(SavingsTransferMode.WITHDRAW) },
            modifier = Modifier.weight(1f)
        )
        QuickActionPill(
            title = if (isArabic) "صرف" else "Spend",
            icon = Icons.Default.CreditCard,
            accent = colors.adaptiveRose,
            tag = "quick_action_spend",
            onClick = { onActionClick(SavingsTransferMode.SPEND) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickActionPill(
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .testTag(tag),
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        backgroundColor = colors.glassCard,
        cornerRadius = dimens.cornerRadiusLg,
        borderColor = accent.copy(alpha = 0.36f),
        breathingGlow = false,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = typo.bodySm,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SavingsTransferDialog(
    initialMode: SavingsTransferMode,
    availableBalance: Double,
    savingsBalance: Double,
    isArabic: Boolean,
    isStealth: Boolean,
    onDismiss: () -> Unit,
    onDeposit: (amount: Double, fromExternal: Boolean) -> Unit,
    onWithdraw: (Double) -> Unit,
    onSpend: (amount: Double, title: String, category: String, note: String) -> Unit
) {
    val isScreenshotProtected = LocalScreenshotProtection.current
    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val modalColors = LiquidGlassTheme.colors
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 480.dp
                ) { _ ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        InstantSavingsTransferStudio(
                            availableBalance = availableBalance,
                            savingsBalance = savingsBalance,
                            isArabic = isArabic,
                            isStealth = isStealth,
                            initialMode = initialMode,
                            containerBackgroundColor = modalColors.dialogBackground,
                            onDismiss = onDismiss,
                            onDeposit = { amount, fromExternal ->
                                onDeposit(amount, fromExternal)
                                onDismiss()
                            },
                            onWithdraw = {
                                onWithdraw(it)
                                onDismiss()
                            },
                            onSpend = { amt, title, cat, note ->
                                onSpend(amt, title, cat, note)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

