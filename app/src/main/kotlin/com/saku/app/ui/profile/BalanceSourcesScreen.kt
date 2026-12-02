package com.saku.app.ui.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetItem
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.AssetAvatar
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuMintLight
import com.saku.app.ui.theme.sakuColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BalanceSourcesScreen(
    onNavigateBack: () -> Unit = {},
    onSaveSuccess: (() -> Unit)? = null,
    dataRepository: DataRepository? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val assetsData by resolvedRepository.assetsData.collectAsState()
    val assets = assetsData.assets

    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val sakuColors = LocalSakuColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    val initialSelectedIds = remember(assets) {
        assets.filter { it.includeInBalance }.map { it.id }.toSet()
    }
    var selectedIds by remember(initialSelectedIds) {
        mutableStateOf(initialSelectedIds)
    }
    val hasChanges = selectedIds != initialSelectedIds
    val previewTotal = remember(assets, selectedIds) {
        assets.filter { it.id in selectedIds }.sumOf { it.amount }
    }
    val cashLiquidIds = remember(assets) {
        assets.filter {
            it.assetClass == AssetClass.CASH || it.assetClass == AssetClass.CASH_RESERVE
        }.map { it.id }.toSet()
    }
    val allAssetIds = remember(assets) {
        assets.map { it.id }.toSet()
    }

    SakuAdaptiveFormScaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    ProfileSubPageHeader(
                        title = strings.balanceSourceTitle,
                        backDescription = strings.back,
                        onBackClick = onNavigateBack
                    )
                }
            }

            // 2. Compact Summary Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = sakuColors.cardBg,
                        border = BorderStroke(1.dp, sakuColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEn) "Active Home Balance" else "Saldo Beranda Aktif",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = sakuColors.textSecondary
                                )
                                Text(
                                    text = if (isEn) {
                                        "${selectedIds.size} of ${assets.size} assets included"
                                    } else {
                                        "${selectedIds.size} dari ${assets.size} aset dihitung"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.primary
                                )
                            }

                            AutoFitSingleLineText(
                                text = formatRupiah(previewTotal),
                                color = sakuColors.textDark,
                                maxFontSize = 24.sp,
                                minFontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 3. Minimalist Asset List Header + Quick Select Presets + Unified Checklist Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (assets.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEn) "Asset List" else "Daftar Aset",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textSecondary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BalancePresetChip(
                                        label = strings.balanceSourcesPresetAll,
                                        isSelected = allAssetIds.isNotEmpty() && selectedIds == allAssetIds,
                                        onClick = { selectedIds = allAssetIds }
                                    )
                                    BalancePresetChip(
                                        label = strings.balanceSourcesPresetCash,
                                        isSelected = cashLiquidIds.isNotEmpty() && selectedIds == cashLiquidIds,
                                        onClick = { selectedIds = cashLiquidIds }
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = if (isEn) "Asset List" else "Daftar Aset",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textSecondary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = sakuColors.cardBg,
                            border = BorderStroke(1.dp, sakuColors.cardBorder)
                        ) {
                            if (assets.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.balanceSourcesEmpty,
                                        fontSize = 13.sp,
                                        color = sakuColors.textSecondary,
                                        lineHeight = 19.sp
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    assets.forEachIndexed { index, asset ->
                                        val isSelected = asset.id in selectedIds
                                        BalanceSourceAssetRow(
                                            asset = asset,
                                            isSelected = isSelected,
                                            onToggle = {
                                                selectedIds = if (isSelected) {
                                                    selectedIds - asset.id
                                                } else {
                                                    selectedIds + asset.id
                                                }
                                            }
                                        )
                                        if (index < assets.lastIndex) {
                                            SettingDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Concise Note & Conditional Save Button
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = strings.balanceSourcesNote,
                            fontSize = 12.sp,
                            color = sakuColors.textSecondary,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )

                        AnimatedVisibility(
                            visible = assets.isNotEmpty() && hasChanges,
                            enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
                        ) {
                            Button(
                                onClick = {
                                    resolvedRepository.setAssetsIncludedInBalance(selectedIds)
                                    (onSaveSuccess ?: onNavigateBack).invoke()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sakuColors.chipActiveBg,
                                    contentColor = sakuColors.chipActiveText
                                )
                            ) {
                                Text(
                                    text = strings.saveSettingsBtn,
                                    fontSize = 15.sp,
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
private fun BalancePresetChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isDark = sakuColors.isDark
    val bgColor = if (isSelected) {
        if (isDark) SakuEmerald.copy(alpha = 0.2f) else SakuMintLight
    } else {
        sakuColors.surface
    }
    val borderColor = if (isSelected) SakuEmerald else sakuColors.border
    val textColor = if (isSelected) {
        if (isDark) SakuEmeraldLight else SakuDarkGreen
    } else {
        sakuColors.textSecondary
    }

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor, RoundedCornerShape(999.dp))
            .border(1.dp, borderColor, RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun BalanceSourceAssetRow(
    asset: AssetItem,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val isDark = sakuColors.isDark
    val contentAlpha = if (isSelected) 1f else 0.62f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
                .alpha(contentAlpha),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AssetAvatar(
                iconKey = asset.iconKey,
                customIconPath = asset.customIconPath,
                contentDescription = asset.name,
                size = 36.dp,
                cornerRadius = 10.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = asset.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (asset.institution.isNotBlank() && asset.institution != "-") {
                    Text(
                        text = asset.institution,
                        fontSize = 12.sp,
                        color = sakuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = formatRupiah(asset.amount),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                modifier = Modifier.alpha(contentAlpha)
            )

            Switch(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = if (isDark) SakuEmerald else SakuDarkGreen,
                    uncheckedThumbColor = if (isDark) sakuColors.textSecondary else Color.White,
                    uncheckedTrackColor = sakuColors.trackBg,
                    uncheckedBorderColor = sakuColors.border
                )
            )
        }
    }
}

@Preview(name = "Balance Sources - Light Mode", device = Devices.PIXEL_7)
@Composable
private fun BalanceSourcesScreenPreview() {
    SAKUTheme(darkTheme = false) {
        BalanceSourcesScreen()
    }
}

@Preview(name = "Balance Sources - Dark Mode", device = Devices.PIXEL_7)
@Composable
private fun BalanceSourcesScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        BalanceSourcesScreen()
    }
}
