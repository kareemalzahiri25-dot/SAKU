package com.saku.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.saku.app.Reports
import com.saku.app.TransactionDetail
import com.saku.app.data.CategoryType
import com.saku.app.data.DashboardSummary
import com.saku.app.data.TransactionItem
import com.saku.app.util.SakuDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

/** UI tests for the redesigned Riwayat / Pengelola Keuangan [MainScreen]. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    private fun sampleTransactionsForCurrentMonth(): List<TransactionItem> {
        val (year, month) = currentYearMonth()
        val monthShort = SakuDateUtils.monthShortNames(isEn = false)[month - 1]
        val d2 = "02 $monthShort $year, 14:30"
        val d1 = "01 $monthShort $year, 09:00"
        return listOf(
            TransactionItem(
                id = "test_inc_1",
                title = "Investasi Crypto",
                subtitle = "Aset",
                amount = 2_000_000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "",
                dateText = d2,
                timestampMillis = SakuDateUtils.parseDateTextToMillis(d2)
            ),
            TransactionItem(
                id = "test_exp_1",
                title = "Belanja Kebutuhan",
                subtitle = "Kebutuhan Pokok",
                amount = -2_000_000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                dateText = d2,
                timestampMillis = SakuDateUtils.parseDateTextToMillis(d2)
            ),
            TransactionItem(
                id = "test_exp_2",
                title = "Kopi & Snack",
                subtitle = "Makan & Minum",
                amount = -8_000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Makan & Minum",
                dateText = d1,
                timestampMillis = SakuDateUtils.parseDateTextToMillis(d1)
            )
        )
    }

    @Test
    fun dashboard_emptyState_rendersCleanlyWithoutDummyData() {
        composeTestRule.setContent { DashboardContent(data = DashboardSummary()) }

        composeTestRule.onNodeWithText("Pengelola Keuangan").assertExists()
        composeTestRule.onNodeWithText("Pengeluaran").assertExists()
        composeTestRule.onNodeWithText("Pemasukan").assertExists()
        composeTestRule.onNodeWithText("Saldo").assertExists()
        composeTestRule.onNodeWithText("Tidak ada catatan").assertExists()
        composeTestRule.onNodeWithText("Belum ada transaksi", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Riwayat").assertExists()
        // Compact search & calendar buttons are restored on the top bar
        composeTestRule.onNodeWithContentDescription("Cari transaksi atau kantong...").assertExists()
        composeTestRule.onNodeWithContentDescription("Ketuk tanggal untuk melihat transaksi harian").assertExists()
    }

    @Test
    fun dashboard_rendersCleanRowsWithoutCategoryOrMethodSublabels() {
        val txs = sampleTransactionsForCurrentMonth()
        composeTestRule.setContent {
            DashboardContent(
                data = DashboardSummary(
                    userName = "Budi",
                    totalBalance = 3_250_000L,
                    recentTransactions = txs
                ),
                allTransactions = txs
            )
        }

        composeTestRule.onNodeWithText("Pengelola Keuangan").assertExists()
        composeTestRule.onNodeWithText("2.008.000").assertExists()
        assertTrue(composeTestRule.onAllNodesWithText("2.000.000").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("-8.000").fetchSemanticsNodes().isNotEmpty())
        composeTestRule.onNodeWithText("Investasi Crypto").assertExists()
        composeTestRule.onNodeWithText("Belanja Kebutuhan").assertExists()
        composeTestRule.onNodeWithText("Kopi & Snack").assertExists()
        // Pocket/OCR sub-labels must not appear on main list rows
        composeTestRule.onNodeWithText("Kebutuhan Pokok").assertDoesNotExist()
        composeTestRule.onNodeWithText("Makan & Minum").assertDoesNotExist()
        composeTestRule.onNodeWithText("Riwayat").assertExists()
        composeTestRule.onNodeWithText("Kantong").assertExists()
        composeTestRule.onNodeWithText("Tambah").assertExists()
        composeTestRule.onNodeWithText("Laporan").assertExists()
        composeTestRule.onNodeWithText("Profil").assertExists()
    }

    @Test
    fun quickMenu_hidesPrivacyToggleAndRoutesToAssetsCalendarAndExcel() {
        val clickedRoutes = mutableListOf<NavKey>()
        val txs = sampleTransactionsForCurrentMonth()
        composeTestRule.setContent {
            DashboardContent(
                data = DashboardSummary(userName = "Budi", totalBalance = 3_250_000L, recentTransactions = txs),
                allTransactions = txs,
                onItemClick = { clickedRoutes.add(it) }
            )
        }

        composeTestRule.onNodeWithContentDescription("Menu Cepat SAKU").performClick()
        // Hide/show balance toggle removed per user spec
        composeTestRule.onNodeWithText("Sembunyikan / Tampilkan Nominal").assertDoesNotExist()

        // Navigate to Aset Saya
        composeTestRule.onNodeWithText("Aset Saya").performClick()
        assertEquals(listOf(Reports(initialTab = 1)), clickedRoutes)

        // Open Rekap Excel modal
        composeTestRule.onNodeWithContentDescription("Menu Cepat SAKU").performClick()
        composeTestRule.onNodeWithText("Rekap Excel").performClick()
        composeTestRule.onNodeWithText("Ekspor Laporan Keuangan").assertExists()
    }

    @Test
    fun topBarSearchAndCalendar_openInlinePanels() {
        val txs = sampleTransactionsForCurrentMonth()
        composeTestRule.setContent {
            DashboardContent(
                data = DashboardSummary(recentTransactions = txs),
                allTransactions = txs
            )
        }

        // Open calendar from top bar
        composeTestRule.onNodeWithContentDescription("Ketuk tanggal untuk melihat transaksi harian").performClick()
        composeTestRule.onNodeWithText("Sen").assertExists()

        // Open search from top bar
        composeTestRule.onNodeWithContentDescription("Cari transaksi atau kantong...").performClick()
        composeTestRule.onNodeWithText("Semua").assertExists()
    }

    @Test
    fun monthYearPickerDialog_opensAndUpdatesSelectedMonth() {
        val txs = sampleTransactionsForCurrentMonth()
        val (year, month) = currentYearMonth()
        val currentShort = SakuDateUtils.monthShortNames(isEn = false)[month - 1]
        val currentFull = SakuDateUtils.monthFullNames(isEn = false)[month - 1]
        val altMonthIdx = if (month == 1) 2 else month - 1
        val altShort = SakuDateUtils.monthShortNames(isEn = false)[altMonthIdx - 1]
        val altFull = SakuDateUtils.monthFullNames(isEn = false)[altMonthIdx - 1]

        composeTestRule.setContent {
            DashboardContent(
                data = DashboardSummary(recentTransactions = txs),
                allTransactions = txs
            )
        }

        // Open picker via the 2026 / Des pill
        composeTestRule.onNodeWithText(currentShort).performClick()
        composeTestRule.onNodeWithText("$currentFull $year").assertExists()
        composeTestRule.onNodeWithText("Batalkan").assertExists()
        composeTestRule.onNodeWithText("Konfirmasi").assertExists()

        // Switch month inside dialog -> title updates live -> confirm applies
        composeTestRule.onNodeWithText(altShort).performClick()
        composeTestRule.onNodeWithText("$altFull $year").assertExists()
        composeTestRule.onNodeWithText("Konfirmasi").performClick()

        composeTestRule.onNodeWithText("Konfirmasi").assertDoesNotExist()
        composeTestRule.onNodeWithText(altShort).assertExists()
    }

    @Test
    fun clickingTransactionRow_opensTransactionDetail() {
        val clickedRoutes = mutableListOf<NavKey>()
        val txs = sampleTransactionsForCurrentMonth()
        composeTestRule.setContent {
            DashboardContent(
                data = DashboardSummary(recentTransactions = txs),
                allTransactions = txs,
                onItemClick = { clickedRoutes.add(it) }
            )
        }

        composeTestRule.onNodeWithText("Belanja Kebutuhan").performClick()
        assertTrue(clickedRoutes.single() is TransactionDetail)
    }

    @Test
    fun dashboard_adaptsOnNarrowViewport() {
        val txs = sampleTransactionsForCurrentMonth()
        composeTestRule.setContent {
            Box(modifier = Modifier.width(320.dp).height(640.dp)) {
                DashboardContent(data = DashboardSummary(recentTransactions = txs), allTransactions = txs)
            }
        }
        composeTestRule.onNodeWithText("Pengelola Keuangan").assertExists()
        composeTestRule.onNodeWithText("Saldo").assertExists()
    }

    @Test
    fun dashboard_adaptsOnExpandedViewport() {
        val txs = sampleTransactionsForCurrentMonth()
        composeTestRule.setContent {
            Box(modifier = Modifier.requiredWidth(960.dp).requiredHeight(720.dp)) {
                DashboardContent(data = DashboardSummary(recentTransactions = txs), allTransactions = txs)
            }
        }
        composeTestRule.onNodeWithText("Pengelola Keuangan").assertExists()
        composeTestRule.onNodeWithText("Sen").assertExists()
        composeTestRule.onNodeWithText("Riwayat").assertExists()
        composeTestRule.onNodeWithText("Profil").assertExists()
    }
}
