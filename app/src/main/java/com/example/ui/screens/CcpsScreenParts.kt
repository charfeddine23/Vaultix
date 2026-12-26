package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CcpAccountEntry
import com.example.data.HubVaultCodec
import com.example.ui.components.AuraPillTextField
import com.example.ui.components.AuraSwipeableActionContainer
import com.example.ui.components.CardHubSurfacePalette
import com.example.ui.components.GlassPill
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.rememberAuraPalette
import com.example.ui.theme.LiquidGlassTheme

@Composable
internal fun CcpSearchAndFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeFilter: CcpFilter,
    onSelectFilter: (CcpFilter) -> Unit,
    totalCount: Int,
    pinnedCount: Int,
    linkedCount: Int,
    withRipCount: Int,
    expandedCount: Int,
    onCollapseAll: () -> Unit,
    isArabic: Boolean
) {
    val auraPalette = rememberAuraPalette()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AuraPillTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            label = if (isArabic) "ابحث بالاسم، اللقب، رقم الحساب، الهوية البريدية أو الملاحظة..."
            else "Search name, CCP, RIP, or note...",
            leadingIcon = Icons.Default.Search,
            trailingContent = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChange("") }) {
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
                text = if (isArabic) "الكل ($totalCount)" else "All ($totalCount)",
                isSelected = activeFilter == CcpFilter.ALL,
                onClick = { onSelectFilter(CcpFilter.ALL) }
            )
            GlassPill(
                text = if (isArabic) "مثبتة ($pinnedCount)" else "Pinned ($pinnedCount)",
                isSelected = activeFilter == CcpFilter.PINNED,
                onClick = { onSelectFilter(CcpFilter.PINNED) }
            )
            GlassPill(
                text = if (isArabic) "جهات اتصال ($linkedCount)" else "Contacts ($linkedCount)",
                isSelected = activeFilter == CcpFilter.LINKED_CONTACTS,
                onClick = { onSelectFilter(CcpFilter.LINKED_CONTACTS) }
            )
            GlassPill(
                text = if (isArabic) "هوية بريدية ($withRipCount)" else "With RIP ($withRipCount)",
                isSelected = activeFilter == CcpFilter.WITH_RIP,
                onClick = { onSelectFilter(CcpFilter.WITH_RIP) }
            )
            if (expandedCount > 0) {
                GlassPill(
                    text = if (isArabic) "طي الكل ($expandedCount)" else "Collapse ($expandedCount)",
                    isSelected = false,
                    onClick = onCollapseAll
                )
            }
        }
    }
}

@Composable
internal fun CcpQuickActionsBar(
    totalCount: Int,
    linkedCount: Int,
    activeFilter: CcpFilter,
    hubPalette: CardHubSurfacePalette,
    font: FontFamily,
    isArabic: Boolean,
    onAddClick: () -> Unit,
    onTogglePinnedFilter: () -> Unit,
    onToggleContactsFilter: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val canAdd = totalCount < HubVaultCodec.MAX_CCP_PROFILES
        Surface(
            onClick = { if (canAdd) onAddClick() },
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
            onClick = onTogglePinnedFilter,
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
            onClick = onToggleContactsFilter,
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

internal fun LazyListScope.ccpAccountListItems(
    emptyKey: String,
    accountsEmpty: Boolean,
    filteredAccounts: List<CcpAccountEntry>,
    expandedCcpIds: Set<String>,
    hiddenCcpIds: Set<String>,
    selectedCcpId: String?,
    openedSwipeCcpId: String?,
    onOpenedSwipeCcpChange: (String?) -> Unit,
    isStealth: Boolean,
    isArabic: Boolean,
    onSelectCcpForActions: (String?) -> Unit,
    onToggleExpandCcp: (String) -> Unit,
    onToggleHideCcp: (String) -> Unit,
    onTogglePinCcpAccount: (String) -> Unit,
    onEditCcpAccount: (CcpAccountEntry) -> Unit,
    onDeleteCcpAccountRequest: (CcpAccountEntry) -> Unit,
    copyText: (label: String, text: String, toastMessage: String) -> Unit
) {
    if (filteredAccounts.isEmpty()) {
        item(key = emptyKey) {
            val colors = LiquidGlassTheme.colors
            LiquidEmptyStateCard(
                title = if (accountsEmpty) {
                    if (isArabic) "لا توجد حسابات بريدية محفوظة" else "No saved CCP profiles"
                } else {
                    if (isArabic) "لا توجد نتائج مطابقة" else "No matching profiles"
                },
                description = if (accountsEmpty) {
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
            val isSwipeOpen = openedSwipeCcpId == acc.id
            Box(
                modifier = Modifier.animateItem(
                    placementSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 380f
                    )
                )
            ) {
                AuraSwipeableActionContainer(
                    itemKey = acc.id,
                    isOpened = isSwipeOpen,
                    onRevealChange = { open ->
                        if (open) {
                            onOpenedSwipeCcpChange(acc.id)
                        } else if (openedSwipeCcpId == acc.id) {
                            onOpenedSwipeCcpChange(null)
                        }
                    },
                    onEdit = {
                        onOpenedSwipeCcpChange(null)
                        onEditCcpAccount(acc)
                    },
                    onDelete = {
                        onOpenedSwipeCcpChange(null)
                        onDeleteCcpAccountRequest(acc)
                    },
                    editTag = "ccp_edit_${acc.id}",
                    deleteTag = "ccp_delete_${acc.id}"
                ) {
                    CcpAccountCard(
                        account = acc,
                        isExpanded = isExpanded,
                        isSelected = isSelected,
                        isDigitsVisible = isDigitsVisible,
                        isStealth = isStealth,
                        isArabic = isArabic,
                        onToggleExpand = {
                            if (openedSwipeCcpId != null) {
                                onOpenedSwipeCcpChange(null)
                            } else if (selectedCcpId != null) {
                                onSelectCcpForActions(if (isSelected) null else acc.id)
                            } else {
                                onToggleExpandCcp(acc.id)
                            }
                        },
                        onToggleDigitsVisibility = { onToggleHideCcp(acc.id) },
                        onTogglePin = {
                            onOpenedSwipeCcpChange(null)
                            onTogglePinCcpAccount(acc.id)
                        },
                        onCopyName = {
                            copyText(
                                "Name",
                                acc.displayFullName,
                                if (isArabic) "تم نسخ الاسم: ${acc.displayFullName}" else "Name copied ✓"
                            )
                        },
                        onCopyCcp = {
                            val value = if (acc.ccpKey.isNotBlank()) "${acc.ccpNumber} ${acc.ccpKey}" else acc.ccpNumber
                            copyText(
                                "CCP",
                                value,
                                if (isArabic) "تم نسخ رقم الحساب والمفتاح ✓" else "CCP & Clé copied ✓"
                            )
                        },
                        onCopyRip = {
                            copyText(
                                "RIP",
                                acc.ripFull,
                                if (isArabic) "تم نسخ الهوية البريدية ✓" else "RIP copied ✓"
                            )
                        },
                        onCopyPhone = {
                            if (acc.contactPhone.isNotBlank()) {
                                copyText(
                                    "Phone",
                                    acc.contactPhone,
                                    if (isArabic) "تم نسخ رقم الهاتف ✓" else "Phone copied ✓"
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
                                "CCP Profile",
                                fullBlock,
                                if (isArabic) "تم نسخ جميع معطيات الملف ✓" else "All profile data copied ✓"
                            )
                        }
                    )
                }
            }
        }
    }
}
