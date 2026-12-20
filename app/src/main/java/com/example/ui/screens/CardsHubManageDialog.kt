package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.AlgerianBankCardCatalog
import com.example.data.CardHubOrder
import com.example.data.CardHubSlot
import com.example.data.UserSettings
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.components.formatCardDigitsDisplay
import com.example.ui.components.hubDisplayFont
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.theme.LiquidGlassTheme

@Composable
internal fun ManageAndReorderCardsDialog(
    orderedSlots: List<CardHubSlot>,
    userSettings: UserSettings,
    isArabic: Boolean,
    isDark: Boolean,
    isScreenshotProtected: Boolean,
    onToggleScreenshotShield: () -> Unit,
    onUpdateCardOrder: (List<CardHubSlot>) -> Unit,
    onEditSlot: (CardHubSlot) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val bankSpec = AlgerianBankCardCatalog.findById(userSettings.classicCardBankStyle)

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            SafeCenteredDialogBackdrop(
                onDismiss = onDismiss,
                horizontalPadding = 20.dp,
                verticalPadding = 16.dp,
                maxWidth = 460.dp
            ) { _ ->
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.dialogBackground,
                    border = BorderStroke(1.dp, colors.glassBorder),
                    shadowElevation = 24.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "إدارة وترتيب البطاقات" else "Manage & Order Cards",
                                color = colors.textPrimary,
                                fontFamily = font,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isArabic) "إغلاق" else "Close",
                                    tint = colors.textMuted
                                )
                            }
                        }

                        orderedSlots.forEachIndexed { index, slot ->
                            val (title, subtitle) = when (slot) {
                                CardHubSlot.CLASSIC -> {
                                    val titleTxt = if (isArabic) bankSpec.nameAr else bankSpec.nameEn
                                    val subTxt = formatCardDigitsDisplay(userSettings.classicCardNumber, isStealth)
                                    titleTxt to subTxt
                                }
                                CardHubSlot.VISA -> {
                                    val titleTxt = when (userSettings.visaCardProvider.uppercase()) {
                                        "REDOTPAY" -> if (isArabic) "بطاقة RedotPay" else "RedotPay Visa"
                                        "BYBIT" -> if (isArabic) "بطاقة Bybit" else "Bybit Card"
                                        "BINANCE" -> if (isArabic) "بطاقة Binance" else "Binance Card"
                                        else -> if (isArabic) "بطاقة Visa الدولية" else "International Visa"
                                    }
                                    val subTxt = formatCardDigitsDisplay(userSettings.visaCardNumber, isStealth)
                                    titleTxt to subTxt
                                }
                                CardHubSlot.THIRD -> {
                                    if (userSettings.thirdCardEnabled) {
                                        val titleTxt = if (isArabic) "البطاقة الثالثة • ${userSettings.thirdCardProvider}" else "Third Card • ${userSettings.thirdCardProvider}"
                                        titleTxt to formatCardDigitsDisplay(userSettings.thirdCardNumber, isStealth)
                                    } else {
                                        (if (isArabic) "إضافة بطاقة ثالثة" else "Add Third Card") to
                                            (if (isArabic) "اضغط لإعداد بطاقة جديدة" else "Tap edit to add a 3rd card")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.glassSurface)
                                    .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        color = colors.textPrimary,
                                        fontFamily = font,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitle,
                                        color = colors.textMuted,
                                        fontFamily = font,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val updated = CardHubOrder.moveUp(orderedSlots, slot)
                                        if (updated != orderedSlots) onUpdateCardOrder(updated)
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("card_move_up_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowUp,
                                        contentDescription = if (isArabic) "تقديم" else "Move earlier",
                                        tint = if (index > 0) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = CardHubOrder.moveDown(orderedSlots, slot)
                                        if (updated != orderedSlots) onUpdateCardOrder(updated)
                                    },
                                    enabled = index < orderedSlots.lastIndex,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("card_move_down_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (isArabic) "تأخير" else "Move later",
                                        tint = if (index < orderedSlots.lastIndex) colors.textPrimary else colors.textMuted.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    onClick = { onEditSlot(slot) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = if (isArabic) "تعديل البطاقة" else "Edit card",
                                        tint = colors.primaryNeon,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.glassBorderSubtle)

                        // Quick Shield Protection row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.glassSurface)
                                .clickable(onClick = onToggleScreenshotShield)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("cards_hub_shield_top_button"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (isScreenshotProtected) colors.adaptiveEmerald else colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isArabic) "حماية منع تصوير الشاشة" else "Screenshot Shield",
                                    color = colors.textPrimary,
                                    fontFamily = font,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = if (isScreenshotProtected) {
                                    if (isArabic) "مفعّلة" else "ON"
                                } else {
                                    if (isArabic) "معطّلة" else "OFF"
                                },
                                color = if (isScreenshotProtected) colors.adaptiveEmerald else colors.textMuted,
                                fontFamily = font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
