package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ExpenseCategories
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.formatDzd
import com.example.ui.i18n.isolateLtr
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun CompactPeekingCardStrip(
    cardLabel: String,
    maskedDigits: String,
    gradientColors: List<Color>,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val last4 = remember(maskedDigits) {
        val digitsOnly = maskedDigits.filter { it.isDigit() }
        if (digitsOnly.length >= 4) digitsOnly.takeLast(4) else "••••"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(42.dp)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(Color(0xFF0A0D1A))
            .background(
                Brush.horizontalGradient(
                    colors = if (gradientColors.size >= 2) gradientColors else listOf(Color(0xFF4B21EA), Color(0xFF7B4DFF))
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.24f),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = if (isStealth) "•••• ••••" else "•••• $last4",
                    color = Color.White.copy(alpha = 0.92f),
                    fontFamily = font,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = cardLabel,
                color = Color.White,
                fontFamily = font,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun CardHubQuickActionsRow(
    isArabic: Boolean,
    palette: CardHubSurfacePalette,
    onDepositClick: () -> Unit,
    onSwitchCardsClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Deposit Pill
        Surface(
            onClick = onDepositClick,
            shape = CircleShape,
            color = palette.actionPillBg,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cards_hub_deposit_btn")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.NorthEast,
                    contentDescription = null,
                    tint = palette.actionPillContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "إيداع" else "Deposit",
                    color = palette.actionPillContent,
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        // Center Swap / Manage Circle Button
        Surface(
            onClick = onSwitchCardsClick,
            shape = CircleShape,
            color = palette.actionPillBg,
            modifier = Modifier
                .size(48.dp)
                .testTag("cards_hub_transfer_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SwapVert,
                    contentDescription = if (isArabic) "تبديل البطاقات والمزامنة" else "Switch cards & sync",
                    tint = palette.actionPillContent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Withdraw Pill
        Surface(
            onClick = onWithdrawClick,
            shape = CircleShape,
            color = palette.actionPillBg,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("cards_hub_withdraw_btn")
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.SouthWest,
                    contentDescription = null,
                    tint = palette.actionPillContent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "سحب" else "Withdraw",
                    color = palette.actionPillContent,
                    fontFamily = font,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun SwipeableHubTransactionRow(
    transaction: TransactionEntity,
    currencyCode: String,
    isArabic: Boolean,
    palette: CardHubSurfacePalette,
    isOpened: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val font = hubDisplayFont(isArabic)
    val isStealth = LocalStealthMode.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val revealWidthDp = 152.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }
    val gapBufferPx = with(density) { 6.dp.toPx() }
    val maxOverscrollPx = with(density) { 18.dp.toPx() }
    val slideOffsetPx = with(density) { 14.dp.toPx() }
    val swipeSign = if (isRtl) 1f else -1f
    val maxOffsetPx = swipeSign * revealWidthPx

    val offsetX = remember(transaction.id) { Animatable(0f) }

    LaunchedEffect(isOpened, isRtl) {
        val target = if (isOpened) maxOffsetPx else 0f
        if (abs(offsetX.value - target) > 1f) {
            offsetX.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
            )
        }
    }

    val revealedPx = abs(offsetX.value)
    val openProgress = (revealedPx / revealWidthPx).coerceIn(0f, 1f)
    val deleteRaw = ((openProgress - 0.14f) / 0.48f).coerceIn(0f, 1f)
    val deleteEase = 1f - (1f - deleteRaw) * (1f - deleteRaw)
    val editRaw = ((openProgress - 0.30f) / 0.50f).coerceIn(0f, 1f)
    val editEase = 1f - (1f - editRaw) * (1f - editRaw)
    val clipWidthDp = with(density) { (revealedPx - gapBufferPx).coerceAtLeast(0f).toDp() }
    val actionsInteractive = openProgress >= 0.6f

    val isIncome = transaction.type == TransactionType.INCOME
    val amountColor = if (isIncome) Color(0xFF16A34A) else palette.textPrimary
    val prefix = if (isIncome) "+" else "-"
    val categoryIcon = ExpenseCategories.getIcon(transaction.category)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Clipped Background Action Tray: never bleeds beneath the foreground row's rounded edge
        if (revealedPx > gapBufferPx + 1f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(clipWidthDp)
                    .fillMaxHeight()
                    .padding(vertical = 3.dp)
                    .clipToBounds(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .width(142.dp)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(68.dp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                alpha = editEase
                                scaleX = 0.84f + 0.16f * editEase
                                scaleY = 0.84f + 0.16f * editEase
                                translationX = -swipeSign * (1f - editEase) * slideOffsetPx
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.editActionBg)
                            .clickable(enabled = actionsInteractive) {
                                onRevealChange(false)
                                onEdit()
                            }
                            .testTag("cards_hub_tx_edit_${transaction.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = if (isArabic) "تعديل المعاملة" else "Edit transaction",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isArabic) "تعديل" else "Edit",
                                color = Color.White,
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(68.dp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                alpha = deleteEase
                                scaleX = 0.84f + 0.16f * deleteEase
                                scaleY = 0.84f + 0.16f * deleteEase
                                translationX = -swipeSign * (1f - deleteEase) * slideOffsetPx
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.deleteActionBg)
                            .clickable(enabled = actionsInteractive) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRevealChange(false)
                                onDelete()
                            }
                            .testTag("cards_hub_tx_delete_${transaction.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = if (isArabic) "حذف المعاملة" else "Delete transaction",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = if (isArabic) "حذف" else "Delete",
                                color = Color.White,
                                fontFamily = font,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Foreground Transaction Row (kept strictly above action tray with opaque background)
        Row(
            modifier = Modifier
                .zIndex(1f)
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(16.dp))
                .background(palette.sheetCardBg)
                .pointerInput(transaction.id, isRtl) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val openThreshold = revealWidthPx * 0.42f
                                val shouldOpen = abs(offsetX.value) >= openThreshold
                                if (shouldOpen != isOpened) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onRevealChange(shouldOpen)
                                offsetX.animateTo(
                                    targetValue = if (shouldOpen) maxOffsetPx else 0f,
                                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                val target = if (isOpened) maxOffsetPx else 0f
                                offsetX.animateTo(target, spring(dampingRatio = 0.88f, stiffness = 460f))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                val next = offsetX.value + dragAmount
                                val clamped = if (isRtl) {
                                    when {
                                        next < 0f -> 0f
                                        next <= revealWidthPx -> next
                                        else -> revealWidthPx + ((next - revealWidthPx) * 0.25f).coerceAtMost(maxOverscrollPx)
                                    }
                                } else {
                                    when {
                                        next > 0f -> 0f
                                        next >= -revealWidthPx -> next
                                        else -> -revealWidthPx + ((next + revealWidthPx) * 0.25f).coerceAtLeast(-maxOverscrollPx)
                                    }
                                }
                                offsetX.snapTo(clamped)
                            }
                        }
                    )
                }
                .clickable {
                    if (isOpened) {
                        onRevealChange(false)
                    } else {
                        onEdit()
                    }
                }
                .padding(horizontal = 4.dp, vertical = 10.dp)
                .testTag("cards_hub_tx_row_${transaction.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.iconTileBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = if (isIncome) Color(0xFF16A34A) else palette.textPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title.ifBlank { strings.categoryName(transaction.category) },
                    color = palette.textPrimary,
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = isolateLtr(formatHubRelativeTimestamp(transaction.dateMillis, isArabic)),
                    color = palette.textMuted,
                    fontFamily = font,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = if (isStealth) "••••••" else "$prefix${formatDzd(transaction.amount, currencyCode)}",
                    color = amountColor,
                    fontFamily = font,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun EmptyHubTransactionsCard(
    isArabic: Boolean,
    palette: CardHubSurfacePalette,
    onAddDeposit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val font = hubDisplayFont(isArabic)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.actionPillBg.copy(alpha = 0.65f))
            .border(1.dp, palette.dividerColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.linkViolet.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                contentDescription = null,
                tint = palette.linkViolet,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (isArabic) "لا توجد معاملات بعد" else "No transactions yet",
            color = palette.textPrimary,
            fontFamily = font,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isArabic) {
                "ابدأ بتسجيل أول إيداع أو سحب لتظهر هنا مع السحب للتعديل والحذف."
            } else {
                "Record your first deposit or withdrawal to track it here."
            },
            color = palette.textMuted,
            fontFamily = font,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onAddDeposit,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.editActionBg,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            modifier = Modifier.height(44.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isArabic) "إضافة معاملة" else "Add Transaction",
                fontFamily = font,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatHubRelativeTimestamp(dateMillis: Long, isArabic: Boolean): String {
    if (dateMillis <= 0L) return if (isArabic) "الآن" else "Just now"
    val nowCal = Calendar.getInstance()
    val txCal = Calendar.getInstance().apply { timeInMillis = dateMillis }
    val timeStr = SimpleDateFormat("HH:mm", Locale.US).format(Date(dateMillis))

    val sameYear = nowCal.get(Calendar.YEAR) == txCal.get(Calendar.YEAR)
    val nowDay = nowCal.get(Calendar.DAY_OF_YEAR)
    val txDay = txCal.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && nowDay == txDay -> {
            if (isArabic) "اليوم، $timeStr" else "Today, $timeStr"
        }
        sameYear && nowDay - txDay == 1 -> {
            if (isArabic) "أمس، $timeStr" else "Yesterday, $timeStr"
        }
        else -> {
            val dateFmt = SimpleDateFormat("MMM d, HH:mm", Locale.US)
            dateFmt.format(Date(dateMillis))
        }
    }
}
