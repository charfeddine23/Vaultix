package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.ui.zIndex
import com.example.data.AlgerianBankCardCatalog
import com.example.data.CardHubOrder
import com.example.data.CardHubSlot
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.data.UserSettings
import com.example.data.VaultDisplayStateStore
import com.example.ui.components.AnimatedHeroBalanceDisplay
import com.example.ui.components.CardHubHeroTopBar
import com.example.ui.components.CardHubQuickActionsRow
import com.example.ui.components.CompactPeekingCardStrip
import com.example.ui.components.EditCardDialog
import com.example.ui.components.EditVisaCardDialog
import com.example.ui.components.EmptyHubTransactionsCard
import com.example.ui.components.HomeHeroBalanceSkeleton
import com.example.ui.components.HomeOfflineSyncBanner
import com.example.ui.components.HomeQuickActionsSkeletonRow
import com.example.ui.components.HomeRecentTransactionRowSkeleton
import com.example.ui.components.HomeRecentTransactionsHeaderSkeleton
import com.example.ui.components.LocalEdgeFadeOuterPadding
import com.example.ui.components.OfficialAddThirdCardFace
import com.example.ui.components.OfficialClassicCardFace
import com.example.ui.components.OfficialVisaCardFace
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.StackedAuraHeroCardDeck
import com.example.ui.components.StackedCardDisplayModel
import com.example.ui.components.StackedEdahabiaCardSkeleton
import com.example.ui.components.SwipeableHubTransactionRow
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.components.formatCardDigitsDisplay
import com.example.ui.components.hubDisplayFont
import com.example.ui.components.officialClassicBorderAccent
import com.example.ui.components.officialVisaBorderAccent
import com.example.ui.components.rememberCardHubPalette
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.ui.theme.adaptiveContentWidth
import com.example.viewmodel.FinancialSummary
import com.example.viewmodel.SyncState
import com.example.viewmodel.computeSalaryCycleBoundsMillis
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs

/**
 * Cards Hub Screen ("البطاقات").
 * Features the collapsible royal-indigo Hero Header, live animated balance, horizontal swipeable card deck,
 * Deposit / Transfer / Withdraw quick actions, and swipe-to-edit/delete recent transactions.
 */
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

@Composable
fun CardsHubScreen(
    summary: FinancialSummary,
    userSettings: UserSettings,
    transactions: List<TransactionEntity> = emptyList(),
    userAvatarUrl: String? = null,
    userDisplayName: String = userSettings.localUsername.ifBlank {
        listOf(userSettings.firstName, userSettings.lastName).filter { it.isNotBlank() }.joinToString(" ")
    },
    hasAppUpdateAvailable: Boolean = false,
    binancePortfolioTotalUsd: Double = 0.0,
    binanceHoldingsCount: Int = 0,
    onOpenDashboard: () -> Unit,
    onOpenVisaDetails: (isThirdCard: Boolean) -> Unit,
    onOpenBinanceWallet: () -> Unit = {},
    onUpdateClassicCard: (holderName: String, cardNumber: String, expiryDate: String, cvc: String, bankStyle: String) -> Unit = { _, _, _, _, _ -> },
    onUpdateVisaCard: (provider: String, holderName: String, cardNumber: String, expiryDate: String, cvc: String, balance: Double) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateThirdCard: (provider: String, holderName: String, cardNumber: String, expiryDate: String, cvc: String, balance: Double) -> Unit = { _, _, _, _, _, _ -> },
    onRemoveThirdCard: () -> Unit = {},
    onUpdateCardOrder: (List<CardHubSlot>) -> Unit = {},
    latestSmsBalance: Double? = null,
    pendingSmsCount: Int = 0,
    onOpenBaridiMobSync: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onToggleStealth: () -> Unit = {},
    onToggleScreenshotShield: () -> Unit = {},
    onQuickDeposit: () -> Unit = {},
    onQuickWithdraw: () -> Unit = {},
    onEditTransaction: (TransactionEntity) -> Unit = {},
    onDeleteTransaction: (TransactionEntity) -> Unit = {},
    isCloudSyncPending: Boolean = false,
    isSyncing: Boolean = isCloudSyncPending,
    syncState: SyncState = if (isCloudSyncPending) SyncState.SYNCING else SyncState.SYNCED,
    isOnline: Boolean = true,
    isSynced: Boolean = !isCloudSyncPending,
    onRetrySync: () -> Unit = {},
    externalAddCardRequestToken: Int = 0,
    onConsumeAddCardRequest: () -> Unit = {},
    outerContentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val colors = LiquidGlassTheme.colors
    val isArabic = strings is ArabicStrings
    val isDark = colors.isDark
    val dimens = LocalAdaptiveDimens.current
    val palette = rememberCardHubPalette(isDark)
    val font = hubDisplayFont(isArabic)
    val showSyncLoadingSkeleton = isSyncing || syncState == SyncState.NO_SYNC_OFFLINE || (!isOnline && !isSynced)

    val context = LocalContext.current
    val realmKey = LocalVaultRealmKey.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isScreenshotBlocked = userSettings.screenshotProtectionEnabled

    var showEditClassicCardDialog by remember { mutableStateOf(false) }
    var showEditVisaCardDialog by remember { mutableStateOf(false) }
    var showEditThirdCardDialog by remember { mutableStateOf(false) }
    var showManageCardsDialog by remember { mutableStateOf(false) }
    var openedSwipeTxId by remember { mutableStateOf<Long?>(null) }

    BackHandler(enabled = showManageCardsDialog) {
        showManageCardsDialog = false
    }

    LaunchedEffect(externalAddCardRequestToken) {
        if (externalAddCardRequestToken > 0) {
            if (!userSettings.thirdCardEnabled) {
                showEditThirdCardDialog = true
            } else {
                showManageCardsDialog = true
            }
            onConsumeAddCardRequest()
        }
    }

    val orderedSlots = remember(userSettings.cardHubOrderJson) {
        CardHubOrder.parse(userSettings.cardHubOrderJson)
    }

    fun openCardEditorWithStepUp(onVerified: () -> Unit) {
        com.example.security.StepUpAuthHelper.verifyIfEnabled(
            context = context,
            requireBiometric = userSettings.biometricEnabled,
            title = if (isArabic) "تأكيد الهوية لعرض بيانات البطاقة" else "Verify Identity for Card Details",
            subtitle = if (isArabic) "تحقق بالبصمة قبل عرض أو تعديل رقم البطاقة ورمز CVC" else "Confirm biometrics before viewing or editing card number & CVC",
            cancelText = strings.cancel,
            onVerified = onVerified,
            onRejected = { err ->
                val msg = err?.takeIf { it.isNotBlank() } ?: if (isArabic) {
                    "تعذر التحقق بالبصمة. تحقق من بصمة الجهاز ثم أعد المحاولة."
                } else {
                    "Biometric verification unavailable. Check device biometrics and try again."
                }
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showEditClassicCardDialog) {
        EditCardDialog(
            currentBankStyle = userSettings.classicCardBankStyle,
            currentHolderName = userSettings.classicCardHolderName,
            currentCardNumber = userSettings.classicCardNumber,
            currentExpiry = userSettings.classicCardExpiry,
            currentCvc = userSettings.classicCardCvc,
            secureScreenshots = isScreenshotBlocked,
            onDismiss = { showEditClassicCardDialog = false },
            onSave = { name, number, expiry, cvc, bankStyle ->
                onUpdateClassicCard(name, number, expiry, cvc, bankStyle)
            }
        )
    }

    if (showEditVisaCardDialog) {
        EditVisaCardDialog(
            currentProvider = userSettings.visaCardProvider,
            currentHolderName = userSettings.visaCardHolderName,
            currentCardNumber = userSettings.visaCardNumber,
            currentExpiry = userSettings.visaCardExpiry,
            currentCvc = userSettings.visaCardCvc,
            currentBalance = userSettings.visaCardBalance,
            secureScreenshots = isScreenshotBlocked,
            onDismiss = { showEditVisaCardDialog = false },
            onSave = { provider, name, number, expiry, cvc, balance ->
                onUpdateVisaCard(provider, name, number, expiry, cvc, balance)
                showEditVisaCardDialog = false
            }
        )
    }

    if (showEditThirdCardDialog) {
        EditVisaCardDialog(
            currentProvider = userSettings.thirdCardProvider,
            currentHolderName = userSettings.thirdCardHolderName,
            currentCardNumber = userSettings.thirdCardNumber,
            currentExpiry = userSettings.thirdCardExpiry,
            currentCvc = userSettings.thirdCardCvc,
            currentBalance = userSettings.thirdCardBalance,
            secureScreenshots = isScreenshotBlocked,
            isThirdCard = true,
            onDeleteThirdCard = if (userSettings.thirdCardEnabled) onRemoveThirdCard else null,
            onDismiss = { showEditThirdCardDialog = false },
            onSave = { provider, name, number, expiry, cvc, balance ->
                onUpdateThirdCard(provider, name, number, expiry, cvc, balance)
                showEditThirdCardDialog = false
            }
        )
    }

    if (showManageCardsDialog) {
        ManageAndReorderCardsDialog(
            orderedSlots = orderedSlots,
            userSettings = userSettings,
            isArabic = isArabic,
            isDark = isDark,
            isScreenshotProtected = isScreenshotBlocked,
            onToggleScreenshotShield = onToggleScreenshotShield,
            onUpdateCardOrder = onUpdateCardOrder,
            onEditSlot = { slot ->
                showManageCardsDialog = false
                when (slot) {
                    CardHubSlot.CLASSIC -> openCardEditorWithStepUp { showEditClassicCardDialog = true }
                    CardHubSlot.VISA -> openCardEditorWithStepUp { showEditVisaCardDialog = true }
                    CardHubSlot.THIRD -> {
                        if (userSettings.thirdCardEnabled) {
                            openCardEditorWithStepUp { showEditThirdCardDialog = true }
                        } else {
                            showEditThirdCardDialog = true
                        }
                    }
                }
            },
            onDismiss = { showManageCardsDialog = false }
        )
    }

    // Real monthly net percentage calculation anchored to Payday (Day of Month)
    val monthlyDeltaPercent = remember(transactions, summary.totalBalance, userSettings.salaryPayday) {
        if (transactions.isEmpty()) {
            null
        } else {
            val (cycleStartMillis, cycleEndMillis) = computeSalaryCycleBoundsMillis(
                referenceMillis = System.currentTimeMillis(),
                paydayOfMonth = userSettings.salaryPayday
            )
            var monthIncome = 0.0
            var monthExpense = 0.0
            transactions.forEach { tx ->
                if (tx.dateMillis in cycleStartMillis until cycleEndMillis) {
                    if (tx.type == TransactionType.INCOME) monthIncome += tx.amount else monthExpense += tx.amount
                }
            }
            val monthNet = monthIncome - monthExpense
            if (monthIncome == 0.0 && monthExpense == 0.0) {
                0.0
            } else {
                val priorBalance = summary.totalBalance - monthNet
                when {
                    abs(priorBalance) >= 1.0 -> ((monthNet / abs(priorBalance)) * 100.0).coerceIn(-999.0, 999.0)
                    monthIncome > 0.0 -> ((monthNet / monthIncome) * 100.0).coerceIn(-999.0, 999.0)
                    else -> -100.0
                }
            }
        }
    }

    val recentTransactions = remember(transactions) {
        transactions.sortedByDescending { it.dateMillis }.take(30)
    }

    val orderedSlotIds = remember(orderedSlots) { orderedSlots.map { it.name } }
    val initialCardPage = remember(realmKey, orderedSlotIds) {
        if (realmKey.isNotEmpty() && orderedSlotIds.isNotEmpty()) {
            VaultDisplayStateStore.resolveStickyWindowIndex(
                itemIds = orderedSlotIds,
                savedItemId = VaultDisplayStateStore.getCardHubSlotName(context, realmKey),
                savedIndex = VaultDisplayStateStore.getCardHubPageIndex(context, realmKey)
            )
        } else 0
    }
    val pagerState = key(realmKey) {
        rememberPagerState(
            initialPage = initialCardPage,
            pageCount = { orderedSlots.size }
        )
    }
    var restoredCardDeckToken by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    LaunchedEffect(realmKey, orderedSlotIds) {
        if (orderedSlotIds.isEmpty()) {
            restoredCardDeckToken = null
            return@LaunchedEffect
        }
        val target = if (realmKey.isNotEmpty()) {
            VaultDisplayStateStore.resolveStickyWindowIndex(
                itemIds = orderedSlotIds,
                savedItemId = VaultDisplayStateStore.getCardHubSlotName(context, realmKey),
                savedIndex = VaultDisplayStateStore.getCardHubPageIndex(context, realmKey)
            )
        } else 0
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
        restoredCardDeckToken = realmKey to orderedSlotIds
    }
    LaunchedEffect(realmKey, orderedSlotIds, restoredCardDeckToken) {
        if (realmKey.isEmpty() || orderedSlotIds.size <= 1 || restoredCardDeckToken != (realmKey to orderedSlotIds)) {
            return@LaunchedEffect
        }
        snapshotFlow { pagerState.currentPage.coerceIn(0, orderedSlotIds.lastIndex) }
            .distinctUntilChanged()
            .collect { page ->
                VaultDisplayStateStore.setCardHubPageIndex(context, realmKey, page)
                VaultDisplayStateStore.setCardHubSlotName(context, realmKey, orderedSlotIds[page])
            }
    }
    val listState = rememberLazyListState()
    val localOuterPadding = LocalEdgeFadeOuterPadding.current
    val hasExplicitOuterPadding = outerContentPadding.calculateTopPadding() > 0.dp ||
        outerContentPadding.calculateBottomPadding() > 0.dp
    val effectiveOuterPadding = if (hasExplicitOuterPadding) outerContentPadding else localOuterPadding

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val screenHeightDp = maxHeight
        val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        // Measure top bar + balance block height dynamically so the stacked deck & curved sheet anchor cleanly at mid-screen
        var measuredHeaderTopPx by rememberSaveable { mutableIntStateOf(0) }
        val expandedHeaderTopDp = if (measuredHeaderTopPx > 0) {
            with(density) { measuredHeaderTopPx.toDp() }
        } else {
            258.dp
        }
        val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current
        var savedCardRevealed by remember(realmKey) {
            mutableStateOf(
                if (realmKey.isNotEmpty()) VaultDisplayStateStore.getCardHubRevealed(context, realmKey) else false
            )
        }
        val cardRevealAnim = remember { Animatable(if (savedCardRevealed) 1f else 0f) }
        val revealDistancePx = with(density) { 248.dp.toPx() }
        val openFlingVelocityPx = with(density) { 620.dp.toPx() }
        val foldFlingVelocityPx = with(density) { 250.dp.toPx() }
        val collapseFlingVelocityPx = with(density) { 240.dp.toPx() }
        val revealFraction = cardRevealAnim.value
        val revealClamped = revealFraction.coerceIn(0f, 1f)
        val revealEased = remember { CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f) }.transform(revealClamped)
        val overshootDp = ((revealFraction - 1f).coerceAtLeast(0f) * 12f).dp
        val revealSpringSpec = remember(reduceMotion) {
            if (reduceMotion) tween<Float>(durationMillis = 160, easing = FastOutSlowInEasing)
            else spring<Float>(dampingRatio = 0.95f, stiffness = 175f)
        }
        val collapseSpringSpec = remember(reduceMotion) {
            if (reduceMotion) tween<Float>(durationMillis = 160, easing = FastOutSlowInEasing)
            else spring<Float>(dampingRatio = 0.94f, stiffness = 230f)
        }
        var isCardSettledOpen by remember { mutableStateOf(savedCardRevealed) }
        var crossedRevealThreshold by remember { mutableStateOf(savedCardRevealed) }
        LaunchedEffect(realmKey) {
            val revealed = if (realmKey.isNotEmpty()) {
                VaultDisplayStateStore.getCardHubRevealed(context, realmKey)
            } else {
                false
            }
            savedCardRevealed = revealed
            isCardSettledOpen = revealed
            crossedRevealThreshold = revealed
            cardRevealAnim.snapTo(if (revealed) 1f else 0f)
        }
        LaunchedEffect(realmKey, savedCardRevealed) {
            if (realmKey.isNotEmpty()) {
                VaultDisplayStateStore.setCardHubRevealed(context, realmKey, savedCardRevealed)
            }
        }

        fun applyRubberBandReveal(raw: Float): Float {
            return if (raw > 1f) {
                val extra = raw - 1f
                1f + (extra / (1f + extra * 3.8f)) * 0.11f
            } else {
                raw.coerceAtLeast(0f)
            }
        }

        val collapsedSheetTopDp = statusBarTopDp + 108.dp
        val minVisibleSheetDp = if (screenHeightDp < 540.dp) 128.dp else 180.dp
        val maxBaseExpandedSheetTopDp = (screenHeightDp - minVisibleSheetDp).coerceAtLeast(collapsedSheetTopDp + 16.dp)
        val targetMidSheetTopDp = screenHeightDp * 0.435f
        val baseExpandedSheetTopDp = minOf(maxOf(expandedHeaderTopDp + 86.dp, targetMidSheetTopDp), maxBaseExpandedSheetTopDp)
        val baseDeckTopOffsetDp = (baseExpandedSheetTopDp - 78.dp).coerceAtLeast(statusBarTopDp + 52.dp)

        val maxAllowedRevealedSheetTop = (screenHeightDp - 148.dp).coerceAtLeast(baseExpandedSheetTopDp)
        val desiredRevealedSheetTop = minOf(baseExpandedSheetTopDp + 194.dp, maxAllowedRevealedSheetTop)
        val revealedDeckTop = minOf(baseDeckTopOffsetDp + 4.dp, desiredRevealedSheetTop - 258.dp)
            .coerceAtLeast(statusBarTopDp + 52.dp)

        val expandedSheetTopDp = androidx.compose.ui.unit.lerp(baseExpandedSheetTopDp, desiredRevealedSheetTop, revealEased) + overshootDp
        val deckTopOffsetDp = androidx.compose.ui.unit.lerp(baseDeckTopOffsetDp, revealedDeckTop, revealEased) + (overshootDp * 0.35f)
        val maxCollapsePx = with(density) { (baseExpandedSheetTopDp - collapsedSheetTopDp).coerceAtLeast(1.dp).toPx() }
        var savedCollapseFraction by rememberSaveable { mutableFloatStateOf(0f) }
        val collapseAnim = remember { Animatable(savedCollapseFraction.coerceIn(0f, 1f) * maxCollapsePx) }
        LaunchedEffect(maxCollapsePx) {
            val targetPx = savedCollapseFraction.coerceIn(0f, 1f) * maxCollapsePx
            if (!collapseAnim.isRunning && abs(collapseAnim.value - targetPx) > 1f) {
                collapseAnim.snapTo(targetPx)
            }
        }
        LaunchedEffect(maxCollapsePx) {
            snapshotFlow { (collapseAnim.value / maxCollapsePx).coerceIn(0f, 1f) }
                .collect { fraction -> savedCollapseFraction = fraction }
        }

        fun handleUnifiedVerticalDrag(dy: Float, allowRevealOpen: Boolean = true): Float {
            if (dy == 0f) return 0f
            var remaining = dy
            var consumed = 0f
            if (remaining > 0f) {
                val currentCollapse = collapseAnim.value
                if (currentCollapse > 0f) {
                    val expand = remaining.coerceAtMost(currentCollapse)
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        collapseAnim.snapTo((currentCollapse - expand).coerceAtLeast(0f))
                    }
                    consumed += expand
                    remaining -= expand
                }
                val collapseAfter = (currentCollapse - consumed).coerceAtLeast(0f)
                if (allowRevealOpen && remaining > 0.25f && collapseAfter <= 0.5f) {
                    val dampedDy = if (!isCardSettledOpen) remaining * 0.72f else remaining
                    val nextVal = applyRubberBandReveal(cardRevealAnim.value + (dampedDy / revealDistancePx))
                    if (!isCardSettledOpen && !crossedRevealThreshold && nextVal >= 0.45f) {
                        crossedRevealThreshold = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        cardRevealAnim.snapTo(nextVal)
                    }
                    consumed += remaining
                }
            } else {
                val currentReveal = cardRevealAnim.value
                var revealAfter = currentReveal
                if (currentReveal > 0.005f) {
                    val stepFraction = -remaining / revealDistancePx
                    val consumedFraction = stepFraction.coerceAtMost(currentReveal)
                    val nextVal = (currentReveal - consumedFraction).coerceAtLeast(0f)
                    revealAfter = nextVal
                    if (nextVal <= 0.005f) {
                        isCardSettledOpen = false
                        crossedRevealThreshold = false
                        savedCardRevealed = false
                    } else if (isCardSettledOpen && crossedRevealThreshold && nextVal <= 0.72f) {
                        crossedRevealThreshold = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        cardRevealAnim.snapTo(nextVal)
                    }
                    val usedDy = -consumedFraction * revealDistancePx
                    consumed += usedDy
                    remaining -= usedDy
                }
                if (remaining < -0.25f && revealAfter <= 0.005f && collapseAnim.value < maxCollapsePx) {
                    val currentCollapse = collapseAnim.value
                    val usedCollapse = (-remaining).coerceAtMost(maxCollapsePx - currentCollapse)
                    if (usedCollapse > 0f) {
                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            collapseAnim.snapTo((currentCollapse + usedCollapse).coerceAtMost(maxCollapsePx))
                        }
                        consumed -= usedCollapse
                    }
                }
            }
            return consumed
        }

        fun settleCardReveal(velocityY: Float) {
            val currentVal = cardRevealAnim.value
            val target = computeCardRevealSettleTarget(
                currentVal = currentVal,
                velocityY = velocityY,
                isCardSettledOpen = isCardSettledOpen,
                revealDistancePx = revealDistancePx,
                openFlingVelocityPx = openFlingVelocityPx,
                foldFlingVelocityPx = foldFlingVelocityPx
            )
            val targetOpen = target > 0.5f
            if (targetOpen != isCardSettledOpen &&
                ((targetOpen && !crossedRevealThreshold) || (!targetOpen && crossedRevealThreshold))
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            isCardSettledOpen = targetOpen
            crossedRevealThreshold = targetOpen
            savedCardRevealed = targetOpen
            val calmInitialVel = (velocityY / revealDistancePx * 0.55f).coerceIn(-2.4f, 2.4f)
            scope.launch {
                cardRevealAnim.animateTo(
                    targetValue = target,
                    animationSpec = revealSpringSpec,
                    initialVelocity = calmInitialVel
                )
            }
        }

        fun settleSheetCollapse(velocityY: Float) {
            val currentCollapse = collapseAnim.value
            if (currentCollapse !in 1f..(maxCollapsePx - 1f)) return
            val projected = currentCollapse - (velocityY * 0.14f)
            val target = when {
                velocityY < -collapseFlingVelocityPx -> maxCollapsePx
                velocityY > collapseFlingVelocityPx -> 0f
                projected >= maxCollapsePx * 0.42f -> maxCollapsePx
                else -> 0f
            }
            val calmInitialVel = (-velocityY * 0.45f).coerceIn(-900f, 900f)
            scope.launch {
                collapseAnim.animateTo(
                    targetValue = target,
                    animationSpec = collapseSpringSpec,
                    initialVelocity = calmInitialVel
                )
            }
        }

        BackHandler(enabled = cardRevealAnim.value > 0.05f && !showManageCardsDialog) {
            isCardSettledOpen = false
            crossedRevealThreshold = false
            savedCardRevealed = false
            scope.launch {
                cardRevealAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = revealSpringSpec
                )
            }
        }

    val nestedScrollConnection = remember(maxCollapsePx, revealDistancePx, revealSpringSpec, collapseSpringSpec) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < 0f && (cardRevealAnim.value > 0.005f || collapseAnim.value < maxCollapsePx)) {
                    val consumed = handleUnifiedVerticalDrag(dy, allowRevealOpen = false)
                    if (consumed != 0f) return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val dy = available.y
                if (dy > 0f && (collapseAnim.value > 0f || (consumed.y == 0f && source == NestedScrollSource.UserInput))) {
                    val used = handleUnifiedVerticalDrag(
                        dy = dy,
                        allowRevealOpen = consumed.y == 0f && source == NestedScrollSource.UserInput
                    )
                    if (used != 0f) return Offset(0f, used)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                var consumedVerticalVelocity = false
                if (cardRevealAnim.value > 0.005f &&
                    (cardRevealAnim.value !in 0.995f..1.005f || available.y < 0f || !isCardSettledOpen)
                ) {
                    settleCardReveal(available.y)
                    consumedVerticalVelocity = true
                }
                if (collapseAnim.value in 1f..(maxCollapsePx - 1f)) {
                    settleSheetCollapse(available.y)
                    consumedVerticalVelocity = true
                }
                return if (consumedVerticalVelocity) Velocity(0f, available.y) else Velocity.Zero
            }
        }
    }

    val collapseFraction = (collapseAnim.value / maxCollapsePx).coerceIn(0f, 1f)
    val currentSheetTopDp = (expandedSheetTopDp - with(density) { collapseAnim.value.toDp() }).coerceAtLeast(collapsedSheetTopDp)
    val activeSlot = orderedSlots.getOrElse(pagerState.currentPage) { CardHubSlot.CLASSIC }
    val bankSpec = remember(userSettings.classicCardBankStyle) {
        AlgerianBankCardCatalog.findById(userSettings.classicCardBankStyle)
    }

    val activeOfficialAccentTarget = remember(
        activeSlot,
        bankSpec,
        userSettings.visaCardProvider,
        userSettings.thirdCardEnabled,
        userSettings.thirdCardProvider
    ) {
        when (activeSlot) {
            CardHubSlot.CLASSIC -> officialClassicBorderAccent(bankSpec)
            CardHubSlot.VISA -> officialVisaBorderAccent(userSettings.visaCardProvider)
            CardHubSlot.THIRD -> if (userSettings.thirdCardEnabled) {
                officialVisaBorderAccent(userSettings.thirdCardProvider)
            } else {
                Color(0xFFF0B90B)
            }
        }
    }
    val activeOfficialAccent by animateColorAsState(
        targetValue = activeOfficialAccentTarget,
        animationSpec = tween(durationMillis = 320),
        label = "active_card_spotlight_accent"
    )

    val classicBankLabel = remember(bankSpec, isArabic) {
        if (bankSpec.id == "EDAHABIA") {
            if (isArabic) "الذهبية" else "Edahabia"
        } else {
            if (isArabic) bankSpec.shortCodeAr else bankSpec.shortCode
        }
    }

    data class HeroSlotDisplay(
        val balance: Double,
        val currencyCode: String,
        val label: String,
        val deltaPercent: Double?,
        val statusText: String?,
        val statusClick: (() -> Unit)?
    )

    val heroDisplay = remember(
        activeSlot,
        summary.totalBalance,
        strings.currencyCode,
        monthlyDeltaPercent,
        classicBankLabel,
        userSettings,
        binancePortfolioTotalUsd,
        binanceHoldingsCount,
        isArabic
    ) {
        when (activeSlot) {
            CardHubSlot.CLASSIC -> HeroSlotDisplay(
                balance = summary.totalBalance,
                currencyCode = strings.currencyCode,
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
                    HeroSlotDisplay(
                        balance = binancePortfolioTotalUsd,
                        currencyCode = "USD",
                        label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                        deltaPercent = null,
                        statusText = if (isArabic) "$binanceHoldingsCount عملة رقمية • المحفظة" else "$binanceHoldingsCount crypto holdings • Wallet",
                        statusClick = onOpenBinanceWallet
                    )
                } else {
                    HeroSlotDisplay(
                        balance = userSettings.visaCardBalance,
                        currencyCode = "USD",
                        label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                        deltaPercent = null,
                        statusText = if (isArabic) "تعديل رصيد البطاقة" else "Edit card balance",
                        statusClick = { openCardEditorWithStepUp { showEditVisaCardDialog = true } }
                    )
                }
            }
            CardHubSlot.THIRD -> {
                if (!userSettings.thirdCardEnabled) {
                    HeroSlotDisplay(
                        balance = 0.0,
                        currencyCode = "USD",
                        label = if (isArabic) "بطاقة ثالثة" else "Third Card",
                        deltaPercent = null,
                        statusText = if (isArabic) "+ إعداد البطاقة الآن" else "+ Setup card now",
                        statusClick = { showEditThirdCardDialog = true }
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
                        HeroSlotDisplay(
                            balance = binancePortfolioTotalUsd,
                            currencyCode = "USD",
                            label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                            deltaPercent = null,
                            statusText = if (isArabic) "$binanceHoldingsCount عملة رقمية • المحفظة" else "$binanceHoldingsCount crypto holdings • Wallet",
                            statusClick = onOpenBinanceWallet
                        )
                    } else {
                        HeroSlotDisplay(
                            balance = userSettings.thirdCardBalance,
                            currencyCode = "USD",
                            label = if (isArabic) "رصيد $providerName" else "$providerName Balance",
                            deltaPercent = null,
                            statusText = if (isArabic) "تعديل رصيد البطاقة" else "Edit card balance",
                            statusClick = { openCardEditorWithStepUp { showEditThirdCardDialog = true } }
                        )
                    }
                }
            }
        }
    }

    val localBackdrop = com.example.ui.components.LocalLiquidGlassBackdrop.current
    LaunchedEffect(localBackdrop) {
        if (localBackdrop != null) {
            snapshotFlow {
                listOf(collapseAnim.value, pagerState.currentPage, heroDisplay.balance, cardRevealAnim.value)
            }.collect { localBackdrop.invalidateBackdrop() }
        }
    }

    val activePeekSpec = remember(activeSlot, userSettings, bankSpec, isArabic) {
        when (activeSlot) {
            CardHubSlot.CLASSIC -> Triple(
                if (bankSpec.id == "EDAHABIA") strings.edahabiaCardTitle else if (isArabic) bankSpec.shortCodeAr else bankSpec.nameEn,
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
    }

    val openSlotAction: (CardHubSlot) -> Unit = { slot ->
        when (slot) {
            CardHubSlot.CLASSIC -> onOpenDashboard()
            CardHubSlot.VISA -> {
                if (userSettings.visaCardProvider.equals("BINANCE", ignoreCase = true)) {
                    onOpenBinanceWallet()
                } else {
                    onOpenVisaDetails(false)
                }
            }
            CardHubSlot.THIRD -> {
                if (!userSettings.thirdCardEnabled) {
                    showEditThirdCardDialog = true
                } else if (userSettings.thirdCardProvider.equals("BINANCE", ignoreCase = true)) {
                    onOpenBinanceWallet()
                } else {
                    onOpenVisaDetails(true)
                }
            }
        }
    }

    val editSlotAction: (CardHubSlot) -> Unit = { slot ->
        when (slot) {
            CardHubSlot.CLASSIC -> openCardEditorWithStepUp { showEditClassicCardDialog = true }
            CardHubSlot.VISA -> openCardEditorWithStepUp { showEditVisaCardDialog = true }
            CardHubSlot.THIRD -> {
                if (userSettings.thirdCardEnabled) {
                    openCardEditorWithStepUp { showEditThirdCardDialog = true }
                } else {
                    showEditThirdCardDialog = true
                }
            }
        }
    }

    fun stackedModelForSlot(slot: CardHubSlot): StackedCardDisplayModel {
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

    val cardAlpha = (1f - collapseFraction * 1.9f).coerceIn(0f, 1f)
    val peekAlpha = ((collapseFraction - 0.55f) / 0.45f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to palette.heroTop,
                    0.22f to palette.heroMid,
                    0.45f to palette.heroBottom,
                    1.0f to palette.heroBottom
                )
            )
            .nestedScroll(nestedScrollConnection)
    ) {
        // 1. Midnight-to-Royal-Indigo Header (Top Bar + Centered Balance + Delta Pill)
        val latestHeaderVerticalDrag by androidx.compose.runtime.rememberUpdatedState(::handleUnifiedVerticalDrag)
        val latestHeaderSettleCard by androidx.compose.runtime.rememberUpdatedState(::settleCardReveal)
        val latestHeaderSettleCollapse by androidx.compose.runtime.rememberUpdatedState(::settleSheetCollapse)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .onSizeChanged { measuredHeaderTopPx = it.height }
                .pointerInput(Unit) {
                    val velocityTracker = VelocityTracker()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var claimed = false
                        val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                            change.consume()
                            claimed = true
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            latestHeaderVerticalDrag(over, true)
                        }
                        if (drag != null && claimed) {
                            var pointerId = drag.id
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                    ?: event.changes.firstOrNull { it.pressed }
                                if (change == null || !change.pressed) break
                                pointerId = change.id
                                val dy = change.position.y - change.previousPosition.y
                                if (dy != 0f) {
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    latestHeaderVerticalDrag(dy, true)
                                }
                            }
                            val vy = velocityTracker.calculateVelocity().y
                            if (cardRevealAnim.value > 0.005f) latestHeaderSettleCard(vy)
                            if (collapseAnim.value in 1f..(maxCollapsePx - 1f)) latestHeaderSettleCollapse(vy)
                        }
                    }
                }
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CardHubHeroTopBar(
                avatarUrl = userAvatarUrl,
                displayName = userDisplayName,
                isArabic = isArabic,
                pendingAlertsCount = pendingSmsCount,
                hasUpdateAvailable = hasAppUpdateAvailable,
                onAvatarClick = onOpenDrawer,
                onOpenInsightsClick = onOpenInsights,
                onNotificationsClick = { onOpenBaridiMobSync() },
                onUpdateClick = onOpenUpdateDialog
            )

            Spacer(modifier = Modifier.height(((18f - 8f * revealEased) * (1f - collapseFraction)).coerceAtLeast(4f).dp))

            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val balanceSwipeThresholdPx = with(density) { 42.dp.toPx() }
            if (showSyncLoadingSkeleton) {
                HomeHeroBalanceSkeleton(
                    isArabic = isArabic,
                    collapseFraction = collapseFraction,
                    syncState = syncState,
                    isOnline = isOnline,
                    palette = palette
                )
            } else {
                AnimatedHeroBalanceDisplay(
                    balance = heroDisplay.balance,
                    currencyCode = heroDisplay.currencyCode,
                    monthlyDeltaPercent = heroDisplay.deltaPercent,
                    isArabic = isArabic,
                    collapseFraction = collapseFraction,
                    onToggleStealth = onToggleStealth,
                    balanceLabel = heroDisplay.label,
                    secondaryStatusText = heroDisplay.statusText,
                    onSecondaryStatusClick = heroDisplay.statusClick,
                    revealFraction = revealEased,
                    modifier = Modifier.pointerInput(orderedSlots.size, isRtl) {
                        var totalDragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDragX = 0f },
                            onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
                            onDragEnd = {
                                if (abs(totalDragX) >= balanceSwipeThresholdPx && orderedSlots.size > 1) {
                                    val step = if (totalDragX < 0f) {
                                        if (isRtl) -1 else 1
                                    } else {
                                        if (isRtl) 1 else -1
                                    }
                                    val nextPage = (pagerState.currentPage + step).coerceIn(0, orderedSlots.lastIndex)
                                    if (nextPage != pagerState.currentPage) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (realmKey.isNotEmpty()) {
                                            VaultDisplayStateStore.setCardHubPageIndex(context, realmKey, nextPage)
                                            VaultDisplayStateStore.setCardHubSlotName(context, realmKey, orderedSlotIds[nextPage])
                                        }
                                        scope.launch {
                                            pagerState.animateScrollToPage(nextPage)
                                        }
                                    }
                                }
                                totalDragX = 0f
                            },
                            onDragCancel = { totalDragX = 0f }
                        )
                    }
                )
            }
        }

        // Compact Peeking Card Strip shown only when scrolled/collapsed and synced
        if (peekAlpha > 0.02f && !showSyncLoadingSkeleton) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = (currentSheetTopDp - 34.dp).coerceAtLeast(statusBarTopDp + 52.dp))
                    .zIndex(1f)
                    .graphicsLayer { alpha = peekAlpha },
                contentAlignment = Alignment.TopCenter
            ) {
                CompactPeekingCardStrip(
                    cardLabel = activePeekSpec.first,
                    maskedDigits = activePeekSpec.second,
                    gradientColors = activePeekSpec.third,
                    isArabic = isArabic,
                    onClick = { openSlotAction(activeSlot) }
                )
            }
        }

        // 2. Curved White / Dark-Obsidian Content Sheet
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = currentSheetTopDp)
                .zIndex(1f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = palette.sheetBg,
            shadowElevation = androidx.compose.ui.unit.lerp(20.dp, 26.dp, revealEased)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val baseSheetPaddingDp = (72f - 54f * collapseFraction).coerceAtLeast(18f).dp
                val sheetTopContentPaddingDp = androidx.compose.ui.unit.lerp(baseSheetPaddingDp, 20.dp, revealEased)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .adaptiveContentWidth(dimens.contentMaxWidth),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = sheetTopContentPaddingDp,
                        bottom = effectiveOuterPadding.calculateBottomPadding() + 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            CardHubQuickActionsRow(
                                isArabic = isArabic,
                                palette = palette,
                                onDepositClick = onQuickDeposit,
                                onSwitchCardsClick = { showManageCardsDialog = true },
                                onWithdrawClick = onQuickWithdraw
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }

                        item(key = "hub_recent_tx_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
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
                                EmptyHubTransactionsCard(
                                    isArabic = isArabic,
                                    palette = palette,
                                    onAddDeposit = onQuickDeposit
                                )
                            }
                        } else {
                            items(
                                items = recentTransactions,
                                key = { tx -> "hub_tx_${tx.id}" }
                            ) { tx ->
                                SwipeableHubTransactionRow(
                                    transaction = tx,
                                    currencyCode = strings.currencyCode,
                                    isArabic = isArabic,
                                    palette = palette,
                                    isOpened = openedSwipeTxId == tx.id,
                                    onRevealChange = { open ->
                                        openedSwipeTxId = if (open) tx.id else if (openedSwipeTxId == tx.id) null else openedSwipeTxId
                                    },
                                    onEdit = { onEditTransaction(tx) },
                                    onDelete = {
                                        if (openedSwipeTxId == tx.id) openedSwipeTxId = null
                                        onDeleteTransaction(tx)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. 3-Layer Stacked Frosted Card Deck overlapping cleanly onto the curved sheet border
        if (cardAlpha > 0.02f) {
            val resolvedDeckTopDp = (deckTopOffsetDp - (with(density) { collapseAnim.value.toDp() } * 0.55f))
                .coerceAtLeast(statusBarTopDp + 52.dp)
            if (revealEased > 0.02f && !showSyncLoadingSkeleton) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = (resolvedDeckTopDp - 14.dp).coerceAtLeast(statusBarTopDp + 40.dp))
                        .height(258.dp)
                        .zIndex(1.5f)
                        .graphicsLayer { alpha = revealEased * 0.42f }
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
                        alpha = cardAlpha
                        val s = 1f - collapseFraction * 0.08f
                        scaleX = s
                        scaleY = s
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
                        cardModelForPage = { page -> stackedModelForSlot(orderedSlots[page]) },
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
                        onDragDelta = { dy ->
                            handleUnifiedVerticalDrag(dy)
                        },
                        onDragSettle = { velocityY ->
                            if (cardRevealAnim.value > 0.005f) settleCardReveal(velocityY)
                            if (collapseAnim.value in 1f..(maxCollapsePx - 1f)) settleSheetCollapse(velocityY)
                        },
                        onFoldRequest = {
                            isCardSettledOpen = false
                            crossedRevealThreshold = false
                            savedCardRevealed = false
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                cardRevealAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = revealSpringSpec
                                )
                            }
                        },
                        onCardClick = { page -> openSlotAction(orderedSlots[page]) },
                        onCardLongPress = { page -> editSlotAction(orderedSlots[page]) }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun ManageAndReorderCardsDialog(
    orderedSlots: List<CardHubSlot>,
    userSettings: UserSettings,
    isArabic: Boolean,
    isDark: Boolean,
    isScreenshotProtected: Boolean,
    onToggleScreenshotShield: () -> Unit,
    onUpdateCardOrder: (List<CardHubSlot>) -> Unit,
    onEditSlot: (CardHubSlot) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val bankSpec = AlgerianBankCardCatalog.findById(userSettings.classicCardBankStyle)

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            SafeCenteredDialogBackdrop(
                onDismiss = onDismiss,
                horizontalPadding = 20.dp,
                verticalPadding = 16.dp,
                maxWidth = 460.dp
            ) { _ ->
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.dialogBackground,
                    border = BorderStroke(1.dp, colors.glassBorder),
                    shadowElevation = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "إدارة وترتيب البطاقات" else "Manage & Order Cards",
                                color = colors.textPrimary,
                                fontFamily = font,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isArabic) "إغلاق" else "Close",
                                    tint = colors.textMuted
                                )
                            }
                        }

                        orderedSlots.forEachIndexed { index, slot ->
                            val (title, subtitle) = when (slot) {
                                CardHubSlot.CLASSIC -> {
                                    val titleTxt = if (isArabic) bankSpec.nameAr else bankSpec.nameEn
                                    val subTxt = formatCardDigitsDisplay(userSettings.classicCardNumber, isStealth)
                                    titleTxt to subTxt
                                }
                                CardHubSlot.VISA -> {
                                    val titleTxt = when (userSettings.visaCardProvider.uppercase()) {
                                        "REDOTPAY" -> if (isArabic) "بطاقة RedotPay" else "RedotPay Visa"
                                        "BYBIT" -> if (isArabic) "بطاقة Bybit" else "Bybit Card"
                                        "BINANCE" -> if (isArabic) "بطاقة Binance" else "Binance Card"
                                        else -> if (isArabic) "بطاقة Visa الدولية" else "International Visa"
                                    }
                                    val subTxt = formatCardDigitsDisplay(userSettings.visaCardNumber, isStealth)
                                    titleTxt to subTxt
                                }
                                CardHubSlot.THIRD -> {
                                    if (userSettings.thirdCardEnabled) {
                                        val titleTxt = if (isArabic) "البطاقة الثالثة • ${userSettings.thirdCardProvider}" else "Third Card • ${userSettings.thirdCardProvider}"
                                        titleTxt to formatCardDigitsDisplay(userSettings.thirdCardNumber, isStealth)
                                    } else {
                                        (if (isArabic) "إضافة بطاقة ثالثة" else "Add Third Card") to
                                            (if (isArabic) "اضغط لإعداد بطاقة جديدة" else "Tap edit to add a 3rd card")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.glassSurface)
                                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        color = colors.textPrimary,
                                        fontFamily = font,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitle,
                                        color = colors.textMuted,
                                        fontFamily = font,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val updated = CardHubOrder.moveUp(orderedSlots, slot)
                                        if (updated != orderedSlots) onUpdateCardOrder(updated)
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("card_move_up_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = if (isArabic) "تقديم" else "Move earlier",
                                        tint = if (index > 0) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = CardHubOrder.moveDown(orderedSlots, slot)
                                        if (updated != orderedSlots) onUpdateCardOrder(updated)
                                    },
                                    enabled = index < orderedSlots.lastIndex,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("card_move_down_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (isArabic) "تأخير" else "Move later",
                                        tint = if (index < orderedSlots.lastIndex) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = { onEditSlot(slot) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = if (isArabic) "تعديل البطاقة" else "Edit card",
                                        tint = colors.primaryNeon,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.glassBorderSubtle)

                        // Quick Shield Protection row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.glassSurface)
                                .clickable(onClick = onToggleScreenshotShield)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("cards_hub_shield_top_button"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (isScreenshotProtected) colors.adaptiveEmerald else colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isArabic) "حماية منع تصوير الشاشة" else "Screenshot Shield",
                                    color = colors.textPrimary,
                                    fontFamily = font,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (isScreenshotProtected) {
                                    if (isArabic) "مفعّلة" else "ON"
                                } else {
                                    if (isArabic) "معطّلة" else "OFF"
                                },
                                color = if (isScreenshotProtected) colors.adaptiveEmerald else colors.textMuted,
                                fontFamily = font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}


