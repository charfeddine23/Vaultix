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
import androidx.compose.material.icons.filled.Security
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
import com.example.data.PasswordAnalysis
import com.example.data.VaultAppPresets
import com.example.data.VaultKeyEntry
import com.example.ui.components.VaultAppEmblemBadge
import com.example.ui.i18n.formatPercent
import com.example.ui.i18n.isolateLtr

@Composable
internal fun KeysOverlappingDeckCard(
    page: Int,
    keysEmpty: Boolean,
    averageScore: Int,
    strongCount: Int,
    weakCount: Int,
    reusedCount: Int,
    auditAccent: Color,
    pinnedKeys: List<Pair<VaultKeyEntry, PasswordAnalysis>>,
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
                    text = if (keysEmpty) {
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
                progress = { if (keysEmpty) 0f else (averageScore / 100f).coerceIn(0f, 1f) },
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
