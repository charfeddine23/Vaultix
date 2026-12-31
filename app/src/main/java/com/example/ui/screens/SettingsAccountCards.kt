package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.components.AvatarImageLoader
import com.example.ui.components.GlassCard
import com.example.ui.i18n.formatDate
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.solidOver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun rememberResolvedAvatarBitmap(
    localAvatarPath: String,
    remotePhotoUrl: String?
): State<ImageBitmap?> {
    val context = LocalContext.current
    val localStamp = AvatarImageLoader.localFileStamp(localAvatarPath, context)
    return produceState<ImageBitmap?>(initialValue = null, localAvatarPath, localStamp, remotePhotoUrl) {
        value = withContext(Dispatchers.IO) {
            if (localAvatarPath.isNotBlank()) {
                AvatarImageLoader.loadBitmap(localAvatarPath, context)
                    ?.let { return@withContext it }
            }
            if (!remotePhotoUrl.isNullOrBlank()) {
                val cleanUrl = remotePhotoUrl.trim()
                repeat(2) { attempt ->
                    val decoded = AvatarImageLoader.loadBitmap(cleanUrl, context)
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
internal fun AccountCloudSyncCard(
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
internal fun AccountBackupCard(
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
