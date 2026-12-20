package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import com.example.data.VaultDisplayStateStore
import com.example.ui.components.edgeFadeVerticalContentPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.HubVaultCodec
import com.example.data.PasswordAnalysis
import com.example.data.PasswordStrengthAnalyzer
import com.example.data.PasswordStrengthLevel
import com.example.data.UserSettings
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.theme.solidOver
import com.example.data.VaultAppPresets
import com.example.data.VaultKeyEntry
import com.example.ui.components.AppPresetPickerDialog
import com.example.ui.components.AuraHeroSurfaceCard
import com.example.ui.components.AuraPillTextField
import com.example.ui.components.AuraVioletActionButton
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.VaultAppBrandBackdrop
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.components.adaptivePrimary
import com.example.ui.components.hubDisplayFont
import com.example.ui.components.rememberAuraPalette
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.formatPercent
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassColors
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveLayoutInfo
import com.example.ui.theme.LocalAdaptiveTypography
import com.example.ui.theme.contrastInk
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Surface
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.components.AuraCompactPeekingStrip
import com.example.ui.components.AuraHubTopAction
import com.example.ui.components.AuraStackedHeroPagerDeck
import com.example.ui.components.AuraUnifiedHeroMetricDisplay
import com.example.ui.components.AuraUnifiedHubScaffold
import com.example.ui.components.AuraUnifiedHubTopBar
import com.example.ui.components.rememberCardHubPalette
import com.example.ui.theme.adaptiveContentWidth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class KeysFilter {
    ALL,
    PINNED,
    WEAK_OR_REUSED,
    STRONG
}

@Composable
fun KeysScreen(
    userSettings: UserSettings,
    expandedKeyIds: Set<String> = emptySet(),
    revealedKeyIds: Set<String> = emptySet(),
    selectedKeyId: String? = null,
    onSelectKeyForActions: (String?) -> Unit = {},
    editRequestedKeyId: String? = null,
    onConsumeEditRequest: () -> Unit = {},
    externalAddKeyRequestToken: Int = 0,
    onConsumeAddKeyRequest: () -> Unit = {},
    onToggleExpandKey: (String) -> Unit = {},
    onToggleRevealKey: (String) -> Unit = {},
    onCollapseAllKeys: () -> Unit = {},
    onAddKey: (label: String, username: String, secretValue: String, category: String, note: String, isPinned: Boolean, appPresetId: String) -> Unit,
    onUpdateKey: (keyId: String, label: String, username: String, secretValue: String, category: String, note: String, isPinned: Boolean, appPresetId: String) -> Unit,
    onTogglePinKey: (String) -> Unit = {},
    onDeleteKey: (String) -> Unit,
    userAvatarUrl: String? = null,
    userDisplayName: String = userSettings.localUsername.ifBlank {
        listOf(userSettings.firstName, userSettings.lastName).filter { it.isNotBlank() }.joinToString(" ")
    },
    hasAppUpdateAvailable: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onToggleStealth: () -> Unit = {},
    onContextualEdit: () -> Unit = {},
    onContextualDelete: () -> Unit = {},
    onClearContextualActions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current
    val colors = LiquidGlassTheme.colors
    val isArabic = strings is ArabicStrings
    val isStealth = LocalStealthMode.current
    val layoutInfo = LocalAdaptiveLayoutInfo.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val context = LocalContext.current

    val keys = remember(userSettings.vaultKeysJson) {
        HubVaultCodec.parseVaultKeys(userSettings.vaultKeysJson)
    }

    val analyzedItems = remember(keys) {
        val counts = keys.groupingBy { it.secretValue }.eachCount()
        keys.map { entry ->
            val analysis = PasswordStrengthAnalyzer.analyze(
                password = entry.secretValue,
                username = entry.username,
                label = entry.label,
                duplicateCount = counts[entry.secretValue] ?: 1
            )
            entry to analysis
        }
    }

    val pinnedCount = remember(keys) { keys.count { it.isPinned } }
    val strongCount = remember(analyzedItems) {
        analyzedItems.count {
            it.second.level == PasswordStrengthLevel.STRONG || it.second.level == PasswordStrengthLevel.GOOD
        }
    }
    val weakCount = remember(analyzedItems) {
        analyzedItems.count {
            it.second.level == PasswordStrengthLevel.WEAK || it.second.level == PasswordStrengthLevel.FAIR
        }
    }
    val reusedCount = remember(analyzedItems) {
        analyzedItems.count { it.second.isReused }
    }
    val averageScore = remember(analyzedItems) {
        if (analyzedItems.isEmpty()) 100 else analyzedItems.map { it.second.score }.average().toInt()
    }

    val realmKey = LocalVaultRealmKey.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.resolveEnum(VaultDisplayStateStore.getKeysActiveFilter(context, realmKey), KeysFilter.ALL))
    }
    LaunchedEffect(realmKey, activeFilter) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setKeysActiveFilter(context, realmKey, activeFilter.name)
    }

    val filteredItems by remember(analyzedItems, searchQuery, activeFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            analyzedItems.filter { (entry, analysis) ->
                val matchesSearch = q.isEmpty() ||
                    entry.label.lowercase().contains(q) ||
                    entry.username.lowercase().contains(q) ||
                    entry.category.lowercase().contains(q) ||
                    entry.note.lowercase().contains(q) ||
                    entry.appPresetId.lowercase().contains(q)
                val matchesFilter = when (activeFilter) {
                    KeysFilter.ALL -> true
                    KeysFilter.PINNED -> entry.isPinned
                    KeysFilter.WEAK_OR_REUSED ->
                        analysis.level == PasswordStrengthLevel.WEAK ||
                            analysis.level == PasswordStrengthLevel.FAIR ||
                            analysis.isReused
                    KeysFilter.STRONG ->
                        (analysis.level == PasswordStrengthLevel.STRONG ||
                            analysis.level == PasswordStrengthLevel.GOOD) && !analysis.isReused
                }
                matchesSearch && matchesFilter
            }
        }
    }

    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var editingKey by remember { mutableStateOf<VaultKeyEntry?>(null) }

    LaunchedEffect(editRequestedKeyId, keys) {
        val requestedId = editRequestedKeyId
        if (requestedId != null) {
            val match = keys.find { it.id == requestedId }
            if (match != null) {
                editingKey = match
                showAddOrEditDialog = true
            }
            onConsumeEditRequest()
        }
    }

    LaunchedEffect(externalAddKeyRequestToken) {
        if (externalAddKeyRequestToken > 0) {
            editingKey = null
            showAddOrEditDialog = true
            onConsumeAddKeyRequest()
        }
    }

    if (showAddOrEditDialog) {
        AddOrEditVaultKeyDialog(
            existing = editingKey,
            secureScreenshots = userSettings.screenshotProtectionEnabled,
            onDismiss = {
                showAddOrEditDialog = false
                editingKey = null
            },
            onSave = { label, username, secret, category, note, isPinned, appPresetId ->
                val target = editingKey
                if (target == null) {
                    onAddKey(label, username, secret, category, note, isPinned, appPresetId)
                } else {
                    onUpdateKey(target.id, label, username, secret, category, note, isPinned, appPresetId)
                }
                showAddOrEditDialog = false
                editingKey = null
            }
        )
    }

    fun copyToClipboard(label: String, text: String, msg: String) {
        com.example.security.ClipboardSecurityHelper.copySensitiveText(context, label, text)
        val suffix = if (isArabic) "يُمسح بعد 45ث" else "auto-clears in 45s"
        android.widget.Toast.makeText(context, "$msg • $suffix", android.widget.Toast.LENGTH_SHORT).show()
    }

    fun toggleRevealWithStepUp(keyId: String) {
        val isCurrentlyRevealed = keyId in revealedKeyIds
        if (isCurrentlyRevealed || !userSettings.biometricEnabled) {
            onToggleRevealKey(keyId)
            return
        }
        com.example.security.StepUpAuthHelper.verifyIfEnabled(
            context = context,
            requireBiometric = true,
            title = if (isArabic) "تأكيد الهوية لعرض كلمة السر" else "Verify Identity to Reveal Password",
            subtitle = if (isArabic) "تحقق بالبصمة لكشف كلمة المرور المحفوظة" else "Confirm biometrics to reveal this stored secret",
            cancelText = strings.cancel,
            onVerified = { onToggleRevealKey(keyId) },
            onRejected = { err ->
                val msg = err?.takeIf { it.isNotBlank() } ?: if (isArabic) {
                    "تعذر التحقق بالبصمة. تحقق من بصمة الجهاز ثم أعد المحاولة."
                } else {
                    "Biometric verification unavailable. Check device biometrics and try again."
                }
                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        )
    }

    val font = hubDisplayFont(isArabic)
    val auraPalette = rememberAuraPalette()
    val hubPalette = rememberCardHubPalette(colors.isDark)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = selectedKeyId != null) {
        onSelectKeyForActions(null)
    }

    val pinnedKeys = remember(analyzedItems) {
        analyzedItems.filter { it.first.isPinned }.take(5)
    }
    val deckItemIds = remember(pinnedKeys) {
        listOf("audit") + pinnedKeys.map { "key_${it.first.id}" }
    }
    val deckPageCount = deckItemIds.size
    val initialDeckPage = remember(realmKey, deckItemIds) {
        if (realmKey.isNotEmpty()) {
            VaultDisplayStateStore.resolveStickyWindowIndex(
                itemIds = deckItemIds,
                savedItemId = VaultDisplayStateStore.getKeysDeckItemId(context, realmKey),
                savedIndex = VaultDisplayStateStore.getKeysDeckPageIndex(context, realmKey)
            )
        } else 0
    }
    val deckPagerState = key(realmKey) {
        rememberPagerState(
            initialPage = initialDeckPage,
            pageCount = { deckPageCount }
        )
    }
    var restoredDeckToken by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    LaunchedEffect(realmKey, deckItemIds) {
        val target = if (realmKey.isNotEmpty()) {
            VaultDisplayStateStore.resolveStickyWindowIndex(
                itemIds = deckItemIds,
                savedItemId = VaultDisplayStateStore.getKeysDeckItemId(context, realmKey),
                savedIndex = VaultDisplayStateStore.getKeysDeckPageIndex(context, realmKey)
            )
        } else 0
        if (deckPagerState.currentPage != target) {
            deckPagerState.scrollToPage(target)
        }
        restoredDeckToken = realmKey to deckItemIds
    }
    LaunchedEffect(realmKey, deckItemIds, restoredDeckToken) {
        if (realmKey.isEmpty() || deckItemIds.size <= 1 || restoredDeckToken != (realmKey to deckItemIds)) {
            return@LaunchedEffect
        }
        snapshotFlow { deckPagerState.currentPage.coerceIn(0, deckItemIds.lastIndex) }
            .distinctUntilChanged()
            .collect { page ->
                VaultDisplayStateStore.setKeysDeckPageIndex(context, realmKey, page)
                VaultDisplayStateStore.setKeysDeckItemId(context, realmKey, deckItemIds[page])
            }
    }

    val searchAndFilterBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AuraPillTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = if (isArabic) "ابحث باسم التطبيق، اسم المستخدم أو الملاحظة..."
                else "Search app, username, or note...",
                leadingIcon = Icons.Default.Search,
                trailingContent = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isArabic) "مسح" else "Clear",
                                tint = auraPalette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassPill(
                    text = if (isArabic) "الكل (${keys.size})" else "All (${keys.size})",
                    isSelected = activeFilter == KeysFilter.ALL,
                    onClick = { activeFilter = KeysFilter.ALL }
                )
                GlassPill(
                    text = if (isArabic) "مثبتة ($pinnedCount)" else "Pinned ($pinnedCount)",
                    isSelected = activeFilter == KeysFilter.PINNED,
                    onClick = { activeFilter = KeysFilter.PINNED }
                )
                GlassPill(
                    text = if (isArabic) "ضعيفة ومكررة ($weakCount)" else "Weak / Reused ($weakCount)",
                    isSelected = activeFilter == KeysFilter.WEAK_OR_REUSED,
                    onClick = { activeFilter = KeysFilter.WEAK_OR_REUSED }
                )
                GlassPill(
                    text = if (isArabic) "قوية ($strongCount)" else "Strong ($strongCount)",
                    isSelected = activeFilter == KeysFilter.STRONG,
                    onClick = { activeFilter = KeysFilter.STRONG }
                )
                if (expandedKeyIds.isNotEmpty()) {
                    GlassPill(
                        text = if (isArabic) "طي الكل (${expandedKeyIds.size})" else "Collapse (${expandedKeyIds.size})",
                        isSelected = false,
                        onClick = onCollapseAllKeys
                    )
                }
            }
        }
    }

    val quickActionsRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    onSelectKeyForActions(null)
                    editingKey = null
                    showAddOrEditDialog = true
                },
                shape = CircleShape,
                color = hubPalette.actionPillBg,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_vault_key_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = hubPalette.linkViolet,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "إضافة حساب" else "Add Account",
                        color = hubPalette.actionPillContent,
                        fontFamily = font,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    activeFilter = if (activeFilter == KeysFilter.PINNED) KeysFilter.ALL else KeysFilter.PINNED
                },
                shape = CircleShape,
                color = if (activeFilter == KeysFilter.PINNED) hubPalette.linkViolet.copy(alpha = 0.16f) else hubPalette.actionPillBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (isArabic) "المثبتة" else "Pinned filter",
                        tint = if (activeFilter == KeysFilter.PINNED) hubPalette.linkViolet else hubPalette.actionPillContent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Surface(
                onClick = {
                    activeFilter = if (activeFilter == KeysFilter.WEAK_OR_REUSED) KeysFilter.ALL else KeysFilter.WEAK_OR_REUSED
                },
                shape = CircleShape,
                color = if (activeFilter == KeysFilter.WEAK_OR_REUSED) colors.adaptiveAmber.copy(alpha = 0.18f) else hubPalette.actionPillBg,
                modifier = Modifier
                    .weight(0.95f)
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (weakCount + reusedCount > 0) colors.adaptiveAmber else colors.adaptiveEmerald,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "الفحص (${weakCount + reusedCount})" else "Audit (${weakCount + reusedCount})",
                        color = hubPalette.actionPillContent,
                        fontFamily = font,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    val auditAccent = when {
        keys.isEmpty() -> Color(0xFFC4B5FD)
        averageScore >= 80 && weakCount == 0 -> Color(0xFF6EE7B7)
        averageScore >= 55 -> Color(0xFFFDE68A)
        else -> Color(0xFFFCA5A5)
    }

    AuraUnifiedHubScaffold(
        modifier = modifier,
        backdropInvalidationKey = listOf(deckPagerState.currentPage, keys.size, averageScore, selectedKeyId),
        topBar = {
            val actions = buildList {
                if (hasAppUpdateAvailable) {
                    add(
                        AuraHubTopAction(
                            icon = Icons.Default.SystemUpdate,
                            contentDescription = if (isArabic) "تحديث متاح" else "Update available",
                            hasBadgeDot = true,
                            testTag = "keys_top_update_btn",
                            onClick = onOpenUpdateDialog
                        )
                    )
                }
                add(
                    AuraHubTopAction(
                        icon = if (isStealth) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isArabic) "وضع التخفي" else "Toggle stealth",
                        isHighlighted = isStealth,
                        testTag = "keys_top_stealth_btn",
                        onClick = onToggleStealth
                    )
                )
            }
            AuraUnifiedHubTopBar(
                title = if (isArabic) "المفاتيح" else "Keys",
                avatarUrl = userAvatarUrl,
                displayName = userDisplayName,
                isArabic = isArabic,
                actions = actions,
                onAvatarClick = onOpenDrawer,
                hasContextualActions = selectedKeyId != null,
                onContextualEdit = onContextualEdit,
                onContextualDelete = onContextualDelete,
                onClearContextualActions = onClearContextualActions
            )
        },
        heroMetric = { collapseFraction ->
            val currentPage = deckPagerState.currentPage.coerceIn(0, (deckPageCount - 1).coerceAtLeast(0))
            val activePinned = if (currentPage > 0) pinnedKeys.getOrNull(currentPage - 1) else null

            val topLabel = when {
                activePinned != null -> activePinned.first.label
                else -> if (isArabic) "مؤشر أمان الخزنة • ${keys.size} حساب" else "Vault Security • ${keys.size} accounts"
            }
            val primaryValue = when {
                isStealth -> "••"
                activePinned != null -> "${activePinned.second.score}"
                keys.isEmpty() -> "0"
                else -> "$averageScore"
            }
            val unitSuffix = when {
                isStealth -> "%"
                activePinned != null -> "%"
                keys.isEmpty() -> if (isArabic) "حساب" else "accounts"
                else -> "%"
            }
            val statusText = when {
                keys.isEmpty() -> if (isArabic) "+ أضف أول حساب لتأمينه" else "+ Add your first account"
                activePinned != null -> activePinned.first.username.ifBlank {
                    if (isArabic) "حساب مثبت • اضغط لعرض البطاقة" else "Pinned key • Tap to open"
                }
                weakCount == 0 && reusedCount == 0 ->
                    if (isArabic) "جميع كلمات المرور قوية ($strongCount)" else "All passwords strong ($strongCount)"
                else ->
                    if (isArabic) "تنبيه: $weakCount ضعيفة • $reusedCount مكررة" else "Alert: $weakCount weak • $reusedCount reused"
            }
            val statusIcon = when {
                keys.isEmpty() -> Icons.Default.Add
                weakCount == 0 && reusedCount == 0 -> Icons.Default.CheckCircle
                else -> Icons.Default.Warning
            }
            val statusTint = when {
                keys.isEmpty() -> Color.White.copy(alpha = 0.9f)
                weakCount == 0 && reusedCount == 0 -> Color(0xFF6EE7B7)
                else -> Color(0xFFFDE68A)
            }

            AuraUnifiedHeroMetricDisplay(
                topLabel = topLabel,
                primaryValue = primaryValue,
                unitSuffix = unitSuffix,
                isArabic = isArabic,
                collapseFraction = collapseFraction,
                topLabelIcon = if (isStealth) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                onTopLabelClick = onToggleStealth,
                statusPillText = statusText,
                statusPillIcon = statusIcon,
                statusPillTint = statusTint,
                onStatusPillClick = {
                    when {
                        keys.isEmpty() -> {
                            editingKey = null
                            showAddOrEditDialog = true
                        }
                        activePinned != null -> onToggleExpandKey(activePinned.first.id)
                        weakCount + reusedCount > 0 -> activeFilter = KeysFilter.WEAK_OR_REUSED
                        else -> activeFilter = KeysFilter.STRONG
                    }
                },
                onSwipeStep = if (deckPageCount > 1) { step ->
                    val next = (deckPagerState.currentPage + step).coerceIn(0, deckPageCount - 1)
                    if (next != deckPagerState.currentPage) {
                        if (realmKey.isNotEmpty()) {
                            VaultDisplayStateStore.setKeysDeckPageIndex(context, realmKey, next)
                            VaultDisplayStateStore.setKeysDeckItemId(context, realmKey, deckItemIds[next])
                        }
                        scope.launch { deckPagerState.animateScrollToPage(next) }
                    }
                } else null
            )
        },
        overlappingDeck = {
            AuraStackedHeroPagerDeck(
                pagerState = deckPagerState,
                cardAccentForPage = { page ->
                    if (page == 0) auditAccent
                    else {
                        val entry = pinnedKeys.getOrNull(page - 1)?.first
                        if (entry != null) VaultAppPresets.resolveForEntry(entry).adaptivePrimary(true)
                        else Color(0xFF8368FC)
                    }
                },
                onPageClick = { page ->
                    if (page == 0) {
                        if (keys.isEmpty()) {
                            editingKey = null
                            showAddOrEditDialog = true
                        } else {
                            activeFilter = if (weakCount + reusedCount > 0) KeysFilter.WEAK_OR_REUSED else KeysFilter.ALL
                        }
                    } else {
                        pinnedKeys.getOrNull(page - 1)?.first?.let { entry ->
                            onToggleExpandKey(entry.id)
                        }
                    }
                }
            ) { page ->
                if (page == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = auditAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = if (isArabic) "الفحص الذكي للأمان" else "Smart Vault Audit",
                                    color = Color.White,
                                    fontFamily = font,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (keys.isEmpty()) {
                                    if (isArabic) "جاهز" else "Ready"
                                } else {
                                    isolateLtr(formatPercent(averageScore, isArabic))
                                },
                                color = auditAccent,
                                fontFamily = font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { if (keys.isEmpty()) 0f else (averageScore / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            color = auditAccent,
                            trackColor = Color.White.copy(alpha = 0.22f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) "قوية: $strongCount • ضعيفة: $weakCount • مكررة: $reusedCount"
                                else "Strong: $strongCount • Weak: $weakCount • Reused: $reusedCount",
                                color = Color.White.copy(alpha = 0.86f),
                                fontFamily = font,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    val item = pinnedKeys.getOrNull(page - 1)
                    if (item != null) {
                        val (entry, analysis) = item
                        val preset = remember(entry.appPresetId, entry.label) {
                            VaultAppPresets.resolveForEntry(entry)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                VaultAppEmblemBadge(preset = preset, size = 42.dp, isArabic = isArabic, showBorder = false)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.label,
                                        color = Color.White,
                                        fontFamily = font,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isStealth) "••••••••" else entry.username.ifBlank { localizedKeyCategory(entry.category, isArabic) },
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontFamily = font,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = isolateLtr("${analysis.score}%"),
                                    color = Color(0xFF6EE7B7),
                                    fontFamily = font,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isArabic) "مثبت ★" else "Pinned ★",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontFamily = font,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        peekingStrip = {
            AuraCompactPeekingStrip(
                leadingLabel = if (isArabic) "خزنة المفاتيح • ${keys.size} حساب" else "Keys Vault • ${keys.size} saved",
                trailingLabel = if (isStealth) "••%" else isolateLtr("${averageScore}%"),
                gradientColors = listOf(Color(0xFF4B21EA), Color(0xFF7B4DFF)),
                isArabic = isArabic,
                onClick = {
                    if (keys.isEmpty()) {
                        editingKey = null
                        showAddOrEditDialog = true
                    }
                }
            )
        }
    ) { sheetTopPadding, sheetBottomPadding ->
        if (layoutInfo.columns >= 2) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .adaptiveContentWidth(dimens.contentMaxWidth)
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(dimens.spacingLg)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(top = sheetTopPadding, bottom = sheetBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    item(key = "keys_quick_actions_tablet") { quickActionsRow() }
                    if (keys.isNotEmpty()) {
                        item(key = "keys_search_filter_tablet") { searchAndFilterBlock() }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(top = sheetTopPadding, bottom = sheetBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    if (filteredItems.isEmpty()) {
                        item(key = "keys_empty_tablet") {
                            LiquidEmptyStateCard(
                                title = if (keys.isEmpty()) {
                                    if (isArabic) "لا توجد حسابات محفوظة بعد" else "No saved accounts yet"
                                } else {
                                    if (isArabic) "لا توجد حسابات مطابقة للتصفية" else "No matching accounts"
                                },
                                description = if (keys.isEmpty()) {
                                    if (isArabic) "احفظ كلمات السر لحساباتك (بريدي موب، إنستغرام، جوجل، ريدوت باي وغيرها) مع تحوّل تلقائي فخم لشكل ولون كل تطبيق."
                                    else "Store usernames & passwords locally with dynamic app-themed animated cards and instant strength analysis."
                                } else {
                                    if (isArabic) "غيّر التصفية أو كلمات البحث لعرض باقي الحسابات."
                                    else "Adjust your search or filter to see more entries."
                                },
                                icon = Icons.Default.Key,
                                iconColor = colors.adaptiveCyan
                            )
                        }
                    } else {
                        items(filteredItems, key = { it.first.id }) { (entry, analysis) ->
                            val isVisible = !isStealth && (entry.id in revealedKeyIds)
                            val isExpanded = entry.id in expandedKeyIds
                            val isSelected = selectedKeyId == entry.id
                            Box(
                                modifier = Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = 380f
                                    )
                                )
                            ) {
                                VaultKeyRowCard(
                                    entry = entry,
                                    analysis = analysis,
                                    isVisible = isVisible,
                                    isExpanded = isExpanded,
                                    isSelected = isSelected,
                                    isStealth = isStealth,
                                    isArabic = isArabic,
                                    onToggleExpand = {
                                        if (selectedKeyId != null) {
                                            onSelectKeyForActions(if (isSelected) null else entry.id)
                                        } else {
                                            onToggleExpandKey(entry.id)
                                        }
                                    },
                                    onToggleReveal = { toggleRevealWithStepUp(entry.id) },
                                    onTogglePin = { onTogglePinKey(entry.id) },
                                    onHoldActions = {
                                        onSelectKeyForActions(if (isSelected) null else entry.id)
                                    },
                                    onCopyUsername = {
                                        if (entry.username.isNotBlank()) {
                                            copyToClipboard(
                                                label = "Username",
                                                text = entry.username,
                                                msg = if (isArabic) "تم نسخ اسم المستخدم ✓" else "Username copied ✓"
                                            )
                                        }
                                    },
                                    onCopySecret = {
                                        copyToClipboard(
                                            label = entry.label,
                                            text = entry.secretValue,
                                            msg = if (isArabic) "تم نسخ كلمة السر ✓" else "Password copied ✓"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .adaptiveContentWidth(dimens.contentMaxWidth),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = sheetTopPadding,
                    bottom = sheetBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
            ) {
                item(key = "keys_quick_actions") {
                    quickActionsRow()
                }
                if (keys.isNotEmpty()) {
                    item(key = "keys_search_filter") { searchAndFilterBlock() }
                }
                if (filteredItems.isEmpty()) {
                    item(key = "keys_empty") {
                        LiquidEmptyStateCard(
                            title = if (keys.isEmpty()) {
                                if (isArabic) "لا توجد حسابات محفوظة بعد" else "No saved accounts yet"
                            } else {
                                if (isArabic) "لا توجد حسابات مطابقة للتصفية" else "No matching accounts"
                            },
                            description = if (keys.isEmpty()) {
                                if (isArabic) "احفظ كلمات السر لحساباتك (بريدي موب، إنستغرام، جوجل، ريدوت باي وغيرها) مع تحوّل تلقائي فخم لشكل ولون كل تطبيق."
                                else "Store usernames & passwords locally with dynamic app-themed animated cards and instant strength analysis."
                            } else {
                                if (isArabic) "غيّر التصفية أو كلمات البحث لعرض باقي الحسابات."
                                else "Adjust your search or filter to see more entries."
                            },
                            icon = Icons.Default.Key,
                            iconColor = colors.adaptiveCyan
                        )
                    }
                } else {
                    items(filteredItems, key = { it.first.id }) { (entry, analysis) ->
                        val isVisible = !isStealth && (entry.id in revealedKeyIds)
                        val isExpanded = entry.id in expandedKeyIds
                        val isSelected = selectedKeyId == entry.id
                        Box(
                            modifier = Modifier.animateItem(
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = 380f
                                )
                            )
                        ) {
                            VaultKeyRowCard(
                                entry = entry,
                                analysis = analysis,
                                isVisible = isVisible,
                                isExpanded = isExpanded,
                                isSelected = isSelected,
                                isStealth = isStealth,
                                isArabic = isArabic,
                                onToggleExpand = {
                                    if (selectedKeyId != null) {
                                        onSelectKeyForActions(if (isSelected) null else entry.id)
                                    } else {
                                        onToggleExpandKey(entry.id)
                                    }
                                },
                                onTogglePin = { onTogglePinKey(entry.id) },
                                onToggleReveal = { toggleRevealWithStepUp(entry.id) },
                                onHoldActions = {
                                    onSelectKeyForActions(if (isSelected) null else entry.id)
                                },
                                onCopyUsername = {
                                    if (entry.username.isNotBlank()) {
                                        copyToClipboard(
                                            label = "Username",
                                            text = entry.username,
                                            msg = if (isArabic) "تم نسخ اسم المستخدم ✓" else "Username copied ✓"
                                        )
                                    }
                                },
                                onCopySecret = {
                                    copyToClipboard(
                                        label = entry.label,
                                        text = entry.secretValue,
                                        msg = if (isArabic) "تم نسخ كلمة السر ✓" else "Password copied ✓"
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
