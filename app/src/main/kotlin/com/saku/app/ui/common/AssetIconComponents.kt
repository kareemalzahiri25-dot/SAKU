package com.saku.app.ui.common

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.painter.BitmapPainter
import com.saku.app.data.BrandAssetLogo
import com.saku.app.data.CustomAssetIcon
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKU_ASSET_BRAND_LOGOS
import com.saku.app.ui.theme.SAKU_ASSET_ICON_OPTIONS
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.util.ImageUtils

/**
 * Renders either the user's uploaded custom asset logo, a bundled brand logo (BRI, DANA, GoPay)
 * fit cleanly inside a soft white rounded frame, or a monoline built-in vector icon resolved by [iconKey].
 */
@Composable
fun AssetAvatar(
    iconKey: String,
    customIconPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    cornerRadius: Dp = 10.dp,
    presetBgColor: Color? = null,
    presetTintColor: Color? = null,
    iconFraction: Float = 0.48f
) {
    val sakuColors = LocalSakuColors.current
    val customBitmap = ImageUtils.rememberAssetIconBitmap(customIconPath)
    val brandLogoRes = SakuIcons.assetBrandLogoResOrNull(iconKey)

    val logoPainter: Painter? = when {
        customBitmap != null -> BitmapPainter(customBitmap)
        brandLogoRes != null -> painterResource(id = brandLogoRes)
        else -> null
    }

    if (logoPainter != null) {
        val innerPadding = (size * 0.10f).coerceAtLeast(2.dp)
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(Color.White)
                .border(1.dp, sakuColors.border, RoundedCornerShape(cornerRadius))
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = logoPainter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val bg = presetBgColor ?: sakuColors.pillBg
        val tint = presetTintColor ?: sakuColors.pillText
        val iconSize = (size * iconFraction).coerceAtLeast(12.dp)
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(cornerRadius))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = SakuIcons.assetPresetRes(iconKey)),
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Selectable logo tile used inside [AssetIconPickerSection] for both uploaded logos and bundled brand logos.
 */
@Composable
private fun SelectableLogoTile(
    iconKey: String,
    customIconPath: String?,
    contentDescription: String,
    isSelected: Boolean,
    tileSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Box(
        modifier = modifier
            .size(tileSize)
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) sakuColors.title else sakuColors.border,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        AssetAvatar(
            iconKey = iconKey,
            customIconPath = customIconPath,
            contentDescription = contentDescription,
            size = tileSize,
            cornerRadius = 12.dp
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(16.dp)
                    .background(SakuEmerald, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.Check),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

/**
 * Interactive asset icon picker combining user-uploaded logos, bundled brand logos (BRI, DANA, GoPay),
 * and built-in monoline preset icons.
 */
@Composable
fun AssetIconPickerSection(
    selectedIconKey: String,
    selectedCustomIconPath: String?,
    customIcons: List<CustomAssetIcon>,
    isEn: Boolean,
    onSelectBuiltinIcon: (String) -> Unit,
    onSelectCustomIcon: (CustomAssetIcon) -> Unit,
    onAddCustomIcon: ((imagePath: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    brandLogos: List<BrandAssetLogo> = AppPreferences.DEFAULT_BRAND_ASSET_LOGOS,
    compact: Boolean = false,
    showUploadButton: Boolean = onAddCustomIcon != null
) {
    val sakuColors = LocalSakuColors.current
    val context = LocalContext.current
    var uploadErrorText by remember { mutableStateOf<String?>(null) }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = ImageUtils.saveAssetIconFromUri(context, uri)
            if (savedPath != null) {
                uploadErrorText = null
                onAddCustomIcon?.invoke(savedPath)
            } else {
                uploadErrorText = if (isEn) {
                    "Could not load this image. Please choose a valid PNG or JPG file."
                } else {
                    "Gambar gagal dimuat. Pilih berkas PNG atau JPG yang valid."
                }
            }
        }
    }

    val tileSize = if (compact) 48.dp else 54.dp
    val isBrandLogoActive = selectedCustomIconPath.isNullOrBlank() &&
        SakuIcons.assetBrandLogoResOrNull(selectedIconKey) != null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEn) "Icon & Logo" else "Ikon & Logo Aset",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = sakuColors.textDark
            )

            if (!selectedCustomIconPath.isNullOrBlank() || isBrandLogoActive) {
                Text(
                    text = if (isEn) "Use Built-in Icon" else "Pakai Ikon Bawaan",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.title,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            onSelectBuiltinIcon(SakuIcons.DEFAULT_ASSET_ICON_KEY)
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        // Row 1: Optional Upload button + saved user logos + bundled brand logos (BRI, DANA, GoPay)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showUploadButton && onAddCustomIcon != null) {
                item(key = "upload_logo_tile") {
                    Row(
                        modifier = Modifier
                            .heightIn(min = tileSize)
                            .clip(RoundedCornerShape(12.dp))
                            .background(sakuColors.surfaceVariant)
                            .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) {
                                logoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("UploadAssetIconButton"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Gallery),
                            contentDescription = null,
                            tint = sakuColors.title,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Upload Logo",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.title,
                            maxLines = 1
                        )
                    }
                }
            }

            items(customIcons, key = { it.id }) { customIcon ->
                SelectableLogoTile(
                    iconKey = SakuIcons.DEFAULT_ASSET_ICON_KEY,
                    customIconPath = customIcon.imagePath,
                    contentDescription = customIcon.label.ifBlank {
                        if (isEn) "Uploaded logo" else "Logo unggahan"
                    },
                    isSelected = selectedCustomIconPath == customIcon.imagePath,
                    tileSize = tileSize,
                    onClick = { onSelectCustomIcon(customIcon) }
                )
            }

            items(brandLogos, key = { "brand_${it.key}" }) { brandLogo ->
                SelectableLogoTile(
                    iconKey = brandLogo.key,
                    customIconPath = null,
                    contentDescription = brandLogo.label,
                    isSelected = selectedCustomIconPath.isNullOrBlank() && selectedIconKey == brandLogo.key,
                    tileSize = tileSize,
                    onClick = { onSelectBuiltinIcon(brandLogo.key) },
                    modifier = Modifier.testTag("BrandAssetLogo_${brandLogo.key}")
                )
            }
        }

        if (uploadErrorText != null) {
            Text(
                text = uploadErrorText.orEmpty(),
                fontSize = 11.5.sp,
                color = SakuExpenseRed,
                lineHeight = 16.sp
            )
        }

        // Row 2: Built-in monoline fallback icons
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isEn) "Built-in Icons" else "Ikon Bawaan",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = sakuColors.textSecondary
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SAKU_ASSET_ICON_OPTIONS, key = { it.key }) { option ->
                    val isSelected = selectedCustomIconPath.isNullOrBlank() && selectedIconKey == option.key
                    val label = if (isEn) option.labelEn else option.labelId
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) sakuColors.pillBg else sakuColors.surfaceVariant)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) sakuColors.title else sakuColors.border,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(role = Role.RadioButton) { onSelectBuiltinIcon(option.key) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("BuiltinAssetIcon_${option.key}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = option.iconRes),
                            contentDescription = null,
                            tint = if (isSelected) sakuColors.pillText else sakuColors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) sakuColors.pillText else sakuColors.textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
