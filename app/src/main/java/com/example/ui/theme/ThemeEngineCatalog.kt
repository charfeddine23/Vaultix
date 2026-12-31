package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class ThemeCategory(val labelEn: String, val labelAr: String) {
    ALL("All", "الكل"),
    CLASSIC("Core", "الأساسية"),
    LUXURY("Luxury", "فاخر وداكن"),
    NEON_CYBER("Neon & Cyber", "نيون ومستقبلي"),
    GLASS_METAL("Glass & Metal", "زجاج ومعدن"),
    MINIMAL_WARM("Minimal & Warm", "بسيط ودافئ")
}

@Immutable
data class AppThemeSpec(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val taglineEn: String,
    val taglineAr: String,
    val category: ThemeCategory,
    val surfaceEffect: ThemeSurfaceEffect,
    val isExistingClassic: Boolean = false,
    val darkColors: LiquidGlassColors,
    val lightColors: LiquidGlassColors
) {
    fun colors(isDark: Boolean): LiquidGlassColors = if (isDark) darkColors else lightColors
}

internal fun darkPalette(
    id: String,
    bgStart: Long,
    bgCenter: Long,
    bgEnd: Long,
    glassSurface: Long,
    glassCard: Long,
    dialogBg: Long,
    border: Long,
    borderSubtle: Long,
    primary: Long,
    secondary: Long,
    textPrimary: Long = 0xFFF8FAFC,
    textSecondary: Long = 0xFF94A3B8,
    textMuted: Long = 0xFF64748B,
    success: Long = 0xFF10B981,
    warning: Long = 0xFFF59E0B,
    error: Long = 0xFFF43F5E,
    effect: ThemeSurfaceEffect = ThemeSurfaceEffect.AURORA_GLASS
): LiquidGlassColors = LiquidGlassColors(
    isDark = true,
    designStyle = id,
    bgStart = Color(bgStart),
    bgCenter = Color(bgCenter),
    bgEnd = Color(bgEnd),
    glassSurface = Color(glassSurface),
    glassCard = Color(glassCard),
    dialogBackground = Color(dialogBg),
    glassBorder = Color(border),
    glassBorderSubtle = Color(borderSubtle),
    primaryNeon = Color(primary),
    secondaryNeon = Color(secondary),
    textPrimary = Color(textPrimary),
    textSecondary = Color(textSecondary),
    textMuted = Color(textMuted),
    successColor = Color(success),
    warningColor = Color(warning),
    errorColor = Color(error),
    glassHighlightBrush = Brush.linearGradient(
        colors = listOf(Color(0x55FFFFFF), Color(0x14FFFFFF), Color(0x00FFFFFF))
    ),
    surfaceEffect = effect
)

internal fun lightPalette(
    id: String,
    bgStart: Long,
    bgCenter: Long,
    bgEnd: Long,
    glassSurface: Long = 0xF5EEF3FA,
    glassCard: Long = 0xFAFFFFFF,
    dialogBg: Long = 0xFCFFFFFF,
    border: Long,
    borderSubtle: Long,
    primary: Long,
    secondary: Long,
    textPrimary: Long = 0xFF0F172A,
    textSecondary: Long = 0xFF334155,
    textMuted: Long = 0xFF64748B,
    success: Long = 0xFF047857,
    warning: Long = 0xFFB45309,
    error: Long = 0xFFBE123C,
    effect: ThemeSurfaceEffect = ThemeSurfaceEffect.AURORA_GLASS
): LiquidGlassColors = LiquidGlassColors(
    isDark = false,
    designStyle = id,
    bgStart = Color(bgStart),
    bgCenter = Color(bgCenter),
    bgEnd = Color(bgEnd),
    glassSurface = Color(glassSurface),
    glassCard = Color(glassCard),
    dialogBackground = Color(dialogBg),
    glassBorder = Color(border),
    glassBorderSubtle = Color(borderSubtle),
    primaryNeon = Color(primary),
    secondaryNeon = Color(secondary),
    textPrimary = Color(textPrimary),
    textSecondary = Color(textSecondary),
    textMuted = Color(textMuted),
    successColor = Color(success),
    warningColor = Color(warning),
    errorColor = Color(error),
    glassHighlightBrush = Brush.linearGradient(
        colors = listOf(Color(0x55FFFFFF), Color(0x14FFFFFF), Color(0x00FFFFFF))
    ),
    surfaceEffect = effect
)

object ThemeEngineCatalog {

    val allThemes: List<AppThemeSpec> = listOf(
        // 0: Aura Royal Indigo (Unified Default Signature Identity)
        AppThemeSpec(
            id = "AURA_FINTECH",
            nameEn = "Aura Royal Indigo",
            nameAr = "أورا النيلي الملكي",
            taglineEn = "Royal indigo hero gradients paired with pure porcelain sheets",
            taglineAr = "تدرجات نيلية ملكية متناسقة مع صفحات بيضاء نقية ووضع ليلي عميق",
            category = ThemeCategory.CLASSIC,
            surfaceEffect = ThemeSurfaceEffect.MINIMAL_FLAT,
            isExistingClassic = true,
            darkColors = darkPalette(
                id = "AURA_FINTECH",
                bgStart = 0xFF0A0D1A, bgCenter = 0xFF0E1122, bgEnd = 0xFF090B16,
                glassSurface = 0xFF171B30, glassCard = 0xFF13162A, dialogBg = 0xFF111424,
                border = 0x667C5CFF, borderSubtle = 0xFF232842,
                primary = 0xFF9E82FF, secondary = 0xFF5D34FF,
                textPrimary = 0xFFF8FAFC, textSecondary = 0xFFCBD5E1, textMuted = 0xFF94A3B8,
                success = 0xFF10B981, warning = 0xFFF59E0B, error = 0xFFF43F5E,
                effect = ThemeSurfaceEffect.MINIMAL_FLAT
            ),
            lightColors = lightPalette(
                id = "AURA_FINTECH",
                bgStart = 0xFFF6F7FB, bgCenter = 0xFFF2F4F9, bgEnd = 0xFFECEFF7,
                glassSurface = 0xFFF3F4F8, glassCard = 0xFFFFFFFF, dialogBg = 0xFFFFFFFF,
                border = 0xFFE2E6F0, borderSubtle = 0xFFECEFF6,
                primary = 0xFF471BE0, secondary = 0xFF3914CC,
                textPrimary = 0xFF11131D, textSecondary = 0xFF4B5563, textMuted = 0xFF6B7280,
                success = 0xFF059669, warning = 0xFFB45309, error = 0xFFDC2626,
                effect = ThemeSurfaceEffect.MINIMAL_FLAT
            )
        ),
        // 1-2: Existing Classic Themes
        AppThemeSpec(
            id = "LIQUID_GLASS",
            nameEn = "Liquid Glass",
            nameAr = "الزجاج السائل",
            taglineEn = "Translucent aurora glass & royal indigo luminous glow",
            taglineAr = "زجاج شفاف متوهج مع هالة نيلية ملكية",
            category = ThemeCategory.CLASSIC,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            isExistingClassic = true,
            darkColors = DarkLiquidGlassColors,
            lightColors = LightLiquidGlassColors
        ),
        AppThemeSpec(
            id = "NEUMORPHISM",
            nameEn = "Neumorphism",
            nameAr = "النيومورفيزم",
            taglineEn = "Tactile soft-extruded surfaces & dual bevel shadows",
            taglineAr = "أسطح مجسمة ناعمة بظلال ثلاثية الأبعاد",
            category = ThemeCategory.CLASSIC,
            surfaceEffect = ThemeSurfaceEffect.NEUMORPHIC,
            isExistingClassic = true,
            darkColors = DarkNeumorphicColors,
            lightColors = LightNeumorphicColors
        ),

        // 30 New Signature Themes
        AppThemeSpec(
            id = "DARK_LUXURY",
            nameEn = "Dark Luxury",
            nameAr = "الفخامة الداكنة",
            taglineEn = "Obsidian satin paired with burnished 24K gold",
            taglineAr = "أسود مخملي فخم مع لمسات الذهب الخالص",
            category = ThemeCategory.LUXURY,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "DARK_LUXURY",
                bgStart = 0xFF0A0908, bgCenter = 0xFF14110E, bgEnd = 0xFF080706,
                glassSurface = 0xF517130F, glassCard = 0xED1E1812, dialogBg = 0xFA17130E,
                border = 0x77D4AF37, borderSubtle = 0x38D4AF37,
                primary = 0xFFE5C158, secondary = 0xFFC59B27,
                textPrimary = 0xFFFAF6EE, textSecondary = 0xFFD6CBB8, textMuted = 0xFF9E917C
            ),
            lightColors = lightPalette(
                id = "DARK_LUXURY",
                bgStart = 0xFFFCF9F4, bgCenter = 0xFFF5EFE3, bgEnd = 0xFFECE2CE,
                glassSurface = 0xF5F3EDE1, glassCard = 0xFAFFFDF9, dialogBg = 0xFCFFFFFF,
                border = 0x66B08A2E, borderSubtle = 0x42C2A56B,
                primary = 0xFF926612, secondary = 0xFF6B4E0E,
                textPrimary = 0xFF1C1710, textSecondary = 0xFF4D4132, textMuted = 0xFF7A6C58
            )
        ),
        AppThemeSpec(
            id = "NEO_GLASSMORPHISM",
            nameEn = "Neo-Glassmorphism",
            nameAr = "الزجاج الحديث",
            taglineEn = "Crisp crystal layers with electric iris & sky frost",
            taglineAr = "طبقات زجاجية حديثة بتوهج أزرق وبنفسجي",
            category = ThemeCategory.GLASS_METAL,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "NEO_GLASSMORPHISM",
                bgStart = 0xFF0C1226, bgCenter = 0xFF151C3B, bgEnd = 0xFF0B1022,
                glassSurface = 0xE81B254B, glassCard = 0xDC222D5C, dialogBg = 0xF7161E3D,
                border = 0x70A5B4FC, borderSubtle = 0x3A818CF8,
                primary = 0xFF67E8F9, secondary = 0xFFA78BFA
            ),
            lightColors = lightPalette(
                id = "NEO_GLASSMORPHISM",
                bgStart = 0xFFF4F6FF, bgCenter = 0xFFEBEEFE, bgEnd = 0xFFE3EBFF,
                glassSurface = 0xF4EDF0FE, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x666366F1, borderSubtle = 0x3D818CF8,
                primary = 0xFF4338CA, secondary = 0xFF0369A1
            )
        ),
        AppThemeSpec(
            id = "CYBERPUNK_NEON",
            nameEn = "Cyberpunk Neon",
            nameAr = "النيوبنك المستقبلي",
            taglineEn = "High-voltage magenta, cyan & electric night grid",
            taglineAr = "تباين نيون مستقبلي بالماجينتا والسماوي المشع",
            category = ThemeCategory.NEON_CYBER,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "CYBERPUNK_NEON",
                bgStart = 0xFF090414, bgCenter = 0xFF160729, bgEnd = 0xFF060C1F,
                glassSurface = 0xF0170B2B, glassCard = 0xE820103D, dialogBg = 0xFA140926,
                border = 0x88FF2A85, borderSubtle = 0x4400F0FF,
                primary = 0xFF00F0FF, secondary = 0xFFFF2A85,
                textPrimary = 0xFFFDF4FF, textSecondary = 0xFFE2B8FF, textMuted = 0xFF9F75B8,
                success = 0xFF00FFA3, warning = 0xFFFCEE09, error = 0xFFFF2A6D
            ),
            lightColors = lightPalette(
                id = "CYBERPUNK_NEON",
                bgStart = 0xFFF8F4FC, bgCenter = 0xFFF1F7FD, bgEnd = 0xFFFAEFF7,
                glassSurface = 0xF4F3EEF8, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x66BE185D, borderSubtle = 0x380369A1,
                primary = 0xFFBE185D, secondary = 0xFF0369A1,
                textPrimary = 0xFF1A0B2E, textSecondary = 0xFF4A2B66, textMuted = 0xFF6E5385
            )
        ),
        AppThemeSpec(
            id = "MINIMALIST_MONOCHROME",
            nameEn = "Minimalist Monochrome",
            nameAr = "الأحادي البسيط",
            taglineEn = "Pure grayscale balance with crisp typographic poise",
            taglineAr = "توازن أحادي نقي بتدرجات الرمادي والأبيض",
            category = ThemeCategory.MINIMAL_WARM,
            surfaceEffect = ThemeSurfaceEffect.MINIMAL_FLAT,
            darkColors = darkPalette(
                id = "MINIMALIST_MONOCHROME",
                bgStart = 0xFF0D0D0D, bgCenter = 0xFF141414, bgEnd = 0xFF0A0A0A,
                glassSurface = 0xF51A1A1A, glassCard = 0xF0222222, dialogBg = 0xFA181818,
                border = 0x55FFFFFF, borderSubtle = 0x26FFFFFF,
                primary = 0xFFF5F5F5, secondary = 0xFFA3A3A3,
                textPrimary = 0xFFFAFAFA, textSecondary = 0xFFB5B5B5, textMuted = 0xFF7A7A7A
            ),
            lightColors = lightPalette(
                id = "MINIMALIST_MONOCHROME",
                bgStart = 0xFFF6F6F7, bgCenter = 0xFFEFEFF1, bgEnd = 0xFFE8E8EC,
                glassSurface = 0xF5F0F0F2, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x44171717, borderSubtle = 0x26525252,
                primary = 0xFF171717, secondary = 0xFF404040,
                textPrimary = 0xFF111111, textSecondary = 0xFF3F3F46, textMuted = 0xFF6B7280
            )
        ),
        AppThemeSpec(
            id = "EMERALD_OPULENCE",
            nameEn = "Emerald Opulence",
            nameAr = "الزمرد الفاخر",
            taglineEn = "Deep imperial malachite velvet & gilded mint sheen",
            taglineAr = "زمرد ملكي عميق مع بريق ذهبي وأخضر فخم",
            category = ThemeCategory.LUXURY,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "EMERALD_OPULENCE",
                bgStart = 0xFF041410, bgCenter = 0xFF07231C, bgEnd = 0xFF03100D,
                glassSurface = 0xF20A2920, glassCard = 0xEB0E362B, dialogBg = 0xFA08211A,
                border = 0x6634D399, borderSubtle = 0x33D4AF37,
                primary = 0xFF34D399, secondary = 0xFFEAB308,
                textPrimary = 0xFFECFDF5, textSecondary = 0xFFA7F3D0, textMuted = 0xFF6EE7B7
            ),
            lightColors = lightPalette(
                id = "EMERALD_OPULENCE",
                bgStart = 0xFFF4FBF8, bgCenter = 0xFFE8F6EF, bgEnd = 0xFFDDF0E7,
                glassSurface = 0xF5EAF4EF, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x66047857, borderSubtle = 0x38059669,
                primary = 0xFF047857, secondary = 0xFFB45309,
                textPrimary = 0xFF062C22, textSecondary = 0xFF1E4D3F, textMuted = 0xFF477265
            )
        ),
        AppThemeSpec(
            id = "CHAMPAGNE_GOLD",
            nameEn = "Champagne Gold",
            nameAr = "الذهب الشمباني",
            taglineEn = "Warm rose-gold luster on espresso & ivory silk",
            taglineAr = "بريق الذهب الشمباني الدافئ على خلفية حريرية",
            category = ThemeCategory.LUXURY,
            surfaceEffect = ThemeSurfaceEffect.METALLIC_SHEEN,
            darkColors = darkPalette(
                id = "CHAMPAGNE_GOLD",
                bgStart = 0xFF15110E, bgCenter = 0xFF211A14, bgEnd = 0xFF120E0B,
                glassSurface = 0xF2241D17, glassCard = 0xEA2E251D, dialogBg = 0xFA1E1813,
                border = 0x70F3D5A5, borderSubtle = 0x35E6C28A,
                primary = 0xFFF3D5A5, secondary = 0xFFD4A373,
                textPrimary = 0xFFFFFBF4, textSecondary = 0xFFEADBC8, textMuted = 0xFFAC9B86
            ),
            lightColors = lightPalette(
                id = "CHAMPAGNE_GOLD",
                bgStart = 0xFFFDF9F3, bgCenter = 0xFFF6EFE2, bgEnd = 0xFFEFE4D0,
                glassSurface = 0xF5F5EDE0, glassCard = 0xFAFFFEFB, dialogBg = 0xFCFFFFFF,
                border = 0x66B08444, borderSubtle = 0x3CC8A46C,
                primary = 0xFF8A5D24, secondary = 0xFFB45309,
                textPrimary = 0xFF2B2115, textSecondary = 0xFF574632, textMuted = 0xFF7D6B53
            )
        ),
        AppThemeSpec(
            id = "OLED_MIDNIGHT",
            nameEn = "OLED Midnight",
            nameAr = "منتصف الليل الداكن",
            taglineEn = "True #000000 AMOLED void with laser cobalt rim",
            taglineAr = "أسود أموليد حقيقي موفر للطاقة بإضاءة زرقاء",
            category = ThemeCategory.LUXURY,
            surfaceEffect = ThemeSurfaceEffect.MINIMAL_FLAT,
            darkColors = darkPalette(
                id = "OLED_MIDNIGHT",
                bgStart = 0xFF000000, bgCenter = 0xFF000000, bgEnd = 0xFF020409,
                glassSurface = 0xFF0B0E14, glassCard = 0xFF111622, dialogBg = 0xFF0D111A,
                border = 0x6038BDF8, borderSubtle = 0x2E38BDF8,
                primary = 0xFF38BDF8, secondary = 0xFF818CF8,
                textPrimary = 0xFFFFFFFF, textSecondary = 0xFFA5B4CE, textMuted = 0xFF64748B
            ),
            lightColors = lightPalette(
                id = "OLED_MIDNIGHT",
                bgStart = 0xFFF4F7FC, bgCenter = 0xFFEAF0FA, bgEnd = 0xFFE1EAF7,
                glassSurface = 0xF5EDF2FA, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x660369A1, borderSubtle = 0x3864748B,
                primary = 0xFF0369A1, secondary = 0xFF4338CA
            )
        ),
        AppThemeSpec(
            id = "ROYAL_VELVET",
            nameEn = "Royal Velvet",
            nameAr = "القطيفة الملكية",
            taglineEn = "Imperial indigo-violet plush with gold accents",
            taglineAr = "أزرق ملكي مخملي مع أرجواني فاخر ولمعان ذهبي",
            category = ThemeCategory.LUXURY,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "ROYAL_VELVET",
                bgStart = 0xFF0F0A24, bgCenter = 0xFF1B1240, bgEnd = 0xFF120A2A,
                glassSurface = 0xF21E1542, glassCard = 0xEA281B57, dialogBg = 0xFA191138,
                border = 0x68C084FC, borderSubtle = 0x34FBBF24,
                primary = 0xFFC084FC, secondary = 0xFFFBBF24,
                textPrimary = 0xFFFAF5FF, textSecondary = 0xFFD8B4FE, textMuted = 0xFF9F7AEA
            ),
            lightColors = lightPalette(
                id = "ROYAL_VELVET",
                bgStart = 0xFFF7F5FD, bgCenter = 0xFFEEEBFA, bgEnd = 0xFFE6E0F7,
                glassSurface = 0xF5EFEBF9, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x666D28D9, borderSubtle = 0x3C8B5CF6,
                primary = 0xFF5B21B6, secondary = 0xFFB45309,
                textPrimary = 0xFF1E103C, textSecondary = 0xFF442F6E, textMuted = 0xFF6A5291
            )
        ),
        AppThemeSpec(
            id = "TITANIUM_METAL",
            nameEn = "Titanium Metal",
            nameAr = "التيتانيوم المعدني",
            taglineEn = "Precision aerospace grade 5 brushed alloy finish",
            taglineAr = "مظهر معدن التيتانيوم المصقول بدقة عالية",
            category = ThemeCategory.GLASS_METAL,
            surfaceEffect = ThemeSurfaceEffect.METALLIC_SHEEN,
            darkColors = darkPalette(
                id = "TITANIUM_METAL",
                bgStart = 0xFF16191E, bgCenter = 0xFF21262D, bgEnd = 0xFF13161B,
                glassSurface = 0xF2242931, glassCard = 0xEC2B313B, dialogBg = 0xFA1E232A,
                border = 0x66B0BAC9, borderSubtle = 0x338B949E,
                primary = 0xFFD0D7DE, secondary = 0xFF79C0FF,
                textPrimary = 0xFFF0F6FC, textSecondary = 0xFFB1BAC4, textMuted = 0xFF7D8590
            ),
            lightColors = lightPalette(
                id = "TITANIUM_METAL",
                bgStart = 0xFFEDF0F4, bgCenter = 0xFFE3E7ED, bgEnd = 0xFFD8DFE7,
                glassSurface = 0xF5EAEFF5, glassCard = 0xFAFCFDFF, dialogBg = 0xFCFFFFFF,
                border = 0x5557606A, borderSubtle = 0x358B949E,
                primary = 0xFF1F2328, secondary = 0xFF0969DA,
                textPrimary = 0xFF1F2328, textSecondary = 0xFF374151, textMuted = 0xFF57606A
            )
        ),
        AppThemeSpec(
            id = "ROSE_QUARTZ_SLATE",
            nameEn = "Rose Quartz & Slate",
            nameAr = "الكوارتز الوردي والرمادي",
            taglineEn = "Blush mineral rose softened against cool slate",
            taglineAr = "تناغم الكوارتز الوردي الرقيق مع الرمادي الهادئ",
            category = ThemeCategory.MINIMAL_WARM,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "ROSE_QUARTZ_SLATE",
                bgStart = 0xFF161822, bgCenter = 0xFF21202E, bgEnd = 0xFF151620,
                glassSurface = 0xF2242333, glassCard = 0xEB2D2B3E, dialogBg = 0xFA1F1E2C,
                border = 0x66F9A8D4, borderSubtle = 0x3494A3B8,
                primary = 0xFFF9A8D4, secondary = 0xFF94A3B8,
                textPrimary = 0xFFFDF2F8, textSecondary = 0xFFE2D4DE, textMuted = 0xFF9CA3AF
            ),
            lightColors = lightPalette(
                id = "ROSE_QUARTZ_SLATE",
                bgStart = 0xFFFDF5F8, bgCenter = 0xFFF5EEF2, bgEnd = 0xFFECEEF3,
                glassSurface = 0xF5F4EDF1, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x5CBE185D, borderSubtle = 0x3894A3B8,
                primary = 0xFF9D174D, secondary = 0xFF334155,
                textPrimary = 0xFF1E293B, textSecondary = 0xFF334155, textMuted = 0xFF64748B
            )
        ),
        AppThemeSpec(
            id = "CYBER_ORGANIC",
            nameEn = "Cyber Organic",
            nameAr = "الطبيعي السيبراني",
            taglineEn = "Botanical forest moss infused with acid lime synth",
            taglineAr = "مزيج حيوي بين الطبيعة الخضراء والنبض السيبراني",
            category = ThemeCategory.NEON_CYBER,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "CYBER_ORGANIC",
                bgStart = 0xFF07150F, bgCenter = 0xFF0E2419, bgEnd = 0xFF09140E,
                glassSurface = 0xF010281C, glassCard = 0xE8163625, dialogBg = 0xFA0E2217,
                border = 0x7084CC16, borderSubtle = 0x362DD4BF,
                primary = 0xFFA3E635, secondary = 0xFF2DD4BF,
                textPrimary = 0xFFF7FEE7, textSecondary = 0xFFBEF264, textMuted = 0xFF65A30D
            ),
            lightColors = lightPalette(
                id = "CYBER_ORGANIC",
                bgStart = 0xFFF5FAF0, bgCenter = 0xFFEBF5E3, bgEnd = 0xFFE2EFE7,
                glassSurface = 0xF5ECF3E8, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x5C4D7C0F, borderSubtle = 0x380F766E,
                primary = 0xFF3F6212, secondary = 0xFF0F766E,
                textPrimary = 0xFF13260C, textSecondary = 0xFF365314, textMuted = 0xFF536F32
            )
        ),
        AppThemeSpec(
            id = "SUNSET_GRADIENT",
            nameEn = "Sunset Gradient",
            nameAr = "تدرجات غروب الشمس",
            taglineEn = "Dusk coral horizon melting into golden tangerine",
            taglineAr = "تدرجات الغروب الدافئة من المرجاني إلى الذهبي",
            category = ThemeCategory.MINIMAL_WARM,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "SUNSET_GRADIENT",
                bgStart = 0xFF1F0D1D, bgCenter = 0xFF2E1420, bgEnd = 0xFF1C1018,
                glassSurface = 0xEE2B1626, glassCard = 0xE5391C2B, dialogBg = 0xFA261221,
                border = 0x77FB923C, borderSubtle = 0x3DF43F5E,
                primary = 0xFFFB923C, secondary = 0xFFF43F5E,
                textPrimary = 0xFFFFF7ED, textSecondary = 0xFFFED7AA, textMuted = 0xFFC28E85
            ),
            lightColors = lightPalette(
                id = "SUNSET_GRADIENT",
                bgStart = 0xFFFFF8F2, bgCenter = 0xFFFAEEE4, bgEnd = 0xFFF6E9EE,
                glassSurface = 0xF5F8EFE9, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x5CC2410C, borderSubtle = 0x3CBE123C,
                primary = 0xFFC2410C, secondary = 0xFFBE123C,
                textPrimary = 0xFF2B120C, textSecondary = 0xFF6C2912, textMuted = 0xFF874E40
            )
        ),
        AppThemeSpec(
            id = "DEEP_AMETHYST",
            nameEn = "Deep Amethyst",
            nameAr = "الجمشت العضوي",
            taglineEn = "Translucent geode violet crystal & orchid radiance",
            taglineAr = "بلورات الجمشت العميق مع وهج بنفسجي فاخر",
            category = ThemeCategory.LUXURY,
            surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
            darkColors = darkPalette(
                id = "DEEP_AMETHYST",
                bgStart = 0xFF13091F, bgCenter = 0xFF221036, bgEnd = 0xFF11081C,
                glassSurface = 0xF2231238, glassCard = 0xEB2D1747, dialogBg = 0xFA1D0E30,
                border = 0x70D946EF, borderSubtle = 0x38A855F7,
                primary = 0xFFE879F9, secondary = 0xFFA855F7,
                textPrimary = 0xFFFDF4FF, textSecondary = 0xFFF0ABFC, textMuted = 0xFFA876B8
            ),
            lightColors = lightPalette(
                id = "DEEP_AMETHYST",
                bgStart = 0xFFFAF6FC, bgCenter = 0xFFF2EAF8, bgEnd = 0xFFEDE2F5,
                glassSurface = 0xF5F1EAF8, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
                border = 0x5C86198F, borderSubtle = 0x387E22CE,
                primary = 0xFF86198F, secondary = 0xFF6D28D9,
                textPrimary = 0xFF270B33, textSecondary = 0xFF4C1D72, textMuted = 0xFF734896
            )
        ),
        AppThemeSpec(
            id = "NEO_BRUTALIST_LUXURY",
            nameEn = "Neo-Brutalist Luxury",
            nameAr = "البروتاليزم المطور",
            taglineEn = "Architectural raw stone framed with bold saffron ink",
            taglineAr = "تصميم معماري حاد بحدود واضحة ولمسات فاخرة",
            category = ThemeCategory.LUXURY,
            surfaceEffect = ThemeSurfaceEffect.BRUTALIST_LUXURY,
            darkColors = darkPalette(
                id = "NEO_BRUTALIST_LUXURY",
                bgStart = 0xFF111111, bgCenter = 0xFF181818, bgEnd = 0xFF101010,
                glassSurface = 0xFF1E1E1E, glassCard = 0xFF252525, dialogBg = 0xFF1D1D1D,
                border = 0xFFFACC15, borderSubtle = 0x80FACC15,
                primary = 0xFFFACC15, secondary = 0xFFFB7185,
                textPrimary = 0xFFFAFAFA, textSecondary = 0xFFD4D4D8, textMuted = 0xFF9CA3AF,
                effect = ThemeSurfaceEffect.BRUTALIST_LUXURY
            ),
            lightColors = lightPalette(
                id = "NEO_BRUTALIST_LUXURY",
                bgStart = 0xFFF6F2E9, bgCenter = 0xFFEEE8DA, bgEnd = 0xFFE6DEC9,
                glassSurface = 0xFFF2ECE0, glassCard = 0xFFFFFDF9, dialogBg = 0xFFFFFFFF,
                border = 0xFF18181B, borderSubtle = 0x7718181B,
                primary = 0xFFB45309, secondary = 0xFF18181B,
                textPrimary = 0xFF111111, textSecondary = 0xFF3F3F46, textMuted = 0xFF6B6B73,
                effect = ThemeSurfaceEffect.BRUTALIST_LUXURY
            )
        )
    ) + extendedAppThemeSpecs

    private val themesById: Map<String, AppThemeSpec> = allThemes.associateBy { it.id }

    fun findById(designStyle: String): AppThemeSpec {
        return themesById[designStyle] ?: allThemes.first()
    }

    fun resolveColors(designStyle: String, isDark: Boolean): LiquidGlassColors {
        return findById(designStyle).colors(isDark)
    }
}
