package com.saku.app.data

import androidx.compose.ui.graphics.Color
import com.saku.app.R
import com.saku.app.data.local.toEntity
import com.saku.app.data.local.toModel
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.pockets.computeMaxAllocatableByAsset
import com.saku.app.ui.pockets.validatePocketFundingDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun pocketFundedBySingleAndMultipleAssets_capsAtAvailableBalanceAndTracksFreeFunds() {
        val repo = DefaultDataRepository()
        repo.addAssetWithOptions(
            name = "BCA Utama",
            institution = "BCA",
            amount = 2_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        repo.addAssetWithOptions(
            name = "GoPay",
            institution = "GoPay",
            amount = 1_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        val bcaId = repo.assetsData.value.assets[0].id
        val gopayId = repo.assetsData.value.assets[1].id

        // Try allocating 2.5M from BCA (max 2M) + 500k from GoPay -> capped to 2M + 500k = 2.5M total
        repo.addPocketWithOptions(
            name = "Belanja Bulanan",
            category = PocketCategory.POKOK,
            limit = 0L,
            categoryType = CategoryType.FOOD,
            fundingSources = listOf(
                PocketFundingSource(bcaId, 2_500_000L),
                PocketFundingSource(gopayId, 500_000L)
            )
        )

        val pocket = repo.pocketsData.value.pockets.first { it.name == "Belanja Bulanan" }
        assertEquals(2_500_000L, pocket.limit)
        assertEquals(2_000_000L, pocket.fundingSources.first { it.assetId == bcaId }.allocatedAmount)
        assertEquals(500_000L, pocket.fundingSources.first { it.assetId == gopayId }.allocatedAmount)

        // Asset real balances stay intact when pocket is created (bridge model), while free funds drop
        assertEquals(2_000_000L, repo.assetsData.value.assets.first { it.id == bcaId }.amount)
        assertEquals(0L, repo.availableBalanceForAsset(bcaId))
        assertEquals(500_000L, repo.availableBalanceForAsset(gopayId))

        // Second pocket cannot allocate from BCA (0 free) and GoPay max is 500k
        repo.addPocketWithOptions(
            name = "Transportasi",
            category = PocketCategory.POKOK,
            limit = 0L,
            categoryType = CategoryType.TRANSPORT,
            fundingSources = listOf(
                PocketFundingSource(bcaId, 500_000L),
                PocketFundingSource(gopayId, 800_000L)
            )
        )
        val transport = repo.pocketsData.value.pockets.first { it.name == "Transportasi" }
        assertEquals(500_000L, transport.limit)
        assertEquals(1, transport.fundingSources.size)
        assertEquals(gopayId, transport.fundingSources.first().assetId)
        assertEquals(0L, repo.availableBalanceForAsset(gopayId))
    }

    @Test
    fun pocketExpense_deductsPocketAndLinkedAssetsSequentially_andReversesCleanlyOnDelete() {
        val repo = DefaultDataRepository()
        repo.addAssetWithOptions(
            name = "BCA Utama",
            institution = "BCA",
            amount = 5_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        repo.addAssetWithOptions(
            name = "GoPay",
            institution = "GoPay",
            amount = 1_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        val bcaId = repo.assetsData.value.assets[0].id
        val gopayId = repo.assetsData.value.assets[1].id

        repo.addPocketWithOptions(
            name = "Makan & Jajan",
            category = PocketCategory.POKOK,
            limit = 0L,
            categoryType = CategoryType.FOOD,
            fundingSources = listOf(
                PocketFundingSource(bcaId, 1_500_000L),
                PocketFundingSource(gopayId, 500_000L)
            )
        )
        // Before spending: BCA free = 3.5M, GoPay free = 500k
        assertEquals(3_500_000L, repo.availableBalanceForAsset(bcaId))
        assertEquals(500_000L, repo.availableBalanceForAsset(gopayId))

        // Expense 1: 1.7M through pocket (no assetId passed) -> 1.5M from BCA + 200k from GoPay
        repo.recordTransaction(
            title = "Belanja Dapur",
            amount = 1_700_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            pocketName = "Makan & Jajan",
            isDirectAssetExpense = false
        )
        val afterExp1Pocket = repo.pocketsData.value.pockets.first { it.name == "Makan & Jajan" }
        assertEquals(1_700_000L, afterExp1Pocket.spent)
        assertEquals(300_000L, afterExp1Pocket.remaining)
        assertEquals(3_500_000L, repo.assetsData.value.assets.first { it.id == bcaId }.amount)
        assertEquals(800_000L, repo.assetsData.value.assets.first { it.id == gopayId }.amount)
        // Unallocated free funds stay unchanged!
        assertEquals(3_500_000L, repo.availableBalanceForAsset(bcaId))
        assertEquals(500_000L, repo.availableBalanceForAsset(gopayId))

        // Expense 2: 600k (Overbudget by 300k) -> takes remaining 300k from GoPay quota + 300k overbudget from BCA
        repo.recordTransaction(
            title = "Traktir Teman",
            amount = 600_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            pocketName = "Makan & Jajan",
            isDirectAssetExpense = false
        )
        val overTx = repo.allTransactions.value.first { it.title == "Traktir Teman" }
        val afterExp2Pocket = repo.pocketsData.value.pockets.first { it.name == "Makan & Jajan" }
        assertEquals(2_300_000L, afterExp2Pocket.spent)
        assertEquals(0L, afterExp2Pocket.remaining)
        assertEquals("Overbudget", afterExp2Pocket.statusText)
        assertEquals(3_200_000L, repo.assetsData.value.assets.first { it.id == bcaId }.amount)
        assertEquals(500_000L, repo.assetsData.value.assets.first { it.id == gopayId }.amount)

        // Delete Expense 2 -> restores exact deductions to both assets and pocket state
        repo.deleteTransaction(overTx.id)
        val afterDeletePocket = repo.pocketsData.value.pockets.first { it.name == "Makan & Jajan" }
        assertEquals(1_700_000L, afterDeletePocket.spent)
        assertEquals(300_000L, afterDeletePocket.remaining)
        assertEquals(3_500_000L, repo.assetsData.value.assets.first { it.id == bcaId }.amount)
        assertEquals(800_000L, repo.assetsData.value.assets.first { it.id == gopayId }.amount)
    }

    @Test
    fun directAssetExpense_and_income_doNotMutatePocketBudgets() {
        val repo = DefaultDataRepository()
        repo.addAssetWithOptions(
            name = "BCA Utama",
            institution = "BCA",
            amount = 4_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        val bcaId = repo.assetsData.value.assets.first().id
        repo.addPocketWithOptions(
            name = "Transportasi",
            category = PocketCategory.POKOK,
            limit = 0L,
            categoryType = CategoryType.TRANSPORT,
            fundingSources = listOf(PocketFundingSource(bcaId, 1_000_000L))
        )

        // Direct asset expense bypasses pocket completely
        repo.recordTransaction(
            title = "Bayar Servis Mendadak",
            amount = 500_000L,
            isExpense = true,
            categoryType = CategoryType.GENERAL,
            pocketName = "",
            assetId = bcaId,
            isDirectAssetExpense = true
        )
        val pocketAfterDirect = repo.pocketsData.value.pockets.first { it.name == "Transportasi" }
        assertEquals(0L, pocketAfterDirect.spent)
        assertEquals(1_000_000L, pocketAfterDirect.remaining)
        assertEquals(3_500_000L, repo.assetsData.value.assets.first { it.id == bcaId }.amount)
        assertEquals(2_500_000L, repo.availableBalanceForAsset(bcaId))

        // Income increases asset balance without changing pocket limit
        repo.recordTransaction(
            title = "Bonus Proyek",
            amount = 1_500_000L,
            isExpense = false,
            categoryType = CategoryType.INCOME,
            pocketName = "",
            assetId = bcaId
        )
        val pocketAfterIncome = repo.pocketsData.value.pockets.first { it.name == "Transportasi" }
        assertEquals(1_000_000L, pocketAfterIncome.limit)
        assertEquals(5_000_000L, repo.assetsData.value.assets.first { it.id == bcaId }.amount)
        assertEquals(4_000_000L, repo.availableBalanceForAsset(bcaId))
    }

    @Test
    fun deleteAsset_removesFundingFromLinkedPockets_andEntityRoundtripPreservesFields() {
        val repo = DefaultDataRepository()
        repo.addAssetWithOptions(
            name = "BCA",
            institution = "BCA",
            amount = 2_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        repo.addAssetWithOptions(
            name = "Tunai",
            institution = "Dompet",
            amount = 1_000_000L,
            assetClass = AssetClass.CASH_RESERVE,
            includeInBalance = true
        )
        val bcaId = repo.assetsData.value.assets[0].id
        val tunaiId = repo.assetsData.value.assets[1].id

        repo.addPocketWithOptions(
            name = "Makan",
            category = PocketCategory.POKOK,
            limit = 0L,
            fundingSources = listOf(
                PocketFundingSource(bcaId, 1_500_000L),
                PocketFundingSource(tunaiId, 500_000L)
            )
        )
        repo.recordTransaction(
            title = "Beli Bahan",
            amount = 400_000L,
            isExpense = true,
            pocketName = "Makan",
            isDirectAssetExpense = false
        )

        val pocketBefore = repo.pocketsData.value.pockets.first()
        val txBefore = repo.allTransactions.value.first()
        assertEquals(pocketBefore.fundingSources, pocketBefore.toEntity(0).toModel().fundingSources)
        assertEquals(txBefore.assetDeductions, txBefore.toEntity().toModel().assetDeductions)
        assertEquals(txBefore.isDirectAssetExpense, txBefore.toEntity().toModel().isDirectAssetExpense)

        repo.deleteAsset(bcaId)
        val pocketAfter = repo.pocketsData.value.pockets.first()
        assertEquals(500_000L, pocketAfter.limit)
        assertEquals(1, pocketAfter.fundingSources.size)
        assertEquals(tunaiId, pocketAfter.fundingSources.first().assetId)
    }

    @Test
    fun validatePocketFundingDraft_enforcesSingleAndCombinedAssetCaps() {
        val assets = listOf(
            AssetItem(
                id = "a1",
                name = "BCA",
                institution = "BCA",
                amount = 1_000_000L,
                sharePercent = 50,
                badgeText = "Kas",
                badgeColor = Color.Blue,
                badgeBg = Color.White,
                accentColor = Color.Blue,
                bgColor = Color.White,
                assetClass = AssetClass.CASH,
                allocatedToPockets = 200_000L,
                availableForAllocation = 800_000L
            ),
            AssetItem(
                id = "a2",
                name = "GoPay",
                institution = "GoPay",
                amount = 500_000L,
                sharePercent = 50,
                badgeText = "Kas",
                badgeColor = Color.Blue,
                badgeBg = Color.White,
                accentColor = Color.Blue,
                bgColor = Color.White,
                assetClass = AssetClass.CASH,
                allocatedToPockets = 0L,
                availableForAllocation = 500_000L
            )
        )
        val maxMap = computeMaxAllocatableByAsset(
            assets = assets,
            existingSources = emptyList(),
            availableBalanceForAsset = { id -> assets.first { it.id == id }.availableForAllocation }
        )
        // Over single asset cap (900k > 800k) -> invalid
        val overSingle = validatePocketFundingDraft(
            selectedAssetOrder = listOf("a1"),
            allocationsByAssetId = mapOf("a1" to "900000"),
            maxAllocatableByAssetId = maxMap
        )
        assertFalse(overSingle.isValid)
        assertTrue("a1" in overSingle.overAllocatedAssetIds)

        // Combined across two assets within each asset's cap (800k + 400k = 1.2M <= 1.3M combined) -> valid
        val combinedValid = validatePocketFundingDraft(
            selectedAssetOrder = listOf("a1", "a2"),
            allocationsByAssetId = mapOf("a1" to "800000", "a2" to "400000"),
            maxAllocatableByAssetId = maxMap
        )
        assertTrue(combinedValid.isValid)
        assertEquals(1_200_000L, combinedValid.totalAllocated)
        assertEquals(1_300_000L, combinedValid.totalMaxCombined)
    }

    @Test
    fun assetIcons_persistRoundtripAndClearRemovedCustomLogoReferences() {
        val repo = DefaultDataRepository()
        repo.addAssetWithOptions(
            name = "BRI",
            institution = "",
            amount = 3_000_000L,
            assetClass = AssetClass.CASH,
            iconKey = "wallet",
            customIconPath = "/data/asset_icons/bri.png"
        )
        repo.addAssetWithOptions(
            name = "SeaBank",
            institution = "",
            amount = 2_000_000L,
            assetClass = AssetClass.CASH,
            iconKey = "bank",
            customIconPath = "/data/asset_icons/seabank.png"
        )

        val bri = repo.assetsData.value.assets.first { it.name == "BRI" }
        assertEquals("wallet", bri.iconKey)
        assertEquals("/data/asset_icons/bri.png", bri.customIconPath)

        val entityRoundTrip = bri.toEntity(0).toModel()
        assertEquals("wallet", entityRoundTrip.iconKey)
        assertEquals("/data/asset_icons/bri.png", entityRoundTrip.customIconPath)

        // Updating name without updateIcon=true keeps existing iconKey and customIconPath intact
        repo.updateAssetWithOptions(
            id = bri.id,
            name = "BRI Utama",
            institution = "",
            amount = 3_500_000L,
            assetClass = AssetClass.CASH,
            yieldText = ""
        )
        val briRenamed = repo.assetsData.value.assets.first { it.id == bri.id }
        assertEquals("wallet", briRenamed.iconKey)
        assertEquals("/data/asset_icons/bri.png", briRenamed.customIconPath)

        // Clearing removed SeaBank custom logo unlinks only SeaBank
        repo.clearCustomIconReferences("/data/asset_icons/seabank.png")
        val seaBankAfter = repo.assetsData.value.assets.first { it.name == "SeaBank" }
        assertNull(seaBankAfter.customIconPath)
        assertEquals("bank", seaBankAfter.iconKey)
        assertEquals(
            "/data/asset_icons/bri.png",
            repo.assetsData.value.assets.first { it.id == bri.id }.customIconPath
        )

        // AppPreferences custom icon JSON encode/decode round-trip
        val encoded = AppPreferences.encodeCustomAssetIcons(
            listOf(
                CustomAssetIcon(id = "i1", label = "BRI", imagePath = "/data/bri.png", createdAt = 123L),
                CustomAssetIcon(id = "i2", label = "DANA", imagePath = "/data/dana.png", createdAt = 456L)
            )
        )
        val decoded = AppPreferences.decodeCustomAssetIcons(encoded)
        assertEquals(2, decoded.size)
        assertEquals("BRI", decoded[0].label)
        assertEquals("/data/dana.png", decoded[1].imagePath)

        // Bundled brand logos resolve cleanly for bri, dana, gopay while vector presets return null
        assertNotNull(com.saku.app.ui.theme.SakuIcons.assetBrandLogoResOrNull("bri"))
        assertNotNull(com.saku.app.ui.theme.SakuIcons.assetBrandLogoResOrNull("dana"))
        assertNotNull(com.saku.app.ui.theme.SakuIcons.assetBrandLogoResOrNull("gopay"))
        assertNull(com.saku.app.ui.theme.SakuIcons.assetBrandLogoResOrNull("bank"))

        // Removing a bundled brand logo clears references on assets using that iconKey
        repo.addAssetWithOptions(
            name = "GoPay Harian",
            institution = "",
            amount = 1_000_000L,
            assetClass = AssetClass.CASH,
            iconKey = "gopay"
        )
        repo.clearBrandLogoReferences("gopay")
        val gopayAfter = repo.assetsData.value.assets.first { it.name == "GoPay Harian" }
        assertEquals("bank", gopayAfter.iconKey)

        // BrandAssetLogo & BudgetCategoryItem JSON encode/decode round-trip
        val encodedBrands = AppPreferences.encodeBrandAssetLogos(
            listOf(
                BrandAssetLogo(key = "bri", label = "Bank BRI"),
                BrandAssetLogo(key = "gopay", label = "GoPay")
            )
        )
        val decodedBrands = AppPreferences.decodeBrandAssetLogos(encodedBrands)
        assertEquals(2, decodedBrands.size)
        assertEquals("Bank BRI", decodedBrands[0].label)

        val encodedCats = AppPreferences.encodeBudgetCategories(
            listOf(
                BudgetCategoryItem(id = "POKOK", name = "Kebutuhan Utama", baseCategory = PocketCategory.POKOK),
                BudgetCategoryItem(id = "cat_1", name = "Pendidikan", baseCategory = PocketCategory.KEINGINAN)
            )
        )
        val decodedCats = AppPreferences.decodeBudgetCategories(encodedCats)
        assertEquals(2, decodedCats.size)
        assertEquals("Kebutuhan Utama", decodedCats[0].name)
        assertEquals("Pendidikan", decodedCats[1].name)

        // Updating and clearing budget category references on pockets
        repo.addPocketWithOptions(
            name = "Uang Kuliah",
            category = PocketCategory.KEINGINAN,
            limit = 1_500_000L,
            categoryId = "cat_1",
            categoryLabel = "Pendidikan"
        )
        repo.updateBudgetCategoryReferences("cat_1", "Edukasi")
        assertEquals("Edukasi", repo.pocketsData.value.pockets.first { it.name == "Uang Kuliah" }.categoryLabel)
        repo.clearBudgetCategoryReferences("cat_1")
        val clearedPocket = repo.pocketsData.value.pockets.first { it.name == "Uang Kuliah" }
        assertEquals("", clearedPocket.categoryId)
        assertEquals("", clearedPocket.categoryLabel)
    }
}
