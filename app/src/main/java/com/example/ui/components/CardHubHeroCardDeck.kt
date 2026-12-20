package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import kotlin.math.PI
import kotlin.math.sin

internal data class StackedCardDisplayModel(
    val last4Display: String,
    val expiryDisplay: String,
    val brandLabel: String,
    val testTag: String,
    val isAddSlot: Boolean = false
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StackedAuraHeroCardDeck(
    pagerState: PagerState,
    pageCount: Int,
    isArabic: Boolean,
    revealFraction: Float = 0f,
    cardModelForPage: (Int) -> StackedCardDisplayModel,
    officialCardAccentForPage: (Int) -> Color = { Color(0xFF60A5FA) },
    officialContentForPage: @Composable (Int) -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragSettle: (velocityY: Float) -> Unit = {},
    onFoldRequest: () -> Unit = {},
    onCardClick: (Int) -> Unit,
    onCardLongPress: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current

    val clampedP = revealFraction.coerceIn(0f, 1f)
    val overshootRaw = (revealFraction - 1f).coerceAtLeast(0f)
    val overshootDp = (overshootRaw * 12f).dp
    val easedP = LuxuryCardRevealEasing.transform(clampedP)
    val currentCardHeight = lerp(106.dp, 222.dp, easedP) + overshootDp
    val pagerTopPadding = lerp(26.dp, 4.dp, easedP)

    // Multi-stage choreographed reveal curves (non-overlapping handoff eliminates ghosting mid-pull)
    val backPeekProgress = smoothstepFraction(0f, 0.36f, clampedP)
    val backPeekAlpha = (1f - backPeekProgress).coerceIn(0f, 1f)
    val auraSurfaceAlpha = (1f - smoothstepFraction(0.18f, 0.42f, clampedP)).coerceIn(0f, 1f)
    val auraContentAlpha = (1f - smoothstepFraction(0f, 0.32f, clampedP)).coerceIn(0f, 1f)
    val officialLayerAlpha = smoothstepFraction(0.34f, 0.72f, clampedP)
    val outerAuraBorderAlpha = (1f - smoothstepFraction(0.28f, 0.56f, clampedP)).coerceIn(0f, 1f)
    val liftWave = if (reduceMotion) 0f else sin(easedP * PI).toFloat().coerceIn(0f, 1f)
    val sheenPulse = if (reduceMotion) 0f else sin(clampedP * PI).toFloat().coerceIn(0f, 1f)
    val hintAlpha = smoothstepFraction(0.58f, 0.94f, clampedP)

    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragSettle by rememberUpdatedState(onDragSettle)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .wrapContentHeight()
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
                        latestOnDragDelta(over)
                    }
                    if (drag != null && claimed) {
                        var pointerId = drag.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull { it.pressed }
                            if (change == null || !change.pressed) {
                                break
                            }
                            pointerId = change.id
                            val dy = change.position.y - change.previousPosition.y
                            if (dy != 0f) {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                latestOnDragDelta(dy)
                            }
                        }
                        val vy = velocityTracker.calculateVelocity().y
                        latestOnDragSettle(vy)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (backPeekAlpha > 0.01f) {
                // Back Card Layer 2 (topmost translucent frosted peek tucks smoothly behind focal card)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 46.dp)
                        .height(40.dp)
                        .graphicsLayer {
                            alpha = backPeekAlpha
                            if (!reduceMotion) {
                                val sX = 1f - 0.11f * backPeekProgress
                                val sY = 1f - 0.06f * backPeekProgress
                                scaleX = sX
                                scaleY = sY
                                translationY = 24f * backPeekProgress
                            }
                        }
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
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                        )
                )

                // Middle Card Layer 1 (mid translucent frosted peek recedes into depth)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp, start = 32.dp, end = 32.dp)
                        .height(42.dp)
                        .graphicsLayer {
                            alpha = backPeekAlpha
                            if (!reduceMotion) {
                                val sX = 1f - 0.08f * backPeekProgress
                                val sY = 1f - 0.04f * backPeekProgress
                                scaleX = sX
                                scaleY = sY
                                translationY = 16f * backPeekProgress
                            }
                        }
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
                                colors = listOf(
                                    Color.White.copy(alpha = 0.30f),
                                    Color.Transparent
                                )
                            ),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                )
            }

            // Front Focal Card Pager (smoothly morphs into full official card on downward pull)
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 18.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = pagerTopPadding)
            ) { page ->
                val model = cardModelForPage(page)
                val officialAccent = officialCardAccentForPage(page)
                val cardShape = RoundedCornerShape(22.dp)
                val blendedGlow = lerp(Color(0xFF471FE6), officialAccent, easedP)
                val blendedBorderTop = lerp(
                    Color.White.copy(alpha = 0.46f),
                    officialAccent.copy(alpha = 0.78f),
                    easedP
                ).let { it.copy(alpha = it.alpha * outerAuraBorderAlpha) }
                val blendedBorderBottom = lerp(
                    Color.White.copy(alpha = 0.16f),
                    officialAccent.copy(alpha = 0.34f),
                    easedP
                ).let { it.copy(alpha = it.alpha * outerAuraBorderAlpha) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(currentCardHeight)
                        .graphicsLayer {
                            cameraDistance = 20f * density.density
                            if (!reduceMotion) {
                                rotationX = -4.2f * liftWave
                                val focusScale = 1f + 0.016f * liftWave + overshootRaw * 0.010f
                                scaleX = focusScale
                                scaleY = focusScale
                            }
                        }
                        .shadow(
                            elevation = lerp(16.dp, 28.dp, easedP),
                            shape = cardShape,
                            ambientColor = blendedGlow.copy(alpha = 0.42f + 0.14f * easedP),
                            spotColor = blendedGlow.copy(alpha = 0.48f + 0.16f * easedP)
                        )
                        .clip(cardShape)
                        .then(
                            if (outerAuraBorderAlpha > 0.02f) {
                                Modifier.border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(blendedBorderTop, blendedBorderBottom)
                                    ),
                                    shape = cardShape
                                )
                            } else {
                                Modifier
                            }
                        )
                        .testTag(model.testTag)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White),
                            onClick = { onCardClick(page) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCardLongPress(page)
                            }
                        )
                ) {
                    if (auraSurfaceAlpha < 0.99f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(0xFF0A0D1A).copy(alpha = (1f - auraSurfaceAlpha).coerceIn(0f, 1f)))
                        )
                    }

                    // Base Aura Violet frosted backdrop that dissolves seamlessly into the official card material
                    if (auraSurfaceAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer { alpha = auraSurfaceAlpha }
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF6B4CF6).copy(alpha = 0.96f),
                                            Color(0xFF8368FC).copy(alpha = 0.94f),
                                            Color(0xFF9F88FF).copy(alpha = 0.92f)
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(900f, 260f)
                                    )
                                )
                        )
                    }

                    // Layer 1: Full Official Card Face measured at 222.dp and revealed continuously
                    if (officialLayerAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .requiredHeight(222.dp)
                                .align(Alignment.TopCenter)
                                .graphicsLayer {
                                    alpha = officialLayerAlpha
                                    if (!reduceMotion) {
                                        val s = 0.955f + 0.045f * easedP
                                        scaleX = s
                                        scaleY = s
                                        translationY = -(1f - easedP) * 16f
                                    }
                                }
                        ) {
                            officialContentForPage(page)
                        }
                    }

                    // Layer 2: Compact Aura Card Strip (fades & glides cleanly out before official text overlaps)
                    if (auraContentAlpha > 0.01f) {
                        val compactDismiss = smoothstepFraction(0f, 0.46f, clampedP)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                                .align(Alignment.TopCenter)
                                .graphicsLayer {
                                    alpha = auraContentAlpha
                                    if (!reduceMotion) {
                                        val s = 1f - 0.035f * compactDismiss
                                        scaleX = s
                                        scaleY = s
                                        translationY = -16f * compactDismiss
                                    }
                                }
                                .padding(horizontal = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (model.isAddSlot) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = if (isArabic) "إضافة بطاقة" else "Add card",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = if (isArabic) "إضافة بطاقة ثالثة" else "Add Third Card",
                                            color = Color.White,
                                            fontFamily = font,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (isArabic) "+ إعداد" else "+ Setup",
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontFamily = font,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = if (isStealth) "•••• ••••" else "••••  ${model.last4Display}",
                                                color = Color.White.copy(alpha = 0.92f),
                                                fontFamily = font,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 0.6.sp,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = if (isStealth) "•• / ••" else model.expiryDisplay,
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontFamily = font,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }

                                        Text(
                                            text = model.brandLabel,
                                            color = Color.White,
                                            fontFamily = HubSansFont,
                                            fontSize = if (model.brandLabel.length <= 5) 21.sp else 16.sp,
                                            fontWeight = FontWeight.Black,
                                            fontStyle = FontStyle.Italic,
                                            letterSpacing = 0.4.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Subtle bottom pull-down indicator handle that widens slightly on engagement
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                                    .width(lerp(34.dp, 46.dp, smoothstepFraction(0f, 0.25f, clampedP)))
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.36f))
                            )
                        }
                    }

                    // Layer 3: Dual-Pass Luxury Metallic Specular Sheen & Top Hinge Rim Highlight
                    if (sheenPulse > 0.01f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    alpha = sheenPulse * 0.28f
                                    translationX = (clampedP - 0.5f) * 380f
                                }
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.50f),
                                            officialAccent.copy(alpha = 0.22f),
                                            Color.Transparent
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(440f, 440f)
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.4.dp)
                                .align(Alignment.TopCenter)
                                .graphicsLayer { alpha = sheenPulse * 0.55f }
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.85f),
                                            officialAccent.copy(alpha = 0.65f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Tactile Fold Handle Pill shown smoothly below expanded official card
        if (hintAlpha > 0.02f) {
            Spacer(modifier = Modifier.height((8f * hintAlpha).dp))
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = hintAlpha
                        if (!reduceMotion) {
                            val s = 0.90f + 0.10f * hintAlpha
                            scaleX = s
                            scaleY = s
                            translationY = (1f - hintAlpha) * 10f
                        }
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                    .clickable(onClick = onFoldRequest)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("cards_hub_fold_card_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = if (isArabic) "طي البطاقة" else "Fold card",
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isArabic) "اسحب للأعلى للطي • اضغط مطولاً للتعديل" else "Swipe up to fold • Hold card to edit",
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = font,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
