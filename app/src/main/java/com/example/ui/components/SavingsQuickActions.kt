package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalScreenshotProtection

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
