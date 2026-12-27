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
import com.example.ui.components.TransactionDetailsDialog
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.components.formatCardDigitsDisplay
import com.example.ui.components.hubDisplayFont
import com.example.ui.components.officialClassicBorderAccent
import com.example.ui.components.officialVisaBorderAccent
import com.example.ui.components.rememberCardHubPalette
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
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
    var viewingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var deletingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    val disableMotion = userSettings.reduceMotionEnabled || userSettings.powerSavingModeEnabled
    val entranceProgress = remember {
        Animatable(if (disableMotion || CardsHubEntranceState.hasAnimatedInProcess) 1f else 0f)
    }
    val entranceSlidePx = remember(density) { with(density) { 18.dp.toPx() } }
    LaunchedEffect(disableMotion) {
        if (disableMotion) {
            CardsHubEntranceState.hasAnimatedInProcess = true
            entranceProgress.snapTo(1f)
        } else if (!CardsHubEntranceState.hasAnimatedInProcess) {
            CardsHubEntranceState.hasAnimatedInProcess = true
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))
            )
        }
    }

    BackHandler(enabled = showManageCardsDialog) {
        showManageCardsDialog = false
    }
    BackHandler(enabled = openedSwipeTxId != null && !showManageCardsDialog) {
        openedSwipeTxId = null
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

    // Spending percentage relative to available income (current cycle income, or total income if none logged this cycle)
    val monthlyDeltaPercent = remember(transactions, userSettings.salaryPayday) {
        if (transactions.isEmpty()) {
            null
        } else {
            val (cycleStartMillis, cycleEndMillis) = computeSalaryCycleBoundsMillis(
                referenceMillis = System.currentTimeMillis(),
                paydayOfMonth = userSettings.salaryPayday
            )
            var monthIncome = 0.0
            var monthExpense = 0.0
            var totalIncome = 0.0
            transactions.forEach { tx ->
                if (tx.type == TransactionType.INCOME) {
                    totalIncome += tx.amount
                }
                if (tx.dateMillis in cycleStartMillis until cycleEndMillis) {
                    if (tx.type == TransactionType.INCOME) monthIncome += tx.amount else monthExpense += tx.amount
                }
            }
            val incomeBase = if (monthIncome > 0.0) monthIncome else totalIncome
            if (incomeBase <= 0.0) {
                null
            } else {
                ((monthExpense / incomeBase) * 100.0).coerceIn(0.0, 999.0)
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
        resolveCardsHubHeroSlotDisplay(
            activeSlot = activeSlot,
            summary = summary,
            currencyCode = strings.currencyCode,
            monthlyDeltaPercent = monthlyDeltaPercent,
            classicBankLabel = classicBankLabel,
            userSettings = userSettings,
            binancePortfolioTotalUsd = binancePortfolioTotalUsd,
            binanceHoldingsCount = binanceHoldingsCount,
            isArabic = isArabic,
            onOpenBinanceWallet = onOpenBinanceWallet,
            onEditVisaCard = { openCardEditorWithStepUp { showEditVisaCardDialog = true } },
            onEditThirdCard = { needsStepUp ->
                if (needsStepUp) openCardEditorWithStepUp { showEditThirdCardDialog = true }
                else showEditThirdCardDialog = true
            }
        )
    }

    val localBackdrop = com.example.ui.components.LocalLiquidGlassBackdrop.current
    LaunchedEffect(localBackdrop) {
        if (localBackdrop != null) {
            snapshotFlow {
                listOf((collapseAnim.value / 16f).toInt(), pagerState.currentPage, heroDisplay.balance, (cardRevealAnim.value * 20f).toInt())
            }.collect { localBackdrop.invalidateBackdrop() }
        }
    }

    val activePeekSpec = remember(activeSlot, userSettings, bankSpec, strings.edahabiaCardTitle, isArabic) {
        resolveCardsHubActivePeekSpec(
            activeSlot = activeSlot,
            userSettings = userSettings,
            bankSpec = bankSpec,
            edahabiaCardTitle = strings.edahabiaCardTitle,
            isArabic = isArabic
        )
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val e = staggeredEntranceFactor(entranceProgress.value, start = 0f, duration = 0.42f)
                    alpha = 0.85f + 0.15f * e
                    translationY = (1f - e) * (entranceSlidePx * 0.4f)
                }
        ) {
            CardsHubHeroHeader(
                userAvatarUrl = userAvatarUrl,
                userDisplayName = userDisplayName,
                isArabic = isArabic,
                pendingSmsCount = pendingSmsCount,
                hasAppUpdateAvailable = hasAppUpdateAvailable,
                showSyncLoadingSkeleton = showSyncLoadingSkeleton,
                syncState = syncState,
                isOnline = isOnline,
                palette = palette,
                heroDisplay = heroDisplay,
                collapseFraction = collapseFraction,
                revealEased = revealEased,
                orderedSlots = orderedSlots,
                orderedSlotIds = orderedSlotIds,
                pagerState = pagerState,
                realmKey = realmKey,
                scope = scope,
                haptic = haptic,
                hasActiveCardReveal = { cardRevealAnim.value > 0.005f },
                isCollapseInTransition = { collapseAnim.value in 1f..(maxCollapsePx - 1f) },
                onMeasuredHeaderHeightPx = { measuredHeaderTopPx = it },
                onVerticalDrag = { dy, allowRevealOpen -> handleUnifiedVerticalDrag(dy, allowRevealOpen) },
                onSettleCardReveal = { vy -> settleCardReveal(vy) },
                onSettleSheetCollapse = { vy -> settleSheetCollapse(vy) },
                onOpenDrawer = onOpenDrawer,
                onOpenInsights = onOpenInsights,
                onOpenBaridiMobSync = { onOpenBaridiMobSync() },
                onOpenUpdateDialog = onOpenUpdateDialog,
                onToggleStealth = onToggleStealth
            )
        }

        // Compact Peeking Card Strip shown only when scrolled/collapsed and synced (GPU-translated)
        val collapsedPeekTopDp = (collapsedSheetTopDp - 34.dp).coerceAtLeast(statusBarTopDp + 52.dp)
        if (peekAlpha > 0.02f && !showSyncLoadingSkeleton) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = collapsedPeekTopDp)
                    .zIndex(1.2f)
                    .graphicsLayer {
                        alpha = peekAlpha
                        translationY = with(density) {
                            ((currentSheetTopDp - 34.dp).coerceAtLeast(collapsedPeekTopDp) - collapsedPeekTopDp).toPx()
                        }
                    },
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

        // 2. Curved White / Dark-Obsidian Content Sheet (GPU-translated, zero relayout during drag)
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = collapsedSheetTopDp)
                .zIndex(1f)
                .graphicsLayer {
                    val e = staggeredEntranceFactor(entranceProgress.value, start = 0.08f, duration = 0.44f)
                    val sheetDragPx = with(density) {
                        (currentSheetTopDp - collapsedSheetTopDp).coerceAtLeast(0.dp).toPx()
                    }
                    translationY = sheetDragPx + (1f - e) * (entranceSlidePx * 0.7f)
                },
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
                    cardsHubSheetItems(
                        isOnline = isOnline,
                        syncState = syncState,
                        isSyncing = isSyncing,
                        showSyncLoadingSkeleton = showSyncLoadingSkeleton,
                        isArabic = isArabic,
                        currencyCode = strings.currencyCode,
                        font = font,
                        palette = palette,
                        recentTransactions = recentTransactions,
                        openedSwipeTxId = openedSwipeTxId,
                        onOpenedSwipeTxIdChange = { openedSwipeTxId = it },
                        onRetrySync = onRetrySync,
                        onQuickDeposit = onQuickDeposit,
                        onSwitchCardsClick = { showManageCardsDialog = true },
                        onQuickWithdraw = onQuickWithdraw,
                        onOpenDashboard = onOpenDashboard,
                        onViewTransaction = { tx ->
                            openedSwipeTxId = null
                            viewingTransaction = tx
                        },
                        onEditTransaction = { tx ->
                            openedSwipeTxId = null
                            onEditTransaction(tx)
                        },
                        onDeleteTransaction = { tx ->
                            openedSwipeTxId = null
                            deletingTransaction = tx
                        },
                        entranceProgress = { entranceProgress.value },
                        entranceSlidePx = entranceSlidePx
                    )
                }
            }
        }

        // 3. 3-Layer Stacked Frosted Card Deck overlapping cleanly onto the curved sheet border
        if (cardAlpha > 0.02f) {
            val resolvedDeckTopDp = (deckTopOffsetDp - (with(density) { collapseAnim.value.toDp() } * 0.55f))
                .coerceAtLeast(statusBarTopDp + 52.dp)
            CardsHubStackedDeckOverlay(
                resolvedDeckTopDp = resolvedDeckTopDp,
                statusBarTopDp = statusBarTopDp,
                revealEased = revealEased,
                revealFraction = revealFraction,
                collapseFraction = collapseFraction,
                cardAlpha = cardAlpha,
                showSyncLoadingSkeleton = showSyncLoadingSkeleton,
                activeOfficialAccent = activeOfficialAccent,
                palette = palette,
                pagerState = pagerState,
                orderedSlots = orderedSlots,
                summary = summary,
                userSettings = userSettings,
                bankSpec = bankSpec,
                binancePortfolioTotalUsd = binancePortfolioTotalUsd,
                binanceHoldingsCount = binanceHoldingsCount,
                isArabic = isArabic,
                isDark = isDark,
                onDragDelta = { dy -> handleUnifiedVerticalDrag(dy) },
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
                onCardLongPress = { page -> editSlotAction(orderedSlots[page]) },
                entranceProgress = { entranceProgress.value },
                entranceSlidePx = entranceSlidePx
            )
        }

        viewingTransaction?.let { tx ->
            TransactionDetailsDialog(
                transaction = tx,
                onDismiss = { viewingTransaction = null }
            )
        }

        deletingTransaction?.let { tx ->
            ContextualVaultItemDeleteDialog(
                title = tx.title.ifBlank { if (isArabic) "معاملة" else "Transaction" },
                subtitle = isolateLtr(formatDzd(tx.amount, strings.currencyCode)),
                preset = null,
                isArabic = isArabic,
                onConfirmDelete = {
                    deletingTransaction = null
                    onDeleteTransaction(tx)
                },
                onDismiss = { deletingTransaction = null }
            )
        }
    }
    }
}


