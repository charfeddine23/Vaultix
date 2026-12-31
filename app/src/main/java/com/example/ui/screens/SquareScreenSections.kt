package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.SquareExchangeTickerRow
import com.example.ui.components.SquarePrimaryTab
import com.example.ui.components.SquareTickerRowModel
import com.example.ui.components.SquareVenueFilter
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography

@Composable
internal fun SquareTickerSheetCard(
    tickerRows: List<SquareTickerRowModel>,
    effectiveTabForTable: SquarePrimaryTab,
    venueFilter: SquareVenueFilter,
    pinnedIds: Set<String>,
    expandedRowId: String?,
    isArabic: Boolean,
    onRowClick: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onOpenInCalculator: (SquareTickerRowModel) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    if (tickerRows.isEmpty()) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = colors.glassCard,
            shape = RoundedCornerShape(dimens.cornerRadiusLg),
            cornerRadius = dimens.cornerRadiusLg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(dimens.cardPaddingLarge),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.SearchOff,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(dimens.iconSizeXl)
                )
                Spacer(modifier = Modifier.height(dimens.spacingSm))
                Text(
                    text = if (effectiveTabForTable == SquarePrimaryTab.FAVORITES) {
                        if (isArabic) "لا توجد عناصر مثبتة في المفضلة بعد — اضغط على أي سطر لتثبيته" else "No favorites pinned yet — tap any row to pin"
                    } else {
                        if (isArabic) "لا توجد نتائج مطابقة للبحث" else "No matching gold or currency tickers"
                    },
                    color = colors.textSecondary,
                    fontSize = typo.body,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = colors.glassCard,
            borderColor = colors.glassBorderSubtle,
            shape = RoundedCornerShape(dimens.cornerRadiusLg),
            cornerRadius = dimens.cornerRadiusLg,
            breathingGlow = false
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                tickerRows.forEachIndexed { index, row ->
                    SquareExchangeTickerRow(
                        row = row,
                        venueFilter = venueFilter,
                        isPinned = row.id in pinnedIds,
                        isExpanded = expandedRowId == row.id,
                        isArabic = isArabic,
                        colors = colors,
                        onRowClick = { onRowClick(row.id) },
                        onTogglePin = { onTogglePin(row.id) },
                        onOpenInCalculator = { onOpenInCalculator(row) }
                    )
                    if (index < tickerRows.lastIndex) {
                        HorizontalDivider(
                            color = colors.glassBorderSubtle.copy(alpha = 0.42f),
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = dimens.cardPaddingSmall)
                        )
                    }
                }
            }
        }
    }
}
