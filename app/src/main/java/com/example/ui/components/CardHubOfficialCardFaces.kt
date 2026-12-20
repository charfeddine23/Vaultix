package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlgerianBankCardSpec
import com.example.data.AlgerianBankMotif
import com.example.data.UserSettings
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import com.example.viewmodel.FinancialSummary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun officialClassicBorderAccent(bankSpec: AlgerianBankCardSpec): Color =
    Color(bankSpec.accentHex)

internal fun officialVisaBorderAccent(provider: String): Color = when (provider.uppercase()) {
    "REDOTPAY" -> Color(0xFFFB7185)
    "BYBIT" -> Color(0xFFF7A600)
    "BINANCE" -> Color(0xFFF0B90B)
    else -> Color(0xFF38BDF8)
}

@Composable
internal fun OfficialClassicCardFace(
    summary: FinancialSummary,
    userSettings: UserSettings,
    bankSpec: AlgerianBankCardSpec,
    isArabic: Boolean,
    holdProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isStealth = LocalStealthMode.current
    val isEdahabia = bankSpec.motif == AlgerianBankMotif.EDAHABIA_ZELLIGE
    val isMcaFan = bankSpec.motif == AlgerianBankMotif.MCA_FAN
    val bankAccent = Color(bankSpec.accentHex)
    val bankSecondary = Color(bankSpec.secondaryTextHex)
    val bankGlowPrimary = Color(bankSpec.glowPrimaryHex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = bankSpec.gradientHexes.map { Color(it) },
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 650f)
                )
            )
            .border(
                width = if (holdProgress > 0.05f) 2.dp else 1.1.dp,
                brush = if (holdProgress > 0.05f) {
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF22D3EE), Color(0xFF10B981), Color.White)
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            bankSecondary.copy(alpha = 0.85f),
                            bankAccent.copy(alpha = 0.55f),
                            bankGlowPrimary.copy(alpha = 0.65f),
                            bankSecondary.copy(alpha = 0.45f)
                        )
                    )
                },
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        val isRtlCard = LocalLayoutDirection.current == LayoutDirection.Rtl
        Canvas(modifier = Modifier.fillMaxSize()) {
            val drawArtwork: DrawScope.() -> Unit = {
                when {
                    isEdahabia -> drawOfficialClassicEdahabiaArtwork(holdProgress = holdProgress)
                    isMcaFan -> drawMcaFanCardBackground(holdProgress = holdProgress)
                    else -> drawOfficialAlgerianBankArtwork(bankSpec = bankSpec, holdProgress = holdProgress)
                }
            }
            if (isRtlCard && !isMcaFan) {
                scale(scaleX = -1f, scaleY = 1f, pivot = center) {
                    drawArtwork()
                }
            } else {
                drawArtwork()
            }
        }

        val hasSmsBal = userSettings.latestSmsBalanceUpdatedAt > 0L || userSettings.latestSmsBalanceAmount >= 0.0
        val hubCardBalance = if (hasSmsBal) {
            userSettings.latestSmsBalanceAmount
        } else {
            summary.totalBalance
        }
        val classicDigits = userSettings.classicCardNumber.filter { it.isDigit() }
        val classicDisplayNum = if (classicDigits.isEmpty()) {
            if (isStealth) "••••  ••••  ••••  ••••" else bankSpec.defaultNumberPrefix
        } else {
            formatCardDigitsDisplay(userSettings.classicCardNumber, isStealth)
        }
        val expFormatted = userSettings.classicCardExpiry
            .ifBlank { "11/29" }
            .replace("/", " / ")

        if (isMcaFan) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val cardW = maxWidth

                    Text(
                        text = "FAN",
                        color = McaChampagneGold,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 18.dp, top = 14.dp),
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color(0xFF02341D).copy(alpha = 0.72f),
                                offset = Offset(0.8f, 1.4f),
                                blurRadius = 3f
                            )
                        )
                    )

                    McaShieldCrest(
                        modifier = Modifier
                            .offset(x = cardW * 0.515f, y = 10.dp)
                            .size(width = 58.dp, height = 74.dp)
                    )

                    OfficialAlgeriePosteWhiteLogo(
                        isArabic = false,
                        emblemTint = Color(0xFFFFF8E6),
                        subtitleTint = Color(0xFFFFEAB3),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 11.dp, end = 13.dp)
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 18.dp, top = 62.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OfficialEmvChipRealistic(modifier = Modifier.size(width = 42.dp, height = 31.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        McaClubCalligraphyMark()
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 66.dp, end = 12.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF042214).copy(alpha = 0.62f))
                            .border(0.9.dp, McaChampagneGold.copy(alpha = 0.62f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isArabic) "الرصيد" else "Balance",
                                color = McaChampagneGold,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 9.sp
                            )
                            Text(
                                text = if (isStealth) "••••••" else formatDzd(hubCardBalance),
                                color = if (!isStealth && hasSmsBal && hubCardBalance < 0.0) Color(0xFFFDA4AF) else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.2.sp,
                                lineHeight = 13.sp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = classicDisplayNum,
                            color = McaChampagneGold,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color(0xFF02311A).copy(alpha = 0.85f),
                                    offset = Offset(1f, 1.5f),
                                    blurRadius = 2.5f
                                )
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = userSettings.classicCardHolderName.ifBlank { "CARDHOLDER" }.uppercase(),
                                color = McaChampagneGold,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    shadow = Shadow(
                                        color = Color(0xFF02311A).copy(alpha = 0.78f),
                                        offset = Offset(0.5f, 1f),
                                        blurRadius = 1.8f
                                    )
                                )
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Row(
                                modifier = Modifier.padding(end = 40.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "EXP DATE",
                                        color = Color(0xFFE7CE78),
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        text = if (isStealth) "•• / ••" else expFormatted,
                                        color = McaChampagneGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "CVC",
                                        color = Color(0xFFE7CE78),
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Text(
                                        text = if (isStealth || userSettings.classicCardCvc.isBlank()) "•••" else userSettings.classicCardCvc,
                                        color = McaChampagneGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 18.dp,
                        end = if (isEdahabia) 52.dp else 18.dp,
                        top = 14.dp,
                        bottom = 14.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = if (isEdahabia) "الذهبية" else bankSpec.nameAr,
                            color = bankSecondary,
                            fontSize = if (isEdahabia) 11.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isArabic) bankSpec.cardTypeLabelAr else bankSpec.cardTypeLabel,
                            color = Color.White,
                            fontSize = if (isEdahabia) 20.sp else 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (isArabic) 0.sp else 1.4.sp,
                            lineHeight = 21.sp,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color(0xFF0F172A).copy(alpha = 0.45f),
                                    offset = Offset(0f, 1.5f),
                                    blurRadius = 3f
                                )
                            )
                        )
                    }

                    if (isEdahabia) {
                        OfficialAlgeriePosteWhiteLogo(isArabic = isArabic)
                    } else {
                        OfficialAlgerianCibBankBadge(bankSpec = bankSpec, isArabic = isArabic)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OfficialEmvChipRealistic(modifier = Modifier.size(width = 42.dp, height = 31.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        OfficialContactlessWaves(
                            modifier = Modifier.size(18.dp),
                            tint = bankSecondary.copy(alpha = 0.88f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF090D16).copy(alpha = 0.56f))
                            .border(0.9.dp, bankAccent.copy(alpha = 0.5f), RoundedCornerShape(11.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isArabic) "الرصيد" else "Balance",
                                color = bankSecondary,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 10.sp
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = if (isStealth) "••••••" else formatDzd(hubCardBalance),
                                    color = if (!isStealth && hasSmsBal && hubCardBalance < 0.0) Color(0xFFFDA4AF) else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.3.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = classicDisplayNum,
                            color = Color.White,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color(0xFF0A1B4D).copy(alpha = 0.85f),
                                    offset = Offset(1f, 1.5f),
                                    blurRadius = 2f
                                )
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userSettings.classicCardHolderName.ifBlank { "CARDHOLDER" }.uppercase(),
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color(0xFF0A1B4D).copy(alpha = 0.7f),
                                    offset = Offset(0.5f, 1f),
                                    blurRadius = 1.5f
                                )
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        modifier = Modifier.padding(end = 22.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isArabic) strings.cardExpiryLabel else "EXP DATE",
                                color = Color(0xFFBAE6FD),
                                fontSize = if (isArabic) 8.sp else 7.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (isArabic) 0.sp else 0.5.sp
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = if (isStealth) "•• / ••" else expFormatted,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isArabic) strings.cardCvcLabel else "CVC",
                                color = Color(0xFFBAE6FD),
                                fontSize = if (isArabic) 8.sp else 7.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (isArabic) 0.sp else 0.5.sp
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = if (isStealth || userSettings.classicCardCvc.isBlank()) "•••" else userSettings.classicCardCvc,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
