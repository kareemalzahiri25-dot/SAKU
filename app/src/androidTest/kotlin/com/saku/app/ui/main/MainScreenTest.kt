package com.saku.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.saku.app.data.DashboardSummary
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.saku.app.ui.main.MainScreen]. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    composeTestRule.setContent { DashboardContent(data = DashboardSummary()) }
  }

  @Test
  fun greeting_exists() {
    composeTestRule.onNodeWithText("Halo,").assertExists()
    composeTestRule.onNodeWithText("Damar! 👋").assertExists()
  }

  @Test
  fun balance_exists() {
    composeTestRule.onNodeWithText("Total Saldo Anda").assertExists()
  }

  @Test
  fun heroBalanceCard_rendersFullIncomeAndExpenseValues() {
    composeTestRule.onNodeWithText("+Rp 6.800.000").assertExists()
    composeTestRule.onNodeWithText("-Rp 3.250.000").assertExists()
  }

  @Test
  fun pocketsCarousel_showsRemainingAndLimit() {
    composeTestRule.onNodeWithText("Kantong Saya").assertExists()
    composeTestRule.onNodeWithText("Makan & Minum").assertExists()
    composeTestRule.onNodeWithText("Rp 450.000").assertExists()
    composeTestRule.onNodeWithText("tersisa dari Rp 1,5 Jt").assertExists()
  }

  @Test
  fun bottomNavigation_rendersAllFiveItems() {
    composeTestRule.onNodeWithText("Beranda").assertExists()
    composeTestRule.onNodeWithText("Kantong").assertExists()
    composeTestRule.onNodeWithText("Tambah").assertExists()
    composeTestRule.onNodeWithText("Laporan").assertExists()
    composeTestRule.onNodeWithText("Profil").assertExists()
  }
}
