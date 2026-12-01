package com.saku.app.ui.transaction

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetItem
import com.saku.app.data.CategoryType
import com.saku.app.data.DataRepository
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.ocr.LocalOcrResult
import com.saku.app.data.ocr.LocalReceiptOcrService
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.remote.GeminiReceiptService
import com.saku.app.data.remote.GeminiResult
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveMainScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.SakuBottomNavigation
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuColorScheme
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuEmeraldLight
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuExpenseTag
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuIncomeGreen
import com.saku.app.util.BudgetNotificationHelper
import com.saku.app.util.ImageUtils
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.launch

private val TabularStyle = TextStyle(fontFeatureSettings = "tnum")
private const val MAX_AMOUNT_DIGITS = 12
private const val MAX_AMOUNT_VALUE = 999_999_999_999L

private fun currentFormattedDateTime(isEn: Boolean): String = SakuDateUtils.currentFormattedDateTime(isEn)

internal fun parseSafeAmount(input: String, fallback: Long): Long {
    val digits = input.filter { it.isDigit() }
    if (digits.isEmpty()) return 0L
    return digits.take(MAX_AMOUNT_DIGITS).toLongOrNull() ?: fallback
}

internal fun resolveManualCategoryType(
    isExpense: Boolean,
    pocketName: String,
    pockets: List<PocketDetailItem>
): CategoryType {
    if (!isExpense) return CategoryType.INCOME
    val matched = pockets.find { it.name.equals(pocketName, ignoreCase = true) }
    val matchedType = matched?.categoryType
    if (matchedType != null && matchedType != CategoryType.INCOME && matchedType != CategoryType.GENERAL) {
        return matchedType
    }
    return when (matched?.category) {
        PocketCategory.POKOK -> {
            if (pocketName.contains("Transport", ignoreCase = true)) CategoryType.TRANSPORT
            else CategoryType.FOOD
        }
        PocketCategory.KEINGINAN -> CategoryType.ENTERTAINMENT
        else -> when {
            pocketName.contains("Pokok", ignoreCase = true) -> CategoryType.FOOD
            pocketName.contains("Transport", ignoreCase = true) -> CategoryType.TRANSPORT
            pocketName.contains("Hiburan", ignoreCase = true) ||
                pocketName.contains("Keinginan", ignoreCase = true) -> CategoryType.ENTERTAINMENT
            else -> CategoryType.GENERAL
        }
    }
}

/** Formats raw digit strings with Indonesian thousand dots while keeping cursor mapping monotonic. */
internal class RupiahDigitsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val sb = StringBuilder()
        val origToTrans = IntArray(raw.length + 1)
        val transToOrigList = ArrayList<Int>(raw.length + 4)
        var groupIndex = raw.length % 3
        if (groupIndex == 0) groupIndex = 3

        for (i in raw.indices) {
            origToTrans[i] = sb.length
            if (i > 0 && i == groupIndex) {
                sb.append('.')
                transToOrigList.add(i)
                groupIndex += 3
            }
            sb.append(raw[i])
            transToOrigList.add(i)
        }
        origToTrans[raw.length] = sb.length
        transToOrigList.add(raw.length)

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, raw.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrigList[offset.coerceIn(0, sb.length)]
            }
        }
        return TransformedText(AnnotatedString(sb.toString()), mapping)
    }
}

private data class PendingOverbudgetSave(
    val title: String,
    val amount: Long,
    val isExpense: Boolean,
    val categoryType: CategoryType,
    val pocketName: String,
    val dateText: String,
    val notes: String,
    val method: String,
    val timestampMillis: Long,
    val assetId: String,
    val receiptImagePath: String?,
    val pocketLimit: Long,
    val projectedSpent: Long
)

@Composable
fun AddTransactionScreen(
    initialTab: Int = 0, // 0 = Scan Struk, 1 = Input Manual
    onNavigateBack: () -> Unit = {},
    onNavigateToHome: () -> Unit = {},
    onNavigateToPockets: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToEditApi: () -> Unit = {},
    dataRepository: DataRepository = DefaultDataRepository.getInstance(),
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings
    var modeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var ocrEngine by remember { mutableIntStateOf(0) } // 0 = Lokal, 1 = Gemini AI

    val context = LocalContext.current
    val resolvedRepository = remember(dataRepository, context) {
        if (dataRepository === DefaultDataRepository.getInstance()) {
            DefaultDataRepository.getInstance(context)
        } else {
            dataRepository
        }
    }
    val pocketsData by resolvedRepository.pocketsData.collectAsState()
    val assetsData by resolvedRepository.assetsData.collectAsState()
    val availablePocketNames = remember(pocketsData) {
        pocketsData.pockets.map { it.name }.distinct()
    }
    val availableIncomeDestinations = remember(pocketsData) {
        val savingTargets = pocketsData.pockets
            .filter { it.category == PocketCategory.TABUNGAN || it.category == PocketCategory.DARURAT }
            .map { it.name }
        (listOf("Kas Likuid") + savingTargets).distinct()
    }
    val availableAssets = remember(assetsData) {
        assetsData.assets.filter {
            it.includeInBalance ||
                it.isLiquid ||
                it.assetClass == AssetClass.CASH ||
                it.assetClass == AssetClass.CASH_RESERVE
        }.ifEmpty { assetsData.assets }
    }
    val defaultAssetId = remember(availableAssets) {
        availableAssets.firstOrNull { it.includeInBalance && it.assetClass == AssetClass.CASH }?.id
            ?: availableAssets.firstOrNull { it.includeInBalance }?.id
            ?: availableAssets.firstOrNull { it.assetClass == AssetClass.CASH }?.id
            ?: availableAssets.firstOrNull()?.id
            ?: ""
    }

    // Manual input states
    var isExpense by remember { mutableStateOf(true) }
    var manualAmount by remember { mutableLongStateOf(0L) }
    var manualPocket by remember {
        mutableStateOf(availablePocketNames.firstOrNull() ?: "")
    }
    var manualIncomeDestination by remember { mutableStateOf("Kas Likuid") }
    var manualAssetId by remember { mutableStateOf(defaultAssetId) }
    var manualNote by remember { mutableStateOf("") }
    var manualDate by remember(isEn) { mutableStateOf(currentFormattedDateTime(isEn)) }
    var manualTimestampMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // OCR states
    var ocrPocket by remember {
        mutableStateOf(availablePocketNames.firstOrNull() ?: "")
    }
    var ocrIncomeDestination by remember { mutableStateOf("Kas Likuid") }
    var ocrAssetId by remember { mutableStateOf(defaultAssetId) }
    var ocrAmount by remember { mutableLongStateOf(0L) }
    var ocrMerchant by remember { mutableStateOf("") }
    var ocrDate by remember(isEn) { mutableStateOf(currentFormattedDateTime(isEn)) }
    var ocrTimestampMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var ocrNotes by remember { mutableStateOf("") }
    var ocrCategoryType by remember { mutableStateOf(CategoryType.FOOD) }
    var isScanningReceipt by remember { mutableStateOf(false) }
    var scanErrorMessage by remember { mutableStateOf<String?>(null) }
    var pendingOverbudgetSave by remember { mutableStateOf<PendingOverbudgetSave?>(null) }

    LaunchedEffect(availablePocketNames) {
        val fallbackPocket = availablePocketNames.firstOrNull() ?: ""
        if (manualPocket !in availablePocketNames) {
            manualPocket = fallbackPocket
        }
        if (ocrPocket !in availablePocketNames) {
            ocrPocket = fallbackPocket
        }
    }
    LaunchedEffect(availableIncomeDestinations) {
        if (manualIncomeDestination !in availableIncomeDestinations) {
            manualIncomeDestination = availableIncomeDestinations.first()
        }
        if (ocrIncomeDestination !in availableIncomeDestinations) {
            ocrIncomeDestination = availableIncomeDestinations.first()
        }
    }
    LaunchedEffect(availableAssets) {
        val assetIds = availableAssets.map { it.id }
        if (manualAssetId !in assetIds) {
            manualAssetId = defaultAssetId
        }
        if (ocrAssetId !in assetIds) {
            ocrAssetId = defaultAssetId
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val appPreferences = remember { AppPreferences.getInstance(context) }
    val savedGeminiApiKey by appPreferences.geminiApiKey.collectAsState()
    val hasGeminiKey = savedGeminiApiKey.isNotBlank()

    fun analyzeReceiptLocally(uri: Uri) {
        if (isScanningReceipt) return
        isScanningReceipt = true
        scanErrorMessage = null
        scope.launch {
            when (
                val result = LocalReceiptOcrService.scanReceipt(
                    context = context,
                    imageUri = uri,
                    availablePockets = availablePocketNames,
                    isEn = isEn
                )
            ) {
                is LocalOcrResult.Success -> {
                    val data = result.data
                    if (data.amount > 0L) ocrAmount = data.amount
                    if (data.merchant.isNotBlank()) ocrMerchant = data.merchant
                    ocrDate = data.date
                    ocrTimestampMillis = data.timestampMillis
                    ocrNotes = data.notes
                    ocrCategoryType = data.categoryType
                    data.suggestedPocket?.let { ocrPocket = it }
                    snackbarHostState.showSnackbar(
                        if (isEn) {
                            if (data.amount > 0L) "Receipt scanned with Local OCR"
                            else "Text extracted; please verify transaction amount"
                        } else {
                            if (data.amount > 0L) "Struk berhasil dipindai dengan OCR Lokal"
                            else "Teks struk terbaca; silakan periksa nominal transaksi"
                        }
                    )
                }
                is LocalOcrResult.Error -> {
                    scanErrorMessage = result.message
                    snackbarHostState.showSnackbar(result.message)
                }
            }
            isScanningReceipt = false
        }
    }

    fun analyzeReceiptWithGemini(uri: Uri) {
        if (isScanningReceipt) return
        isScanningReceipt = true
        scanErrorMessage = null
        scope.launch {
            when (
                val result = GeminiReceiptService.scanReceipt(
                    context = context,
                    imageUri = uri,
                    apiKey = savedGeminiApiKey,
                    availablePockets = availablePocketNames,
                    isEn = isEn
                )
            ) {
                is GeminiResult.Success -> {
                    val data = result.data
                    ocrAmount = data.amount
                    ocrMerchant = data.merchant
                    ocrDate = data.date
                    ocrTimestampMillis = data.timestampMillis
                    ocrNotes = data.notes.ifBlank {
                        if (isEn) "Scanned via Gemini Vision AI" else "Dipindai dengan Gemini Vision AI"
                    }
                    ocrCategoryType = data.categoryType
                    if (data.categoryType != CategoryType.INCOME) {
                        data.suggestedPocket?.let { ocrPocket = it }
                    }
                    snackbarHostState.showSnackbar(
                        if (isEn) "Receipt analyzed with Gemini AI" else "Struk berhasil dianalisis Gemini AI"
                    )
                }
                is GeminiResult.Error -> {
                    scanErrorMessage = result.message
                    snackbarHostState.showSnackbar(result.message)
                }
            }
            isScanningReceipt = false
        }
    }

    fun saveAndNotifyBudget(
        title: String,
        amount: Long,
        txIsExpense: Boolean,
        categoryType: CategoryType,
        pocketName: String,
        dateText: String,
        notes: String,
        method: String,
        timestampMillis: Long,
        assetId: String,
        receiptImagePath: String?
    ) {
        resolvedRepository.recordTransaction(
            title = title,
            amount = amount,
            isExpense = txIsExpense,
            categoryType = categoryType,
            pocketName = pocketName,
            dateText = dateText,
            notes = notes,
            method = method,
            timestampMillis = timestampMillis,
            assetId = assetId,
            receiptImagePath = receiptImagePath
        )
        if (txIsExpense) {
            val updatedPocket = resolvedRepository.pocketsData.value.pockets
                .find { it.name.equals(pocketName, ignoreCase = true) }
            BudgetNotificationHelper.notifyIfBudgetThresholdReached(context, updatedPocket, isEn)
        }
        onNavigateBack()
    }

    fun submitTransactionWithOverbudgetCheck(
        title: String,
        amount: Long,
        txIsExpense: Boolean,
        categoryType: CategoryType,
        pocketName: String,
        dateText: String,
        notes: String,
        method: String,
        timestampMillis: Long,
        assetId: String,
        proofUri: Uri?
    ) {
        val savedReceiptPath = proofUri?.let { ImageUtils.saveReceiptImageFromUri(context, it) }
        if (txIsExpense) {
            val targetPocket = pocketsData.pockets.find { it.name.equals(pocketName, ignoreCase = true) }
            if (targetPocket != null && targetPocket.limit > 0L && (targetPocket.spent + amount) > targetPocket.limit) {
                pendingOverbudgetSave = PendingOverbudgetSave(
                    title = title,
                    amount = amount,
                    isExpense = true,
                    categoryType = categoryType,
                    pocketName = pocketName,
                    dateText = dateText,
                    notes = notes,
                    method = method,
                    timestampMillis = timestampMillis,
                    assetId = assetId,
                    receiptImagePath = savedReceiptPath,
                    pocketLimit = targetPocket.limit,
                    projectedSpent = targetPocket.spent + amount
                )
                return
            }
        }
        saveAndNotifyBudget(
            title = title,
            amount = amount,
            txIsExpense = txIsExpense,
            categoryType = categoryType,
            pocketName = pocketName,
            dateText = dateText,
            notes = notes,
            method = method,
            timestampMillis = timestampMillis,
            assetId = assetId,
            receiptImagePath = savedReceiptPath
        )
    }

    // Camera & gallery photo states (0 = Scan Struk tab, 1 = Manual proof attachment)
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var capturedReceiptUri by remember { mutableStateOf<Uri?>(null) }
    var manualProofUri by remember { mutableStateOf<Uri?>(null) }
    var activeCaptureTarget by remember { mutableIntStateOf(0) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            if (activeCaptureTarget == 0) {
                capturedReceiptUri = uri
                if (ocrEngine == 1) {
                    analyzeReceiptWithGemini(uri)
                } else {
                    analyzeReceiptLocally(uri)
                }
            } else {
                manualProofUri = uri
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isEn) "Transaction proof attached" else "Bukti transaksi berhasil dilampirkan"
                    )
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val uri = ImageUtils.createTempReceiptUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (isEn) "Camera permission is required to capture receipts"
                    else "Izin kamera diperlukan untuk memotret struk"
                )
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (activeCaptureTarget == 0) {
                capturedReceiptUri = uri
                if (ocrEngine == 1) {
                    analyzeReceiptWithGemini(uri)
                } else {
                    analyzeReceiptLocally(uri)
                }
            } else {
                manualProofUri = uri
            }
        }
    }

    fun launchSystemCamera(target: Int) {
        activeCaptureTarget = target
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val uri = ImageUtils.createTempReceiptUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchGalleryPicker(target: Int) {
        activeCaptureTarget = target
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val capturedReceiptBitmap = ImageUtils.rememberUriBitmap(capturedReceiptUri)
    val manualProofBitmap = ImageUtils.rememberUriBitmap(manualProofUri)
    val inputColors = sakuInputFieldColors(sakuColors)
    val amountFocusRequester = remember { FocusRequester() }
    val amountTransformation = remember { RupiahDigitsVisualTransformation() }

    SakuAdaptiveMainScaffold(
        selectedTab = 4,
        onTabSelected = { tab ->
            when (tab) {
                0 -> onNavigateToHome()
                1 -> onNavigateToPockets()
                2 -> onNavigateToReports()
                3 -> onNavigateToProfile()
            }
        },
        onFabClick = { /* Already on Tambah */ },
        includeImePadding = true,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 640.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("AddTransactionList"),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Standard SAKU Main-Tab Header: Left Title + Right Reset Pill
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    AutoFitSingleLineText(
                        text = strings.addTransactionTitle,
                        color = sakuColors.title,
                        maxFontSize = 24.sp,
                        minFontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(sakuColors.pillBg)
                            .clickable {
                                val defaultPocket = availablePocketNames.firstOrNull() ?: ""
                                val nowMillis = System.currentTimeMillis()
                                if (modeTab == 0) {
                                    capturedReceiptUri = null
                                    ocrAmount = 0L
                                    ocrMerchant = ""
                                    ocrNotes = ""
                                    ocrPocket = defaultPocket
                                    ocrIncomeDestination = availableIncomeDestinations.firstOrNull() ?: "Kas Likuid"
                                    ocrAssetId = defaultAssetId
                                    ocrTimestampMillis = nowMillis
                                    ocrDate = SakuDateUtils.formatTimestamp(nowMillis, isEn)
                                    ocrCategoryType = CategoryType.FOOD
                                    scanErrorMessage = null
                                    isScanningReceipt = false
                                } else {
                                    isExpense = true
                                    manualAmount = 0L
                                    manualNote = ""
                                    manualPocket = defaultPocket
                                    manualIncomeDestination = availableIncomeDestinations.firstOrNull() ?: "Kas Likuid"
                                    manualAssetId = defaultAssetId
                                    manualProofUri = null
                                    manualTimestampMillis = nowMillis
                                    manualDate = SakuDateUtils.formatTimestamp(nowMillis, isEn)
                                }
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (isEn) "Form reset" else "Formulir direset"
                                    )
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.reset,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = sakuColors.pillText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                }
            }

            // 2. SINGLE Primary Mode Switcher [Pindai Struk | Input Manual]
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(sakuColors.pillBg, RoundedCornerShape(20.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AddModeTabButton(
                            label = strings.scanReceiptTab,
                            iconRes = SakuIcons.ScanOcr,
                            isSelected = modeTab == 0,
                            onClick = { modeTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        AddModeTabButton(
                            label = strings.manualInputTab,
                            iconRes = SakuIcons.Edit,
                            isSelected = modeTab == 1,
                            onClick = { modeTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (modeTab == 0) {
                // ==========================================
                // TAB 0: PINDAI STRUK (Unified Scanner Card)
                // ==========================================

                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        UnifiedReceiptScannerCard(
                            isEn = isEn,
                            ocrEngine = ocrEngine,
                            hasGeminiKey = hasGeminiKey,
                            capturedBitmap = capturedReceiptBitmap,
                            onSelectEngine = { selected ->
                                ocrEngine = selected
                                scanErrorMessage = null
                                capturedReceiptUri?.let { uri ->
                                    if (selected == 1) analyzeReceiptWithGemini(uri)
                                    else analyzeReceiptLocally(uri)
                                }
                            },
                            onSetupApiClick = onNavigateToEditApi,
                            onCameraClick = { launchSystemCamera(target = 0) },
                            onGalleryClick = { launchGalleryPicker(target = 0) }
                        )
                    }
                }

                // OCR Details Form Card
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                                .background(sakuColors.cardBg, RoundedCornerShape(20.dp))
                                .border(1.dp, sakuColors.cardBorder, RoundedCornerShape(20.dp))
                                .padding(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                // Nominal Struk
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (ocrCategoryType == CategoryType.INCOME) {
                                                if (isEn) "Income Amount (Rp)" else "Nominal Pemasukan (Rp)"
                                            } else {
                                                if (isEn) "Expense Amount (Rp)" else "Nominal Pengeluaran (Rp)"
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sakuColors.textDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formatRupiah(ocrAmount),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sakuColors.title,
                                            style = TabularStyle,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = if (ocrAmount > 0L) ocrAmount.toString() else "",
                                    onValueChange = { input ->
                                        ocrAmount = parseSafeAmount(input, ocrAmount)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    visualTransformation = amountTransformation,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    placeholder = {
                                        Text(
                                            text = "0",
                                            fontSize = 13.sp,
                                            color = sakuColors.textMuted
                                        )
                                    },
                                    prefix = {
                                        Text(
                                            text = "Rp ",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sakuColors.textSecondary
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = inputColors
                                )
                            }

                            if (isScanningReceipt) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(sakuColors.trackBg, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = sakuColors.title
                                    )
                                    Text(
                                        text = if (ocrEngine == 1) {
                                            if (isEn) "Extracting receipt details with Gemini AI..." else "Mengekstrak detail struk dengan Gemini AI..."
                                        } else {
                                            if (isEn) "Scanning receipt text offline (ML Kit)..." else "Memindai teks struk secara lokal (ML Kit)..."
                                        },
                                        fontSize = 12.sp,
                                        color = sakuColors.textDark
                                    )
                                }
                            } else if (scanErrorMessage != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(sakuColors.logoutBg, RoundedCornerShape(12.dp))
                                        .border(1.dp, sakuColors.logoutBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = scanErrorMessage.orEmpty(),
                                        fontSize = 12.sp,
                                        color = sakuColors.logoutText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (capturedReceiptUri != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    capturedReceiptUri?.let { uri ->
                                                        if (ocrEngine == 1) analyzeReceiptWithGemini(uri)
                                                        else analyzeReceiptLocally(uri)
                                                    }
                                                }
                                                .padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isEn) "Retry" else "Coba Lagi",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sakuColors.title
                                            )
                                        }
                                    }
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(sakuColors.divider))

                            // Pos Kantong Anggaran atau Tujuan Pemasukan
                            if (ocrCategoryType == CategoryType.INCOME) {
                                PocketSelectorSection(
                                    label = if (isEn) "Deposit to Fund Source:" else "Masuk ke Sumber Dana:",
                                    pockets = availableIncomeDestinations,
                                    selectedPocket = ocrIncomeDestination,
                                    onSelectPocket = { ocrIncomeDestination = it },
                                    localizeName = { strings.localizePocketName(it) }
                                )
                            } else if (availablePocketNames.isNotEmpty()) {
                                PocketSelectorSection(
                                    label = "${strings.selectPocketLabel}:",
                                    pockets = availablePocketNames,
                                    selectedPocket = ocrPocket,
                                    onSelectPocket = { ocrPocket = it },
                                    localizeName = { strings.localizePocketName(it) }
                                )
                            }

                            if (availableAssets.isNotEmpty()) {
                                AssetAccountSelectorSection(
                                    label = if (ocrCategoryType == CategoryType.INCOME) {
                                        if (isEn) "Target Cash / Bank Asset:" else "Masuk ke Akun Aset:"
                                    } else {
                                        if (isEn) "Source Cash / Bank Asset:" else "Sumber Dana Aset:"
                                    },
                                    assets = availableAssets,
                                    selectedAssetId = ocrAssetId,
                                    onSelectAsset = { ocrAssetId = it }
                                )
                            }

                            if (ocrCategoryType == CategoryType.INCOME ||
                                availablePocketNames.isNotEmpty() ||
                                availableAssets.isNotEmpty()
                            ) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(sakuColors.divider))
                            }

                            // Editable Expense Name / Merchant
                            Column {
                                Text(
                                    text = if (isEn) "Expense / Merchant Name" else "Nama Pengeluaran / Merchant",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = ocrMerchant,
                                    onValueChange = { ocrMerchant = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = if (isEn) "e.g. Lunch / Supermarket" else "Contoh: Makan Siang / Supermarket",
                                            fontSize = 13.sp,
                                            color = sakuColors.textMuted
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = inputColors
                                )
                            }

                            // Category Quick Chips with Monoline Icons
                            CategorySelectorRow(
                                isEn = isEn,
                                selectedCategory = ocrCategoryType,
                                onSelectCategory = { ocrCategoryType = it }
                            )

                            // Editable Date & Time
                            Column {
                                Text(
                                    text = strings.transactionDateLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = ocrDate,
                                    onValueChange = { nextDate ->
                                        ocrDate = nextDate
                                        ocrTimestampMillis = SakuDateUtils.parseDateTextToMillis(nextDate, ocrTimestampMillis)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = if (isEn) "e.g. 28 Nov 2026, 14:30" else "Contoh: 28 Nov 2026, 14:30",
                                            fontSize = 13.sp,
                                            color = sakuColors.textMuted
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = inputColors
                                )
                            }

                            // Editable Transaction Notes
                            Column {
                                Text(
                                    text = strings.detailNotes,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = ocrNotes,
                                    onValueChange = { ocrNotes = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    maxLines = 3,
                                    placeholder = {
                                        Text(
                                            text = if (isEn) "Add transaction notes..." else "Tambahkan catatan transaksi...",
                                            fontSize = 13.sp,
                                            color = sakuColors.textMuted
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = inputColors
                                )
                            }
                        }
                        }
                    }
                }

                // CTA Button: Simpan Transaksi Struk
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        PrimarySubmitButton(
                            label = if (isEn) "Save Scanned Receipt" else "Simpan Transaksi Struk",
                            onClick = {
                                if (ocrAmount <= 0L) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (isEn) "Please enter the transaction amount first"
                                            else "Masukkan nominal transaksi terlebih dahulu"
                                        )
                                    }
                                } else {
                                    val isScanExpense = ocrCategoryType != CategoryType.INCOME
                                    val resolvedPocket = if (isScanExpense) ocrPocket else ocrIncomeDestination
                                    val resolvedTitle = ocrMerchant.trim().ifBlank {
                                        if (isScanExpense) {
                                            if (isEn) "Receipt Expense" else "Transaksi Struk"
                                        } else {
                                            if (isEn) "Scanned Income" else "Pemasukan Struk"
                                        }
                                    }
                                    val methodText = if (ocrEngine == 1) {
                                        "Gemini Vision AI"
                                    } else {
                                        if (isEn) "Local OCR (ML Kit)" else "OCR Lokal (ML Kit)"
                                    }
                                    val finalDateText = ocrDate.ifBlank { currentFormattedDateTime(isEn) }
                                    val finalMillis = SakuDateUtils.parseDateTextToMillis(finalDateText, ocrTimestampMillis)
                                    submitTransactionWithOverbudgetCheck(
                                        title = resolvedTitle,
                                        amount = ocrAmount,
                                        txIsExpense = isScanExpense,
                                        categoryType = ocrCategoryType,
                                        pocketName = resolvedPocket,
                                        dateText = finalDateText,
                                        notes = ocrNotes.trim(),
                                        method = methodText,
                                        timestampMillis = finalMillis,
                                        assetId = ocrAssetId,
                                        proofUri = capturedReceiptUri
                                    )
                                }
                            }
                        )
                    }
                }
            } else {
                // ==========================================
                // TAB 1: INPUT MANUAL (Hero-Amount-First Card)
                // ==========================================

                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        ManualAmountHeroCard(
                            isEn = isEn,
                            isExpense = isExpense,
                            amount = manualAmount,
                            expenseLabel = if (isEn) "Out" else "Keluar",
                            incomeLabel = if (isEn) "In" else "Masuk",
                            amountTransformation = amountTransformation,
                            focusRequester = amountFocusRequester,
                            onToggleExpense = { isExpense = it },
                            onAmountInputChange = { input ->
                                manualAmount = parseSafeAmount(input, manualAmount)
                            },
                            onAddDelta = { delta ->
                                manualAmount = (manualAmount + delta).coerceAtMost(MAX_AMOUNT_VALUE)
                            }
                        )
                    }
                }

                // Form Details Card
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                                .background(sakuColors.cardBg, RoundedCornerShape(20.dp))
                                .border(1.dp, sakuColors.cardBorder, RoundedCornerShape(20.dp))
                                .padding(18.dp)
                        ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Contextual Destination / Source Pocket
                            if (isExpense) {
                                if (availablePocketNames.isNotEmpty()) {
                                    PocketSelectorSection(
                                        label = "${strings.selectPocketLabel}:",
                                        pockets = availablePocketNames,
                                        selectedPocket = manualPocket,
                                        onSelectPocket = { manualPocket = it },
                                        localizeName = { strings.localizePocketName(it) }
                                    )
                                }
                            } else {
                                PocketSelectorSection(
                                    label = if (isEn) "Deposit to Fund Source:" else "Masuk ke Sumber Dana:",
                                    pockets = availableIncomeDestinations,
                                    selectedPocket = manualIncomeDestination,
                                    onSelectPocket = { manualIncomeDestination = it },
                                    localizeName = { strings.localizePocketName(it) }
                                )
                            }

                            if (availableAssets.isNotEmpty()) {
                                AssetAccountSelectorSection(
                                    label = if (isExpense) {
                                        if (isEn) "Source Cash / Bank Asset:" else "Sumber Dana Aset:"
                                    } else {
                                        if (isEn) "Target Cash / Bank Asset:" else "Masuk ke Akun Aset:"
                                    },
                                    assets = availableAssets,
                                    selectedAssetId = manualAssetId,
                                    onSelectAsset = { manualAssetId = it }
                                )
                            }

                            if ((isExpense && availablePocketNames.isNotEmpty()) ||
                                !isExpense ||
                                availableAssets.isNotEmpty()
                            ) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(sakuColors.divider))
                            }

                            // Editable Tanggal & Waktu
                            Column {
                                Text(
                                    text = strings.transactionDateLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = manualDate,
                                    onValueChange = { nextDate ->
                                        manualDate = nextDate
                                        manualTimestampMillis = SakuDateUtils.parseDateTextToMillis(nextDate, manualTimestampMillis)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = if (isEn) "e.g. 28 Nov 2026, 18:30" else "Contoh: 28 Nov 2026, 18:30",
                                            fontSize = 13.sp,
                                            color = sakuColors.textMuted
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = inputColors
                                )
                            }

                            // Catatan / Keterangan
                            Column {
                                Text(
                                    text = strings.transactionNotesLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sakuColors.textDark
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = manualNote,
                                    onValueChange = { manualNote = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    maxLines = 3,
                                    placeholder = {
                                        Text(
                                            text = if (isExpense) {
                                                if (isEn) "e.g. Fuel refill & lunch" else "Contoh: Isi bensin atau makan siang"
                                            } else {
                                                if (isEn) "e.g. Salary, bonus, or project fee" else "Contoh: Gaji bulanan atau bonus proyek"
                                            },
                                            fontSize = 13.sp,
                                            color = sakuColors.textMuted
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = inputColors
                                )
                            }

                            // Compact 1-Row Proof Attachment Strip (differentiated from Scan tab)
                            CompactProofAttachmentStrip(
                                isEn = isEn,
                                proofBitmap = manualProofBitmap,
                                onCameraClick = { launchSystemCamera(target = 1) },
                                onGalleryClick = { launchGalleryPicker(target = 1) },
                                onRemoveClick = { manualProofUri = null }
                            )
                        }
                        }
                    }
                }

                // Adaptive CTA Button: Simpan Pengeluaran / Simpan Pemasukan
                item {
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        val submitLabel = if (isExpense) {
                            if (isEn) "Save Expense" else "Simpan Pengeluaran"
                        } else {
                            if (isEn) "Save Income" else "Simpan Pemasukan"
                        }
                        PrimarySubmitButton(
                            label = submitLabel,
                            onClick = {
                                if (manualAmount <= 0L) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (isEn) "Please enter the transaction amount first"
                                            else "Masukkan nominal transaksi terlebih dahulu"
                                        )
                                    }
                                } else {
                                    val targetPocket = if (isExpense) manualPocket else manualIncomeDestination
                                    val catType = resolveManualCategoryType(
                                        isExpense = isExpense,
                                        pocketName = targetPocket,
                                        pockets = pocketsData.pockets
                                    )
                                    val resolvedTitle = manualNote.trim().ifBlank {
                                        if (isExpense) {
                                            if (isEn) "Manual Expense" else "Pengeluaran Manual"
                                        } else {
                                            if (isEn) "Manual Income" else "Pemasukan Manual"
                                        }
                                    }
                                    val finalDateText = manualDate.ifBlank { currentFormattedDateTime(isEn) }
                                    val finalMillis = SakuDateUtils.parseDateTextToMillis(finalDateText, manualTimestampMillis)
                                    submitTransactionWithOverbudgetCheck(
                                        title = resolvedTitle,
                                        amount = manualAmount,
                                        txIsExpense = isExpense,
                                        categoryType = catType,
                                        pocketName = targetPocket,
                                        dateText = finalDateText,
                                        notes = manualNote.trim(),
                                        method = if (isEn) "Manual Input" else "Input Manual",
                                        timestampMillis = finalMillis,
                                        assetId = manualAssetId,
                                        proofUri = manualProofUri
                                    )
                                }
                            }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    pendingOverbudgetSave?.let { pending ->
        AlertDialog(
            onDismissRequest = { pendingOverbudgetSave = null },
            containerColor = sakuColors.surface,
            titleContentColor = sakuColors.textDark,
            textContentColor = sakuColors.textSecondary,
            title = {
                Text(
                    text = if (isEn) "Budget Limit Exceeded" else "Melebihi Batas Anggaran",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val localizedPocket = strings.localizePocketName(pending.pocketName)
                Text(
                    text = if (isEn) {
                        "This transaction pushes \"$localizedPocket\" to ${formatRupiah(pending.projectedSpent)} (limit ${formatRupiah(pending.pocketLimit)}). Save anyway?"
                    } else {
                        "Transaksi ini membuat alokasi \"$localizedPocket\" menjadi ${formatRupiah(pending.projectedSpent)} dari batas ${formatRupiah(pending.pocketLimit)}. Lanjutkan simpan?"
                    },
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingOverbudgetSave = null
                        saveAndNotifyBudget(
                            title = pending.title,
                            amount = pending.amount,
                            txIsExpense = pending.isExpense,
                            categoryType = pending.categoryType,
                            pocketName = pending.pocketName,
                            dateText = pending.dateText,
                            notes = pending.notes,
                            method = pending.method,
                            timestampMillis = pending.timestampMillis,
                            assetId = pending.assetId,
                            receiptImagePath = pending.receiptImagePath
                        )
                    }
                ) {
                    Text(
                        text = if (isEn) "Continue & Save" else "Lanjutkan Simpan",
                        color = SakuExpenseRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOverbudgetSave = null }) {
                    Text(
                        text = strings.cancel,
                        color = sakuColors.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun sakuInputFieldColors(sakuColors: SakuColorScheme) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = sakuColors.inputBg,
    unfocusedContainerColor = sakuColors.inputBg,
    focusedBorderColor = sakuColors.title,
    unfocusedBorderColor = sakuColors.inputBorder,
    focusedTextColor = sakuColors.textDark,
    unfocusedTextColor = sakuColors.textDark
)

@Composable
private fun AddModeTabButton(
    label: String,
    @DrawableRes iconRes: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    val contentColor = if (isSelected) sakuColors.chipActiveText else sakuColors.pillText
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) sakuColors.chipActiveBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UnifiedReceiptScannerCard(
    isEn: Boolean,
    ocrEngine: Int,
    hasGeminiKey: Boolean,
    capturedBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    onSelectEngine: (Int) -> Unit,
    onSetupApiClick: () -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.surface, RoundedCornerShape(20.dp))
            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Card Header with Compact Inline Engine Pill (replaces second full-width tab bar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoFitSingleLineText(
                    text = if (isEn) "Receipt Photo" else "Foto Struk",
                    color = sakuColors.textDark,
                    maxFontSize = 14.sp,
                    minFontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .background(sakuColors.trackBg, CircleShape)
                        .border(1.dp, sakuColors.border, CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactInlinePillOption(
                        label = if (isEn) "Local" else "Lokal",
                        iconRes = SakuIcons.Flash,
                        isSelected = ocrEngine == 0,
                        selectedBg = sakuColors.surface,
                        selectedBorder = sakuColors.title,
                        selectedText = sakuColors.textDark,
                        selectedIconTint = sakuColors.secondary,
                        unselectedText = sakuColors.textSecondary,
                        onClick = { onSelectEngine(0) }
                    )
                    CompactInlinePillOption(
                        label = "Gemini",
                        iconRes = SakuIcons.AiGemini,
                        isSelected = ocrEngine == 1,
                        selectedBg = sakuColors.surface,
                        selectedBorder = sakuColors.title,
                        selectedText = sakuColors.textDark,
                        selectedIconTint = sakuColors.secondary,
                        unselectedText = sakuColors.textSecondary,
                        onClick = { onSelectEngine(1) }
                    )
                }
            }

            // Contextual Engine Status Strip
            if (ocrEngine == 1 && !hasGeminiKey) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sakuColors.surfaceVariant, RoundedCornerShape(12.dp))
                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) "Gemini API Key not set yet" else "Gemini API Key belum diatur",
                        fontSize = 12.sp,
                        color = sakuColors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onSetupApiClick)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isEn) "Set API ›" else "Atur API ›",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title
                        )
                    }
                }
            } else {
                Text(
                    text = when {
                        ocrEngine == 1 -> if (isEn) {
                            "Gemini Vision AI will extract total, merchant, and date automatically."
                        } else {
                            "Gemini Vision AI akan mengekstrak nominal, merchant, dan tanggal otomatis."
                        }
                        else -> if (isEn) {
                            "Local mode (ML Kit): scan a receipt offline or fill details quickly below."
                        } else {
                            "Mode lokal (ML Kit): pindai struk secara offline tanpa internet."
                        }
                    },
                    fontSize = 12.sp,
                    color = sakuColors.textSecondary,
                    lineHeight = 17.sp
                )
            }

            if (capturedBitmap != null) {
                Image(
                    bitmap = capturedBitmap,
                    contentDescription = if (isEn) "Captured receipt" else "Foto struk",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                )
                // Asymmetric retake actions: Primary Camera dominant, Secondary Gallery lighter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryCameraActionButton(
                        label = if (isEn) "Retake Photo" else "Foto Ulang",
                        onClick = onCameraClick,
                        modifier = Modifier.weight(1.35f)
                    )
                    SecondaryGalleryActionButton(
                        label = if (isEn) "Gallery" else "Galeri",
                        onClick = onGalleryClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                // Dashed Viewfinder Zone matching SAKU Bento tile style
                val dashedColor = if (sakuColors.isDark) Color(0xFF2B624E) else Color(0xFFC9C4B4)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(sakuColors.surfaceVariant)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val strokeWidth = 1.25.dp.toPx()
                        val inset = strokeWidth / 2f
                        drawRoundRect(
                            color = dashedColor,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - strokeWidth, size.height - strokeWidth),
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = Stroke(
                                width = strokeWidth,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(sakuColors.pillBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.ScanOcr),
                                contentDescription = null,
                                tint = sakuColors.pillText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = if (isEn) "Scan or Upload Receipt" else "Pindai atau Unggah Struk",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.textDark,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isEn) {
                                "Point camera at receipt or import from your gallery."
                            } else {
                                "Bidik struk belanja dengan kamera utama atau impor dari galeri."
                            },
                            fontSize = 12.sp,
                            color = sakuColors.textSecondary,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // Clear CTA Hierarchy: Full Primary Camera + Outlined Secondary Gallery
                        PrimaryCameraActionButton(
                            label = if (isEn) "Open Camera" else "Buka Kamera",
                            onClick = onCameraClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryGalleryActionButton(
                            label = if (isEn) "Choose from Gallery" else "Pilih Galeri",
                            onClick = onGalleryClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualAmountHeroCard(
    isEn: Boolean,
    isExpense: Boolean,
    amount: Long,
    expenseLabel: String,
    incomeLabel: String,
    amountTransformation: VisualTransformation,
    focusRequester: FocusRequester,
    onToggleExpense: (Boolean) -> Unit,
    onAmountInputChange: (String) -> Unit,
    onAddDelta: (Long) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val expenseBg = if (sakuColors.isDark) sakuColors.logoutBg else SakuExpenseTag
    val expenseBorder = if (sakuColors.isDark) sakuColors.logoutBorder else Color(0xFFFECDD3)
    val expenseContent = if (sakuColors.isDark) sakuColors.logoutText else SakuExpenseRed
    val incomeBg = sakuColors.pillBg
    val incomeBorder = if (sakuColors.isDark) SakuEmerald else Color(0xFFA7F3D0)
    val incomeContent = if (sakuColors.isDark) SakuEmeraldLight else SakuIncomeGreen

    val activeBorder = if (isExpense) expenseBorder else incomeBorder
    val amountAccent = if (amount == 0L) sakuColors.textDark else if (isExpense) expenseContent else incomeContent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
            .background(sakuColors.cardBg, RoundedCornerShape(20.dp))
            .border(1.dp, activeBorder, RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Card Header: Contextual Label + Compact Inline Flow Polarity Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AutoFitSingleLineText(
                    text = if (isEn) "Amount" else "Nominal",
                    color = sakuColors.textSecondary,
                    maxFontSize = 14.sp,
                    minFontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .background(sakuColors.trackBg, CircleShape)
                        .border(1.dp, sakuColors.border, CircleShape)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactInlinePillOption(
                        label = expenseLabel,
                        iconRes = SakuIcons.LinkExt,
                        isSelected = isExpense,
                        selectedBg = expenseBg,
                        selectedBorder = expenseBorder,
                        selectedText = expenseContent,
                        selectedIconTint = expenseContent,
                        unselectedText = sakuColors.textSecondary,
                        onClick = { onToggleExpense(true) }
                    )
                    CompactInlinePillOption(
                        label = incomeLabel,
                        iconRes = SakuIcons.ArrowInflow,
                        isSelected = !isExpense,
                        selectedBg = incomeBg,
                        selectedBorder = incomeBorder,
                        selectedText = incomeContent,
                        selectedIconTint = incomeContent,
                        unselectedText = sakuColors.textSecondary,
                        onClick = { onToggleExpense(false) }
                    )
                }
            }

            // Single Unified Hero Amount Input (eliminates duplicate Rp 0 display)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.trackBg)
                    .border(1.dp, sakuColors.inputBorder, RoundedCornerShape(14.dp))
                    .semantics { contentDescription = formatRupiah(amount) }
                    .clickable { focusRequester.requestFocus() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        amount == 0L -> "Rp "
                        isExpense -> "-Rp "
                        else -> "+Rp "
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = amountAccent,
                    style = TabularStyle
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (amount == 0L) {
                        Text(
                            text = "0",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.textMuted,
                            style = TabularStyle
                        )
                    }
                    BasicTextField(
                        value = if (amount > 0L) amount.toString() else "",
                        onValueChange = onAmountInputChange,
                        singleLine = true,
                        visualTransformation = amountTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TabularStyle.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = amountAccent
                        ),
                        cursorBrush = SolidColor(sakuColors.title),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
            }

            QuickAmountChips(
                isEn = isEn,
                onAddDelta = onAddDelta
            )
        }
    }
}

@Composable
private fun CompactProofAttachmentStrip(
    isEn: Boolean,
    proofBitmap: androidx.compose.ui.graphics.ImageBitmap?,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    if (proofBitmap != null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "Transaction Proof (Optional)" else "Bukti Transaksi (Opsional)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onRemoveClick)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEn) "Remove" else "Hapus",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.logoutText
                    )
                }
            }
            Image(
                bitmap = proofBitmap,
                contentDescription = if (isEn) "Transaction proof" else "Bukti transaksi",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimaryCameraActionButton(
                    label = if (isEn) "Take Photo" else "Ambil Foto",
                    onClick = onCameraClick,
                    modifier = Modifier.weight(1.25f)
                )
                SecondaryGalleryActionButton(
                    label = if (isEn) "Gallery" else "Galeri",
                    onClick = onGalleryClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(sakuColors.surfaceVariant, RoundedCornerShape(14.dp))
                .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEn) "Transaction Proof" else "Bukti Transaksi",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark
                )
                Text(
                    text = if (isEn) "Optional • Camera or gallery" else "Opsional • Kamera atau galeri",
                    fontSize = 12.sp,
                    color = sakuColors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(sakuColors.pillBg)
                        .clickable(onClick = onCameraClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.Camera),
                        contentDescription = if (isEn) "Take Photo" else "Ambil Foto",
                        tint = sakuColors.pillText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(sakuColors.surface)
                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onGalleryClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.Gallery),
                        contentDescription = if (isEn) "Gallery" else "Galeri",
                        tint = sakuColors.textDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactInlinePillOption(
    label: String,
    @DrawableRes iconRes: Int,
    isSelected: Boolean,
    selectedBg: Color,
    selectedBorder: Color,
    selectedText: Color,
    selectedIconTint: Color,
    unselectedText: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .background(if (isSelected) selectedBg else Color.Transparent)
            .border(
                width = if (isSelected) 1.dp else 0.dp,
                color = if (isSelected) selectedBorder else Color.Transparent,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = if (isSelected) selectedIconTint else unselectedText,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) selectedText else unselectedText,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun PrimaryCameraActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(sakuColors.chipActiveBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = SakuIcons.Camera),
            contentDescription = null,
            tint = sakuColors.chipActiveText,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = sakuColors.chipActiveText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SecondaryGalleryActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(sakuColors.surface)
            .border(1.dp, sakuColors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = SakuIcons.Gallery),
            contentDescription = null,
            tint = sakuColors.textDark,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = sakuColors.textDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategorySelectorRow(
    isEn: Boolean,
    selectedCategory: CategoryType,
    onSelectCategory: (CategoryType) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val categoryOptions = listOf(
        CategoryType.FOOD to (if (isEn) "Food" else "Makan"),
        CategoryType.TRANSPORT to "Transport",
        CategoryType.ENTERTAINMENT to (if (isEn) "Leisure" else "Hiburan"),
        CategoryType.GENERAL to (if (isEn) "General" else "Umum"),
        CategoryType.INCOME to (if (isEn) "Income" else "Pemasukan")
    )
    Column {
        Text(
            text = if (isEn) "Category" else "Kategori",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = sakuColors.textDark
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categoryOptions.forEach { (catType, catLabel) ->
                val isSelected = selectedCategory == catType
                val contentColor = if (isSelected) sakuColors.chipActiveText else sakuColors.textDark
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) sakuColors.chipActiveBg else sakuColors.trackBg)
                        .border(
                            1.dp,
                            if (isSelected) sakuColors.title else sakuColors.border,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectCategory(catType) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.forCategoryType(catType)),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = catLabel,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAmountChips(
    isEn: Boolean,
    onAddDelta: (Long) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    val chips = listOf(
        Pair(if (isEn) "+10k" else "+10rb", 10000L),
        Pair(if (isEn) "+50k" else "+50rb", 50000L),
        Pair(if (isEn) "+100k" else "+100rb", 100000L),
        Pair(if (isEn) "+500k" else "+500rb", 500000L)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEach { (label, value) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(sakuColors.trackBg)
                    .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                    .clickable { onAddDelta(value) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textDark,
                    style = TabularStyle
                )
            }
        }
    }
}

@Composable
private fun PrimarySubmitButton(
    label: String,
    onClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = sakuColors.cardShadow)
            .clip(RoundedCornerShape(16.dp))
            .background(sakuColors.chipActiveBg)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.chipActiveText
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                painter = painterResource(id = SakuIcons.Check),
                contentDescription = null,
                tint = sakuColors.chipActiveText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PocketSelectorSection(
    label: String,
    pockets: List<String>,
    selectedPocket: String,
    onSelectPocket: (String) -> Unit,
    localizeName: (String) -> String
) {
    val sakuColors = LocalSakuColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = sakuColors.textDark
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pockets.forEach { pkt ->
                val isSelected = selectedPocket == pkt
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) sakuColors.chipActiveBg else sakuColors.chipInactiveBg)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) sakuColors.title else sakuColors.border,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectPocket(pkt) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isSelected) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Check),
                            contentDescription = null,
                            tint = sakuColors.chipActiveText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = localizeName(pkt),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) sakuColors.chipActiveText else sakuColors.chipInactiveText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetAccountSelectorSection(
    label: String,
    assets: List<AssetItem>,
    selectedAssetId: String,
    onSelectAsset: (String) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = sakuColors.textDark
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            assets.forEach { asset ->
                val isSelected = selectedAssetId == asset.id
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) sakuColors.pillBg else sakuColors.trackBg)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) sakuColors.title else sakuColors.border,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectAsset(asset.id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = SakuIcons.forAssetClass(asset.assetClass)),
                        contentDescription = null,
                        tint = if (isSelected) sakuColors.pillText else sakuColors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${asset.name} (${formatRupiah(asset.amount)})",
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) sakuColors.pillText else sakuColors.textDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun AddTransactionBottomBar(
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit
) {
    SakuBottomNavigation(
        selectedTab = 4,
        onTabSelected = onTabSelected,
        onFabClick = onFabClick
    )
}

@Preview(name = "Page Tambah - Pindai Struk Light", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun AddTransactionScanPreview() {
    SAKUTheme {
        AddTransactionScreen(initialTab = 0)
    }
}

@Preview(
    name = "Page Tambah - Pindai Struk Dark",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun AddTransactionScanDarkPreview() {
    SAKUTheme(darkTheme = true) {
        AddTransactionScreen(initialTab = 0)
    }
}

@Preview(name = "Page Tambah - Input Manual Light", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun AddTransactionManualPreview() {
    SAKUTheme {
        AddTransactionScreen(initialTab = 1)
    }
}

@Preview(
    name = "Page Tambah - Input Manual Dark",
    showBackground = true,
    device = Devices.PIXEL_7,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun AddTransactionManualDarkPreview() {
    SAKUTheme(darkTheme = true) {
        AddTransactionScreen(initialTab = 1)
    }
}
