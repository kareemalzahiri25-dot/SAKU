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
import com.saku.app.data.CategoryType
import com.saku.app.data.DashboardSummary
import com.saku.app.data.PocketItem
import com.saku.app.data.TransactionItem
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.saku.app.ui.main.MainScreen] across compact and expanded layouts. */
class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private fun sampleDashboard(): DashboardSummary = DashboardSummary(
    userName = "Budi",
    totalBalance = 3_250_000L,
    totalIncome = 6_800_000L,
    totalExpense = 3_250_000L,
    pockets = listOf(
      PocketItem(
        id = "test_p1",
        name = "Makan & Minum",
        spent = 1_050_000L,
        limit = 1_500_000L,
        remaining = 450_000L,
        spentText = "Rp 1.050.000 / 1,5 Jt",
        accentColor = SakuAmber,
        bgColor = SakuAmberBg,
        categoryType = CategoryType.FOOD
      ),
      PocketItem(
        id = "test_p2",
        name = "Transportasi",
        spent = 480_000L,
        limit = 800_000L,
        remaining = 320_000L,
        spentText = "Rp 480.000 / 800rb",
        accentColor = SakuBlue,
        bgColor = SakuBlueBg,
        categoryType = CategoryType.TRANSPORT
      )
    ),
    recentTransactions = listOf(
      TransactionItem(
        id = "test_t1",
        title = "Belanja Harian",
        subtitle = "18 Nov • Makan & Minum",
        amount = -450_000L,
        isExpense = true,
        categoryType = CategoryType.FOOD
      )
    )
  )

  @Test
  fun dashboard_emptyState_rendersCleanlyWithoutDummyData() {
    composeTestRule.setContent { DashboardContent(data = DashboardSummary()) }

    composeTestRule.onNodeWithText("Sahabat SAKU!").assertExists()
    composeTestRule.onNodeWithText("Total Saldo Anda").assertExists()
    composeTestRule.onNodeWithText("Rp 0").assertExists()
    composeTestRule.onNodeWithText("0 Kantong").assertExists()
  }

  @Test
  fun dashboard_rendersGreetingBalancePocketsAndNavigation() {
    composeTestRule.setContent { DashboardContent(data = sampleDashboard()) }

    composeTestRule.onNodeWithText("Halo,").assertExists()
    composeTestRule.onNodeWithText("Budi! 👋").assertExists()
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
    composeTestRule.setContent { DashboardContent(data = sampleDashboard()) }

    composeTestRule.onNodeWithText("Rp 3.250.000").assertExists()
    composeTestRule.onNodeWithContentDescription("Toggle saldo visibility").performClick()
    composeTestRule.onNodeWithText("••••••••••••").assertExists()
  }

  @Test
  fun dashboard_adaptsOnNarrowViewport() {
    composeTestRule.setContent {
      Box(modifier = Modifier.width(320.dp).height(640.dp)) {
        DashboardContent(data = sampleDashboard())
      }
    }
    composeTestRule.onNodeWithText("Total Saldo Anda").assertExists()
    composeTestRule.onNodeWithText("Kantong Saya").assertExists()
  }

  @Test
  fun dashboard_adaptsOnExpandedViewport() {
    composeTestRule.setContent {
      Box(modifier = Modifier.width(960.dp).height(720.dp)) {
        DashboardContent(data = sampleDashboard())
      }
    }
    composeTestRule.onNodeWithText("Total Saldo Anda").assertExists()
    composeTestRule.onNodeWithText("Riwayat Transaksi").assertExists()
    composeTestRule.onNodeWithText("Beranda").assertExists()
    composeTestRule.onNodeWithText("Profil").assertExists()
  }
}
