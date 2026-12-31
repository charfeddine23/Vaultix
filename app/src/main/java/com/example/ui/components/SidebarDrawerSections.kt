package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.APP_NAME
import com.example.ui.i18n.APP_VERSION
import com.example.ui.i18n.DEVELOPER_CONTACT_TITLE
import com.example.ui.i18n.DEVELOPER_CONTACT_URL
import com.example.ui.i18n.DEVELOPER_NAME
import com.example.ui.i18n.StringsBundle
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.AdaptiveDimens
import com.example.ui.theme.AdaptiveLayoutInfo
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.solidOver

@Composable
internal fun SidebarDrawerSubPageHost(
    activeSubRoute: String,
    isArabic: Boolean,
    strings: StringsBundle,
    isSignedIn: Boolean,
    drawerSubPageDimens: AdaptiveDimens,
    drawerSubPageLayoutInfo: AdaptiveLayoutInfo,
    onBackFromSettingsSubPage: () -> Unit,
    settingsSubPageContent: @Composable (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val headerSpec = resolveDrawerSettingsHeader(
        route = activeSubRoute,
        isArabic = isArabic,
        strings = strings,
        isSignedIn = isSignedIn
    )
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackFromSettingsSubPage,
                modifier = Modifier.testTag("drawer_settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isArabic) "رجوع" else "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(headerSpec.tint.copy(alpha = 0.16f).solidOver(colors.bgStart)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = headerSpec.icon,
                    contentDescription = null,
                    tint = headerSpec.tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = headerSpec.title,
                color = colors.textPrimary,
                fontFamily = hubDisplayFont(isArabic),
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            )
        }
        HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.8.dp)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            CompositionLocalProvider(
                LocalEdgeFadeOuterPadding provides PaddingValues(0.dp),
                LocalAdaptiveDimens provides drawerSubPageDimens,
                LocalAdaptiveLayoutInfo provides drawerSubPageLayoutInfo
            ) {
                settingsSubPageContent(activeSubRoute)
            }
        }
    }
}

@Composable
internal fun SidebarDrawerBrandHeader(
    isArabic: Boolean,
    accountBadge: String
) {
    AuraHeroSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VaultixLogoContainer(
                size = 48.dp,
                cornerRadius = 15.dp,
                padding = 5.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = APP_NAME,
                    color = Color.White,
                    fontFamily = hubDisplayFont(isArabic),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = accountBadge,
                    color = Color.White.copy(alpha = 0.78f),
                    fontFamily = hubDisplayFont(isArabic),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun SidebarDrawerDeveloperFooter(
    context: Context,
    strings: StringsBundle,
    onOpenDeveloperInfo: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("drawer_developer_card"),
        backgroundColor = colors.glassSurface,
        shape = RoundedCornerShape(18.dp),
        onClick = onOpenDeveloperInfo
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VaultixLogoContainer(
                    size = 42.dp,
                    cornerRadius = 13.dp,
                    padding = 4.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = colors.adaptiveEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = isolateLtr("Developed by: $DEVELOPER_NAME"),
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = isolateLtr("v$APP_VERSION"),
                            color = colors.primaryNeon,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "•",
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${strings.updatedLabel}: ${strings.buildDate}",
                            color = colors.textMuted,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.adaptiveEmerald.copy(alpha = 0.13f).solidOver(colors.glassSurface))
                    .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.42f).solidOver(colors.glassSurface), RoundedCornerShape(12.dp))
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
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("drawer_developer_whatsapp_link"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WhatsAppLogoIcon(
                    tint = colors.adaptiveEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = isolateLtr(DEVELOPER_CONTACT_TITLE),
                    color = colors.adaptiveEmerald,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = colors.adaptiveEmerald,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
