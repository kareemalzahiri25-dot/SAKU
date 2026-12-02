package com.saku.app.ui.reports

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.saku.app.data.AssetClass
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketFundingSource
import com.saku.app.data.localization.IndonesianStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.transaction.TransactionHistoryScreen
import com.saku.app.util.SakuDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

/** UI tests for [ReportsScreen] (Statistics & My Assets tabs) and [TransactionHistoryScreen]. */
class ReportsScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun createTestRepository(): DefaultDataRepository {
        val repo = DefaultDataRepository()
        repo.addAssetWithOptions(
            name = "Rekening Bank Utama",
            institution = "Bank Utama",
            amount = 10_000_000L,
            assetClass = AssetClass.CASH,
            yieldText = "Kas Likuid",
            isLiquid = true,
            includeInBalance = true
        )
        repo.addAssetWithOptions(
            name = "Investasi Emas & Saham",
            institution = "Portofolio Investasi",
            amount = 7_000_000L,
            assetClass = AssetClass.INVESTMENT,
            yieldText = "+11.2%",
            isLiquid = false,
            includeInBalance = false
        )
        return repo
    }

    @Test
    fun statisticsTab_showsCompactMonthlySummaryWithoutRemovedSections() {
        val repo = DefaultDataRepository()
        val nowCal = Calendar.getInstance()
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH) + 1
        val currentDateText = SakuDateUtils.formatTimestamp(nowCal.timeInMillis, isEn = false)

        repo.addAssetWithOptions(
            name = "BCA",
            institution = "BCA",
            amount = 10_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        val bcaId = repo.assetsData.value.assets.first().id
        repo.recordTransaction(
            title = "Gaji Bulanan",
            amount = 5_000_000L,
            isExpense = false,
            categoryType = CategoryType.INCOME,
            pocketName = "",
            dateText = currentDateText,
            assetId = bcaId
        )
        repo.recordTransaction(
            title = "Belanja Dapur",
            amount = 1_200_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            pocketName = "",
            dateText = currentDateText,
            assetId = bcaId,
            isDirectAssetExpense = true
        )

        val currentMonthShort = SakuDateUtils.monthShortNames(isEn = false)[currentMonth - 1]

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ReportsScreen(initialTab = 0, dataRepository = repo)
                }
            }
        }

        // Segmented tabs exist and "+ Tambah Aset" is hidden on Analysis tab
        composeTestRule.onNodeWithText("Analisis").assertExists()
        composeTestRule.onNodeWithText("Rekening").assertExists()
        composeTestRule.onNodeWithText("+ Tambah Aset").assertDoesNotExist()

        // Monthly summary card and budget card appear cleanly
        composeTestRule.onNodeWithText("Statistik Bulanan - $currentMonthShort").assertExists()
        composeTestRule.onNodeWithText("Pengeluaran").assertExists()
        composeTestRule.onNodeWithText("1.200.000").assertExists()
        composeTestRule.onNodeWithText("Pemasukan").assertExists()
        composeTestRule.onNodeWithText("5.000.000").assertExists()
        composeTestRule.onNodeWithText("Saldo").assertExists()
        composeTestRule.onNodeWithText("3.800.000").assertExists()

        composeTestRule.onNodeWithText("Anggaran Bulanan").assertExists()
        composeTestRule.onNodeWithText("Anggaran :").assertExists()
        composeTestRule.onNodeWithText("Pengeluaran :").assertExists()
        composeTestRule.onNodeWithText("Tersisa :").assertExists()
        composeTestRule.onNodeWithText("--").assertExists()
        composeTestRule.onNodeWithText("Pengaturan").assertExists()

        // Removed period filters, charts, Excel export, and transaction list must not exist
        composeTestRule.onNodeWithText("Ekspor Excel").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mingguan").assertDoesNotExist()
        composeTestRule.onNodeWithText("Tahunan").assertDoesNotExist()
        composeTestRule.onNodeWithText("Kustom").assertDoesNotExist()
        composeTestRule.onNodeWithText("Total Pengeluaran Bulanan").assertDoesNotExist()
        composeTestRule.onNodeWithText("Rata-rata Harian").assertDoesNotExist()
        composeTestRule.onNodeWithText("Pengeluaran per Kategori").assertDoesNotExist()
        composeTestRule.onNodeWithText("Rincian Transaksi").assertDoesNotExist()

        // Tapping monthly stats card opens month picker and switches to previous month
        composeTestRule.onNodeWithText("Statistik Bulanan - $currentMonthShort").performClick()
        composeTestRule.onNodeWithText("Bulan Lalu").performClick()
        composeTestRule.onNodeWithText("Terapkan").performClick()
        val (_, prevM) = SakuDateUtils.shiftMonth(currentYear, currentMonth, -1)
        val prevShort = SakuDateUtils.monthShortNames(isEn = false)[prevM - 1]
        composeTestRule.onNodeWithText("Statistik Bulanan - $prevShort").assertExists()
    }

    @Test
    fun assetsTab_inReportsShowsNetWorthAssetListAndAddButton() {
        val repo = createTestRepository()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ReportsScreen(initialTab = 1, dataRepository = repo)
                }
            }
        }

        composeTestRule.onNodeWithText("+ Tambah Aset").assertExists()
        composeTestRule.onNodeWithText("TOTAL NILAI BERSIH").assertExists()
        composeTestRule.onNodeWithText("Di Kantong").assertExists()
        composeTestRule.onNodeWithText("Dana Bebas").assertExists()
        composeTestRule.onNodeWithText("Di Kantong 0%").assertExists()
        composeTestRule.onNodeWithText("Daftar Aset").assertExists()
        composeTestRule.onNodeWithText("Rekening Bank Utama").assertExists()
        composeTestRule.onNodeWithText("Investasi Emas & Saham").assertExists()
        assertTrue(composeTestRule.onAllNodesWithText("100% Dana Bebas").fetchSemanticsNodes().size == 3)

        // Tapping an asset opens Manage Asset sheet and saves icon change
        composeTestRule.onNodeWithText("Rekening Bank Utama").performClick()
        composeTestRule.onNodeWithText("Kelola Aset").assertExists()
        composeTestRule.onNodeWithText("Simpan Perubahan").assertDoesNotExist()
        composeTestRule.onNodeWithText("E-Wallet").performClick()
        composeTestRule.onNodeWithText("Simpan Perubahan").assertExists().performClick()
        assertEquals(
            "wallet",
            repo.assetsData.value.assets.first { it.name == "Rekening Bank Utama" }.iconKey
        )
    }

    @Test
    fun reports_switchingBetweenTabsDisplaysAllocatedFreeSummary() {
        val repo = DefaultDataRepository()
        repo.addAssetWithOptions(
            name = "BCA Utama",
            institution = "BCA",
            amount = 5_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        val bcaId = repo.assetsData.value.assets.first().id
        repo.addPocketWithOptions(
            name = "Makan Harian",
            category = PocketCategory.POKOK,
            limit = 0L,
            categoryType = CategoryType.FOOD,
            fundingSources = listOf(PocketFundingSource(bcaId, 2_000_000L))
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme { ReportsScreen(initialTab = 0, dataRepository = repo) }
            }
        }

        composeTestRule.onNodeWithText("+ Tambah Aset").assertDoesNotExist()
        composeTestRule.onNodeWithText("Rekening").performClick()
        composeTestRule.onNodeWithText("+ Tambah Aset").assertExists()
        composeTestRule.onNodeWithText("60% Dana Bebas").assertExists()
        composeTestRule.onNodeWithText("Di Kantong 40%").assertExists()
        composeTestRule.onNodeWithText("Kantong: Rp 2 Jt").assertExists()
        composeTestRule.onNodeWithText("Bebas: Rp 3 Jt").assertExists()
    }

    @Test
    fun transactionHistoryScreen_filtersByAllExpenseAndIncome() {
        val repo = DefaultDataRepository()
        repo.recordTransaction(
            title = "Gaji",
            amount = 5_000_000L,
            isExpense = false,
            categoryType = CategoryType.INCOME,
            dateText = "01 Des 2026, 09:00"
        )
        repo.recordTransaction(
            title = "Kopi Pagi",
            amount = 35_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            dateText = "02 Des 2026, 08:15"
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme { TransactionHistoryScreen(dataRepository = repo) }
            }
        }

        composeTestRule.onNodeWithText("Riwayat Transaksi").assertExists()
        composeTestRule.onNodeWithText("2 Transaksi").assertExists()
        composeTestRule.onNodeWithText("Gaji").assertExists()
        composeTestRule.onNodeWithText("Kopi Pagi").assertExists()

        composeTestRule.onNodeWithText("Pengeluaran").performClick()
        composeTestRule.onNodeWithText("1 Transaksi").assertExists()
        composeTestRule.onNodeWithText("Kopi Pagi").assertExists()
        composeTestRule.onNodeWithText("Gaji").assertDoesNotExist()

        composeTestRule.onNodeWithText("Pemasukan").performClick()
        composeTestRule.onNodeWithText("Gaji").assertExists()
        composeTestRule.onNodeWithText("Kopi Pagi").assertDoesNotExist()
    }
}
