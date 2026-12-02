package com.saku.app.data.seed

import com.saku.app.data.AssetClass
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.ui.reports.buildMonthlyChartBars
import com.saku.app.ui.reports.buildWeeklyChartBars
import com.saku.app.ui.reports.buildYearlyChartBars
import com.saku.app.util.SakuDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import kotlin.math.abs

class SakuDummyDataFactoryTest {

    private fun millisAt(year: Int, month1To12: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month1To12 - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun create_onFirstDayOfDecember_producesConsistentMetricsAndNoFutureTimestamps() {
        val nowMillis = millisAt(2026, 12, 1, 0, 40)
        val dataset = SakuDummyDataFactory.create(
            nowMillis = nowMillis,
            supermarketReceiptPath = "/tmp/receipt_supermarket.jpg",
            cafeReceiptPath = "/tmp/receipt_cafe.jpg"
        )

        // Tidak boleh ada transaksi di masa depan
        assertTrue(dataset.transactions.all { it.timestampMillis <= nowMillis })

        // Cek seluruh kelas aset & persentase = 100%
        assertEquals(5, dataset.assets.size)
        assertEquals(54_000_000L, dataset.assets.sumOf { it.amount })
        assertEquals(20_500_000L, dataset.assets.filter { it.includeInBalance }.sumOf { it.amount })
        assertEquals(100, dataset.assets.sumOf { it.sharePercent })
        assertEquals(AssetClass.entries.toSet(), dataset.assets.map { it.assetClass }.toSet())
        assertEquals(
            mapOf(
                SakuDummyDataFactory.ASSET_BCA_ID to "bank",
                SakuDummyDataFactory.ASSET_EWALLET_ID to "gopay",
                SakuDummyDataFactory.ASSET_RDPU_ID to "invest",
                SakuDummyDataFactory.ASSET_INVEST_ID to "invest",
                SakuDummyDataFactory.ASSET_GOLD_ID to "gold"
            ),
            dataset.assets.associate { it.id to it.iconKey }
        )

        // Cek seluruh kategori kantong & ketiga status kesehatan anggaran
        assertEquals(6, dataset.pockets.size)
        val nonAllCategories = setOf(
            PocketCategory.POKOK,
            PocketCategory.DARURAT,
            PocketCategory.TABUNGAN,
            PocketCategory.KEINGINAN
        )
        assertEquals(nonAllCategories, dataset.pockets.map { it.category }.toSet())
        assertTrue(dataset.pockets.any { it.statusText.startsWith("Aman") })
        assertTrue(dataset.pockets.any { it.statusText.startsWith("Waspada") })
        assertTrue(dataset.pockets.any { it.statusText == "Overbudget" })

        // Cek konsistensi pengeluaran bulan berjalan per kantong
        val currentMonthTxs = dataset.transactions.filter {
            SakuDateUtils.isInYearMonth(it.timestampMillis, 2026, 12)
        }
        assertEquals(15, currentMonthTxs.size)
        assertEquals(9_750_000L, currentMonthTxs.filter { !it.isExpense }.sumOf { it.amount })
        assertEquals(4_190_000L, currentMonthTxs.filter { it.isExpense }.sumOf { abs(it.amount) })

        dataset.pockets.forEach { pocket ->
            val sumForPocket = currentMonthTxs
                .filter { it.isExpense && it.pocketName == pocket.name }
                .sumOf { abs(it.amount) }
            assertEquals("Spent mismatch on ${pocket.name}", sumForPocket, pocket.spent)
            assertEquals((pocket.limit - sumForPocket).coerceAtLeast(0L), pocket.remaining)
        }

        // Cek lampiran struk terpasang pada 2 transaksi demo OCR
        val supermarketTx = dataset.transactions.first { it.id == SakuDummyDataFactory.TX_SUPERMARKET_ID }
        val cafeTx = dataset.transactions.first { it.id == SakuDummyDataFactory.TX_CAFE_ID }
        assertEquals("/tmp/receipt_supermarket.jpg", supermarketTx.receiptImagePath)
        assertEquals("/tmp/receipt_cafe.jpg", cafeTx.receiptImagePath)

        // Cek grafik Laporan: 6 bulan terakhir, Q1-Q4 2026, dan minggu aktif Dec 2026 semuanya terisi
        val monthlyBars = buildMonthlyChartBars(dataset.transactions, 2026, 12, isEn = false)
        assertEquals(6, monthlyBars.size)
        assertTrue(monthlyBars.all { it.third > 0L })

        val yearlyBars = buildYearlyChartBars(dataset.transactions, 2026, isEn = false)
        assertEquals(4, yearlyBars.size)
        assertTrue(yearlyBars.all { it.third > 0L })

        val weeksDec = SakuDateUtils.weeksInMonth(2026, 12, isEn = false)
        val activeWeekIdx = SakuDateUtils.defaultWeekIndexForMonth(weeksDec, nowMillis)
        val weeklyBars = buildWeeklyChartBars(dataset.transactions, weeksDec[activeWeekIdx], isEn = false)
        assertTrue(weeklyBars.sumOf { it.third } > 0L)
    }

    @Test
    fun create_acrossMidMonthAndJanuaryYearBoundary_remainsValid() {
        val midNov = millisAt(2026, 11, 18, 14, 30)
        val novDataset = SakuDummyDataFactory.create(nowMillis = midNov)
        assertTrue(novDataset.transactions.all { it.timestampMillis <= midNov })
        val novCurrentTxs = novDataset.transactions.filter {
            SakuDateUtils.isInYearMonth(it.timestampMillis, 2026, 11)
        }
        assertEquals(4_190_000L, novCurrentTxs.filter { it.isExpense }.sumOf { abs(it.amount) })

        val janMillis = millisAt(2026, 1, 15, 10, 0)
        val janDataset = SakuDummyDataFactory.create(nowMillis = janMillis)
        assertTrue(janDataset.transactions.all { it.timestampMillis <= janMillis })
        val janMonthlyBars = buildMonthlyChartBars(janDataset.transactions, 2026, 1, isEn = false)
        assertEquals(6, janMonthlyBars.size)
        assertTrue(janMonthlyBars.all { it.third > 0L })
    }

    @Test
    fun repository_seedAndClearAllData_syncsDashboardPocketsAndAssets() {
        val nowMillis = millisAt(2026, 12, 1, 10, 0)
        val repo = DefaultDataRepository(clockMillis = { nowMillis })

        // Konstruktor in-memory harus tetap kosong sampai di-seed
        assertTrue(repo.allTransactions.value.isEmpty())
        assertEquals(0L, repo.dashboardData.value.totalBalance)

        repo.seedDummyData()
        assertEquals(20_500_000L, repo.dashboardData.value.totalBalance)
        assertEquals(9_750_000L, repo.dashboardData.value.totalIncome)
        assertEquals(4_190_000L, repo.dashboardData.value.totalExpense)
        assertEquals(54_000_000L, repo.assetsData.value.totalNetWorth)
        assertEquals(8_400_000L, repo.pocketsData.value.totalBudget)
        assertEquals(4_190_000L, repo.pocketsData.value.usedAmount)
        val totalPocketRemaining = repo.pocketsData.value.pockets.sumOf { it.remaining }
        val totalAllocatedInAssets = repo.assetsData.value.assets.sumOf { it.allocatedToPockets }
        assertEquals(totalPocketRemaining, totalAllocatedInAssets)
        assertTrue(repo.pocketsData.value.pockets.all { it.fundingSources.isNotEmpty() })

        // Tidak menimpa jika replaceExisting = false dan data sudah ada
        repo.addPocket(
            name = "Kantong Tambahan",
            category = PocketCategory.KEINGINAN,
            limit = 300_000L
        )
        repo.seedDummyData(replaceExisting = false)
        assertEquals(7, repo.pocketsData.value.pockets.size)

        // Mengganti ulang bila replaceExisting = true
        repo.seedDummyData(replaceExisting = true)
        assertEquals(6, repo.pocketsData.value.pockets.size)

        // Clear all data mengembalikan state kosong sempurna
        repo.clearAllData()
        assertTrue(repo.pocketsData.value.pockets.isEmpty())
        assertTrue(repo.assetsData.value.assets.isEmpty())
        assertTrue(repo.allTransactions.value.isEmpty())
        assertEquals(0L, repo.dashboardData.value.totalBalance)
        assertEquals(0L, repo.assetsData.value.totalNetWorth)
    }
}
