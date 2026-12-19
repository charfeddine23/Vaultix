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
                add(
                    AuraHubTopAction(
                        icon = Icons.Default.Add,
                        contentDescription = if (isArabic) "إضافة حساب بريدي" else "Add CCP profile",
                        testTag = "ccps_top_add_btn",
                        onClick = {
                            if (accounts.size < HubVaultCodec.MAX_CCP_PROFILES) {
                                onSelectCcpForActions(null)
                                editingAccount = null
                                showAddOrEditDialog = true
                            }
                        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CcpAccountCard(
    account: CcpAccountEntry,
    isExpanded: Boolean,
    isSelected: Boolean,
    isDigitsVisible: Boolean,
    isStealth: Boolean,
    isArabic: Boolean,
    onToggleExpand: () -> Unit,
    onToggleDigitsVisibility: () -> Unit,
    onTogglePin: () -> Unit,
    onHoldActions: () -> Unit,
    onCopyName: () -> Unit,
    onCopyCcp: () -> Unit,
    onCopyRip: () -> Unit,
    onCopyPhone: () -> Unit,
    onCopyAll: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    val haptic = LocalHapticFeedback.current
    val preset = remember(account.appPresetId, account.displayFullName, account.agencyNote) {
        VaultAppPresets.resolveForCcpEntry(account)
    }
    val brandPrimary by animateColorAsState(preset.adaptivePrimary(colors.isDark), tween(320), label = "ccp_bp")

    var copiedCcpRecently by remember { mutableStateOf(false) }
    var copiedRipRecently by remember { mutableStateOf(false) }
    var copiedAllRecently by remember { mutableStateOf(false) }

    // Standardized 0.5s hold (~100ms TapTimeout + 400ms linear progress)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val holdAnim = remember { Animatable(0f) }
    var didTriggerLongPress by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            didTriggerLongPress = false
            holdAnim.snapTo(0f)
            delay(100L)
            holdAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = LinearEasing)
            )
            didTriggerLongPress = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onHoldActions()
        } else {
            holdAnim.snapTo(0f)
            if (didTriggerLongPress) {
                delay(150)
                didTriggerLongPress = false
            }
        }
    }

    LaunchedEffect(copiedCcpRecently) {
        if (copiedCcpRecently) {
            delay(1400)
            copiedCcpRecently = false
        }
    }
    LaunchedEffect(copiedRipRecently) {
        if (copiedRipRecently) {
            delay(1400)
            copiedRipRecently = false
        }
    }
    LaunchedEffect(copiedAllRecently) {
        if (copiedAllRecently) {
            delay(1400)
            copiedAllRecently = false
        }
    }

    val borderCol by animateColorAsState(
        targetValue = when {
            isSelected -> brandPrimary
            holdAnim.value > 0.05f -> brandPrimary
            account.isPinned -> colors.adaptiveAmber.copy(alpha = if (colors.isDark) 0.65f else 0.72f)
            else -> colors.glassBorder
        },
        animationSpec = tween(220),
        label = "ccp_card_border"
    )
    val cardBackground = if (isSelected) {
        brandPrimary.copy(alpha = if (colors.isDark) 0.14f else 0.08f).compositeOver(colors.glassCard)
    } else {
        colors.glassCard
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f - (holdAnim.value * 0.015f)
                scaleX = s
                scaleY = s
            }
            .testTag("ccp_vault_card_${account.id}"),
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        backgroundColor = cardBackground,
        borderColor = borderCol,
        borderWidth = when {
            isSelected -> 1.85.dp
            account.isPinned || holdAnim.value > 0.05f -> 1.35.dp
            else -> 1.dp
        },
        breathingGlow = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = brandPrimary),
                    onClick = {
                        if (didTriggerLongPress) {
                            didTriggerLongPress = false
                        } else {
                            onToggleExpand()
                        }
                    }
                )
        ) {
            // Top 0.5s hold progress indicator
            if (holdAnim.value > 0.04f) {
                LinearProgressIndicator(
                    progress = { holdAnim.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = brandPrimary,
                    trackColor = colors.glassBorderSubtle.copy(alpha = 0.4f)
                )
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                // Minimal Header Row: Person/App Icon + Name + Pin Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VaultAppEmblemBadge(preset = preset, size = 40.dp, isArabic = isArabic, showBorder = false)
                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = account.displayFullName,
                        color = colors.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        lineHeight = 20.sp,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    AnimatedVisibility(visible = isSelected) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = if (isArabic) "محدد" else "Selected",
                                tint = brandPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val hasRip = account.ripFull.isNotBlank()
                    val statusBadgeColor = if (hasRip) colors.adaptiveEmerald else colors.adaptiveCyan
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(statusBadgeColor.copy(alpha = if (colors.isDark) 0.16f else 0.13f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (hasRip) "RIP ✓" else "CCP",
                            color = statusBadgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pin_ccp_${account.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (account.isPinned) colors.adaptiveAmber.copy(alpha = 0.16f)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (account.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isArabic) "تثبيت في الأعلى" else "Pin to top",
                                tint = if (account.isPinned) colors.adaptiveAmber else colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Expanded Structured Utility Rows (single critically damped spring for zero-jank expand/collapse)
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = 220,
                            delayMillis = 35,
                            easing = FastOutSlowInEasing
                        )
                    ) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 380f,
                            visibilityThreshold = IntSize.VisibilityThreshold
                        ),
                        expandFrom = Alignment.Top
                    ),
                    exit = fadeOut(
                        animationSpec = tween(
                            durationMillis = 120,
                            easing = FastOutSlowInEasing
                        )
                    ) + shrinkVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 420f,
                            visibilityThreshold = IntSize.VisibilityThreshold
                        ),
                        shrinkTowards = Alignment.Top
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(10.dp))

                        if (account.hasLinkedContact) {
                            val contactMeta = buildString {
                                append(account.contactName)
                                if (account.contactPhone.isNotBlank()) {
                                    append(" • ${if (isStealth) "••••••" else isolateLtr(account.contactPhone)}")
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.adaptiveEmerald.copy(alpha = 0.10f))
                                    .then(
                                        if (account.contactPhone.isNotBlank()) {
                                            Modifier.clickable { onCopyPhone() }
                                        } else Modifier
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContactPhone,
                                    contentDescription = null,
                                    tint = colors.adaptiveEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = contactMeta,
                                    color = colors.adaptiveEmerald,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (account.ccpNumber.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassSurface)
                                    .border(
                                        width = 0.9.dp,
                                        color = if (copiedCcpRecently) colors.adaptiveEmerald.copy(alpha = 0.80f)
                                        else colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        copiedCcpRecently = true
                                        onCopyCcp()
                                    }
                                    .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "الحساب البريدي • المفتاح" else "CCP • CLÉ",
                                        color = brandPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (isArabic) 0.sp else 0.5.sp
                                    )
                                    val ccpDisplay = if (!isDigitsVisible) "••••••••••" else buildString {
                                        append(account.ccpNumber)
                                        if (account.ccpKey.isNotBlank()) {
                                            append(if (isArabic) "   (${account.ccpKey})" else "   Clé ${account.ccpKey}")
                                        }
                                    }
                                    AnimatedContent(
                                        targetState = ccpDisplay,
                                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                                        label = "ccp_digits_anim"
                                    ) { textVal ->
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = textVal,
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = onToggleDigitsVisibility, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            imageVector = if (isDigitsVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (isArabic) "إظهار/إخفاء" else "Show/Hide",
                                            tint = brandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            copiedCcpRecently = true
                                            onCopyCcp()
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (copiedCcpRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = if (isArabic) "نسخ رقم الحساب" else "Copy CCP",
                                            tint = if (copiedCcpRecently) colors.adaptiveEmerald else brandPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (account.ripFull.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.glassSurface)
                                    .border(
                                        width = 0.9.dp,
                                        color = if (copiedRipRecently) colors.adaptiveEmerald.copy(alpha = 0.85f)
                                        else colors.glassBorderSubtle,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        copiedRipRecently = true
                                        onCopyRip()
                                    }
                                    .padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "الهوية البريدية (بريد الجزائر)" else "RIP (ALGÉRIE POSTE)",
                                        color = colors.adaptiveEmerald,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (isArabic) 0.sp else 0.5.sp
                                    )
                                    val ripDisplay = if (!isDigitsVisible) "007 99999 •••••••••• ••" else {
                                        HubVaultCodec.formatRipGrouped(account.ripFull)
                                    }
                                    AnimatedContent(
                                        targetState = ripDisplay,
                                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                                        label = "rip_digits_anim"
                                    ) { textVal ->
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = textVal,
                                                color = colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        copiedRipRecently = true
                                        onCopyRip()
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (copiedRipRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                        contentDescription = if (isArabic) "نسخ الهوية البريدية" else "Copy RIP",
                                        tint = colors.adaptiveEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Note + Quick Utility Footer Actions (48dp touch targets)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (account.agencyNote.isNotBlank()) {
                                Text(
                                    text = account.agencyNote,
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.glassSurface)
                                        .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                                        .clickable { onCopyName() }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = brandPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isArabic) "نسخ الاسم" else "Copy Name",
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (copiedAllRecently) colors.adaptiveEmerald.copy(alpha = 0.20f)
                                        else brandPrimary.copy(alpha = 0.14f)
                                    )
                                    .border(
                                        0.8.dp,
                                        if (copiedAllRecently) colors.adaptiveEmerald.copy(alpha = 0.55f)
                                        else brandPrimary.copy(alpha = 0.38f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        copiedAllRecently = true
                                        onCopyAll()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (copiedAllRecently) Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = if (copiedAllRecently) colors.adaptiveEmerald else brandPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (copiedAllRecently) {
                                        if (isArabic) "تم النسخ ✓" else "Copied ✓"
                                    } else {
                                        if (isArabic) "نسخ الكل" else "Copy All"
                                    },
                                    color = if (copiedAllRecently) colors.adaptiveEmerald else brandPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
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
private fun AddOrEditCcpAccountDialog(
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

