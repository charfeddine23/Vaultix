package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassCard
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.solidOver

@Composable
fun AuthorisationSettingsScreen(
    onOpenAccessPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val context = LocalContext.current
    val permSummary = readAppPermissionsSummary(context)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = dimens.screenPaddingH),
        contentPadding = edgeFadeVerticalContentPadding(
            extraTop = 8.dp,
            extraBottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "authorisation_access_permissions_card") {
            val statusColor = if (permSummary.allEssentialGranted) colors.adaptiveEmerald else colors.adaptiveAmber
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("access_permissions_setting_row"),
                backgroundColor = colors.glassCard,
                borderColor = statusColor.copy(alpha = 0.45f),
                shape = RoundedCornerShape(22.dp),
                onClick = onOpenAccessPermissions
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(statusColor.copy(alpha = 0.16f).solidOver(colors.glassCard)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "صلاحيات الوصول (Access Permissions)" else "Access Permissions",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (permSummary.allEssentialGranted) {
                                if (isArabic) "${permSummary.grantedCount}/${permSummary.totalCount} صلاحيات مفعّلة بالكامل ✓"
                                else "${permSummary.grantedCount}/${permSummary.totalCount} permissions active ✓"
                            } else {
                                val missing = permSummary.totalCount - permSummary.grantedCount
                                if (isArabic) "${permSummary.grantedCount}/${permSummary.totalCount} • يتطلب تفعيل $missing صلاحية"
                                else "${permSummary.grantedCount}/${permSummary.totalCount} • $missing permissions needed"
                            },
                            color = statusColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        item(key = "authorisation_overview_list") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.glassSurface,
                shape = RoundedCornerShape(20.dp),
                onClick = onOpenAccessPermissions
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PermissionPreviewRow(
                        icon = Icons.Default.Sms,
                        title = if (isArabic) "رسائل SMS (بريدي موب)" else "BaridiMob SMS Sync",
                        granted = permSummary.smsGranted,
                        isArabic = isArabic
                    )
                    HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.6.dp)
                    PermissionPreviewRow(
                        icon = Icons.Default.ContactPhone,
                        title = if (isArabic) "جهات الاتصال" else "Contacts Access",
                        granted = permSummary.contactsGranted,
                        isArabic = isArabic
                    )
                    HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.6.dp)
                    PermissionPreviewRow(
                        icon = Icons.Default.NotificationsActive,
                        title = if (isArabic) "الإشعارات" else "Notifications",
                        granted = permSummary.notificationsGranted,
                        isArabic = isArabic
                    )
                    HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.6.dp)
                    PermissionPreviewRow(
                        icon = Icons.Default.SystemUpdate,
                        title = if (isArabic) "تثبيت التحديثات" else "Install App Updates",
                        granted = permSummary.installUnknownAppsAllowed,
                        isArabic = isArabic
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionPreviewRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    isArabic: Boolean
) {
    val colors = LiquidGlassTheme.colors
    val tint = if (granted) colors.adaptiveEmerald else colors.adaptiveAmber
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = if (granted) {
                if (isArabic) "مفعّل" else "Granted"
            } else {
                if (isArabic) "غير مفعّل" else "Needed"
            },
            color = tint,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
