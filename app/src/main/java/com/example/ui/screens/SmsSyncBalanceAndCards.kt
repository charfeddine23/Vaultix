package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TransactionType
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsSuggestionEntry
import com.example.ui.components.GlassCard
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.SmsSuggestionReasonCatalog
import com.example.ui.components.SmsSuggestionReasonPicker
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import kotlin.math.abs

@Composable
internal fun AddTransactionFromBalanceLogDialog(
    snapshot: SmsBalanceSnapshot,
    effectiveDelta: Double?,
    currency: String,
    isArabic: Boolean,
    isStealth: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (TransactionType, String?, String?) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val typo = LocalAdaptiveTypography.current

    val amount = remember(snapshot, effectiveDelta) {
        when {
            snapshot.hasTransaction && snapshot.transactionAmount > 0.0 -> snapshot.transactionAmount
            effectiveDelta != null && abs(effectiveDelta) > 0.005 -> abs(effectiveDelta)
            else -> 0.0
        }
    }
    val initialType = remember(snapshot, effectiveDelta) {
        when {
            snapshot.hasTransaction -> if (snapshot.isExpense) TransactionType.EXPENSE else TransactionType.INCOME
            effectiveDelta != null -> if (effectiveDelta < 0.0) TransactionType.EXPENSE else TransactionType.INCOME
            else -> TransactionType.EXPENSE
        }
    }
    var selectedType by remember(snapshot.id, initialType) { mutableStateOf(initialType) }
    val isExpense = selectedType == TransactionType.EXPENSE
    val accent = if (isExpense) colors.adaptiveRose else colors.adaptiveEmerald
    var selectedPresetKey by remember(snapshot.id, selectedType) {
        mutableStateOf(
            SmsSuggestionReasonCatalog.defaultPresetKey(
                isExpense = isExpense,
                suggestedCategory = if (isExpense) "other" else "transfer"
            )
        )
    }
    var customReasonText by remember(snapshot.id, selectedType) { mutableStateOf("") }

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        useFallbackScrim = false
    ) {
        ProvideFullBlurDialogSurface {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            SafeCenteredDialogBackdrop(
                onDismiss = onDismiss,
                horizontalPadding = 20.dp,
                verticalPadding = 16.dp,
                maxWidth = 440.dp
            ) { _ ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.glassCard,
                    borderColor = accent.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(24.dp),
                    cornerRadius = 24.dp,
                    breathingGlow = false
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "إضافة العملية يدوياً" else "Add To Ledger",
                                    color = colors.textPrimary,
                                    fontSize = typo.bodyLg,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = isolateLtr(formatDate(snapshot.timestampMillis, isArabic)),
                                    color = colors.textMuted,
                                    fontSize = typo.bodyXs
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_balance_log_add_dialog_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isArabic) "إغلاق" else "Close",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .border(0.8.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isExpense) {
                                        if (isArabic) "مصروف" else "Expense"
                                    } else {
                                        if (isArabic) "دخل" else "Income"
                                    },
                                    color = accent,
                                    fontSize = typo.bodySm,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = isolateLtr(
                                        (if (isExpense) "-" else "+") + formatDzdAmount(amount, currency, isStealth)
                                    ),
                                    color = accent,
                                    fontSize = typo.bodyLg,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }

                        SmsSuggestionReasonPicker(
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassSurface)
                                    .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedType = if (isExpense) {
                                            TransactionType.INCOME
                                        } else {
                                            TransactionType.EXPENSE
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isExpense) {
                                            if (isArabic) "كدخل" else "Income"
                                        } else {
                                            if (isArabic) "كمصروف" else "Expense"
                                        },
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.20f))
                                    .border(0.9.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        val chosenPreset = SmsSuggestionReasonCatalog.findPreset(
                                            isExpense = isExpense,
                                            key = selectedPresetKey
                                        )
                                        val resolvedReason = customReasonText.trim().ifBlank {
                                            chosenPreset?.localizedLabel(isArabic)
                                        }
                                        onConfirm(
                                            selectedType,
                                            chosenPreset?.categoryId,
                                            resolvedReason
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("confirm_balance_log_add_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AddCircle,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isExpense) {
                                            if (isArabic) "إضافة في المصاريف" else "Add Expense"
                                        } else {
                                            if (isArabic) "إضافة في الدخل" else "Add Income"
                                        },
                                        color = accent,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
}

@Composable
internal fun SectionActionHeader(
    title: String,
    actionLabel: String,
    actionColor: Color,
    onActionClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val typo = LocalAdaptiveTypography.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = typo.bodyLg,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(actionColor.copy(alpha = 0.13f))
                .clickable(onClick = onActionClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actionLabel,
                color = actionColor,
                fontSize = typo.bodyXs,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SmsSuggestionCard(
    suggestion: SmsSuggestionEntry,
    isArabic: Boolean,
    onAccept: (TransactionType, String?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    var selectedType by remember(suggestion.id, suggestion.isExpense) {
        mutableStateOf(suggestion.transactionType)
    }
    var selectedPresetKey by remember(suggestion.id, selectedType) {
        mutableStateOf(
            SmsSuggestionReasonCatalog.defaultPresetKey(
                isExpense = selectedType == TransactionType.EXPENSE,
                suggestedCategory = if (selectedType == suggestion.transactionType) {
                    suggestion.suggestedCategory
                } else {
                    if (selectedType == TransactionType.EXPENSE) "other" else "transfer"
                }
            )
        )
    }
    var customReasonText by remember(suggestion.id, selectedType) { mutableStateOf("") }
    var showRawText by remember(suggestion.id) { mutableStateOf(false) }

    val isExpense = selectedType == TransactionType.EXPENSE
    val accent = if (isExpense) colors.adaptiveRose else colors.adaptiveEmerald

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sms_suggestion_card"),
        backgroundColor = colors.glassCard,
        borderColor = accent.copy(alpha = 0.38f),
        shape = RoundedCornerShape(20.dp),
        cornerRadius = 20.dp,
        breathingGlow = false
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExpense) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) suggestion.suggestedTitleAr else suggestion.suggestedTitleEn,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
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
                                text = if (selectedType == suggestion.transactionType) {
                                    if (isExpense) {
                                        if (isArabic) "تصنيف تلقائي: مصروف (سحب)" else "Auto: Expense (Withdrawal)"
                                    } else {
                                        if (isArabic) "تصنيف تلقائي: دخل (رصيد وارد)" else "Auto: Income (Credit)"
                                    }
                                } else {
                                    if (isExpense) {
                                        if (isArabic) "كمصروف" else "As Expense"
                                    } else {
                                        if (isArabic) "كدخل" else "As Income"
                                    }
                                },
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "${suggestion.sender} • ${isolateLtr(formatDate(suggestion.receivedAtMillis, isArabic))}",
                            color = colors.textMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = (if (isExpense) "-" else "+") + formatDzd(suggestion.amount),
                            color = accent,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    if (suggestion.extractedBalance != null) {
                        Text(
                            text = if (isArabic) "رصيد: ${isolateLtr(formatDzd(suggestion.extractedBalance))}"
                            else "Bal: ${formatDzd(suggestion.extractedBalance)}",
                            color = colors.textMuted,
                            fontSize = 10.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (isArabic) "تجاهل" else "Dismiss",
                        tint = colors.textMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Optional discreet toggle for raw SMS body (clean by default!)
            if (suggestion.rawBody.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (showRawText) {
                        if (isArabic) "إخفاء نص الرسالة ▲" else "Hide SMS text ▲"
                    } else {
                        if (isArabic) "عرض نص الرسالة ▼" else "Show SMS text ▼"
                    },
                    color = colors.textMuted,
                    fontSize = 10.5.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showRawText = !showRawText }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                )
                AnimatedVisibility(visible = showRawText) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = suggestion.rawBody,
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassSurface)
                                .padding(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            SmsSuggestionReasonPicker(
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

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.glassSurface)
                        .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                        .clickable {
                            selectedType = if (selectedType == TransactionType.EXPENSE) {
                                TransactionType.INCOME
                            } else {
                                TransactionType.EXPENSE
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isExpense) {
                                if (isArabic) "كدخل" else "Income"
                            } else {
                                if (isArabic) "كمصروف" else "Expense"
                            },
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.20f))
                        .border(0.9.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable {
                            val chosenPreset = SmsSuggestionReasonCatalog.findPreset(
                                isExpense = isExpense,
                                key = selectedPresetKey
                            )
                            val resolvedReason = customReasonText.trim().ifBlank {
                                chosenPreset?.localizedLabel(isArabic)
                            }
                            onAccept(
                                selectedType,
                                chosenPreset?.categoryId,
                                resolvedReason
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("accept_sms_suggestion_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isExpense) {
                                if (isArabic) "إضافة في المصاريف" else "Add Expense"
                            } else {
                                if (isArabic) "إضافة في الدخل" else "Add Income"
                            },
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AutoAddTaxesPreferenceCard(
    enabled: Boolean,
    baselineMillis: Long,
    isArabic: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("baridimob_auto_add_taxes_card"),
        backgroundColor = colors.glassCard,
        borderColor = if (enabled) colors.adaptiveEmerald.copy(alpha = 0.45f) else colors.glassBorderSubtle,
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg,
        breathingGlow = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(!enabled) }
                .padding(horizontal = dimens.cardPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            if (enabled) colors.adaptiveEmerald.copy(alpha = 0.16f)
                            else colors.adaptiveAmber.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = if (enabled) colors.adaptiveEmerald else colors.adaptiveAmber,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "إضافة الضرائب تلقائياً"
                        else "Auto Add Taxes",
                        color = colors.textPrimary,
                        fontSize = typo.bodyLg,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            enabled && baselineMillis > 0L -> if (isArabic) {
                                "مفعّل منذ ${formatDate(baselineMillis, true)} • تُضاف المستقبلية فقط (بدون السابقة)"
                            } else {
                                "Active since ${formatDate(baselineMillis, false)} • Future taxes only (past skipped)"
                            }
                            enabled -> if (isArabic) {
                                "مفعّل • تُضاف الضرائب المستقبلية فقط إلى المصاريف"
                            } else {
                                "Enabled • Only future taxes are logged to Expenses"
                            }
                            else -> if (isArabic) {
                                "معطّل • عند التفعيل تُسجّل الضرائب المستقبلية فقط"
                            } else {
                                "Disabled • Enabling auto-logs future taxes only"
                            }
                        },
                        color = colors.textMuted,
                        fontSize = typo.bodyXs
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("baridimob_auto_add_taxes_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = if (colors.isDark) colors.adaptiveEmerald else Color.White,
                    checkedTrackColor = if (colors.isDark) colors.adaptiveEmerald.copy(alpha = 0.35f) else colors.adaptiveEmerald,
                    uncheckedThumbColor = colors.textMuted,
                    uncheckedTrackColor = colors.glassSurface
                )
            )
        }
    }
}
