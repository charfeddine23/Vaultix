package com.example.ui.components

import android.content.pm.PackageManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.graphics.drawable.toBitmap
import com.example.data.VaultAppMotif
import com.example.data.VaultAppPreset
import com.example.data.VaultAppPresets
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun VaultAppPreset.primaryColor(): Color = Color(primaryColorHex)
fun VaultAppPreset.adaptivePrimary(isDark: Boolean): Color {
    val raw = primaryColor()
    if (isDark || raw.luminance() <= 0.36f) return raw
    return Color(
        red = (raw.red * 0.60f).coerceIn(0f, 1f),
        green = (raw.green * 0.60f).coerceIn(0f, 1f),
        blue = (raw.blue * 0.60f).coerceIn(0f, 1f),
        alpha = raw.alpha
    )
}
fun VaultAppPreset.secondaryColor(): Color = Color(secondaryColorHex)
fun VaultAppPreset.accentColor(): Color = Color(accentColorHex)
fun VaultAppPreset.surfaceTint(isDark: Boolean): Color =
    Color(if (isDark) surfaceTintDarkHex else surfaceTintLightHex)

@Composable
fun VaultAppBrandBackdrop(
    preset: VaultAppPreset,
    shimmerPhase: Float,
    pulsePhase: Float,
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val isDark = colors.isDark
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val primary by animateColorAsState(
        targetValue = preset.primaryColor(),
        animationSpec = tween(420),
        label = "brand_primary"
    )
    val secondary by animateColorAsState(
        targetValue = preset.secondaryColor(),
        animationSpec = tween(420),
        label = "brand_secondary"
    )
    val accent by animateColorAsState(
        targetValue = preset.accentColor(),
        animationSpec = tween(420),
        label = "brand_accent"
    )
    val surfaceTint by animateColorAsState(
        targetValue = preset.surfaceTint(isDark),
        animationSpec = tween(420),
        label = "brand_surface"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Rich brand-tinted glass base wash
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    surfaceTint.copy(alpha = if (isDark) 0.94f else 0.96f),
                    primary.copy(alpha = if (isDark) 0.16f else 0.11f),
                    secondary.copy(alpha = if (isDark) 0.20f else 0.09f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        val drawDecor: DrawScope.() -> Unit = {
            // 2. Ambient corner radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = (if (isDark) 0.28f else 0.16f) * (0.85f + 0.15f * pulsePhase)),
                        secondary.copy(alpha = if (isDark) 0.12f else 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.86f, h * 0.18f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.86f, h * 0.18f)
            )

            // 3. Signature Brand Shapes & Geometry
            val shapeAlpha = if (isDark) 0.24f else 0.18f
            when (preset.motif) {
                VaultAppMotif.CAMERA_LENS_RINGS -> drawCameraLensMotif(w, h, primary, secondary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.POSTAL_ARCS -> drawPostalArcsMotif(w, h, primary, secondary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.CRYSTAL_FACETS -> drawCrystalFacetsMotif(w, h, primary, secondary, accent, shapeAlpha)
                VaultAppMotif.CRYPTO_HEX_GRID -> drawCryptoHexMotif(w, h, primary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.CRYPTO_DIAMONDS -> drawCryptoDiamondsMotif(w, h, primary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.AURORA_ORBS -> drawGoogleAuroraOrbsMotif(w, h, pulsePhase, shapeAlpha)
                VaultAppMotif.SOCIAL_WAVES -> drawSocialWavesMotif(w, h, primary, secondary, pulsePhase, shapeAlpha)
                VaultAppMotif.SOUND_WAVES -> drawTikTokSoundWavesMotif(w, h, primary, secondary, pulsePhase, shapeAlpha)
                VaultAppMotif.CHAT_BUBBLES -> drawChatBubblesMotif(w, h, primary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.PAPER_PLANES -> drawPaperPlaneMotif(w, h, primary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.SPARK_STARS -> drawSparkStarsMotif(w, h, primary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.DIAGONAL_SLASHES -> drawDiagonalSlashesMotif(w, h, primary, accent, shapeAlpha)
                VaultAppMotif.CINEMA_STRIPES -> drawCinemaStripesMotif(w, h, primary, secondary, shapeAlpha)
                VaultAppMotif.SOUND_RINGS -> drawSpotifySoundRingsMotif(w, h, primary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.ORBIT_NODES -> drawOrbitNodesMotif(w, h, primary, accent, pulsePhase, shapeAlpha)
                VaultAppMotif.CODE_NODES -> drawCodeNodesMotif(w, h, primary, secondary, shapeAlpha)
                VaultAppMotif.CARD_RIBBONS -> drawCardRibbonsMotif(w, h, primary, secondary, accent, shapeAlpha)
                VaultAppMotif.LIQUID_AURORA -> drawLiquidAuroraMotif(w, h, primary, secondary, pulsePhase, shapeAlpha)
            }

            // 4. Diagonal metallic liquid shimmer sweep
            val beamW = w * 0.36f
            val beamX = (w + beamW * 2f) * shimmerPhase - beamW
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.055f else 0.20f),
                        Color.Transparent
                    ),
                    start = Offset(beamX, 0f),
                    end = Offset(beamX + beamW, h)
                )
            )
        }

        if (isRtl) {
            drawScale(scaleX = -1f, scaleY = 1f, pivot = center) {
                drawDecor()
            }
        } else {
            drawDecor()
        }
    }
}

@Composable
private fun rememberInstalledAppIconBitmap(packageNames: List<String>): ImageBitmap? {
    val context = LocalContext.current
    val bitmapState by produceState<ImageBitmap?>(initialValue = null, packageNames, context) {
        value = if (packageNames.isEmpty()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                val pm = context.packageManager
                var loaded: ImageBitmap? = null
                for (pkg in packageNames) {
                    try {
                        val drawable = pm.getApplicationIcon(pkg)
                        val w = drawable.intrinsicWidth.takeIf { it in 24..256 } ?: 96
                        val h = drawable.intrinsicHeight.takeIf { it in 24..256 } ?: 96
                        loaded = drawable.toBitmap(width = w, height = h).asImageBitmap()
                        break
                    } catch (_: PackageManager.NameNotFoundException) {
                        // Try next package candidate or fall back to authentic vector emblem
                    } catch (_: Exception) {
                        // Fall back cleanly in headless / test environments
                    }
                }
                loaded
            }
        }
    }
    return bitmapState
}

@Composable
fun VaultAppEmblemBadge(
    preset: VaultAppPreset,
    size: Dp = 44.dp,
    isArabic: Boolean = false,
    showBorder: Boolean = true
) {
    val installedIcon = rememberInstalledAppIconBitmap(preset.packageNames)
    val primary by animateColorAsState(preset.primaryColor(), tween(380), label = "emblem_p")
    val secondary by animateColorAsState(preset.secondaryColor(), tween(380), label = "emblem_s")
    val accent by animateColorAsState(preset.accentColor(), tween(380), label = "emblem_a")
    val cornerRadius = (size.value * 0.30f).coerceIn(6f, 15f).dp

    val baseModifier = if (installedIcon != null && !showBorder) {
        Modifier.size(size)
    } else {
        Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                if (installedIcon != null) {
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.04f)))
                } else {
                    authenticBrandBackgroundBrush(preset.id, primary, secondary)
                }
            )
            .let { mod ->
                if (showBorder) {
                    mod.border(
                        width = if (size < 28.dp) 0.9.dp else 1.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.72f), accent.copy(alpha = 0.75f))
                        ),
                        shape = RoundedCornerShape(cornerRadius)
                    )
                } else {
                    mod
                }
            }
    }

    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center
    ) {
        if (installedIcon != null) {
            Image(
                bitmap = installedIcon,
                contentDescription = if (isArabic) preset.nameAr else preset.nameEn,
                contentScale = if (showBorder) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(this.size.width * 0.22f, this.size.height * 0.18f),
                        radius = this.size.width * 0.78f
                    )
                )
                drawAuthenticBrandIcon(preset.id, primary, secondary, accent)
            }
        }
    }
}

@Composable
fun AppPresetPickerDialog(
    selectedPresetId: String,
    isArabic: Boolean,
    onSelect: (VaultAppPreset) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            VaultAppPresets.all
        } else {
            VaultAppPresets.all.filter { preset ->
                preset.nameEn.lowercase().contains(q) ||
                    preset.nameAr.lowercase().contains(q) ||
                    preset.keywords.any { it.contains(q) }
            }
        }
    }

    val isScreenshotProtected = LocalScreenshotProtection.current
    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 460.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_preset_picker_dialog"),
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = colors.dialogBackground,
                        borderColor = colors.primaryNeon.copy(alpha = 0.45f)
                    ) {
                Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "اختر التطبيق أو الخدمة" else "Choose App Theme",
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (isArabic) "سيتحول شكل ولون الوعاء بالكامل حسب التطبيق"
                            else "Card transforms into that app's colors & signature shapes",
                            color = colors.textMuted,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isArabic) "إغلاق" else "Close",
                            tint = colors.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.glassCard)
                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.primaryNeon,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = if (isArabic) "ابحث: إنستغرام، بريدي موب، جوجل..."
                                else "Search: Instagram, BaridiMob, Google...",
                                color = colors.textMuted,
                                fontSize = 12.5.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(colors.primaryNeon),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 390.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { preset ->
                        val isSelected = preset.id == selectedPresetId
                        val primary = preset.adaptivePrimary(colors.isDark)
                        val secondary = preset.secondaryColor()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            primary.copy(alpha = if (isSelected) 0.26f else 0.13f).solidOver(colors.glassCard),
                                            secondary.copy(alpha = if (isSelected) 0.22f else 0.08f).solidOver(colors.glassCard)
                                        )
                                    )
                                )
                                .border(
                                    width = if (isSelected) 1.4.dp else 0.9.dp,
                                    color = if (isSelected) primary else primary.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelect(preset) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("app_preset_item_${preset.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VaultAppEmblemBadge(preset = preset, size = 40.dp, isArabic = isArabic)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) preset.nameAr else preset.nameEn,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val categoryLabel = if (isArabic) {
                                    when (preset.defaultCategory) {
                                        "APP" -> "تطبيق"
                                        "BANK" -> "بنك"
                                        "EMAIL" -> "بريد إلكتروني"
                                        "PIN" -> "رمز سري"
                                        "CARD" -> "بطاقة"
                                        else -> preset.defaultCategory
                                    }
                                } else preset.defaultCategory
                                Text(
                                    text = categoryLabel,
                                    color = primary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = if (isArabic) "محدد" else "Selected",
                                    tint = primary,
                                    modifier = Modifier.size(20.dp)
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
}
