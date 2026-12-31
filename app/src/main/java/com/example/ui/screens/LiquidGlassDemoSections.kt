package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme

internal data class DemoColorfulTile(
    val titleEn: String,
    val titleAr: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val amount: String,
    val gradientColors: List<Color>
)

internal val demoShowcaseTiles = listOf(
    DemoColorfulTile(
        titleEn = "Aurora Reserve Vault",
        titleAr = "خزنة أورورا الاحتياطية",
        subtitleEn = "High-contrast backdrop for optical refraction",
        subtitleAr = "خلفية عالية التباين لاختبار انكسار الزجاج",
        amount = "+245,000 DZD",
        gradientColors = listOf(Color(0xFF0EA5E9), Color(0xFF6366F1), Color(0xFFEC4899))
    ),
    DemoColorfulTile(
        titleEn = "Emerald Savings Pulse",
        titleAr = "نبض الادخار الزمردي",
        subtitleEn = "Scroll beneath the floating glass card above",
        subtitleAr = "مرر هذه البطاقات تحت البطاقة الزجاجية العائمة",
        amount = "+88,500 DZD",
        gradientColors = listOf(Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF3B82F6))
    ),
    DemoColorfulTile(
        titleEn = "Sunset Gold Bullion",
        titleAr = "سبائك الذهب الفاخرة",
        subtitleEn = "Rich warm gradient for chromatic dispersion",
        subtitleAr = "تدرج دافئ لإظهار تشتت الألوان على الحواف",
        amount = "142.8 g",
        gradientColors = listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFA855F7))
    ),
    DemoColorfulTile(
        titleEn = "Midnight Crypto Square",
        titleAr = "سكوار والعملات الرقمية",
        subtitleEn = "Vibrant dark-mode texture passing under glass",
        subtitleAr = "تدرجات لونية واضحة تمر خلف الزجاج الداكن",
        amount = "$3,420.00",
        gradientColors = listOf(Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFFF97316))
    ),
    DemoColorfulTile(
        titleEn = "Oceanic Card Hub",
        titleAr = "مركز البطاقات البحري",
        subtitleEn = "Notice the curved meniscus lens along corners",
        subtitleAr = "لاحظ انحناء العدسة وتألق الإضاءة على الحواف",
        amount = "VISA •••• 4821",
        gradientColors = listOf(Color(0xFF14B8A6), Color(0xFF0284C7), Color(0xFF4F46E5))
    ),
    DemoColorfulTile(
        titleEn = "Royal Coral Transfer",
        titleAr = "تحويل مرجاني سريع",
        subtitleEn = "Smooth 60-90 FPS hardware GraphicsLayer capture",
        subtitleAr = "سلاسة 60 إلى 90 إطار بالثانية عبر عتاد الجهاز",
        amount = "-19,200 DZD",
        gradientColors = listOf(Color(0xFFF43F5E), Color(0xFFFB923C), Color(0xFFFACC15))
    )
)

@Composable
internal fun LiquidGlassDemoBackdrop(
    isArabic: Boolean,
    isDark: Boolean,
    showControlsSheet: Boolean
) {
    val colors = LiquidGlassTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF050811) else colors.bgStart)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0EA5E9).copy(alpha = if (isDark) 0.52f else 0.24f),
                        Color(0xFF6366F1).copy(alpha = if (isDark) 0.24f else 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.22f),
                    radius = size.minDimension * 0.65f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFEC4899).copy(alpha = if (isDark) 0.45f else 0.20f),
                        Color(0xFFF59E0B).copy(alpha = if (isDark) 0.18f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.48f),
                    radius = size.minDimension * 0.60f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = if (isDark) 0.42f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.35f, size.height * 0.82f),
                    radius = size.minDimension * 0.55f
                )
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = edgeFadeVerticalContentPadding(
                extraTop = 176.dp,
                extraBottom = if (showControlsSheet) 290.dp else 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "scroll_hint") {
                Text(
                    text = if (isArabic) {
                        "مرر البطاقات الملونة للأعلى والأسفل لتشاهد انكسار وضبابية الزجاج السائل فوقها"
                    } else {
                        "Scroll vibrant cards beneath the floating Liquid Glass surfaces above"
                    },
                    color = if (isDark) Color.White.copy(alpha = 0.78f) else colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            itemsIndexed(
                items = demoShowcaseTiles + demoShowcaseTiles,
                key = { idx, item -> "${idx}_${item.titleEn}" }
            ) { _, tile ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(colors = tile.gradientColors))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) tile.titleAr else tile.titleEn,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) tile.subtitleAr else tile.subtitleEn,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.30f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = isolateLtr(tile.amount),
                                color = Color.White,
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

@Composable
internal fun LiquidGlassMiniDockPill(
    blurRadiusDp: Float,
    glassSurfaceTint: Color,
    heroTintAlpha: Float,
    specularStrength: Float,
    refractionStrength: Float,
    edgeFalloff: Float,
    lensZoom: Float,
    refractionCurve: Float,
    chromaticDispersion: Float,
    accentGlowAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    LiquidGlassSurface(
        modifier = modifier,
        cornerRadius = 28.dp,
        blurRadius = blurRadiusDp.dp,
        tintColor = glassSurfaceTint,
        tintAlpha = heroTintAlpha,
        specularStrength = specularStrength,
        refractionStrength = refractionStrength,
        edgeFalloff = edgeFalloff,
        lensZoom = lensZoom,
        refractionCurve = refractionCurve,
        chromaticDispersion = chromaticDispersion,
        accentGlowColor = colors.adaptiveCyan,
        accentGlowAlpha = accentGlowAlpha,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CreditCard, contentDescription = null, tint = colors.adaptiveCyan, modifier = Modifier.size(22.dp))
            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = colors.adaptiveEmerald, modifier = Modifier.size(22.dp))
            Icon(Icons.Default.BlurOn, contentDescription = null, tint = colors.adaptiveAmber, modifier = Modifier.size(22.dp))
            Icon(Icons.Default.Lock, contentDescription = null, tint = colors.adaptiveRose, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun GlassParamSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    testTag: String
) {
    val colors = LiquidGlassTheme.colors
    val isDark = colors.isDark
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = if (isDark) Color.White.copy(alpha = 0.85f) else colors.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = valueText,
                color = colors.adaptiveCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = if (isDark) Color.White else colors.adaptiveCyan,
                activeTrackColor = colors.adaptiveCyan,
                inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.18f) else colors.textMuted.copy(alpha = 0.25f)
            )
        )
    }
}
