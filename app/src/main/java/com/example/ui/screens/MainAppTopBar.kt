package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.VaultixLogoContainer
import com.example.ui.components.WalletTopBarGlassButton
import com.example.ui.components.hubDisplayFont
import com.example.ui.i18n.APP_NAME
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalAppearanceVisualConfig
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.ui.theme.VaultixBrandOrange
import com.example.ui.theme.VaultixBrandOrangeLight
import com.example.ui.theme.adaptiveContentWidth
import com.example.ui.theme.resolveCornerRadiusOverride
import com.example.update.AppUpdateUiState
import com.example.update.hasVisibleTopIndicator

@Composable
fun MainTopAppBar(
    title: String,
    onMenuClick: () -> Unit,
    totalBalance: Double = 0.0,
    showMoneyBag: Boolean = true,
    onOpenInsights: () -> Unit = {},
    showScreenshotShield: Boolean = false,
    isScreenshotProtected: Boolean = false,
    onShieldClick: () -> Unit = {},
    updateUiState: AppUpdateUiState = AppUpdateUiState.Idle,
    onUpdateIndicatorClick: () -> Unit = {},
    isStealthMode: Boolean = false,
    onToggleStealth: () -> Unit = {},
    hasContextualActions: Boolean = false,
    onContextualEdit: () -> Unit = {},
    onContextualDelete: () -> Unit = {},
    onClearContextualActions: () -> Unit = {},
    canGoBack: Boolean = false,
    onBackClick: () -> Unit = {},
    floatingGlass: Boolean = false,
    solidOpaqueBackground: Boolean = false,
    forceLightForeground: Boolean = false
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val reduceMotion = LocalReduceMotionEnabled.current
    val visualConfig = LocalAppearanceVisualConfig.current
    val optics = visualConfig.liquidGlassOptics
    val effectiveTextPrimary = if (forceLightForeground) Color.White else colors.textPrimary

    val barCorner = resolveCornerRadiusOverride(
        if (optics.enabled) optics.cornerRadiusDp.coerceAtMost(28f).dp else 24.dp,
        visualConfig.cornerStyle
    )
    val barTintAlpha = if (optics.enabled) {
        if (colors.isDark) optics.tintAlpha else (optics.tintAlpha + 0.18f).coerceAtMost(0.86f)
    } else {
        when (visualConfig.glassIntensity) {
            "TRANSLUCENT" -> if (colors.isDark) 0.34f else 0.52f
            "SOLID" -> if (colors.isDark) 0.78f else 0.86f
            else -> if (colors.isDark) 0.48f else 0.66f
        }
    }

    val topBarRow: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val navButtonSize = dimens.buttonHeight.coerceAtLeast(48.dp)
            if (canGoBack) {
                val backDesc = if (isArabic) "رجوع" else "Back"
                Box(
                    modifier = Modifier
                        .size(navButtonSize)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 24.dp, color = colors.primaryNeon),
                            role = Role.Button,
                            onClickLabel = backDesc,
                            onClick = onBackClick
                        )
                        .testTag("top_bar_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = backDesc,
                        tint = effectiveTextPrimary,
                        modifier = Modifier.size(dimens.iconSizeMd)
                    )
                }
            } else {
                val logoShape = RoundedCornerShape(dimens.cornerRadiusMd)
                val menuDesc = if (isArabic) "الإعدادات والقائمة" else "Settings & Menu"
                Box(
                    modifier = Modifier
                        .size(navButtonSize)
                        .semantics(mergeDescendants = true) {
                            contentDescription = menuDesc
                        }
                        .testTag("top_bar_logo_menu_button"),
                    contentAlignment = Alignment.Center
                ) {
                    VaultixLogoContainer(
                        size = navButtonSize,
                        cornerRadius = dimens.cornerRadiusMd,
                        padding = 6.dp,
                        containerAlpha = 0f
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(logoShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = colors.primaryNeon),
                                role = Role.Button,
                                onClickLabel = menuDesc,
                                onClick = onMenuClick
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.width(dimens.spacingSm + 2.dp))

            val resolvedTitleColor = if (title == APP_NAME) {
                if (colors.isDark) VaultixBrandOrange else VaultixBrandOrangeLight
            } else {
                effectiveTextPrimary
            }
            Text(
                text = title,
                color = resolvedTitleColor,
                fontFamily = hubDisplayFont(isArabic),
                fontSize = typo.title,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(dimens.spacingSm))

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
                label = "top_bar_trailing_actions"
            ) { showContextual ->
                if (showContextual) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val editDesc = if (isArabic) "تعديل العنصر المحدد" else "Edit selected item"
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 24.dp, color = colors.adaptiveCyan),
                                    role = Role.Button,
                                    onClickLabel = editDesc,
                                    onClick = onContextualEdit
                                )
                                .testTag("top_bar_contextual_edit_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.adaptiveCyan.copy(alpha = if (colors.isDark) 0.18f else 0.14f))
                                    .border(
                                        width = 1.dp,
                                        color = colors.adaptiveCyan.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = editDesc,
                                    tint = if (colors.isDark) colors.adaptiveCyan else colors.primaryNeon,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        val deleteDesc = if (isArabic) "حذف العنصر المحدد" else "Delete selected item"
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 24.dp, color = colors.adaptiveRose),
                                    role = Role.Button,
                                    onClickLabel = deleteDesc,
                                    onClick = onContextualDelete
                                )
                                .testTag("top_bar_contextual_delete_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colors.adaptiveRose.copy(alpha = if (colors.isDark) 0.18f else 0.14f))
                                    .border(
                                        width = 1.dp,
                                        color = colors.adaptiveRose.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = deleteDesc,
                                    tint = colors.adaptiveRose,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        val clearDesc = if (isArabic) "إلغاء التحديد" else "Clear selection"
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 24.dp, color = colors.textMuted),
                                    role = Role.Button,
                                    onClickLabel = clearDesc,
                                    onClick = onClearContextualActions
                                )
                                .testTag("top_bar_contextual_close_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.glassSurface.copy(alpha = 0.85f))
                                    .border(1.dp, colors.glassBorderSubtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = clearDesc,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showMoneyBag) {
                            WalletTopBarGlassButton(
                                isArabic = isArabic,
                                onClick = onOpenInsights,
                                darkSurface = colors.isDark || forceLightForeground,
                                contentTag = "top_bar_assets_saving_button"
                            )

                            Spacer(modifier = Modifier.width(dimens.spacingXs))
                        }

                        AnimatedVisibility(
                            visible = updateUiState.hasVisibleTopIndicator,
                            enter = if (reduceMotion) {
                                EnterTransition.None
                            } else {
                                fadeIn(tween(260)) + scaleIn(initialScale = 0.72f, animationSpec = tween(280)) + expandHorizontally()
                            },
                            exit = if (reduceMotion) {
                                ExitTransition.None
                            } else {
                                fadeOut(tween(200)) + scaleOut(targetScale = 0.72f, animationSpec = tween(200)) + shrinkHorizontally()
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LuxuriousUpdateArrowButton(
                                    state = updateUiState,
                                    onClick = onUpdateIndicatorClick
                                )
                                Spacer(modifier = Modifier.width(dimens.spacingXs + 2.dp))
                            }
                        }

                        if (showScreenshotShield) {
                            ScreenshotShieldTopButton(
                                isProtected = isScreenshotProtected,
                                onClick = onShieldClick
                            )

                            Spacer(modifier = Modifier.width(dimens.spacingXs + 2.dp))
                        }

                        val stealthDesc = if (isArabic) "تبديل وضع التخفي" else "Stealth Mode Toggle"
                        Box(
                            modifier = Modifier
                                .size(navButtonSize)
                                .clip(CircleShape)
                                .then(
                                    if (isStealthMode) {
                                        Modifier.background(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    colors.primaryNeon.copy(alpha = 0.24f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                    } else Modifier
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 24.dp, color = colors.primaryNeon),
                                    role = Role.Button,
                                    onClickLabel = stealthDesc,
                                    onClick = onToggleStealth
                                )
                                .testTag("top_bar_stealth_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isStealthMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = stealthDesc,
                                tint = if (isStealthMode) colors.primaryNeon else effectiveTextPrimary.copy(alpha = 0.85f),
                                modifier = Modifier.size(dimens.iconSizeMd)
                            )
                        }
                    }
                }
            }
        }
    }

    if (floatingGlass) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = dimens.screenPaddingH, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (optics.enabled) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .adaptiveContentWidth(dimens.contentMaxWidth)
                        .testTag("main_top_liquid_glass_bar"),
                    cornerRadius = barCorner,
                    blurRadius = optics.blurRadiusDp.dp,
                    tintColor = if (colors.isDark) colors.bgStart else Color(0xFFFCFDFF),
                    tintAlpha = barTintAlpha,
                    specularStrength = if (colors.isDark) optics.specularStrength else (optics.specularStrength * 0.78f),
                    refractionStrength = optics.refractionStrength,
                    edgeFalloff = optics.edgeFalloff,
                    lensZoom = optics.lensZoom,
                    refractionCurve = optics.refractionCurve,
                    chromaticDispersion = optics.chromaticDispersion,
                    accentGlowColor = colors.primaryNeon,
                    accentGlowAlpha = optics.accentGlowAlpha,
                    enableRuntimeShader = true
                ) {
                    topBarRow(
                        Modifier.padding(horizontal = dimens.spacingSm + 2.dp, vertical = 4.dp)
                    )
                }
            } else {
                val pillBg = if (colors.isDark) Color(0xFF14182D).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.96f)
                val pillBorder = if (colors.isDark) Color(0xFF2B314E) else Color(0xFFE5E7F0)
                val topShape = CircleShape
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .adaptiveContentWidth(dimens.contentMaxWidth)
                        .shadow(
                            elevation = if (colors.isDark) 14.dp else 10.dp,
                            shape = topShape,
                            ambientColor = Color.Black.copy(alpha = 0.12f),
                            spotColor = Color.Black.copy(alpha = 0.14f)
                        )
                        .clip(topShape)
                        .background(pillBg)
                        .border(1.dp, pillBorder, topShape)
                        .testTag("main_top_liquid_glass_bar")
                ) {
                    topBarRow(
                        Modifier.padding(horizontal = dimens.spacingSm + 4.dp, vertical = 4.dp)
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (solidOpaqueBackground) {
                        Modifier.background(colors.bgStart)
                    } else {
                        Modifier
                    }
                )
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            topBarRow(
                Modifier
                    .adaptiveContentWidth(dimens.contentMaxWidth)
                    .padding(horizontal = dimens.screenPaddingH, vertical = dimens.spacingSm)
            )
            if (solidOpaqueBackground) {
                HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.8.dp)
            }
        }
    }
}
