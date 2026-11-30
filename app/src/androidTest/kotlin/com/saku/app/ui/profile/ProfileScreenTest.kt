package com.saku.app.ui.profile

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.saku.app.data.DefaultDataRepository
import com.saku.app.ui.theme.SAKUTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** UI tests for [com.saku.app.ui.profile.ProfileScreen] balance source configuration. */
class ProfileScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun profile_balanceSourceSettingUpdatesDashboardBalance() {
    val repo = DefaultDataRepository()

    composeTestRule.setContent {
      SAKUTheme {
        ProfileScreen(dataRepository = repo)
      }
    }

    composeTestRule.onNodeWithText("Sumber Total Saldo").performScrollTo()
    composeTestRule.onNodeWithText("2/4 aset").assertDoesNotExist()
    composeTestRule.onNodeWithText("Sumber Total Saldo").performClick()

    composeTestRule.onNodeWithText("Pilih Sumber Total Saldo").assertExists()
    composeTestRule.onNodeWithText("2 dari 4 aset dipilih").assertExists()
    composeTestRule.onNodeWithText("Semua Aset").performClick()
    composeTestRule.onNodeWithText("4 dari 4 aset dipilih").assertExists()
    composeTestRule.onNodeWithText("Terapkan").performClick()
    composeTestRule.waitForIdle()

    assertEquals(28_500_000L, repo.dashboardData.value.totalBalance)
    composeTestRule.onNodeWithText("Sumber Total Saldo").performClick()
    composeTestRule.onNodeWithText("4 dari 4 aset dipilih").assertExists()
  }
}
