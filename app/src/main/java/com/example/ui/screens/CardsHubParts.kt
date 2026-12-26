package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AlgerianBankCardSpec
import com.example.data.CardHubSlot
import com.example.data.TransactionEntity
import com.example.data.UserSettings
import com.example.ui.components.CardHubQuickActionsRow
import com.example.ui.components.CardHubSurfacePalette
import com.example.ui.components.EmptyHubTransactionsCard
import com.example.ui.components.HomeOfflineSyncBanner
import com.example.ui.components.HomeQuickActionsSkeletonRow
import com.example.ui.components.HomeRecentTransactionRowSkeleton
import com.example.ui.components.HomeRecentTransactionsHeaderSkeleton
import com.example.ui.components.OfficialAddThirdCardFace
import com.example.ui.components.OfficialClassicCardFace
import com.example.ui.components.OfficialVisaCardFace
import com.example.ui.components.StackedAuraHeroCardDeck
import com.example.ui.components.StackedCardDisplayModel
import com.example.ui.components.StackedEdahabiaCardSkeleton
import com.example.ui.components.SwipeableHubTransactionRow
import com.example.ui.components.officialClassicBorderAccent
import com.example.ui.components.officialVisaBorderAccent
import com.example.viewmodel.FinancialSummary
import com.example.viewmodel.SyncState

/**
 * Tracks cold-start execution so the CardsHub staggered entrance plays once
 * per app process launch (and upon first unlock) without replaying on rotation.
 */
internal object CardsHubEntranceState {
    @Volatile
    var hasAnimatedInProcess: Boolean = false
}

internal fun staggeredEntranceFactor(progress: Float, start: Float, duration: Float): Float {
    val raw = ((progress - start) / duration).coerceIn(0f, 1f)
    val inv = 1f - raw
    return 1f - inv * inv * inv
}

internal fun computeCardRevealSettleTarget(
    currentVal: Float,
    velocityY: Float,
    isCardSettledOpen: Boolean,
    revealDistancePx: Float,
    openFlingVelocityPx: Float,
    foldFlingVelocityPx: Float
): Float {
    val safeDist = revealDistancePx.coerceAtLeast(1f)
    val projected = currentVal + (velocityY / safeDist) * 0.14f
    return if (!isCardSettledOpen) {
        val strongEnoughFling = velocityY > openFlingVelocityPx &&
            (currentVal >= 0.14f || velocityY > openFlingVelocityPx * 1.45f)
        when {
            strongEnoughFling -> 1f
            velocityY < -foldFlingVelocityPx -> 0f
            projected >= 0.45f -> 1f
            else -> 0f
        }
    } else {
        when {
            velocityY < -foldFlingVelocityPx -> 0f
            velocityY > openFlingVelocityPx -> 1f
            projected <= 0.72f -> 0f
            else -> 1f
        }
    }
}

internal data class CardsHubHeroSlotDisplay(
    val balance: Double,
    val currencyCode: String,
    val label: String,
    val deltaPercent: Double?,
    val statusText: String?,
    val statusClick: (() -> Unit)?
)

internal fun resolveCardsHubHeroSlotDisplay(
    activeSlot: CardHubSlot,
    summary: FinancialSummary,
    currencyCode: String,
    monthlyDeltaPercent: Double?,
    classicBankLabel: String,
    userSettings: UserSettings,
    binancePortfolioTotalUsd: Double,
    binanceHoldingsCount: Int,
    isArabic: Boolean,
    onOpenBinanceWallet: () -> Unit,
    onEditVisaCard: () -> Unit,
    onEditThirdCard: (needsStepUp: Boolean) -> Unit
): CardsHubHeroSlotDisplay = when (activeSlot) {
    CardHubSlot.CLASSIC -> CardsHubHeroSlotDisplay(
        balance = summary.totalBalance,
        currencyCode = currencyCode,
        label = if (isArabic) "الرصيد • $classicBankLabel" else "Balance • $classicBankLabel",
        deltaPercent = monthlyDeltaPercent,
        statusText = null,
        statusClick = null
    )
    CardHubSlot.VISA -> {
        val providerUpper = userSettings.visaCardProvider.uppercase()
        val providerName = when (providerUpper) {
            "REDOTPAY" -> "RedotPay"
            "BYBIT" -> "Bybit"
            "BINANCE" -> "Binance"
            else -> "Visa"
        }
        if (providerUpper == "BINANCE") {
            CardsHubHeroSlotDisplay(
                balance = binancePortfolioTotalUsd,
                currencyCode = "USD",
                label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                deltaPercent = null,
                statusText = if (isArabic) "$binanceHoldingsCount عملة رقمية • المحفظة" else "$binanceHoldingsCount crypto holdings • Wallet",
                statusClick = onOpenBinanceWallet
            )
        } else {
            CardsHubHeroSlotDisplay(
                balance = userSettings.visaCardBalance,
                currencyCode = "USD",
                label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                deltaPercent = null,
                statusText = if (isArabic) "تعديل رصيد البطاقة" else "Edit card balance",
                statusClick = onEditVisaCard
            )
        }
    }
    CardHubSlot.THIRD -> {
        if (!userSettings.thirdCardEnabled) {
            CardsHubHeroSlotDisplay(
                balance = 0.0,
                currencyCode = "USD",
                label = if (isArabic) "بطاقة ثالثة" else "Third Card",
                deltaPercent = null,
                statusText = if (isArabic) "+ إعداد البطاقة الآن" else "+ Setup card now",
                statusClick = { onEditThirdCard(false) }
            )
        } else {
            val providerUpper = userSettings.thirdCardProvider.uppercase()
            val providerName = when (providerUpper) {
                "REDOTPAY" -> "RedotPay"
                "BYBIT" -> "Bybit"
                "BINANCE" -> "Binance"
                else -> "Visa"
            }
            if (providerUpper == "BINANCE") {
                CardsHubHeroSlotDisplay(
                    balance = binancePortfolioTotalUsd,
                    currencyCode = "USD",
                    label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                    deltaPercent = null,
                    statusText = if (isArabic) "$binanceHoldingsCount عملة رقمية • المحفظة" else "$binanceHoldingsCount crypto holdings • Wallet",
                    statusClick = onOpenBinanceWallet
                )
            } else {
                CardsHubHeroSlotDisplay(
                    balance = userSettings.thirdCardBalance,
                    currencyCode = "USD",
                    label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                    deltaPercent = null,
                    statusText = if (isArabic) "تعديل رصيد البطاقة" else "Edit card balance",
                    statusClick = { onEditThirdCard(true) }
                )
            }
        }
    }
}

internal fun resolveCardsHubActivePeekSpec(
    activeSlot: CardHubSlot,
    userSettings: UserSettings,
    bankSpec: AlgerianBankCardSpec,
    edahabiaCardTitle: String,
    isArabic: Boolean
): Triple<String, String, List<Color>> = when (activeSlot) {
    CardHubSlot.CLASSIC -> Triple(
        if (bankSpec.id == "EDAHABIA") edahabiaCardTitle else if (isArabic) bankSpec.shortCodeAr else bankSpec.nameEn,
        userSettings.classicCardNumber,
        bankSpec.gradientHexes.map { Color(it) }
    )
    CardHubSlot.VISA -> Triple(
        when (userSettings.visaCardProvider.uppercase()) {
            "REDOTPAY" -> "RedotPay"
            "BYBIT" -> "Bybit"
            "BINANCE" -> "Binance"
            else -> "VISA"
        },
        userSettings.visaCardNumber,
        listOf(Color(0xFF4E22E8), Color(0xFF7D58FF))
    )
    CardHubSlot.THIRD -> Triple(
        if (userSettings.thirdCardEnabled) {
            when (userSettings.thirdCardProvider.uppercase()) {
                "REDOTPAY" -> "RedotPay"
                "BYBIT" -> "Bybit"
                "BINANCE" -> "Binance"
                else -> "VISA"
            }
        } else {
            if (isArabic) "بطاقة جديدة" else "New Card"
        },
        if (userSettings.thirdCardEnabled) userSettings.thirdCardNumber else "••••",
        listOf(Color(0xFF34169A), Color(0xFF5D34FF))
    )
}

internal fun buildStackedModelForSlot(
    slot: CardHubSlot,
    userSettings: UserSettings,
    bankSpec: AlgerianBankCardSpec
): StackedCardDisplayModel {
    fun last4(raw: String, fallback: String): String {
        val d = raw.filter { it.isDigit() }
        return if (d.length >= 4) d.takeLast(4) else fallback
    }
    fun fmtExp(raw: String, fallback: String): String {
        val clean = raw.ifBlank { fallback }
        return clean.replace("/", " / ")
    }
    return when (slot) {
        CardHubSlot.CLASSIC -> StackedCardDisplayModel(
            last4Display = last4(userSettings.classicCardNumber, "9842"),
            expiryDisplay = fmtExp(userSettings.classicCardExpiry, "11/29"),
            brandLabel = if (bankSpec.id == "EDAHABIA") "EDAHABIA" else bankSpec.shortCode,
            testTag = "classic_blue_card"
        )
        CardHubSlot.VISA -> {
            val p = userSettings.visaCardProvider.uppercase()
            val label = when (p) {
                "REDOTPAY" -> "RedotPay"
                "BYBIT" -> "BYBIT"
                "BINANCE" -> "BINANCE"
                else -> "VISA"
            }
            StackedCardDisplayModel(
                last4Display = last4(userSettings.visaCardNumber, "3120"),
                expiryDisplay = fmtExp(userSettings.visaCardExpiry, "08/28"),
                brandLabel = label,
                testTag = "visa_hub_card"
            )
        }
        CardHubSlot.THIRD -> {
            if (!userSettings.thirdCardEnabled) {
                StackedCardDisplayModel(
                    last4Display = "0000",
                    expiryDisplay = "00 / 00",
                    brandLabel = "VISA",
                    testTag = "add_third_card_button",
                    isAddSlot = true
                )
            } else {
                val p = userSettings.thirdCardProvider.uppercase()
                val label = when (p) {
                    "REDOTPAY" -> "RedotPay"
                    "BYBIT" -> "BYBIT"
                    "BINANCE" -> "BINANCE"
                    else -> "VISA"
                }
                StackedCardDisplayModel(
                    last4Display = last4(userSettings.thirdCardNumber, "8890"),
                    expiryDisplay = fmtExp(userSettings.thirdCardExpiry, "08/28"),
                    brandLabel = label,
                    testTag = "third_hub_card"
                )
            }
        }
    }
}

internal fun LazyListScope.cardsHubSheetItems(
    isOnline: Boolean,
    syncState: SyncState,
    isSyncing: Boolean,
    showSyncLoadingSkeleton: Boolean,
    isArabic: Boolean,
    currencyCode: String,
    font: FontFamily,
    palette: CardHubSurfacePalette,
    recentTransactions: List<TransactionEntity>,
    openedSwipeTxId: Long?,
    onOpenedSwipeTxIdChange: (Long?) -> Unit,
    onRetrySync: () -> Unit,
    onQuickDeposit: () -> Unit,
    onSwitchCardsClick: () -> Unit,
    onQuickWithdraw: () -> Unit,
    onOpenDashboard: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    entranceProgress: () -> Float = { 1f },
    entranceSlidePx: Float = 0f
) {
    if (!isOnline || syncState == SyncState.NO_SYNC_OFFLINE) {
        item(key = "hub_offline_sync_banner") {
            HomeOfflineSyncBanner(
                isArabic = isArabic,
                isOnline = isOnline,
                syncState = syncState,
                isSyncing = isSyncing,
                palette = palette,
                onRetrySync = onRetrySync
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showSyncLoadingSkeleton) {
        item(key = "hub_quick_actions_skeleton") {
            HomeQuickActionsSkeletonRow(palette = palette)
            Spacer(modifier = Modifier.height(16.dp))
        }

        item(key = "hub_recent_tx_header_skeleton") {
            HomeRecentTransactionsHeaderSkeleton(palette = palette)
        }

        items(
            count = 5,
            key = { idx -> "hub_tx_skeleton_$idx" }
        ) {
            HomeRecentTransactionRowSkeleton(palette = palette)
        }
    } else {
        item(key = "hub_quick_actions") {
            Box(
                modifier = Modifier.graphicsLayer {
                    val e = staggeredEntranceFactor(entranceProgress(), start = 0.22f, duration = 0.44f)
                    alpha = e
                    translationY = (1f - e) * entranceSlidePx * 0.85f
                }
            ) {
                CardHubQuickActionsRow(
                    isArabic = isArabic,
                    palette = palette,
                    onDepositClick = onQuickDeposit,
                    onSwitchCardsClick = onSwitchCardsClick,
                    onWithdrawClick = onQuickWithdraw
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item(key = "hub_recent_tx_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val e = staggeredEntranceFactor(entranceProgress(), start = 0.30f, duration = 0.42f)
                        alpha = e
                        translationY = (1f - e) * entranceSlidePx * 0.7f
                    }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "أحدث المعاملات" else "Recent Transactions",
                    color = palette.textPrimary,
                    fontFamily = font,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) "عرض الكل" else "View All",
                    color = palette.viewAllLink,
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenDashboard)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("cards_hub_view_all_btn")
                )
            }
        }

        if (recentTransactions.isEmpty()) {
            item(key = "hub_empty_tx") {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier.graphicsLayer {
                        val e = staggeredEntranceFactor(entranceProgress(), start = 0.38f, duration = 0.42f)
                        alpha = e
                        translationY = (1f - e) * entranceSlidePx * 0.8f
                    }
                ) {
                    EmptyHubTransactionsCard(
                        isArabic = isArabic,
                        palette = palette,
                        onAddDeposit = onQuickDeposit
                    )
                }
            }
        } else {
            itemsIndexed(
                items = recentTransactions,
                key = { _, tx -> "hub_tx_${tx.id}" }
            ) { index, tx ->
                val cappedIndex = index.coerceAtMost(6)
                val rowStart = 0.34f + cappedIndex * 0.045f
                Box(
                    modifier = Modifier.graphicsLayer {
                        val e = staggeredEntranceFactor(entranceProgress(), start = rowStart, duration = 0.42f)
                        alpha = e
                        translationY = (1f - e) * entranceSlidePx * 0.9f
                    }
                ) {
                    SwipeableHubTransactionRow(
                        transaction = tx,
                        currencyCode = currencyCode,
                        isArabic = isArabic,
                        palette = palette,
                        isOpened = openedSwipeTxId == tx.id,
                        onRevealChange = { open ->
                            onOpenedSwipeTxIdChange(
                                if (open) tx.id else if (openedSwipeTxId == tx.id) null else openedSwipeTxId
                            )
                        },
                        onEdit = { onEditTransaction(tx) },
                        onDelete = {
                            if (openedSwipeTxId == tx.id) onOpenedSwipeTxIdChange(null)
                            onDeleteTransaction(tx)
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun CardsHubStackedDeckOverlay(
    resolvedDeckTopDp: Dp,
    statusBarTopDp: Dp,
    revealEased: Float,
    revealFraction: Float,
    collapseFraction: Float,
    cardAlpha: Float,
    showSyncLoadingSkeleton: Boolean,
    activeOfficialAccent: Color,
    palette: CardHubSurfacePalette,
    pagerState: PagerState,
    orderedSlots: List<CardHubSlot>,
    summary: FinancialSummary,
    userSettings: UserSettings,
    bankSpec: AlgerianBankCardSpec,
    binancePortfolioTotalUsd: Double,
    binanceHoldingsCount: Int,
    isArabic: Boolean,
    isDark: Boolean,
    onDragDelta: (Float) -> Unit,
    onDragSettle: (Float) -> Unit,
    onFoldRequest: () -> Unit,
    onCardClick: (Int) -> Unit,
    onCardLongPress: (Int) -> Unit,
    entranceProgress: () -> Float = { 1f },
    entranceSlidePx: Float = 0f
) {
    if (revealEased > 0.02f && !showSyncLoadingSkeleton) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = (resolvedDeckTopDp - 14.dp).coerceAtLeast(statusBarTopDp + 40.dp))
                .height(258.dp)
                .zIndex(1.5f)
                .graphicsLayer { alpha = revealEased * 0.42f * staggeredEntranceFactor(entranceProgress(), 0.06f, 0.48f) }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            activeOfficialAccent.copy(alpha = 0.55f),
                            activeOfficialAccent.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = resolvedDeckTopDp)
            .zIndex(2f)
            .graphicsLayer {
                val e = staggeredEntranceFactor(entranceProgress(), start = 0.06f, duration = 0.48f)
                alpha = cardAlpha * e
                val s = (1f - collapseFraction * 0.08f) * (0.955f + 0.045f * e)
                scaleX = s
                scaleY = s
                translationY = (1f - e) * entranceSlidePx * 1.15f
            },
        contentAlignment = Alignment.TopCenter
    ) {
        if (showSyncLoadingSkeleton) {
            StackedEdahabiaCardSkeleton(
                revealFraction = revealFraction,
                palette = palette
            )
        } else {
            StackedAuraHeroCardDeck(
                pagerState = pagerState,
                pageCount = orderedSlots.size,
                isArabic = isArabic,
                revealFraction = revealFraction,
                cardModelForPage = { page -> buildStackedModelForSlot(orderedSlots[page], userSettings, bankSpec) },
                officialCardAccentForPage = { page ->
                    when (orderedSlots[page]) {
                        CardHubSlot.CLASSIC -> officialClassicBorderAccent(bankSpec)
                        CardHubSlot.VISA -> officialVisaBorderAccent(userSettings.visaCardProvider)
                        CardHubSlot.THIRD -> if (userSettings.thirdCardEnabled) {
                            officialVisaBorderAccent(userSettings.thirdCardProvider)
                        } else {
                            Color(0xFFF0B90B)
                        }
                    }
                },
                officialContentForPage = { page ->
                    when (orderedSlots[page]) {
                        CardHubSlot.CLASSIC -> OfficialClassicCardFace(
                            summary = summary,
                            userSettings = userSettings,
                            bankSpec = bankSpec,
                            isArabic = isArabic
                        )
                        CardHubSlot.VISA -> OfficialVisaCardFace(
                            provider = userSettings.visaCardProvider,
                            holderName = userSettings.visaCardHolderName,
                            cardNumber = userSettings.visaCardNumber,
                            expiry = userSettings.visaCardExpiry,
                            cvc = userSettings.visaCardCvc,
                            cardBalanceUsd = userSettings.visaCardBalance,
                            binancePortfolioTotalUsd = binancePortfolioTotalUsd,
                            binanceHoldingsCount = binanceHoldingsCount,
                            isArabic = isArabic,
                            isDark = isDark
                        )
                        CardHubSlot.THIRD -> if (!userSettings.thirdCardEnabled) {
                            OfficialAddThirdCardFace(isArabic = isArabic)
                        } else {
                            OfficialVisaCardFace(
                                provider = userSettings.thirdCardProvider,
                                holderName = userSettings.thirdCardHolderName,
                                cardNumber = userSettings.thirdCardNumber,
                                expiry = userSettings.thirdCardExpiry,
                                cvc = userSettings.thirdCardCvc,
                                cardBalanceUsd = userSettings.thirdCardBalance,
                                binancePortfolioTotalUsd = binancePortfolioTotalUsd,
                                binanceHoldingsCount = binanceHoldingsCount,
                                isArabic = isArabic,
                                isDark = isDark
                            )
                        }
                    }
                },
                onDragDelta = onDragDelta,
                onDragSettle = onDragSettle,
                onFoldRequest = onFoldRequest,
                onCardClick = onCardClick,
                onCardLongPress = onCardLongPress
            )
        }
    }
}
