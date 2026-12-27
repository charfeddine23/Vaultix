package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import com.example.ui.components.edgeFadeVerticalContentPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.DebtEntity
import com.example.data.ExpenseCategories
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.sms.AlgPosteSmsInboxScanner
import com.example.sms.SmsSuggestionEntry
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.AuraSwipeableActionContainer
import com.example.ui.components.TransactionDetailsDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.QuickActionButton
import com.example.ui.components.TotalBalanceVaultCard
import com.example.ui.components.hubDisplayFont
import com.example.ui.components.rememberAuraPalette
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.StringsBundle
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.DebtBtnGradient
import com.example.ui.theme.ExpenseBtnGradient
import com.example.ui.theme.IncomeBtnGradient
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.viewmodel.FinancialSummary

@Composable
fun DashboardScreen(
    summary: FinancialSummary,
    transactions: List<TransactionEntity>,
    debts: List<DebtEntity> = emptyList(),
    userSettings: UserSettings,
    pendingSmsSuggestions: List<SmsSuggestionEntry> = emptyList(),
    onAddIncomeClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onAddDebtClick: () -> Unit,
    onAddTransactionClick: () -> Unit = {},
    onSeeAllClick: () -> Unit,
    onOpenSalaryScheduler: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onLockToVault: (Double) -> Unit = {},
    onUnlockFromVault: (Double) -> Unit = {},
    onAcceptSmsSuggestion: (String, TransactionType?, String?, String?) -> Unit = { _, _, _, _ -> },
    onDismissSmsSuggestion: (String) -> Unit = {},
    onOpenBaridiMobSync: () -> Unit = {},
    onRefreshCcpBalanceFromSms: (showFeedback: Boolean) -> Unit = {},
    onUpdateTransaction: (TransactionEntity) -> Unit = {},
    onRestoreTransaction: (TransactionEntity) -> Unit = {},
    goldValueDzd: Double = 0.0,
    cryptoDzdApprox: Double = 0.0,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val isStealth = LocalStealthMode.current
    val layoutInfo = LocalAdaptiveLayoutInfo.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val context = LocalContext.current

    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var viewingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var openedSwipeTxId by remember { mutableStateOf<Long?>(null) }

    BackHandler(enabled = openedSwipeTxId != null) {
        openedSwipeTxId = null
    }

    // Auto-read latest Alg Post balance from ALG Poste / BaridiMob SMS once on dashboard load if permission is granted
    LaunchedEffect(Unit) {
        if (AlgPosteSmsInboxScanner.hasSmsPermissions(context)) {
            onRefreshCcpBalanceFromSms(false)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (layoutInfo.columns >= 2) {
            // Multi-column adaptive layout for Tablets, Foldables & Large screens
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = dimens.screenPaddingH),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingLg)
            ) {
                // Left Column (Financial Health, Scheduler, Quick Actions, Debt overview)
                LazyColumn(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    contentPadding = edgeFadeVerticalContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                    if (pendingSmsSuggestions.isNotEmpty()) {
                        item {
                            BaridiMobSmsSuggestionBanner(
                                suggestions = pendingSmsSuggestions,
                                strings = strings,
                                colors = colors,
                                onAccept = { id, type, cat, reason -> onAcceptSmsSuggestion(id, type, cat, reason) },
                                onDismiss = onDismissSmsSuggestion,
                                onOpenSync = onOpenBaridiMobSync
                            )
                        }
                    }

                    item {
                        TotalBalanceVaultCard(
                            summary = summary,
                            userSettings = userSettings,
                            onLockToVault = onLockToVault,
                            onUnlockFromVault = onUnlockFromVault,
                            onOpenSalaryScheduler = onOpenSalaryScheduler
                        )
                    }

                    item {
                        CcpBalanceCard(
                            userSettings = userSettings,
                            pendingCount = pendingSmsSuggestions.size,
                            isStealth = isStealth,
                            strings = strings,
                            colors = colors,
                            onOpenBaridiMobSync = onOpenBaridiMobSync
                        )
                    }

                    item {
                        QuickActionsRow(
                            strings = strings,
                            onAddIncomeClick = onAddIncomeClick,
                            onAddExpenseClick = onAddExpenseClick,
                            onAddDebtClick = onAddDebtClick
                        )
                    }

                    if (summary.pendingDebtsOwedByMe > 0 || summary.pendingDebtsOwedToMe > 0) {
                        item {
                            ActiveDebtsBanner(
                                summary = summary,
                                strings = strings,
                                colors = colors
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(dimens.spacingXl)) }
                }

                // Right Column (Activity Stream & Recent Transactions)
                LazyColumn(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                    contentPadding = edgeFadeVerticalContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                    item {
                        RecentTransactionsHeader(
                            strings = strings,
                            colors = colors,
                            onSeeAllClick = onSeeAllClick
                        )
                    }

                    val recentList = transactions.take(10)
                    if (recentList.isEmpty()) {
                        item {
                            LiquidEmptyStateCard(
                                title = strings.emptyTransactionsTitle,
                                description = strings.emptyTransactionsDesc,
                                icon = Icons.Default.Receipt,
                                iconColor = colors.adaptiveCyan,
                                actionText = strings.addFirstTransaction,
                                onActionClick = onAddTransactionClick
                            )
                        }
                    } else {
                        items(recentList, key = { it.id }) { item ->
                            TransactionRowItem(
                                transaction = item,
                                currencyCode = strings.currencyCode,
                                onDelete = {
                                    openedSwipeTxId = null
                                    deletingTransaction = item
                                },
                                onClick = {
                                    if (openedSwipeTxId != null) openedSwipeTxId = null
                                    else viewingTransaction = item
                                },
                                onEdit = {
                                    openedSwipeTxId = null
                                    editingTransaction = item
                                },
                                isOpened = openedSwipeTxId == item.id,
                                onRevealChange = { opened ->
                                    openedSwipeTxId = if (opened) item.id else if (openedSwipeTxId == item.id) null else openedSwipeTxId
                                }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(dimens.spacingXl)) }
                }
            }
        } else {
            // Single-column smooth vertical flow for Phones (sw < 600dp portrait)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = dimens.screenPaddingH),
                contentPadding = edgeFadeVerticalContentPadding(),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
            ) {
                item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                if (pendingSmsSuggestions.isNotEmpty()) {
                    item {
                        BaridiMobSmsSuggestionBanner(
                            suggestions = pendingSmsSuggestions,
                            strings = strings,
                            colors = colors,
                            onAccept = { id, type, cat, reason -> onAcceptSmsSuggestion(id, type, cat, reason) },
                            onDismiss = onDismissSmsSuggestion,
                            onOpenSync = onOpenBaridiMobSync
                        )
                    }
                }

                item {
                    TotalBalanceVaultCard(
                        summary = summary,
                        userSettings = userSettings,
                        onLockToVault = onLockToVault,
                        onUnlockFromVault = onUnlockFromVault,
                        onOpenSalaryScheduler = onOpenSalaryScheduler
                    )
                }

                item {
                    CcpBalanceCard(
                        userSettings = userSettings,
                        pendingCount = pendingSmsSuggestions.size,
                        isStealth = isStealth,
                        strings = strings,
                        colors = colors,
                        onOpenBaridiMobSync = onOpenBaridiMobSync
                    )
                }

                item {
                    QuickActionsRow(
                        strings = strings,
                        onAddIncomeClick = onAddIncomeClick,
                        onAddExpenseClick = onAddExpenseClick,
                        onAddDebtClick = onAddDebtClick
                    )
                }

                if (summary.pendingDebtsOwedByMe > 0 || summary.pendingDebtsOwedToMe > 0) {
                    item {
                        ActiveDebtsBanner(
                            summary = summary,
                            strings = strings,
                            colors = colors
                        )
                    }
                }

                item {
                    RecentTransactionsHeader(
                        strings = strings,
                        colors = colors,
                        onSeeAllClick = onSeeAllClick
                    )
                }

                val recentList = transactions.take(6)
                if (recentList.isEmpty()) {
                    item {
                        LiquidEmptyStateCard(
                            title = strings.emptyTransactionsTitle,
                            description = strings.emptyTransactionsDesc,
                            icon = Icons.Default.Receipt,
                            iconColor = colors.adaptiveCyan,
                            actionText = strings.addFirstTransaction,
                            onActionClick = onAddTransactionClick
                        )
                    }
                } else {
                    items(recentList, key = { it.id }) { item ->
                        TransactionRowItem(
                            transaction = item,
                            currencyCode = strings.currencyCode,
                            onDelete = {
                                openedSwipeTxId = null
                                deletingTransaction = item
                            },
                            onClick = {
                                if (openedSwipeTxId != null) openedSwipeTxId = null
                                else viewingTransaction = item
                            },
                            onEdit = {
                                openedSwipeTxId = null
                                editingTransaction = item
                            },
                            isOpened = openedSwipeTxId == item.id,
                            onRevealChange = { opened ->
                                openedSwipeTxId = if (opened) item.id else if (openedSwipeTxId == item.id) null else openedSwipeTxId
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(dimens.spacingXl)) }
            }
        }

        editingTransaction?.let { targetTx ->
            AddTransactionDialog(
                initialType = targetTx.type,
                existingTransaction = targetTx,
                onDismiss = { editingTransaction = null },
                onSave = { _, _, _, _, _, _ -> },
                onUpdate = { updated ->
                    onUpdateTransaction(updated)
                    editingTransaction = null
                }
            )
        }

        viewingTransaction?.let { targetTx ->
            TransactionDetailsDialog(
                transaction = targetTx,
                onDismiss = { viewingTransaction = null }
            )
        }

        deletingTransaction?.let { targetTx ->
            ContextualVaultItemDeleteDialog(
                title = targetTx.title.ifBlank { if (isArabic) "معاملة" else "Transaction" },
                subtitle = isolateLtr(formatDzd(targetTx.amount, strings.currencyCode)),
                preset = null,
                isArabic = isArabic,
                onConfirmDelete = {
                    deletingTransaction = null
                    onDeleteTransaction(targetTx)
                },
                onDismiss = { deletingTransaction = null }
            )
        }
    }
}

@Composable
private fun QuickActionsRow(
    strings: StringsBundle,
    onAddIncomeClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onAddDebtClick: () -> Unit
) {
    val dimens = LocalAdaptiveDimens.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm)
    ) {
        QuickActionButton(
            text = strings.addIncome,
            icon = Icons.Default.Add,
            brush = IncomeBtnGradient,
            borderColor = Color(0x6034D399),
            modifier = Modifier.weight(1f),
            onClick = onAddIncomeClick
        )
        QuickActionButton(
            text = strings.addExpense,
            icon = Icons.Default.Add,
            brush = ExpenseBtnGradient,
            borderColor = Color(0x60FB7185),
            modifier = Modifier.weight(1f),
            onClick = onAddExpenseClick
        )
        QuickActionButton(
            text = strings.addDebt,
            icon = Icons.Default.CreditCard,
            brush = DebtBtnGradient,
            borderColor = Color(0x6038BDF8),
            modifier = Modifier.weight(1f),
            onClick = onAddDebtClick
        )
    }
}

@Composable
private fun ActiveDebtsBanner(
    summary: FinancialSummary,
    strings: StringsBundle,
    colors: LiquidGlassColors
) {
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = colors.glassCard,
        shape = RoundedCornerShape(dimens.cornerRadiusMd)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimens.cardPaddingSmall),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CreditCard,
                    contentDescription = null,
                    tint = colors.adaptiveAmber,
                    modifier = Modifier.size(dimens.iconSizeMd)
                )
                Spacer(modifier = Modifier.width(dimens.spacingSm))
                Text(
                    text = strings.activeDebts,
                    color = colors.textPrimary,
                    fontSize = typo.body,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(dimens.spacingSm))

            val isArabic = strings is ArabicStrings
            Text(
                text = (if (isArabic) "ديون عليّ: " else "I Owe: ") +
                    com.example.ui.i18n.isolateLtr(formatDzd(summary.pendingDebtsOwedByMe, strings.currencyCode)),
                color = colors.adaptiveAmber,
                fontSize = typo.bodySm,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentTransactionsHeader(
    strings: StringsBundle,
    colors: LiquidGlassColors,
    onSeeAllClick: () -> Unit
) {
    val typo = LocalAdaptiveTypography.current
    val isArabic = strings is ArabicStrings
    val font = hubDisplayFont(isArabic)
    val palette = rememberAuraPalette()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = strings.recentTransactions,
            color = palette.textPrimary,
            fontFamily = font,
            fontSize = typo.title,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .clickable { onSeeAllClick() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.seeAll,
                color = palette.accentViolet,
                fontFamily = font,
                fontSize = typo.body,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TransactionRowItem(
    transaction: TransactionEntity,
    currencyCode: String,
    onDelete: () -> Unit,
    onClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    isOpened: Boolean = false,
    onRevealChange: (Boolean) -> Unit = {}
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val palette = rememberAuraPalette()
    val font = hubDisplayFont(isArabic)

    val isIncome = transaction.type == TransactionType.INCOME
    val amountColor = if (isIncome) colors.adaptiveEmerald else colors.adaptiveRose
    val prefix = if (isIncome) "+" else "-"

    val icon: ImageVector = ExpenseCategories.getIcon(transaction.category)

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.cardBackground)
                .border(
                    width = 0.8.dp,
                    color = palette.dividerColor,
                    shape = RoundedCornerShape(18.dp)
                )
                .then(
                    if (onClick != null) {
                        Modifier.clickable {
                            if (isOpened) onRevealChange(false) else onClick()
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isIncome) colors.adaptiveEmerald.copy(alpha = 0.14f)
                        else palette.pillNeutralBg
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isIncome) colors.adaptiveEmerald else palette.accentViolet,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    color = palette.textPrimary,
                    fontFamily = font,
                    fontSize = typo.titleSm,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${strings.categoryName(transaction.category)} • ${isolateLtr(formatDate(transaction.dateMillis, isArabic))}",
                    color = palette.textMuted,
                    fontFamily = font,
                    fontSize = typo.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (transaction.note.isNotBlank()) {
                    Text(
                        text = transaction.note,
                        color = palette.textMuted.copy(alpha = 0.85f),
                        fontFamily = font,
                        fontSize = typo.caption,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = if (LocalStealthMode.current) "••••••" else "$prefix ${formatDzd(transaction.amount, currencyCode)}",
                        color = amountColor,
                        fontFamily = font,
                        fontSize = typo.body,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (transaction.isSalaryCredit) {
                    Text(
                        text = if (isArabic) "إيداع راتب" else "Salary Credit",
                        color = palette.accentViolet,
                        fontFamily = font,
                        fontSize = typo.caption,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
                if (transaction.isPaidFromSavings) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(dimens.cornerRadiusXs))
                            .background(colors.adaptiveAmber.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = null,
                            tint = colors.adaptiveAmber,
                            modifier = Modifier.size(10.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = strings.paidFromSavingsBadge,
                            color = colors.adaptiveAmber,
                            fontFamily = font,
                            fontSize = typo.caption,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (onEdit == null) {
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = strings.delete,
                        tint = colors.textMuted.copy(alpha = 0.6f),
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                }
            }
        }
    }

    if (onEdit != null) {
        AuraSwipeableActionContainer(
            itemKey = transaction.id,
            isOpened = isOpened,
            onRevealChange = onRevealChange,
            onEdit = onEdit,
            onDelete = onDelete,
            editTag = "tx_edit_${transaction.id}",
            deleteTag = "tx_delete_${transaction.id}"
        ) {
            rowContent()
        }
    } else {
        rowContent()
    }
}
