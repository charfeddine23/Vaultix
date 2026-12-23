package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.CloudSyncUiState
import com.example.cloud.GoogleAuthUiState
import com.example.cloud.GoogleDriveAutoBackupConfig
import com.example.data.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.edgeFadeVerticalContentPadding
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.contrastInk
import com.example.ui.theme.solidOver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountSettingsScreen(
    userSettings: UserSettings,
    googleAuthState: GoogleAuthUiState,
    cloudSyncState: CloudSyncUiState,
    lastCloudSyncMillis: Long,
    recordsCount: Int = 0,
    isSigningOutWithCloudSync: Boolean = false,
    googleDriveConfig: GoogleDriveAutoBackupConfig = GoogleDriveAutoBackupConfig(),
    onGoogleSignIn: () -> Unit,
    onCloudSyncNow: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onSignOutToAuthScreen: (onComplete: () -> Unit) -> Unit,
    onUpdateAccountProfile: (firstName: String, lastName: String, username: String, pickedPhotoUri: Uri?, removeCustomPhoto: Boolean) -> Unit,
    onBeforeExternalFlow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val isArabic = strings is ArabicStrings
    val colors = LiquidGlassTheme.colors
    val dimens = LocalAdaptiveDimens.current

    val fullName = listOf(userSettings.firstName.trim(), userSettings.lastName.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" ")
        .ifBlank { userSettings.localUsername.trim() }
    val signedIn = googleAuthState as? GoogleAuthUiState.SignedIn

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val directPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateAccountProfile(
                userSettings.firstName,
                userSettings.lastName,
                userSettings.localUsername,
                uri,
                false
            )
        }
    }

    val googleAvatarBitmap by rememberResolvedAvatarBitmap(
        localAvatarPath = "",
        remotePhotoUrl = signedIn?.photoUrl
    )
    val localCustomAvatarBitmap by rememberResolvedAvatarBitmap(
        localAvatarPath = userSettings.profileAvatarPath,
        remotePhotoUrl = null
    )
    val avatarBitmap = localCustomAvatarBitmap ?: googleAvatarBitmap

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = dimens.screenPaddingH),
        contentPadding = edgeFadeVerticalContentPadding(
            extraTop = 8.dp,
            extraBottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Profile Card (exact layout matching reference screenshot)
        item(key = "account_profile_card") {
            val isLinked = signedIn != null
            val accentColor = if (isLinked) colors.adaptiveEmerald else colors.primaryNeon
            val profileCardBg = if (colors.isDark) {
                Color(0xFF0A2426)
            } else {
                colors.glassCard.copy(alpha = 1f)
            }

            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_profile_card"),
                backgroundColor = profileCardBg,
                borderColor = accentColor.copy(alpha = 0.42f).solidOver(profileCardBg),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = if (colors.isDark) 0.14f else 0.08f).solidOver(profileCardBg),
                                    profileCardBg
                                )
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Row: "Profile" label + "Linked" status pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "الملف الشخصي" else "Profile",
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )

                        val statusTint = if (isLinked) colors.adaptiveEmerald else colors.adaptiveAmber
                        val statusPillBg = statusTint.copy(alpha = 0.14f).solidOver(profileCardBg)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(statusPillBg)
                                .border(1.dp, statusTint.copy(alpha = 0.48f).solidOver(statusPillBg), CircleShape)
                                .then(
                                    if (!isLinked) {
                                        Modifier.clickable(onClick = onGoogleSignIn)
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                                .testTag("account_linked_status_pill"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(statusTint)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLinked) {
                                    if (isArabic) "مرتبط" else "Linked"
                                } else {
                                    if (isArabic) "محلي" else "Local"
                                },
                                color = statusTint,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Centered Avatar with Emerald Glowing Ring & Camera Badge
                    val displayName = fullName.ifBlank {
                        signedIn?.displayName ?: if (isArabic) "حساب Vaultix" else "Vaultix User"
                    }
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clickable {
                                onBeforeExternalFlow()
                                directPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("account_avatar_picker_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        ProfileAvatarCircle(
                            bitmap = avatarBitmap,
                            displayName = displayName,
                            ringColor = accentColor,
                            size = 92.dp
                        )

                        // Bottom-right camera badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.adaptiveCyan)
                                .border(
                                    width = 2.dp,
                                    color = if (colors.isDark) Color(0xFF0A2022) else colors.glassSurface,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = if (isArabic) "تغيير الصورة" else "Change photo",
                                tint = colors.adaptiveCyan.contrastInk(),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Display Name + Gold Badge Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayName,
                            color = colors.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val badgeTint = colors.adaptiveAmber
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(badgeTint.copy(alpha = 0.15f).solidOver(profileCardBg))
                                .border(1.dp, badgeTint.copy(alpha = 0.65f).solidOver(profileCardBg), CircleShape)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isLinked) {
                                    if (isArabic) "سحابي" else "Cloud"
                                } else {
                                    if (isArabic) "محلي" else "Local"
                                },
                                color = badgeTint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    // Email / Handle Subtitle
                    val emailSubtitle = signedIn?.email?.takeIf { it.isNotBlank() }
                        ?: userSettings.localUsername.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: if (isArabic) "حساب محلي غير مرتبط" else "Offline local vault"
                    Text(
                        text = isolateLtr(emailSubtitle),
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Indigo "Edit Photo & Name" Pill Button
                    val editBtnBg = (if (colors.isDark) Color(0xFF4F46E5).copy(alpha = 0.24f) else Color(0xFF6366F1).copy(alpha = 0.14f)).solidOver(profileCardBg)
                    val editBtnBorder = Color(0xFF818CF8).copy(alpha = 0.45f).solidOver(editBtnBg)
                    val editBtnContent = if (colors.isDark) Color(0xFFC7D2FE) else Color(0xFF4338CA)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(editBtnBg)
                            .border(1.dp, editBtnBorder, RoundedCornerShape(16.dp))
                            .clickable { showEditProfileDialog = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("account_edit_profile_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = editBtnContent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isArabic) "تعديل الصورة والاسم" else "Edit Photo & Name",
                                color = editBtnContent,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // 2. Cloud Sync Card (Cloud Sync Active + Sync Now & Sign Out)
        item(key = "account_cloud_sync_card") {
            AccountCloudSyncCard(
                isArabic = isArabic,
                googleAuthState = googleAuthState,
                cloudSyncState = cloudSyncState,
                lastCloudSyncMillis = lastCloudSyncMillis,
                recordsCount = recordsCount,
                onGoogleSignIn = onGoogleSignIn,
                onCloudSyncNow = onCloudSyncNow,
                onOpenSignOutDialog = { showSignOutDialog = true }
            )
        }

        // 3. Backups & Restore Navigation Entry
        item(key = "account_backup_card") {
            AccountBackupCard(
                isArabic = isArabic,
                lastBackupTimestamp = userSettings.lastBackupTimestamp,
                backupDriveTitle = strings.backupDriveTitle,
                googleDriveConfig = googleDriveConfig,
                fallbackAccountEmail = signedIn?.email.orEmpty(),
                onOpenBackupRestore = onOpenBackupRestore
            )
        }
    }

    if (showEditProfileDialog) {
        EditAccountProfileDialog(
            isArabic = isArabic,
            initialFirstName = userSettings.firstName,
            initialLastName = userSettings.lastName,
            initialUsername = userSettings.localUsername,
            hasCustomPhoto = userSettings.profileAvatarPath.isNotBlank(),
            currentAvatarBitmap = avatarBitmap,
            googleAvatarBitmap = googleAvatarBitmap,
            onBeforeExternalFlow = onBeforeExternalFlow,
            onDismiss = { showEditProfileDialog = false },
            onSave = { first, last, username, pickedUri, removePhoto ->
                showEditProfileDialog = false
                onUpdateAccountProfile(first, last, username, pickedUri, removePhoto)
            }
        )
    }

    if (showSignOutDialog) {
        SignOutAccountDialog(
            isArabic = isArabic,
            isLinked = signedIn != null,
            signedInEmail = signedIn?.email,
            isSigningOut = isSigningOutWithCloudSync,
            syncErrorMessage = (cloudSyncState as? CloudSyncUiState.Error)?.message,
            onDismiss = {
                if (!isSigningOutWithCloudSync) {
                    showSignOutDialog = false
                }
            },
            onConfirmSignOut = {
                onSignOutToAuthScreen {
                    showSignOutDialog = false
                }
            }
        )
    }
}

@Composable
private fun rememberResolvedAvatarBitmap(
    localAvatarPath: String,
    remotePhotoUrl: String?
): androidx.compose.runtime.State<ImageBitmap?> {
    val context = androidx.compose.ui.platform.LocalContext.current
    val localStamp = com.example.ui.components.AvatarImageLoader.localFileStamp(localAvatarPath, context)
    return produceState<ImageBitmap?>(initialValue = null, localAvatarPath, localStamp, remotePhotoUrl) {
        value = withContext(Dispatchers.IO) {
            if (localAvatarPath.isNotBlank()) {
                com.example.ui.components.AvatarImageLoader.loadBitmap(localAvatarPath, context)
                    ?.let { return@withContext it }
            }
            if (!remotePhotoUrl.isNullOrBlank()) {
                val cleanUrl = remotePhotoUrl.trim()
                repeat(2) { attempt ->
                    val decoded = com.example.ui.components.AvatarImageLoader.loadBitmap(cleanUrl, context)
                    if (decoded != null) return@withContext decoded
                    if (attempt == 0) delay(450L)
                }
            }
            null
        }
    }
}

@Composable
internal fun ProfileAvatarCircle(
    bitmap: ImageBitmap?,
    displayName: String,
    ringColor: Color,
    size: Dp
) {
    val colors = LiquidGlassTheme.colors
    Box(
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = displayName }
            .clip(CircleShape)
            .background(ringColor.copy(alpha = 0.14f).solidOver(colors.glassCard))
            .border(2.dp, ringColor.copy(alpha = 0.85f).solidOver(colors.glassCard), CircleShape)
            .padding(4.dp)
            .clip(CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.18f).solidOver(colors.glassSurface), CircleShape)
            .background(
                if (bitmap != null) {
                    Brush.linearGradient(
                        colors = listOf(
                            ringColor.copy(alpha = 0.28f).solidOver(colors.glassSurface),
                            colors.glassSurface.copy(alpha = 1f)
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            colors.glassSurface.copy(alpha = 1f),
                            colors.glassCard.copy(alpha = 1f)
                        )
                    )
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun AccountCloudSyncCard(
    isArabic: Boolean,
    googleAuthState: GoogleAuthUiState,
    cloudSyncState: CloudSyncUiState,
    lastCloudSyncMillis: Long,
    recordsCount: Int,
    onGoogleSignIn: () -> Unit,
    onCloudSyncNow: () -> Unit,
    onOpenSignOutDialog: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val signedIn = googleAuthState as? GoogleAuthUiState.SignedIn
    val isAuthLoading = googleAuthState is GoogleAuthUiState.Loading
    val authError = (googleAuthState as? GoogleAuthUiState.Error)?.message
    val isSyncing = cloudSyncState is CloudSyncUiState.Syncing

    val accentColor = when {
        signedIn != null && cloudSyncState is CloudSyncUiState.Error -> colors.adaptiveRose
        signedIn != null -> colors.adaptiveEmerald
        authError != null -> colors.adaptiveRose
        else -> colors.primaryNeon
    }

    val timeLabel = remember(lastCloudSyncMillis) {
        if (lastCloudSyncMillis > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastCloudSyncMillis))
        } else {
            null
        }
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_sync_drawer_card"),
        backgroundColor = colors.glassCard,
        borderColor = accentColor.copy(alpha = 0.42f),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.16f).solidOver(colors.glassCard)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isAuthLoading || isSyncing) {
                        CircularProgressIndicator(
                            color = accentColor,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                signedIn != null -> Icons.Default.CloudDone
                                authError != null -> Icons.Default.CloudOff
                                else -> Icons.Default.CloudQueue
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val title = when {
                        isAuthLoading -> if (isArabic) "جاري تسجيل الدخول..." else "Signing In..."
                        isSyncing -> if (isArabic) "جاري المزامنة السحابية..." else "Cloud Syncing..."
                        signedIn != null && cloudSyncState is CloudSyncUiState.Error ->
                            if (isArabic) "تعذرت المزامنة السحابية" else "Cloud Sync Attention"
                        signedIn != null -> if (isArabic) "الحفظ السحابي فقط نشط" else "Cloud-Only Storage Active"
                        authError != null -> if (isArabic) "خطأ في المصادقة" else "Authentication Error"
                        else -> if (isArabic) "وضع الضيف — حفظ محلي فقط" else "Guest Mode — Local Storage Only"
                    }
                    Text(
                        text = title,
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))

                    val subtitle = when {
                        signedIn != null && cloudSyncState is CloudSyncUiState.Error -> cloudSyncState.message
                        signedIn != null -> {
                            val totalRecords = when (cloudSyncState) {
                                is CloudSyncUiState.Success -> (cloudSyncState.transactionCount + cloudSyncState.debtCount).coerceAtLeast(recordsCount)
                                else -> recordsCount
                            }
                            val countPart = if (isArabic) "$totalRecords سجل • بدون حفظ محلي" else "$totalRecords records • No local cache"
                            if (timeLabel != null) {
                                "$countPart • ${isolateLtr(timeLabel)}"
                            } else {
                                countPart
                            }
                        }
                        authError != null -> authError
                        else -> if (isArabic) {
                            "بياناتك محفوظة على الجهاز فقط. سجّل الدخول للحفظ السحابي."
                        } else {
                            "Data stays on this device only. Sign in for Cloud-only storage."
                        }
                    }
                    Text(
                        text = subtitle,
                        color = if ((authError != null && signedIn == null) || cloudSyncState is CloudSyncUiState.Error) colors.adaptiveRose else colors.textMuted,
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.7.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (signedIn != null) {
                    // Left Button: Sync Now
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassCard))
                            .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.45f).solidOver(colors.glassCard), RoundedCornerShape(14.dp))
                            .clickable(enabled = !isSyncing, onClick = onCloudSyncNow)
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .testTag("drawer_cloud_sync_now_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = colors.adaptiveEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) "مزامنة الآن" else "Sync Now",
                                color = colors.adaptiveEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Button: Sign Out
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.adaptiveRose.copy(alpha = 0.13f).solidOver(colors.glassCard))
                            .border(1.dp, colors.adaptiveRose.copy(alpha = 0.42f).solidOver(colors.glassCard), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSignOutDialog)
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .testTag("drawer_google_signout_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = colors.adaptiveRose,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) "تسجيل الخروج" else "Sign Out",
                                color = colors.adaptiveRose,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    // Left Button: Sign In with Google
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassCard))
                            .border(1.dp, colors.adaptiveEmerald.copy(alpha = 0.45f).solidOver(colors.glassCard), RoundedCornerShape(14.dp))
                            .clickable(enabled = !isAuthLoading, onClick = onGoogleSignIn)
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .testTag("drawer_google_signin_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = colors.adaptiveEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) "دخول سحابي" else "Cloud Sign In",
                                color = colors.adaptiveEmerald,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Button: Sign Out (opens confirmation dialog)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.adaptiveRose.copy(alpha = 0.13f).solidOver(colors.glassCard))
                            .border(1.dp, colors.adaptiveRose.copy(alpha = 0.42f).solidOver(colors.glassCard), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSignOutDialog)
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .testTag("open_auth_screen_drawer_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = colors.adaptiveRose,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isArabic) "تسجيل الخروج" else "Sign Out",
                                color = colors.adaptiveRose,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountBackupCard(
    isArabic: Boolean,
    lastBackupTimestamp: Long,
    backupDriveTitle: String,
    googleDriveConfig: GoogleDriveAutoBackupConfig,
    fallbackAccountEmail: String,
    onOpenBackupRestore: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val effectiveEmail = googleDriveConfig.driveAccountEmail.ifBlank { fallbackAccountEmail }.trim()
    val effectiveLastTs = maxOf(lastBackupTimestamp, googleDriveConfig.lastAutoBackupTimestamp)
    val accentTint = if (googleDriveConfig.enabled) colors.adaptiveEmerald else colors.adaptiveCyan

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenBackupRestore)
            .testTag("settings_google_drive_backups_button"),
        backgroundColor = colors.glassCard,
        borderColor = if (googleDriveConfig.enabled) {
            colors.adaptiveEmerald.copy(alpha = 0.36f).solidOver(colors.glassCard)
        } else {
            colors.glassBorderSubtle
        },
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentTint.copy(alpha = 0.14f).solidOver(colors.glassCard)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = backupDriveTitle,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val subtitle = when {
                    effectiveEmail.isNotBlank() && effectiveLastTs > 0L -> {
                        val dateLabel = isolateLtr(formatDate(effectiveLastTs, isArabic))
                        "${isolateLtr(effectiveEmail)} • $dateLabel"
                    }
                    effectiveEmail.isNotBlank() -> isolateLtr(effectiveEmail)
                    effectiveLastTs > 0L -> {
                        val dateLabel = isolateLtr(formatDate(effectiveLastTs, isArabic))
                        if (isArabic) "آخر نسخة: $dateLabel" else "Last: $dateLabel"
                    }
                    else -> if (isArabic) "النسخ التلقائي والاستعادة الفورية" else "Auto-Backup & instant restore"
                }
                Text(
                    text = subtitle,
                    color = colors.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (googleDriveConfig.enabled) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.adaptiveEmerald.copy(alpha = 0.14f).solidOver(colors.glassCard))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isArabic) "تلقائي" else "Auto",
                        color = colors.adaptiveEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = backupDriveTitle,
                tint = colors.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
