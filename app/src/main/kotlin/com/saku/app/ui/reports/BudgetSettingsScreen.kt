package com.saku.app.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.formatLedgerAmount
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import kotlinx.coroutines.launch

private sealed interface SettingsBudgetTarget {
    data object MonthlyTotal : SettingsBudgetTarget
    data class Pocket(val item: PocketDetailItem) : SettingsBudgetTarget
}

@Composable
fun BudgetSettingsScreen(
    onNavigateBack: () -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    appPreferences: AppPreferences? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = remember(dataRepository, context, isPreview) {
        if (!isPreview && dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }
    val resolvedPrefs = appPreferences ?: remember(context, isPreview) {
        if (isPreview) null else AppPreferences.getInstance(context)
    }

    val colors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val pocketsData by resolvedRepository.pocketsData.collectAsState()
    val budgetOverride by (resolvedPrefs?.monthlyTotalBudgetOverride?.collectAsState()
        ?: remember { mutableStateOf<Long?>(null) })
    val effectiveTotalBudget = remember(pocketsData.pockets, budgetOverride) {
        resolveEffectiveMonthlyBudget(pocketsData.pockets, budgetOverride)
    }

    var activeEditTarget by remember { mutableStateOf<SettingsBudgetTarget?>(null) }

    SakuAdaptiveFormScaffold(
        includeImePadding = false,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                title = if (isEn) "Budget Settings" else "Pengaturan Anggaran",
                topInset = innerPadding.calculateTopPadding(),
                maxContentWidth = maxContentWidth,
                horizontalPadding = hPad,
                onBack = onNavigateBack
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                // Row 0: Anggaran Bulanan (Total)
                item(key = "settings_total_budget") {
                    BudgetSettingsRow(
                        label = if (isEn) "Monthly Budget" else "Anggaran Bulanan",
                        amount = effectiveTotalBudget,
                        maxContentWidth = maxContentWidth,
                        horizontalPadding = hPad,
                        isEn = isEn,
                        onClear = {
                            resolvedPrefs?.setMonthlyTotalBudgetOverride(0L)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isEn) "Monthly budget cleared" else "Anggaran bulanan direset"
                                )
                            }
                        },
                        onEdit = { activeEditTarget = SettingsBudgetTarget.MonthlyTotal }
                    )
                }

                // Rows 1..N: All pockets
                items(pocketsData.pockets, key = { "settings_pocket_${it.id}" }) { pocket ->
                    BudgetSettingsRow(
                        label = pocket.name,
                        amount = pocket.limit,
                        maxContentWidth = maxContentWidth,
                        horizontalPadding = hPad,
                        isEn = isEn,
                        iconRes = pocket.iconRes ?: SakuIcons.forPocketCategory(pocket.category),
                        iconTint = pocket.accentColor,
                        iconBg = pocket.bgColor,
                        onClear = {
                            resolvedRepository.updatePocket(
                                id = pocket.id,
                                name = pocket.name,
                                category = pocket.category,
                                limit = 0L
                            )
                            resolvedPrefs?.setMonthlyTotalBudgetOverride(null)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isEn) "${pocket.name} budget cleared" else "Anggaran ${pocket.name} direset"
                                )
                            }
                        },
                        onEdit = { activeEditTarget = SettingsBudgetTarget.Pocket(pocket) }
                    )
                }
            }
        }
    }

    activeEditTarget?.let { target ->
        val sheetTitle = when (target) {
            is SettingsBudgetTarget.MonthlyTotal -> if (isEn) "Monthly Budget" else "Anggaran Bulanan"
            is SettingsBudgetTarget.Pocket -> if (isEn) {
                "Monthly Budget - ${target.item.name}"
            } else {
                "Anggaran Bulanan - ${target.item.name}"
            }
        }
        val initialVal = when (target) {
            is SettingsBudgetTarget.MonthlyTotal -> effectiveTotalBudget
            is SettingsBudgetTarget.Pocket -> target.item.limit
        }
        BudgetNumpadBottomSheet(
            title = sheetTitle,
            initialAmount = initialVal,
            onDismiss = { activeEditTarget = null },
            onConfirm = { newLimit ->
                when (target) {
                    is SettingsBudgetTarget.MonthlyTotal -> {
                        resolvedPrefs?.setMonthlyTotalBudgetOverride(newLimit)
                    }
                    is SettingsBudgetTarget.Pocket -> {
                        resolvedRepository.updatePocket(
                            id = target.item.id,
                            name = target.item.name,
                            category = target.item.category,
                            limit = newLimit
                        )
                        resolvedPrefs?.setMonthlyTotalBudgetOverride(null)
                    }
                }
                activeEditTarget = null
            }
        )
    }
}

@Composable
private fun BudgetSettingsRow(
    label: String,
    amount: Long,
    maxContentWidth: androidx.compose.ui.unit.Dp,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    isEn: Boolean,
    iconRes: Int? = null,
    iconTint: Color = Color.Unspecified,
    iconBg: Color = Color.Unspecified,
    onClear: () -> Unit,
    onEdit: () -> Unit
) {
    val colors = LocalSakuColors.current
    val hasBudget = amount > 0L

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onEdit)
    ) {
        AdaptiveCenteredItem(
            maxWidth = maxContentWidth,
            horizontalPadding = horizontalPadding
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = hasBudget, role = Role.Button, onClick = onClear),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Delete),
                            contentDescription = if (isEn) "Clear budget" else "Hapus anggaran",
                            tint = if (hasBudget) SakuExpenseRed else colors.textMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (iconRes != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (iconBg == Color.Unspecified) colors.iconBoxBg else iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = iconRes),
                                contentDescription = null,
                                tint = if (iconTint == Color.Unspecified) colors.iconBoxTint else iconTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = if (iconRes == null) FontWeight.SemiBold else FontWeight.Medium,
                        color = colors.textDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (hasBudget) formatLedgerAmount(amount) else "Edit",
                        fontSize = 13.5.sp,
                        fontWeight = if (hasBudget) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (hasBudget) colors.textDark else colors.textSecondary,
                        style = ReportsTabularTextStyle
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
    }
}

@Preview(showBackground = true, device = Devices.PIXEL_7)
@Composable
private fun BudgetSettingsScreenPreview() {
    SAKUTheme {
        BudgetSettingsScreen()
    }
}
