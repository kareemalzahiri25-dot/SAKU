package com.saku.app.ui.pockets

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetItem
import com.saku.app.data.AssetsOverviewData
import com.saku.app.data.CategoryType
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.PocketsOverviewData
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizeAssetBadge
import com.saku.app.data.localization.localizeAssetClass
import com.saku.app.data.localization.localizePocketCategory
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.localization.localizeStatus
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveGridColumns
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.SakuBottomNavigation
import com.saku.app.ui.main.formatCompactRupiah
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuDarkGreen
import com.saku.app.ui.theme.SakuDarkGreenBorder
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
import kotlinx.coroutines.launch

private val TabularStyle = TextStyle(fontFeatureSettings = "tnum")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketsAndAssetsScreen(
    initialTab: Int = 0,
    onNavigateToCreatePocket: () -> Unit = {},
    onNavigateToAddAsset: () -> Unit = {},
    onNavigateToAdd: () -> Unit = {},
    onNavigateToHome: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedRepository = remember(dataRepository, context) {
        if (dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var selectedCategory by remember { mutableStateOf(PocketCategory.ALL) }
    var selectedAssetClass by remember { mutableStateOf<AssetClass?>(null) }
    var editingPocket by remember { mutableStateOf<PocketDetailItem?>(null) }
    var editingAsset by remember { mutableStateOf<AssetItem?>(null) }

    val pocketsData by resolvedRepository.pocketsData.collectAsState()
    val assetsData by resolvedRepository.assetsData.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val strings = LocalAppStrings.current
    val fontScale = LocalDensity.current.fontScale

    SakuAdaptiveMainScaffold(
        selectedTab = 1,
        onTabSelected = { tabIndex ->
            when (tabIndex) {
                0 -> onNavigateToHome()
                1 -> { /* already here */ }
                2 -> onNavigateToReports()
                3 -> onNavigateToProfile()
            }
        },
        onFabClick = onNavigateToAdd,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 1040.dp else 680.dp
        val railWidth = if (adaptive.useNavigationRail) 88.dp else 0.dp
        val gridAvailableWidth = (adaptive.maxWidth - railWidth).coerceAtMost(maxContentWidth) - (hPad * 2)
        val pocketColumns = adaptiveGridColumns(
            availableWidth = gridAvailableWidth,
            minItemWidth = 152.dp,
            spacing = 12.dp,
            maxColumns = 4,
            fontScale = fontScale
        )
        val assetClassColumns = adaptiveGridColumns(
            availableWidth = gridAvailableWidth,
            minItemWidth = 148.dp,
            spacing = 12.dp,
            maxColumns = 4,
            fontScale = fontScale
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Header Row: Title & Action Button
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.pocketsAndAssetsTitle,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(12.dp))

                        // Button Action Switch (+ Buat Kantong vs + Tambah Aset)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(sakuColors.pillBg)
                                .clickable {
                                    if (selectedTab == 0) onNavigateToCreatePocket() else onNavigateToAddAsset()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (selectedTab == 0) strings.btnCreatePocket else strings.btnAddAsset,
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

            // 2. Segmented Slider Track [Kantong Anggaran | Aset Saya]
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(sakuColors.pillBg, RoundedCornerShape(20.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SegmentedTabButton(
                            label = strings.tabBudgetPockets,
                            isSelected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedTabButton(
                            label = strings.tabMyAssets,
                            isSelected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. TAB CONTENT
            if (selectedTab == 0) {
                // ==========================================
                // TAB 0: KANTONG ANGGARAN (Gauge Hero & Adaptive Envelope Grid)
                // ==========================================

                // Budget Health Gauge Hero Card
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        TotalBudgetOverviewCard(data = pocketsData)
                    }
                }

                // Category Filter Chips with counts (edge-to-edge scrollable)
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(PocketCategory.values()) { cat ->
                                val isSelected = selectedCategory == cat
                                val count = if (cat == PocketCategory.ALL) {
                                    pocketsData.pockets.size
                                } else {
                                    pocketsData.pockets.count { it.category == cat }
                                }
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(if (isSelected) sakuColors.title else sakuColors.surface)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) sakuColors.title else sakuColors.border,
                                            shape = RoundedCornerShape(15.dp)
                                        )
                                        .clickable { selectedCategory = cat }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${strings.localizePocketCategory(cat)} ($count)",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) sakuColors.chipActiveText else sakuColors.textSecondary,
                                        style = TabularStyle,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // Filtered Pockets Grid (Adaptive columns + trailing Create Pocket tile)
                val filteredPockets = if (selectedCategory == PocketCategory.ALL) {
                    pocketsData.pockets
                } else {
                    pocketsData.pockets.filter { it.category == selectedCategory }
                }

                if (filteredPockets.isEmpty()) {
                    item {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            EmptySectionStateCard(
                                iconRes = SakuIcons.Pockets,
                                title = strings.emptyPocketsTitle,
                                description = strings.emptyPocketsDesc,
                                primaryLabel = strings.btnCreatePocket,
                                onPrimaryClick = onNavigateToCreatePocket,
                                secondaryLabel = strings.resetFilterBtn,
                                onSecondaryClick = { selectedCategory = PocketCategory.ALL }
                            )
                        }
                    }
                } else {
                    val gridRows = (filteredPockets.map<PocketDetailItem, PocketDetailItem?> { it } + null).chunked(pocketColumns)
                    items(
                        items = gridRows,
                        key = { row -> row.joinToString("_") { it?.id ?: "create_pocket_tile" } }
                    ) { rowCells ->
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowCells.forEach { cell ->
                                    if (cell != null) {
                                        DetailedPocketCard(
                                            pocket = cell,
                                            onClick = { editingPocket = cell },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        CreatePocketGridTile(
                                            onClick = onNavigateToCreatePocket,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                repeat(pocketColumns - rowCells.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                // ==========================================
                // TAB 1: ASET SAYA (Wealth Portfolio & Bento)
                // ==========================================

                // Dark Forest Net Worth Hero Card
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        TotalNetWorthCard(data = assetsData)
                    }
                }

                // Asset Class Allocation Header + Adaptive Bento Grid
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.assetClassMixTitle,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                if (selectedAssetClass != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(sakuColors.pillBg)
                                            .clickable { selectedAssetClass = null }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.allAssetClassesChip,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sakuColors.pillText,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            AssetClassBentoGrid(
                                data = assetsData,
                                selectedClass = selectedAssetClass,
                                onSelectClass = { assetClass ->
                                    selectedAssetClass = if (selectedAssetClass == assetClass) null else assetClass
                                },
                                columns = assetClassColumns
                            )
                        }
                    }
                }

                val filteredAssets = if (selectedAssetClass == null) {
                    assetsData.assets
                } else {
                    assetsData.assets.filter { it.assetClass == selectedAssetClass }
                }

                // Portfolio Accounts Section Header
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeFilter = selectedAssetClass
                            val sectionTitle = if (activeFilter != null) {
                                "${strings.assetPortfolioListTitle} • ${strings.localizeAssetClass(activeFilter)}"
                            } else {
                                strings.assetPortfolioListTitle
                            }
                            Text(
                                text = sectionTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = sakuColors.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${strings.totalLabel}: ${filteredAssets.size} ${strings.assetAccountsSuffix}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = sakuColors.textSecondary,
                                style = TabularStyle,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Consolidated Portfolio Ledger Card or Empty State
                if (filteredAssets.isEmpty()) {
                    item {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            EmptySectionStateCard(
                                iconRes = SakuIcons.AssetBank,
                                title = strings.emptyAssetsTitle,
                                description = strings.emptyAssetsDesc,
                                primaryLabel = strings.btnAddAsset,
                                onPrimaryClick = onNavigateToAddAsset,
                                secondaryLabel = if (selectedAssetClass != null) strings.allAssetClassesChip else null,
                                onSecondaryClick = if (selectedAssetClass != null) {
                                    { selectedAssetClass = null }
                                } else {
                                    null
                                }
                            )
                        }
                    }
                } else {
                    item {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            AssetHoldingsCard(
                                assets = filteredAssets,
                                onAssetClick = { asset -> editingAsset = asset }
                            )
                        }
                    }
                }
            }

            // Bottom Spacing
            item {
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    editingPocket?.let { targetPocket ->
        ManagePocketBottomSheet(
            pocket = targetPocket,
            onDismiss = { editingPocket = null },
            onSave = { newName, newCategory, newLimit, newAlertEnabled ->
                resolvedRepository.updatePocketWithOptions(
                    id = targetPocket.id,
                    name = newName,
                    category = newCategory,
                    limit = newLimit,
                    alertEnabled = newAlertEnabled
                )
                editingPocket = null
                scope.launch {
                    snackbarHostState.showSnackbar(strings.pocketUpdatedSuccess)
                }
            },
            onDelete = {
                resolvedRepository.deletePocket(targetPocket.id)
                editingPocket = null
                scope.launch {
                    snackbarHostState.showSnackbar(strings.pocketDeletedSuccess)
                }
            }
        )
    }

    editingAsset?.let { targetAsset ->
        ManageAssetBottomSheet(
            asset = targetAsset,
            onDismiss = { editingAsset = null },
            onSave = { newName, newInstitution, newAmount, newClass, newIsLiquid, newIncludeInBalance ->
                resolvedRepository.updateAssetWithOptions(
                    id = targetAsset.id,
                    name = newName,
                    institution = newInstitution,
                    amount = newAmount,
                    assetClass = newClass,
                    yieldText = targetAsset.badgeText,
                    isLiquid = newIsLiquid,
                    includeInBalance = newIncludeInBalance
                )
                editingAsset = null
                scope.launch {
                    snackbarHostState.showSnackbar(strings.assetUpdatedSuccess)
                }
            },
            onDelete = {
                resolvedRepository.deleteAsset(targetAsset.id)
                editingAsset = null
                scope.launch {
                    snackbarHostState.showSnackbar(strings.assetDeletedSuccess)
                }
            }
        )
    }
}

@Composable
private fun SegmentedTabButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(17.dp))
            .background(if (isSelected) sakuColors.title else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) sakuColors.chipActiveText else sakuColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptySectionStateCard(
    iconRes: Int,
    title: String,
    description: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(sakuColors.pillBg, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = sakuColors.pillText,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                fontSize = 12.sp,
                color = sakuColors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (secondaryLabel != null && onSecondaryClick != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(sakuColors.surfaceVariant)
                            .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                            .clickable(onClick = onSecondaryClick)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = secondaryLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.textDark
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(sakuColors.title)
                        .clickable(onClick = onPrimaryClick)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = primaryLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.chipActiveText
                    )
                }
            }
        }
    }
}

// ==========================================
// KANTONG SUB-COMPONENTS (Gauge Hero & Bento Grid)
// ==========================================
private enum class PocketHealthFilter {
    SAFE,
    WARNING,
    OVER
}

private fun pocketHealthStatus(spent: Long, limit: Long): PocketHealthFilter {
    if (limit <= 0L) return PocketHealthFilter.SAFE
    val ratio = spent.toFloat() / limit.toFloat()
    return when {
        spent > limit || ratio >= 1.0f -> PocketHealthFilter.OVER
        ratio >= 0.8f -> PocketHealthFilter.WARNING
        else -> PocketHealthFilter.SAFE
    }
}

@Composable
fun TotalBudgetOverviewCard(
    data: PocketsOverviewData,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = sakuColors.isDark
    val isOver = data.percentUsed >= 100
    val isWarn = !isOver && data.percentUsed >= 80
    val gaugeColor = when {
        isOver -> if (isDark) Color(0xFFF87171) else SakuExpenseRed
        isWarn -> if (isDark) Color(0xFFFBBF24) else SakuAmber
        else -> if (isDark) SakuEmeraldLight else SakuEmerald
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(22.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.surface, RoundedCornerShape(22.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(22.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular Budget Gauge
            Box(
                modifier = Modifier.size(76.dp),
                contentAlignment = Alignment.Center
            ) {
                val sweep = (data.percentUsed.coerceIn(0, 100) / 100f) * 360f
                val trackColor = sakuColors.trackBg
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 8.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val arcOffset = Offset(inset, inset)
                    val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcOffset,
                        size = arcSize,
                        style = stroke
                    )
                    if (sweep > 0f) {
                        drawArc(
                            color = gaugeColor,
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcOffset,
                            size = arcSize,
                            style = stroke
                        )
                    }
                }

                Text(
                    text = "${data.percentUsed}%",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.textDark,
                    style = TabularStyle,
                    maxLines = 1
                )
            }

            // Remaining Quota & Total Budget Summary
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.remainingQuotaThisMonth,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                AutoFitSingleLineText(
                    text = formatRupiah(data.remainingQuota),
                    color = sakuColors.title,
                    maxFontSize = 24.sp,
                    minFontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                AutoFitSingleLineText(
                    text = "${strings.usedBudget} ${formatRupiah(data.usedAmount)} / ${formatRupiah(data.totalBudget)}",
                    color = sakuColors.textSecondary,
                    maxFontSize = 11.5.sp,
                    minFontSize = 9.5.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun DetailedPocketCard(
    pocket: PocketDetailItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val isDark = sakuColors.isDark
    val iconTint = adaptiveAccentColor(pocket.accentColor, isDark)
    val iconBg = if (isDark) pocket.accentColor.copy(alpha = 0.18f) else pocket.bgColor
    val badgeBg = if (isDark) pocket.statusColor.copy(alpha = 0.18f) else pocket.statusBg
    val badgeTextColor = adaptiveAccentColor(pocket.statusColor, isDark)
    val iconRes = pocket.iconRes
        ?: if (pocket.categoryType != CategoryType.GENERAL) {
            SakuIcons.forCategoryType(pocket.categoryType)
        } else {
            SakuIcons.forPocketCategory(pocket.category)
        }

    val ratio = if (pocket.limit > 0L) pocket.spent.toFloat() / pocket.limit.toFloat() else 0f
    val percentUsed = (ratio * 100f).toInt().coerceAtLeast(0)
    val health = pocketHealthStatus(pocket.spent, pocket.limit)
    val isOverbudget = health == PocketHealthFilter.OVER
    val isWarning = health == PocketHealthFilter.WARNING

    val barColor = when (health) {
        PocketHealthFilter.OVER -> if (isDark) Color(0xFFF87171) else SakuExpenseRed
        PocketHealthFilter.WARNING -> if (isDark) Color(0xFFFBBF24) else SakuAmber
        PocketHealthFilter.SAFE -> iconTint
    }
    val cardBorderColor = when (health) {
        PocketHealthFilter.OVER -> barColor.copy(alpha = 0.65f)
        PocketHealthFilter.WARNING -> barColor.copy(alpha = 0.5f)
        PocketHealthFilter.SAFE -> sakuColors.border
    }

    Box(
        modifier = modifier
            .heightIn(min = 160.dp)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(20.dp))
            .background(sakuColors.surface)
            .border(
                width = if (isOverbudget || isWarning) 1.25.dp else 1.dp,
                color = cardBorderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Category Icon + Compact Percent Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(iconBg, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = pocket.name,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .background(badgeBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isOverbudget || isWarning) "$percentUsed% !" else "$percentUsed%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor,
                        style = TabularStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Middle: Pocket Name + Remaining Hero + Compact Spent/Limit
            Column {
                Text(
                    text = strings.localizePocketName(pocket.name),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                AutoFitSingleLineText(
                    text = "${strings.remainingLabelShort} ${formatRupiah(pocket.remaining)}",
                    color = if (isOverbudget) barColor else sakuColors.textDark,
                    maxFontSize = 15.sp,
                    minFontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(2.dp))
                AutoFitSingleLineText(
                    text = "${formatCompactRupiah(pocket.spent, isEn)} / ${formatCompactRupiah(pocket.limit, isEn)}",
                    color = sakuColors.textSecondary,
                    maxFontSize = 11.sp,
                    minFontSize = 9.5.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Bottom Quota Bar
            LinearProgressIndicator(
                progress = { pocket.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = barColor,
                trackColor = sakuColors.trackBg,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
        }
    }
}

@Composable
private fun CreatePocketGridTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val borderColor = if (sakuColors.isDark) Color(0xFF2B624E) else Color(0xFFC9C4B4)

    Box(
        modifier = modifier
            .heightIn(min = 160.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(sakuColors.surfaceVariant.copy(alpha = 0.75f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 1.25.dp.toPx()
            val inset = strokeWidth / 2f
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                style = Stroke(
                    width = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            )
        }

        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(sakuColors.pillBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.Add),
                    contentDescription = strings.actionCreatePocket,
                    tint = sakuColors.pillText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.actionCreatePocket,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.title,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = strings.createPocketGridHint,
                fontSize = 11.sp,
                color = sakuColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ==========================================
// MANAGE POCKET BOTTOM SHEET
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManagePocketBottomSheet(
    pocket: PocketDetailItem,
    onDismiss: () -> Unit,
    onSave: (String, PocketCategory, Long, Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameInput by remember(pocket.id) { mutableStateOf(pocket.name) }
    var limitInput by remember(pocket.id) { mutableLongStateOf(pocket.limit) }
    var limitText by remember(pocket.id) { mutableStateOf(pocket.limit.toString()) }
    var selectedCategory by remember(pocket.id) { mutableStateOf(pocket.category) }
    var alertEnabled by remember(pocket.id) { mutableStateOf(pocket.alertEnabled) }
    var confirmDelete by remember(pocket.id) { mutableStateOf(false) }

    val quickDeltas = listOf(
        Pair(if (strings == EnglishStrings) "-100k" else "-100rb", -100000L),
        Pair(if (strings == EnglishStrings) "+100k" else "+100rb", 100000L),
        Pair(if (strings == EnglishStrings) "+500k" else "+500rb", 500000L)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.managePocketTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
                Text(
                    text = "${strings.usedBudget}: ${formatRupiah(pocket.spent)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textSecondary,
                    style = TabularStyle
                )
            }

            // Name Field
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.pocketNameLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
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

            // Limit Field + Quick Adjust Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.pocketLimitLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textDark
                    )
                    Text(
                        text = formatRupiah(limitInput),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title,
                        style = TabularStyle
                    )
                }
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }
                        limitText = digitsOnly
                        limitInput = digitsOnly.toLongOrNull() ?: 0L
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TabularStyle,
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
                                    limitInput = (limitInput + delta).coerceAtLeast(0L)
                                    limitText = limitInput.toString()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark,
                                style = TabularStyle
                            )
                        }
                    }
                }
            }

            // Category Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.pocketCategoryLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        PocketCategory.POKOK,
                        PocketCategory.DARURAT,
                        PocketCategory.TABUNGAN,
                        PocketCategory.KEINGINAN
                    ).forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) sakuColors.title else sakuColors.surfaceVariant)
                                .border(
                                    1.dp,
                                    if (isSelected) sakuColors.title else sakuColors.border,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.localizePocketCategory(cat),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) sakuColors.chipActiveText else sakuColors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Budget Limit Alert (≥ 80%)" else "Peringatan Batas Kuota (≥ 80%)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textDark,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = alertEnabled,
                    onCheckedChange = { alertEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = sakuColors.title,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = sakuColors.border
                    )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Save Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.title)
                    .clickable {
                        onSave(
                            nameInput.trim().ifEmpty { pocket.name },
                            selectedCategory,
                            limitInput.coerceAtLeast(0L),
                            alertEnabled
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

            // Delete Button with 2-step confirmation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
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
                    text = if (confirmDelete) strings.deletePocketConfirmBtn else strings.deletePocketBtn,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.logoutText
                )
            }
        }
    }
}

// ==========================================
// ASSET SUB-COMPONENTS (Wealth Portfolio & Bento)
// ==========================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TotalNetWorthCard(
    data: AssetsOverviewData,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val heroBg = if (sakuColors.isDark) Color(0xFF13382B) else SakuDarkGreen
    val heroBorder = if (sakuColors.isDark) Color(0xFF276A52) else SakuDarkGreenBorder

    val segments = listOf(
        Pair(data.kasShare, Color(0xFF3B82F6)),
        Pair(data.daruratShare, SakuEmerald),
        Pair(data.investShare, Color(0xFFF59E0B)),
        Pair(data.tunaiShare, Color(0xFF8B5CF6))
    ).filter { it.first > 0 }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(24.dp), spotColor = Color(0x33114232))
            .background(heroBg, RoundedCornerShape(24.dp))
            .border(1.dp, heroBorder, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(SakuEmeraldLight, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.totalNetWorth.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEAF3EF),
                        letterSpacing = 0.6.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .background(Color(0xFF226B54), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${data.monthlyGrowth} ${strings.thisMonthShort}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SakuEmeraldLight,
                        style = TabularStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AutoFitSingleLineText(
                text = formatRupiah(data.totalNetWorth),
                color = Color.White,
                maxFontSize = 28.sp,
                minFontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${data.assets.size} ${strings.assetAccountsSuffix}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFFB7D6C8),
                style = TabularStyle
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Multi-segment asset allocation bar with clean 2dp gaps
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF1E523F)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                segments.forEach { (share, color) ->
                    Box(
                        modifier = Modifier
                            .weight(share.toFloat())
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(color)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssetLegendItem(color = Color(0xFF60A5FA), label = strings.legendCash, percent = data.kasShare)
                AssetLegendItem(color = SakuEmeraldLight, label = strings.legendEmergency, percent = data.daruratShare)
                AssetLegendItem(color = Color(0xFFFBBF24), label = strings.legendInvest, percent = data.investShare)
                AssetLegendItem(color = Color(0xFFA78BFA), label = strings.legendWallet, percent = data.tunaiShare)
            }
        }
    }
}

@Composable
private fun AssetLegendItem(
    color: Color,
    label: String,
    percent: Int
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label $percent%",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFEAF3EF),
            style = TabularStyle,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun AssetClassBentoGrid(
    data: AssetsOverviewData,
    selectedClass: AssetClass?,
    onSelectClass: (AssetClass) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 2
) {
    val entries = listOf(
        Pair(AssetClass.CASH, data.kasShare),
        Pair(AssetClass.EMERGENCY, data.daruratShare),
        Pair(AssetClass.INVESTMENT, data.investShare),
        Pair(AssetClass.CASH_RESERVE, data.tunaiShare)
    )
    val safeCols = columns.coerceIn(1, entries.size)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        entries.chunked(safeCols).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { (assetClass, sharePercent) ->
                    val classAssets = data.assets.filter { it.assetClass == assetClass }
                    val subtotal = classAssets.sumOf { it.amount.coerceAtLeast(0L) }
                    AssetClassBentoTile(
                        assetClass = assetClass,
                        subtotal = subtotal,
                        accountCount = classAssets.size,
                        sharePercent = sharePercent,
                        isSelected = selectedClass == assetClass,
                        onClick = { onSelectClass(assetClass) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(safeCols - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AssetClassBentoTile(
    assetClass: AssetClass,
    subtotal: Long,
    accountCount: Int,
    sharePercent: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = sakuColors.isDark
    val rawAccent = assetClassAccentColor(assetClass)
    val accentColor = adaptiveAccentColor(rawAccent, isDark)
    val iconBg = if (isDark) rawAccent.copy(alpha = 0.18f) else assetClassBgColor(assetClass)
    val tileBg = when {
        isSelected && isDark -> rawAccent.copy(alpha = 0.16f)
        isSelected -> rawAccent.copy(alpha = 0.06f)
        else -> sakuColors.surface
    }
    val tileBorder = if (isSelected) accentColor else sakuColors.border

    Box(
        modifier = modifier
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(18.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(18.dp))
            .background(tileBg)
            .border(if (isSelected) 1.5.dp else 1.dp, tileBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(iconBg, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.forAssetClass(assetClass)),
                        contentDescription = strings.localizeAssetClass(assetClass),
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(sakuColors.surfaceVariant, RoundedCornerShape(10.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    MiniShareRing(
                        percent = sharePercent,
                        color = accentColor,
                        trackColor = sakuColors.trackBg
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "$sharePercent%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.textDark,
                        style = TabularStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = strings.localizeAssetClass(assetClass),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            AutoFitSingleLineText(
                text = formatRupiah(subtotal),
                color = sakuColors.title,
                maxFontSize = 15.sp,
                minFontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "$accountCount ${strings.assetAccountsSuffix}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = sakuColors.textMuted,
                style = TabularStyle,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniShareRing(
    percent: Int,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val sweep = (percent.coerceIn(0, 100) / 100f) * 360f
    Canvas(modifier = modifier.size(16.dp)) {
        val strokeWidth = 2.5.dp.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke
        )
        if (sweep > 0f) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = stroke
            )
        }
    }
}

@Composable
private fun AssetHoldingsCard(
    assets: List<AssetItem>,
    onAssetClick: (AssetItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(20.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column {
            assets.forEachIndexed { index, asset ->
                AssetLedgerRow(
                    asset = asset,
                    onClick = { onAssetClick(asset) }
                )
                if (index < assets.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(sakuColors.divider)
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetLedgerRow(
    asset: AssetItem,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val isDark = sakuColors.isDark
    val iconTint = adaptiveAccentColor(asset.accentColor, isDark)
    val iconBg = if (isDark) asset.accentColor.copy(alpha = 0.18f) else asset.bgColor
    val badgeBg = if (isDark) asset.badgeColor.copy(alpha = 0.18f) else asset.badgeBg
    val badgeTextColor = adaptiveAccentColor(asset.badgeColor, isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            // Left portfolio class indicator strip
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(38.dp)
                    .background(iconTint, RoundedCornerShape(2.dp))
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(iconBg, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.forAssetClass(asset.assetClass)),
                    contentDescription = asset.name,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = asset.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = asset.institution,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = sakuColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(badgeBg, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = strings.localizeAssetBadge(asset.badgeText),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeTextColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    val balanceBadgeBg = if (asset.includeInBalance) {
                        if (isDark) SakuEmerald.copy(alpha = 0.22f) else SakuEmerald.copy(alpha = 0.12f)
                    } else {
                        sakuColors.pillBg
                    }
                    val balanceBadgeText = if (asset.includeInBalance) {
                        if (isDark) SakuEmeraldLight else SakuDarkGreen
                    } else {
                        sakuColors.textSecondary
                    }
                    Box(
                        modifier = Modifier
                            .background(balanceBadgeBg, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (asset.includeInBalance) {
                                if (isEn) "In Balance" else "Masuk Saldo"
                            } else {
                                if (isEn) "Separate" else "Terpisah"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = balanceBadgeText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatRupiah(asset.amount),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.title,
                style = TabularStyle,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${asset.sharePercent}% ${strings.assetShareSuffix}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = sakuColors.textSecondary,
                style = TabularStyle,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(sakuColors.trackBg)
            ) {
                val fillFraction = (asset.sharePercent / 100f).coerceIn(0.06f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction)
                        .fillMaxHeight()
                        .background(iconTint, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

// ==========================================
// MANAGE ASSET BOTTOM SHEET
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageAssetBottomSheet(
    asset: AssetItem,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, AssetClass, Boolean, Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameInput by remember(asset.id) { mutableStateOf(asset.name) }
    var institutionInput by remember(asset.id) { mutableStateOf(asset.institution) }
    var amountInput by remember(asset.id) { mutableLongStateOf(asset.amount) }
    var amountText by remember(asset.id) { mutableStateOf(asset.amount.toString()) }
    var selectedClass by remember(asset.id) { mutableStateOf(asset.assetClass) }
    var isLiquidInput by remember(asset.id) { mutableStateOf(asset.isLiquid) }
    var includeInBalanceInput by remember(asset.id) { mutableStateOf(asset.includeInBalance) }
    var confirmDelete by remember(asset.id) { mutableStateOf(false) }

    val quickDeltas = listOf(
        Pair(if (strings == EnglishStrings) "-500k" else "-500rb", -500000L),
        Pair(if (strings == EnglishStrings) "+500k" else "+500rb", 500000L),
        Pair(if (strings == EnglishStrings) "+1M" else "+1 Jt", 1000000L)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.manageAssetTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
                Text(
                    text = "${asset.sharePercent}% ${strings.assetShareSuffix}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textSecondary,
                    style = TabularStyle
                )
            }

            // Asset Name Field
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

            // Institution Field
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.assetInstitutionLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                OutlinedTextField(
                    value = institutionInput,
                    onValueChange = { institutionInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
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

            // Valuation Field + Quick Adjust Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.assetValuationLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textDark
                    )
                    Text(
                        text = formatRupiah(amountInput),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title,
                        style = TabularStyle
                    )
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }
                        amountText = digitsOnly
                        amountInput = digitsOnly.toLongOrNull() ?: 0L
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = TabularStyle,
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
                                    amountInput = (amountInput + delta).coerceAtLeast(0L)
                                    amountText = amountInput.toString()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark,
                                style = TabularStyle
                            )
                        }
                    }
                }
            }

            // Asset Class Selector (2x2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.assetClassLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                AssetClass.values().toList().chunked(2).forEach { rowClasses ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowClasses.forEach { cls ->
                            val isSelected = selectedClass == cls
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) sakuColors.title else sakuColors.surfaceVariant)
                                    .border(
                                        1.dp,
                                        if (isSelected) sakuColors.title else sakuColors.border,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedClass = cls }
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.localizeAssetClass(cls),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) sakuColors.chipActiveText else sakuColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Liquid Asset (Ready to Use)" else "Aset Likuid (Siap Dipakai)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textDark,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = isLiquidInput,
                    onCheckedChange = { isLiquidInput = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SakuEmerald,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = sakuColors.border
                    )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { includeInBalanceInput = !includeInBalanceInput },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEn) "Include in Home Total Balance" else "Sertakan di Total Saldo Beranda",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = sakuColors.textDark
                    )
                    Text(
                        text = if (includeInBalanceInput) {
                            if (isEn) "Counted in Home balance" else "Masuk hitungan Saldo Beranda"
                        } else {
                            if (isEn) "Tracked separately in Assets only" else "Terpisah (hanya di Total Aset)"
                        },
                        fontSize = 11.sp,
                        color = sakuColors.textSecondary
                    )
                }
                Switch(
                    checked = includeInBalanceInput,
                    onCheckedChange = { includeInBalanceInput = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = SakuEmerald,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = sakuColors.border
                    )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Save Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.title)
                    .clickable {
                        onSave(
                            nameInput.trim().ifEmpty { asset.name },
                            institutionInput.trim().ifEmpty { asset.institution },
                            amountInput.coerceAtLeast(0L),
                            selectedClass,
                            isLiquidInput,
                            includeInBalanceInput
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

            // Delete Button with 2-step confirmation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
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

private fun assetClassAccentColor(assetClass: AssetClass): Color = when (assetClass) {
    AssetClass.CASH -> Color(0xFF2563EB)
    AssetClass.EMERGENCY -> SakuEmerald
    AssetClass.INVESTMENT -> Color(0xFFD97706)
    AssetClass.CASH_RESERVE -> Color(0xFF7C3AED)
}

private fun assetClassBgColor(assetClass: AssetClass): Color = when (assetClass) {
    AssetClass.CASH -> Color(0xFFEFF6FF)
    AssetClass.EMERGENCY -> Color(0xFFECFDF5)
    AssetClass.INVESTMENT -> Color(0xFFFEF3C7)
    AssetClass.CASH_RESERVE -> Color(0xFFF5F3FF)
}

private fun adaptiveAccentColor(color: Color, isDark: Boolean): Color {
    if (!isDark) return color
    return when (color) {
        SakuEmerald, Color(0xFF059669) -> SakuEmeraldLight
        Color(0xFFD97706) -> Color(0xFFFBBF24)
        Color(0xFF2563EB) -> Color(0xFF60A5FA)
        Color(0xFF7C3AED) -> Color(0xFFA78BFA)
        Color(0xFFDC2626) -> Color(0xFFF87171)
        else -> color
    }
}

// ==========================================
// BOTTOM NAVIGATION
// ==========================================
@Composable
fun PocketsBottomBar(
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit
) {
    SakuBottomNavigation(
        selectedTab = 1,
        onTabSelected = onTabSelected,
        onFabClick = onFabClick
    )
}

// ==========================================
// PREVIEWS
// ==========================================
@Preview(name = "Page Kantong Light", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun PocketsScreenPreview() {
    SAKUTheme {
        PocketsAndAssetsScreen(initialTab = 0)
    }
}

@Preview(
    name = "Page Kantong Dark",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun PocketsScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        PocketsAndAssetsScreen(initialTab = 0)
    }
}

@Preview(name = "Page Aset Light", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun AssetsScreenPreview() {
    SAKUTheme {
        PocketsAndAssetsScreen(initialTab = 1)
    }
}

@Preview(
    name = "Page Aset Dark",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun AssetsScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        PocketsAndAssetsScreen(initialTab = 1)
    }
}

@Preview(
    name = "Page Kantong - Tablet Expanded",
    showBackground = true,
    device = Devices.PIXEL_TABLET
)
@Composable
fun PocketsScreenTabletPreview() {
    SAKUTheme {
        PocketsAndAssetsScreen(initialTab = 0)
    }
}

@Preview(
    name = "Page Aset - Small Phone",
    showBackground = true,
    widthDp = 320,
    heightDp = 640,
    fontScale = 1.3f
)
@Composable
fun AssetsScreenSmallPhonePreview() {
    SAKUTheme {
        PocketsAndAssetsScreen(initialTab = 1)
    }
}
