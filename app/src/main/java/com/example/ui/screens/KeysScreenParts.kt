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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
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
import com.example.data.PasswordAnalysis
import com.example.data.VaultKeyEntry
import com.example.ui.components.AuraPillTextField
import com.example.ui.components.AuraSwipeableActionContainer
import com.example.ui.components.CardHubSurfacePalette
import com.example.ui.components.GlassPill
import com.example.ui.components.LiquidEmptyStateCard
import com.example.ui.components.rememberAuraPalette
import com.example.ui.theme.LiquidGlassTheme

@Composable
internal fun KeysSearchAndFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    activeFilter: KeysFilter,
    onSelectFilter: (KeysFilter) -> Unit,
    totalCount: Int,
    pinnedCount: Int,
    weakCount: Int,
    strongCount: Int,
    expandedCount: Int,
    onCollapseAll: () -> Unit,
    isArabic: Boolean
) {
    val auraPalette = rememberAuraPalette()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AuraPillTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            label = if (isArabic) "ابحث باسم التطبيق، اسم المستخدم أو الملاحظة..."
            else "Search app, username, or note...",
            leadingIcon = Icons.Default.Search,
            trailingContent = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChange("") }) {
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
                text = if (isArabic) "الكل ($totalCount)" else "All ($totalCount)",
                isSelected = activeFilter == KeysFilter.ALL,
                onClick = { onSelectFilter(KeysFilter.ALL) }
            )
            GlassPill(
                text = if (isArabic) "مثبتة ($pinnedCount)" else "Pinned ($pinnedCount)",
                isSelected = activeFilter == KeysFilter.PINNED,
                onClick = { onSelectFilter(KeysFilter.PINNED) }
            )
            GlassPill(
                text = if (isArabic) "ضعيفة ومكررة ($weakCount)" else "Weak / Reused ($weakCount)",
                isSelected = activeFilter == KeysFilter.WEAK_OR_REUSED,
                onClick = { onSelectFilter(KeysFilter.WEAK_OR_REUSED) }
            )
            GlassPill(
                text = if (isArabic) "قوية ($strongCount)" else "Strong ($strongCount)",
                isSelected = activeFilter == KeysFilter.STRONG,
                onClick = { onSelectFilter(KeysFilter.STRONG) }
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
internal fun KeysQuickActionsBar(
    weakPlusReusedCount: Int,
    activeFilter: KeysFilter,
    hubPalette: CardHubSurfacePalette,
    font: FontFamily,
    isArabic: Boolean,
    onAddClick: () -> Unit,
    onTogglePinnedFilter: () -> Unit,
    onToggleAuditFilter: () -> Unit
) {
    val colors = LiquidGlassTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onAddClick,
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
            onClick = onTogglePinnedFilter,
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
            onClick = onToggleAuditFilter,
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
                    tint = if (weakPlusReusedCount > 0) colors.adaptiveAmber else colors.adaptiveEmerald,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "الفحص ($weakPlusReusedCount)" else "Audit ($weakPlusReusedCount)",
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

internal fun LazyListScope.vaultKeyListItems(
    emptyKey: String,
    keysEmpty: Boolean,
    filteredItems: List<Pair<VaultKeyEntry, PasswordAnalysis>>,
    revealedKeyIds: Set<String>,
    expandedKeyIds: Set<String>,
    selectedKeyId: String?,
    openedSwipeKeyId: String?,
    onOpenedSwipeKeyChange: (String?) -> Unit,
    isStealth: Boolean,
    isArabic: Boolean,
    onSelectKeyForActions: (String?) -> Unit,
    onToggleExpandKey: (String) -> Unit,
    onTogglePinKey: (String) -> Unit,
    onEditKey: (VaultKeyEntry) -> Unit,
    onDeleteKeyRequest: (VaultKeyEntry) -> Unit,
    toggleRevealWithStepUp: (String) -> Unit,
    copyToClipboard: (label: String, text: String, msg: String) -> Unit
) {
    if (filteredItems.isEmpty()) {
        item(key = emptyKey) {
            val colors = LiquidGlassTheme.colors
            LiquidEmptyStateCard(
                title = if (keysEmpty) {
                    if (isArabic) "لا توجد حسابات محفوظة بعد" else "No saved accounts yet"
                } else {
                    if (isArabic) "لا توجد حسابات مطابقة للتصفية" else "No matching accounts"
                },
                description = if (keysEmpty) {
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
            val isSwipeOpen = openedSwipeKeyId == entry.id
            Box(
                modifier = Modifier.animateItem(
                    placementSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = 380f
                    )
                )
            ) {
                AuraSwipeableActionContainer(
                    itemKey = entry.id,
                    isOpened = isSwipeOpen,
                    onRevealChange = { open ->
                        if (open) {
                            onOpenedSwipeKeyChange(entry.id)
                        } else if (openedSwipeKeyId == entry.id) {
                            onOpenedSwipeKeyChange(null)
                        }
                    },
                    onEdit = {
                        onOpenedSwipeKeyChange(null)
                        onEditKey(entry)
                    },
                    onDelete = {
                        onOpenedSwipeKeyChange(null)
                        onDeleteKeyRequest(entry)
                    },
                    editTag = "key_edit_${entry.id}",
                    deleteTag = "key_delete_${entry.id}"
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
                            if (openedSwipeKeyId != null) {
                                onOpenedSwipeKeyChange(null)
                            } else if (selectedKeyId != null) {
                                onSelectKeyForActions(if (isSelected) null else entry.id)
                            } else {
                                onToggleExpandKey(entry.id)
                            }
                        },
                        onTogglePin = {
                            onOpenedSwipeKeyChange(null)
                            onTogglePinKey(entry.id)
                        },
                        onToggleReveal = { toggleRevealWithStepUp(entry.id) },
                        onCopyUsername = {
                            if (entry.username.isNotBlank()) {
                                copyToClipboard(
                                    "Username",
                                    entry.username,
                                    if (isArabic) "تم نسخ اسم المستخدم ✓" else "Username copied ✓"
                                )
                            }
                        },
                        onCopySecret = {
                            copyToClipboard(
                                entry.label,
                                entry.secretValue,
                                if (isArabic) "تم نسخ كلمة السر ✓" else "Password copied ✓"
                            )
                        }
                    )
                }
            }
        }
    }
}
