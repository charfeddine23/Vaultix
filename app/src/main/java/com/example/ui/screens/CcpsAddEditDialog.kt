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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.data.VaultAppPresets
import com.example.ui.components.AppPresetPickerDialog
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultAppBrandBackdrop
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.components.adaptivePrimary
import com.example.ui.components.openAppContactsPermissionSettings
import com.example.ui.components.rememberContactPickerFlow
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver

@Composable
internal fun AddOrEditCcpAccountDialog(
    existing: CcpAccountEntry?,
    secureScreenshots: Boolean,
    isAtCapacity: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        firstName: String,
        lastName: String,
        ccpNumber: String,
        ccpKey: String,
        ripNumber: String,
        agencyNote: String,
        contactName: String,
        contactUri: String,
        contactPhone: String,
        isPinned: Boolean,
        appPresetId: String
    ) -> Unit
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val context = LocalContext.current

    val reduceOrPowerSaving = com.example.ui.theme.LocalReduceMotionEnabled.current ||
        com.example.ui.theme.LocalPowerSavingMode.current
    val shimmerPhase: Float
    val pulsePhase: Float
    if (reduceOrPowerSaving) {
        shimmerPhase = 0.5f
        pulsePhase = 0.45f
    } else {
        val ccpTransition = rememberInfiniteTransition(label = "ccps_dialog_shimmer")
        val animShimmer by ccpTransition.animateFloat(
            initialValue = -0.25f,
            targetValue = 1.25f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ccp_shimmer_phase"
        )
        val animPulse by ccpTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ccp_pulse_phase"
        )
        shimmerPhase = animShimmer
        pulsePhase = animPulse
    }

    val initialPreset = remember(existing) {
        if (existing != null) VaultAppPresets.resolveForCcpEntry(existing).id else "algerie_poste"
    }
    var selectedPresetId by remember(existing) { mutableStateOf(initialPreset) }
    var showAppPickerModal by remember { mutableStateOf(false) }

    val activePreset = remember(selectedPresetId) { VaultAppPresets.findById(selectedPresetId) }

    var firstName by remember(existing) { mutableStateOf(existing?.firstName ?: "") }
    var lastName by remember(existing) { mutableStateOf(existing?.lastName ?: "") }
    var ccpNumber by remember(existing) { mutableStateOf(existing?.ccpNumber ?: "") }
    var ccpKey by remember(existing) { mutableStateOf(existing?.ccpKey ?: "") }
    var ripNumber by remember(existing) { mutableStateOf(existing?.ripFull ?: "") }
    var agencyNote by remember(existing) { mutableStateOf(existing?.agencyNote ?: "") }
    var contactName by remember(existing) { mutableStateOf(existing?.contactName ?: "") }
    var contactUri by remember(existing) { mutableStateOf(existing?.contactUri ?: "") }
    var contactPhone by remember(existing) { mutableStateOf(existing?.contactPhone ?: "") }
    var isPinned by remember(existing) { mutableStateOf(existing?.isPinned ?: false) }

    var lastAutoFilledContactName by remember { mutableStateOf("") }

    if (showAppPickerModal) {
        AppPresetPickerDialog(
            selectedPresetId = selectedPresetId,
            isArabic = isArabic,
            onSelect = { chosen ->
                selectedPresetId = chosen.id
                showAppPickerModal = false
            },
            onDismiss = { showAppPickerModal = false }
        )
    }

    fun applyResolvedContact(name: String, phone: String, uriStr: String) {
        contactUri = uriStr
        if (name.isNotBlank()) {
            contactName = name
            val (fn, ln) = HubVaultCodec.splitFullName(name)
            val prevSplit = if (lastAutoFilledContactName.isNotBlank()) {
                HubVaultCodec.splitFullName(lastAutoFilledContactName)
            } else {
                "" to ""
            }
            if (firstName.isBlank() || (lastAutoFilledContactName.isNotBlank() && firstName == prevSplit.first)) {
                firstName = fn
            }
            if (lastName.isBlank() || (lastAutoFilledContactName.isNotBlank() && lastName == prevSplit.second)) {
                lastName = ln
            }
            lastAutoFilledContactName = name
        }
        if (phone.isNotBlank()) {
            contactPhone = phone
        }
    }

    val contactPicker = rememberContactPickerFlow(
        secureScreenshots = secureScreenshots
    ) { resolvedName, resolvedPhone, resolvedUriStr ->
        applyResolvedContact(resolvedName, resolvedPhone, resolvedUriStr)
    }

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (secureScreenshots) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideFullBlurDialogSurface {
            val colors = LiquidGlassTheme.colors
            val presetAccent = activePreset.adaptivePrimary(colors.isDark)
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
                            // Live Brand Transformation Preview Banner matching KeysScreen Dialog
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
                                                if (isArabic) "إضافة ملف حساب بريدي جديد" else "Add CCP Person Profile"
                                            } else {
                                                if (isArabic) "تعديل ملف الحساب البريدي" else "Edit CCP Profile"
                                            },
                                            color = colors.textPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = if (isArabic) "نمط البطاقة: ${activePreset.nameAr}"
                                            else "Card theme: ${activePreset.nameEn}",
                                            color = presetAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Prominent Style / App Selector Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(presetAccent.copy(alpha = 0.14f).solidOver(colors.glassSurface))
                                    .border(1.dp, presetAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .clickable { showAppPickerModal = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("select_ccp_preset_button"),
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
                                            text = if (isArabic) "اختيار شكل ولون الوعاء" else "Select Card Style / Theme",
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

                            // Quick Popular Style Chips Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val quickIds = listOf("algerie_poste", "baridimob", "redotpay", "whatsapp", "bybit", "binance", "custom")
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
                                            .clickable { selectedPresetId = p.id }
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

                            Spacer(modifier = Modifier.height(12.dp))

                            // 1. Link Contact Card Button
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (contactName.isNotBlank() || contactUri.isNotBlank()) {
                                            colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassSurface)
                                        } else {
                                            colors.adaptiveCyan.copy(alpha = 0.12f).solidOver(colors.glassSurface)
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (contactName.isNotBlank() || contactUri.isNotBlank()) {
                                            colors.adaptiveEmerald.copy(alpha = 0.45f)
                                        } else {
                                            colors.adaptiveCyan.copy(alpha = 0.35f)
                                        },
                                        RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { contactPicker.openPicker() }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("link_ccp_contact_button"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContactPhone,
                                        contentDescription = null,
                                        tint = if (contactName.isNotBlank()) colors.adaptiveEmerald else colors.adaptiveCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (contactName.isNotBlank()) {
                                                if (isArabic) "مرتبط: $contactName" else "Linked: $contactName"
                                            } else {
                                                if (isArabic) "ربط الملف من جهات الاتصال" else "Link Profile from Contacts"
                                            },
                                            color = colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (contactPhone.isNotBlank()) {
                                                isolateLtr(contactPhone)
                                            } else {
                                                if (isArabic) "اضغط لاختيار جهة اتصال وتعبئة الاسم تلقائياً" else "Tap to select a phone contact"
                                            },
                                            color = colors.textMuted,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    if (contactName.isNotBlank() || contactUri.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                contactName = ""
                                                contactUri = ""
                                                contactPhone = ""
                                                lastAutoFilledContactName = ""
                                            },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = if (isArabic) "إلغاء الربط" else "Unlink",
                                                tint = colors.adaptiveRose,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                if (contactPicker.permissionDeniedHint && !contactPicker.hasPermission) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(colors.adaptiveRose.copy(alpha = 0.10f).solidOver(colors.glassSurface))
                                            .clickable { openAppContactsPermissionSettings(context) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isArabic) "إذن جهات الاتصال مرفوض — اضغط لفتح الإعدادات وتفعيله"
                                            else "Contacts permission denied — tap to enable in Settings",
                                            color = colors.adaptiveRose,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isArabic) "الإعدادات" else "Settings",
                                            color = colors.adaptiveCyan,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // 2. First Name (الاسم) & Last Name (اللقب)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    CcpFieldBox(
                                        label = if (isArabic) "الاسم" else "First Name",
                                        value = firstName,
                                        onValueChange = { firstName = it },
                                        placeholder = if (isArabic) "مثال: أمين" else "e.g. Amine"
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    CcpFieldBox(
                                        label = if (isArabic) "اللقب" else "Last Name",
                                        value = lastName,
                                        onValueChange = { lastName = it },
                                        placeholder = if (isArabic) "مثال: بن علي" else "e.g. Benali"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 3. CCP Number & Key
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.weight(1.75f)) {
                                    CcpFieldBox(
                                        label = if (isArabic) "رقم الحساب البريدي" else "CCP Number",
                                        value = ccpNumber,
                                        onValueChange = { ccpNumber = it.filter { ch -> ch.isDigit() }.take(10) },
                                        isNumeric = true,
                                        placeholder = "0012345678"
                                    )
                                }
                                Box(modifier = Modifier.weight(0.85f)) {
                                    CcpFieldBox(
                                        label = if (isArabic) "المفتاح" else "Clé",
                                        value = ccpKey,
                                        onValueChange = { ccpKey = it.filter { ch -> ch.isDigit() }.take(2) },
                                        isNumeric = true,
                                        placeholder = "42"
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 4. Directly Below: Manual RIP Number Field
                            CcpFieldBox(
                                label = if (isArabic) "رقم الهوية البريدية (اختياري)" else "RIP Number (optional)",
                                value = ripNumber,
                                onValueChange = { ripNumber = it.filter { ch -> ch.isDigit() }.take(20) },
                                isNumeric = true,
                                placeholder = "00799999001234567897"
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // 5. Directly Below RIP: Note (الملاحظة)
                            CcpFieldBox(
                                label = if (isArabic) "الملاحظة (اختياري)" else "Note (optional)",
                                value = agencyNote,
                                onValueChange = { agencyNote = it },
                                placeholder = if (isArabic) "الولاية، الصفة، أو تفاصيل إضافية..." else "Wilaya, relationship, or note..."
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
                                        text = if (isArabic) "تثبيت الملف في الأعلى" else "Pin profile to top",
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

                            val canSave = (firstName.isNotBlank() || lastName.isNotBlank()) &&
                                (ccpNumber.isNotBlank() || ripNumber.isNotBlank()) &&
                                !isAtCapacity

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
                                    enabled = canSave,
                                    containerColor = presetAccent,
                                    contentColor = presetAccent.contrastInk(),
                                    modifier = Modifier.weight(1.2f),
                                    onClick = {
                                        onSave(
                                            firstName,
                                            lastName,
                                            ccpNumber,
                                            ccpKey,
                                            ripNumber,
                                            agencyNote,
                                            contactName,
                                            contactUri,
                                            contactPhone,
                                            isPinned,
                                            selectedPresetId
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CcpFieldBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isNumeric: Boolean = false,
    placeholder: String = ""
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
        val inputContent: @Composable () -> Unit = {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        color = colors.textMuted.copy(alpha = 0.55f),
                        fontSize = 13.5.sp,
                        fontFamily = if (isNumeric) FontFamily.Monospace else FontFamily.Default,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = if (isNumeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
                    textStyle = TextStyle(
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = if (isNumeric) FontFamily.Monospace else FontFamily.Default
                    ),
                    cursorBrush = SolidColor(colors.adaptiveCyan),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (isNumeric) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                inputContent()
            }
        } else {
            inputContent()
        }
    }
}
