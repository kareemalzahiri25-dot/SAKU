package com.saku.app.data

import androidx.compose.ui.graphics.Color
import com.saku.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DefaultDataRepositoryTest {

    @Test
    fun buildAssetsOverview_computesDynamicSharesSummingTo100() {
        val repo = DefaultDataRepository()
        val initial = repo.assetsData.value
        assertEquals(28_500_000L, initial.totalNetWorth)
        assertEquals(35, initial.kasShare)
        assertEquals(30, initial.daruratShare)
        assertEquals(25, initial.investShare)
        assertEquals(10, initial.tunaiShare)
        assertEquals(100, initial.assets.sumOf { it.sharePercent })

        // Adding another 10M to CASH increases net worth and updates shares dynamically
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
        val repo = DefaultDataRepository()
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
        val repo = DefaultDataRepository()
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

        // Delete an existing GENERAL transaction in "Kebutuhan Pokok" ("t6" WiFi & Listrik)
        repo.deleteTransaction("t6")
        val afterDelete = repo.pocketsData.value.pockets
        assertEquals(initialFoodSpent - 150_000L, afterDelete.first { it.name == "Kebutuhan Pokok" }.spent)
        // Must NOT touch Dana Darurat even though both t6 and Dana Darurat have CategoryType.GENERAL
        assertEquals(initialEmergencySpent, afterDelete.first { it.name == "Dana Darurat" }.spent)
    }

    @Test
    fun buildDashboardSummary_exposesAllActivePocketsWithAccurateCompactLimits() {
        val repo = DefaultDataRepository()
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
        val repo = DefaultDataRepository()
        val target = repo.assetsData.value.assets.first { it.assetClass == AssetClass.CASH }
        val initialNetWorth = repo.assetsData.value.totalNetWorth

        repo.updateAsset(
            id = target.id,
            name = "Rekening Tabungan Utama",
            institution = "Bank BCA Prioritas",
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
        val repo = DefaultDataRepository()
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
            assetId = "a1"
        )
        assertEquals(12_900_000L, repo.dashboardData.value.totalBalance)
        assertEquals(28_400_000L, repo.assetsData.value.totalNetWorth)
        assertEquals(9_900_000L, repo.assetsData.value.assets.first { it.id == "a1" }.amount)
        assertEquals(1_600_000L, repo.pocketsData.value.pockets.first { it.name == "Kebutuhan Pokok" }.spent)

        // Adding an investment asset increases Net Worth WITHOUT altering liquid operational Total Balance (Opsi A)
        repo.addAssetWithLiquidity(
            name = "Obligasi Negara",
            institution = "Bibit",
            amount = 5_000_000L,
            assetClass = AssetClass.INVESTMENT,
            yieldText = "+6.5%",
            isLiquid = false
        )
        assertEquals(12_900_000L, repo.dashboardData.value.totalBalance)
        assertEquals(33_400_000L, repo.assetsData.value.totalNetWorth)

        // Income into cash reserve (a4) increases both Total Balance and Net Worth
        repo.recordTransaction(
            title = "Bonus Tunai",
            amount = 500_000L,
            isExpense = false,
            categoryType = CategoryType.INCOME,
            pocketName = "Kas Likuid",
            assetId = "a4"
        )
        assertEquals(13_400_000L, repo.dashboardData.value.totalBalance)
        assertEquals(33_900_000L, repo.assetsData.value.totalNetWorth)
        assertEquals(3_500_000L, repo.assetsData.value.assets.first { it.id == "a4" }.amount)
    }

    @Test
    fun updateTransaction_and_renamePocket_keepAllViewsConsistent() {
        val repo = DefaultDataRepository()
        val initialKebutuhan = repo.pocketsData.value.pockets.first { it.name == "Kebutuhan Pokok" }
        val initialTransport = repo.pocketsData.value.pockets.first { it.name == "Transportasi" }
        val initialBalance = repo.dashboardData.value.totalBalance

        // Edit t6 (WiFi & Listrik: -150k in Kebutuhan Pokok, asset a1) -> move to Transportasi with 250k on a4
        repo.updateTransaction(
            id = "t6",
            title = "Langganan Tol Bulanan",
            amount = 250_000L,
            isExpense = true,
            categoryType = CategoryType.TRANSPORT,
            pocketName = "Transportasi",
            dateText = "22 Nov 2026, 11:20",
            notes = "Diperbarui",
            assetId = "a4"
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
        val updatedTx = repo.allTransactions.value.first { it.id == "t6" }
        assertEquals("Mobilitas & BBM", updatedTx.pocketName)
        assertEquals(false, repo.pocketsData.value.pockets.first { it.id == initialTransport.id }.alertEnabled)
    }

    @Test
    fun balanceSourceSelection_updatesDashboardTotalAndPreservesNetWorth() {
        val repo = DefaultDataRepository()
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
