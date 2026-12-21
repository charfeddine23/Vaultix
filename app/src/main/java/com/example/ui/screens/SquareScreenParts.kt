package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.market.SquareMarketSnapshot
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.SquareGoldAccent
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

internal data class SquareHeroSlide(
    val id: String,
    val code: String,
    val title: String,
    val mainPriceDzd: Double,
    val buyPriceDzd: Double,
    val sellPriceDzd: Double,
    val bankRateDzd: Double,
    val unitSuffix: String,
    val accentColor: Color,
    val isGold: Boolean,
    val goldKarat: Int = 24,
    val isUsedGold: Boolean = false
)

internal fun buildSquareHeroSlides(
    snapshot: SquareMarketSnapshot?,
    isArabic: Boolean
): List<SquareHeroSlide> {
    if (snapshot == null) return emptyList()
    return buildList {
        val fxPriority = listOf("EUR", "USD", "GBP", "CAD")
        fxPriority.forEach { code ->
            snapshot.currencies.find { it.code.equals(code, ignoreCase = true) }?.let { rate ->
                val mainRate = if (rate.parallelSellDzd > 0.0) rate.parallelSellDzd else rate.bankRateDzd
                val accent = when (rate.code.uppercase()) {
                    "EUR" -> Color(0xFF60A5FA)
                    "USD" -> Color(0xFF34D399)
                    "GBP" -> Color(0xFFA78BFA)
                    else -> Color(0xFF38BDF8)
                }
                add(
                    SquareHeroSlide(
                        id = "fx_${rate.code}",
                        code = "${rate.flag} ${rate.code}".trim(),
                        title = if (isArabic) rate.nameAr else rate.nameEn,
                        mainPriceDzd = mainRate,
                        buyPriceDzd = rate.parallelBuyDzd,
                        sellPriceDzd = rate.parallelSellDzd,
                        bankRateDzd = rate.bankRateDzd,
                        unitSuffix = "DZD",
                        accentColor = accent,
                        isGold = false
                    )
                )
            }
        }
        listOf(24, 18).forEach { karat ->
            snapshot.goldKarats.find { it.karat == karat }?.let { g ->
                add(
                    SquareHeroSlide(
                        id = "gold_$karat",
                        code = "${karat}K",
                        title = if (isArabic) g.titleAr else g.titleEn,
                        mainPriceDzd = g.pricePerGramDzdParallel,
                        buyPriceDzd = g.pricePerGramDzdParallel,
                        sellPriceDzd = g.pricePerGramDzdParallel,
                        bankRateDzd = g.pricePerGramDzdBank,
                        unitSuffix = "DZD/g",
                        accentColor = SquareGoldAccent,
                        isGold = true,
                        goldKarat = karat,
                        isUsedGold = false
                    )
                )
            }
        }
    }
}

internal fun formatSquareCompactPrice(amount: Double): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = ',' }
    return if (amount >= 1000.0) {
        DecimalFormat("#,##0", symbols).format(amount.roundToInt())
    } else {
        DecimalFormat("#,##0.00", symbols).format(amount)
    }
}

@Composable
internal fun SquareHeroDeckCardContent(
    slide: SquareHeroSlide?,
    isRefreshing: Boolean,
    isArabic: Boolean,
    font: FontFamily
) {
    if (slide == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isArabic) "سوق السكوار والذهب" else "Live Square & Gold",
                color = Color.White,
                fontFamily = font,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isRefreshing) {
                    if (isArabic) "جاري مزامنة أحدث الأسعار..." else "Syncing live market rates..."
                } else {
                    if (isArabic) "اضغط للمزامنة وعرض الأسعار" else "Tap to sync market rates"
                },
                color = Color.White.copy(alpha = 0.82f),
                fontFamily = font,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${slide.code} • ${slide.title}",
                    color = Color.White,
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isArabic) "الحاسبة" else "Convert",
                            color = Color.White,
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (slide.isGold) {
                            if (isArabic) "سوق السكوار" else "Parallel"
                        } else {
                            if (isArabic) "شراء" else "Buy"
                        },
                        color = Color.White.copy(alpha = 0.74f),
                        fontFamily = font,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${formatSquareCompactPrice(slide.buyPriceDzd)} DZD",
                            color = Color(0xFF6EE7B7),
                            fontFamily = font,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                if (!slide.isGold) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isArabic) "بيع" else "Sell",
                            color = Color.White.copy(alpha = 0.74f),
                            fontFamily = font,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${formatSquareCompactPrice(slide.sellPriceDzd)} DZD",
                                color = Color.White,
                                fontFamily = font,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isArabic) "الرسمي (البنك)" else "Official",
                        color = Color.White.copy(alpha = 0.74f),
                        fontFamily = font,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${formatSquareCompactPrice(slide.bankRateDzd)} DZD",
                            color = Color.White.copy(alpha = 0.90f),
                            fontFamily = font,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SquareEmptyCacheCard(
    isRefreshing: Boolean,
    errorMessage: String?,
    isArabic: Boolean,
    onRetry: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = colors.glassCard,
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimens.cardPaddingLarge),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = if (isRefreshing) Icons.Default.AutoGraph else Icons.Default.WarningAmber,
                contentDescription = null,
                tint = if (isRefreshing && colors.isDark) SquareGoldAccent else colors.adaptiveAmber,
                modifier = Modifier.size(dimens.iconSizeXl)
            )
            Spacer(modifier = Modifier.height(dimens.spacingSm))
            Text(
                text = when {
                    isRefreshing -> if (isArabic) "جاري جلب أسعار الذهب والعملات المباشرة..." else "Fetching live gold & FX market rates..."
                    errorMessage != null -> errorMessage
                    else -> if (isArabic) "لا توجد بيانات سوق مخزنة بعد" else "No market data cached yet"
                },
                color = colors.textPrimary,
                fontSize = typo.bodyLg,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(dimens.spacingMd))
            GlassButton(
                text = if (isArabic) "إعادة المحاولة" else "Retry Sync",
                onClick = onRetry,
                modifier = Modifier.testTag("square_retry_button")
            )
        }
    }
}
