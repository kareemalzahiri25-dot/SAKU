package com.saku.app.ui.transaction

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetItem
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketFundingSource
import com.saku.app.data.scanner.GeminiReceiptProcessor
import com.saku.app.data.scanner.LocalOCRProcessor
import com.saku.app.data.scanner.ScannerMode
import com.saku.app.data.scanner.mock.MockReceiptSamples
import com.saku.app.ui.scanner.ReceiptProcessingScreen
import com.saku.app.ui.scanner.ReceiptResultScreen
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
        composeTestRule.onNodeWithText("Riwayat").assertExists()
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

        // Form fields, simulation buttons, and submit CTA are hidden until receipt scan succeeds
        composeTestRule.onNodeWithText("Simulasi Mock UI").assertDoesNotExist()
        composeTestRule.onNodeWithText("Keinginan & Hiburan").assertDoesNotExist()
        composeTestRule.onNodeWithText("Simpan Transaksi").assertDoesNotExist()

        composeTestRule.onNodeWithText("Riwayat").performClick()
        assertTrue(navigatedHome)

        composeTestRule.onNodeWithText("Laporan").performClick()
        assertTrue(navigatedReports)
    }

    @Test
    fun processingScreen_rendersDistinctStepsForLocalAndGemini() {
        var cancelClicked = false
        val localSteps = LocalOCRProcessor().processingSteps(isEn = false)

        composeTestRule.setContent {
            SAKUTheme {
                ReceiptProcessingScreen(
                    isEn = false,
                    mode = ScannerMode.LOCAL_OCR,
                    steps = localSteps,
                    activeStepIndex = 0,
                    capturedBitmap = null,
                    onCancel = { cancelClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Memproses Struk").assertExists()
        composeTestRule.onNodeWithText("Lokal").assertExists()
        composeTestRule.onNodeWithText("Membaca teks struk...").assertExists()
        composeTestRule.onNodeWithText("Mengekstrak informasi transaksi...").assertExists()
        composeTestRule.onNodeWithText("Menganalisis gambar struk...").assertDoesNotExist()

        composeTestRule.onNodeWithText("Batalkan").performClick()
        assertTrue(cancelClicked)
    }

    @Test
    fun processingScreen_gemini_rendersFourAnalysisSteps() {
        val geminiSteps = GeminiReceiptProcessor().processingSteps(isEn = false)

        composeTestRule.setContent {
            SAKUTheme {
                ReceiptProcessingScreen(
                    isEn = false,
                    mode = ScannerMode.GEMINI_AI,
                    steps = geminiSteps,
                    activeStepIndex = 1,
                    capturedBitmap = null,
                    onCancel = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Gemini").assertExists()
        composeTestRule.onNodeWithText("Menganalisis gambar struk...").assertExists()
        composeTestRule.onNodeWithText("Mengidentifikasi rincian barang...").assertExists()
        composeTestRule.onNodeWithText("Mengkategorikan transaksi...").assertExists()
        composeTestRule.onNodeWithText("Memeriksa konsistensi nominal...").assertExists()
    }

    @Test
    fun resultScreen_localOcr_rendersSingleBadgeAndHidesItemsAndPaymentBreakdown() {
        var backToScanClicked = false
        var saveClicked = false

        composeTestRule.setContent {
            SAKUTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                var receiptData by remember {
                    mutableStateOf(MockReceiptSamples.createLocalOcrSample(null, isEn = false))
                }
                var pocket by remember { mutableStateOf("Keinginan & Hiburan") }
                var incomeDest by remember { mutableStateOf("Kas Likuid") }
                var assetId by remember { mutableStateOf("a1") }
                var notes by remember { mutableStateOf("") }

                ReceiptResultScreen(
                    isEn = false,
                    receiptData = receiptData,
                    selectedPocket = pocket,
                    selectedIncomeDestination = incomeDest,
                    selectedAssetId = assetId,
                    additionalNotes = notes,
                    availablePocketNames = listOf("Kebutuhan Pokok", "Keinginan & Hiburan"),
                    availableIncomeDestinations = listOf("Kas Likuid"),
                    availableAssets = listOf(
                        AssetItem(
                            id = "a1",
                            name = "BCA Tabungan",
                            institution = "BCA",
                            amount = 5_000_000L,
                            sharePercent = 100,
                            badgeText = "Kas",
                            badgeColor = Color(0xFF114232),
                            badgeBg = Color(0xFFE7EFEA),
                            accentColor = Color(0xFF114232),
                            bgColor = Color(0xFFFFFFFF),
                            assetClass = AssetClass.CASH
                        )
                    ),
                    capturedBitmap = null,
                    snackbarHostState = snackbarHostState,
                    onReceiptDataChange = { receiptData = it },
                    onPocketChange = { pocket = it },
                    onIncomeDestinationChange = { incomeDest = it },
                    onAssetChange = { assetId = it },
                    onAdditionalNotesChange = { notes = it },
                    onBackToScan = { backToScanClicked = true },
                    onZoomReceiptClick = {},
                    onSaveClick = { saveClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Hasil Pindai Struk").assertExists()
        composeTestRule.onNodeWithText("OCR Lokal").assertDoesNotExist()
        composeTestRule.onNodeWithText("Perlu diperiksa").assertDoesNotExist()
        composeTestRule.onNodeWithText("Belum terbaca").assertDoesNotExist()
        composeTestRule.onAllNodesWithText("Berhasil dibaca").assertCountEquals(1)
        composeTestRule.onNodeWithText("Tanggal").assertExists()
        composeTestRule.onNodeWithText("Waktu").assertExists()
        composeTestRule.onNodeWithText("Pilih kategori").assertExists()
        composeTestRule.onNodeWithText("Rincian Barang").assertDoesNotExist()
        composeTestRule.onNodeWithText("Rincian pembayaran (Subtotal, Diskon, Pajak)").assertDoesNotExist()

        composeTestRule.onNodeWithTag("ScanResultList")
            .performScrollToNode(hasText("Keinginan & Hiburan"))
        composeTestRule.onNodeWithText("Keinginan & Hiburan").assertExists()

        composeTestRule.onNodeWithText("Pindai Ulang").performClick()
        assertTrue(backToScanClicked)

        composeTestRule.onNodeWithText("Simpan Transaksi").performClick()
        assertTrue(saveClicked)
    }

    @Test
    fun resultScreen_geminiAi_rendersEditableItemsAndPaymentBreakdown() {
        var saveClicked = false

        composeTestRule.setContent {
            SAKUTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                var receiptData by remember {
                    mutableStateOf(MockReceiptSamples.createGeminiSmartSample(null, isEn = false))
                }
                var pocket by remember { mutableStateOf("Kebutuhan Pokok") }
                var incomeDest by remember { mutableStateOf("Kas Likuid") }
                var assetId by remember { mutableStateOf("a1") }
                var notes by remember { mutableStateOf("") }

                ReceiptResultScreen(
                    isEn = false,
                    receiptData = receiptData,
                    selectedPocket = pocket,
                    selectedIncomeDestination = incomeDest,
                    selectedAssetId = assetId,
                    additionalNotes = notes,
                    availablePocketNames = listOf("Kebutuhan Pokok", "Keinginan & Hiburan"),
                    availableIncomeDestinations = listOf("Kas Likuid"),
                    availableAssets = listOf(
                        AssetItem(
                            id = "a1",
                            name = "BCA Tabungan",
                            institution = "BCA",
                            amount = 5_000_000L,
                            sharePercent = 100,
                            badgeText = "Kas",
                            badgeColor = Color(0xFF114232),
                            badgeBg = Color(0xFFE7EFEA),
                            accentColor = Color(0xFF114232),
                            bgColor = Color(0xFFFFFFFF),
                            assetClass = AssetClass.CASH
                        )
                    ),
                    capturedBitmap = null,
                    snackbarHostState = snackbarHostState,
                    onReceiptDataChange = { receiptData = it },
                    onPocketChange = { pocket = it },
                    onIncomeDestinationChange = { incomeDest = it },
                    onAssetChange = { assetId = it },
                    onAdditionalNotesChange = { notes = it },
                    onBackToScan = {},
                    onZoomReceiptClick = {},
                    onSaveClick = { saveClicked = true }
                )
            }
        }

        composeTestRule.onAllNodesWithText("Berhasil dibaca").assertCountEquals(1)
        composeTestRule.onNodeWithText("Perlu diperiksa").assertDoesNotExist()
        composeTestRule.onNodeWithText("Belum terbaca").assertDoesNotExist()

        composeTestRule.onNodeWithTag("ScanResultList")
            .performScrollToNode(hasText("Rincian Barang"))
        composeTestRule.onNodeWithText("3 Barang").assertExists()
        composeTestRule.onNodeWithText("Indomie Goreng").assertExists()
        composeTestRule.onNodeWithText("+ Tambah Barang").assertExists()

        composeTestRule.onNodeWithTag("ScanResultList")
            .performScrollToNode(hasText("QRIS"))
        composeTestRule.onNodeWithText("Rincian pembayaran (Subtotal, Diskon, Pajak)").assertExists()
        composeTestRule.onNodeWithText("QRIS").performClick()

        composeTestRule.onNodeWithText("Simpan Transaksi").performClick()
        assertTrue(saveClicked)
    }

    @Test
    fun manualTab_rendersInlineFlowToggleUnifiedAmountAndCompactProofStrip() {
        val repo = DefaultDataRepository().apply {
            addAssetWithOptions(
                name = "BCA Tabungan",
                institution = "BCA",
                amount = 5_000_000L,
                assetClass = AssetClass.CASH,
                includeInBalance = true
            )
            addPocketWithOptions(
                name = "Kebutuhan Pokok",
                category = PocketCategory.POKOK,
                limit = 1_000_000L,
                categoryType = CategoryType.FOOD,
                fundingSources = listOf(PocketFundingSource("missing_or_any", 1_000_000L))
            )
        }
        val bcaId = repo.assetsData.value.assets.first().id
        repo.updatePocketWithOptions(
            id = repo.pocketsData.value.pockets.first().id,
            name = "Kebutuhan Pokok",
            category = PocketCategory.POKOK,
            limit = 1_000_000L,
            fundingSources = listOf(PocketFundingSource(bcaId, 1_000_000L))
        )

        composeTestRule.setContent {
            SAKUTheme {
                AddTransactionScreen(initialTab = 1, dataRepository = repo)
            }
        }

        composeTestRule.onNodeWithText("Nominal").assertExists()
        composeTestRule.onNodeWithText("Keluar").assertExists()
        composeTestRule.onNodeWithText("Masuk").assertExists()
        composeTestRule.onNodeWithContentDescription("Rp 0").assertExists()

        composeTestRule.onNodeWithText("+10rb").performClick()
        composeTestRule.onNodeWithContentDescription("Rp 10.000").assertExists()
        composeTestRule.onNodeWithText("10000").assertExists()

        // Expense defaults to Potong Kantong and hides direct asset picker
        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Sumber Pengeluaran:"))
        composeTestRule.onNodeWithText("Potong Kantong").assertExists()
        composeTestRule.onNodeWithText("Langsung Aset").assertExists()
        composeTestRule.onNodeWithText("Pilih Kantong Sumber:").assertExists()
        composeTestRule.onNodeWithText("Potong Langsung dari Aset:").assertDoesNotExist()

        // Switching to Langsung Aset shows asset picker and hides pocket picker
        composeTestRule.onNodeWithText("Langsung Aset").performClick()
        composeTestRule.onNodeWithText("Potong Langsung dari Aset:").assertExists()
        composeTestRule.onNodeWithText("Pilih Kantong Sumber:").assertDoesNotExist()

        // Scroll to verify compact proof strip & adaptive submit button
        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Bukti Transaksi"))
        composeTestRule.onNodeWithText("Bukti Transaksi").assertExists()
        composeTestRule.onNodeWithContentDescription("Ambil Foto").assertExists()
        composeTestRule.onNodeWithContentDescription("Galeri").assertExists()

        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Simpan Pengeluaran"))
        composeTestRule.onNodeWithText("Simpan Pengeluaran").assertExists()

        // Scroll back to top and toggle to Masuk (Income): only shows target asset account
        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Masuk"))
        composeTestRule.onNodeWithText("Masuk").performClick()

        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Masuk ke Akun Aset:"))
        composeTestRule.onNodeWithText("Masuk ke Akun Aset:").assertExists()
        composeTestRule.onNodeWithText("Masuk ke Sumber Dana:").assertDoesNotExist()

        composeTestRule.onNodeWithTag("AddTransactionList")
            .performScrollToNode(hasText("Simpan Pemasukan"))
        composeTestRule.onNodeWithText("Simpan Pemasukan").assertExists()
    }
}
