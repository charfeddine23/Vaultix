package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomeScreen(
    transactions: List<TransactionEntity>,
    onAddIncomeClick: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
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
        mutableStateOf(VaultDisplayStateStore.getIncomeCategoryFilter(context, realmKey))
    }
    LaunchedEffect(realmKey, selectedCategoryFilter) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setIncomeCategoryFilter(context, realmKey, selectedCategoryFilter)
    }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var viewingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var openedSwipeTxId by remember { mutableStateOf<Long?>(null) }

    BackHandler(enabled = openedSwipeTxId != null) {
        openedSwipeTxId = null
    }

    val incomeList = transactions.filter { it.type == TransactionType.INCOME }
    val totalIncome = incomeList.sumOf { it.amount }

    val filteredList = incomeList.filter { item ->
        val matchesSearch = item.title.contains(searchQuery, ignoreCase = true) ||
                item.note.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategoryFilter == null || item.category.equals(selectedCategoryFilter, ignoreCase = true)
        matchesSearch && matchesCategory
    }

    val availableCategories = listOf("salary", "freelance", "investment", "gift", "other")

    Box(modifier = modifier.fillMaxSize()) {
        if (layoutInfo.columns >= 2) {
            // Adaptive 2-column layout for tablets and landscape
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = dimens.screenPaddingH),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingLg)
            ) {
                // Left Column: Total Income Hero Card + Category Filters
                LazyColumn(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                    contentPadding = edgeFadeVerticalContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                    item {
                        TotalIncomeHeroCard(
                            totalIncome = totalIncome,
                            strings = strings,
                            dimens = dimens,
                            typo = typo,
                            onAddIncomeClick = onAddIncomeClick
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
                                    onClick = { selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat }
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(dimens.spacingXl)) }
                }

                // Right Column: Search & Income Transactions List
                LazyColumn(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    contentPadding = edgeFadeVerticalContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    item { Spacer(modifier = Modifier.height(dimens.spacingXs)) }

                    item {
                        IncomeSearchBar(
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
                                title = strings.emptyIncomeTitle,
                                description = strings.emptyIncomeDesc,
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                iconColor = colors.adaptiveEmerald,
                                actionText = strings.addFirstIncome,
                                onActionClick = onAddIncomeClick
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
                    TotalIncomeHeroCard(
                        totalIncome = totalIncome,
                        strings = strings,
                        dimens = dimens,
                        typo = typo,
                        onAddIncomeClick = onAddIncomeClick
                    )
                }

                item {
                    IncomeSearchBar(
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
                                onClick = { selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat }
                            )
                        }
                    }
                }

                if (filteredList.isEmpty()) {
                    item {
                        LiquidEmptyStateCard(
                            title = strings.emptyIncomeTitle,
                            description = strings.emptyIncomeDesc,
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            iconColor = colors.adaptiveEmerald,
                            actionText = strings.addFirstIncome,
                            onActionClick = onAddIncomeClick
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
                title = targetTx.title.ifBlank { if (isArabic) "دخل" else "Income" },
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
private fun TotalIncomeHeroCard(
    totalIncome: Double,
    strings: StringsBundle,
    dimens: com.example.ui.theme.AdaptiveDimens,
    typo: com.example.ui.theme.AdaptiveTypography,
    onAddIncomeClick: () -> Unit
) {
    val isArabic = strings is ArabicStrings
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
                    text = strings.monthlyIncome,
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = font,
                    fontSize = typo.body,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.24f))
                        .border(0.8.dp, Color(0xFF6EE7B7).copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isArabic) "+ تدفق داخل" else "+ Inflow",
                        color = Color(0xFFA7F3D0),
                        fontFamily = font,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(dimens.spacingXs))
            Text(
                text = isolateLtr(formatDzd(totalIncome, strings.currencyCode, isStealth)),
                color = Color.White,
                fontFamily = font,
                fontSize = typo.display,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(dimens.spacingMd))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = Color(0xFF471BE0)),
                        onClick = onAddIncomeClick
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color(0xFF059669),
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.addIncome,
                        color = Color(0xFF11131D),
                        fontFamily = font,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeSearchBar(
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
