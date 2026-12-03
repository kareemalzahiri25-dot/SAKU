package com.saku.app.ui.charts

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.saku.app.CategoryChartDetail
import com.saku.app.data.AssetClass
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.IndonesianStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.util.SakuDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

class ChartsScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun chartsScreen_emptyState_showsNoRecordsAndPeriodControls() {
        val repo = DefaultDataRepository()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ChartsScreen(dataRepository = repo)
                }
            }
        }

        composeTestRule.onNodeWithText("Pengeluaran").assertExists()
        composeTestRule.onNodeWithText("Pemasukan").assertExists()
        composeTestRule.onNodeWithText("Bulan").assertExists()
        composeTestRule.onNodeWithText("Bulan ini").assertExists()
        composeTestRule.onNodeWithText("Tidak ada catatan").assertExists()
        composeTestRule.onNodeWithContentDescription("Tampilkan tahun sebelumnya").assertExists()
    }

    @Test
    fun chartsScreen_withTransactions_switchesFlowsAndPrependsPreviousYear() {
        val repo = DefaultDataRepository()
        val nowCal = Calendar.getInstance()
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentDateText = SakuDateUtils.formatTimestamp(nowCal.timeInMillis, isEn = false)

        repo.addAssetWithOptions(
            name = "BCA",
            institution = "BCA",
            amount = 5_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        val assetId = repo.assetsData.value.assets.first().id
        repo.recordTransaction(
            title = "Gaji Bulanan",
            amount = 6_000_000L,
            isExpense = false,
            categoryType = CategoryType.INCOME,
            pocketName = "",
            dateText = currentDateText,
            assetId = assetId
        )
        repo.recordTransaction(
            title = "Makan Siang",
            amount = 75_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            pocketName = "",
            dateText = currentDateText,
            assetId = assetId,
            isDirectAssetExpense = true
        )

        var clickedCategory: CategoryChartDetail? = null
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ChartsScreen(
                        dataRepository = repo,
                        referenceNowMillis = nowCal.timeInMillis,
                        onCategoryClick = { clickedCategory = it }
                    )
                }
            }
        }

        // Default Expense shows Makan & Minum in Donut legend and clickable ranking row
        assertTrue(composeTestRule.onAllNodesWithText("Makan & Minum").fetchSemanticsNodes().isNotEmpty())
        composeTestRule.onNode(hasText("Makan & Minum") and hasClickAction()).performClick()
        assertEquals("Makan & Minum", clickedCategory?.categoryTitle)
        assertEquals(true, clickedCategory?.isExpense)

        // Toggle to Pemasukan shows Gaji Bulanan
        composeTestRule.onNodeWithText("Pemasukan").performClick()
        composeTestRule.onNode(hasText("Gaji Bulanan") and hasClickAction()).assertExists()

        // Tap left `<` button prepends previous year (Jan <currentYear-1>)
        composeTestRule.onNodeWithContentDescription("Tampilkan tahun sebelumnya").performClick()
        composeTestRule.onNodeWithText("Jan ${currentYear - 1}").assertExists()
    }

    @Test
    fun categoryChartDetailScreen_displaysSortPillsAndTransactions() {
        val repo = DefaultDataRepository()
        val nowCal = Calendar.getInstance()
        val currentDateText = SakuDateUtils.formatTimestamp(nowCal.timeInMillis, isEn = false)

        repo.addAssetWithOptions(
            name = "BCA",
            institution = "BCA",
            amount = 5_000_000L,
            assetClass = AssetClass.CASH,
            includeInBalance = true
        )
        val assetId = repo.assetsData.value.assets.first().id
        repo.recordTransaction(
            title = "Ayam Bakar",
            amount = 45_000L,
            isExpense = true,
            categoryType = CategoryType.FOOD,
            pocketName = "",
            dateText = currentDateText,
            assetId = assetId,
            isDirectAssetExpense = true
        )

        val bounds = SakuDateUtils.monthDateBoundsMillis(
            nowCal.get(Calendar.YEAR),
            nowCal.get(Calendar.MONTH) + 1
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    CategoryChartDetailScreen(
                        route = CategoryChartDetail(
                            categoryKey = "CAT:${CategoryType.FOOD.name}",
                            categoryTitle = "Makan & Minum",
                            isExpense = true,
                            rangeStartMillis = bounds.first,
                            rangeEndMillis = bounds.second
                        ),
                        dataRepository = repo
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Makan & Minum").assertExists()
        composeTestRule.onNodeWithText("Urutkan berdasarkan jumlah").assertExists()
        composeTestRule.onNodeWithText("Urutkan berdasarkan tanggal").assertExists()
        composeTestRule.onNodeWithText("Ayam Bakar").assertExists()
    }
}
