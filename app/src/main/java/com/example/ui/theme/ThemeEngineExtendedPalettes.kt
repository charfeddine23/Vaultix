package com.example.ui.theme

internal val extendedAppThemeSpecs: List<AppThemeSpec> = listOf(
    AppThemeSpec(
        id = "LIQUID_METAL",
        nameEn = "Liquid Metal",
        nameAr = "المعدن السائل",
        taglineEn = "Molten mercury chrome reflections & specular sheen",
        taglineAr = "انسيابية الكروم السائل والانعكاسات المعدنية",
        category = ThemeCategory.GLASS_METAL,
        surfaceEffect = ThemeSurfaceEffect.METALLIC_SHEEN,
        darkColors = darkPalette(
            id = "LIQUID_METAL",
            bgStart = 0xFF10141B, bgCenter = 0xFF1D2430, bgEnd = 0xFF0E1218,
            glassSurface = 0xF21E2532, glassCard = 0xEC262F3F, dialogBg = 0xFA1A202B,
            border = 0x80E2E8F0, borderSubtle = 0x3D94A3B8,
            primary = 0xFFE2E8F0, secondary = 0xFF38BDF8,
            textPrimary = 0xFFF8FAFC, textSecondary = 0xFFCBD5E1, textMuted = 0xFF8896AA
        ),
        lightColors = lightPalette(
            id = "LIQUID_METAL",
            bgStart = 0xFFECF0F6, bgCenter = 0xFFE1E7F0, bgEnd = 0xFFD6DFEB,
            glassSurface = 0xF5E9EEF5, glassCard = 0xFAFCFDFF, dialogBg = 0xFCFFFFFF,
            border = 0x5C64748B, borderSubtle = 0x3894A3B8,
            primary = 0xFF334155, secondary = 0xFF0369A1
        )
    ),
    AppThemeSpec(
        id = "FROSTED_GLASS",
        nameEn = "Frosted Glass",
        nameAr = "الزجاج المصنفر",
        taglineEn = "Arctic glacier mist with soft diffused ice highlights",
        taglineAr = "زجاج جليدي مصنفر بإضاءة قطبية ناعمة",
        category = ThemeCategory.GLASS_METAL,
        surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
        darkColors = darkPalette(
            id = "FROSTED_GLASS",
            bgStart = 0xFF0C1824, bgCenter = 0xFF15293B, bgEnd = 0xFF0D1B28,
            glassSurface = 0xDC1C354C, glassCard = 0xD223415C, dialogBg = 0xF515293B,
            border = 0x77BAE6FD, borderSubtle = 0x3D7DD3FC,
            primary = 0xFFBAE6FD, secondary = 0xFF7DD3FC,
            textPrimary = 0xFFF0F9FF, textSecondary = 0xFFBAE6FD, textMuted = 0xFF7FA6C4
        ),
        lightColors = lightPalette(
            id = "FROSTED_GLASS",
            bgStart = 0xFFF4F9FE, bgCenter = 0xFFE9F3FB, bgEnd = 0xFFDFECF8,
            glassSurface = 0xF2EBF3FA, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x660369A1, borderSubtle = 0x3D64748B,
            primary = 0xFF0369A1, secondary = 0xFF1D4ED8
        )
    ),
    AppThemeSpec(
        id = "PLATINUM_MINIMAL",
        nameEn = "Platinum Minimal",
        nameAr = "البلاتيني البسيط",
        taglineEn = "Refined silver platinum poise with cerulean whisper",
        taglineAr = "بساطة البلاتين الراقي بلمسات فضية صافية",
        category = ThemeCategory.MINIMAL_WARM,
        surfaceEffect = ThemeSurfaceEffect.MINIMAL_FLAT,
        darkColors = darkPalette(
            id = "PLATINUM_MINIMAL",
            bgStart = 0xFF121417, bgCenter = 0xFF1A1D22, bgEnd = 0xFF101215,
            glassSurface = 0xF51E2228, glassCard = 0xF0252A31, dialogBg = 0xFA191C21,
            border = 0x55CBD5E1, borderSubtle = 0x2A94A3B8,
            primary = 0xFFE5E7EB, secondary = 0xFF60A5FA
        ),
        lightColors = lightPalette(
            id = "PLATINUM_MINIMAL",
            bgStart = 0xFFF7F9FC, bgCenter = 0xFFEFF3F8, bgEnd = 0xFFE6ECF3,
            glassSurface = 0xF5EEF2F7, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x5594A3B8, borderSubtle = 0x35CBD5E1,
            primary = 0xFF334155, secondary = 0xFF1D4ED8
        )
    ),
    AppThemeSpec(
        id = "COSMIC_NEBULA",
        nameEn = "Cosmic Nebula",
        nameAr = "السديم الكوني",
        taglineEn = "Deep space violet dust & starlight aurora bloom",
        taglineAr = "أعماق الفضاء الكوني بألوان السديم والنجوم",
        category = ThemeCategory.NEON_CYBER,
        surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
        darkColors = darkPalette(
            id = "COSMIC_NEBULA",
            bgStart = 0xFF07051A, bgCenter = 0xFF140C36, bgEnd = 0xFF09122E,
            glassSurface = 0xED151038, glassCard = 0xE51E164D, dialogBg = 0xFA120C2E,
            border = 0x70A78BFA, borderSubtle = 0x3D38BDF8,
            primary = 0xFF38BDF8, secondary = 0xFFF472B6,
            textPrimary = 0xFFF5F3FF, textSecondary = 0xFFC4B5FD, textMuted = 0xFF8B7EC8
        ),
        lightColors = lightPalette(
            id = "COSMIC_NEBULA",
            bgStart = 0xFFF6F4FE, bgCenter = 0xFFEDEAF9, bgEnd = 0xFFE5EEFB,
            glassSurface = 0xF5EFEBF8, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x5C5B21B6, borderSubtle = 0x381D4ED8,
            primary = 0xFF5B21B6, secondary = 0xFFBE185D
        )
    ),
    AppThemeSpec(
        id = "RETRO_NOIR",
        nameEn = "Retro Noir",
        nameAr = "النوير الكلاسيكي",
        taglineEn = "1950s cinema grain with warm amber spotlight",
        taglineAr = "كلاسيكية أفلام النوير بإضاءة عنبرية دافئة",
        category = ThemeCategory.LUXURY,
        surfaceEffect = ThemeSurfaceEffect.RETRO_NOIR,
        darkColors = darkPalette(
            id = "RETRO_NOIR",
            bgStart = 0xFF0C0B09, bgCenter = 0xFF171410, bgEnd = 0xFF0A0908,
            glassSurface = 0xF51A1713, glassCard = 0xF0221E18, dialogBg = 0xFA171410,
            border = 0x60D97706, borderSubtle = 0x30A8A29E,
            primary = 0xFFF59E0B, secondary = 0xFFD6D3D1,
            textPrimary = 0xFFF5F0E6, textSecondary = 0xFFD6CFC2, textMuted = 0xFF8C8477,
            effect = ThemeSurfaceEffect.RETRO_NOIR
        ),
        lightColors = lightPalette(
            id = "RETRO_NOIR",
            bgStart = 0xFFF4F1E8, bgCenter = 0xFFEAE3D5, bgEnd = 0xFFE0D7C5,
            glassSurface = 0xF5EFEAE0, glassCard = 0xFAFCF9F2, dialogBg = 0xFCFFFDF8,
            border = 0x5C78350F, borderSubtle = 0x3878716C,
            primary = 0xFF92400E, secondary = 0xFF44403C,
            textPrimary = 0xFF1C1917, textSecondary = 0xFF44403C, textMuted = 0xFF6B6560,
            effect = ThemeSurfaceEffect.RETRO_NOIR
        )
    ),
    AppThemeSpec(
        id = "WARM_EARTHY_TONES",
        nameEn = "Warm Earthy Tones",
        nameAr = "درجات الأرض الدافئة",
        taglineEn = "Terracotta clay, roasted cedar & olive sage",
        taglineAr = "درجات الطين الدافئ والخشب والزيتون الطبيعي",
        category = ThemeCategory.MINIMAL_WARM,
        surfaceEffect = ThemeSurfaceEffect.MINIMAL_FLAT,
        darkColors = darkPalette(
            id = "WARM_EARTHY_TONES",
            bgStart = 0xFF18110D, bgCenter = 0xFF261A14, bgEnd = 0xFF16100C,
            glassSurface = 0xF2291D16, glassCard = 0xEC33241C, dialogBg = 0xFA221712,
            border = 0x68E07A5F, borderSubtle = 0x3581B29A,
            primary = 0xFFE07A5F, secondary = 0xFF81B29A,
            textPrimary = 0xFFFAF3EB, textSecondary = 0xFFE5D2C1, textMuted = 0xFFA68F7E
        ),
        lightColors = lightPalette(
            id = "WARM_EARTHY_TONES",
            bgStart = 0xFFFAF5EE, bgCenter = 0xFFF3E9DE, bgEnd = 0xFFEBE0D4,
            glassSurface = 0xF5F3EAE1, glassCard = 0xFAFFFCF8, dialogBg = 0xFCFFFFFF,
            border = 0x5CB44C32, borderSubtle = 0x382E5C4E,
            primary = 0xFFB44C32, secondary = 0xFF2E5C4E,
            textPrimary = 0xFF2A1C15, textSecondary = 0xFF543D31, textMuted = 0xFF7A6355
        )
    ),
    AppThemeSpec(
        id = "CYBER_METALLIC",
        nameEn = "Cyber Metallic",
        nameAr = "المعدني السيبراني",
        taglineEn = "Gunmetal armor edges charged with electric teal",
        taglineAr = "معدن سيبراني صلب مع إضاءة فيروزية عالية التقنية",
        category = ThemeCategory.GLASS_METAL,
        surfaceEffect = ThemeSurfaceEffect.METALLIC_SHEEN,
        darkColors = darkPalette(
            id = "CYBER_METALLIC",
            bgStart = 0xFF0E131A, bgCenter = 0xFF18212C, bgEnd = 0xFF0B1016,
            glassSurface = 0xF21B2531, glassCard = 0xEC222E3D, dialogBg = 0xFA161F2A,
            border = 0x772DD4BF, borderSubtle = 0x3894A3B8,
            primary = 0xFF2DD4BF, secondary = 0xFF60A5FA
        ),
        lightColors = lightPalette(
            id = "CYBER_METALLIC",
            bgStart = 0xFFECF2F6, bgCenter = 0xFFE1EAF0, bgEnd = 0xFFD6E2EA,
            glassSurface = 0xF5EAEFF4, glassCard = 0xFAFCFDFF, dialogBg = 0xFCFFFFFF,
            border = 0x5C0F766E, borderSubtle = 0x3864748B,
            primary = 0xFF0F766E, secondary = 0xFF1D4ED8
        )
    ),
    AppThemeSpec(
        id = "DEEP_BURGUNDY",
        nameEn = "Deep Burgundy",
        nameAr = "العنابي العميق",
        taglineEn = "Rich Bordeaux crimson blended with antique brass",
        taglineAr = "عنابي فاخر عميق متناغم مع لمسات النحاس الدافئة",
        category = ThemeCategory.LUXURY,
        surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
        darkColors = darkPalette(
            id = "DEEP_BURGUNDY",
            bgStart = 0xFF18070C, bgCenter = 0xFF2B0C16, bgEnd = 0xFF14050A,
            glassSurface = 0xF22B0E18, glassCard = 0xEC381320, dialogBg = 0xFA230B13,
            border = 0x70FB7185, borderSubtle = 0x38F59E0B,
            primary = 0xFFFB7185, secondary = 0xFFFBBF24,
            textPrimary = 0xFFFFF1F2, textSecondary = 0xFFFECDD3, textMuted = 0xFFB87E8B
        ),
        lightColors = lightPalette(
            id = "DEEP_BURGUNDY",
            bgStart = 0xFFFDF5F6, bgCenter = 0xFFF6EAEC, bgEnd = 0xFFF0DFE3,
            glassSurface = 0xF5F5EAEB, glassCard = 0xFAFFFAFB, dialogBg = 0xFCFFFFFF,
            border = 0x5C881337, borderSubtle = 0x3CBE123C,
            primary = 0xFF881337, secondary = 0xFFB45309,
            textPrimary = 0xFF2F0814, textSecondary = 0xFF5C1C2E, textMuted = 0xFF844658
        )
    ),
    AppThemeSpec(
        id = "NEON_BLUEPRINT",
        nameEn = "Neon Blueprint",
        nameAr = "المخطط الازرق النيوني",
        taglineEn = "CAD architectural draft grid glowing in cobalt cyan",
        taglineAr = "مخطط هندسي تقني يتوهج بخطوط أزرق نيوني",
        category = ThemeCategory.NEON_CYBER,
        surfaceEffect = ThemeSurfaceEffect.BLUEPRINT_GRID,
        darkColors = darkPalette(
            id = "NEON_BLUEPRINT",
            bgStart = 0xFF04142E, bgCenter = 0xFF07214A, bgEnd = 0xFF031126,
            glassSurface = 0xEB09244D, glassCard = 0xE50C2D5E, dialogBg = 0xFA071D3D,
            border = 0x8000E5FF, borderSubtle = 0x4538BDF8,
            primary = 0xFF00E5FF, secondary = 0xFF60A5FA,
            textPrimary = 0xFFECF8FF, textSecondary = 0xFFBAE6FD, textMuted = 0xFF6796C4,
            effect = ThemeSurfaceEffect.BLUEPRINT_GRID
        ),
        lightColors = lightPalette(
            id = "NEON_BLUEPRINT",
            bgStart = 0xFFF2F7FE, bgCenter = 0xFFE7F0FC, bgEnd = 0xFFDDE9FA,
            glassSurface = 0xF5ECF2FA, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x660369A1, borderSubtle = 0x3D1D4ED8,
            primary = 0xFF0369A1, secondary = 0xFF1D4ED8,
            effect = ThemeSurfaceEffect.BLUEPRINT_GRID
        )
    ),
    AppThemeSpec(
        id = "SOFT_PASTELS",
        nameEn = "Soft Pastels",
        nameAr = "الباستيل الناعم",
        taglineEn = "Dreamy lavender, mint cloud & peach macaron tones",
        taglineAr = "ألوان باستيل هادئة من اللافندر والنعناع الناعم",
        category = ThemeCategory.MINIMAL_WARM,
        surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
        darkColors = darkPalette(
            id = "SOFT_PASTELS",
            bgStart = 0xFF181726, bgCenter = 0xFF212034, bgEnd = 0xFF171A26,
            glassSurface = 0xEE242338, glassCard = 0xE82D2B42, dialogBg = 0xFA201F32,
            border = 0x66C4B5FD, borderSubtle = 0x3899F6E4,
            primary = 0xFFC4B5FD, secondary = 0xFF99F6E4,
            textPrimary = 0xFFFDFBFF, textSecondary = 0xFFDDD6FE, textMuted = 0xFFA39DC4
        ),
        lightColors = lightPalette(
            id = "SOFT_PASTELS",
            bgStart = 0xFFFAF7FD, bgCenter = 0xFFF1F9F6, bgEnd = 0xFFFBF3F4,
            glassSurface = 0xF5F2F1F8, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x5C6D28D9, borderSubtle = 0x380F766E,
            primary = 0xFF6D28D9, secondary = 0xFF0F766E,
            textPrimary = 0xFF1F1D36, textSecondary = 0xFF423E61, textMuted = 0xFF676385
        )
    ),
    AppThemeSpec(
        id = "INDUSTRIAL_STEEL",
        nameEn = "Industrial Steel",
        nameAr = "الفولاذ الصناعي",
        taglineEn = "Forged iron chassis highlighted with hazard amber",
        taglineAr = "فولاذ صناعي صلب مع لمسات تحذير برتقالية أنيقة",
        category = ThemeCategory.GLASS_METAL,
        surfaceEffect = ThemeSurfaceEffect.METALLIC_SHEEN,
        darkColors = darkPalette(
            id = "INDUSTRIAL_STEEL",
            bgStart = 0xFF141618, bgCenter = 0xFF1E2226, bgEnd = 0xFF121417,
            glassSurface = 0xF522262B, glassCard = 0xF02B3036, dialogBg = 0xFA1C2024,
            border = 0x689CA3AF, borderSubtle = 0x38F97316,
            primary = 0xFFF97316, secondary = 0xFF9CA3AF,
            textPrimary = 0xFFF3F4F6, textSecondary = 0xFFD1D5DB, textMuted = 0xFF9CA3AF
        ),
        lightColors = lightPalette(
            id = "INDUSTRIAL_STEEL",
            bgStart = 0xFFEDF0F2, bgCenter = 0xFFE3E6EA, bgEnd = 0xFFD9DEE4,
            glassSurface = 0xF5EAECEF, glassCard = 0xFAFCFDFF, dialogBg = 0xFCFFFFFF,
            border = 0x5C4B5563, borderSubtle = 0x38C2410C,
            primary = 0xFFC2410C, secondary = 0xFF374151
        )
    ),
    AppThemeSpec(
        id = "HOLOGRAPHIC_HOLOGRAM",
        nameEn = "Holographic Hologram",
        nameAr = "الهولوغرافي المضيء",
        taglineEn = "Iridescent spectral prism shimmer across glass facets",
        taglineAr = "انعكاسات طيفية هولوغرافية مضيئة متعددة الألوان",
        category = ThemeCategory.NEON_CYBER,
        surfaceEffect = ThemeSurfaceEffect.HOLOGRAPHIC_PRISM,
        darkColors = darkPalette(
            id = "HOLOGRAPHIC_HOLOGRAM",
            bgStart = 0xFF0A1024, bgCenter = 0xFF191338, bgEnd = 0xFF091E2A,
            glassSurface = 0xE8161C3B, glassCard = 0xDE1E244A, dialogBg = 0xF7131833,
            border = 0x8067E8F9, borderSubtle = 0x45F472B6,
            primary = 0xFF5EEAD4, secondary = 0xFFF472B6,
            textPrimary = 0xFFF8FAFC, textSecondary = 0xFFBAE6FD, textMuted = 0xFF94A3D8,
            effect = ThemeSurfaceEffect.HOLOGRAPHIC_PRISM
        ),
        lightColors = lightPalette(
            id = "HOLOGRAPHIC_HOLOGRAM",
            bgStart = 0xFFF3FAFC, bgCenter = 0xFFF4F1FC, bgEnd = 0xFFFCF2F7,
            glassSurface = 0xF4F0F2FA, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x5C0369A1, borderSubtle = 0x38BE185D,
            primary = 0xFF0369A1, secondary = 0xFFBE185D,
            effect = ThemeSurfaceEffect.HOLOGRAPHIC_PRISM
        )
    ),
    AppThemeSpec(
        id = "OBSIDIAN_BLACK",
        nameEn = "Obsidian Black",
        nameAr = "الأسود البركاني",
        taglineEn = "Volcanic glass jet black with molten ember core",
        taglineAr = "أسود بركاني حاد مع توهج الجمر البرتقالي",
        category = ThemeCategory.LUXURY,
        surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
        darkColors = darkPalette(
            id = "OBSIDIAN_BLACK",
            bgStart = 0xFF050506, bgCenter = 0xFF0C0B0D, bgEnd = 0xFF040405,
            glassSurface = 0xF5111013, glassCard = 0xF018161A, dialogBg = 0xFA0E0D10,
            border = 0x68FF5722, borderSubtle = 0x3052525B,
            primary = 0xFFFF6D3A, secondary = 0xFFFFAB40,
            textPrimary = 0xFFFAFAFA, textSecondary = 0xFFD4D4D8, textMuted = 0xFF71717A
        ),
        lightColors = lightPalette(
            id = "OBSIDIAN_BLACK",
            bgStart = 0xFFF4F4F6, bgCenter = 0xFFE8E8EC, bgEnd = 0xFFDCDCE2,
            glassSurface = 0xF5ECECF0, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x5CC2410C, borderSubtle = 0x3552525B,
            primary = 0xFFC2410C, secondary = 0xFF27272A
        )
    ),
    AppThemeSpec(
        id = "DUAL_TONE_CONTRAST",
        nameEn = "Dual-Tone Contrast",
        nameAr = "التباين الثنائي",
        taglineEn = "High-clarity electric cobalt versus crisp coral",
        taglineAr = "تباين ثنائي جريء بين الأزرق النابض والمرجاني",
        category = ThemeCategory.MINIMAL_WARM,
        surfaceEffect = ThemeSurfaceEffect.MINIMAL_FLAT,
        darkColors = darkPalette(
            id = "DUAL_TONE_CONTRAST",
            bgStart = 0xFF090E1A, bgCenter = 0xFF10182E, bgEnd = 0xFF0B1120,
            glassSurface = 0xF5131E38, glassCard = 0xF0192747, dialogBg = 0xFA10192E,
            border = 0x703B82F6, borderSubtle = 0x45FB7185,
            primary = 0xFF3B82F6, secondary = 0xFFFB7185
        ),
        lightColors = lightPalette(
            id = "DUAL_TONE_CONTRAST",
            bgStart = 0xFFF6F8FC, bgCenter = 0xFFEEF3FB, bgEnd = 0xFFFAEEF0,
            glassSurface = 0xF5EFF2F8, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x661D4ED8, borderSubtle = 0x3CBE123C,
            primary = 0xFF1D4ED8, secondary = 0xFFBE123C
        )
    ),
    AppThemeSpec(
        id = "BIO_LUMINESCENT",
        nameEn = "Bio-Luminescent",
        nameAr = "الإضاءة الحيوية",
        taglineEn = "Abyssal ocean trench pulsing with aqua bioluminescence",
        taglineAr = "إضاءة بحرية حيوية بألوان الفيروزي والزمرد المشع",
        category = ThemeCategory.NEON_CYBER,
        surfaceEffect = ThemeSurfaceEffect.AURORA_GLASS,
        darkColors = darkPalette(
            id = "BIO_LUMINESCENT",
            bgStart = 0xFF020C14, bgCenter = 0xFF031D29, bgEnd = 0xFF021118,
            glassSurface = 0xF0052230, glassCard = 0xE8072D3E, dialogBg = 0xFA041B26,
            border = 0x7700FFCC, borderSubtle = 0x3D00B4D8,
            primary = 0xFF00FFCC, secondary = 0xFF38BDF8,
            textPrimary = 0xFFECFEFF, textSecondary = 0xFFA5F3FC, textMuted = 0xFF5EA8B8
        ),
        lightColors = lightPalette(
            id = "BIO_LUMINESCENT",
            bgStart = 0xFFF2FBFC, bgCenter = 0xFFE7F6F5, bgEnd = 0xFFDEF1EC,
            glassSurface = 0xF5EBF5F3, glassCard = 0xFAFFFFFF, dialogBg = 0xFCFFFFFF,
            border = 0x5C0F766E, borderSubtle = 0x380369A1,
            primary = 0xFF0F766E, secondary = 0xFF0369A1
        )
    ),
    AppThemeSpec(
        id = "MODERN_SWISS",
        nameEn = "Modern Swiss",
        nameAr = "السويسري الحديث",
        taglineEn = "Clean International Typographic grid & Swiss vermilion",
        taglineAr = "المدرسة السويسرية الحديثة بدقة ونقاء أحمر سويسري",
        category = ThemeCategory.MINIMAL_WARM,
        surfaceEffect = ThemeSurfaceEffect.MINIMAL_FLAT,
        darkColors = darkPalette(
            id = "MODERN_SWISS",
            bgStart = 0xFF101113, bgCenter = 0xFF17181B, bgEnd = 0xFF101113,
            glassSurface = 0xFF1C1D21, glassCard = 0xFF23252A, dialogBg = 0xFF1A1B1F,
            border = 0x77EF4444, borderSubtle = 0x35FFFFFF,
            primary = 0xFFEF4444, secondary = 0xFFF8FAFC,
            textPrimary = 0xFFFFFFFF, textSecondary = 0xFFD1D5DB, textMuted = 0xFF9CA3AF
        ),
        lightColors = lightPalette(
            id = "MODERN_SWISS",
            bgStart = 0xFFFAF9F7, bgCenter = 0xFFF2F1EE, bgEnd = 0xFFEAE8E3,
            glassSurface = 0xF5F0EFEA, glassCard = 0xFFFFFFFF, dialogBg = 0xFFFFFFFF,
            border = 0x5CBE123C, borderSubtle = 0x3318181B,
            primary = 0xFFBE123C, secondary = 0xFF111111,
            textPrimary = 0xFF111111, textSecondary = 0xFF333333, textMuted = 0xFF666666
        )
    )
)
