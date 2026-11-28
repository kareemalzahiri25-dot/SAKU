package com.saku.app.ui.pockets

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.saku.app.ui.theme.SAKUTheme
import org.junit.Rule
import org.junit.Test

/** UI tests for [PocketsAndAssetsScreen] verifying distinct Budget vs Wealth Portfolio layouts. */
class PocketsAndAssetsScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun budgetTab_showsBudgetGaugeHeroAndTwoColumnEnvelopeGrid() {
    composeTestRule.setContent {
      SAKUTheme { PocketsAndAssetsScreen(initialTab = 0) }
    }

    composeTestRule.onNodeWithText("Sisa Kuota Bulan Ini").assertExists()
    composeTestRule.onNodeWithText("Rp 2.070.000").assertExists()
    composeTestRule.onNodeWithText("64%").assertExists()
    composeTestRule.onNodeWithText("Kebutuhan Pokok").assertExists()
    composeTestRule.onNodeWithText("Sisa Rp 500.000").assertExists()

    composeTestRule.onNodeWithText("Darurat (1)").performClick()

    composeTestRule.onNodeWithText("Dana Darurat").assertExists()
    composeTestRule.onNodeWithText("Kebutuhan Pokok").assertDoesNotExist()
  }

  @Test
  fun assetsTab_showsWealthHeroBentoGridAndFilterableLedger() {
    composeTestRule.setContent {
      SAKUTheme { PocketsAndAssetsScreen(initialTab = 1) }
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
