package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategories
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver
import kotlin.math.roundToLong

/**
 * Effortless inline Transfer Studio: Deposit to Savings, Withdraw to Available, or Spend directly.
 * Eliminates multi-step dialogs by combining mode selector, live Before->After preview, quick presets,
 * percentage slider, and numeric entry right on the main Saving workspace.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstantSavingsTransferStudio(
    availableBalance: Double,
    savingsBalance: Double,
    isArabic: Boolean,
    isStealth: Boolean,
    onDeposit: (amount: Double, fromExternal: Boolean) -> Unit,
    onWithdraw: (Double) -> Unit,
    onSpend: (amount: Double, title: String, category: String, note: String) -> Unit,
    initialMode: SavingsTransferMode = SavingsTransferMode.DEPOSIT,
    containerBackgroundColor: Color? = null,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val studioBg = containerBackgroundColor ?: colors.glassCard

    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }
    var depositFromExternal by remember(initialMode) { mutableStateOf(false) }
    var amountInput by remember { mutableStateOf("") }
    var spendTitle by remember { mutableStateOf("") }
    var spendCategory by remember { mutableStateOf("shopping") }
    var spendNote by remember { mutableStateOf("") }

    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
    val categories = remember { ExpenseCategories.getExpenseCategories() }

    val modeColor by animateColorAsState(
        targetValue = when {
            activeMode == SavingsTransferMode.DEPOSIT && depositFromExternal -> colors.adaptiveCyan
            activeMode == SavingsTransferMode.DEPOSIT -> colors.successColor
            activeMode == SavingsTransferMode.WITHDRAW -> colors.warningColor
            else -> colors.errorColor
        },
        animationSpec = tween(260),
        label = "transfer_mode_color"
    )

    // Source balance for percentage & slider calculations (disabled for outside-wallet deposits)
    val sourceMax = when {
        activeMode == SavingsTransferMode.DEPOSIT && depositFromExternal -> 0.0
        activeMode == SavingsTransferMode.DEPOSIT -> availableBalance.coerceAtLeast(0.0)
        else -> savingsBalance.coerceAtLeast(0.0)
    }

    val sliderFraction = if (sourceMax > 0.0) {
        (parsedAmount / sourceMax).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val exceedsSavings = (activeMode == SavingsTransferMode.WITHDRAW || activeMode == SavingsTransferMode.SPEND) &&
        parsedAmount > savingsBalance
    val canConfirm = parsedAmount > 0.0 && !exceedsSavings

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("instant_savings_transfer_studio"),
        shape = RoundedCornerShape(dimens.cornerRadiusXl),
        backgroundColor = studioBg,
        cornerRadius = dimens.cornerRadiusXl,
        borderColor = modeColor.copy(alpha = 0.28f)
    ) {
        Column(modifier = Modifier.padding(dimens.cardPadding)) {
            // Section Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(modeColor.copy(alpha = 0.16f).solidOver(colors.glassSurface)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = modeColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(dimens.spacingSm))
                    Column {
                        Text(
                            text = if (isArabic) "التحويل السريع" else "Quick Transfer",
                            color = colors.textPrimary,
                            fontSize = typo.titleSm,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            text = when {
                                activeMode == SavingsTransferMode.DEPOSIT && depositFromExternal ->
                                    if (isArabic) "من خارج المحفظة ➜ محفظة الادخار" else "Outside Wallet ➜ Savings Vault"
                                activeMode == SavingsTransferMode.DEPOSIT ->
                                    if (isArabic) "من المتاح إلى محفظة الادخار" else "Available ➜ Savings Vault"
                                activeMode == SavingsTransferMode.WITHDRAW ->
                                    if (isArabic) "من الادخار إلى الرصيد المتاح" else "Savings Vault ➜ Available"
                                else ->
                                    if (isArabic) "صرف وتسجيل مباشر كمصروف" else "Pay & log directly to Expenses"
                            },
                            color = colors.textMuted,
                            fontSize = typo.caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "إغلاق" else "Close",
                            tint = colors.textMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(dimens.spacingMd))

            // 3-Mode Tactile Segmented Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(dimens.cornerRadiusMd))
                    .background(colors.glassSurface)
                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(dimens.cornerRadiusMd))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransferModeSegmentTab(
                    label = if (isArabic) "إيداع" else "Deposit",
                    icon = Icons.Default.ArrowDownward,
                    selected = activeMode == SavingsTransferMode.DEPOSIT,
                    accent = colors.successColor,
                    onClick = {
                        activeMode = SavingsTransferMode.DEPOSIT
                        amountInput = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("savings_deposit_tab")
                )
                TransferModeSegmentTab(
                    label = if (isArabic) "سحب" else "Withdraw",
                    icon = Icons.Default.ArrowUpward,
                    selected = activeMode == SavingsTransferMode.WITHDRAW,
                    accent = colors.warningColor,
                    onClick = {
                        activeMode = SavingsTransferMode.WITHDRAW
                        amountInput = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("savings_withdraw_tab")
                )
                TransferModeSegmentTab(
                    label = if (isArabic) "صرف" else "Spend",
                    icon = Icons.Default.CreditCard,
                    selected = activeMode == SavingsTransferMode.SPEND,
                    accent = colors.errorColor,
                    onClick = {
                        activeMode = SavingsTransferMode.SPEND
                        amountInput = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("savings_spend_tab")
                )
            }

            // Deposit Source Selector (From Wallet Balance vs Outside Wallet)
            AnimatedVisibility(
                visible = activeMode == SavingsTransferMode.DEPOSIT,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
            ) {
                Column(modifier = Modifier.padding(top = dimens.spacingSm)) {
                    Text(
                        text = if (isArabic) "مصدر الإيداع" else "Deposit Source",
                        color = colors.textMuted,
                        fontSize = typo.caption,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(dimens.cornerRadiusMd))
                            .background(colors.glassSurface)
                            .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(dimens.cornerRadiusMd))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TransferModeSegmentTab(
                            label = if (isArabic) "من المحفظة" else "From Wallet",
                            icon = Icons.Default.AccountBalanceWallet,
                            selected = !depositFromExternal,
                            accent = colors.successColor,
                            onClick = { depositFromExternal = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("savings_deposit_source_wallet")
                        )
                        TransferModeSegmentTab(
                            label = if (isArabic) "من خارج المحفظة" else "Outside Wallet",
                            icon = Icons.Default.Public,
                            selected = depositFromExternal,
                            accent = colors.adaptiveCyan,
                            onClick = { depositFromExternal = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("savings_deposit_source_external")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(dimens.spacingMd))

            // Live Before -> After Flow Preview Bridge
            TransferFlowPreviewStrip(
                mode = activeMode,
                fromExternal = activeMode == SavingsTransferMode.DEPOSIT && depositFromExternal,
                availableBalance = availableBalance,
                savingsBalance = savingsBalance,
                transferAmount = parsedAmount,
                currencyCode = strings.currencyCode,
                isArabic = isArabic,
                isStealth = isStealth,
                accentColor = modeColor
            )

            Spacer(modifier = Modifier.height(dimens.spacingMd))

            // Amount Input Field with Clear Action
            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { ch -> ch.isDigit() || ch == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        amountInput = filtered
                    }
                },
                label = {
                    Text(
                        text = if (isArabic) "المبلغ (${strings.currencyCode})" else "Amount (${strings.currencyCode})",
                        fontSize = typo.bodySm
                    )
                },
                placeholder = {
                    Text(
                        text = "0",
                        color = colors.textMuted,
                        fontSize = typo.titleSm
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    fontSize = typo.title,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum",
                    textDirection = TextDirection.Ltr
                ),
                trailingIcon = {
                    if (amountInput.isNotEmpty()) {
                        IconButton(
                            onClick = { amountInput = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isArabic) "مسح" else "Clear",
                                tint = colors.textMuted
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("savings_amount_input"),
                shape = RoundedCornerShape(dimens.cornerRadiusMd),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    focusedBorderColor = modeColor,
                    unfocusedBorderColor = colors.glassBorderSubtle,
                    focusedLabelColor = modeColor,
                    unfocusedLabelColor = colors.textMuted
                )
            )

            // Interactive Slider + Quick Percentage Pills when sourceMax > 0
            if (sourceMax > 0.0) {
                Spacer(modifier = Modifier.height(dimens.spacingSm))

                Slider(
                    value = sliderFraction,
                    onValueChange = { fraction ->
                        val step = 100.0
                        val raw = sourceMax * fraction
                        val snapped = if (fraction >= 0.99f) {
                            sourceMax
                        } else {
                            ((raw / step).roundToLong() * step).coerceIn(0.0, sourceMax)
                        }
                        amountInput = if (snapped <= 0.0) "" else snapped.toLong().toString()
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = modeColor,
                        activeTrackColor = modeColor,
                        inactiveTrackColor = colors.glassBorderSubtle
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(dimens.spacingXs + 2.dp)
                ) {
                    listOf(0.10, 0.25, 0.50, 1.0).forEach { pct ->
                        val pctLabel = if (pct == 1.0) {
                            if (isArabic) "الكل" else "All"
                        } else {
                            if (isArabic) isolateLtr("${(pct * 100).toInt()}٪") else "${(pct * 100).toInt()}%"
                        }
                        val targetAmt = (sourceMax * pct).toLong()
                        val isSelected = targetAmt > 0 && parsedAmount.toLong() == targetAmt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                                .background(if (isSelected) modeColor.copy(alpha = 0.20f).solidOver(colors.glassSurface) else colors.glassSurface)
                                .border(
                                    1.dp,
                                    if (isSelected) modeColor else colors.glassBorderSubtle,
                                    RoundedCornerShape(dimens.cornerRadiusSm)
                                )
                                .clickable {
                                    if (targetAmt > 0) amountInput = targetAmt.toString()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = pctLabel,
                                color = if (isSelected) modeColor else colors.textSecondary,
                                fontSize = typo.bodyXs,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(dimens.spacingSm))

            // Quick-Add DZD Preset Chips (cumulative taps for effortless amount building)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingXs + 2.dp)
            ) {
                val quickSteps = listOf(1000.0, 2000.0, 5000.0, 10000.0, 20000.0)
                quickSteps.forEach { step ->
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                            .background(colors.glassSurface)
                            .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(dimens.cornerRadiusSm))
                            .clickable {
                                val next = parsedAmount + step
                                val capped = if (activeMode != SavingsTransferMode.DEPOSIT && savingsBalance > 0.0) {
                                    next.coerceAtMost(savingsBalance)
                                } else {
                                    next
                                }
                                amountInput = capped.toLong().toString()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = isolateLtr("+${formatDzdAmount(step)}"),
                            color = modeColor,
                            fontSize = typo.bodyXs,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1
                        )
                    }
                }
            }

            // Expandable Spend Details when Spend mode is active
            AnimatedVisibility(
                visible = activeMode == SavingsTransferMode.SPEND,
                enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                Column(modifier = Modifier.padding(top = dimens.spacingMd)) {
                    OutlinedTextField(
                        value = spendTitle,
                        onValueChange = { spendTitle = it },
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
                                    .clickable { spendCategory = cat.id }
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
                        onValueChange = { spendNote = it },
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

            // Inline Validation or Advisory Hint
            if (exceedsSavings) {
                Spacer(modifier = Modifier.height(dimens.spacingSm))
                Text(
                    text = if (isArabic) {
                        "رصيد الادخار الحالي (${isolateLtr("${formatDzdAmount(savingsBalance)} ${strings.currencyCode}")}) لا يكفي لهذا المبلغ."
                    } else {
                        "Current savings balance (${formatDzdAmount(savingsBalance)} ${strings.currencyCode}) is insufficient."
                    },
                    color = colors.adaptiveRose,
                    fontSize = typo.bodyXs,
                    fontWeight = FontWeight.Medium
                )
            } else if (activeMode == SavingsTransferMode.DEPOSIT && depositFromExternal) {
                Spacer(modifier = Modifier.height(dimens.spacingSm))
                Text(
                    text = if (isArabic) {
                        "سيُضاف للادخار مباشرة من خارج المحفظة ولن يتأثر رصيدك المتاح أو سجل الدخل (Incomes)."
                    } else {
                        "Added from outside your wallet — your available balance and Income ledger will remain unchanged."
                    },
                    color = colors.adaptiveCyan,
                    fontSize = typo.bodyXs,
                    fontWeight = FontWeight.Medium
                )
            } else if (activeMode == SavingsTransferMode.DEPOSIT && parsedAmount > availableBalance && availableBalance > 0) {
                Spacer(modifier = Modifier.height(dimens.spacingSm))
                Text(
                    text = if (isArabic) {
                        "ملاحظة: المبلغ أكبر من الرصيد المتاح الحالي (${isolateLtr("${formatDzdAmount(availableBalance)} ${strings.currencyCode}")})."
                    } else {
                        "Note: Amount exceeds current available balance (${formatDzdAmount(availableBalance)} ${strings.currencyCode})."
                    },
                    color = colors.adaptiveAmber,
                    fontSize = typo.bodyXs,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(dimens.spacingMd))

            // Primary Confirm Button (minimum 50dp touch height)
            val confirmLabel = when {
                parsedAmount <= 0.0 -> when {
                    activeMode == SavingsTransferMode.DEPOSIT && depositFromExternal ->
                        if (isArabic) "أدخل مبلغ الإيداع الخارجي" else "Enter External Deposit"
                    activeMode == SavingsTransferMode.DEPOSIT ->
                        if (isArabic) "أدخل مبلغ الإيداع" else "Enter Deposit Amount"
                    activeMode == SavingsTransferMode.WITHDRAW ->
                        if (isArabic) "أدخل مبلغ السحب" else "Enter Withdraw Amount"
                    else ->
                        if (isArabic) "أدخل مبلغ الصرف" else "Enter Spend Amount"
                }
                else -> {
                    val amtText = isolateLtr("${formatDzdAmount(parsedAmount)} ${strings.currencyCode}")
                    when {
                        activeMode == SavingsTransferMode.DEPOSIT && depositFromExternal ->
                            if (isArabic) "إيداع خارجي $amtText للادخار" else "External Deposit $amtText"
                        activeMode == SavingsTransferMode.DEPOSIT ->
                            if (isArabic) "تحويل $amtText للادخار" else "Deposit $amtText to Savings"
                        activeMode == SavingsTransferMode.WITHDRAW ->
                            if (isArabic) "سحب $amtText للمتاح" else "Withdraw $amtText to Available"
                        else ->
                            if (isArabic) "صرف $amtText من الادخار" else "Spend $amtText from Savings"
                    }
                }
            }

            val buttonContainerColor = if (canConfirm) modeColor else colors.glassSurface
            val buttonContentColor = if (canConfirm) modeColor.contrastInk() else colors.textMuted

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(RoundedCornerShape(dimens.cornerRadiusMd))
                    .background(buttonContainerColor)
                    .then(
                        if (!canConfirm) {
                            Modifier.border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(dimens.cornerRadiusMd))
                        } else Modifier
                    )
                    .clickable(enabled = canConfirm) {
                        when (activeMode) {
                            SavingsTransferMode.DEPOSIT -> onDeposit(parsedAmount, depositFromExternal)
                            SavingsTransferMode.WITHDRAW -> onWithdraw(parsedAmount)
                            SavingsTransferMode.SPEND -> {
                                val resolvedTitle = spendTitle.ifBlank { strings.categoryName(spendCategory) }
                                onSpend(parsedAmount, resolvedTitle, spendCategory, spendNote)
                                spendTitle = ""
                                spendNote = ""
                            }
                        }
                        amountInput = ""
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("savings_confirm_transfer_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = buttonContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = confirmLabel,
                        color = buttonContentColor,
                        fontSize = typo.bodyLg,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TransferModeSegmentTab(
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
private fun TransferFlowPreviewStrip(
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
