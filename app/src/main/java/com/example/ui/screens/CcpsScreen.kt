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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.data.UserSettings
import com.example.data.VaultAppPresets
import com.example.ui.components.AppPresetPickerDialog
import com.example.ui.components.AuraHeroSurfaceCard
import com.example.ui.components.AuraPillTextField
import com.example.ui.components.AuraVioletActionButton
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.ProvideFullBlurDialogSurface
import com.example.ui.components.SafeCenteredDialogBackdrop
import com.example.ui.components.VaultixEdgeToEdgeDialog
import com.example.ui.theme.solidOver
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.VaultAppBrandBackdrop
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.components.openAppContactsPermissionSettings
import com.example.ui.components.adaptivePrimary
import com.example.ui.components.hubDisplayFont
import com.example.ui.components.rememberAuraPalette
import com.example.ui.components.rememberContactPickerFlow
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.ArabicStrings
import com.example.ui.i18n.LocalStealthMode
import com.example.ui.i18n.formatPercent
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.LocalAdaptiveDimens
import com.example.ui.theme.LocalAdaptiveTypography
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
import com.example.ui.theme.contrastInk
import com.example.ui.theme.adaptiveContentWidth
import kotlinx.coroutines.launch

private enum class CcpFilter {
    ALL,
    PINNED,
    LINKED_CONTACTS,
    WITH_RIP
}

@Composable
fun CcpsScreen(
    userSettings: UserSettings,
    expandedCcpIds: Set<String> = emptySet(),
    hiddenCcpIds: Set<String> = emptySet(),
    selectedCcpId: String? = null,
    onSelectCcpForActions: (String?) -> Unit = {},
    editRequestedCcpId: String? = null,
    onConsumeEditRequest: () -> Unit = {},
    externalAddCcpRequestToken: Int = 0,
    onConsumeAddCcpRequest: () -> Unit = {},
    onToggleExpandCcp: (String) -> Unit = {},
    onToggleHideCcp: (String) -> Unit = {},
    onCollapseAllCcps: () -> Unit = {},
    onAddCcpAccount: (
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
    ) -> Unit,
    onUpdateCcpAccount: (
        accountId: String,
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
    ) -> Unit,
    onTogglePinCcpAccount: (String) -> Unit,
    onDeleteCcpAccount: (String) -> Unit,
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
    val layoutInfo = com.example.ui.theme.LocalAdaptiveLayoutInfo.current
    val dimens = LocalAdaptiveDimens.current
    val typo = LocalAdaptiveTypography.current
    val context = LocalContext.current

    val accounts = remember(userSettings.ccpAccountsJson) {
        HubVaultCodec.parseCcpAccounts(userSettings.ccpAccountsJson)
    }

    val pinnedCount = remember(accounts) { accounts.count { it.isPinned } }
    val linkedCount = remember(accounts) { accounts.count { it.hasLinkedContact } }
    val withRipCount = remember(accounts) { accounts.count { it.ripFull.isNotBlank() } }

    val realmKey = LocalVaultRealmKey.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember(realmKey) {
        mutableStateOf(VaultDisplayStateStore.resolveEnum(VaultDisplayStateStore.getCcpsActiveFilter(context, realmKey), CcpFilter.ALL))
    }
    LaunchedEffect(realmKey, activeFilter) {
        if (realmKey.isNotEmpty()) VaultDisplayStateStore.setCcpsActiveFilter(context, realmKey, activeFilter.name)
    }

    val filteredAccounts by remember(accounts, searchQuery, activeFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            accounts.filter { acc ->
                val matchesSearch = q.isEmpty() ||
                    acc.displayFullName.lowercase().contains(q) ||
                    acc.ccpNumber.contains(q) ||
                    acc.ripFull.contains(q) ||
                    acc.agencyNote.lowercase().contains(q) ||
                    acc.contactName.lowercase().contains(q) ||
                    acc.contactPhone.contains(q) ||
                    acc.appPresetId.lowercase().contains(q)
                val matchesFilter = when (activeFilter) {
                    CcpFilter.ALL -> true
                    CcpFilter.PINNED -> acc.isPinned
                    CcpFilter.LINKED_CONTACTS -> acc.hasLinkedContact
                    CcpFilter.WITH_RIP -> acc.ripFull.isNotBlank()
                }
                matchesSearch && matchesFilter
            }
        }
    }

    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<CcpAccountEntry?>(null) }

    LaunchedEffect(editRequestedCcpId, accounts) {
        val requestedId = editRequestedCcpId
        if (requestedId != null) {
            val match = accounts.find { it.id == requestedId }
            if (match != null) {
                editingAccount = match
                showAddOrEditDialog = true
            }
            onConsumeEditRequest()
        }
    }

    LaunchedEffect(externalAddCcpRequestToken) {
        if (externalAddCcpRequestToken > 0) {
            editingAccount = null
            showAddOrEditDialog = true
            onConsumeAddCcpRequest()
        }
    }

    if (showAddOrEditDialog) {
        AddOrEditCcpAccountDialog(
            existing = editingAccount,
            secureScreenshots = userSettings.screenshotProtectionEnabled,
            isAtCapacity = editingAccount == null && accounts.size >= HubVaultCodec.MAX_CCP_PROFILES,
            onDismiss = {
                showAddOrEditDialog = false
                editingAccount = null
            },
            onSave = { first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId ->
                val target = editingAccount
                if (target == null) {
                    onAddCcpAccount(first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId)
                } else {
                    onUpdateCcpAccount(target.id, first, last, ccp, key, rip, note, cName, cUri, cPhone, pinned, appPresetId)
                }
                showAddOrEditDialog = false
                editingAccount = null
            }
        )
    }

    fun copyText(label: String, text: String, toastMessage: String) {
        com.example.security.ClipboardSecurityHelper.copySensitiveText(context, label, text)
        val suffix = if (isArabic) "يُمسح بعد 45ث" else "auto-clears in 45s"
        android.widget.Toast.makeText(context, "$toastMessage • $suffix", android.widget.Toast.LENGTH_SHORT).show()
    }

    val font = hubDisplayFont(isArabic)
    val auraPalette = rememberAuraPalette()
    val hubPalette = rememberCardHubPalette(colors.isDark)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = selectedCcpId != null) {
        onSelectCcpForActions(null)
    }

    val featuredAccounts = remember(accounts) {
        val pinned = accounts.filter { it.isPinned }
        (if (pinned.isNotEmpty()) pinned else accounts).take(5)
    }
    val deckItemIds = remember(featuredAccounts) {
        listOf("summary") + featuredAccounts.map { "ccp_${it.id}" }
    }
    val deckPageCount = deckItemIds.size
    val initialDeckPage = remember(realmKey, deckItemIds) {
        if (realmKey.isNotEmpty()) {
            VaultDisplayStateStore.resolveStickyWindowIndex(
                itemIds = deckItemIds,
                savedItemId = VaultDisplayStateStore.getCcpsDeckItemId(context, realmKey),
                savedIndex = VaultDisplayStateStore.getCcpsDeckPageIndex(context, realmKey)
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
                savedItemId = VaultDisplayStateStore.getCcpsDeckItemId(context, realmKey),
                savedIndex = VaultDisplayStateStore.getCcpsDeckPageIndex(context, realmKey)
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
                VaultDisplayStateStore.setCcpsDeckPageIndex(context, realmKey, page)
                VaultDisplayStateStore.setCcpsDeckItemId(context, realmKey, deckItemIds[page])
            }
    }

    val ripRatio = if (accounts.isEmpty()) 0f else (withRipCount.toFloat() / accounts.size.toFloat()).coerceIn(0f, 1f)
    val ripPercent = (ripRatio * 100).toInt()
    val dirAccent = when {
        accounts.isEmpty() -> Color(0xFFC4B5FD)
        ripPercent >= 80 -> Color(0xFF6EE7B7)
        ripPercent > 0 -> Color(0xFF93C5FD)
        else -> Color(0xFFFDE68A)
    }

    val ccpSearchAndFilter: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AuraPillTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = if (isArabic) "ابحث بالاسم، اللقب، رقم الحساب، الهوية البريدية أو الملاحظة..."
                else "Search name, CCP, RIP, or note...",
                leadingIcon = Icons.Default.Search,
                trailingContent = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isArabic) "مسح البحث" else "Clear search",
                                tint = auraPalette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                modifier = Modifier.testTag("ccp_search_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassPill(
                    text = if (isArabic) "الكل (${accounts.size})" else "All (${accounts.size})",
                    isSelected = activeFilter == CcpFilter.ALL,
                    onClick = { activeFilter = CcpFilter.ALL }
                )
                GlassPill(
                    text = if (isArabic) "مثبتة ($pinnedCount)" else "Pinned ($pinnedCount)",
                    isSelected = activeFilter == CcpFilter.PINNED,
                    onClick = { activeFilter = CcpFilter.PINNED }
                )
                GlassPill(
                    text = if (isArabic) "جهات اتصال ($linkedCount)" else "Contacts ($linkedCount)",
                    isSelected = activeFilter == CcpFilter.LINKED_CONTACTS,
                    onClick = { activeFilter = CcpFilter.LINKED_CONTACTS }
                )
                GlassPill(
                    text = if (isArabic) "هوية بريدية ($withRipCount)" else "With RIP ($withRipCount)",
                    isSelected = activeFilter == CcpFilter.WITH_RIP,
                    onClick = { activeFilter = CcpFilter.WITH_RIP }
                )
                if (expandedCcpIds.isNotEmpty()) {
                    GlassPill(
                        text = if (isArabic) "طي الكل (${expandedCcpIds.size})" else "Collapse (${expandedCcpIds.size})",
                        isSelected = false,
                        onClick = onCollapseAllCcps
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
            val canAdd = accounts.size < HubVaultCodec.MAX_CCP_PROFILES
            Surface(
                onClick = {
                    if (canAdd) {
                        onSelectCcpForActions(null)
                        editingAccount = null
                        showAddOrEditDialog = true
                    }
                },
                shape = CircleShape,
                color = if (canAdd) hubPalette.actionPillBg else hubPalette.actionPillBg.copy(alpha = 0.5f),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("add_ccp_button")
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
                        text = if (isArabic) "إضافة حساب" else "Add Profile",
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
                    activeFilter = if (activeFilter == CcpFilter.PINNED) CcpFilter.ALL else CcpFilter.PINNED
                },
                shape = CircleShape,
                color = if (activeFilter == CcpFilter.PINNED) hubPalette.linkViolet.copy(alpha = 0.16f) else hubPalette.actionPillBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (isArabic) "المثبتة" else "Pinned filter",
                        tint = if (activeFilter == CcpFilter.PINNED) hubPalette.linkViolet else hubPalette.actionPillContent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Surface(
                onClick = {
                    activeFilter = if (activeFilter == CcpFilter.LINKED_CONTACTS) CcpFilter.ALL else CcpFilter.LINKED_CONTACTS
                },
                shape = CircleShape,
                color = if (activeFilter == CcpFilter.LINKED_CONTACTS) colors.adaptiveCyan.copy(alpha = 0.16f) else hubPalette.actionPillBg,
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
                        imageVector = Icons.Default.ContactPhone,
                        contentDescription = null,
                        tint = if (linkedCount > 0) colors.adaptiveCyan else hubPalette.actionPillContent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "جهات ($linkedCount)" else "Contacts ($linkedCount)",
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

    AuraUnifiedHubScaffold(
        modifier = modifier,
        backdropInvalidationKey = listOf(deckPagerState.currentPage, accounts.size, withRipCount, selectedCcpId),
        topBar = {
            val actions = buildList {
                if (hasAppUpdateAvailable) {
                    add(
                        AuraHubTopAction(
                            icon = Icons.Default.SystemUpdate,
                            contentDescription = if (isArabic) "تحديث متاح" else "Update available",
                            hasBadgeDot = true,
                            testTag = "ccps_top_update_btn",
                            onClick = onOpenUpdateDialog
                        )
                    )
                }
                add(
                    AuraHubTopAction(
                        icon = if (isStealth) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (isArabic) "وضع التخفي" else "Toggle stealth",
                        isHighlighted = isStealth,
                        testTag = "ccps_top_stealth_btn",
                        onClick = onToggleStealth
                    )
                )
            }
            AuraUnifiedHubTopBar(
                title = if (isArabic) "الحسابات البريدية" else "CCP's",
                avatarUrl = userAvatarUrl,
                displayName = userDisplayName,
                isArabic = isArabic,
                actions = actions,
                onAvatarClick = onOpenDrawer,
                hasContextualActions = selectedCcpId != null,
                onContextualEdit = onContextualEdit,
                onContextualDelete = onContextualDelete,
                onClearContextualActions = onClearContextualActions
            )
        },
        heroMetric = { collapseFraction ->
            val page = deckPagerState.currentPage.coerceIn(0, (deckPageCount - 1).coerceAtLeast(0))
            val activeAcc = if (page > 0) featuredAccounts.getOrNull(page - 1) else null

            val topLabel = if (activeAcc != null) {
                activeAcc.displayFullName
            } else {
                if (isArabic) "دليل البريد • ${accounts.size} / ${HubVaultCodec.MAX_CCP_PROFILES}" else "CCP Directory • ${accounts.size} / ${HubVaultCodec.MAX_CCP_PROFILES}"
            }

            val primaryVal = when {
                activeAcc != null && isStealth -> "••••••"
                activeAcc != null -> activeAcc.ccpNumber.ifBlank { activeAcc.ripFull.takeLast(8).ifBlank { "—" } }
                isStealth -> "••"
                else -> "${accounts.size}"
            }
            val unitSuffix = when {
                activeAcc != null && !isStealth && activeAcc.ccpKey.isNotBlank() -> activeAcc.ccpKey
                activeAcc != null -> ""
                else -> if (isArabic) "ملف" else "profiles"
            }

            val statusText = when {
                accounts.isEmpty() -> if (isArabic) "+ أضف أول حساب بريدي أو RIP" else "+ Add your first CCP / RIP profile"
                activeAcc != null -> {
                    when {
                        activeAcc.ripFull.isNotBlank() ->
                            if (isArabic) "اضغط لنسخ RIP" else "Tap to copy RIP"
                        activeAcc.ccpNumber.isNotBlank() ->
                            if (isArabic) "اضغط لنسخ رقم CCP" else "Tap to copy CCP"
                        else ->
                            if (isArabic) "اضغط لعرض التفاصيل" else "Tap to view details"
                    }
                }
                else -> if (isArabic) "تغطية RIP: $ripPercent% • جهات اتصال: $linkedCount" else "RIP coverage: $ripPercent% • Contacts: $linkedCount"
            }

            AuraUnifiedHeroMetricDisplay(
                topLabel = topLabel,
                primaryValue = primaryVal,
                unitSuffix = unitSuffix,
                isArabic = isArabic,
                collapseFraction = collapseFraction,
                topLabelIcon = if (isStealth) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                onTopLabelClick = onToggleStealth,
                statusPillText = statusText,
                statusPillIcon = when {
                    accounts.isEmpty() -> Icons.Default.Add
                    activeAcc != null -> Icons.Default.ContentCopy
                    else -> Icons.Default.AccountBalance
                },
                statusPillTint = dirAccent,
                onStatusPillClick = {
                    when {
                        accounts.isEmpty() -> {
                            editingAccount = null
                            showAddOrEditDialog = true
                        }
                        activeAcc != null -> {
                            if (activeAcc.ripFull.isNotBlank()) {
                                copyText(
                                    label = "RIP",
                                    text = activeAcc.ripFull,
                                    toastMessage = if (isArabic) "تم نسخ الهوية البريدية ✓" else "RIP copied ✓"
                                )
                            } else if (activeAcc.ccpNumber.isNotBlank()) {
                                val value = if (activeAcc.ccpKey.isNotBlank()) "${activeAcc.ccpNumber} ${activeAcc.ccpKey}" else activeAcc.ccpNumber
                                copyText(
                                    label = "CCP",
                                    text = value,
                                    toastMessage = if (isArabic) "تم نسخ رقم الحساب والمفتاح ✓" else "CCP & Clé copied ✓"
                                )
                            } else {
                                onToggleExpandCcp(activeAcc.id)
                            }
                        }
                        else -> {
                            activeFilter = if (activeFilter == CcpFilter.WITH_RIP) CcpFilter.ALL else CcpFilter.WITH_RIP
                        }
                    }
                },
                onSwipeStep = if (deckPageCount > 1) { step ->
                    val next = (deckPagerState.currentPage + step).coerceIn(0, deckPageCount - 1)
                    if (next != deckPagerState.currentPage) {
                        if (realmKey.isNotEmpty()) {
                            VaultDisplayStateStore.setCcpsDeckPageIndex(context, realmKey, next)
                            VaultDisplayStateStore.setCcpsDeckItemId(context, realmKey, deckItemIds[next])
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
                    if (page == 0) dirAccent
                    else {
                        val acc = featuredAccounts.getOrNull(page - 1)
                        if (acc != null) VaultAppPresets.resolveForCcpEntry(acc).adaptivePrimary(true)
                        else Color(0xFF8368FC)
                    }
                },
                onPageClick = { page ->
                    if (page == 0) {
                        if (accounts.isEmpty()) {
                            editingAccount = null
                            showAddOrEditDialog = true
                        } else {
                            activeFilter = CcpFilter.ALL
                        }
                    } else {
                        featuredAccounts.getOrNull(page - 1)?.let { acc ->
                            onToggleExpandCcp(acc.id)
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
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = dirAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = if (isArabic) "ملخص دليل الحسابات" else "CCP Directory Summary",
                                    color = Color.White,
                                    fontFamily = font,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = isolateLtr(formatPercent(ripPercent, isArabic)),
                                color = dirAccent,
                                fontFamily = font,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        LinearProgressIndicator(
                            progress = { ripRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            color = dirAccent,
                            trackColor = Color.White.copy(alpha = 0.22f)
                        )

                        Text(
                            text = if (isArabic) "مثبتة: $pinnedCount • جهات اتصال: $linkedCount • RIP: $withRipCount"
                            else "Pinned: $pinnedCount • Contacts: $linkedCount • RIP: $withRipCount",
                            color = Color.White.copy(alpha = 0.86f),
                            fontFamily = font,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val acc = featuredAccounts.getOrNull(page - 1)
                    if (acc != null) {
                        val preset = remember(acc.appPresetId, acc.displayFullName, acc.agencyNote) {
                            VaultAppPresets.resolveForCcpEntry(acc)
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
                                        text = acc.displayFullName,
                                        color = Color.White,
                                        fontFamily = font,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subText = if (isStealth) {
                                        "••••••••"
                                    } else {
                                        when {
                                            acc.ripFull.isNotBlank() -> "RIP •••• ${acc.ripFull.takeLast(6)}"
                                            acc.ccpNumber.isNotBlank() -> "CCP ${acc.ccpNumber}"
                                            else -> acc.contactPhone.ifBlank { "CCP" }
                                        }
                                    }
                                    Text(
                                        text = isolateLtr(subText),
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontFamily = font,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (acc.isPinned) {
                                Text(
                                    text = if (isArabic) "مثبت ★" else "Pinned ★",
                                    color = Color(0xFFFDE68A),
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
                leadingLabel = if (isArabic) "الحسابات البريدية • ${accounts.size} ملف" else "CCP's • ${accounts.size} saved",
                trailingLabel = isolateLtr("$withRipCount RIP"),
                gradientColors = listOf(Color(0xFF4B21EA), Color(0xFF7B4DFF)),
                isArabic = isArabic,
                onClick = {
                    if (accounts.isEmpty()) {
                        editingAccount = null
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
                    item(key = "ccp_quick_actions_tablet") { quickActionsRow() }
                    if (accounts.isNotEmpty()) {
                        item(key = "ccp_search_tablet") { ccpSearchAndFilter() }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    contentPadding = PaddingValues(top = sheetTopPadding, bottom = sheetBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingMd)
                ) {
                    if (filteredAccounts.isEmpty()) {
                        item(key = "ccp_empty_tablet") {
                            LiquidEmptyStateCard(
                                title = if (accounts.isEmpty()) {
                                    if (isArabic) "لا توجد حسابات بريدية محفوظة" else "No saved CCP profiles"
                                } else {
                                    if (isArabic) "لا توجد نتائج مطابقة" else "No matching profiles"
                                },
                                description = if (accounts.isEmpty()) {
                                    if (isArabic) "أضف حتى 1000 شخص (الاسم، ربط بجهة اتصال، الحساب البريدي والمفتاح، والهوية البريدية) مع تحوّل تلقائي فخم لشكل ولون كل وعاء."
                                    else "Store up to 1,000 CCP & RIP profiles with app-themed animated cards, linked contacts, and one-tap copy."
                                } else {
                                    if (isArabic) "جرّب تغيير التصفية أو البحث باسم آخر."
                                    else "Adjust your filter or search terms."
                                },
                                icon = Icons.Default.AccountBalance,
                                iconColor = colors.adaptiveCyan
                            )
                        }
                    } else {
                        items(filteredAccounts, key = { it.id }) { acc ->
                            val isExpanded = acc.id in expandedCcpIds
                            val isDigitsVisible = !isStealth && (acc.id !in hiddenCcpIds)
                            val isSelected = selectedCcpId == acc.id
                            Box(
                                modifier = Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = 380f
                                    )
                                )
                            ) {
                                CcpAccountCard(
                                    account = acc,
                                    isExpanded = isExpanded,
                                    isSelected = isSelected,
                                    isDigitsVisible = isDigitsVisible,
                                    isStealth = isStealth,
                                    isArabic = isArabic,
                                    onToggleExpand = {
                                        if (selectedCcpId != null) {
                                            onSelectCcpForActions(if (isSelected) null else acc.id)
                                        } else {
                                            onToggleExpandCcp(acc.id)
                                        }
                                    },
                                    onToggleDigitsVisibility = { onToggleHideCcp(acc.id) },
                                    onTogglePin = { onTogglePinCcpAccount(acc.id) },
                                    onHoldActions = {
                                        onSelectCcpForActions(if (isSelected) null else acc.id)
                                    },
                                    onCopyName = {
                                        copyText(
                                            label = "Name",
                                            text = acc.displayFullName,
                                            toastMessage = if (isArabic) "تم نسخ الاسم: ${acc.displayFullName}" else "Name copied ✓"
                                        )
                                    },
                                    onCopyCcp = {
                                        val value = if (acc.ccpKey.isNotBlank()) "${acc.ccpNumber} ${acc.ccpKey}" else acc.ccpNumber
                                        copyText(
                                            label = "CCP",
                                            text = value,
                                            toastMessage = if (isArabic) "تم نسخ رقم الحساب والمفتاح ✓" else "CCP & Clé copied ✓"
                                        )
                                    },
                                    onCopyRip = {
                                        copyText(
                                            label = "RIP",
                                            text = acc.ripFull,
                                            toastMessage = if (isArabic) "تم نسخ الهوية البريدية ✓" else "RIP copied ✓"
                                        )
                                    },
                                    onCopyPhone = {
                                        if (acc.contactPhone.isNotBlank()) {
                                            copyText(
                                                label = "Phone",
                                                text = acc.contactPhone,
                                                toastMessage = if (isArabic) "تم نسخ رقم الهاتف ✓" else "Phone copied ✓"
                                            )
                                        }
                                    },
                                    onCopyAll = {
                                        val fullBlock = buildString {
                                            append(acc.displayFullName)
                                            if (acc.ccpNumber.isNotBlank()) {
                                                append("\nCCP: ${acc.ccpNumber}")
                                                if (acc.ccpKey.isNotBlank()) append(" | Clé: ${acc.ccpKey}")
                                            }
                                            if (acc.ripFull.isNotBlank()) append("\nRIP: ${acc.ripFull}")
                                            if (acc.contactPhone.isNotBlank()) append("\nTel: ${acc.contactPhone}")
                                            if (acc.agencyNote.isNotBlank()) append("\nNote: ${acc.agencyNote}")
                                        }
                                        copyText(
                                            label = "CCP Profile",
                                            text = fullBlock,
                                            toastMessage = if (isArabic) "تم نسخ جميع معطيات الملف ✓" else "All profile data copied ✓"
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
                item(key = "ccp_quick_actions") { quickActionsRow() }
                if (accounts.isNotEmpty()) {
                    item(key = "ccp_search") { ccpSearchAndFilter() }
                }
                if (filteredAccounts.isEmpty()) {
                    item(key = "ccp_empty") {
                        LiquidEmptyStateCard(
                            title = if (accounts.isEmpty()) {
                                if (isArabic) "لا توجد حسابات بريدية محفوظة" else "No saved CCP profiles"
                            } else {
                                if (isArabic) "لا توجد نتائج مطابقة" else "No matching profiles"
                            },
                            description = if (accounts.isEmpty()) {
                                if (isArabic) "أضف حتى 1000 شخص (الاسم، ربط بجهة اتصال، الحساب البريدي والمفتاح، والهوية البريدية) مع تحوّل تلقائي فخم لشكل ولون كل وعاء."
                                else "Store up to 1,000 CCP & RIP profiles with app-themed animated cards, linked contacts, and one-tap copy."
                            } else {
                                if (isArabic) "جرّب تغيير التصفية أو البحث باسم آخر."
                                else "Adjust your filter or search terms."
                            },
                            icon = Icons.Default.AccountBalance,
                            iconColor = colors.adaptiveCyan
                        )
                    }
                } else {
                    items(filteredAccounts, key = { it.id }) { acc ->
                        val isExpanded = acc.id in expandedCcpIds
                        val isDigitsVisible = !isStealth && (acc.id !in hiddenCcpIds)
                        val isSelected = selectedCcpId == acc.id
                        Box(
                            modifier = Modifier.animateItem(
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = 380f
                                )
                            )
                        ) {
                            CcpAccountCard(
                                account = acc,
                                isExpanded = isExpanded,
                                isSelected = isSelected,
                                isDigitsVisible = isDigitsVisible,
                                isStealth = isStealth,
                                isArabic = isArabic,
                                onToggleExpand = {
                                    if (selectedCcpId != null) {
                                        onSelectCcpForActions(if (isSelected) null else acc.id)
                                    } else {
                                        onToggleExpandCcp(acc.id)
                                    }
                                },
                                onToggleDigitsVisibility = { onToggleHideCcp(acc.id) },
                                onTogglePin = { onTogglePinCcpAccount(acc.id) },
                                onHoldActions = {
                                    onSelectCcpForActions(if (isSelected) null else acc.id)
                                },
                                onCopyName = {
                                    copyText(
                                        label = "Name",
                                        text = acc.displayFullName,
                                        toastMessage = if (isArabic) "تم نسخ الاسم: ${acc.displayFullName}" else "Name copied ✓"
                                    )
                                },
                                onCopyCcp = {
                                    val value = if (acc.ccpKey.isNotBlank()) "${acc.ccpNumber} ${acc.ccpKey}" else acc.ccpNumber
                                    copyText(
                                        label = "CCP",
                                        text = value,
                                        toastMessage = if (isArabic) "تم نسخ رقم الحساب والمفتاح ✓" else "CCP & Clé copied ✓"
                                    )
                                },
                                onCopyRip = {
                                    copyText(
                                        label = "RIP",
                                        text = acc.ripFull,
                                        toastMessage = if (isArabic) "تم نسخ الهوية البريدية ✓" else "RIP copied ✓"
                                    )
                                },
                                onCopyPhone = {
                                    if (acc.contactPhone.isNotBlank()) {
                                        copyText(
                                            label = "Phone",
                                            text = acc.contactPhone,
                                            toastMessage = if (isArabic) "تم نسخ رقم الهاتف ✓" else "Phone copied ✓"
                                        )
                                    }
                                },
                                onCopyAll = {
                                    val fullBlock = buildString {
                                        append(acc.displayFullName)
                                        if (acc.ccpNumber.isNotBlank()) {
                                            append("\nCCP: ${acc.ccpNumber}")
                                            if (acc.ccpKey.isNotBlank()) append(" | Clé: ${acc.ccpKey}")
                                        }
                                        if (acc.ripFull.isNotBlank()) append("\nRIP: ${acc.ripFull}")
                                        if (acc.contactPhone.isNotBlank()) append("\nTel: ${acc.contactPhone}")
                                        if (acc.agencyNote.isNotBlank()) append("\nNote: ${acc.agencyNote}")
                                    }
                                    copyText(
                                        label = "CCP Profile",
                                        text = fullBlock,
                                        toastMessage = if (isArabic) "تم نسخ جميع معطيات الملف ✓" else "All profile data copied ✓"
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


