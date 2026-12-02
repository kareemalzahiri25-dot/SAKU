package com.saku.app.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.BrandAssetLogo
import com.saku.app.data.CustomAssetIcon
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.AssetAvatar
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SAKU_ASSET_ICON_OPTIONS
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.ImageUtils
import kotlinx.coroutines.launch

@Composable
fun AssetIconsScreen(
    onNavigateBack: () -> Unit = {},
    dataRepository: DataRepository? = null,
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }
    val resolvedPreferences = appPreferences ?: remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }

    val assetsData by resolvedRepository.assetsData.collectAsState()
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

    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val sakuColors = LocalSakuColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var renamingTarget by remember { mutableStateOf<EditableLogoTarget?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deletingTarget by remember { mutableStateOf<EditableLogoTarget?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = ImageUtils.saveAssetIconFromUri(context, uri)
            if (savedPath != null && resolvedPreferences != null) {
                resolvedPreferences.addCustomAssetIcon(imagePath = savedPath)
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isEn) "Asset logo added to your library" else "Logo aset ditambahkan ke koleksi"
                    )
                }
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isEn) "Failed to load selected image" else "Gambar gagal dimuat"
                    )
                }
            }
        }
    }

    val launchLogoUpload = {
        logoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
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
                        title = if (isEn) "Asset Icons & Logos" else "Ikon & Logo Aset",
                        backDescription = strings.back,
                        onBackClick = onNavigateBack
                    )
                }
            }

            // 2. Upload Action Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = sakuColors.cardBg,
                        border = BorderStroke(1.dp, sakuColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isEn) {
                                    "Upload bank or e-wallet logos for your asset icons."
                                } else {
                                    "Upload logo bank atau e-wallet untuk ikon aset Anda."
                                },
                                fontSize = 13.sp,
                                color = sakuColors.textSecondary,
                                lineHeight = 19.sp
                            )

                            Button(
                                onClick = launchLogoUpload,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("UploadLibraryLogoButton"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = sakuColors.chipActiveBg,
                                    contentColor = sakuColors.chipActiveText
                                )
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Gallery),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isEn) "+ Upload Asset Logo" else "+ Upload Gambar Logo",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Asset Logos Library (Uploaded + Bundled Brand Logos)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    val totalLogoCount = customIcons.size + brandLogos.size
                    val missingDefaultBrands = brandLogos.size < AppPreferences.DEFAULT_BRAND_ASSET_LOGOS.size
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) {
                                    "Asset Logos ($totalLogoCount)"
                                } else {
                                    "Logo Aset ($totalLogoCount)"
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textSecondary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )

                            if (missingDefaultBrands && resolvedPreferences != null) {
                                TextButton(
                                    onClick = {
                                        resolvedPreferences.restoreDefaultBrandAssetLogos()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (isEn) "Default logos restored" else "Logo bawaan dipulihkan"
                                            )
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (isEn) "Restore Defaults" else "Pulihkan Default",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.title
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = sakuColors.cardBg,
                            border = BorderStroke(1.dp, sakuColors.cardBorder)
                        ) {
                            if (totalLogoCount == 0) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (isEn) "No saved logos yet" else "Belum ada logo tersimpan",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.textDark
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Upload a logo above or restore default brand logos."
                                        } else {
                                            "Upload logo baru di atas atau pulihkan logo bawaan."
                                        },
                                        fontSize = 12.sp,
                                        color = sakuColors.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    customIcons.forEachIndexed { index, customIcon ->
                                        SavedAssetIconRow(
                                            iconKey = SakuIcons.DEFAULT_ASSET_ICON_KEY,
                                            customIconPath = customIcon.imagePath,
                                            title = customIcon.label,
                                            isEn = isEn,
                                            onRenameClick = {
                                                renamingTarget = EditableLogoTarget.Custom(customIcon)
                                                renameText = customIcon.label
                                            },
                                            onDeleteClick = {
                                                deletingTarget = EditableLogoTarget.Custom(customIcon)
                                            }
                                        )
                                        if (index < customIcons.lastIndex || brandLogos.isNotEmpty()) {
                                            SettingDivider()
                                        }
                                    }

                                    brandLogos.forEachIndexed { index, brandLogo ->
                                        SavedAssetIconRow(
                                            iconKey = brandLogo.key,
                                            customIconPath = null,
                                            title = brandLogo.label,
                                            isEn = isEn,
                                            onRenameClick = {
                                                renamingTarget = EditableLogoTarget.Brand(brandLogo)
                                                renameText = brandLogo.label
                                            },
                                            onDeleteClick = {
                                                deletingTarget = EditableLogoTarget.Brand(brandLogo)
                                            }
                                        )
                                        if (index < brandLogos.lastIndex) {
                                            SettingDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Built-in Preset Icons Reference (Uniform Aligned Grid)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    val fontScale = LocalDensity.current.fontScale
                    val presetColumns = if (adaptive.isNarrowPhone || fontScale >= 1.3f) 2 else 3
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isEn) "Built-in Fallback Icons" else "Ikon Bawaan Tersedia",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.textSecondary,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = sakuColors.cardBg,
                            border = BorderStroke(1.dp, sakuColors.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SAKU_ASSET_ICON_OPTIONS.chunked(presetColumns).forEach { rowOptions ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowOptions.forEach { option ->
                                            val label = if (isEn) option.labelEn else option.labelId
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(sakuColors.surfaceVariant)
                                                    .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = option.iconRes),
                                                    contentDescription = label,
                                                    tint = sakuColors.pillText,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = sakuColors.textDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                        repeat(presetColumns - rowOptions.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    renamingTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            containerColor = sakuColors.surface,
            titleContentColor = sakuColors.title,
            textContentColor = sakuColors.textDark,
            title = {
                Text(
                    text = if (isEn) "Rename Logo" else "Ubah Nama Logo",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (isEn) "e.g. BRI, SeaBank" else "Contoh: BRI, SeaBank",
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
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameText.trim()
                        if (trimmed.isNotEmpty() && resolvedPreferences != null) {
                            when (target) {
                                is EditableLogoTarget.Custom -> {
                                    resolvedPreferences.updateCustomAssetIconLabel(target.icon.id, trimmed)
                                }
                                is EditableLogoTarget.Brand -> {
                                    resolvedPreferences.updateBrandAssetLogoLabel(target.logo.key, trimmed)
                                }
                            }
                        }
                        renamingTarget = null
                    }
                ) {
                    Text(
                        text = strings.saveChangesBtn,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) {
                    Text(
                        text = strings.cancel,
                        color = sakuColors.textSecondary
                    )
                }
            }
        )
    }

    deletingTarget?.let { target ->
        val usedCount = when (target) {
            is EditableLogoTarget.Custom -> {
                assetsData.assets.count { it.customIconPath == target.icon.imagePath }
            }
            is EditableLogoTarget.Brand -> {
                assetsData.assets.count {
                    it.customIconPath.isNullOrBlank() && it.iconKey == target.logo.key
                }
            }
        }
        val targetLabel = when (target) {
            is EditableLogoTarget.Custom -> target.icon.label
            is EditableLogoTarget.Brand -> target.logo.label
        }
        AlertDialog(
            onDismissRequest = { deletingTarget = null },
            containerColor = sakuColors.surface,
            titleContentColor = sakuColors.title,
            textContentColor = sakuColors.textDark,
            title = {
                Text(
                    text = if (isEn) "Delete Asset Logo?" else "Hapus Logo Aset?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (usedCount > 0) {
                        if (isEn) {
                            "This logo is currently used by $usedCount asset(s). Removing it will revert those assets to their default icon."
                        } else {
                            "Logo ini sedang dipakai di $usedCount aset. Jika dihapus, aset tersebut akan kembali ke ikon bawaan."
                        }
                    } else {
                        if (isEn) {
                            "Remove \"$targetLabel\" from your saved asset logos?"
                        } else {
                            "Hapus \"$targetLabel\" dari daftar logo aset tersimpan?"
                        }
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (target) {
                            is EditableLogoTarget.Custom -> {
                                val removed = resolvedPreferences?.removeCustomAssetIcon(target.icon.id)
                                if (removed != null) {
                                    resolvedRepository.clearCustomIconReferences(removed.imagePath)
                                    ImageUtils.deleteAssetIcon(removed.imagePath)
                                }
                            }
                            is EditableLogoTarget.Brand -> {
                                val removed = resolvedPreferences?.removeBrandAssetLogo(target.logo.key)
                                if (removed != null) {
                                    resolvedRepository.clearBrandLogoReferences(removed.key)
                                }
                            }
                        }
                        deletingTarget = null
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (isEn) "Logo deleted" else "Logo berhasil dihapus"
                            )
                        }
                    }
                ) {
                    Text(
                        text = if (isEn) "Delete" else "Hapus",
                        fontWeight = FontWeight.Bold,
                        color = SakuExpenseRed
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTarget = null }) {
                    Text(
                        text = strings.cancel,
                        color = sakuColors.textSecondary
                    )
                }
            }
        )
    }
}

private sealed interface EditableLogoTarget {
    data class Custom(val icon: CustomAssetIcon) : EditableLogoTarget
    data class Brand(val logo: BrandAssetLogo) : EditableLogoTarget
}

@Composable
private fun SavedAssetIconRow(
    iconKey: String,
    customIconPath: String?,
    title: String,
    isEn: Boolean,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current

    AssetLibraryRow(
        iconKey = iconKey,
        customIconPath = customIconPath,
        title = title
    ) {
        IconButton(
            onClick = onRenameClick,
            modifier = Modifier
                .size(44.dp)
                .semantics {
                    contentDescription = if (isEn) "Rename logo $title" else "Ubah nama logo $title"
                }
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.Edit),
                contentDescription = null,
                tint = sakuColors.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onDeleteClick,
            modifier = Modifier
                .size(44.dp)
                .semantics {
                    contentDescription = if (isEn) "Delete logo $title" else "Hapus logo $title"
                }
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.Delete),
                contentDescription = null,
                tint = SakuExpenseRed,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AssetLibraryRow(
    iconKey: String,
    customIconPath: String?,
    title: String,
    trailingActions: @Composable () -> Unit = {}
) {
    val sakuColors = LocalSakuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AssetAvatar(
                iconKey = iconKey,
                customIconPath = customIconPath,
                contentDescription = title,
                size = 44.dp,
                cornerRadius = 10.dp
            )

            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            trailingActions()
        }
    }
}

@Preview(name = "Asset Icons Light", device = Devices.PIXEL_7)
@Composable
private fun AssetIconsScreenPreview() {
    SAKUTheme(darkTheme = false) {
        AssetIconsScreen()
    }
}

@Preview(name = "Asset Icons Dark", device = Devices.PIXEL_7)
@Composable
private fun AssetIconsScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        AssetIconsScreen()
    }
}
