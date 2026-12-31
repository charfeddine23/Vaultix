package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ArchivedAlgPosteSmsEntity
import com.example.sms.AlgPosteSmsCodec
import com.example.sms.SmsBalanceSnapshot
import com.example.sms.SmsFailedTransactionEntry
import com.example.ui.components.GlassCard
import com.example.ui.components.SmsCleanArchiveRow
import com.example.ui.components.SmsCleanBalanceTimelineRow
import com.example.ui.i18n.formatDzdAmount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography

@Composable
internal fun SmsTransactionsTimelineCard(
    newestHistoryFirst: List<SmsBalanceSnapshot>,
    balanceHistoryEmpty: Boolean,
    deltaBySnapshotId: Map<String, Double?>,
    failedTransactions: List<SmsFailedTransactionEntry>,
    processedSmsKeysJson: String,
    addedSourceSmsIds: Set<String>,
    showAllBalanceHistory: Boolean,
    currencyCode: String,
    isArabic: Boolean,
    isStealth: Boolean,
    onClearBalanceHistory: () -> Unit,
    onToggleShowAll: () -> Unit,
    onAddFromLog: (SmsBalanceSnapshot, Double?) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sms_transactions_ledger_card"),
        backgroundColor = colors.glassCard,
        borderColor = colors.glassBorderSubtle,
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg,
        breathingGlow = false
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimens.cardPadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = colors.adaptiveEmerald,
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "سجل المعاملات والأرصدة (${newestHistoryFirst.size})"
                        else "Transactions & Balance Log (${newestHistoryFirst.size})",
                        color = colors.textPrimary,
                        fontSize = typo.titleSm,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!balanceHistoryEmpty) {
                    IconButton(
                        onClick = onClearBalanceHistory,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = if (isArabic) "مسح السجل" else "Clear history",
                            tint = colors.textMuted,
                            modifier = Modifier.size(dimens.iconSizeSm)
                        )
                    }
                }
            }

            if (newestHistoryFirst.isEmpty()) {
                HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))
                Text(
                    text = if (isArabic) "لا توجد أرصدة مسجلة بعد — اضغط تحديث في الأعلى لقراءة رسائلك."
                    else "No balances logged yet — tap Sync above to scan your inbox.",
                    color = colors.textMuted,
                    fontSize = typo.bodySm,
                    modifier = Modifier.padding(dimens.cardPadding)
                )
            } else {
                val failedDebitMap = remember(failedTransactions) {
                    failedTransactions.associateBy { it.failedDebitSmsId }
                }
                val recoveryMap = remember(failedTransactions) {
                    failedTransactions.groupBy { it.recoverySmsId }
                }
                val processedKeysSet = remember(processedSmsKeysJson) {
                    AlgPosteSmsCodec.parseProcessedKeys(processedSmsKeysJson)
                }
                val visible = if (showAllBalanceHistory) newestHistoryFirst else newestHistoryFirst.take(8)
                visible.forEach { snap ->
                    HorizontalDivider(
                        color = colors.glassBorderSubtle.copy(alpha = 0.4f),
                        thickness = 0.6.dp
                    )
                    val asFailedDebit = failedDebitMap[snap.id]
                    val asRecoveries = recoveryMap[snap.id].orEmpty()
                        .filter { it.failedDebitSmsId != it.recoverySmsId }
                    val statusBadge: Pair<String?, Color> = when {
                        asFailedDebit != null -> (
                            if (isArabic) "فاشلة • تم استرجاع المبلغ ✓"
                            else "Failed • Reversed ✓"
                            ) to colors.adaptiveRose
                        asRecoveries.isNotEmpty() -> {
                            val sumRec = asRecoveries.sumOf { it.recoveredAmount }
                            val amtStr = isolateLtr(formatDzdAmount(sumRec, currencyCode, isStealth))
                            (if (isArabic) "استرجاع فاشلة +$amtStr" else "Recovered +$amtStr") to colors.adaptiveEmerald
                        }
                        else -> null to colors.adaptiveRose
                    }
                    val snapBaseKey = AlgPosteSmsCodec.canonicalSmsKey(snap.id)
                    val isAlreadyAdded = snapBaseKey in addedSourceSmsIds ||
                        "added_log_$snapBaseKey" in processedKeysSet
                    SmsCleanBalanceTimelineRow(
                        snapshot = snap,
                        delta = deltaBySnapshotId[snap.id],
                        isArabic = isArabic,
                        isStealth = isStealth,
                        currency = currencyCode,
                        colors = colors,
                        failedStatusLabel = statusBadge.first,
                        failedStatusColor = statusBadge.second,
                        isAlreadyAdded = isAlreadyAdded,
                        onAddToFromLog = onAddFromLog
                    )
                }
                if (newestHistoryFirst.size > 8) {
                    HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.4f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(onClick = onToggleShowAll)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showAllBalanceHistory) {
                                if (isArabic) "عرض أحدث 8 فقط" else "Show Latest 8"
                            } else {
                                if (isArabic) "عرض الكل (${newestHistoryFirst.size})" else "Show All (${newestHistoryFirst.size})"
                            },
                            color = colors.adaptiveCyan,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SmsArchiveVaultCard(
    archivedSmsList: List<ArchivedAlgPosteSmsEntity>,
    showAllPermanentArchive: Boolean,
    currencyCode: String,
    isArabic: Boolean,
    isStealth: Boolean,
    onReanalyzePermanentArchive: () -> Unit,
    onToggleShowAll: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("permanent_alg_poste_archive_card"),
        backgroundColor = colors.glassCard,
        borderColor = colors.glassBorderSubtle,
        shape = RoundedCornerShape(dimens.cornerRadiusLg),
        cornerRadius = dimens.cornerRadiusLg,
        breathingGlow = false
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimens.cardPadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = colors.adaptiveCyan,
                        modifier = Modifier.size(dimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isArabic) "الخزنة الدائمة للرسائل" else "Permanent SMS Vault",
                                color = colors.textPrimary,
                                fontSize = typo.titleSm,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.adaptiveEmerald.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = colors.adaptiveEmerald,
                                        modifier = Modifier.size(9.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${archivedSmsList.size}",
                                        color = colors.adaptiveEmerald,
                                        fontSize = typo.caption,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isArabic) "محفوظة بأمان حتى لو حُذفت من الهاتف"
                            else "Safely kept even if deleted from phone",
                            color = colors.textMuted,
                            fontSize = typo.bodyXs,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.adaptiveCyan.copy(alpha = 0.15f))
                        .border(0.8.dp, colors.adaptiveCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onReanalyzePermanentArchive)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("reanalyze_permanent_archive_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = colors.adaptiveCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isArabic) "تحليل" else "Re-study",
                            color = colors.adaptiveCyan,
                            fontSize = typo.bodyXs,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (archivedSmsList.isEmpty()) {
                HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))
                Text(
                    text = if (isArabic) "سيتم حفظ رسائل بريد الجزائر هنا تلقائياً عند فحصها."
                    else "Detected ALG Poste messages are securely archived here.",
                    color = colors.textMuted,
                    fontSize = typo.bodySm,
                    modifier = Modifier.padding(dimens.cardPadding)
                )
            } else {
                val visibleArchive = if (showAllPermanentArchive) archivedSmsList else archivedSmsList.take(8)
                visibleArchive.forEach { entity ->
                    HorizontalDivider(
                        color = colors.glassBorderSubtle.copy(alpha = 0.4f),
                        thickness = 0.6.dp
                    )
                    SmsCleanArchiveRow(
                        item = entity,
                        isArabic = isArabic,
                        isStealth = isStealth,
                        currency = currencyCode,
                        colors = colors
                    )
                }
                if (archivedSmsList.size > 8) {
                    HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.4f))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(onClick = onToggleShowAll)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showAllPermanentArchive) {
                                if (isArabic) "عرض أحدث 8 فقط" else "Show Latest 8"
                            } else {
                                if (isArabic) "عرض الكل (${archivedSmsList.size})" else "Show All (${archivedSmsList.size})"
                            },
                            color = colors.adaptiveCyan,
                            fontSize = typo.bodySm,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
