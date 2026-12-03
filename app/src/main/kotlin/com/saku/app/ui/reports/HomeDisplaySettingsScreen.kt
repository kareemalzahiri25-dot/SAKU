package com.saku.app.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.preference.HomeBalanceMode
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDisplaySettingsScreen(
    onNavigateBack: () -> Unit = {},
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedPrefs = appPreferences ?: remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }
    val colors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings

    val homeBalanceVisible by (resolvedPrefs?.homeBalanceVisible?.collectAsState()
        ?: remember { mutableStateOf(true) })
    val homeBalanceMode by (resolvedPrefs?.homeBalanceMode?.collectAsState()
        ?: remember { mutableStateOf(HomeBalanceMode.MONTHLY) })
    val hideHomeTotalAmount by (resolvedPrefs?.hideHomeTotalAmount?.collectAsState()
        ?: remember { mutableStateOf(false) })

    var showBalanceVisibilitySheet by remember { mutableStateOf(false) }
    var showBalanceModeSheet by remember { mutableStateOf(false) }

    SakuAdaptiveFormScaffold(
        includeImePadding = false,
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = if (adaptive.isExpanded) 1040.dp else 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            ReportsSubScreenTopBar(
                title = if (isEn) "Home Display Settings" else "Pengaturan halaman beranda",
                topInset = innerPadding.calculateTopPadding(),
                maxContentWidth = maxContentWidth,
                horizontalPadding = hPad,
                onBack = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
            ) {
                // Row 1: Saldo (Tampilkan / Sembunyikan)
                AdaptiveCenteredItem(
                    maxWidth = maxContentWidth,
                    horizontalPadding = hPad,
                    modifier = Modifier.clickable(role = Role.Button) {
                        showBalanceVisibilitySheet = true
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Balance" else "Saldo",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textDark
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (homeBalanceVisible) {
                                    if (isEn) "Show" else "Tampilkan"
                                } else {
                                    if (isEn) "Hide" else "Sembunyikan"
                                },
                                fontSize = 13.5.sp,
                                color = colors.textSecondary
                            )
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronRight),
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.divider)

                // Row 2: Mode tampilan saldo (Saldo bulanan / Saldo total)
                AdaptiveCenteredItem(
                    maxWidth = maxContentWidth,
                    horizontalPadding = hPad,
                    modifier = Modifier.clickable(role = Role.Button) {
                        showBalanceModeSheet = true
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Balance display mode" else "Mode tampilan saldo",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textDark
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (homeBalanceMode) {
                                    HomeBalanceMode.MONTHLY -> if (isEn) "Monthly balance" else "Saldo bulanan"
                                    HomeBalanceMode.TOTAL -> if (isEn) "Total balance" else "Saldo total"
                                },
                                fontSize = 13.5.sp,
                                color = colors.textSecondary
                            )
                            Icon(
                                painter = painterResource(id = SakuIcons.ChevronRight),
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(color = colors.divider)

                // Row 3: Sembunyikan jumlah total di beranda
                AdaptiveCenteredItem(
                    maxWidth = maxContentWidth,
                    horizontalPadding = hPad
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) "Hide total amounts on home" else "Sembunyikan jumlah total di beranda",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textDark,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Switch(
                            checked = hideHomeTotalAmount,
                            onCheckedChange = { checked ->
                                resolvedPrefs?.setHideHomeTotalAmount(checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.primary,
                                uncheckedThumbColor = colors.textMuted,
                                uncheckedTrackColor = colors.trackBg
                            )
                        )
                    }
                }
                HorizontalDivider(color = colors.divider)
            }
        }
    }

    if (showBalanceVisibilitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showBalanceVisibilitySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            dragHandle = null
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SheetOptionCenterRow(
                    label = if (isEn) "Show" else "Tampilkan",
                    selected = homeBalanceVisible,
                    onClick = {
                        resolvedPrefs?.setHomeBalanceVisible(true)
                        showBalanceVisibilitySheet = false
                    }
                )
                HorizontalDivider(color = colors.divider)
                SheetOptionCenterRow(
                    label = if (isEn) "Hide" else "Sembunyikan",
                    selected = !homeBalanceVisible,
                    onClick = {
                        resolvedPrefs?.setHomeBalanceVisible(false)
                        showBalanceVisibilitySheet = false
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showBalanceModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBalanceModeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            dragHandle = null
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SheetOptionCheckRow(
                    label = if (isEn) "Monthly balance" else "Saldo bulanan",
                    selected = homeBalanceMode == HomeBalanceMode.MONTHLY,
                    onClick = {
                        resolvedPrefs?.setHomeBalanceMode(HomeBalanceMode.MONTHLY)
                        showBalanceModeSheet = false
                    }
                )
                HorizontalDivider(color = colors.divider)
                SheetOptionCheckRow(
                    label = if (isEn) "Total balance" else "Saldo total",
                    selected = homeBalanceMode == HomeBalanceMode.TOTAL,
                    onClick = {
                        resolvedPrefs?.setHomeBalanceMode(HomeBalanceMode.TOTAL)
                        showBalanceModeSheet = false
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SheetOptionCenterRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalSakuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) colors.primary else colors.textDark,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SheetOptionCheckRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalSakuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) colors.primary else colors.textDark
        )
        if (selected) {
            Icon(
                painter = painterResource(id = SakuIcons.Check),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Preview(showBackground = true, device = Devices.PIXEL_7)
@Composable
private fun HomeDisplaySettingsScreenPreview() {
    SAKUTheme {
        HomeDisplaySettingsScreen()
    }
}
