package com.saku.app.ui.scanner

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.saku.app.data.AssetItem
import com.saku.app.data.CategoryType
import com.saku.app.data.ExpenseSourceMode
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizeCategory
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.scanner.FieldExtractionStatus
import com.saku.app.data.scanner.FieldValueOrigin
import com.saku.app.data.scanner.PaymentMethodOption
import com.saku.app.data.scanner.ReceiptData
import com.saku.app.data.scanner.ReceiptItem
import com.saku.app.data.scanner.ScannerMode
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.LocalSakuColors
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.transaction.PrimarySubmitButton
import com.saku.app.ui.transaction.RupiahDigitsVisualTransformation
import com.saku.app.ui.transaction.TransactionSourceSelectorSection
import com.saku.app.ui.transaction.parseSafeAmount
import com.saku.app.ui.transaction.sakuInputFieldColors

private val ScannerTabularStyle = TextStyle(fontFeatureSettings = "tnum")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReceiptResultScreen(
    isEn: Boolean,
    receiptData: ReceiptData,
    selectedPocket: String,
    selectedIncomeDestination: String,
    selectedAssetId: String,
    additionalNotes: String,
    availablePocketNames: List<String>,
    availableIncomeDestinations: List<String>,
    availableAssets: List<AssetItem>,
    capturedBitmap: ImageBitmap?,
    snackbarHostState: SnackbarHostState,
    onReceiptDataChange: (ReceiptData) -> Unit,
    onPocketChange: (String) -> Unit,
    onIncomeDestinationChange: (String) -> Unit,
    onAssetChange: (String) -> Unit,
    onAdditionalNotesChange: (String) -> Unit,
    onBackToScan: () -> Unit,
    onZoomReceiptClick: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier,
    expenseSourceMode: ExpenseSourceMode = ExpenseSourceMode.POCKET,
    onExpenseSourceModeChange: (ExpenseSourceMode) -> Unit = {},
    pocketDetails: List<PocketDetailItem> = emptyList()
) {
    val sakuColors = LocalSakuColors.current
    val strings = LocalAppStrings.current
    val inputColors = sakuInputFieldColors(sakuColors)
    val amountTransformation = remember { RupiahDigitsVisualTransformation() }

    val isGeminiMode = receiptData.metadata.source == ScannerMode.GEMINI_AI
    val isExpense = receiptData.transactionInfo.isExpense
    val breakdown = receiptData.paymentBreakdown

    var showCategoryMenu by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ReceiptItem?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var isPaymentBreakdownExpanded by remember(receiptData.metadata.source) {
        mutableStateOf(
            isGeminiMode && (
                (breakdown.discount ?: 0L) > 0L ||
                    (breakdown.tax ?: 0L) > 0L ||
                    (breakdown.additionalFee ?: 0L) > 0L
                )
        )
    }

    BackHandler(onBack = onBackToScan)

    SakuAdaptiveFormScaffold(
        includeImePadding = true,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 640.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Clean Top Bar (No OCR Lokal badge)
            AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(2.dp, CircleShape, spotColor = sakuColors.cardShadow)
                            .clip(CircleShape)
                            .background(sakuColors.surface)
                            .border(1.dp, sakuColors.border, CircleShape)
                            .clickable(onClick = onBackToScan),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Back),
                            contentDescription = strings.back,
                            tint = sakuColors.title,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = if (isEn) "Scan Result" else "Hasil Pindai Struk",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    )

                    if (capturedBitmap != null) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .background(sakuColors.pillBg)
                                .clickable(onClick = onZoomReceiptClick)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isEn) "View Photo" else "Lihat Struk",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = sakuColors.pillText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(44.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("ScanResultList"),
                contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // CARD 1: INFORMASI TRANSAKSI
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
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEn) "Transaction Info" else "Informasi Transaksi",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sakuColors.title
                                    )
                                    // Single status badge aligned with Informasi Transaksi header
                                    if (receiptData.metadata.overallStatus == FieldExtractionStatus.READ_SUCCESS) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(sakuColors.pillBg)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (isEn) "Read successfully" else "Berhasil dibaca",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sakuColors.pillText
                                            )
                                        }
                                    }
                                }

                                // Nama transaksi
                                Column {
                                    FieldLabel(if (isEn) "Transaction name" else "Nama transaksi")
                                    Spacer(modifier = Modifier.height(5.dp))
                                    OutlinedTextField(
                                        value = receiptData.transactionInfo.title,
                                        onValueChange = { nextTitle ->
                                            onReceiptDataChange(
                                                receiptData.copy(
                                                    transactionInfo = receiptData.transactionInfo.copy(title = nextTitle)
                                                )
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        placeholder = {
                                            Text(
                                                text = if (isEn) "e.g. Monthly groceries" else "Contoh: Belanja bulanan",
                                                fontSize = 13.sp,
                                                color = sakuColors.textMuted
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = inputColors
                                    )
                                }

                                // Jenis (Pengeluaran/Pemasukan) & Kategori
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        FieldLabel(if (isEn) "Type" else "Jenis")
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .background(sakuColors.trackBg, RoundedCornerShape(12.dp))
                                                .border(1.dp, sakuColors.inputBorder, RoundedCornerShape(12.dp))
                                                .padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            TypeToggleOption(
                                                label = if (isEn) "Out" else "Keluar",
                                                isSelected = isExpense,
                                                onClick = {
                                                    val nextCat = if (receiptData.transactionInfo.categoryType == CategoryType.INCOME) {
                                                        null
                                                    } else {
                                                        receiptData.transactionInfo.categoryType
                                                    }
                                                    onReceiptDataChange(
                                                        receiptData.copy(
                                                            transactionInfo = receiptData.transactionInfo.copy(
                                                                isExpense = true,
                                                                categoryType = nextCat
                                                            )
                                                        )
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            TypeToggleOption(
                                                label = if (isEn) "In" else "Masuk",
                                                isSelected = !isExpense,
                                                onClick = {
                                                    onReceiptDataChange(
                                                        receiptData.copy(
                                                            transactionInfo = receiptData.transactionInfo.copy(
                                                                isExpense = false,
                                                                categoryType = CategoryType.INCOME
                                                            )
                                                        )
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        FieldLabel(if (isEn) "Category" else "Kategori")
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            val currentCat = receiptData.transactionInfo.categoryType
                                            val catDisplay = currentCat?.let { strings.localizeCategory(it) }
                                                ?: if (isEn) "Select category" else "Pilih kategori"
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(sakuColors.inputBg)
                                                    .border(1.dp, sakuColors.inputBorder, RoundedCornerShape(12.dp))
                                                    .clickable { showCategoryMenu = true }
                                                    .padding(horizontal = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = catDisplay,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (currentCat != null) FontWeight.Medium else FontWeight.Normal,
                                                    color = if (currentCat != null) sakuColors.textDark else sakuColors.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    painter = painterResource(id = SakuIcons.ChevronRight),
                                                    contentDescription = null,
                                                    tint = sakuColors.textSecondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = showCategoryMenu,
                                                onDismissRequest = { showCategoryMenu = false },
                                                containerColor = sakuColors.surface
                                            ) {
                                                val options = if (isExpense) {
                                                    listOf(
                                                        CategoryType.FOOD,
                                                        CategoryType.TRANSPORT,
                                                        CategoryType.ENTERTAINMENT,
                                                        CategoryType.GENERAL
                                                    )
                                                } else {
                                                    listOf(CategoryType.INCOME)
                                                }
                                                options.forEach { option ->
                                                    DropdownMenuItem(
                                                        text = {
                                                            Text(
                                                                text = strings.localizeCategory(option),
                                                                fontSize = 13.sp,
                                                                color = sakuColors.textDark
                                                            )
                                                        },
                                                        onClick = {
                                                            showCategoryMenu = false
                                                            onReceiptDataChange(
                                                                receiptData.copy(
                                                                    transactionInfo = receiptData.transactionInfo.copy(
                                                                        categoryType = option
                                                                    )
                                                                )
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Nama toko
                                Column {
                                    FieldLabel(
                                        if (isExpense) {
                                            if (isEn) "Store / Merchant name" else "Nama toko"
                                        } else {
                                            if (isEn) "Source / Sender" else "Sumber / Pengirim"
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    OutlinedTextField(
                                        value = receiptData.storeInfo.storeName,
                                        onValueChange = { nextStore ->
                                            onReceiptDataChange(
                                                receiptData.copy(
                                                    storeInfo = receiptData.storeInfo.copy(storeName = nextStore)
                                                )
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        placeholder = {
                                            Text(
                                                text = if (isEn) "Store name" else "Contoh: Indomaret",
                                                fontSize = 13.sp,
                                                color = sakuColors.textMuted
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = inputColors
                                    )
                                }

                                // Tanggal & Waktu DIPISAH
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        FieldLabel(if (isEn) "Date" else "Tanggal")
                                        Spacer(modifier = Modifier.height(5.dp))
                                        OutlinedTextField(
                                            value = receiptData.transactionInfo.dateText,
                                            onValueChange = { nextDate ->
                                                onReceiptDataChange(
                                                    receiptData.copy(
                                                        transactionInfo = receiptData.transactionInfo.copy(dateText = nextDate)
                                                    )
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            placeholder = {
                                                Text(
                                                    text = "dd/MM/yyyy",
                                                    fontSize = 13.sp,
                                                    color = sakuColors.textMuted
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = inputColors
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        FieldLabel(if (isEn) "Time" else "Waktu")
                                        Spacer(modifier = Modifier.height(5.dp))
                                        OutlinedTextField(
                                            value = receiptData.transactionInfo.timeText,
                                            onValueChange = { nextTime ->
                                                onReceiptDataChange(
                                                    receiptData.copy(
                                                        transactionInfo = receiptData.transactionInfo.copy(timeText = nextTime)
                                                    )
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true,
                                            placeholder = {
                                                Text(
                                                    text = "HH:mm",
                                                    fontSize = 13.sp,
                                                    color = sakuColors.textMuted
                                                )
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = inputColors
                                        )
                                    }
                                }

                                // Total pembayaran
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FieldLabel(if (isEn) "Total amount" else "Total pembayaran")
                                        if (isGeminiMode &&
                                            receiptData.items.isNotEmpty() &&
                                            receiptData.validation.discrepancyAmount > 0L
                                        ) {
                                            Text(
                                                text = if (isEn) {
                                                    "Match items (${formatRupiah(receiptData.validation.calculatedTotal)})"
                                                } else {
                                                    "Samakan (${formatRupiah(receiptData.validation.calculatedTotal)})"
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sakuColors.title,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        onReceiptDataChange(
                                                            receiptData.copy(
                                                                paymentBreakdown = breakdown.copy(
                                                                    totalAmount = receiptData.validation.calculatedTotal
                                                                )
                                                            ).recomputeValidation()
                                                        )
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    OutlinedTextField(
                                        value = if (breakdown.totalAmount > 0L) breakdown.totalAmount.toString() else "",
                                        onValueChange = { input ->
                                            val nextTotal = parseSafeAmount(input, breakdown.totalAmount)
                                            onReceiptDataChange(
                                                receiptData.copy(
                                                    paymentBreakdown = breakdown.copy(totalAmount = nextTotal)
                                                ).recomputeValidation()
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        visualTransformation = amountTransformation,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        placeholder = {
                                            Text(
                                                text = "0",
                                                fontSize = 14.sp,
                                                color = sakuColors.textMuted
                                            )
                                        },
                                        prefix = {
                                            Text(
                                                text = "Rp ",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sakuColors.textSecondary
                                            )
                                        },
                                        textStyle = ScannerTabularStyle.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = inputColors
                                    )
                                }
                            }
                        }
                    }
                }

                // CARD 2: RINCIAN BARANG (ONLY FOR GEMINI AI)
                if (isGeminiMode) {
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
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isEn) "Itemized Details" else "Rincian Barang",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sakuColors.title
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(sakuColors.pillBg)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (isEn) "${receiptData.items.size} Items" else "${receiptData.items.size} Barang",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sakuColors.pillText
                                            )
                                        }
                                    }

                                    if (receiptData.items.isEmpty()) {
                                        Text(
                                            text = if (isEn) {
                                                "No items yet. Tap Add Item below."
                                            } else {
                                                "Belum ada rincian barang. Ketuk + Tambah Barang."
                                            },
                                            fontSize = 12.sp,
                                            color = sakuColors.textSecondary
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            receiptData.items.forEachIndexed { idx, item ->
                                                ReceiptItemRow(
                                                    item = item,
                                                    onEditClick = { editingItem = item },
                                                    onDeleteClick = {
                                                        val updated = receiptData.items.filterNot { it.id == item.id }
                                                        onReceiptDataChange(
                                                            receiptData.copy(items = updated).recomputeValidation()
                                                        )
                                                    }
                                                )
                                                if (idx < receiptData.items.lastIndex) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(1.dp)
                                                            .background(sakuColors.divider)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(sakuColors.trackBg)
                                            .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                            .clickable { showAddItemDialog = true }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (isEn) "+ Add Item" else "+ Tambah Barang",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = sakuColors.title
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // CARD 3: PEMBAYARAN & KANTONG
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
                                Text(
                                    text = if (isEn) "Payment & Pocket" else "Pembayaran",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.title
                                )

                                // Progressive Disclosure Breakdown (ONLY FOR GEMINI AI)
                                if (isGeminiMode) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(sakuColors.trackBg)
                                                .clickable { isPaymentBreakdownExpanded = !isPaymentBreakdownExpanded }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isEn) {
                                                    "Payment breakdown (Subtotal, Discount, Tax)"
                                                } else {
                                                    "Rincian pembayaran (Subtotal, Diskon, Pajak)"
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = sakuColors.textDark
                                            )
                                            Text(
                                                text = if (isPaymentBreakdownExpanded) "⌃" else "⌄",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = sakuColors.title
                                            )
                                        }

                                        AnimatedVisibility(visible = isPaymentBreakdownExpanded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    AmountMiniField(
                                                        label = "Subtotal",
                                                        value = breakdown.subtotal ?: 0L,
                                                        transformation = amountTransformation,
                                                        inputColors = inputColors,
                                                        onValueChange = { next ->
                                                            onReceiptDataChange(
                                                                receiptData.copy(
                                                                    paymentBreakdown = breakdown.copy(subtotal = next)
                                                                ).recomputeValidation()
                                                            )
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    AmountMiniField(
                                                        label = if (isEn) "Discount" else "Diskon",
                                                        value = breakdown.discount ?: 0L,
                                                        transformation = amountTransformation,
                                                        inputColors = inputColors,
                                                        onValueChange = { next ->
                                                            onReceiptDataChange(
                                                                receiptData.copy(
                                                                    paymentBreakdown = breakdown.copy(discount = next)
                                                                ).recomputeValidation()
                                                            )
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    AmountMiniField(
                                                        label = if (isEn) "Tax" else "Pajak",
                                                        value = breakdown.tax ?: 0L,
                                                        transformation = amountTransformation,
                                                        inputColors = inputColors,
                                                        onValueChange = { next ->
                                                            onReceiptDataChange(
                                                                receiptData.copy(
                                                                    paymentBreakdown = breakdown.copy(tax = next)
                                                                ).recomputeValidation()
                                                            )
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    AmountMiniField(
                                                        label = if (isEn) "Extra Fee" else "Biaya tambahan",
                                                        value = breakdown.additionalFee ?: 0L,
                                                        transformation = amountTransformation,
                                                        inputColors = inputColors,
                                                        onValueChange = { next ->
                                                            onReceiptDataChange(
                                                                receiptData.copy(
                                                                    paymentBreakdown = breakdown.copy(additionalFee = next)
                                                                ).recomputeValidation()
                                                            )
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Metode Pembayaran (Unselected if unread; never forced)
                                Column {
                                    FieldLabel(if (isEn) "Payment method" else "Metode pembayaran")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PaymentMethodOption.entries.forEach { method ->
                                            val isSelected = breakdown.paymentMethod == method
                                            Box(
                                                modifier = Modifier
                                                    .heightIn(min = 44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (isSelected) sakuColors.chipActiveBg else sakuColors.trackBg
                                                    )
                                                    .border(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) sakuColors.title else sakuColors.border,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable {
                                                        val nextMethod = if (isSelected) null else method
                                                        onReceiptDataChange(
                                                            receiptData.copy(
                                                                paymentBreakdown = breakdown.copy(paymentMethod = nextMethod)
                                                            )
                                                        )
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = method.label,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) sakuColors.chipActiveText else sakuColors.textDark
                                                )
                                            }
                                        }
                                    }
                                }

                                // Sumber Dana (Kantong vs Langsung Aset / Masuk Aset)
                                TransactionSourceSelectorSection(
                                    isEn = isEn,
                                    isExpense = isExpense,
                                    expenseSourceMode = expenseSourceMode,
                                    onExpenseSourceModeChange = onExpenseSourceModeChange,
                                    availablePocketNames = availablePocketNames,
                                    pocketDetails = pocketDetails,
                                    selectedPocket = selectedPocket,
                                    onSelectPocket = onPocketChange,
                                    availableAssets = availableAssets,
                                    selectedAssetId = selectedAssetId,
                                    onSelectAsset = onAssetChange
                                )

                                // Catatan (opsional)
                                Column {
                                    FieldLabel(
                                        if (isEn) "Notes (optional)" else "Catatan (opsional)"
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    OutlinedTextField(
                                        value = additionalNotes,
                                        onValueChange = onAdditionalNotesChange,
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2,
                                        maxLines = 3,
                                        placeholder = {
                                            Text(
                                                text = if (isEn) {
                                                    "Add extra notes..."
                                                } else {
                                                    "Tambahkan catatan tambahan..."
                                                },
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

                // CARD 4: FOTO STRUK LAMPIRAN
                if (capturedBitmap != null) {
                    item {
                        AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(2.dp, RoundedCornerShape(18.dp), spotColor = sakuColors.cardShadow)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(sakuColors.cardBg)
                                    .border(1.dp, sakuColors.cardBorder, RoundedCornerShape(18.dp))
                                    .clickable(onClick = onZoomReceiptClick)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    bitmap = capturedBitmap,
                                    contentDescription = if (isEn) "Receipt attachment" else "Foto struk terlampir",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, sakuColors.border, RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEn) "Receipt Photo" else "Foto Struk",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = sakuColors.textDark
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Attached • Tap to zoom"
                                        } else {
                                            "Foto struk terlampir • Ketuk untuk zoom"
                                        },
                                        fontSize = 12.sp,
                                        color = sakuColors.textSecondary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(SakuEmerald),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Check),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Bottom CTA
            Surface(
                color = sakuColors.surface,
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(sakuColors.border))
                    AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(sakuColors.trackBg)
                                    .border(1.dp, sakuColors.border, RoundedCornerShape(16.dp))
                                    .clickable(onClick = onBackToScan)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isEn) "Rescan" else "Pindai Ulang",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.textDark,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                PrimarySubmitButton(
                                    label = if (isEn) "Save Transaction" else "Simpan Transaksi",
                                    onClick = onSaveClick
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddItemDialog || editingItem != null) {
        ReceiptItemEditorDialog(
            isEn = isEn,
            initialItem = editingItem,
            amountTransformation = amountTransformation,
            inputColors = inputColors,
            onDismiss = {
                showAddItemDialog = false
                editingItem = null
            },
            onConfirm = { savedItem ->
                val nextItems = if (editingItem != null) {
                    receiptData.items.map { if (it.id == savedItem.id) savedItem else it }
                } else {
                    receiptData.items + savedItem
                }
                onReceiptDataChange(
                    receiptData.copy(items = nextItems).recomputeValidation()
                )
                showAddItemDialog = false
                editingItem = null
            }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    val sakuColors = LocalSakuColors.current
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = sakuColors.textSecondary
    )
}

@Composable
private fun TypeToggleOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sakuColors = LocalSakuColors.current
    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (isSelected) sakuColors.chipActiveBg else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) sakuColors.chipActiveText else sakuColors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ReceiptItemRow(
    item: ReceiptItem,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val sakuColors = LocalSakuColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.textDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val metaText = buildString {
                append("${item.quantity} × ${formatRupiah(item.unitPrice)}")
                if (item.itemCategory.isNotBlank()) {
                    append(" • ${item.itemCategory}")
                }
            }
            Text(
                text = metaText,
                fontSize = 12.sp,
                color = sakuColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = formatRupiah(item.subtotal),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.textDark,
                style = ScannerTabularStyle
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onEditClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.Edit),
                    contentDescription = "Edit ${item.name}",
                    tint = sakuColors.title,
                    modifier = Modifier.size(15.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDeleteClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = SakuIcons.Delete),
                    contentDescription = "Delete ${item.name}",
                    tint = SakuExpenseRed,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun AmountMiniField(
    label: String,
    value: Long,
    transformation: VisualTransformation,
    inputColors: TextFieldColors,
    onValueChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        FieldLabel(label)
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
            value = if (value > 0L) value.toString() else "",
            onValueChange = { input -> onValueChange(parseSafeAmount(input, value)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = transformation,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            placeholder = { Text(text = "0", fontSize = 12.sp) },
            prefix = { Text(text = "Rp ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
            textStyle = ScannerTabularStyle.copy(fontSize = 12.sp),
            shape = RoundedCornerShape(10.dp),
            colors = inputColors
        )
    }
}

@Composable
private fun ReceiptItemEditorDialog(
    isEn: Boolean,
    initialItem: ReceiptItem?,
    amountTransformation: VisualTransformation,
    inputColors: TextFieldColors,
    onDismiss: () -> Unit,
    onConfirm: (ReceiptItem) -> Unit
) {
    val sakuColors = LocalSakuColors.current
    var name by remember(initialItem) { mutableStateOf(initialItem?.name.orEmpty()) }
    var quantityText by remember(initialItem) { mutableStateOf((initialItem?.quantity ?: 1).toString()) }
    var unitPrice by remember(initialItem) { mutableStateOf(initialItem?.unitPrice ?: 0L) }
    var itemCategory by remember(initialItem) { mutableStateOf(initialItem?.itemCategory.orEmpty()) }

    val qty = quantityText.filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 999) ?: 1
    val subtotal = qty * unitPrice

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = sakuColors.surface,
        title = {
            Text(
                text = if (initialItem != null) {
                    if (isEn) "Edit Item" else "Edit Barang"
                } else {
                    if (isEn) "Add Item" else "Tambah Barang"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.textDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEn) "Item name" else "Nama barang", fontSize = 12.sp) },
                    placeholder = { Text("Indomie Goreng", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = inputColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { input -> quantityText = input.filter { it.isDigit() }.take(3) },
                        label = { Text(if (isEn) "Qty" else "Jumlah", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.weight(0.75f)
                    )
                    OutlinedTextField(
                        value = if (unitPrice > 0L) unitPrice.toString() else "",
                        onValueChange = { input -> unitPrice = parseSafeAmount(input, unitPrice) },
                        label = { Text(if (isEn) "Unit price" else "Harga satuan", fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = amountTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        prefix = { Text("Rp ", fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp),
                        colors = inputColors,
                        modifier = Modifier.weight(1.25f)
                    )
                }
                OutlinedTextField(
                    value = itemCategory,
                    onValueChange = { itemCategory = it },
                    label = { Text(if (isEn) "Category (optional)" else "Kategori (opsional)", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = inputColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(sakuColors.trackBg)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Subtotal",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = sakuColors.textSecondary
                    )
                    Text(
                        text = formatRupiah(subtotal),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = sakuColors.title,
                        style = ScannerTabularStyle
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalName = name.trim().ifBlank {
                        if (isEn) "Receipt Item" else "Barang Baru"
                    }
                    val item = ReceiptItem(
                        id = initialItem?.id ?: "item_${System.currentTimeMillis()}",
                        name = finalName,
                        rawReceiptText = initialItem?.rawReceiptText.orEmpty(),
                        quantity = qty,
                        unitPrice = unitPrice,
                        itemCategory = itemCategory.trim(),
                        origin = FieldValueOrigin.USER_EDITED,
                        status = FieldExtractionStatus.READ_SUCCESS
                    )
                    onConfirm(item)
                }
            ) {
                Text(
                    text = if (isEn) "Save" else "Simpan",
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isEn) "Cancel" else "Batal",
                    color = sakuColors.textSecondary
                )
            }
        }
    )
}

@Composable
fun ReceiptPhotoZoomDialog(
    isEn: Boolean,
    bitmap: ImageBitmap,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var zoomScale by remember { mutableStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF20A0F0D))
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEn) "Receipt Preview" else "Preview Foto Struk",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = SakuIcons.Close),
                            contentDescription = strings.close,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF121815))
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.05f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.2f
                                    }
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                zoomScale = nextScale
                                panOffset = if (nextScale > 1.01f) {
                                    val maxX = size.width * (nextScale - 1f) / 2f
                                    val maxY = size.height * (nextScale - 1f) / 2f
                                    Offset(
                                        x = (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                        y = (panOffset.y + pan.y).coerceIn(-maxY, maxY)
                                    )
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = if (isEn) "Zoomable receipt photo" else "Foto struk zoom",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    )
                }

                Text(
                    text = if (isEn) {
                        "Pinch or double-tap to zoom • Drag to pan"
                    } else {
                        "Cubit atau ketuk 2x untuk zoom • Geser untuk melihat detail"
                    },
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }
        }
    }
}
