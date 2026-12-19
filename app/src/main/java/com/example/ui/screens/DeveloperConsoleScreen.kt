package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.telemetry.AppErrorReport
import com.example.telemetry.DeveloperConsoleUiState
import com.example.telemetry.ErrorReportSource
import com.example.telemetry.ErrorReportStatus
import com.example.telemetry.ErrorSanitizer
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme

private enum class DeveloperConsoleTab {
    ERRORS,
    ACCESS
}

private enum class ErrorStatusFilter {
    OPEN,
    RESOLVED,
    ALL
}

@Composable
fun DeveloperConsoleScreen(
    uiState: DeveloperConsoleUiState,
    onRefresh: () -> Unit,
    onUpdateReportStatus: (reportId: String, status: ErrorReportStatus) -> Unit,
    onDeleteReport: (reportId: String) -> Unit,
    onClearResolvedReports: () -> Unit,
    onUpdateDeveloperEmail: (newEmail: String, confirmEmail: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    var activeTab by remember { mutableStateOf(DeveloperConsoleTab.ERRORS) }
    var statusFilter by remember { mutableStateOf(ErrorStatusFilter.OPEN) }
    var reportToDelete by remember { mutableStateOf<AppErrorReport?>(null) }

    var newEmailInput by remember { mutableStateOf("") }
    var confirmEmailInput by remember { mutableStateOf("") }
    var showTransferConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (uiState.isDeveloper) {
            onRefresh()
        }
    }

    LaunchedEffect(uiState.emailTransferSuccessToken) {
        if (uiState.emailTransferSuccessToken > 0) {
            newEmailInput = ""
            confirmEmailInput = ""
        }
    }

    if (!uiState.isDeveloper) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidEmptyStateCard(
                icon = Icons.Default.Shield,
                title = if (isArabic) "صلاحية مرفوضة" else "Access Restricted",
                description = if (isArabic) {
                    "هذه الوحدة مخصصة لحساب المطور المؤكّد فقط."
                } else {
                    "This console is restricted to the verified developer account."
                }
            )
        }
        return
    }

    val loadedOpenCount = remember(uiState.reports) { uiState.reports.count { !it.isResolved } }
    val loadedResolvedCount = remember(uiState.reports) { uiState.reports.count { it.isResolved } }
    val openCount = maxOf(uiState.stats.openErrorsCount, loadedOpenCount.toLong())
    val resolvedCount = maxOf(uiState.stats.resolvedErrorsCount, loadedResolvedCount.toLong())
    val filteredReports = remember(uiState.reports, statusFilter) {
        when (statusFilter) {
            ErrorStatusFilter.OPEN -> uiState.reports.filter { !it.isResolved }
            ErrorStatusFilter.RESOLVED -> uiState.reports.filter { it.isResolved }
            ErrorStatusFilter.ALL -> uiState.reports
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("developer_console_screen"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Header & Refresh
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.adaptiveEmerald)
                    )
                    Text(
                        text = if (isArabic) "إحصائيات مباشرة وتقارير محمية" else "Live stats & sanitized logs",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !uiState.isLoadingConsole,
                    modifier = Modifier.testTag("dev_console_refresh_btn")
                ) {
                    if (uiState.isLoadingConsole) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.adaptiveEmerald
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = if (isArabic) "تحديث" else "Refresh",
                            tint = colors.adaptiveEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Error banner (if fetch failed)
        if (!uiState.errorMessage.isNullOrBlank()) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.adaptiveRose.copy(alpha = 0.14f),
                    borderColor = colors.adaptiveRose.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    cornerRadius = 14.dp
                ) {
                    Text(
                        text = uiState.errorMessage,
                        color = colors.adaptiveRose,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // 3. Stats Cards (Total Users, Active 7d, Open Errors)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DevStatTile(
                        title = if (isArabic) "إجمالي المستخدمين" else "Total Users",
                        value = uiState.stats.totalUsers.toString(),
                        subtitle = if (isArabic) "+${uiState.stats.newUsers7d} آخر 7 أيام" else "+${uiState.stats.newUsers7d} in 7d",
                        icon = Icons.Default.Groups,
                        accent = colors.adaptiveCyan,
                        modifier = Modifier.weight(1f)
                    )
                    DevStatTile(
                        title = if (isArabic) "نشطون (7 أيام)" else "Active (7d)",
                        value = uiState.stats.activeUsers7d.toString(),
                        subtitle = if (isArabic) "بدون بيانات خاصة" else "Zero-PII count",
                        icon = Icons.Default.Shield,
                        accent = colors.adaptiveEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                DevStatTile(
                    title = if (isArabic) "الأخطاء المفتوحة" else "Open Error Reports",
                    value = openCount.toString(),
                    subtitle = if (isArabic) "$resolvedCount تم حلها" else "$resolvedCount resolved",
                    icon = Icons.Default.BugReport,
                    accent = if (openCount > 0) colors.adaptiveRose else colors.adaptiveEmerald,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Segmented Tab Switch (Errors / Developer Email)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.glassSurface)
                    .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DevSegmentTab(
                    label = if (isArabic) "تقارير الأخطاء" else "Errors",
                    selected = activeTab == DeveloperConsoleTab.ERRORS,
                    accent = colors.adaptiveCyan,
                    onClick = { activeTab = DeveloperConsoleTab.ERRORS },
                    testTag = "dev_tab_errors",
                    modifier = Modifier.weight(1f)
                )
                DevSegmentTab(
                    label = if (isArabic) "إيميل المطور" else "Dev Email",
                    selected = activeTab == DeveloperConsoleTab.ACCESS,
                    accent = colors.adaptiveEmerald,
                    onClick = { activeTab = DeveloperConsoleTab.ACCESS },
                    testTag = "dev_tab_access",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (activeTab == DeveloperConsoleTab.ERRORS) {
            // Filter chips + Clear Resolved
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DevFilterChip(
                        label = if (isArabic) "مفتوحة ($openCount)" else "Open ($openCount)",
                        selected = statusFilter == ErrorStatusFilter.OPEN,
                        accent = colors.adaptiveRose,
                        onClick = { statusFilter = ErrorStatusFilter.OPEN }
                    )
                    DevFilterChip(
                        label = if (isArabic) "محلولة ($resolvedCount)" else "Resolved ($resolvedCount)",
                        selected = statusFilter == ErrorStatusFilter.RESOLVED,
                        accent = colors.adaptiveEmerald,
                        onClick = { statusFilter = ErrorStatusFilter.RESOLVED }
                    )
                    DevFilterChip(
                        label = if (isArabic) "الكل" else "All",
                        selected = statusFilter == ErrorStatusFilter.ALL,
                        accent = colors.adaptiveCyan,
                        onClick = { statusFilter = ErrorStatusFilter.ALL }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (resolvedCount > 0) {
                        IconButton(
                            onClick = onClearResolvedReports,
                            modifier = Modifier.testTag("dev_clear_resolved_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = if (isArabic) "مسح المحلولة" else "Clear resolved",
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (filteredReports.isEmpty()) {
                item {
                    LiquidEmptyStateCard(
                        icon = Icons.Default.CheckCircle,
                        title = if (isArabic) "لا توجد تقارير أخطاء" else "No error reports",
                        description = if (isArabic) {
                            "أي انهيار أو خطأ تقني منقّح يظهر هنا تلقائياً."
                        } else {
                            "Sanitized crash and sync error reports will appear here automatically."
                        }
                    )
                }
            } else {
                items(filteredReports, key = { it.id }) { report ->
                    DevErrorReportCard(
                        report = report,
                        isArabic = isArabic,
                        onToggleResolved = {
                            val next = if (report.isResolved) ErrorReportStatus.OPEN else ErrorReportStatus.RESOLVED
                            onUpdateReportStatus(report.id, next)
                        },
                        onDeleteClick = { reportToDelete = report }
                    )
                }
            }
        } else {
            // Developer Email Management Tab
            item {
                val trimmedNew = ErrorSanitizer.normalizeEmail(newEmailInput)
                val trimmedConfirm = ErrorSanitizer.normalizeEmail(confirmEmailInput)
                val isNewValid = ErrorSanitizer.isValidEmail(trimmedNew)
                val matchesConfirm = trimmedNew.isNotEmpty() && trimmedNew == trimmedConfirm
                val isDifferent = trimmedNew != ErrorSanitizer.normalizeEmail(uiState.developerEmail)
                val canSubmit = isNewValid && matchesConfirm && isDifferent && !uiState.isUpdatingEmail

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.glassCard,
                    borderColor = colors.adaptiveEmerald.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(18.dp),
                    cornerRadius = 18.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = colors.adaptiveEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isArabic) "الحساب المطور الحالي" else "Current Developer Email",
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.glassSurface)
                                .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = isolateLtr(uiState.developerEmail),
                                color = colors.adaptiveEmerald,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.5f))

                        Text(
                            text = if (isArabic) "تغيير إيميل المطور" else "Transfer Developer Access",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.adaptiveAmber.copy(alpha = 0.12f))
                                .border(0.7.dp, colors.adaptiveAmber.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = colors.adaptiveAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isArabic) {
                                    "تأكد من الإيميل مرتين. فور التغيير ستنتقل الصلاحية للإيميل الجديد ويفقد هذا الحساب الوصول للكونسول."
                                } else {
                                    "Double-check the new email. Access transfers immediately and this account will lose console access."
                                },
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }

                        OutlinedTextField(
                            value = newEmailInput,
                            onValueChange = { newEmailInput = it },
                            label = { Text(if (isArabic) "الإيميل الجديد" else "New Email", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.adaptiveEmerald,
                                unfocusedBorderColor = colors.glassBorderSubtle,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dev_new_email_input")
                        )

                        OutlinedTextField(
                            value = confirmEmailInput,
                            onValueChange = { confirmEmailInput = it },
                            label = { Text(if (isArabic) "تأكيد الإيميل الجديد" else "Confirm New Email", fontSize = 12.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            isError = confirmEmailInput.isNotBlank() && !matchesConfirm,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.adaptiveEmerald,
                                unfocusedBorderColor = colors.glassBorderSubtle,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dev_confirm_email_input")
                        )

                        if (newEmailInput.isNotBlank() && !isNewValid) {
                            Text(
                                text = if (isArabic) "صيغة البريد غير صحيحة" else "Invalid email format",
                                color = colors.adaptiveRose,
                                fontSize = 11.sp
                            )
                        } else if (confirmEmailInput.isNotBlank() && !matchesConfirm) {
                            Text(
                                text = if (isArabic) "الإيميلان غير متطابقين" else "Emails do not match",
                                color = colors.adaptiveRose,
                                fontSize = 11.sp
                            )
                        } else if (isNewValid && matchesConfirm && !isDifferent) {
                            Text(
                                text = if (isArabic) "هذا هو الإيميل الحالي بالفعل" else "This is already the active email",
                                color = colors.textMuted,
                                fontSize = 11.sp
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (canSubmit) colors.adaptiveEmerald.copy(alpha = 0.22f)
                                    else colors.glassSurface
                                )
                                .border(
                                    0.9.dp,
                                    if (canSubmit) colors.adaptiveEmerald.copy(alpha = 0.6f)
                                    else colors.glassBorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = canSubmit) { showTransferConfirm = true }
                                .padding(vertical = 12.dp)
                                .testTag("dev_update_email_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.isUpdatingEmail) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.adaptiveEmerald
                                )
                            } else {
                                Text(
                                    text = if (isArabic) "حفظ وتغيير إيميل المطور" else "Save Developer Email",
                                    color = if (canSubmit) colors.adaptiveEmerald else colors.textMuted,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    reportToDelete?.let { target ->
        VaultixEdgeToEdgeDialog(onDismissRequest = { reportToDelete = null }) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = { reportToDelete = null },
                    horizontalPadding = 20.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 380.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = colors.glassCard,
                        borderColor = colors.adaptiveRose.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(22.dp),
                        cornerRadius = 22.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isArabic) "حذف تقرير الخطأ؟" else "Delete error report?",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = target.errorType.ifBlank { "Error" },
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.glassSurface)
                                        .clickable { reportToDelete = null },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArabic) "إلغاء" else "Cancel",
                                        color = colors.textSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.adaptiveRose.copy(alpha = 0.22f))
                                        .border(0.8.dp, colors.adaptiveRose.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val id = target.id
                                            reportToDelete = null
                                            onDeleteReport(id)
                                        }
                                        .testTag("dev_confirm_delete_report_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArabic) "حذف" else "Delete",
                                        color = colors.adaptiveRose,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTransferConfirm) {
        val pendingEmail = ErrorSanitizer.normalizeEmail(newEmailInput)
        VaultixEdgeToEdgeDialog(onDismissRequest = { showTransferConfirm = false }) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = { showTransferConfirm = false },
                    horizontalPadding = 20.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 400.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = colors.glassCard,
                        borderColor = colors.adaptiveAmber.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(22.dp),
                        cornerRadius = 22.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isArabic) "تأكيد نقل صلاحية المطور" else "Confirm Developer Transfer",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (isArabic) {
                                    "ستنتقل صلاحية The Developer Console فوراً إلى:\n$pendingEmail"
                                } else {
                                    "Developer Console access will transfer immediately to:\n$pendingEmail"
                                },
                                color = colors.textSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.glassSurface)
                                        .clickable { showTransferConfirm = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArabic) "إلغاء" else "Cancel",
                                        color = colors.textSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.adaptiveAmber.copy(alpha = 0.22f))
                                        .border(0.8.dp, colors.adaptiveAmber.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            showTransferConfirm = false
                                            onUpdateDeveloperEmail(newEmailInput, confirmEmailInput)
                                        }
                                        .testTag("dev_confirm_transfer_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isArabic) "تأكيد النقل" else "Transfer",
                                        color = colors.adaptiveAmber,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevStatTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    GlassCard(
        modifier = modifier,
        backgroundColor = colors.glassCard,
        borderColor = accent.copy(alpha = 0.34f),
        shape = RoundedCornerShape(16.dp),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = isolateLtr(value),
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = subtitle,
                color = accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DevSegmentTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = if (selected) 0.8.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DevFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else colors.glassSurface)
            .border(
                0.7.dp,
                if (selected) accent.copy(alpha = 0.5f) else colors.glassBorderSubtle,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accent else colors.textMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun DevErrorReportCard(
    report: AppErrorReport,
    isArabic: Boolean,
    onToggleResolved: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    var expanded by remember(report.id) { mutableStateOf(false) }

    val sourceColor = when (report.parsedSource) {
        ErrorReportSource.CRASH -> colors.adaptiveRose
        ErrorReportSource.CLOUD_SYNC -> colors.adaptiveAmber
        ErrorReportSource.HANDLED -> colors.adaptiveCyan
    }
    val statusColor = if (report.isResolved) colors.adaptiveEmerald else colors.adaptiveRose
    val timeMillis = report.createdAt?.toDate()?.time ?: 0L

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dev_error_report_card"),
        backgroundColor = colors.glassCard,
        borderColor = statusColor.copy(alpha = 0.34f),
        shape = RoundedCornerShape(16.dp),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(sourceColor.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = report.source,
                        color = sourceColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = if (timeMillis > 0L) isolateLtr(formatDate(timeMillis, isArabic)) else "—",
                    color = colors.textMuted,
                    fontSize = 10.sp
                )
            }

            Text(
                text = isolateLtr(report.errorType.ifBlank { "Error" }),
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (report.message.isNotBlank()) {
                Text(
                    text = isolateLtr(report.message),
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = if (expanded) 12 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = isolateLtr(
                    listOf(
                        "v${report.appVersion.ifBlank { "?" }}",
                        "Android ${report.androidVersion.ifBlank { "?" }}",
                        report.deviceModel.ifBlank { "Android" },
                        report.screen.ifBlank { "app" }
                    ).joinToString(" • ")
                ),
                color = colors.textMuted,
                fontSize = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (report.stackTrace.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = colors.adaptiveCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (expanded) {
                            if (isArabic) "إخفاء التفاصيل التقنية" else "Hide stack trace"
                        } else {
                            if (isArabic) "عرض التفاصيل التقنية" else "Show stack trace"
                        },
                        color = colors.adaptiveCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = report.stackTrace,
                            color = colors.textMuted,
                            fontSize = 9.5.sp,
                            lineHeight = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassSurface)
                                .padding(8.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (report.isResolved) colors.glassSurface
                            else colors.adaptiveEmerald.copy(alpha = 0.16f)
                        )
                        .border(
                            0.7.dp,
                            if (report.isResolved) colors.glassBorderSubtle
                            else colors.adaptiveEmerald.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(onClick = onToggleResolved)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (report.isResolved) Icons.Default.Replay else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (report.isResolved) colors.textSecondary else colors.adaptiveEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (report.isResolved) {
                                if (isArabic) "إعادة فتح" else "Reopen"
                            } else {
                                if (isArabic) "تم الحل" else "Resolve"
                            },
                            color = if (report.isResolved) colors.textSecondary else colors.adaptiveEmerald,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("dev_delete_report_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = if (isArabic) "حذف التقرير" else "Delete report",
                        tint = colors.adaptiveRose,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
