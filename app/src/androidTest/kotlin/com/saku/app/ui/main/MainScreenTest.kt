package com.saku.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.saku.app.data.DashboardSummary
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.saku.app.ui.main.MainScreen] across compact and expanded layouts. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun dashboard_rendersGreetingBalancePocketsAndNavigation() {
    composeTestRule.setContent { DashboardContent(data = DashboardSummary()) }

    composeTestRule.onNodeWithText("Halo,").assertExists()
    composeTestRule.onNodeWithText("Damar! 👋").assertExists()
    composeTestRule.onNodeWithText("Total Saldo Anda").assertExists()
    composeTestRule.onNodeWithText("+Rp 6.800.000").assertExists()
    composeTestRule.onNodeWithText("-Rp 3.250.000").assertExists()
    composeTestRule.onNodeWithText("Kantong Saya").assertExists()
    composeTestRule.onNodeWithText("Makan & Minum").assertExists()
    composeTestRule.onNodeWithText("Rp 450.000").assertExists()
    composeTestRule.onNodeWithText("tersisa dari Rp 1,5 Jt").assertExists()
    composeTestRule.onNodeWithText("Beranda").assertExists()
    composeTestRule.onNodeWithText("Kantong").assertExists()
    composeTestRule.onNodeWithText("Tambah").assertExists()
    composeTestRule.onNodeWithText("Laporan").assertExists()
    composeTestRule.onNodeWithText("Profil").assertExists()
  }

  @Test
  fun heroBalanceCard_togglesVisibility() {
    composeTestRule.setContent { DashboardContent(data = DashboardSummary()) }

    composeTestRule.onNodeWithText("Rp 3.250.000").assertExists()
    composeTestRule.onNodeWithContentDescription("Toggle saldo visibility").performClick()
    composeTestRule.onNodeWithText("••••••••••••").assertExists()
  }

  @Test
  fun dashboard_adaptsOnNarrowViewport() {
    composeTestRule.setContent {
      Box(modifier = Modifier.width(320.dp).height(640.dp)) {
        DashboardContent(data = DashboardSummary())
      }
    }
    composeTestRule.onNodeWithText("Total Saldo Anda").assertExists()
    composeTestRule.onNodeWithText("Kantong Saya").assertExists()
  }

  @Test
  fun dashboard_adaptsOnExpandedViewport() {
    composeTestRule.setContent {
      Box(modifier = Modifier.width(960.dp).height(720.dp)) {
        DashboardContent(data = DashboardSummary())
      }
    }
    composeTestRule.onNodeWithText("Total Saldo Anda").assertExists()
    composeTestRule.onNodeWithText("Riwayat Transaksi").assertExists()
    composeTestRule.onNodeWithText("Beranda").assertExists()
    composeTestRule.onNodeWithText("Profil").assertExists()
  }
}
