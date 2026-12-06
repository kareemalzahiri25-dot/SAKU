package com.saku.app.ui.assets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.AssetItem
import com.saku.app.data.AssetsOverviewData
import com.saku.app.data.BrandAssetLogo
import com.saku.app.data.CustomAssetIcon
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.AssetAvatar
import com.saku.app.ui.common.AssetIconPickerSection
import com.saku.app.ui.common.EmptySectionStateCard
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatCompactRupiah
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
import com.saku.app.ui.transaction.RupiahDigitsVisualTransformation

private val AssetTabularStyle = TextStyle(fontFeatureSettings = "tnum")

/** Emits the My Assets portfolio hero card and adaptive holdings grid inside a LazyColumn. */
fun LazyListScope.assetsPortfolioItems(
    assetsData: AssetsOverviewData,
    columns: Int,
    maxContentWidth: Dp,
    horizontalPadding: Dp,
    isEn: Boolean,
    emptyTitle: String,
    emptyDescription: String,
    addAssetLabel: String,
    onAddAssetClick: () -> Unit,
    onAssetClick: (AssetItem) -> Unit
) {
    item(key = "assets_net_worth_hero") {
        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = horizontalPadding) {
            TotalNetWorthCard(data = assetsData)
        }
    }

    item(key = "assets_list_header") {
        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = horizontalPadding) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Asset List" else "Daftar Aset",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (assetsData.assets.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(sakuColors.pillBg)
                            .clickable(role = Role.Button, onClick = onAddAssetClick)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = addAssetLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.pillText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    if (assetsData.assets.isEmpty()) {
        item(key = "assets_empty_state") {
            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = horizontalPadding) {
                EmptySectionStateCard(
                    iconRes = SakuIcons.AssetBank,
                    title = emptyTitle,
                    description = emptyDescription,
                    primaryLabel = addAssetLabel,
                    onPrimaryClick = onAddAssetClick
                )
            }
        }
    } else {
        item(key = "assets_holdings_grid") {
            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = horizontalPadding) {
                AssetHoldingsGrid(
                    assets = assetsData.assets,
                    columns = columns,
                    onAssetClick = onAssetClick
                )
            }
        }
    }
}

@Composable
fun TotalNetWorthCard(
    data: AssetsOverviewData,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val isDark = sakuColors.isDark
    val totalAllocated = data.assets.sumOf { it.allocatedToPockets.coerceAtLeast(0L) }
    val totalFree = data.assets.sumOf { it.availableForAllocation.coerceAtLeast(0L) }
    val totalBase = totalAllocated + totalFree

    val allocatedPercent = if (totalBase > 0L) {
        (((totalAllocated * 100L) + (totalBase / 2L)) / totalBase).toInt().coerceIn(0, 100)
    } else {
        0
    }
    val freePercent = if (totalBase > 0L) (100 - allocatedPercent).coerceIn(0, 100) else 0
    val freeFraction = if (totalBase > 0L) (totalFree.toFloat() / totalBase.toFloat()).coerceIn(0f, 1f) else 0f
    val allocatedFraction = if (totalBase > 0L) (1f - freeFraction).coerceIn(0f, 1f) else 0f

    val freeColor = if (isDark) SakuEmeraldLight else SakuEmerald
    val allocatedColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    val freeBadgeBg = if (isDark) SakuEmerald.copy(alpha = 0.20f) else Color(0xFFECFDF5)
    val allocatedBadgeBg = if (isDark) Color(0xFF2563EB).copy(alpha = 0.22f) else Color(0xFFEFF6FF)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(22.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.surface, RoundedCornerShape(22.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(22.dp))
            .padding(20.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(14.dp)
                        .background(freeColor, RoundedCornerShape(2.dp))
                )
                Text(
                    text = strings.totalNetWorth.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.textSecondary,
                    letterSpacing = 0.6.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            AutoFitSingleLineText(
                text = formatRupiah(data.totalNetWorth),
                color = sakuColors.title,
                maxFontSize = 28.sp,
                minFontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(freeColor, CircleShape)
                    )
                    Text(
                        text = if (isEn) "$freePercent% Free Funds" else "$freePercent% Dana Bebas",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = freeColor,
                        style = AssetTabularStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isEn) "In Pockets $allocatedPercent%" else "Di Kantong $allocatedPercent%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = allocatedColor,
                        style = AssetTabularStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(allocatedColor, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(sakuColors.trackBg),
                horizontalArrangement = if (freeFraction > 0.001f && allocatedFraction > 0.001f) {
                    Arrangement.spacedBy(2.dp)
                } else {
                    Arrangement.Start
                }
            ) {
                if (freeFraction > 0.001f) {
                    Box(
                        modifier = Modifier
                            .weight(freeFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(freeColor)
                    )
                }
                if (allocatedFraction > 0.001f) {
                    Box(
                        modifier = Modifier
                            .weight(allocatedFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(allocatedColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NetWorthSummaryTile(
                    label = if (isEn) "Free Funds" else "Dana Bebas",
                    amount = totalFree,
                    iconRes = SakuIcons.AssetWallet,
                    accentColor = freeColor,
                    badgeBg = freeBadgeBg,
                    modifier = Modifier.weight(1f)
                )
                NetWorthSummaryTile(
                    label = if (isEn) "In Pockets" else "Di Kantong",
                    amount = totalAllocated,
                    iconRes = SakuIcons.Pockets,
                    accentColor = allocatedColor,
                    badgeBg = allocatedBadgeBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NetWorthSummaryTile(
    label: String,
    amount: Long,
    iconRes: Int,
    accentColor: Color,
    badgeBg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(sakuColors.surfaceVariant, RoundedCornerShape(14.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(badgeBg, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        AutoFitSingleLineText(
            text = formatRupiah(amount),
            color = sakuColors.title,
            maxFontSize = 15.sp,
            minFontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AssetHoldingsGrid(
    assets: List<AssetItem>,
    onAssetClick: (AssetItem) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 2
) {
    val safeCols = columns.coerceIn(1, 4)
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        assets.chunked(safeCols).forEach { rowAssets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowAssets.forEach { asset ->
                    AssetBentoTile(
                        asset = asset,
                        isEn = isEn,
                        onClick = { onAssetClick(asset) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(safeCols - rowAssets.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AssetBentoTile(
    asset: AssetItem,
    isEn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = sakuColors.isDark
    val freeFraction = if (asset.amount > 0L) {
        (asset.availableForAllocation.toFloat() / asset.amount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val freeBarColor = when {
        freeFraction <= 0f -> Color.Transparent
        freeFraction < 0.25f -> if (isDark) Color(0xFFFBBF24) else SakuAmber
        else -> if (isDark) SakuEmeraldLight else SakuEmerald
    }
    val freeTextColor = when {
        asset.availableForAllocation <= 0L -> SakuExpenseRed
        isDark -> SakuEmeraldLight
        else -> SakuEmerald
    }

    Box(
        modifier = modifier
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(18.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(18.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssetAvatar(
                    iconKey = asset.iconKey,
                    customIconPath = asset.customIconPath,
                    contentDescription = asset.name,
                    size = 40.dp,
                    cornerRadius = 11.dp
                )
                Icon(
                    painter = painterResource(id = SakuIcons.ChevronRight),
                    contentDescription = null,
                    tint = sakuColors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = asset.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                AutoFitSingleLineText(
                    text = formatRupiah(asset.amount),
                    color = sakuColors.title,
                    maxFontSize = 15.5.sp,
                    minFontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(sakuColors.trackBg)
            ) {
                if (freeFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(freeFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(freeBarColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp),
                contentAlignment = Alignment.TopStart
            ) {
                if (asset.allocatedToPockets <= 0L) {
                    AutoFitSingleLineText(
                        text = if (isEn) "100% Free Funds" else "100% Dana Bebas",
                        color = if (asset.amount > 0L) freeTextColor else sakuColors.textSecondary,
                        maxFontSize = 11.sp,
                        minFontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        AutoFitSingleLineText(
                            text = if (isEn) {
                                "Pockets: ${formatCompactRupiah(asset.allocatedToPockets, true)}"
                            } else {
                                "Kantong: ${formatCompactRupiah(asset.allocatedToPockets, false)}"
                            },
                            color = sakuColors.textSecondary,
                            maxFontSize = 11.sp,
                            minFontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.fillMaxWidth()
                        )
                        AutoFitSingleLineText(
                            text = if (isEn) {
                                "Free: ${formatCompactRupiah(asset.availableForAllocation, true)}"
                            } else {
                                "Bebas: ${formatCompactRupiah(asset.availableForAllocation, false)}"
                            },
                            color = freeTextColor,
                            maxFontSize = 11.sp,
                            minFontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAssetBottomSheet(
    asset: AssetItem,
    linkedPocketNames: List<String>,
    customIcons: List<CustomAssetIcon>,
    brandLogos: List<BrandAssetLogo>,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, String?) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameInput by remember(asset.id) { mutableStateOf(asset.name) }
    var amountInput by remember(asset.id) { mutableLongStateOf(asset.amount) }
    var amountText by remember(asset.id) {
        mutableStateOf(if (asset.amount > 0L) asset.amount.toString() else "")
    }
    var selectedIconKey by remember(asset.id) { mutableStateOf(asset.iconKey) }
    var selectedCustomIconPath by remember(asset.id) { mutableStateOf(asset.customIconPath) }
    var confirmDelete by remember(asset.id) { mutableStateOf(false) }

    val amountTransformation = remember { RupiahDigitsVisualTransformation() }
    val trimmedName = nameInput.trim()
    val hasChanges = trimmedName.isNotEmpty() && (
        trimmedName != asset.name ||
            amountInput != asset.amount ||
            selectedIconKey != asset.iconKey ||
            selectedCustomIconPath != asset.customIconPath
        )

    val quickDeltas = listOf(
        Pair(if (isEn) "-500k" else "-500rb", -500_000L),
        Pair(if (isEn) "+500k" else "+500rb", 500_000L),
        Pair(if (isEn) "+1M" else "+1 Jt", 1_000_000L)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sakuColors.surface,
        contentColor = sakuColors.textDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AssetAvatar(
                    iconKey = selectedIconKey,
                    customIconPath = selectedCustomIconPath,
                    contentDescription = nameInput.ifBlank { asset.name },
                    size = 44.dp,
                    cornerRadius = 12.dp
                )
                Text(
                    text = strings.manageAssetTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
            }

            AssetIconPickerSection(
                selectedIconKey = selectedIconKey,
                selectedCustomIconPath = selectedCustomIconPath,
                customIcons = customIcons,
                brandLogos = brandLogos,
                isEn = isEn,
                onSelectBuiltinIcon = { iconKey ->
                    selectedIconKey = iconKey
                    selectedCustomIconPath = null
                },
                onSelectCustomIcon = { customIcon ->
                    selectedCustomIconPath = customIcon.imagePath
                },
                showUploadButton = false,
                compact = true
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.assetNameLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (isEn) "e.g. BRI, BCA, GoPay" else "Contoh: BRI, BCA, GoPay",
                            fontSize = 13.sp,
                            color = sakuColors.textMuted
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = sakuColors.surfaceVariant,
                        unfocusedContainerColor = sakuColors.surfaceVariant,
                        focusedBorderColor = sakuColors.title,
                        unfocusedBorderColor = sakuColors.border,
                        focusedTextColor = sakuColors.textDark,
                        unfocusedTextColor = sakuColors.textDark
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isEn) "Balance Amount" else "Nilai Saldo",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(13)
                        amountText = digitsOnly
                        amountInput = digitsOnly.toLongOrNull() ?: 0L
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ManageAssetAmountInput"),
                    singleLine = true,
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
                            text = if (isEn) "e.g. 500.000" else "Contoh: 500.000",
                            fontSize = 14.sp,
                            color = sakuColors.textMuted
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    textStyle = AssetTabularStyle.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = sakuColors.surfaceVariant,
                        unfocusedContainerColor = sakuColors.surfaceVariant,
                        focusedBorderColor = sakuColors.title,
                        unfocusedBorderColor = sakuColors.border,
                        focusedTextColor = sakuColors.textDark,
                        unfocusedTextColor = sakuColors.textDark
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickDeltas.forEach { (label, delta) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(sakuColors.surfaceVariant)
                                .border(1.dp, sakuColors.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    amountInput = (amountInput + delta).coerceIn(0L, 9_999_999_999_999L)
                                    amountText = if (amountInput > 0L) amountInput.toString() else ""
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark,
                                style = AssetTabularStyle
                            )
                        }
                    }
                }
            }

            if (linkedPocketNames.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(sakuColors.surfaceVariant)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (isEn) {
                            "Linked to pockets: ${linkedPocketNames.joinToString(", ")}"
                        } else {
                            "Digunakan di kantong: ${linkedPocketNames.joinToString(", ")}"
                        },
                        fontSize = 12.sp,
                        color = sakuColors.textSecondary,
                        lineHeight = 17.sp
                    )
                }
            }

            AnimatedVisibility(
                visible = hasChanges,
                enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(sakuColors.title)
                        .clickable {
                            onSave(
                                trimmedName.ifEmpty { asset.name },
                                amountInput.coerceAtLeast(0L),
                                selectedIconKey,
                                selectedCustomIconPath
                            )
                        }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.saveChangesBtn,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.chipActiveText
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.logoutBg)
                    .border(1.dp, sakuColors.logoutBorder, RoundedCornerShape(14.dp))
                    .clickable {
                        if (confirmDelete) onDelete() else confirmDelete = true
                    }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (confirmDelete) strings.deleteAssetConfirmBtn else strings.deleteAssetBtn,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.logoutText
                )
            }
        }
    }
}
