package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// --- Brand-Specific Shape Motif Painters ---

internal fun DrawScope.drawCameraLensMotif(
    w: Float, h: Float, primary: Color, secondary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val cx = w * 0.84f
    val cy = h * 0.34f
    drawRoundRect(
        color = primary.copy(alpha = alpha * 0.85f),
        topLeft = Offset(cx - 34.dp.toPx(), cy - 34.dp.toPx()),
        size = Size(68.dp.toPx(), 68.dp.toPx()),
        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(
        color = accent.copy(alpha = alpha * (0.8f + 0.2f * pulse)),
        radius = (17f + 2.5f * pulse).dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 2.2.dp.toPx())
    )
    drawCircle(
        color = secondary.copy(alpha = alpha),
        radius = 4.dp.toPx(),
        center = Offset(cx + 21.dp.toPx(), cy - 21.dp.toPx())
    )
}

internal fun DrawScope.drawPostalArcsMotif(
    w: Float, h: Float, primary: Color, secondary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val center = Offset(w * 0.88f, h * 0.86f)
    listOf(28f, 48f, 68f).forEachIndexed { idx, rad ->
        drawCircle(
            color = (if (idx % 2 == 0) primary else accent).copy(alpha = alpha * (0.65f + 0.25f * pulse)),
            radius = rad.dp.toPx(),
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
    drawLine(
        color = secondary.copy(alpha = alpha * 0.65f),
        start = Offset(w * 0.08f, h * 0.88f),
        end = Offset(w * 0.56f, h * 0.88f),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawCrystalFacetsMotif(
    w: Float, h: Float, primary: Color, secondary: Color, accent: Color, alpha: Float
) {
    val facet1 = Path().apply {
        moveTo(w * 0.72f, 0f)
        lineTo(w, 0f)
        lineTo(w, h * 0.62f)
        lineTo(w * 0.58f, h * 0.28f)
        close()
    }
    drawPath(facet1, color = primary.copy(alpha = alpha * 0.6f))
    drawPath(facet1, color = accent.copy(alpha = alpha * 0.7f), style = Stroke(width = 1.3.dp.toPx()))
    val facet2 = Path().apply {
        moveTo(w * 0.82f, h * 0.38f)
        lineTo(w, h * 0.68f)
        lineTo(w * 0.70f, h)
        close()
    }
    drawPath(facet2, color = secondary.copy(alpha = alpha * 0.75f))
}

internal fun DrawScope.drawCryptoHexMotif(
    w: Float, h: Float, primary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val cx = w * 0.85f
    val cy = h * 0.42f
    listOf(24f, 40f).forEach { radiusDp ->
        val rad = radiusDp.dp.toPx()
        val hex = Path().apply {
            for (i in 0 until 6) {
                val angle = (i * 60.0) * PI / 180.0
                val px = cx + rad * cos(angle).toFloat()
                val py = cy + rad * sin(angle).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
        drawPath(
            path = hex,
            color = (if (radiusDp < 30f) accent else primary).copy(alpha = alpha * (0.75f + 0.25f * pulse)),
            style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}

internal fun DrawScope.drawCryptoDiamondsMotif(
    w: Float, h: Float, primary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val cx = w * 0.84f
    val cy = h * 0.44f
    rotate(degrees = 45f, pivot = Offset(cx, cy)) {
        val outer = 38.dp.toPx()
        val inner = 20.dp.toPx()
        drawRect(
            color = primary.copy(alpha = alpha * 0.85f),
            topLeft = Offset(cx - outer / 2f, cy - outer / 2f),
            size = Size(outer, outer),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawRect(
            color = accent.copy(alpha = alpha * (0.65f + 0.35f * pulse)),
            topLeft = Offset(cx - inner / 2f, cy - inner / 2f),
            size = Size(inner, inner)
        )
    }
}

internal fun DrawScope.drawGoogleAuroraOrbsMotif(
    w: Float, h: Float, pulse: Float, alpha: Float
) {
    val orbs = listOf(
        Triple(Offset(w * 0.78f, h * 0.24f), 26.dp.toPx(), Color(0xFF4285F4)),
        Triple(Offset(w * 0.90f, h * 0.44f), 20.dp.toPx(), Color(0xFFEA4335)),
        Triple(Offset(w * 0.74f, h * 0.62f), 18.dp.toPx(), Color(0xFFFBBC05)),
        Triple(Offset(w * 0.88f, h * 0.76f), 22.dp.toPx(), Color(0xFF34A853))
    )
    orbs.forEach { (center, r, col) ->
        drawCircle(
            color = col.copy(alpha = alpha * (0.75f + 0.2f * pulse)),
            radius = r * (0.94f + 0.08f * pulse),
            center = center
        )
    }
}

internal fun DrawScope.drawSocialWavesMotif(
    w: Float, h: Float, primary: Color, secondary: Color, pulse: Float, alpha: Float
) {
    val wave = Path().apply {
        moveTo(0f, h * 0.78f)
        cubicTo(w * 0.32f, h * 0.56f, w * 0.66f, h * 0.96f, w, h * 0.62f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(wave, color = primary.copy(alpha = alpha * 0.65f))
    drawCircle(
        color = secondary.copy(alpha = alpha * (0.7f + 0.25f * pulse)),
        radius = 30.dp.toPx(),
        center = Offset(w * 0.88f, h * 0.22f),
        style = Stroke(width = 2.dp.toPx())
    )
}

internal fun DrawScope.drawTikTokSoundWavesMotif(
    w: Float, h: Float, primary: Color, secondary: Color, pulse: Float, alpha: Float
) {
    // Dual offset cyan + pink sonar bars
    val baseX = w * 0.74f
    val heights = listOf(16f, 28f, 40f, 24f, 34f)
    heights.forEachIndexed { idx, barDp ->
        val x = baseX + idx * 10.dp.toPx()
        val barH = barDp.dp.toPx() * (0.75f + 0.3f * ((pulse + idx * 0.2f) % 1f))
        drawLine(
            color = primary.copy(alpha = alpha),
            start = Offset(x - 1.5.dp.toPx(), h * 0.52f - barH / 2f),
            end = Offset(x - 1.5.dp.toPx(), h * 0.52f + barH / 2f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = secondary.copy(alpha = alpha),
            start = Offset(x + 1.5.dp.toPx(), h * 0.52f - barH / 2f),
            end = Offset(x + 1.5.dp.toPx(), h * 0.52f + barH / 2f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawChatBubblesMotif(
    w: Float, h: Float, primary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val bx = w * 0.76f
    val by = h * 0.24f
    drawRoundRect(
        color = primary.copy(alpha = alpha * 0.9f),
        topLeft = Offset(bx, by),
        size = Size(52.dp.toPx(), 36.dp.toPx()),
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(
        color = accent.copy(alpha = alpha * (0.7f + 0.3f * pulse)),
        radius = 4.dp.toPx(),
        center = Offset(bx + 15.dp.toPx(), by + 18.dp.toPx())
    )
    drawCircle(
        color = accent.copy(alpha = alpha * (0.7f + 0.3f * pulse)),
        radius = 4.dp.toPx(),
        center = Offset(bx + 26.dp.toPx(), by + 18.dp.toPx())
    )
    drawCircle(
        color = accent.copy(alpha = alpha * (0.7f + 0.3f * pulse)),
        radius = 4.dp.toPx(),
        center = Offset(bx + 37.dp.toPx(), by + 18.dp.toPx())
    )
}

internal fun DrawScope.drawPaperPlaneMotif(
    w: Float, h: Float, primary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val plane = Path().apply {
        moveTo(w * 0.74f, h * 0.36f)
        lineTo(w * 0.94f, h * 0.18f)
        lineTo(w * 0.86f, h * 0.48f)
        close()
    }
    drawPath(plane, color = primary.copy(alpha = alpha * (0.85f + 0.15f * pulse)))
    drawLine(
        color = accent.copy(alpha = alpha * 0.8f),
        start = Offset(w * 0.54f, h * 0.56f),
        end = Offset(w * 0.72f, h * 0.39f),
        strokeWidth = 1.8.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
    )
}

internal fun DrawScope.drawSparkStarsMotif(
    w: Float, h: Float, primary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val stars = listOf(
        Triple(Offset(w * 0.84f, h * 0.28f), 18.dp.toPx(), primary),
        Triple(Offset(w * 0.72f, h * 0.48f), 11.dp.toPx(), accent)
    )
    stars.forEach { (center, r, col) ->
        val p = Path().apply {
            moveTo(center.x, center.y - r)
            quadraticTo(center.x, center.y, center.x + r, center.y)
            quadraticTo(center.x, center.y, center.x, center.y + r)
            quadraticTo(center.x, center.y, center.x - r, center.y)
            quadraticTo(center.x, center.y, center.x, center.y - r)
            close()
        }
        drawPath(p, color = col.copy(alpha = alpha * (0.8f + 0.2f * pulse)))
    }
}

internal fun DrawScope.drawDiagonalSlashesMotif(
    w: Float, h: Float, primary: Color, accent: Color, alpha: Float
) {
    drawLine(
        color = primary.copy(alpha = alpha * 0.7f),
        start = Offset(w * 0.72f, 0f),
        end = Offset(w * 0.96f, h),
        strokeWidth = 4.dp.toPx()
    )
    drawLine(
        color = accent.copy(alpha = alpha * 0.75f),
        start = Offset(w * 0.96f, 0f),
        end = Offset(w * 0.72f, h),
        strokeWidth = 2.dp.toPx()
    )
}

internal fun DrawScope.drawCinemaStripesMotif(
    w: Float, h: Float, primary: Color, secondary: Color, alpha: Float
) {
    listOf(0.74f, 0.82f, 0.90f).forEachIndexed { i, xFrac ->
        drawRect(
            color = (if (i == 1) primary else secondary).copy(alpha = alpha * 0.65f),
            topLeft = Offset(w * xFrac, 0f),
            size = Size(10.dp.toPx(), h)
        )
    }
}

internal fun DrawScope.drawSpotifySoundRingsMotif(
    w: Float, h: Float, primary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val cx = w * 0.88f
    val cy = h * 0.56f
    listOf(20f, 34f, 48f).forEachIndexed { idx, rDp ->
        drawArc(
            color = (if (idx == 0) accent else primary).copy(alpha = alpha * (0.75f + 0.25f * pulse)),
            startAngle = 200f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(cx - rDp.dp.toPx(), cy - rDp.dp.toPx()),
            size = Size(rDp.dp.toPx() * 2f, rDp.dp.toPx() * 2f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

internal fun DrawScope.drawOrbitNodesMotif(
    w: Float, h: Float, primary: Color, accent: Color, pulse: Float, alpha: Float
) {
    val c = Offset(w * 0.85f, h * 0.42f)
    drawCircle(
        color = primary.copy(alpha = alpha * 0.7f),
        radius = 28.dp.toPx(),
        center = c,
        style = Stroke(width = 1.6.dp.toPx())
    )
    listOf(0f, 120f, 240f).forEach { deg ->
        val rad = deg * PI / 180.0
        val pt = Offset(c.x + 28.dp.toPx() * cos(rad).toFloat(), c.y + 28.dp.toPx() * sin(rad).toFloat())
        drawCircle(color = accent.copy(alpha = alpha * (0.8f + 0.2f * pulse)), radius = 4.5.dp.toPx(), center = pt)
    }
}

internal fun DrawScope.drawCodeNodesMotif(
    w: Float, h: Float, primary: Color, secondary: Color, alpha: Float
) {
    val p1 = Offset(w * 0.78f, h * 0.22f)
    val p2 = Offset(w * 0.78f, h * 0.72f)
    val p3 = Offset(w * 0.90f, h * 0.45f)
    drawLine(primary.copy(alpha = alpha), p1, p2, strokeWidth = 2.dp.toPx())
    drawLine(secondary.copy(alpha = alpha), p1, p3, strokeWidth = 2.dp.toPx())
    listOf(p1, p2, p3).forEach { pt ->
        drawCircle(primary.copy(alpha = alpha * 1.1f), radius = 4.5.dp.toPx(), center = pt)
    }
}

internal fun DrawScope.drawCardRibbonsMotif(
    w: Float, h: Float, primary: Color, secondary: Color, accent: Color, alpha: Float
) {
    drawRoundRect(
        color = primary.copy(alpha = alpha * 0.55f),
        topLeft = Offset(w * 0.72f, h * 0.16f),
        size = Size(38.dp.toPx(), 46.dp.toPx()),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
    )
    drawRoundRect(
        color = accent.copy(alpha = alpha * 0.65f),
        topLeft = Offset(w * 0.79f, h * 0.26f),
        size = Size(38.dp.toPx(), 46.dp.toPx()),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        style = Stroke(width = 1.6.dp.toPx())
    )
    drawCircle(color = secondary.copy(alpha = alpha * 0.5f), radius = 8.dp.toPx(), center = Offset(w * 0.88f, h * 0.74f))
}

internal fun DrawScope.drawLiquidAuroraMotif(
    w: Float, h: Float, primary: Color, secondary: Color, pulse: Float, alpha: Float
) {
    drawCircle(
        color = primary.copy(alpha = alpha * 0.5f),
        radius = 40.dp.toPx() * (0.9f + 0.1f * pulse),
        center = Offset(w * 0.90f, h * 0.25f)
    )
    drawCircle(
        color = secondary.copy(alpha = alpha * 0.4f),
        radius = 28.dp.toPx(),
        center = Offset(w * 0.76f, h * 0.75f)
    )
}
