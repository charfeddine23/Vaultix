package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.isolateLtr
import java.util.Locale

@Composable
internal fun OfficialVisaCardFace(
    provider: String,
    holderName: String,
    cardNumber: String,
    expiry: String,
    cvc: String,
    cardBalanceUsd: Double = 0.0,
    binancePortfolioTotalUsd: Double = 0.0,
    binanceHoldingsCount: Int = 0,
    isArabic: Boolean,
    isDark: Boolean,
    holdProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val providerNorm = provider.uppercase()
    val isStealth = LocalStealthMode.current
    val stringsVisa = AppStrings.current
    val glowPrimary = officialVisaBorderAccent(providerNorm)

    val isDefaultLight = providerNorm == "DEFAULT" && !isDark
    val primaryTextColor = if (isDefaultLight) Color(0xFF0F172A) else Color.White
    val secondaryTextColor = when {
        providerNorm == "REDOTPAY" -> Color(0xFFFECDD3)
        providerNorm == "BYBIT" -> Color(0xFF9CA3AF)
        providerNorm == "BINANCE" -> Color(0xFFFDE68A).copy(alpha = 0.85f)
        isDark -> Color(0xFF94A3B8)
        else -> Color(0xFF64748B)
    }

    val cardBgBrush = when (providerNorm) {
        "REDOTPAY" -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFE11D48),
                Color(0xFFBE123C),
                Color(0xFF881337),
                Color(0xFF2B0613)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
        "BYBIT" -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF0B0E14),
                Color(0xFF151B26),
                Color(0xFF1E2533),
                Color(0xFF10141D)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
        "BINANCE" -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF0B0E11),
                Color(0xFF181A20),
                Color(0xFF1E2329),
                Color(0xFF0B0E11)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF0F172A),
                Color(0xFF1E293B),
                Color(0xFF0F2B48),
                Color(0xFF075985)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 600f)
        )
    }

    val cardBorderBrush = when (providerNorm) {
        "REDOTPAY" -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFFDA4AF).copy(alpha = 0.72f),
                Color(0xFF881337).copy(alpha = 0.45f),
                Color(0xFFFB7185).copy(alpha = 0.70f)
            )
        )
        "BYBIT" -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFF7A600).copy(alpha = 0.78f),
                Color(0xFF1E293B).copy(alpha = 0.55f),
                Color(0xFFFBBF24).copy(alpha = 0.65f)
            )
        )
        "BINANCE" -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFF0B90B).copy(alpha = 0.85f),
                Color(0xFF2B3139).copy(alpha = 0.55f),
                Color(0xFFFCD535).copy(alpha = 0.78f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF38BDF8).copy(alpha = 0.65f),
                Color(0xFF0F172A).copy(alpha = 0.4f),
                Color(0xFF0284C7).copy(alpha = 0.6f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(cardBgBrush)
            .border(width = 1.1.dp, brush = cardBorderBrush, shape = RoundedCornerShape(22.dp))
    ) {
        val isRtlVisaCard = LocalLayoutDirection.current == LayoutDirection.Rtl
        Canvas(modifier = Modifier.fillMaxSize()) {
            val drawVisaBg: DrawScope.() -> Unit = {
                when (providerNorm) {
                    "REDOTPAY" -> {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.height * 0.58f,
                            center = Offset(size.width * 0.90f, size.height * 0.44f),
                            style = Stroke(width = 24f)
                        )
                        drawCircle(
                            color = Color(0xFFFDA4AF).copy(alpha = 0.12f),
                            radius = size.height * 0.36f,
                            center = Offset(size.width * 0.90f, size.height * 0.44f),
                            style = Stroke(width = 14f)
                        )
                        val wave = Path().apply {
                            moveTo(0f, size.height * 0.65f)
                            quadraticTo(
                                size.width * 0.40f, size.height * 0.30f,
                                size.width, size.height * 0.18f
                            )
                            lineTo(size.width, 0f)
                            lineTo(0f, 0f)
                            close()
                        }
                        drawPath(
                            path = wave,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                    "BYBIT" -> {
                        val ray1 = Path().apply {
                            moveTo(size.width * 0.56f, 0f)
                            lineTo(size.width * 0.74f, 0f)
                            lineTo(size.width * 0.46f, size.height)
                            lineTo(size.width * 0.28f, size.height)
                            close()
                        }
                        drawPath(
                            path = ray1,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFF7A600).copy(alpha = 0.15f),
                                    Color(0xFFF7A600).copy(alpha = 0.02f)
                                )
                            )
                        )
                        val ray2 = Path().apply {
                            moveTo(size.width * 0.78f, 0f)
                            lineTo(size.width * 0.85f, 0f)
                            lineTo(size.width * 0.57f, size.height)
                            lineTo(size.width * 0.50f, size.height)
                            close()
                        }
                        drawPath(path = ray2, color = Color(0xFFF7A600).copy(alpha = 0.22f))
                    }
                    "BINANCE" -> {
                        val cx = size.width * 0.82f
                        val cy = size.height * 0.48f
                        val r = size.height * 0.48f
                        val outer = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r, cy)
                            close()
                        }
                        drawPath(path = outer, color = Color(0xFFF0B90B).copy(alpha = 0.14f), style = Stroke(width = 8f))
                        val mid = Path().apply {
                            moveTo(cx, cy - r * 0.64f)
                            lineTo(cx + r * 0.64f, cy)
                            lineTo(cx, cy + r * 0.64f)
                            lineTo(cx - r * 0.64f, cy)
                            close()
                        }
                        drawPath(path = mid, color = Color(0xFFFCD535).copy(alpha = 0.11f), style = Stroke(width = 4f))
                        val core = Path().apply {
                            moveTo(cx, cy - r * 0.26f)
                            lineTo(cx + r * 0.26f, cy)
                            lineTo(cx, cy + r * 0.26f)
                            lineTo(cx - r * 0.26f, cy)
                            close()
                        }
                        drawPath(path = core, color = Color(0xFFF0B90B).copy(alpha = 0.20f))
                    }
                    else -> {
                        val path = Path().apply {
                            moveTo(size.width * 0.45f, 0f)
                            lineTo(size.width * 0.85f, 0f)
                            lineTo(size.width * 0.55f, size.height)
                            lineTo(size.width * 0.15f, size.height)
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                }
                if (holdProgress > 0.02f) {
                    drawRoundRect(
                        color = glowPrimary.copy(alpha = 0.95f),
                        topLeft = Offset(0f, size.height - 6f),
                        size = Size(size.width * holdProgress, 6f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
            if (isRtlVisaCard) {
                scale(scaleX = -1f, scaleY = 1f, pivot = center) { drawVisaBg() }
            } else {
                drawVisaBg()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (providerNorm) {
                    "REDOTPAY" -> {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE11D48))
                                    )
                                }
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = if (isArabic) "ريدوت باي" else "RedotPay",
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (isArabic) 0.sp else 0.3.sp
                                )
                            }
                            Text(
                                text = if (isArabic) "بطاقة فيزا للعملات الرقمية" else "CRYPTO VISA CARD",
                                color = secondaryTextColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (isArabic) 0.sp else 0.8.sp
                            )
                        }
                    }
                    "BYBIT" -> {
                        Column {
                            if (isArabic) {
                                Text(
                                    text = "بايبت",
                                    color = Color(0xFFF7A600),
                                    fontSize = 17.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            } else {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = Color.White)) { append("BYB") }
                                        withStyle(SpanStyle(color = Color(0xFFF7A600))) { append("I") }
                                        withStyle(SpanStyle(color = Color.White)) { append("T") }
                                    },
                                    fontSize = 17.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.6.sp
                                )
                            }
                            Text(
                                text = if (isArabic) "بطاقة بايبت • خصم رقمي" else "BYBIT CARD • CRYPTO DEBIT",
                                color = Color(0xFFF7A600).copy(alpha = 0.88f),
                                fontSize = 7.8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (isArabic) 0.sp else 0.7.sp
                            )
                        }
                    }
                    "BINANCE" -> {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Canvas(modifier = Modifier.size(18.dp)) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val r = size.minDimension * 0.45f
                                    val centerDiamond = Path().apply {
                                        moveTo(cx, cy - r * 0.42f)
                                        lineTo(cx + r * 0.42f, cy)
                                        lineTo(cx, cy + r * 0.42f)
                                        lineTo(cx - r * 0.42f, cy)
                                        close()
                                    }
                                    drawPath(centerDiamond, Color(0xFFF0B90B))
                                    val ringDiamond = Path().apply {
                                        moveTo(cx, cy - r)
                                        lineTo(cx + r, cy)
                                        lineTo(cx, cy + r)
                                        lineTo(cx - r, cy)
                                        close()
                                    }
                                    drawPath(ringDiamond, Color(0xFFFCD535), style = Stroke(width = 3.2f))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "بينانس" else "BINANCE",
                                    color = Color(0xFFF0B90B),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (isArabic) 0.sp else 1.6.sp
                                )
                            }
                            Text(
                                text = if (isArabic) "بطاقة بينانس • فيزا رقمية" else "BINANCE CARD • CRYPTO VISA",
                                color = Color(0xFFFCD535).copy(alpha = 0.82f),
                                fontSize = 7.8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (isArabic) 0.sp else 0.7.sp
                            )
                        }
                    }
                    else -> {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VaultixLogoContainer(size = 20.dp, cornerRadius = 6.dp, padding = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Vaultix",
                                    color = primaryTextColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp
                                )
                            }
                            Text(
                                text = if (isArabic) "بطاقة خصم متميزة" else "PREMIER DEBIT",
                                color = secondaryTextColor,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (isArabic) 0.sp else 0.8.sp
                            )
                        }
                    }
                }

                if (providerNorm == "BYBIT") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.width(34.dp).height(20.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEB001B))
                            )
                            Box(
                                modifier = Modifier
                                    .padding(start = 13.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF79E1B).copy(alpha = 0.90f))
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (isArabic) "فيزا" else "VISA",
                        color = when (providerNorm) {
                            "BINANCE" -> Color(0xFFFCD535)
                            else -> Color.White
                        },
                        fontSize = if (isArabic) 20.sp else 24.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = if (isArabic) FontStyle.Normal else FontStyle.Italic,
                        letterSpacing = if (isArabic) 0.sp else 1.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (providerNorm == "BYBIT" || providerNorm == "BINANCE") {
                        OfficialEmvChipRealistic(modifier = Modifier.size(width = 40.dp, height = 30.dp))
                    } else {
                        OfficialSilverEmvChip(modifier = Modifier.size(width = 40.dp, height = 30.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OfficialContactlessWaves(
                        modifier = Modifier.size(18.dp),
                        tint = when (providerNorm) {
                            "REDOTPAY" -> Color.White.copy(alpha = 0.85f)
                            "BYBIT" -> Color(0xFFF7A600)
                            "BINANCE" -> Color(0xFFF0B90B)
                            else -> Color(0xFF94A3B8)
                        }
                    )
                }

                val formattedUsd = String.format(Locale.US, "$%,.2f", cardBalanceUsd)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when (providerNorm) {
                                "REDOTPAY" -> Color.White.copy(alpha = 0.16f)
                                "BYBIT" -> Color(0xFFF7A600).copy(alpha = 0.16f)
                                "BINANCE" -> Color(0xFFF0B90B).copy(alpha = 0.16f)
                                else -> Color(0xFF0284C7).copy(alpha = 0.25f)
                            }
                        )
                        .border(
                            1.dp,
                            when (providerNorm) {
                                "REDOTPAY" -> Color.White.copy(alpha = 0.45f)
                                "BYBIT" -> Color(0xFFF7A600).copy(alpha = 0.55f)
                                "BINANCE" -> Color(0xFFF0B90B).copy(alpha = 0.60f)
                                else -> Color(0xFF38BDF8).copy(alpha = 0.5f)
                            },
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (providerNorm == "DEFAULT") {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = when (providerNorm) {
                                "REDOTPAY" -> if (isStealth) "RedotPay • ••••" else if (isArabic) "ريدوت باي • ${isolateLtr(formattedUsd)}" else "RedotPay • $formattedUsd"
                                "BYBIT" -> if (isStealth) "Bybit • ••••" else if (isArabic) "بايبت • ${isolateLtr(formattedUsd)}" else "Bybit • $formattedUsd"
                                "BINANCE" -> when {
                                    isStealth -> if (isArabic) "بينانس • ••••" else "Binance • $ ••••"
                                    binanceHoldingsCount > 0 -> if (isArabic) {
                                        "${isolateLtr(String.format(Locale.US, "$%,.2f", binancePortfolioTotalUsd))} • $binanceHoldingsCount عملات"
                                    } else {
                                        String.format(Locale.US, "$%,.2f • %d Crypto", binancePortfolioTotalUsd, binanceHoldingsCount)
                                    }
                                    else -> if (isArabic) "محفظة العملات الرقمية" else "Crypto Wallet"
                                }
                                else -> if (isStealth) "Visa • ••••" else if (isArabic) "فيزا • ${isolateLtr(formattedUsd)}" else "Visa • $formattedUsd"
                            },
                            color = when (providerNorm) {
                                "REDOTPAY" -> Color.White
                                "BYBIT" -> Color(0xFFF7A600)
                                "BINANCE" -> Color(0xFFF0B90B)
                                else -> Color(0xFF38BDF8)
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val displayNumber = formatOfficialVisaNumberDisplay(
                rawDigits = cardNumber,
                provider = providerNorm,
                isStealth = isStealth
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = displayNumber,
                    color = primaryTextColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) "صاحب البطاقة" else "CARDHOLDER",
                        color = secondaryTextColor,
                        fontSize = if (isArabic) 8.sp else 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isArabic) 0.sp else 0.4.sp
                    )
                    Text(
                        text = holderName.ifBlank { "CARDHOLDER" }.uppercase(),
                        color = primaryTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isArabic) stringsVisa.cardExpiryLabel else "VALID THRU",
                            color = secondaryTextColor,
                            fontSize = if (isArabic) 8.sp else 7.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = if (isStealth) "••/••" else expiry.ifBlank { "08/28" },
                                color = primaryTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isArabic) stringsVisa.cardCvcLabel else "CVC",
                            color = secondaryTextColor,
                            fontSize = if (isArabic) 8.sp else 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (isArabic) 0.sp else 0.5.sp
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = if (isStealth || cvc.isBlank()) "•••" else cvc,
                                color = primaryTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OfficialAddThirdCardFace(
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val goldAccent = Color(0xFFF0B90B)
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF17123B),
                        Color(0xFF281B68),
                        Color(0xFF3E269E)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 600f)
                )
            )
            .border(1.1.dp, goldAccent.copy(alpha = 0.52f), RoundedCornerShape(22.dp))
            .padding(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(goldAccent.copy(alpha = 0.16f))
                    .border(1.2.dp, goldAccent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = if (isArabic) "إضافة بطاقة ثالثة" else "Add Third Card",
                    tint = goldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = if (isArabic) "إضافة بطاقة ثالثة رسمية" else "Add Official Third Card",
                color = Color.White,
                fontFamily = font,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (isArabic) "اضغط لاختيار بينانس أو ريدوت باي أو بايبت أو فيزا" else "Tap to setup Binance, RedotPay, Bybit or Visa",
                color = Color.White.copy(alpha = 0.72f),
                fontFamily = font,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatOfficialVisaNumberDisplay(
    rawDigits: String,
    provider: String,
    isStealth: Boolean
): String {
    val digits = rawDigits.filter { it.isDigit() }
    if (digits.isEmpty()) {
        return when {
            isStealth -> "••••  ••••  ••••  ••••"
            provider == "BYBIT" -> "5316  ••••  ••••  8890"
            provider == "BINANCE" -> "4895  ••••  ••••  2026"
            else -> "4152  ••••  ••••  3120"
        }
    }
    if (isStealth) {
        val last4 = if (digits.length >= 4) digits.takeLast(4) else digits.padStart(4, '•')
        return "••••  ••••  ••••  $last4"
    }
    return digits.chunked(4).joinToString("  ")
}
