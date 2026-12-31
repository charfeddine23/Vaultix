package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.data.TransactionEntity
import com.example.data.UserSettings
import com.example.data.VaultDisplayStateStore
import com.example.data.CardHubSlot
import com.example.ui.components.EditCardDialog
import com.example.ui.components.EditVisaCardDialog
import com.example.ui.components.TransactionDetailsDialog
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

internal class CardsHubMotionState(
    val cardRevealAnim: Animatable<Float, *>,
    val collapseAnim: Animatable<Float, *>,
    val revealFraction: Float,
    val revealEased: Float,
    val collapseFraction: Float,
    val maxCollapsePx: Float,
    val expandedSheetTopDp: Dp,
    val deckTopOffsetDp: Dp,
    val currentSheetTopDp: Dp,
    val nestedScrollConnection: NestedScrollConnection,
    val handleUnifiedVerticalDrag: (dy: Float, allowRevealOpen: Boolean) -> Float,
    val settleCardReveal: (velocityY: Float) -> Unit,
    val settleSheetCollapse: (velocityY: Float) -> Unit,
    val foldCardReveal: () -> Unit
)

private fun applyRubberBandReveal(raw: Float): Float {
    return if (raw > 1f) {
        val extra = raw - 1f
        1f + (extra / (1f + extra * 3.8f)) * 0.11f
    } else {
        raw.coerceAtLeast(0f)
    }
}

@Composable
internal fun rememberCardsHubMotionState(
    realmKey: String,
    screenHeightDp: Dp,
    statusBarTopDp: Dp,
    expandedHeaderTopDp: Dp,
    collapsedSheetTopDp: Dp,
    reduceMotion: Boolean,
    showManageCardsDialog: Boolean,
    scope: CoroutineScope,
    haptic: HapticFeedback
): CardsHubMotionState {
    val context = LocalContext.current
    val density = LocalDensity.current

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
    val revealSpringSpec: AnimationSpec<Float> = remember(reduceMotion) {
        if (reduceMotion) tween(durationMillis = 160, easing = FastOutSlowInEasing)
        else spring(dampingRatio = 0.95f, stiffness = 175f)
    }
    val collapseSpringSpec: AnimationSpec<Float> = remember(reduceMotion) {
        if (reduceMotion) tween(durationMillis = 160, easing = FastOutSlowInEasing)
        else spring(dampingRatio = 0.94f, stiffness = 230f)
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

    val minVisibleSheetDp = if (screenHeightDp < 540.dp) 128.dp else 180.dp
    val maxBaseExpandedSheetTopDp = (screenHeightDp - minVisibleSheetDp).coerceAtLeast(collapsedSheetTopDp + 16.dp)
    val targetMidSheetTopDp = screenHeightDp * 0.435f
    val baseExpandedSheetTopDp = minOf(maxOf(expandedHeaderTopDp + 86.dp, targetMidSheetTopDp), maxBaseExpandedSheetTopDp)
    val baseDeckTopOffsetDp = (baseExpandedSheetTopDp - 78.dp).coerceAtLeast(statusBarTopDp + 52.dp)

    val maxAllowedRevealedSheetTop = (screenHeightDp - 148.dp).coerceAtLeast(baseExpandedSheetTopDp)
    val desiredRevealedSheetTop = minOf(baseExpandedSheetTopDp + 194.dp, maxAllowedRevealedSheetTop)
    val revealedDeckTop = minOf(baseDeckTopOffsetDp + 4.dp, desiredRevealedSheetTop - 258.dp)
        .coerceAtLeast(statusBarTopDp + 52.dp)

    val expandedSheetTopDp = lerp(baseExpandedSheetTopDp, desiredRevealedSheetTop, revealEased) + overshootDp
    val deckTopOffsetDp = lerp(baseDeckTopOffsetDp, revealedDeckTop, revealEased) + (overshootDp * 0.35f)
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

    fun foldCardReveal() {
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

    return CardsHubMotionState(
        cardRevealAnim = cardRevealAnim,
        collapseAnim = collapseAnim,
        revealFraction = revealFraction,
        revealEased = revealEased,
        collapseFraction = collapseFraction,
        maxCollapsePx = maxCollapsePx,
        expandedSheetTopDp = expandedSheetTopDp,
        deckTopOffsetDp = deckTopOffsetDp,
        currentSheetTopDp = currentSheetTopDp,
        nestedScrollConnection = nestedScrollConnection,
        handleUnifiedVerticalDrag = ::handleUnifiedVerticalDrag,
        settleCardReveal = ::settleCardReveal,
        settleSheetCollapse = ::settleSheetCollapse,
        foldCardReveal = ::foldCardReveal
    )
}

@Composable
internal fun CardsHubDialogsHost(
    userSettings: UserSettings,
    orderedSlots: List<CardHubSlot>,
    isArabic: Boolean,
    isDark: Boolean,
    isScreenshotBlocked: Boolean,
    currencyCode: String,
    showEditClassicCardDialog: Boolean,
    showEditVisaCardDialog: Boolean,
    showEditThirdCardDialog: Boolean,
    showManageCardsDialog: Boolean,
    viewingTransaction: TransactionEntity?,
    deletingTransaction: TransactionEntity?,
    onDismissClassicDialog: () -> Unit,
    onDismissVisaDialog: () -> Unit,
    onDismissThirdDialog: () -> Unit,
    onDismissManageDialog: () -> Unit,
    onDismissViewingTx: () -> Unit,
    onDismissDeletingTx: () -> Unit,
    onOpenClassicWithStepUp: () -> Unit,
    onOpenVisaWithStepUp: () -> Unit,
    onOpenThirdWithStepUp: () -> Unit,
    onOpenThirdDirect: () -> Unit,
    onUpdateClassicCard: (holderName: String, cardNumber: String, expiryDate: String, cvc: String, bankStyle: String) -> Unit,
    onUpdateVisaCard: (provider: String, holderName: String, cardNumber: String, expiryDate: String, cvc: String, balance: Double) -> Unit,
    onUpdateThirdCard: (provider: String, holderName: String, cardNumber: String, expiryDate: String, cvc: String, balance: Double) -> Unit,
    onRemoveThirdCard: () -> Unit,
    onUpdateCardOrder: (List<CardHubSlot>) -> Unit,
    onToggleScreenshotShield: () -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit
) {
    if (showEditClassicCardDialog) {
        EditCardDialog(
            currentBankStyle = userSettings.classicCardBankStyle,
            currentHolderName = userSettings.classicCardHolderName,
            currentCardNumber = userSettings.classicCardNumber,
            currentExpiry = userSettings.classicCardExpiry,
            currentCvc = userSettings.classicCardCvc,
            secureScreenshots = isScreenshotBlocked,
            onDismiss = onDismissClassicDialog,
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
            onDismiss = onDismissVisaDialog,
            onSave = { provider, name, number, expiry, cvc, balance ->
                onUpdateVisaCard(provider, name, number, expiry, cvc, balance)
                onDismissVisaDialog()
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
            onDismiss = onDismissThirdDialog,
            onSave = { provider, name, number, expiry, cvc, balance ->
                onUpdateThirdCard(provider, name, number, expiry, cvc, balance)
                onDismissThirdDialog()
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
                onDismissManageDialog()
                when (slot) {
                    CardHubSlot.CLASSIC -> onOpenClassicWithStepUp()
                    CardHubSlot.VISA -> onOpenVisaWithStepUp()
                    CardHubSlot.THIRD -> {
                        if (userSettings.thirdCardEnabled) onOpenThirdWithStepUp()
                        else onOpenThirdDirect()
                    }
                }
            },
            onDismiss = onDismissManageDialog
        )
    }

    viewingTransaction?.let { tx ->
        TransactionDetailsDialog(
            transaction = tx,
            onDismiss = onDismissViewingTx
        )
    }

    deletingTransaction?.let { tx ->
        ContextualVaultItemDeleteDialog(
            title = tx.title.ifBlank { if (isArabic) "معاملة" else "Transaction" },
            subtitle = isolateLtr(formatDzd(tx.amount, currencyCode)),
            preset = null,
            isArabic = isArabic,
            onConfirmDelete = {
                onDismissDeletingTx()
                onDeleteTransaction(tx)
            },
            onDismiss = onDismissDeletingTx
        )
    }
}
