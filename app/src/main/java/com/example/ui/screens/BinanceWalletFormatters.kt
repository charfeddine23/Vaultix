package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import java.util.Locale
import kotlin.math.abs

internal data class CryptoDialogTarget(
    val holdingId: String?,
    val symbol: String,
    val initialQuantity: Double,
    val initialNote: String
)

internal fun adaptiveCoinAccent(raw: Color, isDark: Boolean): Color {
    if (isDark) return raw
    val lum = raw.luminance()
    return when {
        lum > 0.55f -> lerp(raw, Color(0xFF0F172A), 0.48f)
        lum > 0.28f -> lerp(raw, Color(0xFF0F172A), 0.34f)
        else -> raw
    }
}

internal fun formatUsdCurrency(value: Double): String {
    val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
    return String.format(Locale.US, "$%,.2f", safe)
}

internal fun formatCryptoUnitPrice(price: Double): String {
    val absPrice = abs(price)
    return when {
        absPrice >= 100.0 -> String.format(Locale.US, "$%,.2f", price)
        absPrice >= 1.0 -> String.format(Locale.US, "$%.4f", price)
        absPrice >= 0.01 -> String.format(Locale.US, "$%.4f", price)
        else -> String.format(Locale.US, "$%.7f", price)
    }
}

internal fun formatCryptoQuantity(qty: Double): String {
    return if (qty % 1.0 == 0.0) {
        String.format(Locale.US, "%,.0f", qty)
    } else if (abs(qty) >= 1.0) {
        String.format(Locale.US, "%,.4f", qty).trimEnd('0').trimEnd('.')
    } else {
        String.format(Locale.US, "%.6f", qty).trimEnd('0').trimEnd('.')
    }
}

internal fun formatCryptoQuantityInput(qty: Double): String {
    return if (qty % 1.0 == 0.0) {
        String.format(Locale.US, "%.0f", qty)
    } else {
        String.format(Locale.US, "%.8f", qty).trimEnd('0').trimEnd('.')
    }
}
