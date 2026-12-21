package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.StringsBundle
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver

internal fun drawerSettingsRouteDepth(route: String?): Int = when (route) {
    null -> 0
    "settings_backups_restore",
    "access_permissions",
    "theme_engine",
    "liquid_glass_demo" -> 2
    else -> 1
}

internal data class DrawerSettingsHeaderSpec(
    val title: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
internal fun resolveDrawerSettingsHeader(
    route: String,
    isArabic: Boolean,
    strings: StringsBundle,
    isSignedIn: Boolean
): DrawerSettingsHeaderSpec {
    val colors = LiquidGlassTheme.colors
    return when (route) {
        "settings_account" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "الحساب والسحابة" else "Account & Cloud",
            icon = Icons.Default.ManageAccounts,
            tint = if (isSignedIn) colors.adaptiveEmerald else colors.primaryNeon
        )
        "settings_backups_restore" -> DrawerSettingsHeaderSpec(
            title = strings.backupDriveTitle,
            icon = Icons.Default.CloudUpload,
            tint = colors.adaptiveCyan
        )
        "settings_authorisation" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "التراخيص (Authorisation)" else "Authorisation",
            icon = Icons.Default.AdminPanelSettings,
            tint = colors.adaptiveAmber
        )
        "access_permissions" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "صلاحيات الوصول" else "Access Permissions",
            icon = Icons.Default.AdminPanelSettings,
            tint = colors.adaptiveAmber
        )
        "settings_appearance" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "المظهر (Appearance)" else "Appearance",
            icon = Icons.Default.Palette,
            tint = colors.secondaryNeon
        )
        "theme_engine" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "محرك الثيمات" else "Theme Engine",
            icon = Icons.Default.Palette,
            tint = colors.secondaryNeon
        )
        "liquid_glass_demo" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "مختبر الزجاج السائل" else "Liquid Glass Lab",
            icon = Icons.Default.BlurOn,
            tint = colors.adaptiveCyan
        )
        "settings_security" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "الأمان (Security)" else "Security",
            icon = Icons.Default.Shield,
            tint = colors.adaptiveEmerald
        )
        "settings_language" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "اللغة (Language)" else "Language",
            icon = Icons.Default.Translate,
            tint = colors.adaptiveCyan
        )
        "settings_web_version" -> DrawerSettingsHeaderSpec(
            title = "Web Version",
            icon = Icons.Default.Language,
            tint = colors.adaptiveCyan
        )
        "settings_developer" -> DrawerSettingsHeaderSpec(
            title = if (isArabic) "المطور" else "Developer",
            icon = Icons.Default.Person,
            tint = colors.adaptiveEmerald
        )
        "settings_developer_console" -> DrawerSettingsHeaderSpec(
            title = "The Developer Console",
            icon = Icons.Default.BugReport,
            tint = colors.adaptiveEmerald
        )
        else -> DrawerSettingsHeaderSpec(
            title = strings.settingsTitle,
            icon = Icons.Default.ManageAccounts,
            tint = colors.primaryNeon
        )
    }
}

@Composable
internal fun DrawerCategoryButton(
    icon: ImageVector,
    title: String,
    iconTint: Color,
    isSelected: Boolean,
    testTag: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val cardBg = if (isSelected) {
        colors.primaryNeon.copy(alpha = 0.16f).solidOver(colors.glassCard)
    } else {
        colors.glassCard.copy(alpha = 1f)
    }
    val cardBorderColor = if (isSelected) {
        colors.primaryNeon.copy(alpha = 0.55f).solidOver(cardBg)
    } else {
        colors.glassBorderSubtle.solidOver(cardBg)
    }
    val isArabic = AppStrings.current is ArabicStrings
    val font = hubDisplayFont(isArabic)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(
                width = if (isSelected) 1.1.dp else 0.9.dp,
                color = cardBorderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f).solidOver(cardBg)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = if (isSelected) colors.primaryNeon else colors.textPrimary,
            fontFamily = font,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.adaptiveEmerald.copy(alpha = 0.18f).solidOver(cardBg))
                    .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.55f).solidOver(cardBg), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeText,
                    color = colors.adaptiveEmerald,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = if (isSelected) colors.primaryNeon else colors.textMuted,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
internal fun DrawerNavItem(
    icon: ImageVector,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    iconTint: Color = LiquidGlassTheme.colors.primaryNeon,
    badgeCount: Int = 0
) {
    val colors = LiquidGlassTheme.colors
    val itemBg = if (isSelected) {
        colors.primaryNeon.copy(alpha = 0.18f).solidOver(colors.bgCenter)
    } else {
        colors.bgCenter.copy(alpha = 1f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(itemBg)
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 1.dp,
                        color = colors.primaryNeon.copy(alpha = 0.48f).solidOver(itemBg),
                        shape = RoundedCornerShape(14.dp)
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) colors.primaryNeon else iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = if (isSelected) colors.primaryNeon else colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.adaptiveRose)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = colors.adaptiveRose.contrastInk(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
