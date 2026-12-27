package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.VaultAppPreset
import com.example.ui.components.GlassBackground
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.components.VaultixLogoContainer
import com.example.ui.components.primaryColor
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.contrastInk

@Composable
internal fun CloudSessionRestoringScreen(
    isArabic: Boolean
) {
    val colors = LiquidGlassTheme.colors
    GlassBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cloud_session_restoring_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                backgroundColor = colors.glassCard,
                borderColor = colors.primaryNeon.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VaultixLogoContainer(size = 64.dp)
                    Spacer(modifier = Modifier.height(20.dp))
                    CircularProgressIndicator(
                        color = colors.primaryNeon,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = if (isArabic) "جاري مزامنة خزنتك السحابية..." else "Restoring your Cloud Vault...",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isArabic) "تخزين سحابي فقط • بدون حفظ محلي على الجهاز" else "Cloud-only storage • Zero local device storage",
                        color = colors.textMuted,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
internal fun ContextualVaultItemDeleteDialog(
    title: String,
    subtitle: String,
    preset: VaultAppPreset? = null,
    isArabic: Boolean,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val primary = preset?.primaryColor() ?: colors.adaptiveRose
    val isScreenshotProtected = LocalScreenshotProtection.current

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff,
        useFallbackScrim = false
    ) {
        ProvideFullBlurDialogSurface {
            val modalColors = LiquidGlassTheme.colors
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    horizontalPadding = 20.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 400.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contextual_vault_delete_dialog"),
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = modalColors.dialogBackground,
                        borderColor = modalColors.adaptiveRose.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (preset != null) {
                                    VaultAppEmblemBadge(preset = preset, size = 44.dp, isArabic = isArabic)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(modalColors.adaptiveRose.copy(alpha = 0.16f))
                                            .border(1.dp, modalColors.adaptiveRose.copy(alpha = 0.42f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = null,
                                            tint = modalColors.adaptiveRose,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        color = modalColors.textPrimary,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (subtitle.isNotBlank()) {
                                        Text(
                                            text = subtitle,
                                            color = primary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (isArabic) "هل أنت متأكد من حذف \"$title\" نهائياً؟"
                            else "Permanently delete \"$title\"?",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GlassButton(
                                text = if (isArabic) "إلغاء" else "Cancel",
                                containerColor = colors.textMuted.copy(alpha = 0.24f),
                                contentColor = colors.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("contextual_delete_cancel_button"),
                                onClick = onDismiss
                            )
                            GlassButton(
                                text = if (isArabic) "تأكيد الحذف" else "Delete",
                                containerColor = colors.adaptiveRose,
                                contentColor = colors.adaptiveRose.contrastInk(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("contextual_delete_confirm_button"),
                                onClick = onConfirmDelete
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}
