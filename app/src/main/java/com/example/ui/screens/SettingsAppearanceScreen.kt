package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSettings
import com.example.ui.components.AppearanceLivePreviewCard
import com.example.ui.components.AppearanceMotionAndPrivacySection
import com.example.ui.components.AppearanceOptionCatalog
import com.example.ui.components.AppearanceSectionHeader
import com.example.ui.components.AppearanceSegmentedCard
import com.example.ui.components.AppearanceToggleItemRow
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidThemeSegmentedControl
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.ThemeEngineCatalog
import com.example.ui.theme.solidOver

@Composable
fun AppearanceSettingsScreen(
    userSettings: UserSettings,
    onToggleLiquidGlassLab: (Boolean) -> Unit = {},
    onToggleBreathingGlow: (Boolean) -> Unit,
    onOpenThemeEngine: () -> Unit,
    onOpenLiquidGlassDemo: () -> Unit = {},
    onSelectThemeMode: (String) -> Unit,
    onToggleAmoledBlack: (Boolean) -> Unit = {},
    onSelectGlassIntensity: (String) -> Unit = {},
    onSelectCornerStyle: (String) -> Unit = {},
    onSelectFontStyle: (String) -> Unit = {},
    onToggleTabularNumbers: (Boolean) -> Unit = {},
    onSelectLayoutDensity: (String) -> Unit = {},
    onToggleReduceMotion: (Boolean) -> Unit = {},
    onTogglePowerSaving: (Boolean) -> Unit = {},
    onToggleHapticFeedback: (Boolean) -> Unit = {},
    onToggleStealthOnLaunch: (Boolean) -> Unit = {},
    onResetAppearanceDefaults: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current

    val activeThemeSpec = ThemeEngineCatalog.findById(userSettings.designStyle)
    val activeThemeName = if (isArabic) activeThemeSpec.nameAr else activeThemeSpec.nameEn

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = dimens.screenPaddingH),
        contentPadding = edgeFadeVerticalContentPadding(
            extraTop = 8.dp,
            extraBottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Live Interactive Preview Card
        item(key = "appearance_live_preview") {
            AppearanceLivePreviewCard(
                userSettings = userSettings,
                isArabic = isArabic
            )
        }

        // 1. Liquid Glass Lab Activation Toggle + Quick Calibration Access
        item(key = "appearance_liquid_glass_lab") {
            val labOn = userSettings.liquidGlassLabEnabled
            val labAccent = if (labOn) colors.adaptiveCyan else colors.secondaryNeon
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("liquid_glass_lab_setting_row"),
                backgroundColor = colors.glassCard,
                borderColor = if (labOn) colors.adaptiveCyan.copy(alpha = 0.72f) else colors.glassBorderSubtle,
                shape = RoundedCornerShape(22.dp),
                isHero = labOn,
                onClick = { onToggleLiquidGlassLab(!labOn) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            labAccent.copy(alpha = 0.30f).solidOver(colors.glassCard),
                                            colors.primaryNeon.copy(alpha = 0.22f).solidOver(colors.glassCard)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BlurOn,
                                contentDescription = if (isArabic) "تفعيل مختبر الزجاج السائل" else "Activate Liquid Glass Lab",
                                tint = labAccent,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "تفعيل Liquid Glass Lab" else "Liquid Glass Lab",
                                    color = colors.textPrimary,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(labAccent.copy(alpha = 0.18f).solidOver(colors.glassCard))
                                        .border(1.dp, labAccent.copy(alpha = 0.55f).solidOver(colors.glassCard), CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (labOn) {
                                            if (isArabic) "مفعّل" else "ACTIVE"
                                        } else {
                                            "AGSL"
                                        },
                                        color = labAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isArabic) {
                                    if (labOn) {
                                        "مؤثرات AGSL للانكسار والضبابية ولمعان الحواف مفعّلة في كامل التطبيق"
                                    } else {
                                        "تفعيل نظام الزجاج السائل الحقيقي ومعايرة الانكسار والضبابية على كامل التطبيق"
                                    }
                                } else {
                                    if (labOn) {
                                        "Real-time AGSL refraction, dispersion & specular optics active app-wide"
                                    } else {
                                        "Enable live AGSL refraction, backdrop blur & specular optics across the app"
                                    }
                                },
                                color = if (labOn) labAccent else colors.textMuted,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = labOn,
                            onCheckedChange = onToggleLiquidGlassLab,
                            modifier = Modifier.testTag("liquid_glass_lab_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = if (colors.isDark) colors.adaptiveCyan else Color.White,
                                checkedTrackColor = if (colors.isDark) colors.adaptiveCyan.copy(alpha = 0.35f) else colors.adaptiveCyan,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = colors.glassSurface
                            )
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(labAccent.copy(alpha = if (colors.isDark) 0.14f else 0.10f).solidOver(colors.glassCard))
                            .border(
                                width = 1.dp,
                                color = labAccent.copy(alpha = if (labOn) 0.45f else 0.28f).solidOver(colors.glassCard),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = labAccent),
                                onClick = onOpenLiquidGlassDemo
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("open_liquid_glass_lab_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = labAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isArabic) {
                                    "فتح المختبر ومعايرة العدسة (AGSL)"
                                } else {
                                    "Open Lab & Calibrate Optics (AGSL)"
                                },
                                color = colors.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = labAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 1b. Power Saving Mode Card
        item(key = "appearance_power_saving_mode") {
            val powerOn = userSettings.powerSavingModeEnabled
            val powerAccent = if (powerOn) colors.adaptiveEmerald else colors.adaptiveAmber
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("power_saving_setting_row"),
                backgroundColor = if (powerOn) {
                    powerAccent.copy(alpha = 0.11f).solidOver(colors.glassCard)
                } else {
                    colors.glassCard
                },
                borderColor = if (powerOn) powerAccent.copy(alpha = 0.68f) else colors.glassBorderSubtle,
                shape = RoundedCornerShape(22.dp),
                onClick = { onTogglePowerSaving(!powerOn) }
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(powerAccent.copy(alpha = 0.18f).solidOver(colors.glassCard)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatterySaver,
                            contentDescription = if (isArabic) "وضع توفير الطاقة" else "Power Saving Mode",
                            tint = powerAccent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) "توفير الطاقة" else "Power Saving Mode",
                                color = colors.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(powerAccent.copy(alpha = 0.18f).solidOver(colors.glassCard))
                                    .border(1.dp, powerAccent.copy(alpha = 0.55f).solidOver(colors.glassCard), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (powerOn) {
                                        if (isArabic) "مفعّل" else "ON"
                                    } else {
                                        if (isArabic) "بطارية" else "ECO"
                                    },
                                    color = powerAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isArabic) {
                                "يلغي جميع الرسوميات اللانهائية، والتمويه والزجاج السائل، وحساس الهز، ومؤقتات تحديث الأسعار التلقائية"
                            } else {
                                "Disables all continuous animations, backdrop blur & shaders, shake sensor, and automatic price polling"
                            },
                            color = if (powerOn) powerAccent else colors.textMuted,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = powerOn,
                        onCheckedChange = onTogglePowerSaving,
                        modifier = Modifier.testTag("power_saving_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = if (colors.isDark) powerAccent else Color.White,
                            checkedTrackColor = if (colors.isDark) powerAccent.copy(alpha = 0.35f) else powerAccent,
                            uncheckedThumbColor = colors.textMuted,
                            uncheckedTrackColor = colors.glassSurface
                        )
                    )
                }
            }
        }

        // 2. Theme Engine & Mode (+ AMOLED Pure Black)
        item(key = "appearance_theme_section") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppearanceSectionHeader(
                    title = if (isArabic) "الثيم والألوان" else "Theme & Colors"
                )
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_theme_engine_button"),
                    backgroundColor = colors.glassCard,
                    borderColor = colors.primaryNeon.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(20.dp),
                    onClick = onOpenThemeEngine
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            colors.primaryNeon.copy(alpha = 0.28f).solidOver(colors.glassCard),
                                            colors.secondaryNeon.copy(alpha = 0.24f).solidOver(colors.glassCard)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = if (isArabic) "محرك الثيمات" else "Theme Engine",
                                tint = colors.primaryNeon,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "محرك الثيمات (Theme Engine)" else "Theme Engine",
                                color = colors.textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) {
                                    "$activeThemeName • ${ThemeEngineCatalog.allThemes.size} ثيماً"
                                } else {
                                    "$activeThemeName • ${ThemeEngineCatalog.allThemes.size} themes"
                                },
                                color = colors.primaryNeon,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(colors.primaryNeon)
                            )
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(colors.secondaryNeon)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.glassCard,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.themeMode,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LiquidThemeSegmentedControl(
                            currentThemeMode = userSettings.themeMode,
                            onSelectThemeMode = onSelectThemeMode
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = colors.glassBorderSubtle.copy(alpha = 0.55f))
                        Spacer(modifier = Modifier.height(8.dp))
                        AppearanceToggleItemRow(
                            title = if (isArabic) "وضع AMOLED الأسود المطلق" else "Pure Black AMOLED",
                            subtitle = if (isArabic) {
                                "خلفية سوداء نقية #000000 في الوضع الداكن لشاشات OLED وتوفير البطارية"
                            } else {
                                "True #000000 pitch-black canvas in dark mode for OLED displays"
                            },
                            icon = AppearanceOptionCatalog.surfaceIcons.getValue("AMOLED"),
                            checked = userSettings.amoledBlackEnabled,
                            onCheckedChange = onToggleAmoledBlack,
                            testTag = "amoled_black_switch",
                            badgeText = if (!colors.isDark) (if (isArabic) "في الداكن فقط" else "Dark only") else null
                        )
                    }
                }
            }
        }

        // 3. Glass Transparency & Corner Style
        item(key = "appearance_surfaces_section") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppearanceSectionHeader(
                    title = if (isArabic) "الزجاجية والزوايا" else "Glass & Corners"
                )
                AppearanceSegmentedCard(
                    title = if (isArabic) "شفافية البطاقات الزجاجية" else "Glass Transparency",
                    subtitle = if (isArabic) {
                        "التحكم في كثافة الضبابية ووضوح البطاقات والأسطح"
                    } else {
                        "Control surface opacity and card contrast across screens"
                    },
                    icon = AppearanceOptionCatalog.surfaceIcons.getValue("GLASS"),
                    options = AppearanceOptionCatalog.glassIntensityOptions,
                    selectedId = userSettings.glassIntensity,
                    isArabic = isArabic,
                    onSelect = onSelectGlassIntensity,
                    testTagPrefix = "glass_intensity"
                )
                AppearanceSegmentedCard(
                    title = if (isArabic) "انحناء وزوايا البطاقات" else "Card Corner Style",
                    subtitle = if (isArabic) {
                        "تغيير شكل الحواف من حادة إلى مستديرة أو دائرية"
                    } else {
                        "Customize card & button corner curvature across the app"
                    },
                    icon = AppearanceOptionCatalog.surfaceIcons.getValue("CORNER"),
                    options = AppearanceOptionCatalog.cornerStyleOptions,
                    selectedId = userSettings.cornerStyle,
                    isArabic = isArabic,
                    onSelect = onSelectCornerStyle,
                    testTagPrefix = "corner_style"
                )
            }
        }

        // 4. Typography, Tabular Numbers & Layout Density
        item(key = "appearance_typography_section") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppearanceSectionHeader(
                    title = if (isArabic) "الخطوط وكثافة العرض" else "Typography & Density"
                )
                AppearanceSegmentedCard(
                    title = if (isArabic) "نمط خط التطبيق" else "Font Family",
                    subtitle = if (isArabic) {
                        "اختر أسلوب الخط المناسب للقراءة والأرقام"
                    } else {
                        "Pick your preferred typeface for headings and balances"
                    },
                    icon = AppearanceOptionCatalog.surfaceIcons.getValue("FONT"),
                    options = AppearanceOptionCatalog.fontStyleOptions(isArabic),
                    selectedId = userSettings.fontStylePreference,
                    isArabic = isArabic,
                    onSelect = onSelectFontStyle,
                    testTagPrefix = "font_style",
                    extraBottomContent = {
                        AppearanceToggleItemRow(
                            title = if (isArabic) "أرقام متساوية العرض (Tabular)" else "Tabular Numbers (0-9)",
                            subtitle = if (isArabic) {
                                "محاذاة الأرقام المالية في القوائم والجداول بدقة احترافية"
                            } else {
                                "Align financial digits cleanly in lists, cards, and charts"
                            },
                            icon = AppearanceOptionCatalog.surfaceIcons.getValue("TABULAR"),
                            checked = userSettings.tabularNumbersEnabled,
                            onCheckedChange = onToggleTabularNumbers,
                            testTag = "tabular_numbers_switch",
                            badgeText = "123,450"
                        )
                    }
                )
                AppearanceSegmentedCard(
                    title = if (isArabic) "كثافة العرض وحجم النصوص" else "Layout Density & Scale",
                    subtitle = if (isArabic) {
                        "تخصيص المسافات الداخلية وحجم النصوص حسب راحتك"
                    } else {
                        "Adjust card spacing and text scale for compactness or clarity"
                    },
                    icon = AppearanceOptionCatalog.surfaceIcons.getValue("DENSITY"),
                    options = AppearanceOptionCatalog.layoutDensityOptions,
                    selectedId = userSettings.layoutDensity,
                    isArabic = isArabic,
                    onSelect = onSelectLayoutDensity,
                    testTagPrefix = "layout_density"
                )
            }
        }

        // 5. Motion, Haptics & Visual Privacy on Launch
        item(key = "appearance_motion_privacy") {
            AppearanceMotionAndPrivacySection(
                userSettings = userSettings,
                isArabic = isArabic,
                breathingGlowTitle = strings.breathingGlowTitle,
                breathingGlowSubtitle = if (userSettings.breathingGlowEnabled) {
                    strings.breathingGlowActive
                } else {
                    strings.breathingGlowDisabled
                },
                onToggleBreathingGlow = onToggleBreathingGlow,
                onToggleReduceMotion = onToggleReduceMotion,
                onToggleHapticFeedback = onToggleHapticFeedback,
                onToggleStealthOnLaunch = onToggleStealthOnLaunch
            )
        }

        // 6. Reset Appearance Defaults
        item(key = "appearance_reset_defaults") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_appearance_defaults_button"),
                backgroundColor = colors.glassSurface,
                borderColor = colors.glassBorderSubtle,
                shape = RoundedCornerShape(18.dp),
                breathingGlow = false,
                onClick = onResetAppearanceDefaults
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isArabic) "إعادة ضبط إعدادات المظهر للافتراضي" else "Reset Appearance to Defaults",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
