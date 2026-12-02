package com.saku.app.ui.pockets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.AssetItem
import com.saku.app.data.PocketFundingSource
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.common.AssetAvatar
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.transaction.RupiahDigitsVisualTransformation

private val AllocatorTabularStyle = TextStyle(fontFeatureSettings = "tnum")

internal data class PocketFundingDraftValidation(
    val totalAllocated: Long,
    val totalMaxCombined: Long,
    val sources: List<PocketFundingSource>,
    val overAllocatedAssetIds: Set<String>,
    val hasAtLeastOnePositiveSource: Boolean,
    val isValid: Boolean
)

/**
 * Computes maximum allocatable limit per asset when creating or editing a pocket.
 * For editing an existing pocket, an asset's already-spent quota from this pocket remains part of
 * its total limit while its unspent remaining quota is bounded by [availableBalanceForAsset].
 */
internal fun computeMaxAllocatableByAsset(
    assets: List<AssetItem>,
    existingSources: List<PocketFundingSource>,
    availableBalanceForAsset: (String) -> Long
): Map<String, Long> {
    val existingSpentMap = existingSources.associate { it.assetId to it.spentAmount }
    return assets.associate { asset ->
        val alreadySpent = existingSpentMap[asset.id] ?: 0L
        val available = availableBalanceForAsset(asset.id).coerceAtLeast(0L)
        asset.id to (alreadySpent + available)
    }
}

internal fun validatePocketFundingDraft(
    selectedAssetOrder: List<String>,
    allocationsByAssetId: Map<String, String>,
    maxAllocatableByAssetId: Map<String, Long>
): PocketFundingDraftValidation {
    val sources = mutableListOf<PocketFundingSource>()
    val overAllocated = mutableSetOf<String>()
    var totalAllocated = 0L
    var totalMaxCombined = 0L

    selectedAssetOrder.distinct().forEach { assetId ->
        val maxForAsset = maxAllocatableByAssetId[assetId] ?: 0L
        totalMaxCombined += maxForAsset
        val rawDigits = allocationsByAssetId[assetId].orEmpty().filter { it.isDigit() }
        val amount = rawDigits.take(12).toLongOrNull() ?: 0L
        if (amount > maxForAsset) {
            overAllocated.add(assetId)
        }
        if (amount > 0L) {
            totalAllocated += amount
            sources += PocketFundingSource(assetId = assetId, allocatedAmount = amount)
        }
    }

    val hasPositive = sources.isNotEmpty()
    val isValid = hasPositive && overAllocated.isEmpty() && totalAllocated <= totalMaxCombined
    return PocketFundingDraftValidation(
        totalAllocated = totalAllocated,
        totalMaxCombined = totalMaxCombined,
        sources = sources,
        overAllocatedAssetIds = overAllocated,
        hasAtLeastOnePositiveSource = hasPositive,
        isValid = isValid
    )
}

@Composable
internal fun PocketFundingAllocatorSection(
    assets: List<AssetItem>,
    selectedAssetOrder: List<String>,
    allocationsByAssetId: Map<String, String>,
    maxAllocatableByAssetId: Map<String, Long>,
    validation: PocketFundingDraftValidation,
    isEn: Boolean,
    onToggleAsset: (String) -> Unit,
    onAllocationChange: (String, String) -> Unit,
    onAddAssetClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val amountTransformation = remember { RupiahDigitsVisualTransformation() }
    val selectableAssets = remember(assets, selectedAssetOrder, maxAllocatableByAssetId) {
        assets.filter { asset ->
            asset.amount > 0L ||
                (maxAllocatableByAssetId[asset.id] ?: 0L) > 0L ||
                asset.id in selectedAssetOrder
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEn) "Asset Funding Sources" else "Sumber Dana dari Aset",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                Text(
                    text = if (isEn) {
                        "Pick 1 or more assets and set each amount (cannot exceed asset balance)."
                    } else {
                        "Pilih 1 atau lebih aset dan atur nominalnya (tidak melebihi saldo bebas aset)."
                    },
                    fontSize = 11.sp,
                    color = sakuColors.textSecondary,
                    lineHeight = 15.sp
                )
            }
        }

        if (selectableAssets.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.surfaceVariant)
                    .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isEn) {
                        "No asset balance is available to fund this pocket yet."
                    } else {
                        "Belum ada aset bersaldo yang bisa dipakai untuk mengisi kantong."
                    },
                    fontSize = 12.5.sp,
                    color = sakuColors.textSecondary,
                    lineHeight = 18.sp
                )
                if (onAddAssetClick != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(sakuColors.pillBg)
                            .clickable(onClick = onAddAssetClick)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.btnAddAsset,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.pillText
                        )
                    }
                }
            }
        } else {
            selectableAssets.forEach { asset ->
                val isSelected = asset.id in selectedAssetOrder
                val maxForAsset = maxAllocatableByAssetId[asset.id] ?: 0L
                val canEnable = isSelected || maxForAsset > 0L
                val rawDigits = allocationsByAssetId[asset.id].orEmpty().filter { it.isDigit() }
                val currentAmount = rawDigits.take(12).toLongOrNull() ?: 0L
                val isOverAsset = isSelected && asset.id in validation.overAllocatedAssetIds
                val orderBadge = if (isSelected) selectedAssetOrder.indexOf(asset.id) + 1 else 0

                val borderColor = when {
                    isOverAsset -> SakuExpenseRed
                    isSelected -> sakuColors.title
                    else -> sakuColors.border
                }
                val cardBg = if (isSelected) sakuColors.surface else sakuColors.surfaceVariant.copy(alpha = 0.7f)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (canEnable) 1f else 0.58f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = canEnable, role = Role.Checkbox) {
                                onToggleAsset(asset.id)
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AssetAvatar(
                                iconKey = asset.iconKey,
                                customIconPath = asset.customIconPath,
                                contentDescription = asset.name,
                                size = 36.dp,
                                cornerRadius = 10.dp,
                                presetBgColor = if (isSelected) sakuColors.pillBg else sakuColors.trackBg,
                                presetTintColor = if (isSelected) sakuColors.pillText else sakuColors.textSecondary
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (maxForAsset > 0L) {
                                        if (isEn) {
                                            "Available: ${formatRupiah(maxForAsset)}"
                                        } else {
                                            "Tersedia: ${formatRupiah(maxForAsset)}"
                                        }
                                    } else {
                                        if (isEn) {
                                            "No free balance left"
                                        } else {
                                            "Dana bebas habis"
                                        }
                                    },
                                    fontSize = 11.sp,
                                    color = if (maxForAsset > 0L) sakuColors.textSecondary else SakuExpenseRed,
                                    style = AllocatorTabularStyle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) sakuColors.title else Color.Transparent)
                                .border(
                                    width = 1.5.dp,
                                    color = if (isSelected) sakuColors.title else sakuColors.border,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Text(
                                    text = "$orderBadge",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.chipActiveText,
                                    style = AllocatorTabularStyle
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = isSelected) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = rawDigits,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(12)
                                    onAllocationChange(asset.id, digits)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                isError = isOverAsset,
                                visualTransformation = amountTransformation,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                prefix = {
                                    Text(
                                        text = "Rp ",
                                        fontWeight = FontWeight.Bold,
                                        color = sakuColors.textSecondary
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "0",
                                        color = sakuColors.textMuted
                                    )
                                },
                                textStyle = AllocatorTabularStyle.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = sakuColors.surfaceVariant,
                                    unfocusedContainerColor = sakuColors.surfaceVariant,
                                    errorContainerColor = sakuColors.surfaceVariant,
                                    focusedBorderColor = sakuColors.title,
                                    unfocusedBorderColor = sakuColors.border,
                                    errorBorderColor = SakuExpenseRed,
                                    focusedTextColor = sakuColors.textDark,
                                    unfocusedTextColor = sakuColors.textDark,
                                    errorTextColor = SakuExpenseRed
                                )
                            )

                            if (isOverAsset) {
                                Text(
                                    text = if (isEn) {
                                        "Exceeds available asset funds (max ${formatRupiah(maxForAsset)})"
                                    } else {
                                        "Melebihi dana bebas aset (maks ${formatRupiah(maxForAsset)})"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SakuExpenseRed,
                                    style = AllocatorTabularStyle
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val quickSteps = listOf(
                                    (if (isEn) "+100k" else "+100rb") to 100_000L,
                                    (if (isEn) "+500k" else "+500rb") to 500_000L,
                                    (if (isEn) "+1M" else "+1 Jt") to 1_000_000L
                                )
                                quickSteps.forEach { (label, delta) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(sakuColors.trackBg)
                                            .border(1.dp, sakuColors.border, RoundedCornerShape(9.dp))
                                            .clickable(enabled = maxForAsset > 0L) {
                                                val nextVal = (currentAmount + delta).coerceAtMost(maxForAsset)
                                                onAllocationChange(asset.id, nextVal.toString())
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sakuColors.textDark,
                                            style = AllocatorTabularStyle
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(sakuColors.pillBg)
                                        .border(1.dp, SakuEmerald.copy(alpha = 0.5f), RoundedCornerShape(9.dp))
                                        .clickable(enabled = maxForAsset > 0L) {
                                            onAllocationChange(asset.id, maxForAsset.toString())
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isEn) "Max" else "Maks",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sakuColors.pillText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedAssetOrder.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(sakuColors.pillBg.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) {
                            "Combined limit (${selectedAssetOrder.size} assets)"
                        } else {
                            "Gabungan (${selectedAssetOrder.size} aset)"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = sakuColors.pillText
                    )
                    AutoFitSingleLineText(
                        text = "${formatRupiah(validation.totalAllocated)} / ${formatRupiah(validation.totalMaxCombined)}",
                        color = if (validation.overAllocatedAssetIds.isNotEmpty()) SakuExpenseRed else sakuColors.pillText,
                        maxFontSize = 12.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
