package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidLanguageSegmentedControl
import com.example.ui.components.VaultixLogoContainer
import com.example.ui.components.WebVaultPortalCard
import com.example.ui.components.WhatsAppLogoIcon
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.i18n.APP_NAME
import com.example.ui.i18n.APP_VERSION
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.DEVELOPER_CONTACT_TITLE
import com.example.ui.i18n.DEVELOPER_CONTACT_URL
import com.example.ui.i18n.DEVELOPER_NAME
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.VaultixBrandOrange
import com.example.ui.theme.VaultixBrandOrangeLight
import com.example.ui.theme.solidOver

@Composable
fun SecuritySettingsScreen(
    userSettings: UserSettings,
    onToggleScreenshotProtection: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectAutoLockTimeoutSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current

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
        // 1. No-Screenshot Mode
        item(key = "security_no_screenshot") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("screenshot_protection_setting_row"),
                backgroundColor = colors.glassCard,
                borderColor = if (userSettings.screenshotProtectionEnabled) {
                    colors.adaptiveEmerald.copy(alpha = 0.45f)
                } else {
                    colors.glassBorderSubtle
                },
                shape = RoundedCornerShape(20.dp),
                onClick = { onToggleScreenshotProtection(!userSettings.screenshotProtectionEnabled) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.glassSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (userSettings.screenshotProtectionEnabled) colors.adaptiveEmerald else colors.textMuted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.screenshotProtectionTitle,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (userSettings.screenshotProtectionEnabled) {
                                strings.screenshotProtectionActive
                            } else {
                                strings.screenshotProtectionDisabled
                            },
                            color = if (userSettings.screenshotProtectionEnabled) colors.adaptiveEmerald else colors.textMuted,
                            fontSize = 11.5.sp
                        )
                    }
                    Switch(
                        checked = userSettings.screenshotProtectionEnabled,
                        onCheckedChange = onToggleScreenshotProtection,
                        modifier = Modifier.testTag("screenshot_protection_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (colors.isDark) colors.adaptiveEmerald else Color.White,
                            checkedTrackColor = if (colors.isDark) colors.adaptiveEmerald.copy(alpha = 0.35f) else colors.adaptiveEmerald,
                            uncheckedThumbColor = colors.textMuted,
                            uncheckedTrackColor = colors.glassSurface
                        )
                    )
                }
            }
        }

        // 2. Fingerprint Authentication + Auto-Lock Timeout
        item(key = "security_fingerprint_auth") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("biometric_setting_row"),
                backgroundColor = colors.glassCard,
                borderColor = if (userSettings.biometricEnabled) {
                    colors.primaryNeon.copy(alpha = 0.45f)
                } else {
                    colors.glassBorderSubtle
                },
                shape = RoundedCornerShape(20.dp),
                onClick = { onToggleBiometric(!userSettings.biometricEnabled) }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.glassSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                tint = colors.primaryNeon,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.biometricSettingsTitle,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (userSettings.biometricEnabled) strings.biometricActive else strings.biometricDisabled,
                                color = if (userSettings.biometricEnabled) colors.adaptiveEmerald else colors.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                        Switch(
                            checked = userSettings.biometricEnabled,
                            onCheckedChange = onToggleBiometric,
                            modifier = Modifier.testTag("biometric_auth_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (colors.isDark) colors.primaryNeon else Color.White,
                                checkedTrackColor = if (colors.isDark) colors.primaryNeon.copy(alpha = 0.35f) else colors.primaryNeon,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = colors.glassSurface
                            )
                        )
                    }

                    AnimatedVisibility(visible = userSettings.biometricEnabled) {
                        val timeoutOptions = listOf(
                            0 to (if (isArabic) "فوري" else "Instant"),
                            30 to (if (isArabic) "30 ث" else "30s"),
                            60 to (if (isArabic) "1 د" else "1m"),
                            300 to (if (isArabic) "5 د" else "5m"),
                            -1 to (if (isArabic) "إيقاف" else "Off")
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.glassSurface)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (isArabic) "القفل التلقائي عند الخلفية" else "Auto-Lock Timeout",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                timeoutOptions.forEach { (sec, label) ->
                                    val selected = userSettings.autoLockTimeoutSeconds == sec
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (selected) colors.primaryNeon.copy(alpha = 0.22f).solidOver(colors.glassSurface)
                                                else colors.glassCard
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) colors.primaryNeon else colors.glassBorderSubtle,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onSelectAutoLockTimeoutSeconds(sec) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("auto_lock_option_$sec"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) colors.primaryNeon else colors.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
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
}

@Composable
fun LanguageSettingsScreen(
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current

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
        item(key = "language_selector_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.glassCard,
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.primaryNeon.copy(alpha = 0.16f).solidOver(colors.glassCard)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = colors.primaryNeon,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.appLanguage,
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "اختر لغة العرض واتجاه الواجهة" else "Choose display language & layout direction",
                                color = colors.textMuted,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    LiquidLanguageSegmentedControl(
                        currentLanguage = currentLanguage,
                        onSelectLanguage = onSelectLanguage
                    )

                    LanguageOptionRow(
                        title = "English",
                        subtitle = "Left-to-Right (LTR) interface",
                        selected = currentLanguage != "ar",
                        onClick = { onSelectLanguage("en") },
                        tag = "settings_language_en_option"
                    )

                    LanguageOptionRow(
                        title = "العربية",
                        subtitle = "الواجهة العربية الكاملة",
                        selected = currentLanguage == "ar",
                        onClick = { onSelectLanguage("ar") },
                        tag = "settings_language_ar_option"
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val colors = LiquidGlassTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) colors.primaryNeon.copy(alpha = 0.14f).solidOver(colors.glassCard)
                else colors.glassSurface
            )
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                color = if (selected) colors.primaryNeon.copy(alpha = 0.65f).solidOver(colors.glassCard) else colors.glassBorderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (selected) colors.primaryNeon else colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontSize = 11.5.sp
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = colors.primaryNeon,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun DeveloperSettingsScreen(
    onBeforeExternalFlow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current
    val context = LocalContext.current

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
        item(key = "developer_info_card") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("developer_settings_card"),
                backgroundColor = colors.glassCard,
                borderColor = colors.adaptiveEmerald.copy(alpha = 0.42f),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VaultixLogoContainer(
                        size = 72.dp,
                        cornerRadius = 22.dp,
                        padding = 6.dp
                    )

                    Text(
                        text = APP_NAME,
                        color = if (colors.isDark) VaultixBrandOrange else VaultixBrandOrangeLight,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        text = isolateLtr("Developed by: $DEVELOPER_NAME"),
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "${isolateLtr("v$APP_VERSION")} • ${strings.updatedLabel}: ${strings.buildDate}",
                        color = colors.textMuted,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassCard))
                            .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.45f).solidOver(colors.glassCard), RoundedCornerShape(16.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(DEVELOPER_CONTACT_URL)
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("developer_whatsapp_link_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.adaptiveEmerald.copy(alpha = 0.18f).solidOver(colors.glassCard)),
                            contentAlignment = Alignment.Center
                        ) {
                            WhatsAppLogoIcon(
                                tint = colors.adaptiveEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = isolateLtr(DEVELOPER_CONTACT_TITLE),
                            color = colors.adaptiveEmerald,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = if (isArabic) "فتح الرابط" else "Open link",
                            tint = colors.adaptiveEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item(key = "developer_web_portal_card") {
            WebVaultPortalCard(
                isArabic = isArabic,
                onBeforeExternalFlow = onBeforeExternalFlow
            )
        }
    }
}
