package com.saku.app.ui.assets

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.saku.app.MainNavigation
import com.saku.app.PocketsAndAssets
import com.saku.app.data.AssetClass
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.IndonesianStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.ui.theme.SAKUTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** UI tests for [AddAssetScreen] and back navigation to the Assets tab. */
class AddAssetScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun addAssetScreen_hidesRemovedFieldsAndRevealsSaveOnlyWhenFormComplete() {
        val repo = DefaultDataRepository()
        var navigatedBack = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    AddAssetScreen(
                        onNavigateBack = { navigatedBack = true },
                        dataRepository = repo
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Tambah Aset Baru").assertExists()
        composeTestRule.onNodeWithText("Nilai Saldo").assertExists()
        composeTestRule.onNodeWithText("Nama Aset").assertExists()
        composeTestRule.onNodeWithText("Contoh: BRI, BCA, GoPay").assertExists()
        composeTestRule.onNodeWithText("Ikon & Logo Aset").assertExists()
        composeTestRule.onNodeWithText("Ikon Bawaan").assertExists()
        composeTestRule.onNodeWithTag("BrandAssetLogo_bri").assertExists()
        composeTestRule.onNodeWithTag("BrandAssetLogo_dana").assertExists()
        composeTestRule.onNodeWithTag("BrandAssetLogo_gopay").assertExists()

        // Upload Logo button (now in Profile -> Ikon & Logo Aset), removed sections & hints must not exist
        composeTestRule.onNodeWithText("Upload Logo").assertDoesNotExist()
        composeTestRule.onNodeWithTag("UploadAssetIconButton").assertDoesNotExist()
        composeTestRule.onNodeWithText("Misal logo BRI, SeaBank, DANA").assertDoesNotExist()
        composeTestRule.onNodeWithText("Kelas Aset").assertDoesNotExist()
        composeTestRule.onNodeWithText("Kas & Bank").assertDoesNotExist()
        composeTestRule.onNodeWithText("Batal").assertDoesNotExist()
        composeTestRule.onNodeWithText("Nomor Rekening / Institusi (Opsional)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ekspektasi Imbal Hasil Tahunan (p.a)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Status Likuiditas Aset").assertDoesNotExist()
        composeTestRule.onNodeWithText("Sertakan di Total Saldo Beranda").assertDoesNotExist()
        composeTestRule.onNodeWithText("Kembali ke Portofolio Aset").assertDoesNotExist()

        // Save button stays hidden while form is incomplete
        composeTestRule.onNodeWithText("Simpan Aset").assertDoesNotExist()

        // Fill amount
        composeTestRule.onNodeWithText("+1 Juta").performClick()
        composeTestRule.onNodeWithText("Simpan Aset").assertDoesNotExist()

        // Choose bundled BRI logo and fill asset name -> Save button appears immediately
        composeTestRule.onNodeWithTag("BrandAssetLogo_bri").performClick()
        composeTestRule.onNodeWithTag("AssetNameInput").performTextReplacement("BRI")
        composeTestRule.onNodeWithText("Simpan Aset").performScrollTo().assertExists().performClick()

        assertTrue(navigatedBack)
        assertEquals(1, repo.assetsData.value.assets.size)
        val saved = repo.assetsData.value.assets.first()
        assertEquals("BRI", saved.name)
        assertEquals(1_000_000L, saved.amount)
        assertEquals(AssetClass.CASH, saved.assetClass)
        assertEquals("bri", saved.iconKey)
        assertTrue(saved.isLiquid)
        assertTrue(saved.includeInBalance)
    }

    @Test
    fun mainNavigation_backFromAddAsset_returnsToAssetsTab() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    MainNavigation(initialRoute = PocketsAndAssets(initialTab = 0))
                }
            }
        }

        composeTestRule.onNodeWithText("Aset Saya").performClick()
        composeTestRule.onNodeWithText("+ Tambah Aset").performClick()
        composeTestRule.onNodeWithText("Tambah Aset Baru").assertExists()

        composeTestRule.onNodeWithContentDescription("Kembali").performClick()

        composeTestRule.onNodeWithText("TOTAL NILAI BERSIH").assertExists()
        composeTestRule.onNodeWithText("Sisa Kuota Bulan Ini").assertDoesNotExist()
    }
}
