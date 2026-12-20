package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.hubDisplayFont
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalAppearanceVisualConfig
import com.example.ui.theme.resolveCornerRadiusOverride

internal enum class BottomDockMode {
    HUB,
    CARD_INNER,
    NONE
}

internal data class NavigationItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun LiquidGlassBottomBar(
    currentRoute: String,
    pendingSmsCount: Int = 0,
    onRouteSelect: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val visualConfig = LocalAppearanceVisualConfig.current
    val isArabic = strings is ArabicStrings

    val items = listOf(
        NavigationItem("dashboard_details", if (isArabic) "لوحة التحكم" else "Dashboard", Icons.Default.Dashboard),
        NavigationItem("income", strings.navIncome, Icons.AutoMirrored.Filled.TrendingUp),
        NavigationItem("expenses", strings.navExpenses, Icons.AutoMirrored.Filled.TrendingDown),
        NavigationItem("debts", strings.navDebts, Icons.Default.AccountBalanceWallet),
        NavigationItem("baridimob_sync", if (isArabic) "الرسائل" else "SMS", Icons.Default.Sms)
    )

    val optics = visualConfig.liquidGlassOptics
    val dockFont = hubDisplayFont(isArabic)
    val dockCorner = resolveCornerRadiusOverride(
        if (optics.enabled) optics.cornerRadiusDp.dp else 26.dp,
        visualConfig.cornerStyle
    )
    val dockItemCorner = resolveCornerRadiusOverride(16.dp, visualConfig.cornerStyle)
    val dockTintAlpha = if (optics.enabled) {
        if (colors.isDark) optics.tintAlpha else (optics.tintAlpha + 0.18f).coerceAtMost(0.86f)
    } else {
        when (visualConfig.glassIntensity) {
            "TRANSLUCENT" -> if (colors.isDark) 0.36f else 0.54f
            "SOLID" -> if (colors.isDark) 0.82f else 0.88f
            else -> if (colors.isDark) 0.56f else 0.72f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = dimens.screenPaddingH, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        if (optics.enabled) {
            LiquidGlassSurface(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth(),
                cornerRadius = dockCorner,
                blurRadius = optics.blurRadiusDp.dp,
                tintColor = if (colors.isDark) colors.bgStart else Color(0xFFFCFDFF),
                tintAlpha = dockTintAlpha,
                specularStrength = if (colors.isDark) optics.specularStrength else (optics.specularStrength * 0.75f),
                refractionStrength = optics.refractionStrength,
                edgeFalloff = optics.edgeFalloff,
                lensZoom = optics.lensZoom,
                refractionCurve = optics.refractionCurve,
                chromaticDispersion = optics.chromaticDispersion,
                accentGlowColor = colors.primaryNeon,
                accentGlowAlpha = optics.accentGlowAlpha,
                enableRuntimeShader = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = currentRoute == item.route
                        val activeColor = when (item.route) {
                            "income" -> colors.adaptiveEmerald
                            "expenses" -> colors.adaptiveRose
                            "debts" -> colors.adaptiveAmber
                            "baridimob_sync" -> colors.adaptiveIndigo
                            else -> colors.primaryNeon
                        }
                        val inactiveColor = colors.textSecondary.copy(alpha = 0.95f)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(dockItemCorner))
                                .background(
                                    if (isSelected) activeColor.copy(alpha = 0.14f) else Color.Transparent
                                )
                                .clickable { onRouteSelect(item.route) }
                                .padding(horizontal = 2.dp, vertical = 6.dp)
                                .testTag("card_tab_${item.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) activeColor else inactiveColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (item.route == "baridimob_sync" && pendingSmsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.adaptiveRose)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                color = if (isSelected) activeColor else inactiveColor,
                                fontFamily = dockFont,
                                fontSize = typo.caption,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            val pillBg = if (colors.isDark) Color(0xFF161A2B).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.97f)
            val pillBorder = if (colors.isDark) Color(0xFF2B314E) else Color(0xFFE5E7F0)
            val inactiveTint = if (colors.isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
            Box(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (colors.isDark) 18.dp else 14.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.16f)
                    )
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(1.dp, pillBorder, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val isSelected = currentRoute == item.route
                        val activeColor = when (item.route) {
                            "income" -> colors.adaptiveEmerald
                            "expenses" -> colors.adaptiveRose
                            "debts" -> colors.adaptiveAmber
                            "baridimob_sync" -> if (colors.isDark) Color(0xFF9E82FF) else Color(0xFF471BE0)
                            else -> if (colors.isDark) Color(0xFF9E82FF) else Color(0xFF471BE0)
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) activeColor.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                                    else Color.Transparent
                                )
                                .clickable { onRouteSelect(item.route) }
                                .padding(horizontal = 2.dp, vertical = 5.dp)
                                .testTag("card_tab_${item.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (isSelected) activeColor else inactiveTint,
                                    modifier = Modifier.size(21.dp)
                                )
                                if (item.route == "baridimob_sync" && pendingSmsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.adaptiveRose)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                color = if (isSelected) activeColor else inactiveTint,
                                fontFamily = dockFont,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HubBottomBar(
    currentRoute: String,
    onRouteSelect: (String) -> Unit,
    isRefreshingSquare: Boolean = false,
    onQuickAddClick: () -> Unit = {}
) {
    val colors = LiquidGlassTheme.colors
    val isArabic = AppStrings.current is ArabicStrings
    val dimens = LocalAdaptiveDimens.current
    val visualConfig = LocalAppearanceVisualConfig.current
    val optics = visualConfig.liquidGlassOptics
    val dockFont = hubDisplayFont(isArabic)
    val isDark = colors.isDark

    val items = listOf(
        NavigationItem("cards", if (isArabic) "الرئيسية" else "Home", Icons.Default.Home),
        NavigationItem("keys", if (isArabic) "المفاتيح" else "Keys", Icons.Default.VpnKey),
        NavigationItem("ccps", if (isArabic) "البريدية" else "CCP's", Icons.Default.AccountBalance),
        NavigationItem("square", if (isArabic) "السكوار" else "Square", Icons.Default.CurrencyExchange)
    )

    val dockCorner = resolveCornerRadiusOverride(
        if (optics.enabled) optics.cornerRadiusDp.dp else 26.dp,
        visualConfig.cornerStyle
    )
    val dockItemCorner = resolveCornerRadiusOverride(16.dp, visualConfig.cornerStyle)
    val dockTintAlpha = if (optics.enabled) {
        if (isDark) optics.tintAlpha else (optics.tintAlpha + 0.18f).coerceAtMost(0.86f)
    } else {
        when (visualConfig.glassIntensity) {
            "TRANSLUCENT" -> if (isDark) 0.36f else 0.54f
            "SOLID" -> if (isDark) 0.82f else 0.88f
            else -> if (isDark) 0.56f else 0.72f
        }
    }

    val pillBg = if (isDark) Color(0xFF161A2B).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.98f)
    val pillBorder = if (isDark) Color(0xFF2B314E) else Color(0xFFECEDF4)
    val activeTint = if (optics.enabled) {
        if (isDark) colors.primaryNeon else Color(0xFF4B1FE8)
    } else {
        if (isDark) Color(0xFF9E82FF) else Color(0xFF4B1FE8)
    }
    val activePillBg = if (optics.enabled) {
        activeTint.copy(alpha = 0.14f)
    } else {
        if (isDark) activeTint.copy(alpha = 0.18f) else Color(0xFFF3F4F8)
    }
    val inactiveTint = if (optics.enabled) {
        colors.textSecondary.copy(alpha = 0.95f)
    } else {
        if (isDark) Color(0xFF94A3B8) else Color(0xFF4B5563)
    }

    val dockItemsRow: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = currentRoute == item.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(if (optics.enabled) RoundedCornerShape(dockItemCorner) else CircleShape)
                        .background(if (isSelected) activePillBg else Color.Transparent)
                        .clickable { onRouteSelect(item.route) }
                        .padding(horizontal = 4.dp, vertical = if (optics.enabled) 6.dp else 5.dp)
                        .testTag("hub_tab_${item.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) activeTint else inactiveTint,
                        modifier = Modifier.size(if (optics.enabled) 22.dp else 21.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        color = if (isSelected) activeTint else inactiveTint,
                        fontFamily = dockFont,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = dimens.screenPaddingH, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (optics.enabled) {
            LiquidGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 460.dp)
                    .testTag("hub_bottom_banner"),
                cornerRadius = dockCorner,
                blurRadius = optics.blurRadiusDp.dp,
                tintColor = if (isDark) colors.bgStart else Color(0xFFFCFDFF),
                tintAlpha = dockTintAlpha,
                specularStrength = if (isDark) optics.specularStrength else (optics.specularStrength * 0.75f),
                refractionStrength = optics.refractionStrength,
                edgeFalloff = optics.edgeFalloff,
                lensZoom = optics.lensZoom,
                refractionCurve = optics.refractionCurve,
                chromaticDispersion = optics.chromaticDispersion,
                accentGlowColor = colors.primaryNeon,
                accentGlowAlpha = optics.accentGlowAlpha,
                enableRuntimeShader = true
            ) {
                dockItemsRow(Modifier.padding(vertical = 6.dp, horizontal = 6.dp))
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 460.dp)
                    .shadow(
                        elevation = if (isDark) 18.dp else 16.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.18f)
                    )
                    .clip(CircleShape)
                    .background(pillBg)
                    .border(0.8.dp, pillBorder, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("hub_bottom_banner")
            ) {
                dockItemsRow(Modifier)
            }
        }

        val isSquareTab = currentRoute == "square"
        val fabIcon = if (isSquareTab) Icons.Default.Refresh else Icons.Default.Add
        val fabContentDescription = when (currentRoute) {
            "cards" -> if (isArabic) "إضافة بطاقة" else "Add card"
            "keys" -> if (isArabic) "إضافة مفتاح" else "Add key"
            "ccps" -> if (isArabic) "إضافة حساب بريدي" else "Add CCP account"
            "square" -> if (isArabic) "تحديث الأسعار" else "Refresh rates"
            else -> if (isArabic) "إضافة" else "Add"
        }
        val fabSpinRotation = if (isSquareTab && isRefreshingSquare) {
            val spinTransition = rememberInfiniteTransition(label = "hub_fab_square_refresh_spin")
            spinTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 850, easing = LinearEasing)
                ),
                label = "hub_fab_square_refresh_angle"
            ).value
        } else {
            0f
        }
        if (optics.enabled) {
            LiquidGlassSurface(
                modifier = Modifier
                    .size(56.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("hub_quick_add_fab"),
                cornerRadius = 28.dp,
                blurRadius = optics.blurRadiusDp.dp,
                tintColor = Color(0xFF4B1FE8),
                tintAlpha = 0.76f,
                specularStrength = optics.specularStrength,
                refractionStrength = optics.refractionStrength,
                edgeFalloff = optics.edgeFalloff,
                lensZoom = optics.lensZoom,
                refractionCurve = optics.refractionCurve,
                chromaticDispersion = optics.chromaticDispersion,
                accentGlowColor = Color(0xFF7B5CFF),
                accentGlowAlpha = optics.accentGlowAlpha.coerceAtLeast(0.28f),
                enableRuntimeShader = true,
                onClick = onQuickAddClick
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fabIcon,
                        contentDescription = fabContentDescription,
                        tint = Color.White,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer { rotationZ = fabSpinRotation }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .minimumInteractiveComponentSize()
                    .shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        ambientColor = Color(0xFF4B1FE8).copy(alpha = 0.35f),
                        spotColor = Color(0xFF3914CC).copy(alpha = 0.45f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF633CFF), Color(0xFF3914CC)),
                            start = Offset.Zero,
                            end = Offset(120f, 120f)
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 30.dp, color = Color.White),
                        onClick = onQuickAddClick
                    )
                    .testTag("hub_quick_add_fab"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = fabIcon,
                    contentDescription = fabContentDescription,
                    tint = Color.White,
                    modifier = Modifier
                        .size(26.dp)
                        .graphicsLayer { rotationZ = fabSpinRotation }
                )
            }
        }
    }
}
