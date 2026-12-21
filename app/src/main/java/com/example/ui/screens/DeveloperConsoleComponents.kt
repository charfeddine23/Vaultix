package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.telemetry.AppErrorReport
import com.example.telemetry.ErrorReportSource
import com.example.ui.components.GlassCard
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme

@Composable
internal fun DevStatTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    GlassCard(
        modifier = modifier,
        backgroundColor = colors.glassCard,
        borderColor = accent.copy(alpha = 0.34f),
        shape = RoundedCornerShape(16.dp),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = isolateLtr(value),
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = subtitle,
                color = accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DevSegmentTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = if (selected) 0.8.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DevFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else colors.glassSurface)
            .border(
                0.7.dp,
                if (selected) accent.copy(alpha = 0.5f) else colors.glassBorderSubtle,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else colors.textMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
internal fun DevErrorReportCard(
    report: AppErrorReport,
    isArabic: Boolean,
    onToggleResolved: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    var expanded by remember(report.id) { mutableStateOf(false) }

    val sourceColor = when (report.parsedSource) {
        ErrorReportSource.CRASH -> colors.adaptiveRose
        ErrorReportSource.CLOUD_SYNC -> colors.adaptiveAmber
        ErrorReportSource.HANDLED -> colors.adaptiveCyan
    }
    val statusColor = if (report.isResolved) colors.adaptiveEmerald else colors.adaptiveRose
    val timeMillis = report.createdAt?.toDate()?.time ?: 0L

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_error_report_card"),
        backgroundColor = colors.glassCard,
        borderColor = statusColor.copy(alpha = 0.34f),
        shape = RoundedCornerShape(16.dp),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(sourceColor.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = report.source,
                        color = sourceColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = if (timeMillis > 0L) isolateLtr(formatDate(timeMillis, isArabic)) else "—",
                    color = colors.textMuted,
                    fontSize = 10.sp
                )
            }

            Text(
                text = isolateLtr(report.errorType.ifBlank { "Error" }),
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (report.message.isNotBlank()) {
                Text(
                    text = isolateLtr(report.message),
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = if (expanded) 12 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = isolateLtr(
                    listOf(
                        "v${report.appVersion.ifBlank { "?" }}",
                        "Android ${report.androidVersion.ifBlank { "?" }}",
                        report.deviceModel.ifBlank { "Android" },
                        report.screen.ifBlank { "app" }
                    ).joinToString(" • ")
                ),
                color = colors.textMuted,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (report.stackTrace.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = colors.adaptiveCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (expanded) {
                            if (isArabic) "إخفاء التفاصيل التقنية" else "Hide stack trace"
                        } else {
                            if (isArabic) "عرض التفاصيل التقنية" else "Show stack trace"
                        },
                        color = colors.adaptiveCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = report.stackTrace,
                            color = colors.textMuted,
                            fontSize = 9.5.sp,
                            lineHeight = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassSurface)
                                .padding(8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (report.isResolved) colors.glassSurface
                            else colors.adaptiveEmerald.copy(alpha = 0.16f)
                        )
                        .border(
                            0.7.dp,
                            if (report.isResolved) colors.glassBorderSubtle
                            else colors.adaptiveEmerald.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(onClick = onToggleResolved)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (report.isResolved) Icons.Default.Replay else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (report.isResolved) colors.textSecondary else colors.adaptiveEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (report.isResolved) {
                                if (isArabic) "إعادة فتح" else "Reopen"
                            } else {
                                if (isArabic) "تم الحل" else "Resolve"
                            },
                            color = if (report.isResolved) colors.textSecondary else colors.adaptiveEmerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("dev_delete_report_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = if (isArabic) "حذف التقرير" else "Delete report",
                        tint = colors.adaptiveRose,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
