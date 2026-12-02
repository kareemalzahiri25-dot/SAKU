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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
  fun budgetTab_showsEnvelopeGridWithoutRemainingQuotaHeroAndSeparatesRemainingLabel() {
    val repo = createTestRepository()
    composeTestRule.setContent {
      CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
        SAKUTheme { PocketsAndAssetsScreen(initialTab = 0, dataRepository = repo) }
      }
    }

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
  fun assetsTab_showsCleanNetWorthAndAssetList() {
    val repo = createTestRepository()
    composeTestRule.setContent {
      SAKUTheme { PocketsAndAssetsScreen(initialTab = 1, dataRepository = repo) }
    }

    composeTestRule.onNodeWithText("TOTAL NILAI BERSIH").assertExists()
    composeTestRule.onNodeWithText("Di Kantong").assertExists()
    composeTestRule.onNodeWithText("Dana Bebas").assertExists()
    composeTestRule.onNodeWithText("Di Kantong 0%").assertExists()
    composeTestRule.onNodeWithText("Daftar Aset").assertExists()
    composeTestRule.onNodeWithText("Rekening Bank Utama").assertExists()
    composeTestRule.onNodeWithText("Investasi Emas & Saham").assertExists()
    assertTrue(composeTestRule.onAllNodesWithText("100% Dana Bebas").fetchSemanticsNodes().size == 3)

    // Removed sections, subtitles, and badges must not exist
    composeTestRule.onNodeWithText("Alokasi Kelas Aset").assertDoesNotExist()
    composeTestRule.onNodeWithText("Daftar Portofolio Aset").assertDoesNotExist()
    composeTestRule.onNodeWithText("Kas & Bank").assertDoesNotExist()
    composeTestRule.onNodeWithText("Masuk Saldo").assertDoesNotExist()
    composeTestRule.onNodeWithText("Terpisah").assertDoesNotExist()
    composeTestRule.onNodeWithText("Kas Likuid").assertDoesNotExist()
    composeTestRule.onNodeWithText("Bank Utama").assertDoesNotExist()
    composeTestRule.onNodeWithText("2 Akun").assertDoesNotExist()

    // Tapping an asset opens Manage Asset sheet without Upload Logo or premature Save CTA
    composeTestRule.onNodeWithText("Rekening Bank Utama").performClick()
    composeTestRule.onNodeWithText("Kelola Aset").assertExists()
    composeTestRule.onNodeWithText("Ikon & Logo Aset").assertExists()
    composeTestRule.onNodeWithText("Upload Logo").assertDoesNotExist()
    composeTestRule.onNodeWithText("Nilai Saldo").assertExists()
    composeTestRule.onNodeWithText("Simpan Perubahan").assertDoesNotExist()
    composeTestRule.onNodeWithText("Institusi / Keterangan Akun").assertDoesNotExist()
    composeTestRule.onNodeWithText("Sertakan di Total Saldo Beranda").assertDoesNotExist()

    // Selecting a built-in icon reveals Simpan Perubahan and saves updated iconKey
    composeTestRule.onNodeWithText("E-Wallet").performClick()
    composeTestRule.onNodeWithText("Simpan Perubahan").assertExists().performClick()
    assertEquals(
      "wallet",
      repo.assetsData.value.assets.first { it.name == "Rekening Bank Utama" }.iconKey
    )
  }

  @Test
  fun budgetAndAssetsTabs_displayLinkedFundingSourceAndAllocatedFreeSummary() {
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
      SAKUTheme { PocketsAndAssetsScreen(initialTab = 0, dataRepository = repo) }
    }

    composeTestRule.onNodeWithText("Dari BCA Utama").assertExists()
    composeTestRule.onNodeWithText("Aset Saya").performClick()
    composeTestRule.onNodeWithText("60% Dana Bebas").assertExists()
    composeTestRule.onNodeWithText("Di Kantong 40%").assertExists()
    composeTestRule.onNodeWithText("Kantong: Rp 2 Jt").assertExists()
    composeTestRule.onNodeWithText("Bebas: Rp 3 Jt").assertExists()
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

    // Removed redundant controls and texts must not appear
    composeTestRule.onNodeWithText("Batal").assertDoesNotExist()
    composeTestRule.onNodeWithText("Kembali ke Daftar Kantong").assertDoesNotExist()
    composeTestRule.onNodeWithText("Siklus Reset Anggaran").assertDoesNotExist()
    composeTestRule.onNodeWithText("Peringatan Batas Anggaran").assertDoesNotExist()
    composeTestRule.onNodeWithText("Langganan & Hiburan Digital").assertDoesNotExist()

    // Clean allocation summaries without redundant free/balance figures
    composeTestRule.onNodeWithText("Diambil dari 1 aset").assertExists()
    composeTestRule.onNodeWithText("Tersedia: Rp 5.000.000").assertExists()

    // Live header preview exists and Save button is hidden until pocket name is filled
    composeTestRule.onNodeWithTag("PocketIdentityHeaderPreview").assertExists()
    composeTestRule.onNodeWithText("Simpan Kantong").assertDoesNotExist()

    composeTestRule.onNodeWithTag("PocketNameInput").performScrollTo().performTextInput("Belanja Bulanan")
    composeTestRule.onNodeWithText("Simpan Kantong").performScrollTo().assertExists()
  }
}
