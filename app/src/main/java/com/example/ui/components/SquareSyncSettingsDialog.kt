package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.VaultDisplayStateStore
import com.example.market.SQUARE_SYNC_INTERVAL_OPTIONS_MINUTES
import com.example.market.SquareMarketCatalog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.isolateLtr
import com.example.ui.screens.LocalVaultRealmKey
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.solidOver

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquareSyncIntervalSettingsDialog(
    currentIntervalMinutes: Int,
    initialSelectedSourceIds: Set<String> = SquareMarketCatalog.ALL_SOURCE_IDS,
    lastSyncLabel: String,
    isArabic: Boolean,
    onSaveInterval: (Int) -> Unit,
    onSaveSelectedSourceIds: (Set<String>) -> Unit = {},
    onSyncNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = AppStrings.current
    val allIds = SquareMarketCatalog.ALL_SOURCE_IDS
    val totalSourcesCount = SquareMarketCatalog.availableSources.size

    val normalizedInitialIds = remember(initialSelectedSourceIds) {
        initialSelectedSourceIds.filter { it in allIds }.toSet().ifEmpty { allIds }
    }

    var selectedMinutes by remember(currentIntervalMinutes) {
        mutableStateOf(currentIntervalMinutes)
    }
    var selectedSourceIds by remember(normalizedInitialIds) {
        mutableStateOf(normalizedInitialIds)
    }
    val context = LocalContext.current
    val realmKey = LocalVaultRealmKey.current
    var minOneSourceWarning by remember { mutableStateOf(false) }
    var activeSection by remember(realmKey) {
        mutableIntStateOf(VaultDisplayStateStore.getSquareSyncDialogSection(context, realmKey))
    } // 0 = Sync Timer, 1 = Price Update Websites
    LaunchedEffect(realmKey, activeSection) {
        if (realmKey.isNotEmpty()) {
            VaultDisplayStateStore.setSquareSyncDialogSection(context, realmKey, activeSection)
        }
    }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val cardScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.90f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "square_sync_dialog_scale"
    )

    val toggleSource: (String) -> Unit = { id ->
        minOneSourceWarning = false
        if (id in selectedSourceIds) {
            if (selectedSourceIds.size <= 1) {
                minOneSourceWarning = true
            } else {
                selectedSourceIds = selectedSourceIds - id
            }
        } else {
            selectedSourceIds = selectedSourceIds + id
        }
    }

    val isScreenshotProtected = LocalScreenshotProtection.current
    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            val isDark = colors.isDark
            val goldAccent = if (isDark) SquareGoldAccent else colors.adaptiveAmber
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 450.dp
                ) { maxCardHeight ->
                    val isCompactHeight = maxCardHeight < 560.dp
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxCardHeight.coerceAtMost(720.dp))
                            .scale(cardScale)
                            .testTag("square_sync_settings_dialog"),
                        shape = RoundedCornerShape(28.dp),
                        backgroundColor = colors.dialogBackground,
                        borderColor = goldAccent.copy(alpha = 0.50f)
                    ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isCompactHeight) Modifier.verticalScroll(rememberScrollState())
                            else Modifier
                        )
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        goldAccent.copy(alpha = if (isDark) 0.14f else 0.09f),
                                        colors.adaptiveCyan.copy(alpha = if (isDark) 0.08f else 0.05f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.5f, 0f),
                                    radius = size.width * 0.72f
                                )
                            )
                        }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Fixed Top Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("square_sync_close_button")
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

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            goldAccent.copy(alpha = 0.22f),
                                            colors.adaptiveEmerald.copy(alpha = 0.16f)
                                        )
                                    )
                                )
                                .border(1.dp, goldAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeSection == 0) Icons.Default.Schedule else Icons.Default.Public,
                                contentDescription = null,
                                tint = if (activeSection == 0) goldAccent else colors.adaptiveEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isArabic) "إعدادات وقت المزامنة" else "Sync Interval Settings",
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (isArabic) {
                            "آخر مزامنة: $lastSyncLabel"
                        } else {
                            "Last sync: $lastSyncLabel"
                        },
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Segmented Tab Switcher inside Sync Interval Settings: Sync Timer | Price Update Websites
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.glassSurface)
                            .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val timerSelected = activeSection == 0
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (timerSelected) goldAccent.copy(alpha = 0.20f).solidOver(colors.glassSurface)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (timerSelected) 1.dp else 0.dp,
                                    color = if (timerSelected) goldAccent.copy(alpha = 0.60f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { activeSection = 0 }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("square_sync_tab_timer"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (timerSelected) goldAccent else colors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) "وقت المزامنة" else "Sync Timer",
                                color = if (timerSelected) colors.textPrimary else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (timerSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val websitesSelected = activeSection == 1
                        Row(
                            modifier = Modifier
                                .weight(1.15f)
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (websitesSelected) colors.adaptiveEmerald.copy(alpha = 0.18f).solidOver(colors.glassSurface)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (websitesSelected) 1.dp else 0.dp,
                                    color = if (websitesSelected) colors.adaptiveEmerald.copy(alpha = 0.60f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { activeSection = 1 }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("square_sync_tab_websites"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = if (websitesSelected) colors.adaptiveEmerald else colors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) {
                                    "مواقع الأسعار (${isolateLtr("${selectedSourceIds.size}/$totalSourcesCount")})"
                                } else {
                                    "Websites (${selectedSourceIds.size}/$totalSourcesCount)"
                                },
                                color = if (websitesSelected) colors.textPrimary else colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (websitesSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Scrollable Body Area
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isCompactHeight) Modifier
                                else Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState())
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (activeSection == 0) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SQUARE_SYNC_INTERVAL_OPTIONS_MINUTES.forEach { mins ->
                                    val selected = selectedMinutes == mins
                                    val label = formatSquareIntervalLabel(mins, isArabic)
                                    Row(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) goldAccent.copy(alpha = 0.20f).solidOver(colors.glassCard)
                                                else colors.glassCard
                                            )
                                            .border(
                                                width = if (selected) 1.3.dp else 0.9.dp,
                                                color = if (selected) goldAccent else colors.glassBorderSubtle,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = ripple(color = goldAccent),
                                                onClick = { selectedMinutes = mins }
                                            )
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("square_sync_option_$mins"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = goldAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            color = if (selected) colors.textPrimary else colors.textSecondary,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Helpful mode summary pill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.glassSurface)
                                    .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (selectedMinutes <= 0) {
                                        if (isArabic) {
                                            "الوضع اليدوي: لن يتم التحديث تلقائياً إلا عند السحب للأسفل."
                                        } else {
                                            "Manual mode: Rates only refresh when you pull down."
                                        }
                                    } else {
                                        val intervalLabel = formatSquareIntervalLabel(selectedMinutes, isArabic)
                                        if (isArabic) {
                                            "المزامنة التلقائية: سيتم تحديث الأسعار $intervalLabel مع إمكانية التحديث بالسحب في أي وقت."
                                        } else {
                                            "Auto-sync: Rates refresh $intervalLabel, plus anytime you pull down."
                                        }
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Direct shortcut card to Price Update Websites tab inside Sync Interval Settings
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.adaptiveEmerald.copy(alpha = 0.10f).solidOver(colors.glassSurface))
                                    .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(color = colors.adaptiveEmerald),
                                        onClick = { activeSection = 1 }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("square_sync_open_websites_shortcut"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.adaptiveEmerald.copy(alpha = 0.18f).solidOver(colors.glassSurface)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Public,
                                        contentDescription = null,
                                        tint = colors.adaptiveEmerald,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "مواقع تحديث الأسعار" else "Price Update Websites",
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "${isolateLtr("${selectedSourceIds.size}/$totalSourcesCount")} مواقع مفعّلة • اضغط للاختيار"
                                        } else {
                                            "${selectedSourceIds.size}/$totalSourcesCount active websites • Tap to configure"
                                        },
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.adaptiveEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            SquarePriceWebsitesSelectorPanel(
                                selectedIds = selectedSourceIds,
                                minOneWarning = minOneSourceWarning,
                                isArabic = isArabic,
                                onToggleSource = toggleSource,
                                onSelectAll = {
                                    minOneSourceWarning = false
                                    selectedSourceIds = allIds
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Fixed Bottom Actions (saves both Timer + Selected Websites cleanly without double refresh)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val intervalChanged = selectedMinutes != currentIntervalMinutes
                        val sourcesChanged = selectedSourceIds != normalizedInitialIds

                        // Sync Now secondary action
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.glassCard)
                                .border(1.dp, colors.adaptiveCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = colors.adaptiveCyan),
                                    onClick = {
                                        if (intervalChanged) onSaveInterval(selectedMinutes)
                                        if (sourcesChanged) {
                                            onSaveSelectedSourceIds(selectedSourceIds)
                                        } else {
                                            onSyncNow()
                                        }
                                        onDismiss()
                                    }
                                )
                                .testTag("square_sync_now_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = colors.adaptiveCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isArabic) "تحديث الآن" else "Sync Now",
                                    color = colors.adaptiveCyan,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Save primary action
                        Box(
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .shadow(
                                    elevation = 8.dp,
                                    shape = RoundedCornerShape(50),
                                    spotColor = goldAccent.copy(alpha = 0.45f)
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(goldAccent, colors.adaptiveEmerald)
                                    )
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = Color.White),
                                    onClick = {
                                        if (intervalChanged || !sourcesChanged) {
                                            onSaveInterval(selectedMinutes)
                                        }
                                        if (sourcesChanged) {
                                            onSaveSelectedSourceIds(selectedSourceIds)
                                        }
                                        onDismiss()
                                    }
                                )
                                .testTag("square_sync_save_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isArabic) "حفظ الإعدادات" else "Save",
                                color = if (isDark) Color(0xFF0A1220) else Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
        }
        }
    }
}

fun formatSquareIntervalLabel(minutes: Int, isArabic: Boolean): String {
    return when {
        minutes <= 0 -> if (isArabic) "يدوي فقط" else "Manual only"
        minutes < 60 -> if (isArabic) "كل $minutes د" else "Every ${minutes}m"
        else -> {
            val hours = minutes / 60
            if (isArabic) "كل $hours سا" else "Every ${hours}h"
        }
    }
}
