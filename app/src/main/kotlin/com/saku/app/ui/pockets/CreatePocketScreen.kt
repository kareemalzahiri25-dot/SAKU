package com.saku.app.ui.pockets

import android.content.res.Configuration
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.CategoryType
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppLanguage
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SAKU_POCKET_ICON_OPTIONS
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons

@Composable
fun CreatePocketScreen(
    onNavigateBack: () -> Unit = {},
    onNavigateToAddAsset: () -> Unit = {},
    onNavigateToBudgetCategories: (() -> Unit)? = null,
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val isDark = sakuColors.isDark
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

    val assetsData by resolvedRepository.assetsData.collectAsState()
    val assets = assetsData.assets
    val maxAllocatableByAssetId = remember(assets) {
        assets.associate { it.id to it.availableForAllocation }
    }

    val budgetCategories = if (resolvedPreferences != null) {
        resolvedPreferences.budgetCategories.collectAsState().value
    } else {
        AppPreferences.defaultBudgetCategories(if (isEn) AppLanguage.ENGLISH else AppLanguage.INDONESIAN)
    }

    var pocketName by remember { mutableStateOf("") }
    var selectedAssetOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    var allocationsByAssetId by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var hasUserEditedSelection by remember { mutableStateOf(false) }

    LaunchedEffect(assets) {
        val validIds = assets.map { it.id }.toSet()
        selectedAssetOrder = selectedAssetOrder.filter { it in validIds }
        if (!hasUserEditedSelection && selectedAssetOrder.isEmpty()) {
            val firstFree = assets.firstOrNull { it.availableForAllocation > 0L }
            if (firstFree != null) {
                selectedAssetOrder = listOf(firstFree.id)
                val suggested = minOf(1_000_000L, firstFree.availableForAllocation)
                allocationsByAssetId = allocationsByAssetId + (firstFree.id to suggested.toString())
            }
        }
    }

    var selectedCategoryId by remember { mutableStateOf(budgetCategories.firstOrNull()?.id.orEmpty()) }
    LaunchedEffect(budgetCategories) {
        if (budgetCategories.isEmpty()) {
            selectedCategoryId = ""
        } else if (budgetCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = budgetCategories.first().id
        }
    }

    val validation = remember(selectedAssetOrder, allocationsByAssetId, maxAllocatableByAssetId) {
        validatePocketFundingDraft(
            selectedAssetOrder = selectedAssetOrder,
            allocationsByAssetId = allocationsByAssetId,
            maxAllocatableByAssetId = maxAllocatableByAssetId
        )
    }
    val totalAllFreeAssets = remember(assets) { assets.sumOf { it.availableForAllocation } }

    var selectedColorIndex by remember { mutableIntStateOf(3) } // Purple by default
    var selectedIconIndex by remember { mutableIntStateOf(0) } // Groceries / Pokok by default

    val colors = remember {
        listOf(
            Color(0xFFD97706), // Amber
            Color(0xFF059669), // Green
            Color(0xFF2563EB), // Blue
            Color(0xFF7C3AED), // Purple
            Color(0xFFEF4444), // Red
            Color(0xFF114232)  // Dark Green
        )
    }

    val iconOptions = SAKU_POCKET_ICON_OPTIONS
    val chosenColor = colors.getOrElse(selectedColorIndex) { SakuAmber }
    val previewAccentTint = remember(chosenColor, isDark) {
        if (isDark) lerp(chosenColor, Color.White, 0.28f) else chosenColor
    }
    val previewIconBg = remember(chosenColor, isDark) {
        chosenColor.copy(alpha = if (isDark) 0.22f else 0.14f)
    }
    val chosenIcon = iconOptions.getOrElse(selectedIconIndex) { iconOptions.first() }
    val selectedCategoryItem = budgetCategories.firstOrNull { it.id == selectedCategoryId }

    val trimmedPocketName = pocketName.trim()
    val isFormComplete = trimmedPocketName.isNotEmpty() && validation.isValid

    val inputColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = sakuColors.surfaceVariant,
        unfocusedContainerColor = sakuColors.surfaceVariant,
        focusedBorderColor = sakuColors.title,
        unfocusedBorderColor = sakuColors.border,
        focusedTextColor = sakuColors.textDark,
        unfocusedTextColor = sakuColors.textDark
    )

    SakuAdaptiveFormScaffold(
        includeImePadding = true,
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
            // 1. Top Header Row: Back + Centered Title (no redundant Batal button)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(2.dp, CircleShape, spotColor = sakuColors.cardShadow)
                                .clip(CircleShape)
                                .background(sakuColors.surface)
                                .border(1.dp, sakuColors.border, CircleShape)
                                .clickable(role = Role.Button, onClick = onNavigateBack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Back),
                                contentDescription = strings.back,
                                tint = sakuColors.title,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = strings.createPocketTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.size(44.dp))
                    }
                }
            }

            // 2. Card Hero Summary (Total Alokasi Kantong — without redundant Total dana bebas)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isEn) "Total Pocket Allocation" else "Total Alokasi Kantong",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = sakuColors.textSecondary
                            )
                            AutoFitSingleLineText(
                                text = formatRupiah(validation.totalAllocated),
                                color = sakuColors.textDark,
                                maxFontSize = 28.sp,
                                minFontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = if (isEn) {
                                    "Funded by ${validation.sources.size} asset(s)"
                                } else {
                                    "Diambil dari ${validation.sources.size} aset"
                                },
                                fontSize = 12.sp,
                                color = sakuColors.textSecondary,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }

            // 2b. Asset Funding Allocator Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        PocketFundingAllocatorSection(
                            assets = assets,
                            selectedAssetOrder = selectedAssetOrder,
                            allocationsByAssetId = allocationsByAssetId,
                            maxAllocatableByAssetId = maxAllocatableByAssetId,
                            validation = validation,
                            isEn = isEn,
                            onToggleAsset = { assetId ->
                                hasUserEditedSelection = true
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
                                hasUserEditedSelection = true
                                allocationsByAssetId = allocationsByAssetId + (assetId to digits)
                            },
                            onAddAssetClick = onNavigateToAddAsset
                        )
                    }
                }
            }

            // 3. Card Form Details (Live Header Preview + Pocket Name + Category + Color & Icon)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            // A. Header Preview (Icon + Color + Pocket Name) & Input Field
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("PocketIdentityHeaderPreview"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(previewIconBg)
                                            .border(
                                                width = 1.dp,
                                                color = previewAccentTint.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(14.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = painterResource(id = chosenIcon.iconRes),
                                            contentDescription = chosenIcon.label,
                                            tint = previewAccentTint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = trimmedPocketName.ifEmpty {
                                                if (isEn) "Pocket Name" else "Nama Kantong"
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (trimmedPocketName.isNotEmpty()) {
                                                sakuColors.title
                                            } else {
                                                sakuColors.textMuted
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = selectedCategoryItem?.name ?: if (isEn) {
                                                "Choose pocket name, icon, and color"
                                            } else {
                                                "Atur nama, ikon, dan warna kantong"
                                            },
                                            fontSize = 12.sp,
                                            color = sakuColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = pocketName,
                                    onValueChange = { pocketName = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("PocketNameInput"),
                                    placeholder = {
                                        Text(
                                            text = if (isEn) {
                                                "e.g. Groceries, Transport, Savings"
                                            } else {
                                                "Contoh: Belanja Dapur, Transportasi"
                                            },
                                            fontSize = 13.sp,
                                            color = sakuColors.textMuted
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = inputColors,
                                    singleLine = true
                                )
                            }

                            // B. Kategori Pos Anggaran (2-column uniform grid)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.pocketCategoryLabel,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.textDark
                                    )
                                    if (onNavigateToBudgetCategories != null) {
                                        Text(
                                            text = if (isEn) "Manage" else "Atur",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sakuColors.title,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(role = Role.Button, onClick = onNavigateToBudgetCategories)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (budgetCategories.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(sakuColors.surfaceVariant)
                                            .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) {
                                                "No categories available yet."
                                            } else {
                                                "Belum ada kategori tersedia."
                                            },
                                            fontSize = 12.sp,
                                            color = sakuColors.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (onNavigateToBudgetCategories != null) {
                                            Text(
                                                text = if (isEn) "+ Add" else "+ Tambah",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sakuColors.title,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable(role = Role.Button, onClick = onNavigateToBudgetCategories)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                } else {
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
                                                            .heightIn(min = 46.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(
                                                                if (isSelected) sakuColors.title else sakuColors.surfaceVariant
                                                            )
                                                            .border(
                                                                width = 1.dp,
                                                                color = if (isSelected) sakuColors.title else sakuColors.border,
                                                                shape = RoundedCornerShape(12.dp)
                                                            )
                                                            .clickable(role = Role.RadioButton) {
                                                                selectedCategoryId = cat.id
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = cat.name,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (isSelected) {
                                                                sakuColors.chipActiveText
                                                            } else {
                                                                sakuColors.textDark
                                                            },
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

                            // C. Warna & Ikon Identitas
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = strings.pocketIconColorLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark
                                )

                                // Color Dots Palette (44dp touch targets around 32dp visual dots)
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    colors.forEachIndexed { index, color ->
                                        val isSelected = selectedColorIndex == index
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .clickable(role = Role.RadioButton) {
                                                    selectedColorIndex = index
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                                    .border(
                                                        width = if (isSelected) 2.5.dp else 1.5.dp,
                                                        color = if (isSelected) sakuColors.title else Color.White,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        painter = painterResource(id = SakuIcons.Check),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Icon Boxes Selector (tinted with active color for immediate visual coherence)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    iconOptions.chunked(4).forEachIndexed { rowIdx, rowOptions ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowOptions.forEachIndexed { colIdx, option ->
                                                val index = (rowIdx * 4) + colIdx
                                                val isSelected = selectedIconIndex == index
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 56.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            if (isSelected) previewIconBg else sakuColors.surfaceVariant
                                                        )
                                                        .border(
                                                            width = if (isSelected) 1.5.dp else 1.dp,
                                                            color = if (isSelected) previewAccentTint else sakuColors.border,
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                        .clickable(role = Role.RadioButton) {
                                                            selectedIconIndex = index
                                                        }
                                                        .padding(horizontal = 4.dp, vertical = 8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = option.iconRes),
                                                        contentDescription = option.label,
                                                        tint = if (isSelected) previewAccentTint else sakuColors.textSecondary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = option.label,
                                                        fontSize = 10.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) previewAccentTint else sakuColors.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                            repeat(4 - rowOptions.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Completion Hint & Conditional Primary CTA
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!isFormComplete) {
                            val hintText = when {
                                assets.isEmpty() || totalAllFreeAssets <= 0L -> if (isEn) {
                                    "Add an asset with free balance first before creating a pocket."
                                } else {
                                    "Tambahkan aset dengan saldo bebas terlebih dahulu sebelum membuat kantong."
                                }
                                validation.overAllocatedAssetIds.isNotEmpty() -> if (isEn) {
                                    "Reduce amounts that exceed the selected asset's available funds."
                                } else {
                                    "Kurangi nominal yang melebihi dana bebas aset yang dipilih."
                                }
                                !validation.isValid -> if (isEn) {
                                    "Select at least 1 asset and enter an allocation amount above Rp 0."
                                } else {
                                    "Pilih minimal 1 aset dan masukkan nominal alokasi lebih dari Rp 0."
                                }
                                else -> if (isEn) {
                                    "Fill in the pocket name to save."
                                } else {
                                    "Lengkapi nama kantong terlebih dahulu untuk menyimpan."
                                }
                            }
                            Text(
                                text = hintText,
                                fontSize = 12.sp,
                                color = if (validation.overAllocatedAssetIds.isNotEmpty()) {
                                    SakuExpenseRed
                                } else {
                                    sakuColors.textSecondary
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        AnimatedVisibility(
                            visible = isFormComplete,
                            enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(180)) + shrinkVertically(tween(180))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = sakuColors.cardShadow)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(sakuColors.title)
                                    .clickable(role = Role.Button) {
                                        val baseCategory = selectedCategoryItem?.baseCategory ?: PocketCategory.POKOK
                                        val inferredCategoryType = when (chosenIcon.id) {
                                            "food", "groceries" -> CategoryType.FOOD
                                            "transport" -> CategoryType.TRANSPORT
                                            "entertainment" -> CategoryType.ENTERTAINMENT
                                            else -> when (baseCategory) {
                                                PocketCategory.POKOK -> CategoryType.FOOD
                                                PocketCategory.KEINGINAN -> CategoryType.ENTERTAINMENT
                                                else -> CategoryType.GENERAL
                                            }
                                        }
                                        resolvedRepository.addPocketWithOptions(
                                            name = trimmedPocketName,
                                            category = baseCategory,
                                            limit = validation.totalAllocated,
                                            accentColor = chosenColor,
                                            bgColor = chosenColor.copy(alpha = 0.14f),
                                            categoryType = inferredCategoryType,
                                            iconRes = chosenIcon.iconRes,
                                            alertEnabled = true,
                                            resetCycle = "Setiap Tanggal 1 Awal Bulan",
                                            fundingSources = validation.sources,
                                            categoryId = selectedCategoryItem?.id ?: "",
                                            categoryLabel = selectedCategoryItem?.name ?: ""
                                        )
                                        onNavigateBack()
                                    }
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = strings.pocketSaveBtn,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sakuColors.chipActiveText
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Check),
                                        contentDescription = null,
                                        tint = sakuColors.chipActiveText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Preview(name = "Buat Kantong Screen Light", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun CreatePocketScreenPreview() {
    SAKUTheme(darkTheme = false) {
        CreatePocketScreen()
    }
}

@Preview(
    name = "Buat Kantong Screen Dark",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun CreatePocketScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        CreatePocketScreen()
    }
}
