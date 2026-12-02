package com.saku.app.ui.assets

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import com.saku.app.data.AssetClass
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.AssetAvatar
import com.saku.app.ui.common.AssetIconPickerSection
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.transaction.RupiahDigitsVisualTransformation

private val AssetTabularStyle = TextStyle(fontFeatureSettings = "tnum")
private const val MAX_ASSET_DIGITS = 13

@Composable
fun AddAssetScreen(
    onNavigateBack: () -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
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

    var assetAmount by remember { mutableLongStateOf(0L) }
    var assetAmountText by remember { mutableStateOf("") }
    var assetName by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf(SakuIcons.DEFAULT_ASSET_ICON_KEY) }
    var selectedCustomIconPath by remember { mutableStateOf<String?>(null) }

    val amountTransformation = remember { RupiahDigitsVisualTransformation() }
    val isFormComplete = assetAmount > 0L && assetName.trim().isNotEmpty()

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
                .padding(innerPadding)
                .testTag("AddAssetList"),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Header Row: Back + Centered Title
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
                            text = strings.addAssetTitle,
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

            // 2. Card 1: Nilai Saldo
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) "Balance Amount" else "Nilai Saldo",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textSecondary
                            )
                            if (assetAmount > 0L) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(sakuColors.pillBg)
                                        .clickable(role = Role.Button) {
                                            assetAmount = 0L
                                            assetAmountText = ""
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.reset,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.pillText
                                    )
                                }
                            }
                        }

                        AutoFitSingleLineText(
                            text = formatRupiah(assetAmount),
                            color = sakuColors.textDark,
                            maxFontSize = 28.sp,
                            minFontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = assetAmountText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(MAX_ASSET_DIGITS)
                                assetAmountText = digits
                                assetAmount = digits.toLongOrNull() ?: 0L
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("AssetAmountInput"),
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
                                    text = if (isEn) "e.g. 2.500.000" else "Contoh: 2.500.000",
                                    fontSize = 14.sp,
                                    color = sakuColors.textMuted
                                )
                            },
                            textStyle = AssetTabularStyle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = inputColors
                        )

                        // Quick Add Nominal Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val chips = listOf(
                                Pair(if (isEn) "+100k" else "+100rb", 100_000L),
                                Pair(if (isEn) "+500k" else "+500rb", 500_000L),
                                Pair(if (isEn) "+1M" else "+1 Juta", 1_000_000L),
                                Pair(if (isEn) "+5M" else "+5 Juta", 5_000_000L)
                            )
                            chips.forEach { (label, delta) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(sakuColors.surfaceVariant)
                                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) {
                                            assetAmount = (assetAmount + delta).coerceAtMost(9_999_999_999_999L)
                                            assetAmountText = assetAmount.toString()
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.textDark,
                                        style = AssetTabularStyle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Card 2: Ikon & Nama Aset
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AssetAvatar(
                                iconKey = selectedIconKey,
                                customIconPath = selectedCustomIconPath,
                                contentDescription = assetName.ifBlank {
                                    if (isEn) "Asset icon preview" else "Pratinjau ikon aset"
                                },
                                size = 48.dp,
                                cornerRadius = 12.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (isEn) "Asset Name" else "Nama Aset",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.title
                                )
                                Text(
                                    text = if (isEn) {
                                        "Name your asset and choose its icon or logo."
                                    } else {
                                        "Beri nama aset dan pilih ikon atau logonya."
                                    },
                                    fontSize = 12.sp,
                                    color = sakuColors.textSecondary,
                                    lineHeight = 17.sp
                                )
                            }
                        }

                        OutlinedTextField(
                            value = assetName,
                            onValueChange = { assetName = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("AssetNameInput"),
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = if (isEn) {
                                        "e.g. BRI, BCA, GoPay"
                                    } else {
                                        "Contoh: BRI, BCA, GoPay"
                                    },
                                    fontSize = 13.sp,
                                    color = sakuColors.textMuted
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = inputColors
                        )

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
                            showUploadButton = false
                        )
                    }
                }
            }

            // 4. Completion Hint & Conditional Primary CTA
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!isFormComplete) {
                            Text(
                                text = if (isEn) {
                                    "Fill in balance amount and asset name to save."
                                } else {
                                    "Lengkapi nilai saldo dan nama aset untuk menyimpan."
                                },
                                fontSize = 12.sp,
                                color = sakuColors.textSecondary,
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
                                        resolvedRepository.addAssetWithOptions(
                                            name = assetName.trim(),
                                            institution = "",
                                            amount = assetAmount.coerceAtLeast(0L),
                                            assetClass = AssetClass.CASH,
                                            yieldText = "",
                                            isLiquid = true,
                                            includeInBalance = true,
                                            iconKey = selectedIconKey,
                                            customIconPath = selectedCustomIconPath
                                        )
                                        onNavigateBack()
                                    }
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = strings.assetSaveBtn,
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

@Preview(name = "Tambah Aset Screen Light", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun AddAssetScreenPreview() {
    SAKUTheme {
        AddAssetScreen()
    }
}

@Preview(
    name = "Tambah Aset Screen Dark",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun AddAssetScreenDarkPreview() {
    SAKUTheme(darkTheme = true) {
        AddAssetScreen()
    }
}
