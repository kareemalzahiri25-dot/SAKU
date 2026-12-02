package com.saku.app.ui.pockets

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.saku.app.data.AssetClass
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketFundingSource
import com.saku.app.data.localization.IndonesianStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.theme.SAKUTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UI tests for [PocketsAndAssetsScreen] (Kantong Saya) and [CreatePocketScreen]. */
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
    return repo
  }

  @Test
  fun pocketsScreen_showsOnlyKantongSayaWithoutAssetsTab() {
    val repo = createTestRepository()
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
        SAKUTheme { PocketsAndAssetsScreen(initialTab = 0, dataRepository = repo) }
      }
    }

    composeTestRule.onNodeWithText("Kantong Saya").assertExists()
    composeTestRule.onNodeWithText("+ Buat Kantong").assertExists()
    composeTestRule.onNodeWithText("Kantong Anggaran").assertDoesNotExist()
    composeTestRule.onNodeWithText("Aset Saya").assertDoesNotExist()
    composeTestRule.onNodeWithText("TOTAL NILAI BERSIH").assertDoesNotExist()
    composeTestRule.onNodeWithText("Sisa Kuota Bulan Ini").assertDoesNotExist()

    composeTestRule.onNodeWithText("Makan Harian").assertExists()
    assertTrue(composeTestRule.onAllNodesWithText("Sisa").fetchSemanticsNodes().size == 2)
    composeTestRule.onNodeWithText("Rp 600.000").assertExists()
    composeTestRule.onNodeWithText("Sisa Rp 600.000").assertDoesNotExist()

    composeTestRule.onNodeWithText("Darurat (1)").performClick()

    composeTestRule.onNodeWithText("Dana Darurat").assertExists()
    composeTestRule.onNodeWithText("Makan Harian").assertDoesNotExist()
  }

  @Test
  fun pocketsScreen_displaysLinkedFundingSourceOnPocketCard() {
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
        SAKUTheme { PocketsAndAssetsScreen(dataRepository = repo) }
      }
    }

    composeTestRule.onNodeWithText("Dari BCA Utama").assertExists()
    composeTestRule.onNodeWithText("Aset Saya").assertDoesNotExist()
  }

  @Test
  fun createPocketScreen_cleanFormPreviewAndConditionalSaveButton() {
    val repo = DefaultDataRepository()
    repo.addAssetWithOptions(
      name = "BCA Utama",
      institution = "BCA",
      amount = 5_000_000L,
      assetClass = AssetClass.CASH,
      includeInBalance = true
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
        SAKUTheme { CreatePocketScreen(dataRepository = repo) }
      }
    }

    composeTestRule.onNodeWithText("Batal").assertDoesNotExist()
    composeTestRule.onNodeWithText("Kembali ke Daftar Kantong").assertDoesNotExist()
    composeTestRule.onNodeWithText("Siklus Reset Anggaran").assertDoesNotExist()
    composeTestRule.onNodeWithText("Peringatan Batas Anggaran").assertDoesNotExist()
    composeTestRule.onNodeWithText("Langganan & Hiburan Digital").assertDoesNotExist()

    composeTestRule.onNodeWithText("Diambil dari 1 aset").assertExists()
    composeTestRule.onNodeWithText("Tersedia: Rp 5.000.000").assertExists()

    composeTestRule.onNodeWithTag("PocketIdentityHeaderPreview").assertExists()
    composeTestRule.onNodeWithText("Simpan Kantong").assertDoesNotExist()

    composeTestRule.onNodeWithTag("PocketNameInput").performScrollTo().performTextInput("Belanja Bulanan")
    composeTestRule.onNodeWithText("Simpan Kantong").performScrollTo().assertExists()
  }
}
