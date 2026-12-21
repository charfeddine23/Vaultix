package com.example.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.CardHubSlot
import com.example.data.VaultDisplayStateStore
import com.example.ui.components.AnimatedHeroBalanceDisplay
import com.example.ui.components.CardHubHeroTopBar
import com.example.ui.components.CardHubSurfacePalette
import com.example.ui.components.HomeHeroBalanceSkeleton
import com.example.viewmodel.SyncState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
internal fun CardsHubHeroHeader(
    userAvatarUrl: String?,
    userDisplayName: String,
    isArabic: Boolean,
    pendingSmsCount: Int,
    hasAppUpdateAvailable: Boolean,
    showSyncLoadingSkeleton: Boolean,
    syncState: SyncState,
    isOnline: Boolean,
    palette: CardHubSurfacePalette,
    heroDisplay: CardsHubHeroSlotDisplay,
    collapseFraction: Float,
    revealEased: Float,
    orderedSlots: List<CardHubSlot>,
    orderedSlotIds: List<String>,
    pagerState: PagerState,
    realmKey: String,
    scope: CoroutineScope,
    haptic: HapticFeedback,
    hasActiveCardReveal: () -> Boolean,
    isCollapseInTransition: () -> Boolean,
    onMeasuredHeaderHeightPx: (Int) -> Unit,
    onVerticalDrag: (Float, Boolean) -> Float,
    onSettleCardReveal: (Float) -> Unit,
    onSettleSheetCollapse: (Float) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenBaridiMobSync: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onToggleStealth: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val latestHeaderVerticalDrag by rememberUpdatedState(onVerticalDrag)
    val latestHeaderSettleCard by rememberUpdatedState(onSettleCardReveal)
    val latestHeaderSettleCollapse by rememberUpdatedState(onSettleSheetCollapse)

    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .onSizeChanged { onMeasuredHeaderHeightPx(it.height) }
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
                        if (hasActiveCardReveal()) latestHeaderSettleCard(vy)
                        if (isCollapseInTransition()) latestHeaderSettleCollapse(vy)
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
            onNotificationsClick = onOpenBaridiMobSync,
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
}
