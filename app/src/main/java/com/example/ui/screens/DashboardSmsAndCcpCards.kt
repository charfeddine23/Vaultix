package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.HistoryToggleOff
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.sms.SmsSuggestionEntry
import com.example.ui.components.GlassCard
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.StringsBundle
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun BaridiMobSmsSuggestionBanner(
    suggestions: List<SmsSuggestionEntry>,
    strings: StringsBundle,
    colors: LiquidGlassColors,
    onAccept: (id: String, type: TransactionType, customCategory: String?, customReasonOrSource: String?) -> Unit,
    onDismiss: (id: String) -> Unit,
    onOpenSync: () -> Unit
) {
    val latest = suggestions.firstOrNull() ?: return
    val isArabic = strings is ArabicStrings
    val isStealth = LocalStealthMode.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    var selectedType by remember(latest.id, latest.isExpense) {
        mutableStateOf(latest.transactionType)
    }
    var selectedPresetKey by remember(latest.id, selectedType) {
        mutableStateOf(
            com.example.ui.components.SmsSuggestionReasonCatalog.defaultPresetKey(
                isExpense = selectedType == TransactionType.EXPENSE,
                suggestedCategory = if (selectedType == latest.transactionType) {
                    latest.suggestedCategory
                } else {
                    if (selectedType == TransactionType.EXPENSE) "other" else "transfer"
                }
            )
        )
    }
    var customReasonText by remember(latest.id, selectedType) { mutableStateOf("") }

    val isExpense = selectedType == TransactionType.EXPENSE
    val accent = if (isExpense) colors.adaptiveRose else colors.adaptiveEmerald
    val oppositeType = if (isExpense) TransactionType.INCOME else TransactionType.EXPENSE
    val oppositeAccent = if (isExpense) colors.adaptiveEmerald else colors.adaptiveRose

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_sms_suggestion_banner"),
        backgroundColor = colors.glassCard,
        borderColor = accent.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(dimens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sms,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) {
                                "عملية في رصيد بريد الجزائر (${suggestions.size})"
                            } else {
                                "Alg Post Balance Operation (${suggestions.size})"
                            },
                            color = colors.textPrimary,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (selectedType == latest.transactionType) {
                                        if (isExpense) {
                                            if (isArabic) "تصنيف تلقائي: سحب / مصروف" else "Auto: Expense (Withdrawal)"
                                        } else {
                                            if (isArabic) "تصنيف تلقائي: دخول رصيد / دخل" else "Auto: Income (Credit)"
                                        }
                                    } else {
                                        if (isExpense) {
                                            if (isArabic) "كمصروف" else "As Expense"
                                        } else {
                                            if (isArabic) "كدخل" else "As Income"
                                        }
                                    },
                                    color = accent,
                                    fontSize = typo.caption,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = if (isArabic) latest.suggestedTitleAr else latest.suggestedTitleEn,
                                color = colors.textMuted,
                                fontSize = typo.caption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.glassSurface)
                        .clickable(onClick = onOpenSync)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabic) "عرض الكل" else "All",
                        color = colors.adaptiveIndigo,
                        fontSize = typo.caption,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.glassSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isStealth) "••••••" else latest.rawBody,
                        color = colors.textSecondary,
                        fontSize = typo.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (latest.previousBalance != null && latest.extractedBalance != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${formatDzd(latest.previousBalance, strings.currencyCode)} → ${formatDzd(latest.extractedBalance, strings.currencyCode)}",
                                color = colors.adaptiveCyan,
                                fontSize = typo.caption,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = if (isStealth) "••••••" else (if (isExpense) "-" else "+") + formatDzd(latest.amount, strings.currencyCode),
                        color = accent,
                        fontSize = typo.body,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            com.example.ui.components.SmsSuggestionReasonPicker(
                isExpense = isExpense,
                isArabic = isArabic,
                selectedPresetKey = selectedPresetKey,
                onSelectPreset = { preset ->
                    selectedPresetKey = if (selectedPresetKey == preset.key) null else preset.key
                },
                customReasonText = customReasonText,
                onCustomReasonTextChange = { customReasonText = it },
                accent = accent
            )

            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Primary button: Add directly to detected/chosen Income or Expense
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(accent.copy(alpha = 0.2f))
                        .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                        .clickable {
                            val chosenPreset = com.example.ui.components.SmsSuggestionReasonCatalog.findPreset(
                                isExpense = isExpense,
                                key = selectedPresetKey
                            )
                            val resolvedReason = customReasonText.trim().ifBlank {
                                chosenPreset?.localizedLabel(isArabic)
                            }
                            onAccept(
                                latest.id,
                                selectedType,
                                chosenPreset?.categoryId,
                                resolvedReason
                            )
                        }
                        .padding(vertical = 8.dp, horizontal = 8.dp)
                        .testTag("sms_suggestion_accept_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isExpense) {
                            if (isArabic) "إضافة في المصاريف" else "Add to Expense"
                        } else {
                            if (isArabic) "إضافة في الدخل" else "Add to Income"
                        },
                        color = accent,
                        fontSize = typo.bodyXs,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick switch button: toggles Income <-> Expense so user can pick reason/source for either
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(oppositeAccent.copy(alpha = 0.12f))
                        .border(0.8.dp, oppositeAccent.copy(alpha = 0.3f), RoundedCornerShape(11.dp))
                        .clickable { selectedType = oppositeType }
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                        .testTag("sms_suggestion_switch_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isExpense) {
                            if (isArabic) "أو الدخل" else "As Income"
                        } else {
                            if (isArabic) "أو مصروف" else "As Expense"
                        },
                        color = oppositeAccent,
                        fontSize = typo.caption,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Explicit Dismiss / Ignore button
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.glassSurface)
                        .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(11.dp))
                        .clickable { onDismiss(latest.id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("sms_suggestion_dismiss_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isArabic) "تجاهل" else "Dismiss",
                        color = colors.textMuted,
                        fontSize = typo.bodyXs,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CcpBalanceCard(
    userSettings: UserSettings,
    pendingCount: Int,
    isStealth: Boolean,
    strings: StringsBundle,
    colors: LiquidGlassColors,
    onOpenBaridiMobSync: () -> Unit
) {
    val isArabic = strings is ArabicStrings
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    val hasBalance = userSettings.latestSmsBalanceUpdatedAt > 0L || userSettings.latestSmsBalanceAmount >= 0.0
    val isNegativeBalance = hasBalance && userSettings.latestSmsBalanceAmount < 0.0
    val waitingGold = if (colors.isDark) Color(0xFFFACC15) else colors.adaptiveAmber
    val balanceAccentColor = when {
        isNegativeBalance -> colors.adaptiveRose
        hasBalance -> colors.adaptiveEmerald
        else -> waitingGold
    }
    val hasBaseline = userSettings.smsSyncBaselineTimestampMillis > 0L

    val posteGold = Color(0xFFFACC15)
    val posteNavy = Color(0xFF1E3A8A)

    val updatedText = remember(userSettings.latestSmsBalanceUpdatedAt, isArabic) {
        if (userSettings.latestSmsBalanceUpdatedAt > 0L) {
            SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.getDefault())
                .format(Date(userSettings.latestSmsBalanceUpdatedAt))
        } else ""
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_ccp_balance_card"),
        backgroundColor = colors.glassCard,
        borderColor = if (colors.isDark) posteGold.copy(alpha = 0.45f) else colors.adaptiveAmber.copy(alpha = 0.42f),
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg,
        onClick = onOpenBaridiMobSync
    ) {
        if (!colors.isNeumorphic) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val isRtl = layoutDirection == LayoutDirection.Rtl
                val glowCenter = Offset(if (isRtl) size.width * 0.15f else size.width * 0.85f, size.height * 0.25f)
                val glowRadius = size.maxDimension * 0.52f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            posteGold.copy(alpha = 0.16f),
                            posteNavy.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    center = glowCenter,
                    radius = glowRadius
                )
            }
        }

        Column(modifier = Modifier.padding(dimens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(posteGold, Color(0xFFD97706))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalanceWallet,
                        contentDescription = if (isArabic) "رصيد بريد الجزائر" else "Alg Post Balance",
                        tint = Color(0xFF0B1F3A),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(dimens.spacingMd))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isArabic) "رصيد بريد الجزائر" else "Alg Post Balance",
                            color = colors.textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = typo.titleSm,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(balanceAccentColor)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isArabic) {
                            "بريدي موب • رادار الضرائب والأرصدة"
                        } else {
                            "BaridiMob SMS & Tax Radar • ALG Poste"
                        },
                        color = colors.textMuted,
                        fontSize = typo.caption,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.glassSurface.copy(alpha = 0.72f))
                    .border(
                        width = 0.8.dp,
                        color = if (hasBalance) balanceAccentColor.copy(alpha = 0.34f) else colors.glassBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "الرصيد الحالي في الحساب البريدي" else "Current ALG Poste Balance",
                        color = colors.textSecondary,
                        fontSize = typo.caption,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (hasBalance) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = formatDzdAmount(
                                    amount = userSettings.latestSmsBalanceAmount,
                                    currencyText = strings.currencyCode,
                                    isStealth = isStealth
                                ),
                                color = balanceAccentColor,
                                fontSize = typo.titleLg,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = if (isArabic) "--- ${strings.currencyCode} • في انتظار رسالة أو اضغط للفتح" else "--- ${strings.currencyCode} • Waiting for SMS",
                            color = waitingGold,
                            fontSize = typo.body,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = if (isArabic) "فتح تفاصيل بريدي موب" else "Open BaridiMob Sync",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (pendingCount > 0 || hasBaseline) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pendingCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.adaptiveIndigo.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isArabic) "$pendingCount رسائل جديدة" else "$pendingCount new SMS",
                                color = colors.adaptiveIndigo,
                                fontSize = typo.caption,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    if (hasBaseline) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.adaptiveCyan.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.HistoryToggleOff,
                                contentDescription = null,
                                tint = colors.adaptiveCyan,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isArabic) "عدّ من الصفر" else "From 0",
                                color = colors.adaptiveCyan,
                                fontSize = typo.caption,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (hasBalance && updatedText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.example.ui.i18n.isolateLtr(updatedText),
                        color = colors.adaptiveCyan,
                        fontSize = typo.caption,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
