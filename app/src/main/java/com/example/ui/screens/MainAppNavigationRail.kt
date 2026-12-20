package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.hubDisplayFont
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalAppearanceVisualConfig
import com.example.ui.theme.resolveCornerRadiusOverride

@Composable
fun LiquidGlassNavigationRail(
    currentRoute: String,
    isInsideCard: Boolean,
    pendingSmsCount: Int = 0,
    onRouteSelect: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val isArabic = strings is ArabicStrings

    val items = if (isInsideCard) {
        listOf(
            NavigationItem("dashboard_details", if (isArabic) "لوحة التحكم" else "Dashboard", Icons.Default.Dashboard),
            NavigationItem("income", strings.navIncome, Icons.AutoMirrored.Filled.TrendingUp),
            NavigationItem("expenses", strings.navExpenses, Icons.AutoMirrored.Filled.TrendingDown),
            NavigationItem("debts", strings.navDebts, Icons.Default.AccountBalanceWallet),
            NavigationItem("baridimob_sync", if (isArabic) "الرسائل" else "SMS", Icons.Default.Sms)
        )
    } else {
        listOf(
            NavigationItem("cards", if (isArabic) "مركز البطاقات" else "Card Hub", Icons.Default.CreditCard),
            NavigationItem("keys", if (isArabic) "المفاتيح" else "Keys", Icons.Default.VpnKey),
            NavigationItem("ccps", if (isArabic) "الحسابات البريدية" else "CCP's", Icons.Default.AccountBalance),
            NavigationItem("square", if (isArabic) "السكوار" else "Square", Icons.Default.CurrencyExchange)
        )
    }

    val visualConfig = LocalAppearanceVisualConfig.current
    val optics = visualConfig.liquidGlassOptics

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = dimens.spacingMd, top = dimens.spacingSm, bottom = dimens.spacingSm),
        contentAlignment = Alignment.Center
    ) {
        val railCorner = resolveCornerRadiusOverride(
            if (optics.enabled) optics.cornerRadiusDp.dp else dimens.cornerRadiusXl,
            visualConfig.cornerStyle
        )
        val railShape = RoundedCornerShape(railCorner)
        val specularScale = (optics.specularStrength / 0.85f).coerceIn(0.55f, 1.45f)
        val railBorderBrush = if (optics.enabled) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = ((if (colors.isDark) 0.56f else 0.82f) * specularScale).coerceAtMost(0.92f)),
                    colors.glassBorderSubtle,
                    colors.primaryNeon.copy(alpha = 0.36f),
                    colors.glassBorder.copy(alpha = 0.60f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    colors.glassBorder,
                    colors.glassBorder.copy(alpha = 0.45f),
                    colors.glassBorder.copy(alpha = 0.30f),
                    colors.glassBorder.copy(alpha = 0.65f)
                )
            )
        }
        val railBgBrush = if (optics.enabled) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.32f),
                    colors.glassCard,
                    colors.primaryNeon.copy(alpha = optics.accentGlowAlpha * 0.25f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    colors.glassCard.copy(alpha = 0.95f),
                    colors.glassCard.copy(alpha = 0.95f)
                )
            )
        }
        Box(
            modifier = Modifier
                .width(88.dp)
                .fillMaxHeight()
                .clip(railShape)
                .border(
                    width = 1.dp,
                    brush = railBorderBrush,
                    shape = railShape
                )
                .background(railBgBrush)
                .testTag(if (isInsideCard) "card_nav_rail" else "hub_nav_rail")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = dimens.spacingLg, horizontal = dimens.spacingXs),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingSm, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route
                    val activeColor = when (item.route) {
                        "income" -> colors.adaptiveEmerald
                        "expenses" -> colors.adaptiveRose
                        "debts" -> colors.adaptiveAmber
                        "baridimob_sync" -> colors.adaptiveIndigo
                        "keys" -> colors.adaptiveAmber
                        "ccps" -> colors.adaptiveEmerald
                        "square" -> colors.adaptiveAmber
                        else -> colors.primaryNeon
                    }
                    val inactiveColor = colors.textSecondary.copy(alpha = 0.95f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(dimens.cornerRadiusMd))
                            .background(if (isSelected) activeColor.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable { onRouteSelect(item.route) }
                            .padding(horizontal = 4.dp, vertical = 12.dp)
                            .testTag((if (isInsideCard) "card_tab_" else "hub_tab_") + item.route),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (isSelected) activeColor else inactiveColor,
                                modifier = Modifier.size(dimens.iconSizeMd)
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
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.label,
                            color = if (isSelected) activeColor else inactiveColor,
                            fontFamily = hubDisplayFont(isArabic),
                            fontSize = typo.caption,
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
