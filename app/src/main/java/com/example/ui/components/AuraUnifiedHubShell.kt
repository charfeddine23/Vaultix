package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import kotlinx.coroutines.launch
import kotlin.math.abs

internal data class AuraHubTopAction(
    val icon: ImageVector,
    val contentDescription: String,
    val isHighlighted: Boolean = false,
    val hasBadgeDot: Boolean = false,
    val badgeDotColor: Color = Color(0xFF22C55E),
    val testTag: String = "",
    val onClick: () -> Unit
)

@Composable
internal fun AuraUnifiedHubTopBar(
    title: String,
    avatarUrl: String?,
    displayName: String,
    isArabic: Boolean,
    actions: List<AuraHubTopAction>,
    onAvatarClick: () -> Unit,
    hasContextualActions: Boolean = false,
    onContextualEdit: () -> Unit = {},
    onContextualDelete: () -> Unit = {},
    onClearContextualActions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current
    val avatarBitmap = rememberCachedAvatarBitmap(avatarUrl)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: User Avatar (opens Navigation Drawer)
        Box(
            modifier = Modifier
                .size(44.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 24.dp, color = Color.White),
                    role = Role.Button,
                    onClick = onAvatarClick
                )
                .testTag("top_bar_logo_menu_button"),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = if (isArabic) "القائمة والحساب" else "Account and menu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"
                Text(
                    text = initial,
                    color = Color.White,
                    fontFamily = font,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Center: Sleek Frosted Screen Title Pill
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .heightIn(max = 34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasContextualActions) {
                        if (isArabic) "العنصر المحدد" else "Selected Item"
                    } else {
                        title
                    },
                    color = Color.White.copy(alpha = 0.94f),
                    fontFamily = font,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }

        // Right: Contextual Edit/Delete/Close OR Circular Frosted Utility Buttons
        AnimatedContent(
            targetState = hasContextualActions,
            transitionSpec = {
                if (reduceMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(120, delayMillis = 60, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.92f, animationSpec = tween(120, delayMillis = 60, easing = FastOutSlowInEasing))) togetherWith
                        fadeOut(tween(60, easing = FastOutSlowInEasing))
                }
            },
            label = "unified_top_bar_actions"
        ) { showContextual ->
            if (showContextual) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val editDesc = if (isArabic) "تعديل العنصر المحدد" else "Edit selected item"
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8).copy(alpha = 0.24f))
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 22.dp, color = Color.White),
                                role = Role.Button,
                                onClickLabel = editDesc,
                                onClick = onContextualEdit
                            )
                            .testTag("top_bar_contextual_edit_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = editDesc,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    val deleteDesc = if (isArabic) "حذف العنصر المحدد" else "Delete selected item"
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444).copy(alpha = 0.26f))
                            .border(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.65f), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 22.dp, color = Color.White),
                                role = Role.Button,
                                onClickLabel = deleteDesc,
                                onClick = onContextualDelete
                            )
                            .testTag("top_bar_contextual_delete_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = deleteDesc,
                            tint = Color(0xFFFECACA),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    val clearDesc = if (isArabic) "إلغاء التحديد" else "Clear selection"
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 22.dp, color = Color.White),
                                role = Role.Button,
                                onClickLabel = clearDesc,
                                onClick = onClearContextualActions
                            )
                            .testTag("top_bar_contextual_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = clearDesc,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    actions.forEach { action ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(
                                    if (action.isHighlighted) Color.White.copy(alpha = 0.22f)
                                    else Color.White.copy(alpha = 0.09f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (action.isHighlighted) Color.White.copy(alpha = 0.50f)
                                    else Color.White.copy(alpha = 0.16f),
                                    shape = CircleShape
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 22.dp, color = Color.White),
                                    role = Role.Button,
                                    onClick = action.onClick
                                )
                                .then(
                                    if (action.testTag.isNotBlank()) Modifier.testTag(action.testTag)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.contentDescription,
                                tint = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.size(20.dp)
                            )
                            if (action.hasBadgeDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 8.dp, end = 8.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(action.badgeDotColor)
                                        .border(1.dp, Color(0xFF0A081E), CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AuraUnifiedHeroMetricDisplay(
    topLabel: String,
    primaryValue: String,
    isArabic: Boolean,
    collapseFraction: Float,
    modifier: Modifier = Modifier,
    decimalSuffix: String = "",
    unitSuffix: String = "",
    topLabelIcon: ImageVector? = null,
    onTopLabelClick: (() -> Unit)? = null,
    statusPillText: String? = null,
    statusPillIcon: ImageVector? = null,
    statusPillTint: Color = Color.White.copy(alpha = 0.90f),
    onStatusPillClick: (() -> Unit)? = null,
    isLtrValue: Boolean = true,
    onSwipeStep: ((Int) -> Unit)? = null
) {
    val font = hubDisplayFont(isArabic)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val expandedAlpha = (1f - collapseFraction * 1.65f).coerceIn(0f, 1f)
    val heroCollapseAlpha = (1f - collapseFraction * 2.25f).coerceIn(0f, 1f)
    val heroTranslationPx = with(density) { -14.dp.toPx() } * collapseFraction

    val baseSp = when {
        primaryValue.length <= 7 -> 52f
        primaryValue.length <= 9 -> 45f
        else -> 39f
    }
    val targetFontSp = (baseSp - collapseFraction * 20f).coerceAtLeast(24f)
    val textMeasurer = rememberTextMeasurer()
    val swipeThresholdPx = with(density) { 40.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = heroCollapseAlpha
                translationY = heroTranslationPx
            }
            .then(
                if (onSwipeStep != null) {
                    Modifier.pointerInput(isRtl, onSwipeStep) {
                        var dragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dragX = 0f },
                            onHorizontalDrag = { _, delta -> dragX += delta },
                            onDragEnd = {
                                if (abs(dragX) >= swipeThresholdPx) {
                                    val step = if (dragX < 0f) {
                                        if (isRtl) -1 else 1
                                    } else {
                                        if (isRtl) 1 else -1
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSwipeStep(step)
                                }
                                dragX = 0f
                            },
                            onDragCancel = { dragX = 0f }
                        )
                    }
                } else Modifier
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top label row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .heightIn(min = 24.dp)
                .clip(CircleShape)
                .then(
                    if (onTopLabelClick != null) {
                        Modifier.clickable(
                            enabled = heroCollapseAlpha > 0.2f,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White),
                            onClick = onTopLabelClick
                        )
                    } else Modifier
                )
                .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
            AnimatedContent(
                targetState = topLabel,
                transitionSpec = { fadeIn(tween(120, delayMillis = 60)) togetherWith fadeOut(tween(60)) },
                label = "unified_hero_top_label"
            ) { text ->
                Text(
                    text = text,
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = font,
                    fontSize = (14f - collapseFraction * 1.5f).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (topLabelIcon != null) {
                Icon(
                    imageVector = topLabelIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Giant centered KPI Value
        val layoutDir = if (isLtrValue) LayoutDirection.Ltr else LocalLayoutDirection.current
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((72f - collapseFraction * 32f).dp)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val maxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

                fun buildMetricAnnotated(baseFontSp: Float) = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.1).sp
                        )
                    ) {
                        append(primaryValue)
                    }
                    if (decimalSuffix.isNotEmpty()) {
                        withStyle(
                            SpanStyle(
                                color = Color.White.copy(alpha = 0.62f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (baseFontSp * 0.70f).sp
                            )
                        ) {
                            append(decimalSuffix)
                        }
                    }
                    if (unitSuffix.isNotEmpty()) {
                        withStyle(
                            SpanStyle(
                                color = Color.White.copy(alpha = 0.84f),
                                fontWeight = FontWeight.Bold,
                                fontSize = (baseFontSp * 0.42f).coerceAtLeast(14f).sp,
                                letterSpacing = 0.4.sp
                            )
                        ) {
                            append(" ")
                            append(unitSuffix)
                        }
                    }
                }

                val probe = buildMetricAnnotated(targetFontSp)
                val measuredW = textMeasurer.measure(
                    text = probe,
                    style = TextStyle(
                        fontFamily = font,
                        fontSize = targetFontSp.sp,
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                ).size.width.toFloat()

                val fittedSp = if (measuredW > maxWidthPx * 0.96f) {
                    (targetFontSp * (maxWidthPx * 0.96f / measuredW)).coerceIn(22f, targetFontSp)
                } else targetFontSp

                Text(
                    text = if (fittedSp == targetFontSp) probe else buildMetricAnnotated(fittedSp),
                    fontFamily = font,
                    fontSize = fittedSp.sp,
                    style = TextStyle(
                        fontFeatureSettings = "tnum",
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Frosted Status Pill (fixed slot height prevents layout jump across all 4 tabs)
        if (expandedAlpha > 0.04f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((40f * expandedAlpha).dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (!statusPillText.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .graphicsLayer { alpha = expandedAlpha }
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.11f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .then(
                                if (onStatusPillClick != null) {
                                    Modifier.clickable(
                                        enabled = heroCollapseAlpha > 0.2f,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true, color = Color.White),
                                        onClick = onStatusPillClick
                                    )
                                } else Modifier
                            )
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (statusPillIcon != null) {
                            Icon(
                                imageVector = statusPillIcon,
                                contentDescription = null,
                                tint = statusPillTint,
                                modifier = Modifier.size(13.5.dp)
                            )
                        }
                        Text(
                            text = statusPillText,
                            color = Color.White.copy(alpha = 0.94f),
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AuraStackedHeroPagerDeck(
    pagerState: PagerState,
    cardAccentForPage: (Int) -> Color = { Color(0xFF8368FC) },
    onPageClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    pageContent: @Composable BoxScope.(Int) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Back Card Layer 2 (topmost translucent frosted peek)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 46.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF8368FF).copy(alpha = 0.25f),
                                Color(0xFF6B4BF5).copy(alpha = 0.14f)
                            )
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)
                        ),
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
            )

            // Middle Card Layer 1 (mid translucent frosted peek)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 13.dp, start = 32.dp, end = 32.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF8C72FF).copy(alpha = 0.42f),
                                Color(0xFF7253F7).copy(alpha = 0.28f)
                            )
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)
                        ),
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    )
            )

            // Front Focal Card Pager
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 18.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 26.dp)
            ) { page ->
                val accent = cardAccentForPage(page)
                val cardShape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = cardShape,
                            ambientColor = accent.copy(alpha = 0.36f),
                            spotColor = accent.copy(alpha = 0.42f)
                        )
                        .clip(cardShape)
                        .background(Color(0xFF0A0D1A))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF6B4CF6).copy(alpha = 0.94f),
                                    Color(0xFF8368FC).copy(alpha = 0.92f),
                                    Color(0xFF9F88FF).copy(alpha = 0.90f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(900f, 260f)
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.44f),
                                    Color.White.copy(alpha = 0.14f)
                                )
                            ),
                            shape = cardShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White),
                            onClick = { onPageClick(page) }
                        )
                ) {
                    pageContent(page)
                }
            }
        }
    }
}

@Composable
internal fun AuraCompactPeekingStrip(
    leadingLabel: String,
    trailingLabel: String,
    gradientColors: List<Color>,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(Color(0xFF0A0D1A))
            .background(
                Brush.horizontalGradient(
                    colors = if (gradientColors.size >= 2) gradientColors else listOf(Color(0xFF4B21EA), Color(0xFF7B4DFF))
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.24f),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = leadingLabel,
                color = Color.White.copy(alpha = 0.92f),
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingLabel,
                color = Color.White,
                fontFamily = font,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AuraUnifiedHubScaffold(
    topBar: @Composable () -> Unit,
    heroMetric: @Composable (collapseFraction: Float) -> Unit,
    overlappingDeck: (@Composable () -> Unit)? = null,
    peekingStrip: (@Composable () -> Unit)? = null,
    backdropInvalidationKey: Any? = Unit,
    modifier: Modifier = Modifier,
    sheetContent: @Composable (sheetTopPadding: Dp, sheetBottomPadding: Dp) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val palette = rememberCardHubPalette(colors.isDark)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val effectiveOuterPadding = LocalEdgeFadeOuterPadding.current
    val hasDeck = overlappingDeck != null

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val screenHeightDp = maxHeight
        val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        var measuredHeaderTopPx by rememberSaveable { mutableIntStateOf(0) }
        val expandedHeaderTopDp = if (measuredHeaderTopPx > 0) {
            with(density) { measuredHeaderTopPx.toDp() }
        } else {
            258.dp
        }

        val collapsedSheetTopDp = statusBarTopDp + 108.dp
        val minVisibleSheetDp = if (screenHeightDp < 540.dp) 128.dp else 180.dp
        val maxExpandedSheetTopDp = (screenHeightDp - minVisibleSheetDp).coerceAtLeast(collapsedSheetTopDp + 16.dp)
        val targetMidSheetTopDp = screenHeightDp * 0.435f
        val rawExpandedSheetTopDp = maxOf(
            expandedHeaderTopDp + if (hasDeck) 86.dp else 32.dp,
            targetMidSheetTopDp
        )
        val expandedSheetTopDp = minOf(rawExpandedSheetTopDp, maxExpandedSheetTopDp)
        val deckTopOffsetDp = (expandedSheetTopDp - 78.dp).coerceAtLeast(statusBarTopDp + 52.dp)
        val maxCollapsePx = with(density) {
            (expandedSheetTopDp - collapsedSheetTopDp).coerceAtLeast(1.dp).toPx()
        }
        var savedCollapseFraction by rememberSaveable { mutableFloatStateOf(0f) }
        val collapseAnim = remember { Animatable(savedCollapseFraction.coerceIn(0f, 1f) * maxCollapsePx) }
        LaunchedEffect(maxCollapsePx) {
            val targetPx = savedCollapseFraction.coerceIn(0f, 1f) * maxCollapsePx
            if (!collapseAnim.isRunning && kotlin.math.abs(collapseAnim.value - targetPx) > 1f) {
                collapseAnim.snapTo(targetPx)
            }
        }
        LaunchedEffect(maxCollapsePx) {
            snapshotFlow { (collapseAnim.value / maxCollapsePx).coerceIn(0f, 1f) }
                .collect { fraction -> savedCollapseFraction = fraction }
        }

        val nestedScrollConnection = remember(maxCollapsePx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val dy = available.y
                    if (dy < 0f && collapseAnim.value < maxCollapsePx) {
                        val consumed = (-dy).coerceAtMost(maxCollapsePx - collapseAnim.value)
                        scope.launch { collapseAnim.snapTo(collapseAnim.value + consumed) }
                        return Offset(0f, -consumed)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    val dy = available.y
                    if (dy > 0f && collapseAnim.value > 0f) {
                        val expand = dy.coerceAtMost(collapseAnim.value)
                        scope.launch { collapseAnim.snapTo(collapseAnim.value - expand) }
                        return Offset(0f, expand)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (collapseAnim.value in 1f..(maxCollapsePx - 1f)) {
                        val target = if (collapseAnim.value > maxCollapsePx * 0.45f) maxCollapsePx else 0f
                        collapseAnim.animateTo(
                            targetValue = target,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                        )
                    }
                    return Velocity.Zero
                }
            }
        }

        val collapseFraction = (collapseAnim.value / maxCollapsePx).coerceIn(0f, 1f)
        val currentSheetTopDp = (expandedSheetTopDp - with(density) { collapseAnim.value.toDp() })
            .coerceAtLeast(collapsedSheetTopDp)

        val localBackdrop = LocalLiquidGlassBackdrop.current
        LaunchedEffect(localBackdrop, backdropInvalidationKey) {
            if (localBackdrop != null) {
                snapshotFlow {
                    listOf(collapseAnim.value, backdropInvalidationKey)
                }.collect {
                    localBackdrop.invalidateBackdrop()
                }
            }
        }

        val cardAlpha = (1f - collapseFraction * 1.9f).coerceIn(0f, 1f)
        val peekAlpha = ((collapseFraction - 0.55f) / 0.45f).coerceIn(0f, 1f)

        val sheetTopContentPadding = if (hasDeck) {
            (72f - 54f * collapseFraction).coerceAtLeast(18f).dp
        } else {
            18.dp
        }
        val sheetBottomContentPadding = effectiveOuterPadding.calculateBottomPadding() + 96.dp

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
            // 1. Midnight-to-Royal-Indigo Hero Stage (Top Bar + Hero KPI)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .onSizeChanged { measuredHeaderTopPx = it.height }
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                topBar()
                Spacer(modifier = Modifier.height((18f * (1f - collapseFraction)).coerceAtLeast(4f).dp))
                heroMetric(collapseFraction)
            }

            // 2. Compact Sticky Peeking Strip when Hero is collapsed
            if (peekingStrip != null && peekAlpha > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = (currentSheetTopDp - 34.dp).coerceAtLeast(statusBarTopDp + 52.dp))
                        .zIndex(1f)
                        .graphicsLayer { alpha = peekAlpha },
                    contentAlignment = Alignment.TopCenter
                ) {
                    peekingStrip()
                }
            }

            // 3. Curved White / Dark-Obsidian Content Sheet
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = currentSheetTopDp)
                    .zIndex(1f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = palette.sheetBg,
                shadowElevation = 20.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    sheetContent(sheetTopContentPadding, sheetBottomContentPadding)
                }
            }

            // 4. Overlapping Stacked Frosted Hero Deck across curved sheet seam
            if (overlappingDeck != null && cardAlpha > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = (deckTopOffsetDp - (with(density) { collapseAnim.value.toDp() } * 0.55f))
                                .coerceAtLeast(statusBarTopDp + 52.dp)
                        )
                        .zIndex(2f)
                        .graphicsLayer {
                            alpha = cardAlpha
                            val s = 1f - collapseFraction * 0.08f
                            scaleX = s
                            scaleY = s
                        },
                    contentAlignment = Alignment.TopCenter
                ) {
                    overlappingDeck()
                }
            }
        }
    }
}
