package com.saku.app.data

import androidx.compose.ui.graphics.Color
import com.saku.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultDataRepositoryTest {

    private fun createPopulatedRepository(): DefaultDataRepository {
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
            name = "Dana Darurat Likuid",
            institution = "Reksadana Pasar Uang",
            amount = 8_500_000L,
            assetClass = AssetClass.EMERGENCY,
            yieldText = "Bunga ~5%",
            isLiquid = true,
            includeInBalance = false
        )
        repo.addAssetWithOptions(
            name = "Portofolio Investasi",
            institution = "Saham & Emas",
            amount = 7_000_000L,
            assetClass = AssetClass.INVESTMENT,
            yieldText = "+11.2%",
            isLiquid = false,
            includeInBalance = false
        )
        repo.addAssetWithOptions(
            name = "Simpanan Kas Cadangan",
            institution = "Dompet Tunai",
            amount = 3_000_000L,
            assetClass = AssetClass.CASH_RESERVE,
            yieldText = "Tunai Aman",
            isLiquid = true,
            includeInBalance = true
        )
        repo.addPocket(
            name = "Kebutuhan Pokok",
            category = PocketCategory.POKOK,
            limit = 2_000_000L,
            categoryType = CategoryType.FOOD
        )
        repo.addPocket(
            name = "Transportasi",
            category = PocketCategory.POKOK,
            limit = 800_000L,
            categoryType = CategoryType.TRANSPORT
        )
        repo.addPocket(
            name = "Dana Darurat",
            category = PocketCategory.DARURAT,
            limit = 1_000_000L,
            categoryType = CategoryType.GENERAL
        )
        return repo
    }

    @Test
    fun freshRepository_startsCompletelyEmpty() {
        val repo = DefaultDataRepository()
        assertEquals("", repo.dashboardData.value.userName)
        assertEquals(0L, repo.dashboardData.value.totalBalance)
        assertEquals(0L, repo.dashboardData.value.totalIncome)
        assertEquals(0L, repo.dashboardData.value.totalExpense)
        assertEquals(0, repo.dashboardData.value.includedAssetCount)
        assertEquals(0, repo.dashboardData.value.totalAssetCount)
        assertTrue(repo.dashboardData.value.pockets.isEmpty())
        assertTrue(repo.dashboardData.value.recentTransactions.isEmpty())
        assertTrue(repo.pocketsData.value.pockets.isEmpty())
        assertTrue(repo.assetsData.value.assets.isEmpty())
        assertTrue(repo.allTransactions.value.isEmpty())
        assertEquals(0L, repo.pocketsData.value.totalBudget)
        assertEquals(0L, repo.assetsData.value.totalNetWorth)
    }

    @Test
    fun buildAssetsOverview_computesDynamicSharesSummingTo100() {
        val repo = createPopulatedRepository()
        val initial = repo.assetsData.value
        assertEquals(28_500_000L, initial.totalNetWorth)
        assertEquals(35, initial.kasShare)
        assertEquals(30, initial.daruratShare)
        assertEquals(25, initial.investShare)
        assertEquals(10, initial.tunaiShare)
        assertEquals(100, initial.assets.sumOf { it.sharePercent })

        // Adding another 11.5M to CASH increases net worth and updates shares dynamically
        repo.addAsset(
            name = "Mandiri Payroll",
            institution = "Bank Mandiri",
            amount = 11_500_000L,
            assetClass = AssetClass.CASH,
            yieldText = "0% (Kas)"
        )

        val updated = repo.assetsData.value
        assertEquals(40_000_000L, updated.totalNetWorth)
        assertEquals(
            100,
            updated.kasShare + updated.daruratShare + updated.investShare + updated.tunaiShare
        )
        assertEquals(54, updated.kasShare) // (10M + 11.5M) / 40M = 53.75% -> 54%
        assertEquals(100, updated.assets.sumOf { it.sharePercent })
    }

    @Test
    fun addUpdateAndDeletePocket_updatesOverviewAndPreservesCustomIcon() {
        val repo = createPopulatedRepository()
        val initialBudget = repo.pocketsData.value.totalBudget

        repo.addPocket(
            name = "Langganan Digital",
            category = PocketCategory.KEINGINAN,
            limit = 500_000L,
            accentColor = Color(0xFF7C3AED),
            bgColor = Color(0xFFF5F3FF),
            iconRes = R.drawable.ic_saku_cat_bills
        )

        val added = repo.pocketsData.value.pockets.find { it.name == "Langganan Digital" }
        assertNotNull(added)
        assertEquals(R.drawable.ic_saku_cat_bills, added!!.iconRes)
        assertEquals(500_000L, added.remaining)
        assertEquals("Aman (0%)", added.statusText)
        assertEquals(initialBudget + 500_000L, repo.pocketsData.value.totalBudget)

        repo.updatePocket(
            id = added.id,
            name = "Streaming & Cloud",
            category = PocketCategory.TABUNGAN,
            limit = 750_000L
        )

        val edited = repo.pocketsData.value.pockets.find { it.id == added.id }
        assertNotNull(edited)
        assertEquals("Streaming & Cloud", edited!!.name)
        assertEquals(PocketCategory.TABUNGAN, edited.category)
        assertEquals(750_000L, edited.limit)
        assertEquals(initialBudget + 750_000L, repo.pocketsData.value.totalBudget)

        repo.deletePocket(added.id)
        assertNull(repo.pocketsData.value.pockets.find { it.id == added.id })
        assertEquals(initialBudget, repo.pocketsData.value.totalBudget)
    }

    @Test
    fun addAndDeleteTransaction_onlyAdjustsTargetPocketByNameFirst() {
        val repo = createPopulatedRepository()
        repo.addTransaction(
            title = "Tagihan Internet",
            amount = 150_000L,
            isExpense = true,
            categoryType = CategoryType.GENERAL,
            pocketName = "Kebutuhan Pokok"
        )
        val generalTxId = repo.allTransactions.value.first { it.title == "Tagihan Internet" }.id
        val initialFoodSpent = repo.pocketsData.value.pockets.first { it.name == "Kebutuhan Pokok" }.spent
        val initialTransportSpent = repo.pocketsData.value.pockets.first { it.name == "Transportasi" }.spent
        val initialEmergencySpent = repo.pocketsData.value.pockets.first { it.name == "Dana Darurat" }.spent

        // Simulate OCR scan (categoryType = FOOD) assigned specifically to "Transportasi"
        repo.addTransaction(
            title = "Tol & Parkir",
            amount = 100_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            pocketName = "Transportasi"
        )

        val afterAdd = repo.pocketsData.value.pockets
        assertEquals(initialFoodSpent, afterAdd.first { it.name == "Kebutuhan Pokok" }.spent)
        assertEquals(initialTransportSpent + 100_000L, afterAdd.first { it.name == "Transportasi" }.spent)

        // Delete GENERAL transaction in "Kebutuhan Pokok"
        repo.deleteTransaction(generalTxId)
        val afterDelete = repo.pocketsData.value.pockets
        assertEquals(initialFoodSpent - 150_000L, afterDelete.first { it.name == "Kebutuhan Pokok" }.spent)
        // Must NOT touch Dana Darurat even though both transactions have CategoryType.GENERAL
        assertEquals(initialEmergencySpent, afterDelete.first { it.name == "Dana Darurat" }.spent)
    }

    @Test
    fun buildDashboardSummary_exposesAllActivePocketsWithAccurateCompactLimits() {
        val repo = createPopulatedRepository()
        val initialDashboard = repo.dashboardData.value
        assertEquals(repo.pocketsData.value.pockets.size, initialDashboard.pockets.size)

        repo.addPocket(
            name = "Liburan Akhir Tahun",
            category = PocketCategory.KEINGINAN,
            limit = 1_500_000L
        )

        val updatedDashboard = repo.dashboardData.value
        assertEquals(repo.pocketsData.value.pockets.size, updatedDashboard.pockets.size)
        val added = updatedDashboard.pockets.find { it.name == "Liburan Akhir Tahun" }
        assertNotNull(added)
        assertEquals("Rp 0 / 1,5 Jt", added!!.spentText)
    }

    @Test
    fun updateAndDeleteAsset_recomputesNetWorthAndShares() {
        val repo = createPopulatedRepository()
        val target = repo.assetsData.value.assets.first { it.assetClass == AssetClass.CASH }
        val initialNetWorth = repo.assetsData.value.totalNetWorth

        repo.updateAsset(
            id = target.id,
            name = "Rekening Tabungan Utama",
            institution = "Bank Prioritas",
            amount = target.amount + 5_000_000L,
            assetClass = AssetClass.CASH,
            yieldText = "Kas Likuid"
        )

        val updated = repo.assetsData.value
        assertEquals(initialNetWorth + 5_000_000L, updated.totalNetWorth)
        assertEquals("Rekening Tabungan Utama", updated.assets.first { it.id == target.id }.name)
        assertEquals(100, updated.assets.sumOf { it.sharePercent })

        repo.deleteAsset(target.id)
        val afterDelete = repo.assetsData.value
        assertNull(afterDelete.assets.find { it.id == target.id })
        assertEquals(initialNetWorth - target.amount, afterDelete.totalNetWorth)
        assertEquals(100, afterDelete.assets.sumOf { it.sharePercent })
    }

    @Test
    fun liquidCashBalance_syncsWithExpenseIncomeAndAssetChanges() {
        val repo = createPopulatedRepository()
        val cashAssetId = repo.assetsData.value.assets.first { it.name == "Rekening Bank Utama" }.id
        val reserveAssetId = repo.assetsData.value.assets.first { it.name == "Simpanan Kas Cadangan" }.id

        // Liquid operational cash = Rekening Bank Utama (10M) + Simpanan Kas Cadangan (3M) = 13M
        assertEquals(13_000_000L, repo.dashboardData.value.totalBalance)
        assertEquals(28_500_000L, repo.assetsData.value.totalNetWorth)

        // Expense reduces linked cash asset, liquid balance, net worth, and target pocket
        repo.recordTransaction(
            title = "Kopi & Snack",
            amount = 100_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            pocketName = "Kebutuhan Pokok",
            assetId = cashAssetId
        )
        assertEquals(12_900_000L, repo.dashboardData.value.totalBalance)
        assertEquals(28_400_000L, repo.assetsData.value.totalNetWorth)
        assertEquals(9_900_000L, repo.assetsData.value.assets.first { it.id == cashAssetId }.amount)
        assertEquals(100_000L, repo.pocketsData.value.pockets.first { it.name == "Kebutuhan Pokok" }.spent)

        // Adding an investment asset increases Net Worth WITHOUT altering liquid operational Total Balance
        repo.addAssetWithLiquidity(
            name = "Obligasi Negara",
            institution = "Instrumen Obligasi",
            amount = 5_000_000L,
            assetClass = AssetClass.INVESTMENT,
            yieldText = "+6.5%",
            isLiquid = false
        )
        assertEquals(12_900_000L, repo.dashboardData.value.totalBalance)
        assertEquals(33_400_000L, repo.assetsData.value.totalNetWorth)

        // Income into cash reserve increases both Total Balance and Net Worth
        repo.recordTransaction(
            title = "Bonus Tunai",
            amount = 500_000L,
            isExpense = false,
            categoryType = CategoryType.INCOME,
            pocketName = "Kas Likuid",
            assetId = reserveAssetId
        )
        assertEquals(13_400_000L, repo.dashboardData.value.totalBalance)
        assertEquals(33_900_000L, repo.assetsData.value.totalNetWorth)
        assertEquals(3_500_000L, repo.assetsData.value.assets.first { it.id == reserveAssetId }.amount)
    }

    @Test
    fun updateTransaction_and_renamePocket_keepAllViewsConsistent() {
        val repo = createPopulatedRepository()
        val cashAssetId = repo.assetsData.value.assets.first { it.name == "Rekening Bank Utama" }.id
        val reserveAssetId = repo.assetsData.value.assets.first { it.name == "Simpanan Kas Cadangan" }.id

        repo.recordTransaction(
            title = "Langganan WiFi & Listrik",
            amount = 150_000L,
            isExpense = true,
            categoryType = CategoryType.GENERAL,
            pocketName = "Kebutuhan Pokok",
            dateText = "22 Nov 2026, 11:20",
            assetId = cashAssetId
        )
        val txId = repo.allTransactions.value.first { it.title == "Langganan WiFi & Listrik" }.id
        val initialKebutuhan = repo.pocketsData.value.pockets.first { it.name == "Kebutuhan Pokok" }
        val initialTransport = repo.pocketsData.value.pockets.first { it.name == "Transportasi" }
        val initialBalance = repo.dashboardData.value.totalBalance

        // Edit transaction (-150k in Kebutuhan Pokok, cashAsset) -> move to Transportasi with 250k on reserveAsset
        repo.updateTransaction(
            id = txId,
            title = "Langganan Tol Bulanan",
            amount = 250_000L,
            isExpense = true,
            categoryType = CategoryType.TRANSPORT,
            pocketName = "Transportasi",
            dateText = "22 Nov 2026, 11:20",
            notes = "Diperbarui",
            assetId = reserveAssetId
        )

        assertEquals(initialKebutuhan.spent - 150_000L, repo.pocketsData.value.pockets.first { it.name == "Kebutuhan Pokok" }.spent)
        assertEquals(initialTransport.spent + 250_000L, repo.pocketsData.value.pockets.first { it.name == "Transportasi" }.spent)
        assertEquals(initialBalance - 100_000L, repo.dashboardData.value.totalBalance)

        // Rename pocket and verify transactions follow
        repo.updatePocketWithOptions(
            id = initialTransport.id,
            name = "Mobilitas & BBM",
            category = PocketCategory.POKOK,
            limit = 1_000_000L,
            alertEnabled = false
        )
        val updatedTx = repo.allTransactions.value.first { it.id == txId }
        assertEquals("Mobilitas & BBM", updatedTx.pocketName)
        assertEquals(false, repo.pocketsData.value.pockets.first { it.id == initialTransport.id }.alertEnabled)
    }

    @Test
    fun balanceSourceSelection_updatesDashboardTotalAndPreservesNetWorth() {
        val repo = createPopulatedRepository()
        val initialDashboard = repo.dashboardData.value
        assertEquals(2, initialDashboard.includedAssetCount)
        assertEquals(4, initialDashboard.totalAssetCount)
        assertEquals(28_500_000L, initialDashboard.totalAllAssets)
        assertEquals(13_000_000L, initialDashboard.totalBalance)

        // Include all existing assets in Home Total Balance
        val allIds = repo.assetsData.value.assets.map { it.id }.toSet()
        repo.setAssetsIncludedInBalance(allIds)

        val allIncludedDashboard = repo.dashboardData.value
        assertEquals(4, allIncludedDashboard.includedAssetCount)
        assertEquals(4, allIncludedDashboard.totalAssetCount)
        assertEquals(28_500_000L, allIncludedDashboard.totalAllAssets)
        assertEquals(28_500_000L, allIncludedDashboard.totalBalance)
        assertEquals(28_500_000L, repo.assetsData.value.totalNetWorth)

        // Add a separate asset excluded from Home Total Balance
        repo.addAssetWithOptions(
            name = "Rekening Mandiri",
            institution = "Mandiri",
            amount = 2_000_000L,
            assetClass = AssetClass.CASH,
            yieldText = "+1.0%",
            isLiquid = true,
            includeInBalance = false
        )
        val afterAdd = repo.dashboardData.value
        assertEquals(4, afterAdd.includedAssetCount)
        assertEquals(5, afterAdd.totalAssetCount)
        assertEquals(30_500_000L, afterAdd.totalAllAssets)
        assertEquals(28_500_000L, afterAdd.totalBalance)

        // Toggle that new asset on via updateAssetWithOptions
        val newAsset = repo.assetsData.value.assets.first { it.name == "Rekening Mandiri" }
        repo.updateAssetWithOptions(
            id = newAsset.id,
            name = newAsset.name,
            institution = newAsset.institution,
            amount = newAsset.amount,
            assetClass = newAsset.assetClass,
            yieldText = newAsset.badgeText,
            isLiquid = newAsset.isLiquid,
            includeInBalance = true
        )
        val afterToggle = repo.dashboardData.value
        assertEquals(5, afterToggle.includedAssetCount)
        assertEquals(30_500_000L, afterToggle.totalBalance)
    }
}
