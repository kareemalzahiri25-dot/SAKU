package com.saku.app.ui.transaction

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.ui.theme.SAKUTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UI tests for [AddTransactionScreen] verifying reconstructed hierarchy, inline toggles, and real pocket binding. */
class AddTransactionScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun scanTab_rendersIntegratedLayoutWithInlineEnginePillAndCleanCaptureCard() {
        var navigatedHome = false
        var navigatedReports = false
        var navigatedEditApi = false
        val repo = DefaultDataRepository().apply {
            addPocket(
                name = "Keinginan & Hiburan",
                category = PocketCategory.KEINGINAN,
                limit = 1_000_000L,
                categoryType = CategoryType.ENTERTAINMENT
            )
        }

        composeTestRule.setContent {
            SAKUTheme {
                AddTransactionScreen(
                    initialTab = 0,
                    dataRepository = repo,
                    onNavigateToHome = { navigatedHome = true },
                    onNavigateToReports = { navigatedReports = true },
                    onNavigateToEditApi = { navigatedEditApi = true }
                )
            }
        }

        // Standard main-tab header & bottom navigation (no Close X modal button)
        composeTestRule.onNodeWithText("Tambah Transaksi").assertExists()
        composeTestRule.onNodeWithText("Reset").assertExists()
        composeTestRule.onNodeWithContentDescription("Tutup").assertDoesNotExist()
        composeTestRule.onNodeWithText("Beranda").assertExists()
        composeTestRule.onNodeWithText("Kantong").assertExists()
        composeTestRule.onNodeWithText("Laporan").assertExists()
        composeTestRule.onNodeWithText("Profil").assertExists()

        // Unified scanner card with inline engine pills & asymmetric capture buttons
        composeTestRule.onNodeWithText("Foto Struk").assertExists()
        composeTestRule.onNodeWithText("Lokal").assertExists()
        composeTestRule.onNodeWithText("Gemini").assertExists()
        composeTestRule.onNodeWithText("Pindai atau Unggah Struk").assertExists()
        composeTestRule.onNodeWithText("Buka Kamera").assertExists()
        composeTestRule.onNodeWithText("Pilih Galeri").assertExists()
        composeTestRule.onNodeWithText("SUPERINDO").assertDoesNotExist()
        composeTestRule.onNodeWithText("Rp 348.500").assertDoesNotExist()

        // Switching to Gemini engine without key shows quick shortcut to Edit API
        composeTestRule.onNodeWithText("Gemini").performClick()
        composeTestRule.onNodeWithText("Atur API ›").assertExists()
        composeTestRule.onNodeWithText("Atur API ›").performClick()
        assertTrue(navigatedEditApi)

        // Scroll to verify real pocket names & aligned category chips
        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Keinginan & Hiburan"))
        composeTestRule.onNodeWithText("Keinginan & Hiburan").assertExists()

        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Umum"))
        composeTestRule.onNodeWithText("Umum").assertExists()

        composeTestRule.onNodeWithText("Beranda").performClick()
        assertTrue(navigatedHome)

        composeTestRule.onNodeWithText("Laporan").performClick()
        assertTrue(navigatedReports)
    }

    @Test
    fun manualTab_rendersInlineFlowToggleUnifiedAmountAndCompactProofStrip() {
        composeTestRule.setContent {
            SAKUTheme {
                AddTransactionScreen(initialTab = 1)
            }
        }

        composeTestRule.onNodeWithText("Nominal").assertExists()
        composeTestRule.onNodeWithText("Keluar").assertExists()
        composeTestRule.onNodeWithText("Masuk").assertExists()
        composeTestRule.onNodeWithContentDescription("Rp 0").assertExists()

        composeTestRule.onNodeWithText("+10rb").performClick()
        composeTestRule.onNodeWithContentDescription("Rp 10.000").assertExists()
        composeTestRule.onNodeWithText("10000").assertExists()

        // Scroll to verify compact proof strip & adaptive submit button
        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Bukti Transaksi"))
        composeTestRule.onNodeWithText("Bukti Transaksi").assertExists()
        composeTestRule.onNodeWithContentDescription("Ambil Foto").assertExists()
        composeTestRule.onNodeWithContentDescription("Galeri").assertExists()

        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Simpan Pengeluaran"))
        composeTestRule.onNodeWithText("Simpan Pengeluaran").assertExists()

        // Scroll back to top and toggle to Masuk (Income)
        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Masuk"))
        composeTestRule.onNodeWithText("Masuk").performClick()

        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Kas Likuid"))
        composeTestRule.onNodeWithText("Masuk ke Sumber Dana:").assertExists()
        composeTestRule.onNodeWithText("Kas Likuid").assertExists()

        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Simpan Pemasukan"))
        composeTestRule.onNodeWithText("Simpan Pemasukan").assertExists()
    }
}
