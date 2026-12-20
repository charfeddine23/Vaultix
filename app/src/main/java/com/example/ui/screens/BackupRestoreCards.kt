package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.GoogleDriveAutoBackupConfig
import com.example.ui.components.GlassCard
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.solidOver

@Composable
internal fun BackupSyncAccountCard(
    googleDriveConfig: GoogleDriveAutoBackupConfig,
    effectiveAccountEmail: String,
    isAuthorizingAccount: Boolean,
    isBusy: Boolean,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val accountAccent = when {
        googleDriveConfig.drivePermissionGranted && effectiveAccountEmail.isNotBlank() -> colors.adaptiveEmerald
        effectiveAccountEmail.isNotBlank() -> colors.adaptiveCyan
        else -> colors.adaptiveAmber
    }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = !isBusy, onClick = onClick)
            .testTag("backup_select_sync_account_button"),
        backgroundColor = colors.glassCard,
        borderColor = accountAccent.copy(alpha = 0.34f).solidOver(colors.glassCard),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accountAccent.copy(alpha = 0.14f).solidOver(colors.glassCard))
                    .border(1.dp, accountAccent.copy(alpha = 0.38f).solidOver(colors.glassCard), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isAuthorizingAccount) {
                    CircularProgressIndicator(
                        color = accountAccent,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else if (effectiveAccountEmail.isNotBlank()) {
                    Text(
                        text = effectiveAccountEmail.first().uppercase(),
                        color = accountAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = accountAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "حساب المزامنة" else "Sync Account",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (effectiveAccountEmail.isNotBlank()) {
                        isolateLtr(effectiveAccountEmail)
                    } else {
                        if (isArabic) "اختر حساب Google للمزامنة" else "Choose Google account"
                    },
                    color = colors.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accountAccent.copy(alpha = 0.13f).solidOver(colors.glassCard))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (effectiveAccountEmail.isNotBlank()) {
                        if (isArabic) "تغيير" else "Change"
                    } else {
                        if (isArabic) "اختيار" else "Select"
                    },
                    color = accountAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun BackupAutoScheduleCard(
    googleDriveConfig: GoogleDriveAutoBackupConfig,
    effectiveLastTs: Long,
    isBusy: Boolean,
    isArabic: Boolean,
    onToggleAuto: (Boolean) -> Unit,
    onSelectAutoDriveIntervalHours: (Int) -> Unit,
    onToggleAutoDriveWifiOnly: (Boolean) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val autoEnabled = googleDriveConfig.enabled
    val autoAccent = if (autoEnabled) colors.adaptiveEmerald else colors.textMuted
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("backup_auto_container"),
        backgroundColor = colors.glassCard,
        borderColor = if (autoEnabled) {
            colors.adaptiveEmerald.copy(alpha = 0.4f).solidOver(colors.glassCard)
        } else {
            colors.glassBorderSubtle
        },
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = !isBusy) { onToggleAuto(!autoEnabled) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            (if (autoEnabled) colors.adaptiveEmerald else colors.adaptiveCyan)
                                .copy(alpha = 0.13f)
                                .solidOver(colors.glassCard)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Autorenew,
                        contentDescription = null,
                        tint = if (autoEnabled) colors.adaptiveEmerald else colors.adaptiveCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Backup",
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val autoSubtitle = if (autoEnabled) {
                        val freq = formatAutoBackupIntervalLabel(googleDriveConfig.intervalHours, isArabic)
                        val net = if (googleDriveConfig.wifiOnly) {
                            if (isArabic) "واي فاي فقط" else "Wi-Fi only"
                        } else {
                            if (isArabic) "أي شبكة" else "Any network"
                        }
                        "$freq • $net"
                    } else if (effectiveLastTs > 0L) {
                        val dateStr = isolateLtr(formatDate(effectiveLastTs, isArabic))
                        if (isArabic) "آخر نسخة: $dateStr" else "Last backup: $dateStr"
                    } else {
                        if (isArabic) "جدولة تلقائية في الخلفية" else "Automatic background backup"
                    }
                    Text(
                        text = autoSubtitle,
                        color = if (autoEnabled) colors.adaptiveEmerald else colors.textMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Switch(
                    checked = autoEnabled,
                    onCheckedChange = onToggleAuto,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("backup_auto_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = if (colors.isDark) colors.adaptiveEmerald else Color.White,
                        checkedTrackColor = if (colors.isDark) {
                            colors.adaptiveEmerald.copy(alpha = 0.35f)
                        } else {
                            colors.adaptiveEmerald
                        },
                        uncheckedThumbColor = colors.textMuted,
                        uncheckedTrackColor = colors.glassSurface
                    )
                )
            }

            AnimatedVisibility(visible = autoEnabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.7.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GoogleDriveAutoBackupConfig.SUPPORTED_INTERVAL_HOURS.forEach { hours ->
                            val selected = googleDriveConfig.intervalHours == hours
                            val chipBg = if (selected) {
                                colors.adaptiveEmerald.copy(alpha = 0.18f).solidOver(colors.glassSurface)
                            } else {
                                colors.glassSurface
                            }
                            val chipBorder = if (selected) {
                                colors.adaptiveEmerald.copy(alpha = 0.68f).solidOver(colors.glassSurface)
                            } else {
                                colors.glassBorderSubtle
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(chipBg)
                                    .border(1.dp, chipBorder, RoundedCornerShape(11.dp))
                                    .clickable { onSelectAutoDriveIntervalHours(hours) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("backup_auto_interval_$hours"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatAutoBackupChipLabel(hours, isArabic),
                                    color = if (selected) colors.adaptiveEmerald else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    val wifiOn = googleDriveConfig.wifiOnly
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.glassSurface)
                            .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                            .clickable { onToggleAutoDriveWifiOnly(!wifiOn) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("backup_auto_wifi_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = if (wifiOn) colors.adaptiveCyan else autoAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isArabic) "النسخ عبر Wi-Fi فقط" else "Back up on Wi-Fi only",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (wifiOn) {
                                if (isArabic) "مفعل" else "On"
                            } else {
                                if (isArabic) "إيقاف" else "Off"
                            },
                            color = if (wifiOn) colors.adaptiveCyan else colors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (effectiveLastTs > 0L) {
                        val dateStr = isolateLtr(formatDate(effectiveLastTs, isArabic))
                        Text(
                            text = if (isArabic) "آخر نسخة محفوظة: $dateStr" else "Last saved backup: $dateStr",
                            color = colors.textMuted,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackupDirectActionsRow(
    isBusy: Boolean,
    isBackingUp: Boolean,
    isRestoring: Boolean,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val backupBg = colors.adaptiveEmerald.copy(alpha = 0.16f).solidOver(colors.glassCard)
        val backupBorder = colors.adaptiveEmerald.copy(alpha = 0.52f).solidOver(colors.glassCard)
        Box(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .heightIn(min = 58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(backupBg)
                .border(1.dp, backupBorder, RoundedCornerShape(18.dp))
                .clickable(enabled = !isBusy, onClick = onBackupClick)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("backup_now_direct_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isBackingUp) {
                    CircularProgressIndicator(
                        color = colors.adaptiveEmerald,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = colors.adaptiveEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Backup",
                    color = colors.adaptiveEmerald,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val restoreBg = colors.adaptiveCyan.copy(alpha = 0.15f).solidOver(colors.glassCard)
        val restoreBorder = colors.adaptiveCyan.copy(alpha = 0.50f).solidOver(colors.glassCard)
        Box(
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .heightIn(min = 58.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(restoreBg)
                .border(1.dp, restoreBorder, RoundedCornerShape(18.dp))
                .clickable(enabled = !isBusy, onClick = onRestoreClick)
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .testTag("restore_now_direct_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isRestoring) {
                    CircularProgressIndicator(
                        color = colors.adaptiveCyan,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        tint = colors.adaptiveCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Restore",
                    color = colors.adaptiveCyan,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun BackupInlineDecryptCard(
    visible: Boolean,
    decryptPassphrase: String,
    decryptError: String?,
    isDecryptingRestore: Boolean,
    isArabic: Boolean,
    onPassphraseChange: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    AnimatedVisibility(visible = visible) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = colors.glassCard,
            borderColor = colors.adaptiveAmber.copy(alpha = 0.45f).solidOver(colors.glassCard),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = colors.adaptiveAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "النسخة مشفرة — أدخل كلمة المرور للاستعادة" else "Encrypted backup — enter password to restore",
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedTextField(
                    value = decryptPassphrase,
                    onValueChange = onPassphraseChange,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = {
                        Text(if (isArabic) "كلمة مرور النسخة" else "Backup password")
                    },
                    isError = decryptError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_inline_decrypt_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.adaptiveAmber,
                        unfocusedBorderColor = colors.glassBorderSubtle,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                decryptError?.takeIf { it.isNotBlank() }?.let { message ->
                    Text(
                        text = message,
                        color = colors.adaptiveRose,
                        fontSize = 12.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.glassSurface)
                            .clickable(enabled = !isDecryptingRestore, onClick = onCancel)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.cancel,
                            color = colors.textSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.adaptiveCyan.copy(alpha = 0.2f).solidOver(colors.glassCard))
                            .border(1.dp, colors.adaptiveCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .clickable(
                                enabled = !isDecryptingRestore && decryptPassphrase.isNotBlank(),
                                onClick = onConfirm
                            )
                            .padding(vertical = 11.dp)
                            .testTag("backup_inline_decrypt_confirm"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDecryptingRestore) {
                            CircularProgressIndicator(
                                color = colors.adaptiveCyan,
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (isArabic) "استعادة" else "Restore",
                                color = colors.adaptiveCyan,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackupFeedbackBanner(
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    driveApiEnableUrl: String?,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onEnableDriveApi: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val strings = AppStrings.current
    AnimatedVisibility(visible = !feedbackMessage.isNullOrBlank()) {
        val msg = feedbackMessage.orEmpty()
        val msgTint = if (feedbackIsError) colors.adaptiveRose else colors.adaptiveEmerald
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = msgTint.copy(alpha = 0.12f).solidOver(colors.glassCard),
            borderColor = msgTint.copy(alpha = 0.42f).solidOver(colors.glassCard),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (feedbackIsError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = msgTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = msg,
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.cancel,
                            tint = colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (!driveApiEnableUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.adaptiveCyan.copy(alpha = 0.16f).solidOver(colors.glassCard))
                            .border(1.dp, colors.adaptiveCyan.copy(alpha = 0.48f), RoundedCornerShape(12.dp))
                            .clickable { onEnableDriveApi(driveApiEnableUrl) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = colors.adaptiveCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) "تفعيل Google Drive API" else "Enable Google Drive API",
                                color = colors.adaptiveCyan,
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

private fun formatAutoBackupIntervalLabel(hours: Int, isArabic: Boolean): String = when (hours) {
    6 -> if (isArabic) "كل 6 ساعات" else "Every 6h"
    12 -> if (isArabic) "كل 12 ساعة" else "Every 12h"
    24 -> if (isArabic) "يومياً" else "Daily"
    72 -> if (isArabic) "كل 3 أيام" else "Every 3d"
    168 -> if (isArabic) "أسبوعياً" else "Weekly"
    else -> if (isArabic) "كل $hours ساعة" else "Every ${hours}h"
}

private fun formatAutoBackupChipLabel(hours: Int, isArabic: Boolean): String = when (hours) {
    6 -> if (isArabic) "6س" else "6h"
    12 -> if (isArabic) "12س" else "12h"
    24 -> if (isArabic) "24س" else "24h"
    72 -> if (isArabic) "3أ" else "3d"
    168 -> if (isArabic) "7أ" else "7d"
    else -> "${hours}h"
}
