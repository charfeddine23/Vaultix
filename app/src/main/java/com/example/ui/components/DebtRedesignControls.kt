package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.StringsBundle
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.DebtColors
import com.example.ui.theme.LiquidGlassColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun DebtBreathingProgressRing(
    progress: Float,
    accentColor: Color,
    settledColor: Color,
    trackColor: Color,
    textColor: Color,
    subTextColor: Color,
    breathPhase: Float,
    isArabic: Boolean,
    isDark: Boolean
) {
    val pct = (progress * 100).toInt()
    val pctLabel = if (isArabic) isolateLtr("$pct٪") else "$pct%"
    val doneLabel = if (isArabic) "مسدد" else "Paid"

    Box(
        modifier = Modifier.size(76.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(76.dp)) {
            val strokePx = 6.5.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringRadius = arcSize.width / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = (if (isDark) 0.22f else 0.14f) * (0.55f + 0.45f * breathPhase)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (size.minDimension * 0.56f * (0.94f + 0.10f * breathPhase)).coerceAtLeast(1f)
                )
            )

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweep = (progress * 360f).coerceIn(0f, 360f)
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(accentColor, settledColor, accentColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val angleRad = ((-90f + sweep) * PI / 180.0)
                val tipX = center.x + (ringRadius * cos(angleRad)).toFloat()
                val tipY = center.y + (ringRadius * sin(angleRad)).toFloat()
                drawCircle(
                    color = settledColor.copy(alpha = 0.28f + 0.30f * breathPhase),
                    radius = (5.dp.toPx() + 2.dp.toPx() * breathPhase),
                    center = Offset(tipX, tipY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.2.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = pctLabel,
                color = textColor,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = doneLabel,
                color = subTextColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun LedgerSwitchTile(
    title: String,
    amountText: String,
    count: Int,
    selected: Boolean,
    accentColor: Color,
    breathPhase: Float,
    colors: LiquidGlassColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val borderCol = if (selected) {
        Color.White.copy(alpha = 0.55f + breathPhase * 0.25f)
    } else {
        Color.White.copy(alpha = 0.18f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.dp, borderCol, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) Color.White else Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$count",
                        color = if (selected) Color(0xFF471BE0) else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = amountText,
                color = if (selected) Color.White else accentColor.copy(alpha = 0.92f),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DebtControlsBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    statusFilter: DebtStatusFilter,
    onStatusFilterChange: (DebtStatusFilter) -> Unit,
    sortMode: DebtSortMode,
    onCycleSortMode: () -> Unit,
    totalCount: Int,
    activeCount: Int,
    overdueCount: Int,
    settledCount: Int,
    strings: StringsBundle,
    colors: LiquidGlassColors,
    modifier: Modifier = Modifier
) {
    val isDark = colors.isDark
    val isArabic = strings is ArabicStrings
    val dangerColor = DebtColors.danger(isDark)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.glassCard)
                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (isArabic) "ابحث بالاسم أو الملاحظة..." else "Search name or note...",
                            color = colors.textMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(colors.primaryNeon),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debt_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "مسح البحث" else "Clear search",
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            val sortLabel = when (sortMode) {
                DebtSortMode.SOONEST -> if (isArabic) "الأقرب" else "Due Soon"
                DebtSortMode.HIGHEST -> if (isArabic) "الأكبر" else "Highest"
                DebtSortMode.RECENT -> if (isArabic) "الأحدث" else "Recent"
            }
            Box(
                modifier = Modifier
                    .height(46.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.glassCard)
                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = colors.primaryNeon),
                        onClick = onCycleSortMode
                    )
                    .padding(horizontal = 12.dp)
                    .testTag("debt_sort_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = if (isArabic) "ترتيب" else "Sort",
                        tint = colors.primaryNeon,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = sortLabel,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPill(
                text = "${strings.filterAll} ($totalCount)",
                isSelected = statusFilter == DebtStatusFilter.ALL,
                onClick = { onStatusFilterChange(DebtStatusFilter.ALL) },
                modifier = Modifier.testTag("debt_filter_all")
            )
            GlassPill(
                text = "${strings.filterActive} ($activeCount)",
                isSelected = statusFilter == DebtStatusFilter.ACTIVE,
                onClick = { onStatusFilterChange(DebtStatusFilter.ACTIVE) },
                modifier = Modifier.testTag("debt_filter_active")
            )
            if (overdueCount > 0) {
                val overdueText = if (isArabic) "متأخر ($overdueCount)" else "Overdue ($overdueCount)"
                val selected = statusFilter == DebtStatusFilter.OVERDUE
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .border(
                            1.dp,
                            if (selected) dangerColor else dangerColor.copy(alpha = 0.35f),
                            RoundedCornerShape(24.dp)
                        )
                        .background(
                            if (selected) dangerColor.copy(alpha = 0.24f)
                            else dangerColor.copy(alpha = 0.08f)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = dangerColor),
                            onClick = { onStatusFilterChange(DebtStatusFilter.OVERDUE) }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("debt_filter_overdue"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = overdueText,
                        color = dangerColor,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                    )
                }
            }
            GlassPill(
                text = "${strings.filterSettled} ($settledCount)",
                isSelected = statusFilter == DebtStatusFilter.SETTLED,
                onClick = { onStatusFilterChange(DebtStatusFilter.SETTLED) },
                modifier = Modifier.testTag("debt_filter_settled")
            )
        }
    }
}
