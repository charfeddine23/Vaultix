package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CcpAccountEntry
import com.example.data.VaultAppPresets
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.i18n.formatPercent
import com.example.ui.i18n.isolateLtr

@Composable
internal fun CcpOverlappingDeckCard(
    page: Int,
    ripPercent: Int,
    ripRatio: Float,
    pinnedCount: Int,
    linkedCount: Int,
    withRipCount: Int,
    dirAccent: Color,
    featuredAccounts: List<CcpAccountEntry>,
    isArabic: Boolean,
    isStealth: Boolean,
    font: FontFamily
) {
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
