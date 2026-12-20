package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.PasswordStrengthAnalyzer
import com.example.data.PasswordStrengthLevel
import com.example.data.VaultAppPresets
import com.example.data.VaultKeyEntry
import com.example.ui.components.AppPresetPickerDialog
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultAppBrandBackdrop
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.components.adaptivePrimary
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.formatPercent
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalPowerSavingMode
import com.example.ui.theme.LocalReduceMotionEnabled
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver

@Composable
internal fun AddOrEditVaultKeyDialog(
    existing: VaultKeyEntry?,
    secureScreenshots: Boolean,
    onDismiss: () -> Unit,
    onSave: (label: String, username: String, secret: String, category: String, note: String, isPinned: Boolean, appPresetId: String) -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings

    val reduceOrPowerSaving = LocalReduceMotionEnabled.current ||
        LocalPowerSavingMode.current
    val shimmerPhase: Float
    val pulsePhase: Float
    if (reduceOrPowerSaving) {
        shimmerPhase = 0.5f
        pulsePhase = 0.45f
    } else {
        val vaultTransition = rememberInfiniteTransition(label = "keys_dialog_shimmer")
        val animShimmer by vaultTransition.animateFloat(
            initialValue = -0.25f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_phase"
        )
        val animPulse by vaultTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_phase"
        )
        shimmerPhase = animShimmer
        pulsePhase = animPulse
    }

    val initialPreset = remember(existing) {
        if (existing != null) VaultAppPresets.resolveForEntry(existing).id else "custom"
    }
    var selectedPresetId by remember(existing) { mutableStateOf(initialPreset) }
    var userExplicitlyPickedPreset by remember(existing) { mutableStateOf(existing != null && initialPreset != "custom") }
    var showAppPickerModal by remember { mutableStateOf(false) }

    var label by remember(existing) { mutableStateOf(existing?.label ?: "") }
    var username by remember(existing) { mutableStateOf(existing?.username ?: "") }
    var secret by remember(existing) { mutableStateOf(existing?.secretValue ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "APP") }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var isPinned by remember(existing) { mutableStateOf(existing?.isPinned ?: false) }
    var showPasswordInDialog by remember { mutableStateOf(true) }

    val activePreset = remember(selectedPresetId) { VaultAppPresets.findById(selectedPresetId) }

    val liveAnalysis = remember(secret, username, label) {
        PasswordStrengthAnalyzer.analyze(
            password = secret,
            username = username,
            label = label,
            duplicateCount = 1
        )
    }

    if (showAppPickerModal) {
        AppPresetPickerDialog(
            selectedPresetId = selectedPresetId,
            isArabic = isArabic,
            onSelect = { chosen ->
                val prevPreset = VaultAppPresets.findById(selectedPresetId)
                selectedPresetId = chosen.id
                userExplicitlyPickedPreset = (chosen.id != "custom")
                if (chosen.id != "custom") {
                    val chosenName = if (isArabic) chosen.nameAr else chosen.nameEn
                    if (label.isBlank() ||
                        label == prevPreset.nameEn ||
                        label == prevPreset.nameAr
                    ) {
                        label = chosenName
                    }
                    category = chosen.defaultCategory
                }
                showAppPickerModal = false
            },
            onDismiss = { showAppPickerModal = false }
        )
    }

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (secureScreenshots) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            val presetAccent = activePreset.adaptivePrimary(colors.isDark)
            val (strengthColor, strengthLabel) = strengthMeta(liveAnalysis.level, isArabic, colors)
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 16.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 480.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = colors.dialogBackground,
                        borderColor = presetAccent.copy(alpha = 0.50f)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp)
                        ) {
                            // Live Brand Transformation Preview Banner inside the Dialog
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, presetAccent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            ) {
                                Box(modifier = Modifier.matchParentSize()) {
                                    VaultAppBrandBackdrop(
                                        preset = activePreset,
                                        shimmerPhase = shimmerPhase,
                                        pulsePhase = pulsePhase
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VaultAppEmblemBadge(preset = activePreset, size = 44.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (existing == null) {
                                                if (isArabic) "إضافة حساب وكلمة سر" else "Add Account & Password"
                                            } else {
                                                if (isArabic) "تعديل الحساب" else "Edit Account"
                                            },
                                            color = colors.textPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = if (activePreset.id == "custom") {
                                                if (isArabic) "اختر تطبيقاً لتلوين وتخصيص البطاقة تلقائياً"
                                                else "Pick an app to transform card colors & shapes"
                                            } else {
                                                if (isArabic) "نمط التطبيق: ${activePreset.nameAr}"
                                                else "Theme active: ${activePreset.nameEn}"
                                            },
                                            color = presetAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Prominent App List Selector Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(presetAccent.copy(alpha = 0.14f).solidOver(colors.glassSurface))
                                    .border(1.dp, presetAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .clickable { showAppPickerModal = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("select_app_preset_button"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Apps,
                                        contentDescription = null,
                                        tint = presetAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) "اختيار التطبيق من القائمة" else "Select App from List",
                                            color = colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isArabic) activePreset.nameAr else activePreset.nameEn,
                                            color = presetAccent,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = if (isArabic) "تغيير" else "Choose",
                                    color = presetAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Quick Popular App Chips Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val quickIds = listOf("baridimob", "instagram", "google", "facebook", "tiktok", "redotpay", "bybit")
                                quickIds.forEach { qId ->
                                    val p = VaultAppPresets.findById(qId)
                                    val pColor = p.adaptivePrimary(colors.isDark)
                                    val selected = selectedPresetId == p.id
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) pColor.copy(alpha = 0.24f).solidOver(colors.glassSurface) else colors.glassCard
                                            )
                                            .border(
                                                width = if (selected) 1.2.dp else 0.8.dp,
                                                color = if (selected) pColor else colors.glassBorderSubtle,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                val prevPreset = VaultAppPresets.findById(selectedPresetId)
                                                selectedPresetId = p.id
                                                userExplicitlyPickedPreset = true
                                                val chosenName = if (isArabic) p.nameAr else p.nameEn
                                                if (label.isBlank() ||
                                                    label == prevPreset.nameEn ||
                                                    label == prevPreset.nameAr
                                                ) {
                                                    label = chosenName
                                                }
                                                category = p.defaultCategory
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VaultAppEmblemBadge(preset = p, size = 20.dp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = (if (isArabic) p.nameAr else p.nameEn).substringBefore(" /"),
                                            color = if (selected) pColor else colors.textSecondary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("APP", "BANK", "EMAIL", "PIN").forEach { cat ->
                                    GlassPill(
                                        text = localizedKeyCategory(cat, isArabic),
                                        isSelected = category == cat,
                                        onClick = { category = cat }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            KeyFieldBox(
                                label = if (isArabic) "اسم التطبيق / الخدمة (مثال: بريدي موب)" else "Account / Service Name",
                                value = label,
                                onValueChange = { newText ->
                                    label = newText
                                    if (!userExplicitlyPickedPreset) {
                                        val detected = VaultAppPresets.detectFromLabel(newText)
                                        selectedPresetId = detected?.id ?: "custom"
                                        if (detected != null) {
                                            category = detected.defaultCategory
                                        }
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            KeyFieldBox(
                                label = if (isArabic) "اسم المستخدم أو البريد الإلكتروني" else "Username / Email",
                                value = username,
                                onValueChange = { username = it }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Password Input + Generate Strong Password Action
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.glassCard)
                                    .border(
                                        1.dp,
                                        strengthColor.copy(alpha = if (secret.isEmpty()) 0.25f else 0.55f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isArabic) "كلمة السر / الرمز" else "Password / PIN",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassSurface))
                                            .clickable {
                                                secret = PasswordStrengthAnalyzer.generateStrongPassword(14)
                                                showPasswordInDialog = true
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                            .testTag("generate_strong_password_button"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoFixHigh,
                                            contentDescription = null,
                                            tint = colors.adaptiveEmerald,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isArabic) "توليد قوية" else "Generate",
                                            color = colors.adaptiveEmerald,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        BasicTextField(
                                            value = secret,
                                            onValueChange = { secret = it },
                                            singleLine = true,
                                            visualTransformation = if (showPasswordInDialog) {
                                                VisualTransformation.None
                                            } else {
                                                PasswordVisualTransformation()
                                            },
                                            textStyle = TextStyle(
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            ),
                                            cursorBrush = SolidColor(strengthColor),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    IconButton(
                                        onClick = { showPasswordInDialog = !showPasswordInDialog },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (showPasswordInDialog) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Live Smart Password Strength Meter
                            if (secret.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(strengthColor.copy(alpha = 0.10f).solidOver(colors.glassSurface))
                                        .border(0.8.dp, strengthColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Shield,
                                                contentDescription = null,
                                                tint = strengthColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isArabic) "التقييم الذكي: $strengthLabel" else "Smart Rating: $strengthLabel",
                                                color = strengthColor,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = formatPercent(liveAnalysis.score, isArabic),
                                            color = strengthColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (liveAnalysis.score / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = strengthColor,
                                        trackColor = colors.glassSurface
                                    )
                                    val tip = if (isArabic) liveAnalysis.tipsAr.firstOrNull() else liveAnalysis.tipsEn.firstOrNull()
                                    if (!tip.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = tip,
                                            color = colors.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            KeyFieldBox(
                                label = if (isArabic) "ملاحظة (اختياري)" else "Note (optional)",
                                value = note,
                                onValueChange = { note = it }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Pin at Top toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.glassCard)
                                    .clickable { isPinned = !isPinned }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = null,
                                        tint = if (isPinned) colors.adaptiveAmber else colors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isArabic) "تثبيت التطبيق في الأعلى" else "Pin app to top",
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Switch(
                                    checked = isPinned,
                                    onCheckedChange = { isPinned = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.adaptiveAmber,
                                        checkedTrackColor = colors.adaptiveAmber.copy(alpha = 0.35f),
                                        uncheckedThumbColor = colors.textMuted,
                                        uncheckedTrackColor = colors.glassSurface
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = strings.cancel,
                                    containerColor = colors.textMuted.copy(alpha = 0.25f).solidOver(colors.glassSurface),
                                    contentColor = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    onClick = onDismiss
                                )
                                GlassButton(
                                    text = strings.save,
                                    enabled = label.isNotBlank() && secret.isNotBlank(),
                                    containerColor = presetAccent,
                                    contentColor = presetAccent.contrastInk(),
                                    modifier = Modifier.weight(1.2f),
                                    onClick = { onSave(label, username, secret, category, note, isPinned, selectedPresetId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun localizedKeyCategory(cat: String, isArabic: Boolean): String {
    if (!isArabic) return cat
    return when (cat.uppercase()) {
        "APP" -> "تطبيق"
        "BANK" -> "بنك"
        "EMAIL" -> "بريد"
        "PIN" -> "رمز سري"
        else -> cat
    }
}

internal fun strengthMeta(
    level: PasswordStrengthLevel,
    isArabic: Boolean,
    colors: LiquidGlassColors
): Pair<Color, String> {
    return when (level) {
        PasswordStrengthLevel.WEAK -> colors.adaptiveRose to (if (isArabic) "ضعيفة" else "Weak")
        PasswordStrengthLevel.FAIR -> colors.adaptiveAmber to (if (isArabic) "متوسطة" else "Fair")
        PasswordStrengthLevel.GOOD -> colors.adaptiveCyan to (if (isArabic) "جيدة" else "Good")
        PasswordStrengthLevel.STRONG -> colors.adaptiveEmerald to (if (isArabic) "قوية جداً" else "Strong")
    }
}

@Composable
private fun KeyFieldBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    val colors = LiquidGlassTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glassCard)
            .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            cursorBrush = SolidColor(colors.primaryNeon),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
