package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlgerianBankCardSpec
import com.example.data.AlgerianBankMotif
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun OfficialEmvChipRealistic(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFEF08A),
                        Color(0xFFEAB308),
                        Color(0xFFCA8A04)
                    )
                )
            )
            .border(0.8.dp, Color(0xFF713F12).copy(alpha = 0.6f), RoundedCornerShape(6.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeColor = Color(0xFF713F12).copy(alpha = 0.5f)
            drawLine(strokeColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1f)
            drawLine(strokeColor, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 1f)
            drawLine(strokeColor, Offset(size.width * 0.65f, 0f), Offset(size.width * 0.65f, size.height), strokeWidth = 1f)
        }
    }
}

@Composable
internal fun OfficialSilverEmvChip(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF8FAFC),
                        Color(0xFFCBD5E1),
                        Color(0xFF94A3B8)
                    )
                )
            )
            .border(0.8.dp, Color(0xFF475569).copy(alpha = 0.6f), RoundedCornerShape(6.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeColor = Color(0xFF334155).copy(alpha = 0.5f)
            drawLine(strokeColor, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1f)
            drawLine(strokeColor, Offset(size.width * 0.35f, 0f), Offset(size.width * 0.35f, size.height), strokeWidth = 1f)
            drawLine(strokeColor, Offset(size.width * 0.65f, 0f), Offset(size.width * 0.65f, size.height), strokeWidth = 1f)
        }
    }
}

@Composable
internal fun OfficialContactlessWaves(modifier: Modifier = Modifier, tint: Color = Color.White) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier = modifier) {
        val drawWaves: DrawScope.() -> Unit = {
            val stroke = Stroke(width = 1.8f)
            val cy = size.height / 2f
            drawArc(
                color = tint,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(-size.width * 0.2f, cy - size.height * 0.25f),
                size = Size(size.width * 0.5f, size.height * 0.5f),
                style = stroke
            )
            drawArc(
                color = tint,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(-size.width * 0.2f, cy - size.height * 0.45f),
                size = Size(size.width * 0.9f, size.height * 0.9f),
                style = stroke
            )
        }
        if (isRtl) {
            scale(scaleX = -1f, scaleY = 1f, pivot = center) { drawWaves() }
        } else {
            drawWaves()
        }
    }
}

@Composable
internal fun OfficialAlgeriePosteWhiteLogo(
    isArabic: Boolean = false,
    emblemTint: Color = Color.White,
    subtitleTint: Color = Color(0xFFBAE6FD),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(width = 40.dp, height = 26.dp)) {
            val w = size.width
            val h = size.height
            val crescentPath = Path().apply {
                moveTo(w * 0.08f, h * 0.30f)
                cubicTo(w * 0.36f, h * 0.02f, w * 0.92f, h * 0.06f, w * 0.90f, h * 0.46f)
                cubicTo(w * 0.88f, h * 0.84f, w * 0.40f, h * 0.92f, w * 0.16f, h * 0.68f)
                cubicTo(w * 0.34f, h * 0.66f, w * 0.64f, h * 0.56f, w * 0.64f, h * 0.36f)
                cubicTo(w * 0.64f, h * 0.22f, w * 0.36f, h * 0.24f, w * 0.08f, h * 0.30f)
                close()
            }
            drawPath(path = crescentPath, color = emblemTint)
            drawLine(
                color = emblemTint,
                start = Offset(w * 0.18f, h * 0.88f),
                end = Offset(w * 0.82f, h * 0.72f),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = "بريد الجزائر",
            color = emblemTint,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 9.sp
        )
        if (!isArabic) {
            Text(
                text = "ALGÉRIE POSTE",
                color = subtitleTint,
                fontSize = 5.8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                lineHeight = 7.sp
            )
        }
    }
}

@Composable
internal fun OfficialAlgerianCibBankBadge(bankSpec: AlgerianBankCardSpec, isArabic: Boolean = false) {
    val accent = Color(bankSpec.accentHex)
    Column(horizontalAlignment = Alignment.End) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isArabic) bankSpec.shortCodeAr else bankSpec.shortCode,
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (isArabic) 0.sp else 0.6.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (isArabic) "الشبكة البنكية المشتركة" else "CIB INTERBANK",
            color = accent.copy(alpha = 0.90f),
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (isArabic) 0.sp else 0.7.sp
        )
    }
}

internal fun DrawScope.drawOfficialClassicEdahabiaArtwork(holdProgress: Float) {
    val glossPath = Path().apply {
        moveTo(0f, size.height * 0.56f)
        quadraticTo(size.width * 0.30f, size.height * 0.32f, size.width * 0.78f, size.height * 0.24f)
        lineTo(size.width * 0.84f, 0f)
        lineTo(0f, 0f)
        close()
    }
    drawPath(
        path = glossPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF60A5FA).copy(alpha = 0.20f), Color(0xFF93C5FD).copy(alpha = 0.04f))
        )
    )

    val step = 16f
    var diagX = -size.height
    while (diagX < size.width + size.height) {
        drawLine(
            color = Color.White.copy(alpha = 0.025f),
            start = Offset(diagX, 0f),
            end = Offset(diagX + size.height, size.height),
            strokeWidth = 1f
        )
        diagX += step
    }

    val watermarkStroke = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val landmarkTint = Color(0xFF93C5FD).copy(alpha = 0.22f)
    val landmarkFaint = Color(0xFFBAE6FD).copy(alpha = 0.14f)

    val maqamBaseY = size.height * 0.97f
    val maqamCenterX = size.width * 0.13f
    val maqamTopY = size.height * 0.56f
    drawPath(
        path = Path().apply {
            moveTo(maqamCenterX - size.width * 0.055f, maqamBaseY)
            quadraticTo(maqamCenterX - size.width * 0.015f, size.height * 0.72f, maqamCenterX - size.width * 0.008f, maqamTopY)
            lineTo(maqamCenterX + size.width * 0.008f, maqamTopY)
            quadraticTo(maqamCenterX + size.width * 0.015f, size.height * 0.72f, maqamCenterX + size.width * 0.055f, maqamBaseY)
        },
        color = landmarkTint,
        style = watermarkStroke
    )
    drawLine(landmarkFaint, Offset(maqamCenterX, maqamTopY + 4f), Offset(maqamCenterX, maqamBaseY), strokeWidth = 1.4f)

    val minaretX = size.width * 0.42f
    val minaretW = size.width * 0.042f
    val minaretTopY = size.height * 0.28f
    drawRect(landmarkTint, Offset(minaretX, minaretTopY), Size(minaretW, size.height - minaretTopY), style = watermarkStroke)
    drawPath(
        path = Path().apply {
            moveTo(minaretX, minaretTopY)
            lineTo(minaretX + minaretW / 2f, minaretTopY - size.height * 0.06f)
            lineTo(minaretX + minaretW, minaretTopY)
        },
        color = landmarkTint,
        style = watermarkStroke
    )
    for (tier in 1..4) {
        val ty = minaretTopY + (size.height - minaretTopY) * (tier * 0.2f)
        drawLine(landmarkFaint, Offset(minaretX, ty), Offset(minaretX + minaretW, ty), strokeWidth = 1.2f)
    }

    val archStartX = size.width * 0.22f
    val archWidth = size.width * 0.032f
    for (i in 0..4) {
        val ax = archStartX + i * (archWidth + 4f)
        val ay = size.height * 0.78f
        drawPath(
            path = Path().apply {
                moveTo(ax, size.height)
                lineTo(ax, ay + 10f)
                quadraticTo(ax + archWidth / 2f, ay, ax + archWidth, ay + 10f)
                lineTo(ax + archWidth, size.height)
            },
            color = landmarkFaint,
            style = watermarkStroke
        )
    }

    val domeLeftX = size.width * 0.56f
    val domeRightX = size.width * 0.80f
    drawPath(
        path = Path().apply {
            moveTo(domeLeftX, size.height * 0.94f)
            quadraticTo((domeLeftX + domeRightX) / 2f, size.height * 0.70f, domeRightX, size.height * 0.94f)
        },
        color = landmarkTint,
        style = watermarkStroke
    )
    drawPath(
        path = Path().apply {
            moveTo(domeLeftX + 18f, size.height * 0.94f)
            quadraticTo((domeLeftX + domeRightX) / 2f, size.height * 0.76f, domeRightX - 18f, size.height * 0.94f)
        },
        color = landmarkFaint,
        style = watermarkStroke
    )

    val mosaicBoundaryPath = Path().apply {
        moveTo(size.width * 0.835f, 0f)
        quadraticTo(size.width * 0.895f, size.height * 0.45f, size.width * 0.845f, size.height)
    }
    val mosaicClipPath = Path().apply {
        addPath(mosaicBoundaryPath)
        lineTo(size.width, size.height)
        lineTo(size.width, 0f)
        close()
    }
    drawPath(mosaicBoundaryPath, Color(0xFF09163A).copy(alpha = 0.55f), style = Stroke(width = 7f))

    clipPath(mosaicClipPath) {
        drawRect(Color(0xFF1E3A8A), Offset(size.width * 0.81f, 0f), Size(size.width * 0.22f, size.height))
        val tilePalette = listOf(
            Color(0xFFFACC15), Color(0xFFFFFFFF), Color(0xFF38BDF8), Color(0xFF1D4ED8),
            Color(0xFFFDE047), Color(0xFFE0F2FE), Color(0xFF0284C7), Color(0xFF1E3A8A)
        )
        val cellW = size.width * 0.068f
        val cellH = size.height / 5.4f
        val startX = size.width * 0.81f
        for (r in -1..7) {
            for (c in 0..4) {
                val cx = startX + c * cellW + (if (r % 2 == 0) 0f else cellW * 0.5f)
                val cy = r * cellH
                val baseIdx = (r * 3 + c * 5 + 10).let { if (it < 0) -it else it }
                val diamond = Path().apply {
                    moveTo(cx, cy - cellH * 0.5f)
                    lineTo(cx + cellW * 0.5f, cy)
                    lineTo(cx, cy + cellH * 0.5f)
                    lineTo(cx - cellW * 0.5f, cy)
                    close()
                }
                drawPath(diamond, tilePalette[baseIdx % tilePalette.size])
                drawPath(diamond, Color(0xFF0F2566).copy(alpha = 0.45f), style = Stroke(width = 1.2f))
                if ((r + c) % 2 == 0) {
                    val starColor = when ((r + c * 2) % 3) {
                        0 -> Color(0xFFFACC15)
                        1 -> Color.White
                        else -> Color(0xFF38BDF8)
                    }
                    val outerR = cellW * 0.36f
                    val innerR = cellW * 0.18f
                    val starPath = Path()
                    for (p in 0 until 16) {
                        val angle = (p * PI / 8.0).toFloat()
                        val rad = if (p % 2 == 0) outerR else innerR
                        val sx = cx + cos(angle) * rad
                        val sy = cy + sin(angle) * rad
                        if (p == 0) starPath.moveTo(sx, sy) else starPath.lineTo(sx, sy)
                    }
                    starPath.close()
                    drawPath(starPath, starColor)
                    drawPath(starPath, Color(0xFF1E3A8A).copy(alpha = 0.55f), style = Stroke(width = 1.0f))
                }
            }
        }
    }

    drawPath(mosaicBoundaryPath, Color(0xFF93C5FD).copy(alpha = 0.45f), style = Stroke(width = 1.4f))

    if (holdProgress > 0.02f) {
        drawRoundRect(
            color = Color(0xFF22D3EE).copy(alpha = 0.9f),
            topLeft = Offset(0f, size.height - 6f),
            size = Size(size.width * holdProgress, 6f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}

internal fun DrawScope.drawOfficialAlgerianBankArtwork(
    bankSpec: AlgerianBankCardSpec,
    holdProgress: Float
) {
    val accent = Color(bankSpec.accentHex)
    val secondary = Color(bankSpec.secondaryTextHex)

    when (bankSpec.motif) {
        AlgerianBankMotif.MCA_FAN -> drawMcaFanCardBackground(holdProgress = holdProgress)
        AlgerianBankMotif.EMERALD_ARCS,
        AlgerianBankMotif.EDAHABIA_ZELLIGE -> {
            drawCircle(accent.copy(alpha = 0.12f), size.height * 0.62f, Offset(size.width * 0.88f, size.height * 0.42f), style = Stroke(width = 24f))
            drawCircle(secondary.copy(alpha = 0.10f), size.height * 0.40f, Offset(size.width * 0.88f, size.height * 0.42f), style = Stroke(width = 12f))
        }
        AlgerianBankMotif.SOVEREIGN_RINGS -> {
            for (ring in 1..3) {
                drawCircle(accent.copy(alpha = 0.15f - ring * 0.03f), size.height * (0.28f + ring * 0.18f), Offset(size.width * 0.84f, size.height * 0.48f), style = Stroke(width = 6f))
            }
        }
        AlgerianBankMotif.DIAGONAL_RIBBONS -> {
            val ray1 = Path().apply {
                moveTo(size.width * 0.54f, 0f)
                lineTo(size.width * 0.74f, 0f)
                lineTo(size.width * 0.46f, size.height)
                lineTo(size.width * 0.26f, size.height)
                close()
            }
            drawPath(ray1, accent.copy(alpha = 0.11f))
            val ray2 = Path().apply {
                moveTo(size.width * 0.78f, 0f)
                lineTo(size.width * 0.88f, 0f)
                lineTo(size.width * 0.60f, size.height)
                lineTo(size.width * 0.50f, size.height)
                close()
            }
            drawPath(ray2, Color.White.copy(alpha = 0.08f))
        }
        AlgerianBankMotif.ISLAMIC_STAR_LATTICE -> {
            val cx = size.width * 0.84f
            val cy = size.height * 0.48f
            val r = size.height * 0.38f
            val star = Path()
            for (p in 0 until 16) {
                val angle = (p * PI / 8.0).toFloat()
                val rad = if (p % 2 == 0) r else r * 0.52f
                val px = cx + cos(angle) * rad
                val py = cy + sin(angle) * rad
                if (p == 0) star.moveTo(px, py) else star.lineTo(px, py)
            }
            star.close()
            drawPath(star, accent.copy(alpha = 0.16f), style = Stroke(width = 4.5f))
            drawCircle(accent.copy(alpha = 0.12f), r * 0.34f, Offset(cx, cy), style = Stroke(width = 3f))
        }
        AlgerianBankMotif.SPLIT_DYNAMIC -> {
            val split = Path().apply {
                moveTo(size.width * 0.58f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(size.width * 0.36f, size.height)
                close()
            }
            drawPath(split, Color.Black.copy(alpha = 0.22f))
            drawLine(accent.copy(alpha = 0.38f), Offset(size.width * 0.58f, 0f), Offset(size.width * 0.36f, size.height), strokeWidth = 3f)
        }
    }

    if (holdProgress > 0.02f) {
        drawRoundRect(
            color = accent.copy(alpha = 0.92f),
            topLeft = Offset(0f, size.height - 6f),
            size = Size(size.width * holdProgress, 6f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}
