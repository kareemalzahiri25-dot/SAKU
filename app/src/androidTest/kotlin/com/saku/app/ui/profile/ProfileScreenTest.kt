package com.saku.app.ui.profile

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.saku.app.data.AssetClass
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.localization.IndonesianStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.preference.AppLanguage
import com.saku.app.data.preference.AppPreferences
import com.saku.app.ui.theme.SAKUTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileOutputStream

/** UI tests for [ProfileScreen], [EditProfileScreen], and [BalanceSourcesScreen]. */
class ProfileScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun createDummyAvatarFile(fileName: String): File {
        val dir = File(composeTestRule.activity.filesDir, "avatars").apply {
            if (!exists()) mkdirs()
        }
        val file = File(dir, fileName)
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        bmp.recycle()
        return file
    }

    private fun createBalanceTestRepository(): DefaultDataRepository {
        val repo = DefaultDataRepository()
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
            name = "Dana Darurat Likuid",
            institution = "Pasar Uang",
            amount = 8_500_000L,
            assetClass = AssetClass.EMERGENCY,
            yieldText = "Bunga ~5%",
            isLiquid = true,
            includeInBalance = false
        )
        repo.addAssetWithOptions(
            name = "Portofolio Investasi",
            institution = "Saham & Emas",
            amount = 7_000_000L,
            assetClass = AssetClass.INVESTMENT,
            yieldText = "+11.2%",
            isLiquid = false,
            includeInBalance = false
        )
        repo.addAssetWithOptions(
            name = "Simpanan Kas Cadangan",
            institution = "Dompet Tunai",
            amount = 3_000_000L,
            assetClass = AssetClass.CASH_RESERVE,
            yieldText = "Tunai Aman",
            isLiquid = true,
            includeInBalance = true
        )
        return repo
    }

    @Test
    fun profile_balanceSourceRowNavigatesToBalanceSourcesPage() {
        var navigated = false

        composeTestRule.setContent {
            SAKUTheme {
                ProfileScreen(
                    dataRepository = DefaultDataRepository(),
                    onNavigateToBalanceSources = { navigated = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Pemasukan").assertHasNoClickAction()
        composeTestRule.onNodeWithText("Pengeluaran").assertHasNoClickAction()

        composeTestRule.onNodeWithText("Sumber Saldo").performScrollTo()
        composeTestRule.onNodeWithText("Sumber Saldo").performClick()
        assertTrue(navigated)
    }

    @Test
    fun balanceSourcesScreen_updatesDashboardBalance() {
        val repo = createBalanceTestRepository()
        var savedAndReturned = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    BalanceSourcesScreen(
                        dataRepository = repo,
                        onSaveSuccess = { savedAndReturned = true }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("2 dari 4 aset dihitung").assertExists()
        composeTestRule.onNodeWithText("Simpan Pengaturan").assertDoesNotExist()

        composeTestRule.onNodeWithText("Semua Aset").performClick()
        composeTestRule.onNodeWithText("4 dari 4 aset dihitung").assertExists()
        composeTestRule.onNodeWithText("Simpan Pengaturan").assertExists()

        // Reverts to initial 2 cash assets -> Save button hides again
        composeTestRule.onNodeWithText("Kas & Tunai").performClick()
        composeTestRule.onNodeWithText("2 dari 4 aset dihitung").assertExists()
        composeTestRule.onNodeWithText("Simpan Pengaturan").assertDoesNotExist()

        composeTestRule.onNodeWithText("Semua Aset").performClick()
        composeTestRule.onNodeWithText("Simpan Pengaturan").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(savedAndReturned)
        assertEquals(28_500_000L, repo.dashboardData.value.totalBalance)
    }

    @Test
    fun geminiApiScreen_showsNotConnectedPopupAndRevealsTestButtonOnlyWhenKeyEntered() {
        AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setGeminiApiKey("", isVerified = false)
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    GeminiApiScreen()
                }
            }
        }

        // Not connected appears as popup on entry, not embedded inside the form card
        composeTestRule.onNodeWithText("API Belum Terhubung").assertExists()
        composeTestRule.onNodeWithText("Belum Terhubung").assertDoesNotExist()
        composeTestRule.onNodeWithText("Belum Diuji").assertDoesNotExist()
        composeTestRule.onNodeWithText("Terhubung").assertDoesNotExist()

        composeTestRule.onNodeWithText("Isi API Key").performClick()
        composeTestRule.onNodeWithText("API Belum Terhubung").assertDoesNotExist()

        composeTestRule.onNodeWithText("Masukkan API Key").assertExists()
        composeTestRule.onNodeWithText("Gemini API Key").assertDoesNotExist()
        composeTestRule.onNodeWithText("Digunakan untuk mengakses fitur scan dengan AI").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ambil Key di Google AI Studio").performScrollTo().assertExists()
        composeTestRule.onNodeWithText("Buka Google AI Studio").performScrollTo().assertExists()
        composeTestRule.onNodeWithText("Tes Koneksi").assertDoesNotExist()

        composeTestRule.onNode(hasSetTextAction()).performTextReplacement("AIzaSyDemoKey123456")
        composeTestRule.onNodeWithText("Tes Koneksi").assertExists()

        composeTestRule.onNodeWithContentDescription("Kosongkan API Key").performClick()
        composeTestRule.onNodeWithText("Tes Koneksi").assertDoesNotExist()
    }

    @Test
    fun geminiApiScreen_unverifiedSavedKeyShowsNotConnectedPopupAndVerifiedSkipsPopup() {
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setGeminiApiKey("AIzaSySavedUnverified123", isVerified = false)
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    GeminiApiScreen()
                }
            }
        }

        composeTestRule.onNodeWithText("API Belum Terhubung").assertExists()
        composeTestRule.onNodeWithText("Tutup").performClick()
        composeTestRule.onNodeWithText("API Belum Terhubung").assertDoesNotExist()
        composeTestRule.onNodeWithText("Tes Koneksi").assertExists()
        composeTestRule.onNodeWithText("Hapus API Key").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Kosongkan API Key").performClick()
        composeTestRule.onNodeWithText("Tes Koneksi").assertDoesNotExist()
        assertEquals("", prefs.geminiApiKey.value)
    }

    @Test
    fun geminiApiScreen_verifiedKeyDoesNotShowNotConnectedPopup() {
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setGeminiApiKey("AIzaSyVerifiedKey12345", isVerified = true)
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    GeminiApiScreen()
                }
            }
        }

        composeTestRule.onNodeWithText("API Belum Terhubung").assertDoesNotExist()
        composeTestRule.onNodeWithText("Terhubung").assertExists()
        composeTestRule.onNodeWithText("Tes Koneksi").assertDoesNotExist()

        composeTestRule.onNode(hasSetTextAction()).performClick()
        composeTestRule.onNodeWithText("Tes Koneksi").assertExists()

        composeTestRule.onNodeWithContentDescription("Kosongkan API Key").performClick()
        composeTestRule.onNodeWithText("Terhubung").assertDoesNotExist()
        composeTestRule.onNodeWithText("Tes Koneksi").assertDoesNotExist()
        assertEquals("", prefs.geminiApiKey.value)
        prefs.setGeminiApiKey("", isVerified = false)
    }

    @Test
    fun editProfile_saveButtonAppearsOnlyOnChangesAndHidesWhenReverted() {
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setUserIdentity("Andi Wijaya", "andi@saku.id")
            setProfileImagePath(null)
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    EditProfileScreen(
                        appPreferences = prefs,
                        dataRepository = DefaultDataRepository()
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Simpan Perubahan").assertDoesNotExist()

        composeTestRule.onNodeWithText("Andi Wijaya").performTextReplacement("Andi Pratama")
        composeTestRule.onNodeWithText("Simpan Perubahan").assertExists()

        composeTestRule.onNodeWithText("Andi Pratama").performTextReplacement("Andi Wijaya")
        composeTestRule.onNodeWithText("Simpan Perubahan").assertDoesNotExist()
    }

    @Test
    fun editProfile_longPressInitialsAvatarOpensFullscreenPreview() {
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setUserIdentity("Andi Wijaya", "andi@saku.id")
            setProfileImagePath(null)
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    EditProfileScreen(
                        appPreferences = prefs,
                        dataRepository = DefaultDataRepository()
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Avatar Inisial")
            .performTouchInput { longClick() }

        composeTestRule.onNodeWithText("Avatar Inisial").assertExists()
        composeTestRule.onNodeWithText("Pilih dari Galeri").assertExists()
        composeTestRule.onNodeWithContentDescription("Tutup").performClick()
        composeTestRule.onNodeWithText("Pilih dari Galeri").assertDoesNotExist()
    }

    @Test
    fun editProfile_longPressPhotoAndDeleteCommitsOnlyOnSaveAndReturns() {
        val avatarFile = createDummyAvatarFile("avatar_test_save.jpg")
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setUserIdentity("Andi Wijaya", "andi@saku.id")
            setProfileImagePath(avatarFile.absolutePath)
        }
        val repo = DefaultDataRepository()
        var saveNavigated = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    EditProfileScreen(
                        appPreferences = prefs,
                        dataRepository = repo,
                        onSaveSuccess = { saveNavigated = true }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Simpan Perubahan").assertDoesNotExist()

        composeTestRule.onNodeWithContentDescription("Foto Profil")
            .performTouchInput { longClick() }
        composeTestRule.onNodeWithText("Foto Profil").assertExists()
        composeTestRule.onNodeWithText("Pilih dari Galeri").assertExists()
        composeTestRule.onNodeWithContentDescription("Tutup").performClick()

        composeTestRule.onNodeWithContentDescription("Hapus Foto").performClick()
        assertEquals(avatarFile.absolutePath, prefs.profileImagePath.value)
        assertTrue(avatarFile.exists())

        composeTestRule.onNodeWithText("andi@saku.id").performTextReplacement("andi.baru@saku.id")
        composeTestRule.onNodeWithText("Simpan Perubahan").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertTrue(saveNavigated)
        assertNull(prefs.profileImagePath.value)
        assertEquals("andi.baru@saku.id", prefs.userEmail.value)
        assertFalse(avatarFile.exists())
    }

    @Test
    fun editProfile_cancelDiscardsPhotoRemoval() {
        val avatarFile = createDummyAvatarFile("avatar_test_keep.jpg")
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setUserIdentity("Andi Wijaya", "andi@saku.id")
            setProfileImagePath(avatarFile.absolutePath)
        }
        var cancelled = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    EditProfileScreen(
                        appPreferences = prefs,
                        dataRepository = DefaultDataRepository(),
                        onNavigateBack = { cancelled = true }
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Hapus Foto").performClick()
        composeTestRule.onNodeWithText("Simpan Perubahan").assertExists()
        composeTestRule.onNodeWithText("Batal").performScrollTo().performClick()

        assertTrue(cancelled)
        assertEquals(avatarFile.absolutePath, prefs.profileImagePath.value)
        assertTrue(avatarFile.exists())
        avatarFile.delete()
        prefs.setProfileImagePath(null)
    }

    @Test
    fun profileScreen_showsProfileUpdatedSnackbarWhenFlagged() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ProfileScreen(
                        dataRepository = DefaultDataRepository(),
                        showProfileUpdatedNotice = true
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Profil berhasil diperbarui!").assertExists()
    }

    @Test
    fun profileScreen_showsBalanceSourcesUpdatedSnackbarWhenFlagged() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ProfileScreen(
                        dataRepository = DefaultDataRepository(),
                        showBalanceSourcesUpdatedNotice = true
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Pengaturan Sumber Saldo berhasil disimpan!").assertExists()
    }

    @Test
    fun editProfile_showsUpdatedLabelsTrashClearsEmailAndBirthDateField() {
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            setUserIdentity("Andi Wijaya", "andi@saku.id", "1998-05-14")
            setProfileImagePath(null)
        }

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    EditProfileScreen(
                        appPreferences = prefs,
                        dataRepository = DefaultDataRepository()
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Nama").assertExists()
        composeTestRule.onNodeWithText("Email").assertExists()
        composeTestRule.onNodeWithText("Tanggal Lahir").assertExists()
        composeTestRule.onNodeWithText("14 Mei 1998").assertExists()
        composeTestRule.onNodeWithText("Nama Lengkap").assertDoesNotExist()
        composeTestRule.onNodeWithText("Alamat Email").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Email Valid").assertDoesNotExist()

        composeTestRule.onNodeWithContentDescription("Kosongkan email").performClick()
        composeTestRule.onNodeWithText("andi@saku.id").assertDoesNotExist()
        composeTestRule.onNodeWithText("Simpan Perubahan").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Alamat email wajib diisi").assertExists()
    }

    @Test
    fun profile_assetIconsRowNavigatesToAssetIconsPage() {
        var navigatedToAssetIcons = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ProfileScreen(
                        dataRepository = DefaultDataRepository(),
                        onNavigateToAssetIcons = { navigatedToAssetIcons = true }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("Ikon & Logo Aset").performScrollTo().performClick()
        assertTrue(navigatedToAssetIcons)
    }

    @Test
    fun assetIconsScreen_displaysSavedLogosAndClearsDeletedReferences() {
        val prefs = AppPreferences.getInstance(composeTestRule.activity)
        val iconDir = File(composeTestRule.activity.filesDir, "asset_icons").apply {
            if (!exists()) mkdirs()
        }
        val logoFile = File(iconDir, "test_seabank_logo.png")
        val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        FileOutputStream(logoFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val savedLogo = prefs.addCustomAssetIcon(imagePath = logoFile.absolutePath, label = "SeaBank")
        try {
            val repo = DefaultDataRepository()
            repo.addAssetWithOptions(
                name = "SeaBank",
                institution = "",
                amount = 5_000_000L,
                assetClass = AssetClass.CASH,
                customIconPath = savedLogo.imagePath
            )

            composeTestRule.setContent {
                CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                    SAKUTheme {
                        AssetIconsScreen(
                            dataRepository = repo,
                            appPreferences = prefs
                        )
                    }
                }
            }

            composeTestRule.onNodeWithText("Ikon & Logo Aset").assertExists()
            composeTestRule.onNodeWithText("Upload logo bank atau e-wallet untuk ikon aset Anda.").assertExists()
            composeTestRule.onNodeWithText("BRI").assertExists()
            composeTestRule.onNodeWithText("DANA").assertExists()
            composeTestRule.onNodeWithText("GoPay").assertExists()
            composeTestRule.onNodeWithText("SeaBank").assertExists()
            composeTestRule.onNodeWithText("Dipakai di 1 aset").assertDoesNotExist()
            composeTestRule.onNodeWithText("Logo bawaan • Siap dipilih di Tambah & Edit Aset").assertDoesNotExist()

            composeTestRule.onNodeWithContentDescription("Hapus logo SeaBank").performClick()
            composeTestRule.onNodeWithText("Hapus Logo Aset?").assertExists()
            composeTestRule.onNodeWithText("Hapus").performClick()

            composeTestRule.onNodeWithText("SeaBank").assertDoesNotExist()
            composeTestRule.onNodeWithText("BRI").assertExists()
            assertNull(repo.assetsData.value.assets.first().customIconPath)

            // Bundled brand logos (BRI, DANA, GoPay) can also be renamed and deleted
            composeTestRule.onNodeWithContentDescription("Ubah nama logo BRI").performClick()
            composeTestRule.onNodeWithText("Ubah Nama Logo").assertExists()
            composeTestRule.onNode(hasSetTextAction()).performTextReplacement("Bank BRI")
            composeTestRule.onNodeWithText("Simpan Perubahan").performClick()
            composeTestRule.onNodeWithText("Bank BRI").assertExists()

            composeTestRule.onNodeWithContentDescription("Hapus logo DANA").performClick()
            composeTestRule.onNodeWithText("Hapus").performClick()
            composeTestRule.onNodeWithText("DANA").assertDoesNotExist()
        } finally {
            prefs.restoreDefaultBrandAssetLogos()
            prefs.removeCustomAssetIcon(savedLogo.id)
            if (logoFile.exists()) logoFile.delete()
        }
    }

    @Test
    fun profile_budgetCategoriesRowNavigatesAndSupportsCrud() {
        val prefs = AppPreferences.getInstance(composeTestRule.activity).apply {
            setAppLanguage(AppLanguage.INDONESIAN)
            restoreDefaultBudgetCategories()
        }
        var navigatedToBudgetCategories = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    ProfileScreen(
                        dataRepository = DefaultDataRepository(),
                        onNavigateToBudgetCategories = { navigatedToBudgetCategories = true }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("DATA DEMO").assertDoesNotExist()
        composeTestRule.onNodeWithText("Muat Ulang Data Dummy").assertDoesNotExist()
        composeTestRule.onNodeWithText("Kosongkan Semua Data").assertDoesNotExist()

        composeTestRule.onNodeWithText("Kategori Anggaran").performScrollTo().performClick()
        assertTrue(navigatedToBudgetCategories)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppStrings provides IndonesianStrings) {
                SAKUTheme {
                    BudgetCategoriesScreen(
                        dataRepository = DefaultDataRepository(),
                        appPreferences = prefs
                    )
                }
            }
        }

        try {
            composeTestRule.onNodeWithText("Pokok").assertExists()
            composeTestRule.onNodeWithText("Darurat").assertExists()
            composeTestRule.onNodeWithText("Tabungan").assertExists()
            composeTestRule.onNodeWithText("Keinginan").assertExists()
            composeTestRule.onNodeWithText("Belum dipakai").assertDoesNotExist()
            composeTestRule.onNodeWithText("+ Tambah Kategori").assertDoesNotExist()

            // Add custom category
            composeTestRule.onNodeWithText("Tambah Kategori").performClick()
            composeTestRule.onNode(hasSetTextAction()).performTextReplacement("Pendidikan")
            composeTestRule.onNodeWithText("Tambah").performClick()
            composeTestRule.onNodeWithText("Pendidikan").assertExists()

            // Rename default category
            composeTestRule.onNodeWithContentDescription("Ubah Pokok").performClick()
            composeTestRule.onNode(hasSetTextAction()).performTextReplacement("Kebutuhan Utama")
            composeTestRule.onNodeWithText("Simpan Perubahan").performClick()
            composeTestRule.onNodeWithText("Kebutuhan Utama").assertExists()

            // Delete default category
            composeTestRule.onNodeWithContentDescription("Hapus Keinginan").performClick()
            composeTestRule.onNodeWithText("Hapus").performClick()
            composeTestRule.onNodeWithText("Keinginan").assertDoesNotExist()
        } finally {
            prefs.restoreDefaultBudgetCategories()
        }
    }
}
