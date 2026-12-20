package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver

/**
 * Clean glass modal for setting or clearing a personal Savings Target Goal.
 */
@Composable
fun SavingsGoalDialog(
    currentGoal: Double,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val strings = AppStrings.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    var goalInput by remember {
        mutableStateOf(if (currentGoal > 0.0) currentGoal.toLong().toString() else "")
    }

    val isScreenshotProtected = LocalScreenshotProtection.current
    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 440.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(dimens.cornerRadiusXl),
                        backgroundColor = colors.dialogBackground,
                        cornerRadius = dimens.cornerRadiusXl
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(dimens.cardPaddingLarge)
                        ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.adaptiveAmber.copy(alpha = 0.18f).solidOver(colors.glassSurface)),
                                contentAlignment = Alignment.Center
                            ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = null,
                            tint = colors.adaptiveAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isArabic) "هدف الادخار المستقبلي" else "Savings Target Goal",
                            color = colors.textPrimary,
                            fontSize = typo.titleSm,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) "تابع نسبة وصولك للهدف بوضوح" else "Track your progress visually",
                            color = colors.textMuted,
                            fontSize = typo.caption
                        )
                    }
                }

                Spacer(modifier = Modifier.height(dimens.spacingMd))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(50000.0, 100000.0, 250000.0, 500000.0, 1000000.0).forEach { preset ->
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(RoundedCornerShape(dimens.cornerRadiusSm))
                                .background(colors.glassSurface)
                                .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(dimens.cornerRadiusSm))
                                .clickable { goalInput = preset.toLong().toString() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = isolateLtr(formatDzdAmount(preset)),
                                color = colors.adaptiveAmber,
                                fontSize = typo.bodyXs,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(dimens.spacingMd))

                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(if (isArabic) "مبلغ الهدف (${strings.currencyCode})" else "Goal Amount (${strings.currencyCode})") },
                    singleLine = true,
                    textStyle = TextStyle(fontFeatureSettings = "tnum", textDirection = TextDirection.Ltr),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(dimens.cornerRadiusMd),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        focusedBorderColor = colors.adaptiveAmber,
                        unfocusedBorderColor = colors.glassBorderSubtle
                    )
                )

                Spacer(modifier = Modifier.height(dimens.spacingLg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(dimens.spacingSm)
                ) {
                    if (currentGoal > 0.0) {
                        GlassButton(
                            text = if (isArabic) "إلغاء الهدف" else "Remove",
                            containerColor = colors.glassSurface,
                            contentColor = colors.adaptiveRose,
                            modifier = Modifier.weight(1f),
                            onClick = { onConfirm(0.0) }
                        )
                    } else {
                        GlassButton(
                            text = strings.cancel,
                            containerColor = colors.glassSurface,
                            contentColor = colors.textMuted,
                            modifier = Modifier.weight(1f),
                            onClick = onDismiss
                        )
                    }
                    GlassButton(
                        text = if (isArabic) "حفظ الهدف" else "Save Goal",
                        containerColor = colors.adaptiveAmber,
                        contentColor = colors.adaptiveAmber.contrastInk(),
                        modifier = Modifier.weight(1.2f),
                        onClick = {
                            val amt = goalInput.toDoubleOrNull() ?: 0.0
                            onConfirm(amt)
                        }
                    )
                }
            }
        }
        }
        }
        }
    }
}
