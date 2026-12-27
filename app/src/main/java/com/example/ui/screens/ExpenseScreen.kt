package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExpenseCategories
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.VaultDisplayStateStore
import com.example.ui.components.AddTransactionDialog
import com.example.ui.components.AuraHeroSurfaceCard
import com.example.ui.components.AuraPillTextField
import com.example.ui.components.GlassPill
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.TransactionDetailsDialog
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.components.hubDisplayFont
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.StringsBundle
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.contrastInk

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseScreen(
    transactions: List<TransactionEntity>,
    onAddExpenseClick: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    autoAddTaxesEnabled: Boolean = false,
    autoAddTaxesBaselineMillis: Long = 0L,
    onToggleAutoAddTaxes: (Boolean) -> Unit = {},
    unloggedTaxesCount: Int = 0,
    onUpdateTransaction: (TransactionEntity) -> Unit = {},
    onRestoreTransaction: (TransactionEntity) -> Unit = {},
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
    val realmKey = LocalVaultRealmKey.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.getExpenseCategoryFilter(context, realmKey))
    }
    LaunchedEffect(realmKey, selectedCategoryFilter) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setExpenseCategoryFilter(context, realmKey, selectedCategoryFilter)
    }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var viewingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var openedSwipeTxId by remember { mutableStateOf<Long?>(null) }

    BackHandler(enabled = openedSwipeTxId != null) {
        openedSwipeTxId = null
    }

    val expenseList = transactions.filter { it.type == TransactionType.EXPENSE }
    val totalExpense = expenseList.sumOf { it.amount }

    val availableCategories = remember {
        ExpenseCategories.getExpenseCategories().map { it.id }
    }

    val filteredList = expenseList.filter { item ->
        val matchesSearch = item.title.contains(searchQuery, ignoreCase = true) ||
                item.note.contains(searchQuery, ignoreCase = true)
        val normalizedItemCat = ExpenseCategories.findCategory(item.category).id
        val matchesCategory = selectedCategoryFilter == null ||
                item.category.equals(selectedCategoryFilter, ignoreCase = true) ||
                normalizedItemCat.equals(selectedCategoryFilter, ignoreCase = true)
        matchesSearch && matchesCategory
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (layoutInfo.columns >= 2) {
            // Adaptive 2-column layout for tablets and landscape
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = dimens.screenPaddingH),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingLg)
            ) {
                // Left Column: Total Expense Hero Card + Category Filters
                LazyColumn(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                    contentPadding = edgeFadeVerticalContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                    item {
                        TotalExpenseHeroCard(
                            totalExpense = totalExpense,
                            autoAddTaxesEnabled = autoAddTaxesEnabled,
                            autoAddTaxesBaselineMillis = autoAddTaxesBaselineMillis,
                            unloggedTaxesCount = unloggedTaxesCount,
                            isArabic = isArabic,
                            strings = strings,
                            dimens = dimens,
                            typo = typo,
                            onAddExpenseClick = onAddExpenseClick,
                            onToggleAutoAddTaxes = onToggleAutoAddTaxes
                        )
                    }

                    item {
                        Text(
                            text = strings.category,
                            color = colors.textPrimary,
                            fontSize = typo.titleSm,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = dimens.spacingSm)
                        )
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                            verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GlassPill(
                                text = strings.allFilter,
                                isSelected = selectedCategoryFilter == null,
                                onClick = { selectedCategoryFilter = null }
                            )
                            availableCategories.forEach { cat ->
                                GlassPill(
                                    text = strings.categoryName(cat),
                                    isSelected = selectedCategoryFilter == cat,
                                    onClick = {
                                        selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                                    }
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(dimens.spacingXl)) }
                }

                // Right Column: Search & Expense Transactions List
                LazyColumn(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    contentPadding = edgeFadeVerticalContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                    item {
                        ExpenseSearchBar(
                            searchQuery = searchQuery,
                            onSearchChange = { searchQuery = it },
                            strings = strings,
                            dimens = dimens,
                            typo = typo
                        )
                    }

                    if (filteredList.isEmpty()) {
                        item {
                            LiquidEmptyStateCard(
                                title = strings.emptyExpensesTitle,
                                description = strings.emptyExpensesDesc,
                                icon = Icons.AutoMirrored.Filled.TrendingDown,
                                iconColor = colors.adaptiveRose,
                                actionText = strings.addFirstExpense,
                                onActionClick = onAddExpenseClick
                            )
                        }
                    } else {
                        items(filteredList, key = { it.id }) { item ->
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
            // Single-column smooth vertical flow for Phones
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = dimens.screenPaddingH),
                contentPadding = edgeFadeVerticalContentPadding(),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
            ) {
                item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                item {
                    TotalExpenseHeroCard(
                        totalExpense = totalExpense,
                        autoAddTaxesEnabled = autoAddTaxesEnabled,
                        autoAddTaxesBaselineMillis = autoAddTaxesBaselineMillis,
                        unloggedTaxesCount = unloggedTaxesCount,
                        isArabic = isArabic,
                        strings = strings,
                        dimens = dimens,
                        typo = typo,
                        onAddExpenseClick = onAddExpenseClick,
                        onToggleAutoAddTaxes = onToggleAutoAddTaxes
                    )
                }

                item {
                    ExpenseSearchBar(
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        strings = strings,
                        dimens = dimens,
                        typo = typo
                    )
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            GlassPill(
                                text = strings.allFilter,
                                isSelected = selectedCategoryFilter == null,
                                onClick = { selectedCategoryFilter = null }
                            )
                        }
                        items(availableCategories) { cat ->
                            GlassPill(
                                text = strings.categoryName(cat),
                                isSelected = selectedCategoryFilter == cat,
                                onClick = {
                                    selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                                }
                            )
                        }
                    }
                }

                if (filteredList.isEmpty()) {
                    item {
                        LiquidEmptyStateCard(
                            title = strings.emptyExpensesTitle,
                            description = strings.emptyExpensesDesc,
                            icon = Icons.AutoMirrored.Filled.TrendingDown,
                            iconColor = colors.adaptiveRose,
                            actionText = strings.addFirstExpense,
                            onActionClick = onAddExpenseClick
                        )
                    }
                } else {
                    items(filteredList, key = { it.id }) { item ->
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
                title = targetTx.title.ifBlank { if (isArabic) "مصروف" else "Expense" },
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
private fun TotalExpenseHeroCard(
    totalExpense: Double,
    autoAddTaxesEnabled: Boolean,
    autoAddTaxesBaselineMillis: Long,
    unloggedTaxesCount: Int,
    isArabic: Boolean,
    strings: StringsBundle,
    dimens: com.example.ui.theme.AdaptiveDimens,
    typo: com.example.ui.theme.AdaptiveTypography,
    onAddExpenseClick: () -> Unit,
    onToggleAutoAddTaxes: (Boolean) -> Unit
) {
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current

    AuraHeroSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(dimens.cardPadding)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.monthlyExpense,
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = font,
                    fontSize = typo.body,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFF43F5E).copy(alpha = 0.24f))
                        .border(0.8.dp, Color(0xFFFCA5A5).copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isArabic) "- مصاريف" else "− Outflow",
                        color = Color(0xFFFECACA),
                        fontFamily = font,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(dimens.spacingXs))
            Text(
                text = isolateLtr(formatDzd(totalExpense, strings.currencyCode, isStealth)),
                color = Color.White,
                fontFamily = font,
                fontSize = typo.display,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(dimens.spacingMd))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .defaultMinSize(minHeight = dimens.buttonHeight)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = Color(0xFF471BE0)),
                            onClick = onAddExpenseClick
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color(0xFFE11D48),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.addExpense,
                            color = Color(0xFF11131D),
                            fontFamily = font,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AutoAddTaxesActionButton(
                    enabled = autoAddTaxesEnabled,
                    unloggedCount = unloggedTaxesCount,
                    isArabic = isArabic,
                    dimens = dimens,
                    typo = typo,
                    onClick = { onToggleAutoAddTaxes(!autoAddTaxesEnabled) },
                    modifier = Modifier.weight(1.05f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (autoAddTaxesEnabled) Color(0xFF6EE7B7) else Color.White.copy(alpha = 0.45f))
                )
                Text(
                    text = when {
                        autoAddTaxesEnabled && autoAddTaxesBaselineMillis > 0L -> {
                            if (isArabic) {
                                "الضرائب التلقائية مفعّلة منذ ${formatDate(autoAddTaxesBaselineMillis, true)} (المستقبلية فقط)"
                            } else {
                                "Auto Add Taxes ON since ${formatDate(autoAddTaxesBaselineMillis, false)} • Future only"
                            }
                        }
                        autoAddTaxesEnabled -> {
                            if (isArabic) "الضرائب التلقائية مفعّلة • المستقبلية فقط"
                            else "Auto Add Taxes ON • Future taxes only"
                        }
                        else -> {
                            if (isArabic) "الضرائب التلقائية معطّلة • عند التفعيل تُضاف المستقبلية فقط"
                            else "Auto Add Taxes OFF • Past taxes won't be added"
                        }
                    },
                    color = if (autoAddTaxesEnabled) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.65f),
                    fontFamily = font,
                    fontSize = typo.caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AutoAddTaxesActionButton(
    enabled: Boolean,
    unloggedCount: Int,
    isArabic: Boolean,
    dimens: com.example.ui.theme.AdaptiveDimens,
    typo: com.example.ui.theme.AdaptiveTypography,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val font = hubDisplayFont(isArabic)
    val shape = CircleShape
    val accent = Color(0xFFFDE68A)
    val bgBrush = if (enabled) {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFF59E0B).copy(alpha = 0.28f),
                Color(0xFF10B981).copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    }
    val borderColor = if (enabled) {
        accent.copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.28f)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = dimens.buttonHeight)
            .clip(shape)
            .background(bgBrush, shape)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("auto_add_taxes_button"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoFixHigh,
                contentDescription = if (isArabic) "تبديل إضافة الضرائب تلقائياً" else "Toggle Auto Add Taxes",
                tint = if (enabled) accent else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isArabic) "ضرائب تلقائية" else "Auto Taxes",
                color = if (enabled) Color(0xFFFEF3C7) else Color.White,
                fontFamily = font,
                fontSize = typo.bodySm,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (enabled) colors.adaptiveEmerald
                        else Color.White.copy(alpha = 0.20f)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (enabled) {
                        if (unloggedCount > 0) {
                            if (isArabic) "مفعّل $unloggedCount" else "ON $unloggedCount"
                        } else {
                            if (isArabic) "مفعّل" else "ON"
                        }
                    } else {
                        if (isArabic) "معطّل" else "OFF"
                    },
                    color = if (enabled) colors.adaptiveEmerald.contrastInk() else Color.White,
                    fontFamily = font,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ExpenseSearchBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    strings: StringsBundle,
    dimens: com.example.ui.theme.AdaptiveDimens,
    typo: com.example.ui.theme.AdaptiveTypography
) {
    AuraPillTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        label = strings.searchPlaceholder,
        leadingIcon = Icons.Default.Search,
        trailingContent = if (searchQuery.isNotEmpty()) {
            {
                IconButton(onClick = { onSearchChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.cancel,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else null
    )
}
