package com.example.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver

@Composable
fun EditVisaCardDialog(
    currentProvider: String,
    currentHolderName: String,
    currentCardNumber: String,
    currentExpiry: String,
    currentCvc: String,
    currentBalance: Double = 0.0,
    secureScreenshots: Boolean = true,
    isThirdCard: Boolean = false,
    onDeleteThirdCard: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (
        provider: String,
        holderName: String,
        cardNumber: String,
        expiryDate: String,
        cvc: String,
        balance: Double
    ) -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings

    var selectedProvider by remember {
        mutableStateOf(
            when (currentProvider.uppercase()) {
                "REDOTPAY" -> "REDOTPAY"
                "BYBIT" -> "BYBIT"
                "BINANCE" -> "BINANCE"
                else -> "DEFAULT"
            }
        )
    }
    var holderName by remember { mutableStateOf(currentHolderName) }
    var cardNumberDigits by remember {
        mutableStateOf(currentCardNumber.filter { it.isDigit() }.take(16))
    }
    var expiryDigits by remember {
        mutableStateOf(currentExpiry.filter { it.isDigit() }.take(4))
    }
    var cvcDigits by remember {
        mutableStateOf(currentCvc.filter { it.isDigit() }.take(4))
    }
    var balanceInput by remember {
        mutableStateOf(
            if (currentBalance > 0.0) {
                java.math.BigDecimal.valueOf(currentBalance).stripTrailingZeros().toPlainString()
            } else {
                ""
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            holderName = ""
            cardNumberDigits = ""
            expiryDigits = ""
            cvcDigits = ""
            balanceInput = ""
        }
    }

    val isNameValid = holderName.trim().isNotEmpty()
    val isCardNumberValid = cardNumberDigits.isEmpty() || cardNumberDigits.length == 16
    val expiryMonth = expiryDigits.take(2).toIntOrNull() ?: 0
    val isExpiryValid = expiryDigits.isEmpty() || (expiryDigits.length == 4 && expiryMonth in 1..12)
    val isCvcValid = cvcDigits.isEmpty() || cvcDigits.length in 3..4
    val parsedBalance = balanceInput.trim().replace(',', '.').toDoubleOrNull()
    val isBalanceValid = balanceInput.isBlank() || (parsedBalance != null && parsedBalance.isFinite() && parsedBalance >= 0.0)
    val canSave = isNameValid && isCardNumberValid && isExpiryValid && isCvcValid && isBalanceValid

    val effectiveSecureScreenshots = secureScreenshots || LocalScreenshotProtection.current
    val colors = LiquidGlassTheme.colors
    val palette = rememberAuraPalette()
    val sheetTitle = if (isThirdCard) {
        if (isArabic) "إعداد البطاقة الثالثة" else "Configure Third Card"
    } else {
        if (isArabic) "إعداد البطاقة الدولية (فيزا)" else "Configure Virtual / Bank Card"
    }
    val sheetSubtitle = if (isArabic) {
        "اختر ريدوت باي أو باي بيت أو بينانس وأدخل بيانات بطاقتك"
    } else {
        "Choose RedotPay, Bybit, Binance, or default Visa card"
    }

    CompositionLocalProvider(LocalScreenshotProtection provides effectiveSecureScreenshots) {
        AuraBottomSheetDialog(
            onDismiss = onDismiss,
            title = sheetTitle,
            subtitle = sheetSubtitle,
            closeButtonTag = "close_edit_visa_card_button",
            headerActions = if (isThirdCard && onDeleteThirdCard != null) {
                {
                    IconButton(
                        onClick = {
                            onDeleteThirdCard()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("remove_third_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = if (isArabic) "حذف البطاقة الثالثة" else "Remove third card",
                            tint = colors.adaptiveRose
                        )
                    }
                }
            } else null
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(2.dp))

                // Provider Selection Pills: 2x2 Grid (RedotPay | Bybit / Binance | Default)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProviderChoicePill(
                            title = if (isArabic) "ريدوت باي" else "RedotPay",
                            accent = Color(0xFFE11D48),
                            isSelected = selectedProvider == "REDOTPAY",
                            onClick = { selectedProvider = "REDOTPAY" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_provider_redotpay")
                        )
                        ProviderChoicePill(
                            title = if (isArabic) "باي بيت" else "Bybit",
                            accent = Color(0xFFF7A600),
                            isSelected = selectedProvider == "BYBIT",
                            onClick = { selectedProvider = "BYBIT" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_provider_bybit")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProviderChoicePill(
                            title = if (isArabic) "بينانس" else "Binance",
                            accent = Color(0xFFF0B90B),
                            isSelected = selectedProvider == "BINANCE",
                            onClick = { selectedProvider = "BINANCE" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_provider_binance")
                        )
                        ProviderChoicePill(
                            title = if (isArabic) "افتراضي" else "Default",
                            accent = colors.adaptiveCyan,
                            isSelected = selectedProvider == "DEFAULT",
                            onClick = { selectedProvider = "DEFAULT" },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_provider_default")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Live Mini Official Card Preview
                VisaProviderMiniPreview(
                    provider = selectedProvider,
                    holderName = holderName.trim().ifBlank { "CARDHOLDER" }.uppercase(),
                    cardDigits = cardNumberDigits,
                    expiryDigits = expiryDigits,
                    cvcDigits = cvcDigits
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Holder Name
                VisaDialogFieldBox(
                    label = strings.cardHolderNameLabel,
                    icon = Icons.Default.Person,
                    value = holderName,
                    onValueChange = { holderName = it.take(32) },
                    placeholder = "CARDHOLDER",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    isError = !isNameValid,
                    testTag = "visa_holder_input"
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Card Number (16 digits)
                VisaDialogFieldBox(
                    label = strings.cardNumberLabel,
                    icon = Icons.Default.CreditCard,
                    value = cardNumberDigits,
                    onValueChange = { input ->
                        cardNumberDigits = input.filter { it.isDigit() }.take(16)
                    },
                    placeholder = when (selectedProvider) {
                        "BYBIT" -> "5316 00•• •••• 8890"
                        "BINANCE" -> "4895 00•• •••• 2026"
                        else -> "4152 •••• •••• 3120"
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = VisaNumberVisualTransformation(),
                    isError = !isCardNumberValid,
                    helperText = if (!isCardNumberValid) {
                        if (isArabic) "أدخل 16 رقماً أو اتركه فارغاً" else "Enter 16 digits or leave empty"
                    } else null,
                    ltrInput = true,
                    testTag = "visa_number_input"
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Expiry Date & CVC
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        VisaDialogFieldBox(
                            label = strings.cardExpiryLabel,
                            icon = Icons.Default.Event,
                            value = expiryDigits,
                            onValueChange = { input ->
                                expiryDigits = input.filter { it.isDigit() }.take(4)
                            },
                            placeholder = "08/28",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            visualTransformation = VisaExpiryVisualTransformation(),
                            isError = !isExpiryValid,
                            ltrInput = true,
                            testTag = "visa_expiry_input"
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        VisaDialogFieldBox(
                            label = strings.cardCvcLabel,
                            icon = Icons.Default.Lock,
                            value = cvcDigits,
                            onValueChange = { input ->
                                cvcDigits = input.filter { it.isDigit() }.take(4)
                            },
                            placeholder = "•••",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = !isCvcValid,
                            ltrInput = true,
                            testTag = "visa_cvc_input"
                        )
                    }
                }

                if (selectedProvider != "BINANCE") {
                    Spacer(modifier = Modifier.height(10.dp))
                    VisaDialogFieldBox(
                        label = if (isArabic) "رصيد البطاقة (USD)" else "Card Balance (USD)",
                        icon = Icons.Default.AccountBalanceWallet,
                        value = balanceInput,
                        onValueChange = { raw ->
                            val normalized = raw.replace(',', '.')
                            if (normalized.all { it.isDigit() || it == '.' } && normalized.count { it == '.' } <= 1) {
                                balanceInput = normalized.take(12)
                            }
                        },
                        placeholder = "0.00",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = !isBalanceValid,
                        ltrInput = true,
                        testTag = "visa_balance_input"
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuraSecondaryPillButton(
                        text = strings.cancel,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                    AuraVioletActionButton(
                        text = strings.save,
                        enabled = canSave,
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("save_visa_card_button"),
                        onClick = {
                            val formattedExpiry = if (expiryDigits.length == 4) {
                                "${expiryDigits.substring(0, 2)}/${expiryDigits.substring(2, 4)}"
                            } else {
                                currentExpiry.ifBlank { "08/28" }
                            }
                            onSave(
                                selectedProvider,
                                holderName.trim().ifBlank { "CARDHOLDER" }.uppercase(),
                                cardNumberDigits,
                                formattedExpiry,
                                cvcDigits,
                                (parsedBalance ?: 0.0).coerceAtLeast(0.0)
                            )
                        }
                    )
                }
            }
        }
    }
}

