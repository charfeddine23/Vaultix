package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.AuraHeroBottom
import com.example.ui.theme.AuraHeroMid
import com.example.ui.theme.AuraHeroTop
import com.example.ui.theme.AuraIndigoInputDark
import com.example.ui.theme.AuraIndigoInputLight
import com.example.ui.theme.AuraVioletButtonEnd
import com.example.ui.theme.AuraVioletButtonStart
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class AuraVisualPalette(
    val isDark: Boolean,
    val heroTop: Color,
    val heroMid: Color,
    val heroBottom: Color,
    val buttonStart: Color,
    val buttonEnd: Color,
    val sheetBackground: Color,
    val cardBackground: Color,
    val inputBackground: Color,
    val pillNeutralBg: Color,
    val dividerColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentViolet: Color
)

@Composable
fun rememberAuraPalette(): AuraVisualPalette {
    val colors = LiquidGlassTheme.colors
    val isCoreAura = colors.designStyle == "AURA_FINTECH" || colors.designStyle == "LIQUID_GLASS"
    return remember(colors, isCoreAura) {
        val isDark = colors.isDark
        val heroTop = if (isCoreAura) {
            if (isDark) Color(0xFF3111B8) else AuraHeroTop
        } else {
            lerp(AuraHeroTop, colors.primaryNeon, 0.35f)
        }
        val heroMid = if (isCoreAura) {
            if (isDark) Color(0xFF200A7E) else AuraHeroMid
        } else {
            lerp(AuraHeroMid, colors.secondaryNeon, 0.32f)
        }
        val heroBottom = if (isCoreAura) {
            if (isDark) Color(0xFF140552) else AuraHeroBottom
        } else {
            lerp(AuraHeroBottom, colors.bgStart, 0.28f)
        }
        val btnStart = if (isCoreAura) AuraVioletButtonStart else colors.primaryNeon
        val btnEnd = if (isCoreAura) AuraVioletButtonEnd else lerp(colors.primaryNeon, AuraVioletButtonEnd, 0.48f)

        AuraVisualPalette(
            isDark = isDark,
            heroTop = heroTop,
            heroMid = heroMid,
            heroBottom = heroBottom,
            buttonStart = btnStart,
            buttonEnd = btnEnd,
            sheetBackground = if (isCoreAura) {
                if (isDark) Color(0xFF101324) else Color.White
            } else {
                colors.dialogBackground
            },
            cardBackground = if (isCoreAura) {
                if (isDark) Color(0xFF15192E) else Color.White
            } else {
                colors.glassCard
            },
            inputBackground = if (isDark) AuraIndigoInputDark else AuraIndigoInputLight,
            pillNeutralBg = if (isDark) Color(0xFF1B2036) else Color(0xFFF3F4F8),
            dividerColor = if (isDark) Color(0xFF232842) else Color(0xFFEAECEF),
            textPrimary = if (isCoreAura) {
                if (isDark) Color(0xFFF8FAFC) else Color(0xFF11131D)
            } else {
                colors.textPrimary
            },
            textSecondary = if (isCoreAura) {
                if (isDark) Color(0xFFCBD5E1) else Color(0xFF4B5563)
            } else {
                colors.textSecondary
            },
            textMuted = if (isCoreAura) {
                if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
            } else {
                colors.textMuted
            },
            accentViolet = if (isCoreAura) {
                if (isDark) Color(0xFF9E82FF) else Color(0xFF471BE0)
            } else {
                colors.primaryNeon
            }
        )
    }
}

/**
 * Reusable Royal-Indigo Hero Card matching the Aura Fintech / CardHub visual language.
 */
@Composable
fun AuraHeroSurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val palette = rememberAuraPalette()
    val shape = RoundedCornerShape(26.dp)
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = Color.White),
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 18.dp else 14.dp,
                shape = shape,
                ambientColor = palette.heroTop.copy(alpha = 0.30f),
                spotColor = palette.heroBottom.copy(alpha = 0.42f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.heroTop, palette.heroMid, palette.heroBottom),
                    start = Offset(0f, 0f),
                    end = Offset(720f, 520f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = shape
            )
            .then(clickMod)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Unified Bottom Sheet Modal Frame replacing heavy boxed dialogs across the app.
 * Uses ProvideFullBlurDialogSurface, hardware-safe insets, drag handle pill,
 * and Aura rounded top corners.
 */
@Composable
fun AuraBottomSheetDialog(
    onDismiss: () -> Unit,
    title: String,
    subtitle: String? = null,
    scrollable: Boolean = true,
    closeButtonTag: String? = null,
    headerActions: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val isScreenshotProtected = LocalScreenshotProtection.current
    val palette = rememberAuraPalette()
    val font = hubDisplayFont(isArabic)

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff,
        useFallbackScrim = false
    ) {
        ProvideFullBlurDialogSurface {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                val safe = rememberEffectiveSafeInsets()
                val topSafePadding = maxOf(safe.top, 26.dp) + 14.dp
                val sheetBottomInsetDp = if (safe.imeBottom > 0.dp) {
                    12.dp
                } else {
                    maxOf(safe.bottom + 14.dp, 32.dp)
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .padding(
                            top = topSafePadding,
                            start = safe.start,
                            end = safe.end,
                            bottom = safe.imeBottom
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    val maxSheetHeight = maxHeight.coerceAtLeast(240.dp)
                    val reduceMotion = com.example.ui.theme.LocalReduceMotionEnabled.current
                    val sheetEnterAnim = remember { Animatable(if (reduceMotion) 1f else 0f) }
                    LaunchedEffect(Unit) {
                        if (!reduceMotion && sheetEnterAnim.value < 1f) {
                            sheetEnterAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                            )
                        }
                    }
                    val density = LocalDensity.current
                    val enterSlidePx = with(density) { 26.dp.toPx() }
                    Surface(
                        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                        color = palette.sheetBackground,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (palette.isDark) Color(0xFF272D4B) else Color(0xFFE7E9F2)
                        ),
                        shadowElevation = 28.dp,
                        modifier = Modifier
                            .widthIn(max = 580.dp)
                            .fillMaxWidth()
                            .heightIn(max = maxSheetHeight)
                            .graphicsLayer {
                                val p = sheetEnterAnim.value
                                alpha = 0.2f + 0.8f * p
                                translationY = (1f - p) * enterSlidePx
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        val scrollModifier = if (scrollable) {
                            Modifier.verticalScroll(rememberScrollState())
                        } else {
                            Modifier
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Pinned Sheet Header (always stays below status bar / notch, never scrolls off)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 22.dp,
                                        end = 22.dp,
                                        top = 14.dp,
                                        bottom = 12.dp
                                    )
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(42.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (palette.isDark) Color(0xFF32395C) else Color(0xFFD5DAE5)
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            color = palette.textPrimary,
                                            fontFamily = font,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!subtitle.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = subtitle,
                                                color = palette.textMuted,
                                                fontFamily = font,
                                                fontSize = 13.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (headerActions != null) {
                                            headerActions()
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .background(palette.pillNeutralBg)
                                                .then(if (closeButtonTag != null) Modifier.testTag(closeButtonTag) else Modifier)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = ripple(bounded = false, radius = 20.dp),
                                                    onClick = onDismiss
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = strings.cancel,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = palette.dividerColor.copy(alpha = 0.55f),
                                thickness = 0.6.dp
                            )

                            // Scrollable Form Body bounded strictly within safe viewport
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .then(scrollModifier)
                                    .padding(
                                        start = 22.dp,
                                        end = 22.dp,
                                        top = 14.dp,
                                        bottom = 14.dp + sheetBottomInsetDp
                                    )
                            ) {
                                content()

                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Aura-style pill / rounded input matching the Auth sheet inputs.
 */
@Composable
fun AuraPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle = TextStyle.Default
) {
    val palette = rememberAuraPalette()
    val isArabic = AppStrings.current is ArabicStrings
    val font = hubDisplayFont(isArabic)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = label,
                color = palette.textMuted,
                fontFamily = font,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = if (leadingIcon != null) {
            {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        } else null,
        trailingIcon = trailingContent,
        singleLine = singleLine,
        maxLines = maxLines,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        textStyle = textStyle.merge(
            TextStyle(
                color = palette.textPrimary,
                fontFamily = font,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        ),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.inputBackground,
            unfocusedContainerColor = palette.inputBackground,
            errorContainerColor = palette.inputBackground,
            focusedBorderColor = palette.accentViolet,
            unfocusedBorderColor = Color.Transparent,
            errorBorderColor = Color(0xFFEF4444),
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            cursorColor = palette.accentViolet
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Primary Royal Violet gradient CTA pill matching the video's Sign In button.
 */
@Composable
fun AuraVioletActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    accentOverride: Color? = null
) {
    val palette = rememberAuraPalette()
    val isArabic = AppStrings.current is ArabicStrings
    val font = hubDisplayFont(isArabic)

    val startCol = accentOverride ?: palette.buttonStart
    val endCol = if (accentOverride != null) {
        lerp(accentOverride, Color.Black, 0.24f)
    } else {
        palette.buttonEnd
    }

    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(startCol, endCol))
    } else {
        Brush.horizontalGradient(
            listOf(
                if (palette.isDark) Color(0xFF282D47) else Color(0xFFD5D8E2),
                if (palette.isDark) Color(0xFF23283F) else Color(0xFFCACED9)
            )
        )
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(CircleShape)
            .background(brush)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color.White else palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) Color.White else palette.textMuted,
                fontFamily = font,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Neutral secondary pill button inside Aura sheets and screens.
 */
@Composable
fun AuraSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val palette = rememberAuraPalette()
    val isArabic = AppStrings.current is ArabicStrings
    val font = hubDisplayFont(isArabic)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(CircleShape)
            .background(palette.pillNeutralBg.copy(alpha = if (enabled) 1f else 0.55f))
            .border(
                width = 1.dp,
                color = palette.dividerColor,
                shape = CircleShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = palette.accentViolet),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = palette.textPrimary,
                fontFamily = font,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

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
    val font = hubDisplayFont(isArabic)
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
