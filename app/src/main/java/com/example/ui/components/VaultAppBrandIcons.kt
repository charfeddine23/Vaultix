package com.example.ui.components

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

internal fun authenticBrandBackgroundBrush(id: String, primary: Color, secondary: Color): Brush {
    return when (id) {
        "instagram" -> Brush.linearGradient(
            colors = listOf(Color(0xFF833AB4), Color(0xFFE1306C), Color(0xFFF77737), Color(0xFFFCAF45)),
            start = Offset(0f, 140f),
            end = Offset(140f, 0f)
        )
        "tiktok", "x_twitter" -> Brush.linearGradient(
            colors = listOf(Color(0xFF0B0F17), Color(0xFF181C28))
        )
        "netflix" -> Brush.linearGradient(
            colors = listOf(Color(0xFF140708), Color(0xFF280B0E))
        )
        "binance", "bybit" -> Brush.linearGradient(
            colors = listOf(Color(0xFF14171F), Color(0xFF1F242D))
        )
        "google" -> Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9))
        )
        "snapchat" -> Brush.linearGradient(
            colors = listOf(Color(0xFFFFFC00), Color(0xFFFACC15))
        )
        "youtube" -> Brush.linearGradient(
            colors = listOf(Color(0xFFFF0000), Color(0xFFCC0000))
        )
        "whatsapp" -> Brush.linearGradient(
            colors = listOf(Color(0xFF25D366), Color(0xFF128C7E))
        )
        "telegram" -> Brush.linearGradient(
            colors = listOf(Color(0xFF37AEE2), Color(0xFF1E96C8))
        )
        "spotify" -> Brush.linearGradient(
            colors = listOf(Color(0xFF1ED760), Color(0xFF15803D))
        )
        "discord" -> Brush.linearGradient(
            colors = listOf(Color(0xFF5865F2), Color(0xFF4752C4))
        )
        "github" -> Brush.linearGradient(
            colors = listOf(Color(0xFF171515), Color(0xFF2B3137))
        )
        "facebook" -> Brush.linearGradient(
            colors = listOf(Color(0xFF1877F2), Color(0xFF0E5ACE))
        )
        "paypal" -> Brush.linearGradient(
            colors = listOf(Color(0xFF003087), Color(0xFF0070BA))
        )
        "wise" -> Brush.linearGradient(
            colors = listOf(Color(0xFF9FE870), Color(0xFF7AD94A))
        )
        "linkedin" -> Brush.linearGradient(
            colors = listOf(Color(0xFF0A66C2), Color(0xFF004182))
        )
        "baridimob" -> Brush.linearGradient(
            colors = listOf(Color(0xFF0B2559), Color(0xFF1D4ED8))
        )
        "algerie_poste" -> Brush.linearGradient(
            colors = listOf(Color(0xFF0D224E), Color(0xFF1E40AF))
        )
        "redotpay" -> Brush.linearGradient(
            colors = listOf(Color(0xFF1E0B10), Color(0xFFB91C1C))
        )
        else -> Brush.linearGradient(colors = listOf(primary, secondary))
    }
}

internal fun DrawScope.drawAuthenticBrandIcon(
    id: String,
    primary: Color,
    secondary: Color,
    accent: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val s = minOf(w, h)

    when (id) {
        "instagram" -> {
            val box = s * 0.56f
            val sw = (s * 0.075f).coerceAtLeast(1.5f)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - box / 2f, cy - box / 2f),
                size = Size(box, box),
                cornerRadius = CornerRadius(box * 0.28f, box * 0.28f),
                style = Stroke(width = sw)
            )
            drawCircle(
                color = Color.White,
                radius = s * 0.14f,
                center = Offset(cx, cy),
                style = Stroke(width = sw)
            )
            drawCircle(
                color = Color.White,
                radius = (s * 0.042f).coerceAtLeast(1.3f),
                center = Offset(cx + box * 0.26f, cy - box * 0.26f)
            )
        }
        "facebook" -> {
            val sw = (s * 0.13f).coerceAtLeast(2.2f)
            val p = Path().apply {
                moveTo(cx + s * 0.12f, cy - s * 0.25f)
                lineTo(cx + s * 0.02f, cy - s * 0.25f)
                quadraticTo(cx - s * 0.06f, cy - s * 0.25f, cx - s * 0.06f, cy - s * 0.13f)
                lineTo(cx - s * 0.06f, cy + s * 0.30f)
            }
            drawPath(p, color = Color.White, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(
                color = Color.White,
                start = Offset(cx - s * 0.16f, cy - s * 0.01f),
                end = Offset(cx + s * 0.12f, cy - s * 0.01f),
                strokeWidth = sw * 0.9f,
                cap = StrokeCap.Round
            )
        }
        "whatsapp" -> {
            val sw = (s * 0.07f).coerceAtLeast(1.5f)
            drawCircle(
                color = Color.White,
                radius = s * 0.27f,
                center = Offset(cx, cy - s * 0.02f),
                style = Stroke(width = sw)
            )
            val tail = Path().apply {
                moveTo(cx - s * 0.17f, cy + s * 0.16f)
                lineTo(cx - s * 0.27f, cy + s * 0.28f)
                lineTo(cx - s * 0.06f, cy + s * 0.23f)
                close()
            }
            drawPath(tail, color = Color.White)
            val phone = Path().apply {
                moveTo(cx - s * 0.11f, cy - s * 0.11f)
                quadraticTo(cx - s * 0.09f, cy + s * 0.08f, cx + s * 0.10f, cy + s * 0.10f)
            }
            drawPath(phone, color = Color.White, style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round))
        }
        "telegram" -> {
            val plane = Path().apply {
                moveTo(cx - s * 0.28f, cy + s * 0.01f)
                lineTo(cx + s * 0.26f, cy - s * 0.21f)
                lineTo(cx + s * 0.15f, cy + s * 0.24f)
                lineTo(cx - s * 0.02f, cy + s * 0.10f)
                lineTo(cx - s * 0.11f, cy + s * 0.19f)
                lineTo(cx - s * 0.10f, cy + s * 0.05f)
                close()
            }
            drawPath(plane, color = Color.White)
            drawLine(
                color = Color(0xFF1E96C8),
                start = Offset(cx - s * 0.06f, cy + s * 0.06f),
                end = Offset(cx + s * 0.20f, cy - s * 0.15f),
                strokeWidth = (s * 0.045f).coerceAtLeast(1.1f),
                cap = StrokeCap.Round
            )
        }
        "tiktok" -> {
            val sw = (s * 0.095f).coerceAtLeast(1.8f)
            val drawNote: (Color, Offset) -> Unit = { col, off ->
                drawCircle(
                    color = col,
                    radius = s * 0.11f,
                    center = Offset(cx - s * 0.08f + off.x, cy + s * 0.14f + off.y),
                    style = Stroke(width = sw)
                )
                drawLine(
                    color = col,
                    start = Offset(cx + s * 0.03f + off.x, cy + s * 0.14f + off.y),
                    end = Offset(cx + s * 0.03f + off.x, cy - s * 0.24f + off.y),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                val arc = Path().apply {
                    moveTo(cx + s * 0.03f + off.x, cy - s * 0.24f + off.y)
                    quadraticTo(
                        cx + s * 0.07f + off.x, cy - s * 0.09f + off.y,
                        cx + s * 0.20f + off.x, cy - s * 0.09f + off.y
                    )
                }
                drawPath(arc, color = col, style = Stroke(width = sw, cap = StrokeCap.Round))
            }
            drawNote(Color(0xFF25F4EE), Offset(-s * 0.03f, -s * 0.025f))
            drawNote(Color(0xFFFE2C55), Offset(s * 0.03f, s * 0.025f))
            drawNote(Color.White, Offset.Zero)
        }
        "snapchat" -> {
            val ghost = Path().apply {
                moveTo(cx, cy - s * 0.27f)
                cubicTo(cx + s * 0.18f, cy - s * 0.27f, cx + s * 0.18f, cy - s * 0.05f, cx + s * 0.16f, cy + s * 0.04f)
                lineTo(cx + s * 0.27f, cy + s * 0.14f)
                lineTo(cx + s * 0.16f, cy + s * 0.18f)
                lineTo(cx + s * 0.22f, cy + s * 0.26f)
                lineTo(cx + s * 0.08f, cy + s * 0.24f)
                lineTo(cx, cy + s * 0.29f)
                lineTo(cx - s * 0.08f, cy + s * 0.24f)
                lineTo(cx - s * 0.22f, cy + s * 0.26f)
                lineTo(cx - s * 0.16f, cy + s * 0.18f)
                lineTo(cx - s * 0.27f, cy + s * 0.14f)
                lineTo(cx - s * 0.16f, cy + s * 0.04f)
                cubicTo(cx - s * 0.18f, cy - s * 0.05f, cx - s * 0.18f, cy - s * 0.27f, cx, cy - s * 0.27f)
                close()
            }
            drawPath(ghost, color = Color.White)
            drawPath(ghost, color = Color(0xFF0F172A), style = Stroke(width = (s * 0.045f).coerceAtLeast(1.1f), join = StrokeJoin.Round))
        }
        "google" -> {
            val r = s * 0.26f
            val sw = (s * 0.115f).coerceAtLeast(2.1f)
            val rectTopLeft = Offset(cx - r, cy - r)
            val rectSize = Size(r * 2f, r * 2f)
            drawArc(Color(0xFFEA4335), 210f, 110f, false, rectTopLeft, rectSize, style = Stroke(sw, cap = StrokeCap.Butt))
            drawArc(Color(0xFFFBBC05), 140f, 75f, false, rectTopLeft, rectSize, style = Stroke(sw, cap = StrokeCap.Butt))
            drawArc(Color(0xFF34A853), 45f, 100f, false, rectTopLeft, rectSize, style = Stroke(sw, cap = StrokeCap.Butt))
            drawArc(Color(0xFF4285F4), -10f, 62f, false, rectTopLeft, rectSize, style = Stroke(sw, cap = StrokeCap.Butt))
            drawLine(
                color = Color(0xFF4285F4),
                start = Offset(cx, cy),
                end = Offset(cx + r * 1.02f, cy),
                strokeWidth = sw,
                cap = StrokeCap.Butt
            )
        }
        "youtube" -> {
            val boxW = s * 0.62f
            val boxH = s * 0.44f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - boxW / 2f, cy - boxH / 2f),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(s * 0.11f, s * 0.11f)
            )
            val tri = Path().apply {
                moveTo(cx - s * 0.08f, cy - s * 0.12f)
                lineTo(cx + s * 0.14f, cy)
                lineTo(cx - s * 0.08f, cy + s * 0.12f)
                close()
            }
            drawPath(tri, color = Color(0xFFFF0000))
        }
        "x_twitter" -> {
            val sw = (s * 0.085f).coerceAtLeast(1.7f)
            drawLine(
                color = Color.White,
                start = Offset(cx - s * 0.22f, cy - s * 0.22f),
                end = Offset(cx + s * 0.22f, cy + s * 0.22f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx + s * 0.22f, cy - s * 0.22f),
                end = Offset(cx - s * 0.22f, cy + s * 0.22f),
                strokeWidth = sw * 0.72f,
                cap = StrokeCap.Round
            )
        }
        "netflix" -> {
            val barW = s * 0.11f
            val barH = s * 0.54f
            drawRect(Color(0xFFB91C1C), Offset(cx - s * 0.20f, cy - barH / 2f), Size(barW, barH))
            drawRect(Color(0xFFB91C1C), Offset(cx + s * 0.09f, cy - barH / 2f), Size(barW, barH))
            val diag = Path().apply {
                moveTo(cx - s * 0.20f, cy - barH / 2f)
                lineTo(cx - s * 0.09f, cy - barH / 2f)
                lineTo(cx + s * 0.20f, cy + barH / 2f)
                lineTo(cx + s * 0.09f, cy + barH / 2f)
                close()
            }
            drawPath(diag, color = Color(0xFFE50914))
        }
        "spotify" -> {
            val sw = (s * 0.075f).coerceAtLeast(1.5f)
            listOf(-0.08f to 0.36f, 0.04f to 0.29f, 0.15f to 0.22f).forEach { (yOff, span) ->
                val p = Path().apply {
                    moveTo(cx - s * span, cy + s * yOff)
                    quadraticTo(cx, cy + s * (yOff - 0.11f), cx + s * span, cy + s * (yOff + 0.02f))
                }
                drawPath(p, color = Color(0xFF0A1F12), style = Stroke(width = sw, cap = StrokeCap.Round))
            }
        }
        "discord" -> {
            val headW = s * 0.56f
            val headH = s * 0.40f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - headW / 2f, cy - headH / 2f),
                size = Size(headW, headH),
                cornerRadius = CornerRadius(s * 0.14f, s * 0.14f)
            )
            drawCircle(Color(0xFF5865F2), radius = (s * 0.055f).coerceAtLeast(1.4f), center = Offset(cx - s * 0.10f, cy))
            drawCircle(Color(0xFF5865F2), radius = (s * 0.055f).coerceAtLeast(1.4f), center = Offset(cx + s * 0.10f, cy))
        }
        "github" -> {
            drawCircle(color = Color.White, radius = s * 0.24f, center = Offset(cx, cy + s * 0.02f))
            val earL = Path().apply {
                moveTo(cx - s * 0.18f, cy - s * 0.10f)
                lineTo(cx - s * 0.20f, cy - s * 0.27f)
                lineTo(cx - s * 0.05f, cy - s * 0.18f)
                close()
            }
            val earR = Path().apply {
                moveTo(cx + s * 0.18f, cy - s * 0.10f)
                lineTo(cx + s * 0.20f, cy - s * 0.27f)
                lineTo(cx + s * 0.05f, cy - s * 0.18f)
                close()
            }
            drawPath(earL, color = Color.White)
            drawPath(earR, color = Color.White)
            drawRoundRect(
                color = Color(0xFF2B3137),
                topLeft = Offset(cx - s * 0.14f, cy - s * 0.03f),
                size = Size(s * 0.28f, s * 0.14f),
                cornerRadius = CornerRadius(s * 0.07f, s * 0.07f)
            )
        }
        "paypal" -> {
            val sw = (s * 0.09f).coerceAtLeast(1.7f)
            val backP = Path().apply {
                moveTo(cx - s * 0.12f, cy + s * 0.22f)
                lineTo(cx - s * 0.06f, cy - s * 0.22f)
                lineTo(cx + s * 0.12f, cy - s * 0.22f)
                cubicTo(cx + s * 0.24f, cy - s * 0.22f, cx + s * 0.22f, cy + s * 0.01f, cx + s * 0.07f, cy + s * 0.01f)
                lineTo(cx - s * 0.08f, cy + s * 0.01f)
            }
            drawPath(backP, color = Color(0xFF38BDF8), style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val frontP = Path().apply {
                moveTo(cx - s * 0.04f, cy + s * 0.26f)
                lineTo(cx + s * 0.02f, cy - s * 0.12f)
                lineTo(cx + s * 0.18f, cy - s * 0.12f)
                cubicTo(cx + s * 0.28f, cy - s * 0.12f, cx + s * 0.25f, cy + s * 0.08f, cx + s * 0.11f, cy + s * 0.08f)
                lineTo(cx - s * 0.01f, cy + s * 0.08f)
            }
            drawPath(frontP, color = Color.White, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        "binance" -> {
            val gold = Color(0xFFF3BA2F)
            val dOuter = s * 0.24f
            val dInner = s * 0.10f
            val top = Path().apply {
                moveTo(cx, cy - dOuter)
                lineTo(cx + dOuter, cy)
                lineTo(cx, cy + dOuter)
                lineTo(cx - dOuter, cy)
                close()
            }
            drawPath(top, color = gold, style = Stroke(width = (s * 0.075f).coerceAtLeast(1.5f), join = StrokeJoin.Round))
            val mid = Path().apply {
                moveTo(cx, cy - dInner)
                lineTo(cx + dInner, cy)
                lineTo(cx, cy + dInner)
                lineTo(cx - dInner, cy)
                close()
            }
            drawPath(mid, color = gold)
        }
        "bybit" -> {
            val barW = s * 0.10f
            val barH = s * 0.44f
            drawRect(Color.White, Offset(cx - s * 0.22f, cy - barH / 2f), Size(barW, barH))
            drawRect(Color(0xFFF7A600), Offset(cx - s * 0.04f, cy - barH / 2f), Size(barW, barH))
            drawRect(Color.White, Offset(cx + s * 0.12f, cy - barH / 2f), Size(barW, barH))
        }
        "redotpay" -> {
            val cardW = s * 0.56f
            val cardH = s * 0.38f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(s * 0.09f, s * 0.09f),
                style = Stroke(width = (s * 0.06f).coerceAtLeast(1.4f))
            )
            drawCircle(color = Color(0xFFEF4444), radius = s * 0.11f, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = s * 0.045f, center = Offset(cx, cy))
        }
        "baridimob" -> {
            val cardW = s * 0.58f
            val cardH = s * 0.40f
            drawRoundRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
                size = Size(cardW, cardH),
                cornerRadius = CornerRadius(s * 0.09f, s * 0.09f)
            )
            drawRect(
                color = Color(0xFF0B2559),
                topLeft = Offset(cx - cardW / 2f, cy - s * 0.08f),
                size = Size(cardW, s * 0.10f)
            )
            drawCircle(
                color = Color(0xFF34D399),
                radius = (s * 0.06f).coerceAtLeast(1.4f),
                center = Offset(cx + cardW * 0.26f, cy + cardH * 0.22f)
            )
        }
        "algerie_poste" -> {
            val gold = Color(0xFFFACC15)
            val envW = s * 0.58f
            val envH = s * 0.38f
            drawRoundRect(
                color = gold,
                topLeft = Offset(cx - envW / 2f, cy - envH / 2f),
                size = Size(envW, envH),
                cornerRadius = CornerRadius(s * 0.07f, s * 0.07f),
                style = Stroke(width = (s * 0.065f).coerceAtLeast(1.5f))
            )
            val vLine = Path().apply {
                moveTo(cx - envW / 2f, cy - envH / 2f + s * 0.03f)
                lineTo(cx, cy + s * 0.04f)
                lineTo(cx + envW / 2f, cy - envH / 2f + s * 0.03f)
            }
            drawPath(vLine, color = gold, style = Stroke(width = (s * 0.06f).coerceAtLeast(1.4f), join = StrokeJoin.Round))
        }
        "wise" -> {
            val flag = Path().apply {
                moveTo(cx - s * 0.18f, cy - s * 0.24f)
                lineTo(cx + s * 0.24f, cy - s * 0.24f)
                lineTo(cx + s * 0.12f, cy - s * 0.04f)
                lineTo(cx + s * 0.22f, cy + s * 0.10f)
                lineTo(cx - s * 0.08f, cy + s * 0.10f)
                lineTo(cx - s * 0.18f, cy + s * 0.26f)
                close()
            }
            drawPath(flag, color = Color(0xFF163300))
        }
        "linkedin" -> {
            val sw = (s * 0.095f).coerceAtLeast(1.8f)
            drawCircle(Color.White, radius = (s * 0.05f).coerceAtLeast(1.3f), center = Offset(cx - s * 0.16f, cy - s * 0.18f))
            drawLine(Color.White, Offset(cx - s * 0.16f, cy - s * 0.05f), Offset(cx - s * 0.16f, cy + s * 0.22f), strokeWidth = sw, cap = StrokeCap.Round)
            val nPath = Path().apply {
                moveTo(cx - s * 0.02f, cy + s * 0.22f)
                lineTo(cx - s * 0.02f, cy - s * 0.05f)
                quadraticTo(cx + s * 0.18f, cy - s * 0.14f, cx + s * 0.18f, cy + s * 0.05f)
                lineTo(cx + s * 0.18f, cy + s * 0.22f)
            }
            drawPath(nPath, color = Color.White, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        else -> {
            // Custom App key/shield icon
            val sw = (s * 0.075f).coerceAtLeast(1.5f)
            drawCircle(
                color = Color.White,
                radius = s * 0.13f,
                center = Offset(cx - s * 0.08f, cy - s * 0.08f),
                style = Stroke(width = sw)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx + s * 0.01f, cy + s * 0.01f),
                end = Offset(cx + s * 0.23f, cy + s * 0.23f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx + s * 0.14f, cy + s * 0.14f),
                end = Offset(cx + s * 0.21f, cy + s * 0.07f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}
