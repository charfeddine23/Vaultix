package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared RTL/LTR-aware horizontal swipe-to-reveal Edit & Delete row wrapper matching CardHub.
 */
internal val LocalIsSwipeRowDragging = compositionLocalOf { false }

@Composable
fun AuraSwipeableActionContainer(
    itemKey: Any,
    isOpened: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    editTag: String? = null,
    deleteTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isArabic = AppStrings.current is ArabicStrings
    val palette = rememberAuraPalette()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val revealWidthDp = 122.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }
    val maxOverscrollPx = with(density) { 16.dp.toPx() }
    val slideOffsetPx = with(density) { 12.dp.toPx() }
    val swipeSign = if (isRtl) 1f else -1f
    val maxOffsetPx = swipeSign * revealWidthPx

    val offsetX = remember(itemKey) { Animatable(0f) }
    val isDraggingState = remember(itemKey) { mutableStateOf(false) }

    LaunchedEffect(isOpened, isRtl) {
        val target = if (isOpened) maxOffsetPx else 0f
        if (abs(offsetX.value - target) > 1f) {
            offsetX.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f)
            )
        }
    }

    val revealedPx = abs(offsetX.value)
    val openProgress = (revealedPx / revealWidthPx).coerceIn(0f, 1f)
    val deleteRaw = ((openProgress - 0.22f) / 0.42f).coerceIn(0f, 1f)
    val deleteEase = 1f - (1f - deleteRaw) * (1f - deleteRaw) * (1f - deleteRaw)
    val deletePop = if (deleteRaw <= 0f) 0f else {
        val t = deleteRaw - 1f
        1f + 2.1f * t * t * t + 1.1f * t * t
    }.coerceIn(0f, 1.08f)
    val editRaw = ((openProgress - 0.46f) / 0.42f).coerceIn(0f, 1f)
    val editEase = 1f - (1f - editRaw) * (1f - editRaw) * (1f - editRaw)
    val editPop = if (editRaw <= 0f) 0f else {
        val t = editRaw - 1f
        1f + 2.1f * t * t * t + 1.1f * t * t
    }.coerceIn(0f, 1.08f)
    val actionsInteractive = openProgress >= 0.65f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(18.dp))
    ) {
        if (openProgress > 0.20f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editRaw > 0.01f) {
                    val editShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                alpha = editEase
                                val s = 0.5f + 0.5f * editPop
                                scaleX = s
                                scaleY = s
                                translationX = -swipeSign * (1f - editEase) * slideOffsetPx
                            }
                            .clip(editShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF5628FA), Color(0xFF7C3AED))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.22f), editShape)
                            .clickable(enabled = actionsInteractive) {
                                onRevealChange(false)
                                onEdit()
                            }
                            .then(if (editTag != null) Modifier.testTag(editTag) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = if (isArabic) "تعديل" else "Edit",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (deleteRaw > 0.01f) {
                    val deleteShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                alpha = deleteEase
                                val s = 0.5f + 0.5f * deletePop
                                scaleX = s
                                scaleY = s
                                translationX = -swipeSign * (1f - deleteEase) * slideOffsetPx
                            }
                            .clip(deleteShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFFEF4444), Color(0xFFDC2626))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.22f), deleteShape)
                            .clickable(enabled = actionsInteractive) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRevealChange(false)
                                onDelete()
                            }
                            .then(if (deleteTag != null) Modifier.testTag(deleteTag) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = if (isArabic) "حذف" else "Delete",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .zIndex(1f)
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(18.dp))
                .background(palette.cardBackground)
                .pointerInput(itemKey, isRtl) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDraggingState.value = true
                        },
                        onDragEnd = {
                            isDraggingState.value = false
                            scope.launch {
                                val openThreshold = revealWidthPx * 0.42f
                                val shouldOpen = abs(offsetX.value) >= openThreshold
                                if (shouldOpen != isOpened) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onRevealChange(shouldOpen)
                                offsetX.animateTo(
                                    targetValue = if (shouldOpen) maxOffsetPx else 0f,
                                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
                                )
                            }
                        },
                        onDragCancel = {
                            isDraggingState.value = false
                            scope.launch {
                                val target = if (isOpened) maxOffsetPx else 0f
                                offsetX.animateTo(target, spring(dampingRatio = 0.88f, stiffness = 460f))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            if (!isDraggingState.value) isDraggingState.value = true
                            scope.launch {
                                val next = offsetX.value + dragAmount
                                val clamped = if (isRtl) {
                                    when {
                                        next < 0f -> 0f
                                        next <= revealWidthPx -> next
                                        else -> revealWidthPx + ((next - revealWidthPx) * 0.25f).coerceAtMost(maxOverscrollPx)
                                    }
                                } else {
                                    when {
                                        next > 0f -> 0f
                                        next >= -revealWidthPx -> next
                                        else -> -revealWidthPx + ((next + revealWidthPx) * 0.25f).coerceAtLeast(-maxOverscrollPx)
                                    }
                                }
                                offsetX.snapTo(clamped)
                            }
                        }
                    )
                }
        ) {
            CompositionLocalProvider(LocalIsSwipeRowDragging provides isDraggingState.value) {
                content()
            }
        }
    }
}
