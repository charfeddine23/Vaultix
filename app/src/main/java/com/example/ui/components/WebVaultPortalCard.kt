package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.ui.i18n.WEB_PORTAL_DEFAULT_URL
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalScreenshotProtection
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.theme.solidOver

object WebVaultPortalHelper {
    private const val PREFS_NAME = "vaultix_web_portal_prefs"
    private const val KEY_CUSTOM_URL = "custom_web_portal_url"

    fun getUrl(context: Context): String {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_URL, null)
            ?.trim()
            .orEmpty()
        return normalizeValidWebUrl(raw) ?: WEB_PORTAL_DEFAULT_URL
    }

    fun saveUrl(context: Context, rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_CUSTOM_URL)
                .commit()
            return Result.success(WEB_PORTAL_DEFAULT_URL)
        }
        val normalized = normalizeValidWebUrl(trimmed)
            ?: return Result.failure(IllegalArgumentException("Invalid web URL"))
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_URL, normalized)
            .commit()
        return Result.success(normalized)
    }

    private fun normalizeValidWebUrl(input: String): String? {
        if (input.isBlank()) return null
        val withScheme = if (
            input.startsWith("https://", ignoreCase = true) ||
            input.startsWith("http://", ignoreCase = true)
        ) {
            input
        } else {
            "https://$input"
        }
        val uri = runCatching { Uri.parse(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.trim().orEmpty()
        if (scheme !in setOf("https", "http") || host.isBlank() || !host.contains(".")) {
            return null
        }
        return uri.toString()
    }

    fun copyUrlToClipboard(context: Context, url: String, isArabic: Boolean) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Vaultix Web URL", url))
        Toast.makeText(
            context,
            if (isArabic) "تم نسخ رابط نسخة الويب" else "Web version link copied",
            Toast.LENGTH_SHORT
        ).show()
    }

    fun openInAnyBrowser(context: Context, rawUrl: String, isArabic: Boolean) {
        val validUrl = normalizeValidWebUrl(rawUrl) ?: WEB_PORTAL_DEFAULT_URL
        val uri = Uri.parse(validUrl)
        val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        // 1. Try default system browser cleanly; fall back to system chooser across all installed browsers
        val launchedDirect = runCatching {
            val resolved = viewIntent.resolveActivity(context.packageManager)
            if (resolved != null) {
                context.startActivity(viewIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (launchedDirect) return

        val chooser = Intent.createChooser(
            viewIntent,
            if (isArabic) "اختر متصفحاً لفتح Vaultix Web" else "Open Vaultix Web in browser"
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            copyUrlToClipboard(context, validUrl, isArabic)
            Toast.makeText(
                context,
                if (isArabic) "لم يتم العثور على متصفح، تم نسخ الرابط للحافظة" else "No browser found. Link copied to clipboard",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: SecurityException) {
            copyUrlToClipboard(context, validUrl, isArabic)
            Toast.makeText(
                context,
                if (isArabic) "تعذر الفتح التلقائي، تم نسخ الرابط للحافظة" else "Could not open browser. Link copied to clipboard",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

@Composable
fun WebVaultPortalCard(
    isArabic: Boolean,
    onBeforeExternalFlow: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LiquidGlassTheme.colors
    val context = LocalContext.current
    var activeUrl by remember { mutableStateOf(WebVaultPortalHelper.getUrl(context)) }
    var showEditDialog by remember { mutableStateOf(false) }

    val accent = colors.adaptiveCyan

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_web_portal_card"),
        backgroundColor = colors.glassCard,
        borderColor = accent.copy(alpha = 0.42f),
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
                        .background(accent.copy(alpha = 0.16f).solidOver(colors.glassCard)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Web Version",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = isolateLtr(activeUrl),
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isArabic) {
                            "يعمل في كل المتصفحات مع إمكانية التثبيت على سطح المكتب"
                        } else {
                            "Works across all browsers & installable as a desktop app"
                        },
                        color = colors.textMuted,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = colors.glassBorderSubtle, thickness = 0.7.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Open in Browser
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.16f).solidOver(colors.glassCard))
                        .border(1.dp, accent.copy(alpha = 0.45f).solidOver(colors.glassCard), RoundedCornerShape(14.dp))
                        .clickable {
                            onBeforeExternalFlow()
                            WebVaultPortalHelper.openInAnyBrowser(context, activeUrl, isArabic)
                        }
                        .padding(vertical = 11.dp, horizontal = 10.dp)
                        .testTag("settings_web_portal_open_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "فتح في المتصفح" else "Open Web",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Copy URL
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.glassSurface.copy(alpha = 1f))
                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                        .clickable {
                            WebVaultPortalHelper.copyUrlToClipboard(context, activeUrl, isArabic)
                        }
                        .padding(vertical = 11.dp, horizontal = 8.dp)
                        .testTag("settings_web_portal_copy_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isArabic) "نسخ" else "Copy",
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Edit URL
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.glassSurface.copy(alpha = 1f))
                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(14.dp))
                        .clickable { showEditDialog = true }
                        .padding(vertical = 11.dp, horizontal = 12.dp)
                        .testTag("settings_web_portal_edit_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = if (isArabic) "تعديل رابط الويب" else "Edit web URL",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        EditWebPortalUrlDialog(
            isArabic = isArabic,
            initialUrl = activeUrl,
            onDismiss = { showEditDialog = false },
            onSave = { raw ->
                val res = WebVaultPortalHelper.saveUrl(context, raw)
                res.onSuccess { updated ->
                    activeUrl = updated
                    showEditDialog = false
                }
                res
            }
        )
    }
}

@Composable
private fun EditWebPortalUrlDialog(
    isArabic: Boolean,
    initialUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Result<String>
) {
    val colors = LiquidGlassTheme.colors
    val isScreenshotProtected = LocalScreenshotProtection.current
    var urlInput by remember { mutableStateOf(initialUrl) }
    var errorText by remember { mutableStateOf<String?>(null) }

    VaultixEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        securePolicy = if (isScreenshotProtected) SecureFlagPolicy.SecureOn else SecureFlagPolicy.SecureOff,
        useFallbackScrim = false
    ) {
        ProvideFullBlurDialogSurface {
            val opaqueColors = LiquidGlassTheme.colors
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SafeCenteredDialogBackdrop(
                    onDismiss = onDismiss,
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
                                    text = if (isArabic) "رابط نسخة الويب" else "Web Version URL",
                                    color = opaqueColors.textPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isArabic) "إغلاق" else "Close",
                                        tint = opaqueColors.textSecondary
                                    )
                                }
                            }

                            Text(
                                text = if (isArabic) {
                                    "أدخل رابط الاستضافة لملف index.html (مثل Firebase Hosting أو Vercel أو GitHub Pages)."
                                } else {
                                    "Enter the hosted URL for your index.html (e.g. Firebase Hosting, Vercel, or GitHub Pages)."
                                },
                                color = opaqueColors.textMuted,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )

                            OutlinedTextField(
                                value = urlInput,
                                onValueChange = {
                                    urlInput = it
                                    errorText = null
                                },
                                singleLine = true,
                                label = {
                                    Text(if (isArabic) "رابط الويب" else "Web URL")
                                },
                                placeholder = {
                                    Text(isolateLtr(WEB_PORTAL_DEFAULT_URL))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = opaqueColors.adaptiveCyan,
                                    unfocusedBorderColor = opaqueColors.glassBorderSubtle,
                                    focusedTextColor = opaqueColors.textPrimary,
                                    unfocusedTextColor = opaqueColors.textPrimary
                                )
                            )

                            errorText?.takeIf { it.isNotBlank() }?.let { message ->
                                Text(
                                    text = message,
                                    color = opaqueColors.adaptiveRose,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassButton(
                                    text = if (isArabic) "افتراضي" else "Default",
                                    icon = Icons.Default.RestartAlt,
                                    containerColor = opaqueColors.glassSurface,
                                    contentColor = opaqueColors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        urlInput = WEB_PORTAL_DEFAULT_URL
                                        errorText = null
                                    }
                                )
                                GlassButton(
                                    text = if (isArabic) "حفظ الرابط" else "Save Link",
                                    icon = Icons.Default.Language,
                                    containerColor = opaqueColors.adaptiveCyan.copy(alpha = 0.18f)
                                        .solidOver(opaqueColors.dialogBackground),
                                    contentColor = opaqueColors.adaptiveCyan,
                                    modifier = Modifier.weight(1.3f),
                                    onClick = {
                                        val res = onSave(urlInput)
                                        if (res.isFailure) {
                                            errorText = if (isArabic) {
                                                "أدخل رابطاً صحيحاً يبدأ بـ https://"
                                            } else {
                                                "Enter a valid URL starting with https://"
                                            }
                                        }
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
