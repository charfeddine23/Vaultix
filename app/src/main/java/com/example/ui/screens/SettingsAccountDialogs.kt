package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.theme.ProvideOpaqueSettingsSurface
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun EditAccountProfileDialog(
    isArabic: Boolean,
    initialFirstName: String,
    initialLastName: String,
    initialUsername: String,
    hasCustomPhoto: Boolean,
    currentAvatarBitmap: ImageBitmap?,
    googleAvatarBitmap: ImageBitmap?,
    onBeforeExternalFlow: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (firstName: String, lastName: String, username: String, pickedPhotoUri: Uri?, removeCustomPhoto: Boolean) -> Unit
) {
    val context = LocalContext.current
    val isScreenshotProtected = LocalScreenshotProtection.current

    var firstName by remember(initialFirstName) { mutableStateOf(initialFirstName) }
    var lastName by remember(initialLastName) { mutableStateOf(initialLastName) }
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var removeCustomPhoto by remember { mutableStateOf(false) }

    val previewBitmap by produceState<ImageBitmap?>(
        initialValue = currentAvatarBitmap,
        pickedPhotoUri,
        removeCustomPhoto,
        currentAvatarBitmap,
        googleAvatarBitmap
    ) {
        val localUri = pickedPhotoUri
        value = when {
            removeCustomPhoto -> googleAvatarBitmap
            localUri != null -> withContext(Dispatchers.IO) {
                com.example.ui.components.AvatarImageLoader.decodeSampledBitmap(context, localUri, maxDimPx = 512)
            }
            else -> currentAvatarBitmap
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedPhotoUri = uri
            removeCustomPhoto = false
        }
    }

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
                    maxWidth = 480.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        backgroundColor = colors.dialogBackground
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "تعديل الصورة والاسم" else "Edit Photo & Name",
                                    color = colors.textPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isArabic) "إغلاق" else "Close",
                                        tint = colors.textSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val previewLabel = listOf(firstName.trim(), lastName.trim())
                                .filter { it.isNotEmpty() }
                                .joinToString(" ")
                                .ifBlank { username.ifBlank { "V" } }

                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clickable {
                                        onBeforeExternalFlow()
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                ProfileAvatarCircle(
                                    bitmap = previewBitmap,
                                    displayName = previewLabel,
                                    ringColor = colors.adaptiveEmerald,
                                    size = 84.dp
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(colors.adaptiveCyan)
                                        .border(2.dp, colors.dialogBackground, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = if (isArabic) "اختيار صورة" else "Choose photo",
                                        tint = colors.adaptiveCyan.contrastInk(),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            if (hasCustomPhoto || pickedPhotoUri != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            pickedPhotoUri = null
                                            removeCustomPhoto = true
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = colors.adaptiveRose,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isArabic) "إزالة الصورة المخصصة" else "Remove custom photo",
                                        color = colors.adaptiveRose,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val fieldColors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedBorderColor = colors.primaryNeon,
                                unfocusedBorderColor = colors.glassBorderSubtle,
                                focusedLabelColor = colors.primaryNeon,
                                unfocusedLabelColor = colors.textMuted
                            )

                            OutlinedTextField(
                                value = firstName,
                                onValueChange = { firstName = it },
                                singleLine = true,
                                label = { Text(if (isArabic) "الاسم الأول" else "First Name") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_first_name_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = lastName,
                                onValueChange = { lastName = it },
                                singleLine = true,
                                label = { Text(if (isArabic) "اللقب" else "Last Name") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_last_name_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                singleLine = true,
                                label = { Text(if (isArabic) "اسم المستخدم" else "Username") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_username_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = if (isArabic) "إلغاء" else "Cancel",
                                    containerColor = colors.glassCard,
                                    contentColor = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                    onClick = onDismiss
                                )
                                GlassButton(
                                    text = if (isArabic) "حفظ" else "Save",
                                    icon = Icons.Default.Save,
                                    containerColor = colors.adaptiveEmerald,
                                    contentColor = colors.adaptiveEmerald.contrastInk(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_profile_save_button"),
                                    onClick = {
                                        onSave(firstName, lastName, username, pickedPhotoUri, removeCustomPhoto)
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
internal fun SignOutAccountDialog(
    isArabic: Boolean,
    isLinked: Boolean,
    signedInEmail: String?,
    isSigningOut: Boolean,
    syncErrorMessage: String?,
    onDismiss: () -> Unit,
    onConfirmSignOut: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val isScreenshotProtected = LocalScreenshotProtection.current

    VaultixEdgeToEdgeDialog(
        onDismissRequest = {
            if (!isSigningOut) onDismiss()
        },
        dismissOnBackPress = !isSigningOut,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff
    ) {
        ProvideOpaqueSettingsSurface {
            val opaqueColors = LiquidGlassTheme.colors
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
                    dismissEnabled = !isSigningOut,
                    horizontalPadding = 20.dp,
                    verticalPadding = 16.dp,
                    maxWidth = 460.dp
                ) { _ ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        backgroundColor = opaqueColors.dialogBackground
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "تأكيد تسجيل الخروج" else "Confirm Sign Out",
                                    color = colors.textPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = onDismiss,
                                    enabled = !isSigningOut,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isArabic) "إغلاق" else "Close",
                                        tint = if (isSigningOut) colors.textMuted else colors.textSecondary
                                    )
                                }
                            }

                            if (!signedInEmail.isNullOrBlank()) {
                                Text(
                                    text = if (isArabic) {
                                        "الحساب المرتبط: ${isolateLtr(signedInEmail)}"
                                    } else {
                                        "Connected: $signedInEmail"
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp
                                )
                            }

                            Text(
                                text = if (isLinked) {
                                    if (isArabic) {
                                        "سيتم مزامنة جميع بياناتك مع السحابة إجبارياً قبل تسجيل الخروج والعودة إلى شاشة الدخول."
                                    } else {
                                        "All your data will be synced to the Cloud before signing out to the login screen."
                                    }
                                } else {
                                    if (isArabic) {
                                        "هل تريد تسجيل الخروج والعودة إلى شاشة الدخول؟"
                                    } else {
                                        "Sign out and return to the login screen?"
                                    }
                                },
                                color = colors.textMuted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )

                            if (!isSigningOut && !syncErrorMessage.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(opaqueColors.adaptiveRose.copy(alpha = 0.12f).solidOver(opaqueColors.dialogBackground))
                                        .border(1.dp, opaqueColors.adaptiveRose.copy(alpha = 0.35f).solidOver(opaqueColors.dialogBackground), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = syncErrorMessage,
                                        color = opaqueColors.adaptiveRose,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isSigningOut) {
                                androidx.compose.material3.LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape),
                                    color = opaqueColors.adaptiveEmerald,
                                    trackColor = opaqueColors.glassSurface
                                )
                            }

                            GlassButton(
                                text = when {
                                    isSigningOut -> if (isArabic) "جاري المزامنة مع السحابة..." else "Syncing to Cloud..."
                                    else -> if (isArabic) "تأكيد تسجيل الخروج" else "Confirm Sign Out"
                                },
                                icon = if (isSigningOut) Icons.Default.Sync else Icons.AutoMirrored.Filled.Logout,
                                containerColor = opaqueColors.adaptiveRose.copy(alpha = 0.16f).solidOver(opaqueColors.dialogBackground),
                                contentColor = opaqueColors.adaptiveRose,
                                enabled = !isSigningOut,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_auth_screen_drawer_button"),
                                onClick = onConfirmSignOut
                            )
                        }
                    }
                }
            }
        }
    }
}
