package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.crypto.BinanceCryptoCatalog
import com.example.crypto.CryptoMarketPriceEntry
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver
import java.util.Locale

@Composable
internal fun AddOrEditCryptoDialog(
    isEditing: Boolean,
    initialSymbol: String,
    initialQuantity: Double,
    initialNote: String,
    existingSymbolCounts: Map<String, Int>,
    prices: Map<String, CryptoMarketPriceEntry>,
    secureScreenshots: Boolean,
    onDismiss: () -> Unit,
    onSave: (symbol: String, quantity: Double, note: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onConvertToUsdt: (() -> Unit)? = null
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val binanceGold = Color(0xFFF0B90B)

    var selectedSymbol by remember { mutableStateOf(initialSymbol.uppercase(Locale.US)) }
    var isAddMoreMode by remember(isEditing) { mutableStateOf(false) }
    var quantityText by remember(initialSymbol, initialQuantity) {
        mutableStateOf(
            if (initialQuantity > 0.0) formatCryptoQuantityInput(initialQuantity) else ""
        )
    }
    var addMoreText by remember(initialSymbol, initialQuantity) { mutableStateOf("") }
    var noteText by remember(initialNote) { mutableStateOf(initialNote) }

    val selectedAsset = remember(selectedSymbol) {
        BinanceCryptoCatalog.findBySymbol(selectedSymbol) ?: BinanceCryptoCatalog.majorAssets.first()
    }
    val existingCountForSelected = existingSymbolCounts[selectedAsset.symbol.uppercase(Locale.US)] ?: 0
    val unitPrice = remember(selectedSymbol, prices) {
        if (selectedAsset.isStablecoin) prices[selectedAsset.symbol]?.priceUsd ?: 1.0
        else prices[selectedAsset.symbol]?.priceUsd ?: 0.0
    }

    val parsedQuantity = quantityText.replace(',', '.').trim().toDoubleOrNull()
    val parsedAddMore = addMoreText.replace(',', '.').trim().toDoubleOrNull()
    val validAddMoreValue = parsedAddMore?.takeIf { it > 0.0 && !it.isNaN() && !it.isInfinite() }
    val isValidAddMore = validAddMoreValue != null
    val effectiveQuantity = if (isEditing && isAddMoreMode) {
        validAddMoreValue?.let { initialQuantity + it }
    } else {
        parsedQuantity
    }
    val validEffectiveQty = effectiveQuantity?.takeIf { it > 0.0 && !it.isNaN() && !it.isInfinite() }
    val isValidQty = validEffectiveQty != null

    val quickAddPresets = remember(unitPrice) {
        when {
            unitPrice >= 1_000.0 -> listOf(0.01, 0.05, 0.1, 1.0)
            unitPrice >= 20.0 -> listOf(0.5, 1.0, 5.0, 10.0)
            else -> listOf(10.0, 50.0, 100.0, 500.0)
        }
    }

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (secureScreenshots) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            val goldAccent = if (colors.isDark) binanceGold else colors.adaptiveAmber
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 500.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = colors.dialogBackground
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEditing) {
                                            if (isArabic) "تعديل رصيد العملة" else "Edit Crypto Holding"
                                        } else {
                                            if (isArabic) "إضافة عملة رقمية" else "Add Cryptocurrency"
                                        },
                                        color = colors.textPrimary,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isArabic) {
                                            "أدخل الكمية ويمكنك إضافة نفس العملة أكثر من مرة في محافظ مختلفة"
                                        } else {
                                            "Enter coin quantity — you can add the same coin multiple times"
                                        },
                                        color = colors.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                if (onDelete != null) {
                                    IconButton(
                                        onClick = onDelete,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("dialog_delete_crypto_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = if (isArabic) "حذف" else "Delete",
                                            tint = colors.adaptiveRose
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.cancel,
                                        tint = colors.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = if (isArabic) "اختر العملة الرقمية" else "Select Cryptocurrency",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(BinanceCryptoCatalog.majorAssets, key = { it.symbol }) { asset ->
                                    val isSel = asset.symbol == selectedAsset.symbol
                                    val accent = adaptiveCoinAccent(Color(asset.accentHex), colors.isDark)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSel) accent.copy(alpha = 0.24f).solidOver(colors.glassSurface) else colors.glassCard)
                                            .border(
                                                width = if (isSel) 1.5.dp else 1.dp,
                                                color = if (isSel) accent else colors.glassBorderSubtle,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable { selectedSymbol = asset.symbol }
                                            .testTag("dialog_select_coin_${asset.symbol.lowercase()}")
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isArabic) asset.nameAr else asset.symbol,
                                                color = if (isSel) colors.textPrimary else colors.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            if (!isEditing && existingCountForSelected > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isArabic) {
                                        "يوجد حالياً $existingCountForSelected رصيد مسجل لـ ${selectedAsset.nameAr} — سيتم حفظ هذا الرصيد كإضافة مستقلة"
                                    } else {
                                        "You already have $existingCountForSelected ${selectedAsset.symbol} entry — this will be added separately"
                                    },
                                    color = goldAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Current Market Rate Pill
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassCard)
                                    .border(1.dp, goldAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "السعر الحالي لـ ${selectedAsset.nameAr}" else "Current ${selectedAsset.symbol} Market Price",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (unitPrice > 0.0) isolateLtr(formatCryptoUnitPrice(unitPrice)) else (if (isArabic) "سيتم جلبه" else "Syncing..."),
                                    color = goldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }

                            if (isEditing) {
                                Spacer(modifier = Modifier.height(12.dp))
                                // Mode Switcher: Edit Total vs Add More
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.glassCard)
                                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val editSelected = !isAddMoreMode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (editSelected) goldAccent.copy(alpha = 0.22f).solidOver(colors.glassCard) else Color.Transparent)
                                            .border(
                                                width = if (editSelected) 1.dp else 0.dp,
                                                color = if (editSelected) goldAccent.copy(alpha = 0.7f) else Color.Transparent,
                                                shape = RoundedCornerShape(11.dp)
                                            )
                                            .clickable { isAddMoreMode = false }
                                            .testTag("crypto_mode_edit_total")
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = null,
                                                tint = if (editSelected) goldAccent else colors.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (isArabic) "تعديل الإجمالي" else "Edit Total",
                                                color = if (editSelected) colors.textPrimary else colors.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (editSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    val addMoreSelected = isAddMoreMode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(if (addMoreSelected) colors.adaptiveEmerald.copy(alpha = 0.20f).solidOver(colors.glassCard) else Color.Transparent)
                                            .border(
                                                width = if (addMoreSelected) 1.dp else 0.dp,
                                                color = if (addMoreSelected) colors.adaptiveEmerald.copy(alpha = 0.7f) else Color.Transparent,
                                                shape = RoundedCornerShape(11.dp)
                                            )
                                            .clickable { isAddMoreMode = true }
                                            .testTag("crypto_mode_add_more")
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = if (addMoreSelected) colors.adaptiveEmerald else colors.textSecondary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (isArabic) "إضافة المزيد" else "Add More",
                                                color = if (addMoreSelected) colors.textPrimary else colors.textSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = if (addMoreSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (isEditing && isAddMoreMode) {
                                // Add More Panel: Current Holding + Amount to Add + Quick Chips + Live New Total
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.glassCard)
                                        .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isArabic) "الرصيد الحالي" else "Current Holding",
                                            color = colors.textSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = isolateLtr("${formatCryptoQuantity(initialQuantity)} ${selectedAsset.symbol}"),
                                            color = colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = if (isArabic) "الكمية المراد إضافتها (+ ${selectedAsset.nameAr})" else "Amount to Add (+ ${selectedAsset.symbol})",
                                        color = colors.adaptiveEmerald,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (addMoreText.isEmpty()) {
                                            Text(
                                                text = if (isArabic) "+ أدخل الكمية الإضافية" else "+ Enter amount to add",
                                                color = colors.textMuted.copy(alpha = 0.55f),
                                                fontSize = 15.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                        BasicTextField(
                                            value = addMoreText,
                                            onValueChange = { raw ->
                                                val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                                if (filtered.length <= 18) {
                                                    addMoreText = filtered
                                                }
                                            },
                                            textStyle = TextStyle(
                                                color = colors.adaptiveEmerald,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = FontFamily.Monospace,
                                                textDirection = TextDirection.Ltr
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("crypto_add_more_input"),
                                            cursorBrush = SolidColor(colors.adaptiveEmerald)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Quick Increment Chips
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        quickAddPresets.forEach { preset ->
                                            val presetLabel = "+${formatCryptoQuantityInput(preset)}"
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassCard))
                                                    .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.38f), RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        val currentAdd = addMoreText.replace(',', '.').trim().toDoubleOrNull() ?: 0.0
                                                        addMoreText = formatCryptoQuantityInput(currentAdd + preset)
                                                    }
                                                    .testTag("crypto_add_more_preset_${formatCryptoQuantityInput(preset)}")
                                                    .padding(vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = isolateLtr(presetLabel),
                                                    color = colors.adaptiveEmerald,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    if (isValidAddMore && effectiveQuantity != null) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.adaptiveEmerald.copy(alpha = 0.12f).solidOver(colors.glassCard))
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                val safeAdd = validAddMoreValue ?: 0.0
                                                val safeTotal = validEffectiveQty ?: initialQuantity
                                                Text(
                                                    text = if (isArabic) {
                                                        "الإجمالي الجديد: ${isolateLtr("${formatCryptoQuantity(initialQuantity)} + ${formatCryptoQuantity(safeAdd)} = ${formatCryptoQuantity(safeTotal)} ${selectedAsset.symbol}")}"
                                                    } else {
                                                        "New Total: ${formatCryptoQuantity(initialQuantity)} + ${formatCryptoQuantity(safeAdd)} = ${formatCryptoQuantity(safeTotal)} ${selectedAsset.symbol}"
                                                    },
                                                    color = colors.textPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                if (unitPrice > 0.0) {
                                                    Text(
                                                        text = if (isArabic) {
                                                            "القيمة المضافة: +${isolateLtr(formatUsdCurrency(safeAdd * unitPrice))} • القيمة الكلية: ${isolateLtr(formatUsdCurrency(safeTotal * unitPrice))}"
                                                        } else {
                                                            "Added: +${formatUsdCurrency(safeAdd * unitPrice)} • New Value: ${formatUsdCurrency(safeTotal * unitPrice)}"
                                                        },
                                                        color = colors.adaptiveEmerald,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Quantity Input Box
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.glassCard)
                                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = if (isArabic) "الكمية التي تملكها (${selectedAsset.nameAr})" else "Quantity Held (${selectedAsset.symbol})",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (quantityText.isEmpty()) {
                                            Text(
                                                text = if (isArabic) {
                                                    if (selectedAsset.symbol == "XRP") "مثال: 500.0" else "0.00"
                                                } else {
                                                    if (selectedAsset.symbol == "XRP") "e.g. 500.0" else "0.00"
                                                },
                                                color = colors.textMuted.copy(alpha = 0.55f),
                                                fontSize = 16.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                        BasicTextField(
                                            value = quantityText,
                                            onValueChange = { raw ->
                                                val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                                if (filtered.length <= 18) {
                                                    quantityText = filtered
                                                }
                                            },
                                            textStyle = TextStyle(
                                                color = colors.textPrimary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = FontFamily.Monospace,
                                                textDirection = TextDirection.Ltr
                                            ),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("crypto_quantity_input"),
                                            cursorBrush = SolidColor(goldAccent)
                                        )
                                    }
                                    if (validEffectiveQty != null && unitPrice > 0.0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isArabic) {
                                                "القيمة المقدرة: ${isolateLtr(formatUsdCurrency(validEffectiveQty * unitPrice))}"
                                            } else {
                                                "Estimated Value: ${formatUsdCurrency(validEffectiveQty * unitPrice)}"
                                            },
                                            color = colors.adaptiveEmerald,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Optional label / wallet tag input (helpful when adding same coin multiple times)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.glassCard)
                                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "التسمية / المحفظة (اختياري)" else "Label / Wallet (Optional)",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (noteText.isEmpty()) {
                                        Text(
                                            text = if (isArabic) "مثال: بينانس Spot، تخزين بارد، ادخار..." else "e.g. Binance Spot, Cold Wallet, Savings...",
                                            color = colors.textMuted.copy(alpha = 0.55f),
                                            fontSize = 13.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = noteText,
                                        onValueChange = { raw ->
                                            if (raw.length <= 36) {
                                                noteText = raw
                                            }
                                        },
                                        textStyle = TextStyle(
                                            color = colors.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("crypto_note_input"),
                                        cursorBrush = SolidColor(goldAccent)
                                    )
                                }
                            }

                            if (isEditing && onConvertToUsdt != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassSurface))
                                        .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                                        .clickable(onClick = onConvertToUsdt)
                                        .testTag("dialog_convert_to_usdt_btn")
                                        .padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CurrencyExchange,
                                                contentDescription = null,
                                                tint = colors.adaptiveEmerald,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (isArabic) "تحويل (كلي أو جزئي) إلى USDT / USDC" else "Convert to USDT / USDC",
                                                color = colors.adaptiveEmerald,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "USDT / USDC",
                                            color = colors.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            val saveBtnBg = if (isEditing && isAddMoreMode) colors.adaptiveEmerald else binanceGold
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = strings.cancel,
                                    containerColor = colors.textMuted.copy(alpha = 0.25f).solidOver(colors.glassSurface),
                                    contentColor = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    onClick = onDismiss
                                )
                                GlassButton(
                                    text = if (isEditing && isAddMoreMode && isValidAddMore) {
                                        if (isArabic) "إضافة وحفظ" else "Add & Save"
                                    } else {
                                        strings.save
                                    },
                                    enabled = isValidQty,
                                    containerColor = saveBtnBg,
                                    contentColor = saveBtnBg.contrastInk(),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("save_crypto_holding_btn"),
                                    onClick = {
                                        validEffectiveQty?.let { qty ->
                                            onSave(selectedAsset.symbol, qty, noteText.trim())
                                        }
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
