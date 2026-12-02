package com.saku.app.ui.pockets

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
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
import com.saku.app.data.AssetItem
import com.saku.app.data.AssetsOverviewData
import com.saku.app.data.BrandAssetLogo
import com.saku.app.data.BudgetCategoryItem
import com.saku.app.data.CategoryType
import com.saku.app.data.CustomAssetIcon
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.PocketFundingSource
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.localization.localizeStatus
import com.saku.app.data.preference.AppLanguage
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.AssetAvatar
import com.saku.app.ui.common.AssetIconPickerSection
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveGridColumns
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.SakuBottomNavigation
import com.saku.app.ui.main.formatCompactRupiah
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
import com.saku.app.ui.transaction.RupiahDigitsVisualTransformation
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
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = remember(dataRepository, context) {
        if (dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }
    val resolvedPreferences = appPreferences ?: remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val customIcons = if (resolvedPreferences != null) {
        resolvedPreferences.customAssetIcons.collectAsState().value
    } else {
        emptyList()
    }
    val brandLogos = if (resolvedPreferences != null) {
        resolvedPreferences.brandAssetLogos.collectAsState().value
    } else {
        AppPreferences.DEFAULT_BRAND_ASSET_LOGOS
    }
    val budgetCategories = if (resolvedPreferences != null) {
        resolvedPreferences.budgetCategories.collectAsState().value
    } else {
        AppPreferences.defaultBudgetCategories(if (isEn) AppLanguage.ENGLISH else AppLanguage.INDONESIAN)
    }
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var selectedCategoryId by remember { mutableStateOf("ALL") }
    val activeCategoryId = if (selectedCategoryId == "ALL" || budgetCategories.any { it.id == selectedCategoryId }) {
        selectedCategoryId
    } else {
        "ALL"
    }
    var editingPocket by remember { mutableStateOf<PocketDetailItem?>(null) }
    var editingAsset by remember { mutableStateOf<AssetItem?>(null) }

    val pocketsData by resolvedRepository.pocketsData.collectAsState()
    val assetsData by resolvedRepository.assetsData.collectAsState()
    val assetNamesById = remember(assetsData) {
        assetsData.assets.associate { it.id to it.name }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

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
                // TAB 0: KANTONG ANGGARAN (Category Filter & Adaptive Envelope Grid)
                // ==========================================

                // Category Filter Chips with counts (edge-to-edge scrollable)
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item(key = "cat_ALL") {
                                val isSelected = activeCategoryId == "ALL"
                                val count = pocketsData.pockets.size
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
                                        .clickable { selectedCategoryId = "ALL" }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${strings.catAll} ($count)",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) sakuColors.chipActiveText else sakuColors.textSecondary,
                                        style = TabularStyle,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            items(budgetCategories, key = { it.id }) { cat ->
                                val isSelected = activeCategoryId == cat.id
                                val count = pocketsData.pockets.count { it.categoryId == cat.id }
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
                                        .clickable { selectedCategoryId = cat.id }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${cat.name} ($count)",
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
                val filteredPockets = if (activeCategoryId == "ALL") {
                    pocketsData.pockets
                } else {
                    pocketsData.pockets.filter { it.categoryId == activeCategoryId }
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
                                onSecondaryClick = { selectedCategoryId = "ALL" }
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
                                            assetNamesById = assetNamesById,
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
                // TAB 1: ASET SAYA (Total Nilai Bersih & Daftar Aset)
                // ==========================================

                // Dark Forest Net Worth Hero Card
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        TotalNetWorthCard(data = assetsData)
                    }
                }

                // Asset List Section Header
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Text(
                            text = if (isEn) "Asset List" else "Daftar Aset",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }

                // Consolidated Asset List Card or Empty State
                if (assetsData.assets.isEmpty()) {
                    item {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            EmptySectionStateCard(
                                iconRes = SakuIcons.AssetBank,
                                title = strings.emptyAssetsTitle,
                                description = strings.emptyAssetsDesc,
                                primaryLabel = strings.btnAddAsset,
                                onPrimaryClick = onNavigateToAddAsset
                            )
                        }
                    }
                } else {
                    item {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            AssetHoldingsGrid(
                                assets = assetsData.assets,
                                columns = pocketColumns,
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
            assets = assetsData.assets,
            budgetCategories = budgetCategories,
            availableBalanceForAsset = { assetId ->
                resolvedRepository.availableBalanceForAsset(assetId, excludePocketId = targetPocket.id)
            },
            onDismiss = { editingPocket = null },
            onSave = { newName, newCategory, newCategoryId, newCategoryLabel, newLimit, newAlertEnabled, newFundingSources ->
                resolvedRepository.updatePocketWithOptions(
                    id = targetPocket.id,
                    name = newName,
                    category = newCategory,
                    limit = newLimit,
                    alertEnabled = newAlertEnabled,
                    fundingSources = newFundingSources,
                    categoryId = newCategoryId,
                    categoryLabel = newCategoryLabel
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
        val linkedPocketNames = remember(pocketsData, targetAsset.id) {
            pocketsData.pockets
                .filter { pocket -> pocket.fundingSources.any { it.assetId == targetAsset.id } }
                .map { it.name }
        }
        ManageAssetBottomSheet(
            asset = targetAsset,
            linkedPocketNames = linkedPocketNames,
            customIcons = customIcons,
            brandLogos = brandLogos,
            onDismiss = { editingAsset = null },
            onSave = { newName, newAmount, newIconKey, newCustomIconPath ->
                resolvedRepository.updateAssetWithOptions(
                    id = targetAsset.id,
                    name = newName,
                    institution = targetAsset.institution,
                    amount = newAmount,
                    assetClass = targetAsset.assetClass,
                    yieldText = targetAsset.badgeText,
                    isLiquid = targetAsset.isLiquid,
                    includeInBalance = targetAsset.includeInBalance,
                    iconKey = newIconKey,
                    customIconPath = newCustomIconPath,
                    updateIcon = true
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
fun DetailedPocketCard(
    pocket: PocketDetailItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    assetNamesById: Map<String, String> = emptyMap()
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
    val fundingSourceSummary = remember(pocket.fundingSources, assetNamesById, isEn) {
        val names = pocket.fundingSources.mapNotNull { src ->
            assetNamesById[src.assetId]?.takeIf { it.isNotBlank() }
        }
        when {
            names.isEmpty() -> null
            names.size == 1 -> names.first()
            else -> if (isEn) "${names.first()} +${names.size - 1}" else "${names.first()} +${names.size - 1}"
        }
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

            // Middle: Pocket Name + Separated Remaining Label & Hero Amount + Compact Spent/Limit
            Column {
                Text(
                    text = strings.localizePocketName(pocket.name),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.remainingLabelShort,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = sakuColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                AutoFitSingleLineText(
                    text = formatRupiah(pocket.remaining),
                    color = if (isOverbudget) barColor else sakuColors.title,
                    maxFontSize = 18.sp,
                    minFontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                AutoFitSingleLineText(
                    text = "${formatCompactRupiah(pocket.spent, isEn)} / ${formatCompactRupiah(pocket.limit, isEn)}",
                    color = sakuColors.textSecondary,
                    maxFontSize = 11.sp,
                    minFontSize = 9.5.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!fundingSourceSummary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEn) "From $fundingSourceSummary" else "Dari $fundingSourceSummary",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = sakuColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
    assets: List<AssetItem>,
    budgetCategories: List<BudgetCategoryItem>,
    availableBalanceForAsset: (String) -> Long,
    onDismiss: () -> Unit,
    onSave: (String, PocketCategory, String, String, Long, Boolean, List<PocketFundingSource>) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameInput by remember(pocket.id) { mutableStateOf(pocket.name) }
    var selectedCategoryId by remember(pocket.id) { mutableStateOf(pocket.categoryId) }
    var alertEnabled by remember(pocket.id) { mutableStateOf(pocket.alertEnabled) }
    var confirmDelete by remember(pocket.id) { mutableStateOf(false) }

    var selectedAssetOrder by remember(pocket.id) {
        mutableStateOf(pocket.fundingSources.map { it.assetId })
    }
    var allocationsByAssetId by remember(pocket.id) {
        mutableStateOf(pocket.fundingSources.associate { it.assetId to it.allocatedAmount.toString() })
    }
    val maxAllocatableByAssetId = remember(assets, pocket.id, pocket.fundingSources) {
        computeMaxAllocatableByAsset(
            assets = assets,
            existingSources = pocket.fundingSources,
            availableBalanceForAsset = availableBalanceForAsset
        )
    }
    val fundingValidation = remember(selectedAssetOrder, allocationsByAssetId, maxAllocatableByAssetId) {
        validatePocketFundingDraft(
            selectedAssetOrder = selectedAssetOrder,
            allocationsByAssetId = allocationsByAssetId,
            maxAllocatableByAssetId = maxAllocatableByAssetId
        )
    }
    var legacyLimitInput by remember(pocket.id) { mutableLongStateOf(pocket.limit) }
    var legacyLimitText by remember(pocket.id) { mutableStateOf(pocket.limit.toString()) }

    val useAssetAllocation = assets.isNotEmpty()
    val effectiveLimit = if (useAssetAllocation) fundingValidation.totalAllocated else legacyLimitInput
    val canSave = if (useAssetAllocation) fundingValidation.isValid else true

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

            // Limit Summary + Multi-Asset Funding Allocator (or fallback when no assets exist)
            if (useAssetAllocation) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(sakuColors.surfaceVariant)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.pocketLimitLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = sakuColors.textSecondary
                        )
                        Text(
                            text = formatRupiah(effectiveLimit),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            style = TabularStyle
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "New Remaining Quota" else "Sisa Kuota Baru",
                            fontSize = 11.5.sp,
                            color = sakuColors.textSecondary
                        )
                        Text(
                            text = formatRupiah((effectiveLimit - pocket.spent).coerceAtLeast(0L)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (effectiveLimit < pocket.spent) SakuExpenseRed else sakuColors.textDark,
                            style = TabularStyle
                        )
                    }
                }

                PocketFundingAllocatorSection(
                    assets = assets,
                    selectedAssetOrder = selectedAssetOrder,
                    allocationsByAssetId = allocationsByAssetId,
                    maxAllocatableByAssetId = maxAllocatableByAssetId,
                    validation = fundingValidation,
                    isEn = isEn,
                    onToggleAsset = { assetId ->
                        if (assetId in selectedAssetOrder) {
                            selectedAssetOrder = selectedAssetOrder - assetId
                        } else {
                            selectedAssetOrder = selectedAssetOrder + assetId
                            val existingDigits = allocationsByAssetId[assetId].orEmpty()
                            if (existingDigits.isBlank() || existingDigits == "0") {
                                val maxForAsset = maxAllocatableByAssetId[assetId] ?: 0L
                                val suggested = minOf(500_000L, maxForAsset)
                                allocationsByAssetId = allocationsByAssetId + (
                                    assetId to (if (suggested > 0L) suggested.toString() else "")
                                )
                            }
                        }
                    },
                    onAllocationChange = { assetId, digits ->
                        allocationsByAssetId = allocationsByAssetId + (assetId to digits)
                    }
                )
            } else {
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
                            text = formatRupiah(legacyLimitInput),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            style = TabularStyle
                        )
                    }
                    OutlinedTextField(
                        value = legacyLimitText,
                        onValueChange = { raw ->
                            val digitsOnly = raw.filter { it.isDigit() }
                            legacyLimitText = digitsOnly
                            legacyLimitInput = digitsOnly.toLongOrNull() ?: 0L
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
                }
            }

            // Category Grid (2-column uniform layout synced with BudgetCategories)
            if (budgetCategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.pocketCategoryLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textDark
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        budgetCategories.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { cat ->
                                    val isSelected = selectedCategoryId == cat.id
                                    Row(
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
                                            .clickable { selectedCategoryId = cat.id }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = cat.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) sakuColors.chipActiveText else sakuColors.textDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                painter = painterResource(id = SakuIcons.Check),
                                                contentDescription = null,
                                                tint = sakuColors.chipActiveText,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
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

            if (useAssetAllocation && !canSave) {
                Text(
                    text = if (fundingValidation.overAllocatedAssetIds.isNotEmpty()) {
                        if (isEn) {
                            "Reduce allocations that exceed an asset's free balance."
                        } else {
                            "Kurangi nominal yang melebihi dana bebas aset."
                        }
                    } else {
                        if (isEn) {
                            "Select at least 1 asset with an allocation above Rp 0."
                        } else {
                            "Pilih minimal 1 aset dengan nominal alokasi lebih dari Rp 0."
                        }
                    },
                    fontSize = 12.sp,
                    color = if (fundingValidation.overAllocatedAssetIds.isNotEmpty()) {
                        SakuExpenseRed
                    } else {
                        sakuColors.textSecondary
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Save Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (canSave) 1f else 0.45f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.title)
                    .clickable(enabled = canSave) {
                        val chosenCategory = budgetCategories.firstOrNull { it.id == selectedCategoryId }
                        onSave(
                            nameInput.trim().ifEmpty { pocket.name },
                            chosenCategory?.baseCategory ?: pocket.category,
                            chosenCategory?.id ?: pocket.categoryId,
                            chosenCategory?.name ?: pocket.categoryLabel,
                            effectiveLimit.coerceAtLeast(0L),
                            alertEnabled,
                            if (useAssetAllocation) fundingValidation.sources else emptyList()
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

            // Percentage labels directly above the bar: Left Free Funds (green), Right In Pockets (blue)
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
                        style = TabularStyle,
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
                        style = TabularStyle,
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

            // Horizontal allocation bar: full emerald when 100% free, splits with blue In Pockets on right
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

            // Free funds gauge: full green bar when 100% unallocated, decreases when allocated to pockets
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

// ==========================================
// MANAGE ASSET BOTTOM SHEET
// ==========================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageAssetBottomSheet(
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

            // Asset Name Field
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

            // Balance Amount Field (formatted Rp inside box) + Quick Adjust Chips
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
                    textStyle = TabularStyle.copy(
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
                                style = TabularStyle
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

            // Conditional Save Button: visible only when changes are made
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

            // Delete Button with 2-step confirmation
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
