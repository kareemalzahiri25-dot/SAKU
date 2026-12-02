package com.saku.app.ui.transaction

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.TransactionDetail
import com.saku.app.data.CategoryType
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.localization.localizeTransactionTitle
import com.saku.app.data.toDetail
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.EmptySectionStateCard
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuIncomeGreen
import com.saku.app.ui.theme.SakuMint
import com.saku.app.ui.theme.sakuColors
import kotlin.math.abs

private data class HistoryFilterOption(
    val label: String,
    val icon: ImageVector,
    val activeBg: Color,
    val activeContent: Color
)

private val HistoryTabularStyle = TextStyle(fontFeatureSettings = "tnum")

/** Dedicated full transaction history screen opened via Beranda's View All action. */
@Composable
fun TransactionHistoryScreen(
    onNavigateBack: () -> Unit = {},
    onTransactionClick: (TransactionDetail) -> Unit = {},
    dataRepository: DataRepository? = null,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val resolvedRepository = dataRepository ?: remember(context, isPreview) {
        if (isPreview) DefaultDataRepository() else DefaultDataRepository.getInstance(context)
    }

    val allTransactions by resolvedRepository.allTransactions.collectAsState()
    var selectedFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Expense, 2 = Income

    val filteredTransactions = remember(allTransactions, selectedFilter) {
        when (selectedFilter) {
            1 -> allTransactions.filter { it.isExpense }
            2 -> allTransactions.filter { !it.isExpense }
            else -> allTransactions
        }
    }

    SakuAdaptiveFormScaffold(
        includeImePadding = false,
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header with Circular Back Button & Count
            item(key = "history_header") {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(sakuColors.surface)
                                .border(1.dp, sakuColors.border, CircleShape)
                                .clickable(role = Role.Button, onClick = onNavigateBack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Back),
                                contentDescription = strings.back,
                                tint = sakuColors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = strings.recentTransactionsSection,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(sakuColors.pillBg)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${filteredTransactions.size} ${if (isEn) "Items" else "Transaksi"}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.pillText,
                                style = HistoryTabularStyle,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // 2. Filter Chips: All | Expenses | Income
            item(key = "history_filter_chips") {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    val yellowFilter = Color(0xFFEAB308)
                    val brightGreenFilter = Color(0xFF22C55E)
                    val filterOptions = listOf(
                        HistoryFilterOption(
                            label = strings.filterAll,
                            icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                            activeBg = yellowFilter,
                            activeContent = Color(0xFF142921)
                        ),
                        HistoryFilterOption(
                            label = strings.filterExpense,
                            icon = Icons.Outlined.NorthEast,
                            activeBg = SakuExpenseRed,
                            activeContent = Color.White
                        ),
                        HistoryFilterOption(
                            label = strings.filterIncome,
                            icon = Icons.Outlined.SouthWest,
                            activeBg = brightGreenFilter,
                            activeContent = Color.White
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filterOptions.forEachIndexed { index, option ->
                            val isSelected = selectedFilter == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) option.activeBg else sakuColors.surface)
                                    .border(
                                        1.dp,
                                        if (isSelected) option.activeBg else option.activeBg.copy(alpha = 0.5f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedFilter = index }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = option.label,
                                        tint = if (isSelected) option.activeContent else option.activeBg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = option.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) option.activeContent else sakuColors.chipInactiveText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Date-grouped Transactions or Empty State
            if (filteredTransactions.isEmpty()) {
                item(key = "history_empty_state") {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        EmptySectionStateCard(
                            iconRes = SakuIcons.Reports,
                            title = if (isEn) "No transactions found" else "Belum ada transaksi",
                            description = if (isEn) {
                                "Try changing the filter or add a new transaction from the home screen."
                            } else {
                                "Coba ubah filter atau catat transaksi baru melalui tombol +."
                            },
                            primaryLabel = if (selectedFilter != 0) strings.resetFilterBtn else null,
                            onPrimaryClick = if (selectedFilter != 0) {
                                { selectedFilter = 0 }
                            } else {
                                null
                            }
                        )
                    }
                }
            } else {
                val grouped = filteredTransactions.groupBy { tx ->
                    tx.dateText.substringBefore(",")
                }

                item(key = "history_grouped_card") {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                                .background(sakuColors.surface, RoundedCornerShape(20.dp))
                                .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                grouped.forEach { (dateHeader, txsInDate) ->
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(sakuColors.trackBg)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = dateHeader,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sakuColors.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))

                                        txsInDate.forEachIndexed { idx, tx ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clickable { onTransactionClick(tx.toDetail()) }
                                                    .padding(vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    val (bgColor, iconColor) = when (tx.categoryType) {
                                                        CategoryType.FOOD -> Pair(SakuAmberBg, SakuAmber)
                                                        CategoryType.TRANSPORT -> Pair(SakuBlueBg, SakuBlue)
                                                        CategoryType.INCOME -> Pair(SakuMint, SakuEmerald)
                                                        else -> Pair(sakuColors.trackBg, sakuColors.primary)
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .background(bgColor, RoundedCornerShape(10.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = SakuIcons.forCategoryType(tx.categoryType)),
                                                            contentDescription = null,
                                                            tint = iconColor,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column {
                                                        Text(
                                                            text = strings.localizeTransactionTitle(tx.title),
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = sakuColors.title,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            val sourceTagText = when {
                                                                tx.pocketName.isNotBlank() -> strings.localizePocketName(tx.pocketName)
                                                                tx.isDirectAssetExpense -> if (isEn) "Direct Asset" else "Langsung Aset"
                                                                else -> if (isEn) "Asset Account" else "Akun Aset"
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(4.dp))
                                                                    .background(sakuColors.trackBg)
                                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                                            ) {
                                                                Text(
                                                                    text = sourceTagText,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    color = sakuColors.textSecondary,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            val timePart = tx.dateText.substringAfter(",", "").trim()
                                                            if (timePart.isNotBlank()) {
                                                                Text(
                                                                    text = timePart,
                                                                    fontSize = 11.sp,
                                                                    color = sakuColors.textSecondary,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                Spacer(modifier = Modifier.width(10.dp))

                                                Text(
                                                    text = if (tx.isExpense) {
                                                        "-${formatRupiah(abs(tx.amount))}"
                                                    } else {
                                                        "+${formatRupiah(tx.amount)}"
                                                    },
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (tx.isExpense) SakuExpenseRed else SakuIncomeGreen,
                                                    style = HistoryTabularStyle,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }

                                            if (idx < txsInDate.lastIndex) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(1.dp)
                                                        .background(sakuColors.border)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "history_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Preview(name = "Transaction History Light", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun TransactionHistoryScreenPreview() {
    SAKUTheme {
        TransactionHistoryScreen(dataRepository = DefaultDataRepository())
    }
}
