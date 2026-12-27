package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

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
                        val current = collapseAnim.value
                        val consumed = (-dy).coerceAtMost(maxCollapsePx - current)
                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            collapseAnim.snapTo((current + consumed).coerceAtMost(maxCollapsePx))
                        }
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
                        val current = collapseAnim.value
                        val expand = dy.coerceAtMost(current)
                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            collapseAnim.snapTo((current - expand).coerceAtLeast(0f))
                        }
                        return Offset(0f, expand)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    val current = collapseAnim.value
                    if (current in 1f..(maxCollapsePx - 1f)) {
                        val projected = current - (available.y * 0.14f)
                        val flingThreshold = with(density) { 420.dp.toPx() }
                        val target = when {
                            available.y < -flingThreshold -> maxCollapsePx
                            available.y > flingThreshold -> 0f
                            projected >= maxCollapsePx * 0.42f -> maxCollapsePx
                            else -> 0f
                        }
                        val calmInitialVel = (-available.y * 0.45f).coerceIn(-900f, 900f)
                        scope.launch {
                            collapseAnim.animateTo(
                                targetValue = target,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
                                initialVelocity = calmInitialVel
                            )
                        }
                        return Velocity(0f, available.y)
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
                    Pair((collapseAnim.value / 16f).toInt(), backdropInvalidationKey)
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

        val collapsedPeekTopDp = (collapsedSheetTopDp - 34.dp).coerceAtLeast(statusBarTopDp + 52.dp)
        val deckMinTopDp = statusBarTopDp + 52.dp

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
                Spacer(modifier = Modifier.height(18.dp))
                heroMetric(collapseFraction)
            }

            // 2. Compact Sticky Peeking Strip when Hero is collapsed (GPU-translated)
            if (peekingStrip != null && peekAlpha > 0.02f) {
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
                    peekingStrip()
                }
            }

            // 3. Curved White / Dark-Obsidian Content Sheet (GPU-translated, zero relayout on drag)
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = collapsedSheetTopDp)
                    .zIndex(1f)
                    .graphicsLayer {
                        translationY = with(density) {
                            (currentSheetTopDp - collapsedSheetTopDp).coerceAtLeast(0.dp).toPx()
                        }
                    },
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

            // 4. Overlapping Stacked Frosted Hero Deck across curved sheet seam (GPU-translated)
            if (overlappingDeck != null && cardAlpha > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = deckMinTopDp)
                        .zIndex(2f)
                        .graphicsLayer {
                            alpha = cardAlpha
                            val s = 1f - collapseFraction * 0.08f
                            scaleX = s
                            scaleY = s
                            translationY = with(density) {
                                ((deckTopOffsetDp - (collapseAnim.value.toDp() * 0.55f))
                                    .coerceAtLeast(deckMinTopDp) - deckMinTopDp).toPx()
                            }
                        },
                    contentAlignment = Alignment.TopCenter
                ) {
                    overlappingDeck()
                }
            }
        }
    }
}
