package com.saku.app.ui.pockets

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.saku.app.data.AssetClass
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.ui.theme.SAKUTheme
import org.junit.Rule
import org.junit.Test

/** UI tests for [PocketsAndAssetsScreen] verifying distinct Budget vs Wealth Portfolio layouts. */
class PocketsAndAssetsScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun createTestRepository(): DefaultDataRepository {
    val repo = DefaultDataRepository()
    repo.addPocket(
      name = "Makan Harian",
      category = PocketCategory.POKOK,
      limit = 2_000_000L,
      categoryType = CategoryType.FOOD
    )
    repo.addPocket(
      name = "Dana Darurat",
      category = PocketCategory.DARURAT,
      limit = 1_000_000L,
      categoryType = CategoryType.GENERAL
    )
    repo.recordTransaction(
      title = "Belanja Dapur",
      amount = 1_400_000L,
      isExpense = true,
      categoryType = CategoryType.FOOD,
      pocketName = "Makan Harian"
    )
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
  fun budgetTab_showsBudgetGaugeHeroAndTwoColumnEnvelopeGrid() {
    val repo = createTestRepository()
    composeTestRule.setContent {
      SAKUTheme { PocketsAndAssetsScreen(initialTab = 0, dataRepository = repo) }
    }

    composeTestRule.onNodeWithText("Sisa Kuota Bulan Ini").assertExists()
    composeTestRule.onNodeWithText("Rp 1.600.000").assertExists()
    composeTestRule.onNodeWithText("46%").assertExists()
    composeTestRule.onNodeWithText("Makan Harian").assertExists()
    composeTestRule.onNodeWithText("Sisa Rp 600.000").assertExists()

    composeTestRule.onNodeWithText("Darurat (1)").performClick()

    composeTestRule.onNodeWithText("Dana Darurat").assertExists()
    composeTestRule.onNodeWithText("Makan Harian").assertDoesNotExist()
  }

  @Test
  fun assetsTab_showsWealthHeroBentoGridAndFilterableLedger() {
    val repo = createTestRepository()
    composeTestRule.setContent {
      SAKUTheme { PocketsAndAssetsScreen(initialTab = 1, dataRepository = repo) }
    }

    composeTestRule.onNodeWithText("TOTAL NILAI BERSIH").assertExists()
    composeTestRule.onNodeWithText("Alokasi Kelas Aset").assertExists()
    composeTestRule.onNodeWithText("Daftar Portofolio Aset").assertExists()
    composeTestRule.onNodeWithText("Rekening Bank Utama").assertExists()
    composeTestRule.onNodeWithText("Investasi Emas & Saham").assertExists()

    composeTestRule.onNodeWithText("Kas & Bank").performClick()

    composeTestRule.onNodeWithText("Semua Kelas").assertExists()
    composeTestRule.onNodeWithText("Rekening Bank Utama").assertExists()
    composeTestRule.onNodeWithText("Investasi Emas & Saham").assertDoesNotExist()
  }
}
