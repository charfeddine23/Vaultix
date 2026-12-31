package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryItem
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.solidOver

@Composable
internal fun SavingsSpendDetailsSection(
    isArabic: Boolean,
    categories: List<CategoryItem>,
    spendTitle: String,
    onSpendTitleChange: (String) -> Unit,
    spendCategory: String,
    onSpendCategoryChange: (String) -> Unit,
    spendNote: String,
    onSpendNoteChange: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    Column(modifier = Modifier.padding(top = dimens.spacingMd)) {
        OutlinedTextField(
            value = spendTitle,
            onValueChange = onSpendTitleChange,
            label = { Text(if (isArabic) "سبب الصرف (اختياري)" else "Expense Title (Optional)", fontSize = typo.bodyXs) },
            placeholder = { Text(if (isArabic) "مثال: صيانة، شراء طارئ..." else "e.g. Repair, Emergency...", fontSize = typo.bodySm) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(dimens.cornerRadiusMd),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedBorderColor = colors.adaptiveRose,
                unfocusedBorderColor = colors.glassBorderSubtle
            )
        )

        Spacer(modifier = Modifier.height(dimens.spacingSm))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { cat ->
                val isSelected = cat.id == spendCategory
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                        .background(if (isSelected) colors.adaptiveRose.copy(alpha = 0.20f).solidOver(colors.glassSurface) else colors.glassSurface)
                        .border(
                            1.dp,
                            if (isSelected) colors.adaptiveRose else colors.glassBorderSubtle,
                            RoundedCornerShape(dimens.cornerRadiusSm)
                        )
                        .clickable { onSpendCategoryChange(cat.id) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = cat.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.adaptiveRose else colors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.categoryName(cat.id),
                            color = if (isSelected) colors.adaptiveRose else colors.textPrimary,
                            fontSize = typo.bodyXs,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(dimens.spacingSm))

        OutlinedTextField(
            value = spendNote,
            onValueChange = onSpendNoteChange,
            label = { Text(if (isArabic) "ملاحظة (اختياري)" else "Note (Optional)", fontSize = typo.bodyXs) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(dimens.cornerRadiusMd),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedBorderColor = colors.primaryNeon,
                unfocusedBorderColor = colors.glassBorderSubtle
            )
        )
    }
}

@Composable
internal fun TransferModeSegmentTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.22f).solidOver(colors.glassSurface) else Color.Transparent,
        animationSpec = tween(220),
        label = "tab_bg"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(dimens.cornerRadiusSm))
            .background(bgColor)
            .then(
                if (selected) {
                    Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(dimens.cornerRadiusSm))
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else colors.textMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = if (selected) accent else colors.textSecondary,
                fontSize = typo.bodyXs,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TransferFlowPreviewStrip(
    mode: SavingsTransferMode,
    fromExternal: Boolean = false,
    availableBalance: Double,
    savingsBalance: Double,
    transferAmount: Double,
    currencyCode: String,
    isArabic: Boolean,
    isStealth: Boolean,
    accentColor: Color
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    val isDeposit = mode == SavingsTransferMode.DEPOSIT
    val fromLabel = when {
        isDeposit && fromExternal -> if (isArabic) "الرصيد المتاح (ثابت)" else "Wallet (Unchanged)"
        isDeposit -> if (isArabic) "من المتاح" else "From Available"
        else -> if (isArabic) "من الادخار" else "From Savings"
    }
    val toLabel = when (mode) {
        SavingsTransferMode.DEPOSIT -> if (isArabic) "إلى الادخار" else "To Savings"
        SavingsTransferMode.WITHDRAW -> if (isArabic) "إلى المتاح" else "To Available"
        SavingsTransferMode.SPEND -> if (isArabic) "إلى المصاريف" else "To Expenses"
    }

    val fromBefore = if (isDeposit) availableBalance else savingsBalance
    val fromAfter = if (isDeposit && fromExternal) {
        availableBalance
    } else if (transferAmount > 0.0) {
        (fromBefore - transferAmount)
    } else {
        fromBefore
    }
    val toBefore = when (mode) {
        SavingsTransferMode.DEPOSIT -> savingsBalance
        SavingsTransferMode.WITHDRAW -> availableBalance
        SavingsTransferMode.SPEND -> 0.0
    }
    val toAfter = toBefore + transferAmount

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(dimens.cornerRadiusMd))
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(dimens.cornerRadiusMd))
            .padding(horizontal = dimens.cardPaddingSmall, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = fromLabel,
                color = if (isDeposit && fromExternal) colors.adaptiveCyan else colors.textMuted,
                fontSize = typo.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = isolateLtr(
                    if (isDeposit && fromExternal) {
                        formatDzd(availableBalance, currencyCode, isStealth)
                    } else if (transferAmount > 0.0) {
                        formatDzd(fromAfter, currencyCode, isStealth)
                    } else {
                        formatDzd(fromBefore, currencyCode, isStealth)
                    }
                ),
                color = when {
                    isDeposit && fromExternal -> colors.adaptiveCyan
                    transferAmount > 0.0 -> colors.textPrimary
                    else -> colors.textSecondary
                },
                fontSize = typo.bodySm,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f).solidOver(colors.glassSurface)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = toLabel,
                color = colors.textMuted,
                fontSize = typo.caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (mode == SavingsTransferMode.SPEND) {
                    if (transferAmount > 0.0) isolateLtr(formatDzd(transferAmount, currencyCode, isStealth)) else "—"
                } else if (transferAmount > 0.0) {
                    isolateLtr(formatDzd(toAfter, currencyCode, isStealth))
                } else {
                    isolateLtr(formatDzd(toBefore, currencyCode, isStealth))
                },
                color = if (transferAmount > 0.0) accentColor else colors.textSecondary,
                fontSize = typo.bodySm,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
