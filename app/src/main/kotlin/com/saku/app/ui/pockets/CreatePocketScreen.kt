package com.saku.app.ui.pockets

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizePocketCategory
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatRupiah
import androidx.compose.ui.res.painterResource
import com.saku.app.ui.theme.SAKU_POCKET_ICON_OPTIONS
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.LocalSakuColors

@Composable
fun CreatePocketScreen(
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current

    var pocketName by remember(isEn) { mutableStateOf(if (isEn) "Digital Subscriptions & Fun" else "Langganan & Hiburan Digital") }
    var limitAmount by remember { mutableLongStateOf(1000000L) }
    var limitText by remember { mutableStateOf("1000000") }
    var selectedCategory by remember { mutableStateOf(PocketCategory.KEINGINAN) }
    var selectedColorIndex by remember { mutableStateOf(3) } // Purple by default
    var selectedIconIndex by remember { mutableStateOf(0) } // Sparkle
    var isAlertEnabled by remember { mutableStateOf(true) }
    val cycleOptions = remember(isEn) {
        if (isEn) {
            listOf("1st of Every Month", "25th of Every Month (Payday)", "Every Monday (Weekly)")
        } else {
            listOf("Setiap Tanggal 1 Awal Bulan", "Setiap Tanggal 25 (Gajian)", "Setiap Hari Senin (Mingguan)")
        }
    }
    var resetCycle by remember(isEn) { mutableStateOf(cycleOptions.first()) }
    var resetCycleMenuExpanded by remember { mutableStateOf(false) }

    val colors = listOf(
        Color(0xFFD97706), // Amber
        Color(0xFF059669), // Green
        Color(0xFF2563EB), // Blue
        Color(0xFF7C3AED), // Purple
        Color(0xFFEF4444), // Red
        Color(0xFF114232)  // Dark Green
    )

    val iconOptions = SAKU_POCKET_ICON_OPTIONS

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
            // 1. Top Header Row: Back + Title + Batal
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
                                .clickable(onClick = onNavigateBack),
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
                                .padding(horizontal = 8.dp)
                        )

                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onNavigateBack)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.cancel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = sakuColors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 2. Card Hero Limit (Frame 1823)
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
                        Column {
                            Text(
                                text = if (isEn) "Monthly Limit Allocation" else "Alokasi Limit Bulanan",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = sakuColors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AutoFitSingleLineText(
                                    text = formatRupiah(limitAmount),
                                    color = sakuColors.textDark,
                                    maxFontSize = 28.sp,
                                    minFontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                // Blinking cursor
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(26.dp)
                                        .background(SakuEmerald, RoundedCornerShape(1.dp))
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = limitText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(12)
                                    limitText = digits
                                    limitAmount = digits.toLongOrNull() ?: 0L
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                prefix = { Text("Rp ") },
                                textStyle = TextStyle(fontFeatureSettings = "tnum"),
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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Quick Chips: -100rb, +100rb, +500rb, +1 Juta
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val chips = listOf(
                                    Pair(if (isEn) "-100k" else "-100rb", -100000L),
                                    Pair(if (isEn) "+100k" else "+100rb", 100000L),
                                    Pair(if (isEn) "+500k" else "+500rb", 500000L),
                                    Pair(if (isEn) "+1M" else "+1 Juta", 1000000L)
                                )
                                chips.forEach { (label, value) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (value == 1000000L) sakuColors.pillBg else sakuColors.surfaceVariant)
                                            .border(
                                                width = if (value == 1000000L) 1.dp else 0.dp,
                                                color = if (value == 1000000L) SakuEmerald else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                limitAmount = (limitAmount + value).coerceAtLeast(0L)
                                                limitText = limitAmount.toString()
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (value == 1000000L) sakuColors.pillText else sakuColors.textDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Card Form Details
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
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // A. Nama Kantong
                        Column {
                            Text(
                                text = strings.pocketNameLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = pocketName,
                                onValueChange = { pocketName = it },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = sakuColors.surfaceVariant,
                                    unfocusedContainerColor = sakuColors.surfaceVariant,
                                    focusedBorderColor = sakuColors.title,
                                    unfocusedBorderColor = sakuColors.border,
                                    focusedTextColor = sakuColors.textDark,
                                    unfocusedTextColor = sakuColors.textDark
                                ),
                                singleLine = true
                            )
                        }

                        // B. Kategori Pos Anggaran
                        Column {
                            Text(
                                text = strings.pocketCategoryLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark
                            )
                            Spacer(modifier = Modifier.height(8.dp))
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
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(if (isSelected) sakuColors.title else sakuColors.surfaceVariant)
                                            .border(
                                                1.dp,
                                                if (isSelected) sakuColors.title else sakuColors.border,
                                                RoundedCornerShape(15.dp)
                                            )
                                            .clickable { selectedCategory = cat }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.localizePocketCategory(cat),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) (if (sakuColors.isDark) Color(0xFF0F241C) else Color.White) else sakuColors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // C. Warna & Ikon Identitas
                        Column {
                            Text(
                                text = strings.pocketIconColorLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark
                            )
                            Spacer(modifier = Modifier.height(10.dp))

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
                                            .clickable { selectedColorIndex = index },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                                .border(
                                                    width = if (isSelected) 3.dp else 1.5.dp,
                                                    color = if (isSelected) sakuColors.title else Color.White,
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Icon Boxes Selector
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    iconOptions.take(4).forEachIndexed { index, option ->
                                        val isSelected = selectedIconIndex == index
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .shadow(1.dp, RoundedCornerShape(12.dp), spotColor = sakuColors.cardShadow)
                                                .background(
                                                    if (isSelected) sakuColors.pillBg else sakuColors.surfaceVariant,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) sakuColors.title else sakuColors.border,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { selectedIconIndex = index },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = option.iconRes),
                                                contentDescription = option.label,
                                                tint = if (isSelected) sakuColors.pillText else sakuColors.textSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    iconOptions.drop(4).forEachIndexed { i, option ->
                                        val index = i + 4
                                        val isSelected = selectedIconIndex == index
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .shadow(1.dp, RoundedCornerShape(12.dp), spotColor = sakuColors.cardShadow)
                                                .background(
                                                    if (isSelected) sakuColors.pillBg else sakuColors.surfaceVariant,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) sakuColors.title else sakuColors.border,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { selectedIconIndex = index },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(id = option.iconRes),
                                                contentDescription = option.label,
                                                tint = if (isSelected) sakuColors.pillText else sakuColors.textSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Divider
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(sakuColors.divider)
                        )

                        // D. Peringatan Batas Anggaran
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "Budget Limit Warning" else "Peringatan Batas Anggaran",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isEn) "Send warning alert when pocket quota reaches ≥ 80%" else "Beri sinyal peringatan waspada saat kuota kantong terpakai ≥ 80%",
                                    fontSize = 11.sp,
                                    color = sakuColors.textSecondary,
                                    lineHeight = 15.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = isAlertEnabled,
                                onCheckedChange = { isAlertEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = sakuColors.title,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = sakuColors.border
                                )
                            )
                        }

                        // E. Siklus Reset Anggaran
                        Column {
                            Text(
                                text = strings.pocketResetCycleLabel,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(sakuColors.surfaceVariant)
                                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                        .clickable { resetCycleMenuExpanded = true }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = resetCycle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = sakuColors.textDark
                                        )
                                        Text(
                                            text = "▾",
                                            fontSize = 14.sp,
                                            color = sakuColors.textSecondary
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = resetCycleMenuExpanded,
                                    onDismissRequest = { resetCycleMenuExpanded = false }
                                ) {
                                    cycleOptions.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                resetCycle = option
                                                resetCycleMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }

            // 4. CTA Buttons
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Primary Submit Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = sakuColors.cardShadow)
                            .clip(RoundedCornerShape(16.dp))
                            .background(sakuColors.title)
                            .clickable {
                                val chosenColor = colors.getOrElse(selectedColorIndex) { SakuAmber }
                                val chosenIcon = iconOptions.getOrElse(selectedIconIndex) { iconOptions.first() }
                                val inferredCategoryType = when (chosenIcon.id) {
                                    "food", "groceries" -> CategoryType.FOOD
                                    "transport" -> CategoryType.TRANSPORT
                                    "entertainment" -> CategoryType.ENTERTAINMENT
                                    else -> when (selectedCategory) {
                                        PocketCategory.POKOK -> CategoryType.FOOD
                                        PocketCategory.KEINGINAN -> CategoryType.ENTERTAINMENT
                                        else -> CategoryType.GENERAL
                                    }
                                }
                                DefaultDataRepository.getInstance(context).addPocketWithOptions(
                                    name = pocketName.trim().ifEmpty { if (isEn) "New Pocket" else "Kantong Baru" },
                                    category = selectedCategory,
                                    limit = limitAmount.coerceAtLeast(0L),
                                    accentColor = chosenColor,
                                    bgColor = chosenColor.copy(alpha = 0.14f),
                                    categoryType = inferredCategoryType,
                                    iconRes = chosenIcon.iconRes,
                                    alertEnabled = isAlertEnabled,
                                    resetCycle = resetCycle
                                )
                                onNavigateBack()
                            }
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${strings.pocketSaveBtn}  ✓",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sakuColors.isDark) Color(0xFF0F241C) else Color.White
                        )
                    }

                    // Secondary Cancel Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(sakuColors.surface)
                            .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                            .clickable(onClick = onNavigateBack)
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Back to Pockets List" else "Kembali ke Daftar Kantong",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.textSecondary
                        )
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

@Preview(name = "Buat Kantong Screen", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun CreatePocketScreenPreview() {
    SAKUTheme {
        CreatePocketScreen()
    }
}
