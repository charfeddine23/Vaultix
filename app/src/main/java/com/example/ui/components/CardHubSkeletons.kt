package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAppearanceVisualConfig
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.viewmodel.SyncState

@Composable
internal fun rememberHomeSkeletonBrush(
    onDarkHero: Boolean,
    palette: CardHubSurfacePalette
): Brush {
    val colors = LiquidGlassTheme.colors
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics
    val reduceOrPowerSaving = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current

    val progress = if (reduceOrPowerSaving) {
        0.48f
    } else {
        val infinite = rememberInfiniteTransition(label = "home_skeleton_shimmer")
        val anim by infinite.animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1280, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "home_skeleton_sweep"
        )
        anim
    }

    val baseColor: Color
    val highlightColor: Color
    when {
        onDarkHero -> {
            baseColor = if (colors.isNeumorphic) {
                Color(0xFF281974).copy(alpha = 0.62f)
            } else {
                Color.White.copy(alpha = if (optics.enabled) 0.14f else 0.12f)
            }
            highlightColor = Color.White.copy(alpha = if (optics.enabled) 0.32f else 0.24f)
        }
        colors.isNeumorphic -> {
            baseColor = if (palette.isDark) Color(0xFF1A2036) else Color(0xFFE6EAF3)
            highlightColor = if (palette.isDark) Color(0xFF262E4D) else Color(0xFFF6F8FC)
        }
        else -> {
            baseColor = if (palette.isDark) Color(0xFF191E33) else Color(0xFFEEF1F7)
            highlightColor = if (palette.isDark) {
                colors.adaptiveCyan.copy(alpha = 0.22f)
            } else {
                Color(0xFFFFFFFF).copy(alpha = 0.92f)
            }
        }
    }

    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset((progress - 0.38f) * 760f, 0f),
        end = Offset((progress + 0.38f) * 760f, 360f)
    )
}

@Composable
internal fun HomeHeroBalanceSkeleton(
    isArabic: Boolean,
    collapseFraction: Float,
    syncState: SyncState,
    isOnline: Boolean,
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val reduceMotion = LocalReduceMotionEnabled.current || LocalPowerSavingMode.current
    val heroCollapseAlpha = (1f - collapseFraction * 2.25f).coerceIn(0f, 1f)
    val heroTranslationPx = with(LocalDensity.current) { -14.dp.toPx() } * collapseFraction
    val expandedAlpha = (1f - collapseFraction * 1.65f).coerceIn(0f, 1f)
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = true, palette = palette)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = heroCollapseAlpha
                    translationY = heroTranslationPx
                    if (!reduceMotion && collapseFraction > 0.01f) {
                        val s = (1f - collapseFraction * 0.04f).coerceAtLeast(0.95f)
                        scaleX = s
                        scaleY = s
                    }
                }
                .testTag("cards_hub_balance_skeleton"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(16.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
                    .border(0.7.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width(214.dp)
                    .height((52f - collapseFraction * 20f).coerceAtLeast(28f).dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(shimmerBrush)
                    .border(0.8.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(118.dp)
                            .height(18.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    )
                }
            }

            if (expandedAlpha > 0.04f) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .height((34f * expandedAlpha).dp)
                        .graphicsLayer { alpha = expandedAlpha },
                    contentAlignment = Alignment.Center
                ) {
                    if (!isOnline || syncState == SyncState.NO_SYNC_OFFLINE) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFFF59E0B).copy(alpha = 0.18f))
                                .border(0.8.dp, Color(0xFFFBBF24).copy(alpha = 0.45f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(13.5.dp)
                            )
                            Text(
                                text = if (isArabic) "غير متصل • في انتظار المزامنة" else "Offline • Waiting for sync",
                                color = Color(0xFFFEF3C7),
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(26.dp)
                                .clip(CircleShape)
                                .background(shimmerBrush)
                                .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StackedEdahabiaCardSkeleton(
    revealFraction: Float = 0f,
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = true, palette = palette)
    val clampedP = revealFraction.coerceIn(0f, 1f)
    val easedP = LuxuryCardRevealEasing.transform(clampedP)
    val currentCardHeight = lerp(106.dp, 222.dp, easedP)
    val pagerTopPadding = lerp(26.dp, 4.dp, easedP)
    val backPeekAlpha = (1f - smoothstepFraction(0f, 0.56f, clampedP)).coerceIn(0f, 1f)

    val cardBaseGradient = if (colors.isNeumorphic) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF23175E), Color(0xFF39239A))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1E135B).copy(alpha = if (optics.enabled) 0.88f else 0.94f),
                Color(0xFF4721DB).copy(alpha = if (optics.enabled) 0.82f else 0.90f)
            )
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .wrapContentHeight()
                .testTag("cards_hub_card_skeleton"),
            contentAlignment = Alignment.TopCenter
        ) {
            if (backPeekAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 46.dp)
                        .height(40.dp)
                        .graphicsLayer { alpha = backPeekAlpha }
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .background(Color(0xFF8368FF).copy(alpha = 0.24f))
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.20f),
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 13.dp, start = 32.dp, end = 32.dp)
                        .height(42.dp)
                        .graphicsLayer { alpha = backPeekAlpha }
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(Color(0xFF8C72FF).copy(alpha = 0.36f))
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.26f),
                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = pagerTopPadding, start = 18.dp, end = 18.dp)
                    .height(currentCardHeight)
                    .shadow(
                        elevation = if (colors.isNeumorphic) 12.dp else 18.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = Color(0xFF0A0628).copy(alpha = 0.40f),
                        spotColor = Color(0xFF3F1FD6).copy(alpha = 0.36f)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBaseGradient)
                    .background(shimmerBrush)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                        )
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(142.dp)
                                .height(16.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f))
                        )
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeQuickActionsSkeletonRow(
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val optics = LocalAppearanceVisualConfig.current.liquidGlassOptics
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = false, palette = palette)
    val pillBorder = when {
        colors.isNeumorphic -> palette.dividerColor.copy(alpha = 0.9f)
        optics.enabled -> Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.72f)
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cards_hub_actions_skeleton"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(palette.actionPillBg)
                .background(shimmerBrush)
                .border(0.9.dp, pillBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.18f))
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.actionPillBg)
                .background(shimmerBrush)
                .border(0.9.dp, pillBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.18f))
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(CircleShape)
                .background(palette.actionPillBg)
                .background(shimmerBrush)
                .border(0.9.dp, pillBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.18f))
            )
        }
    }
}

@Composable
internal fun HomeRecentTransactionsHeaderSkeleton(
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = false, palette = palette)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(154.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(shimmerBrush)
        )
        Box(
            modifier = Modifier
                .width(62.dp)
                .height(16.dp)
                .clip(CircleShape)
                .background(shimmerBrush)
        )
    }
}

@Composable
internal fun HomeRecentTransactionRowSkeleton(
    palette: CardHubSurfacePalette,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val shimmerBrush = rememberHomeSkeletonBrush(onDarkHero = false, palette = palette)
    val rowBg = if (colors.isNeumorphic) {
        palette.actionPillBg.copy(alpha = 0.42f)
    } else {
        palette.sheetCardBg
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(rowBg)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.iconTileBg)
                .background(shimmerBrush)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.36f)
                    .height(11.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(15.dp)
                    .clip(CircleShape)
                    .background(shimmerBrush)
            )
        }
    }
}

@Composable
internal fun HomeOfflineSyncBanner(
    isArabic: Boolean,
    isOnline: Boolean,
    syncState: SyncState,
    isSyncing: Boolean,
    palette: CardHubSurfacePalette,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val font = hubDisplayFont(isArabic)
    val isOffline = !isOnline
    val titleText = when {
        isSyncing -> if (isArabic) "جاري مزامنة البيانات السحابية..." else "Syncing cloud vault..."
        isOffline -> if (isArabic) "غير متصل بالإنترنت" else "You're offline"
        else -> if (isArabic) "المزامنة معلّقة" else "Unsynced session"
    }
    val subtitleText = when {
        isSyncing -> if (isArabic) "يتم التحقق من آخر رصيد ومعاملات" else "Fetching latest balance & activity"
        syncState == SyncState.NO_SYNC_OFFLINE -> if (isArabic) "تحقق من الاتصال ثم أعد المحاولة" else "Reconnect to load vault data"
        isOffline -> if (isArabic) "التغييرات محفوظة حتى يعود الاتصال" else "Changes saved until reconnected"
        else -> if (isArabic) "آخر تحديث محلي فقط" else "Waiting for connection"
    }
    val accent = if (isSyncing) palette.linkViolet else Color(0xFFD97706)
    val bannerBg = if (colors.isNeumorphic) {
        palette.actionPillBg
    } else {
        accent.copy(alpha = if (palette.isDark) 0.14f else 0.08f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bannerBg)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            .testTag("cards_hub_offline_sync_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                color = palette.textPrimary,
                fontFamily = font,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                color = palette.textMuted,
                fontFamily = font,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onRetrySync,
            enabled = !isSyncing,
            shape = CircleShape,
            color = accent.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.38f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("cards_hub_retry_sync_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = if (isArabic) "إعادة المحاولة" else "Retry sync",
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isArabic) "إعادة" else "Retry",
                    color = accent,
                    fontFamily = font,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
