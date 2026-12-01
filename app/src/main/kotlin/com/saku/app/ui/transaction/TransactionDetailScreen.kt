package com.saku.app.ui.transaction

import android.content.Intent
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saku.app.TransactionDetail
import com.saku.app.data.CategoryType
import com.saku.app.data.DefaultDataRepository
import com.saku.app.data.PocketCategory
import com.saku.app.data.localization.EnglishStrings
import com.saku.app.data.localization.LocalAppStrings
import com.saku.app.data.localization.localizeCategory
import com.saku.app.data.localization.localizePocketName
import com.saku.app.data.localization.localizeTransactionTitle
import com.saku.app.data.toDetail
import com.saku.app.ui.common.AdaptiveCenteredItem
import com.saku.app.ui.common.SakuAdaptiveFormScaffold
import com.saku.app.ui.common.adaptiveHorizontalPadding
import com.saku.app.ui.main.AutoFitSingleLineText
import com.saku.app.ui.main.formatRupiah
import com.saku.app.ui.theme.SAKUTheme
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
import com.saku.app.util.ImageUtils
import com.saku.app.util.SakuDateUtils
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailScreen(
    detail: TransactionDetail = TransactionDetail(),
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repository = remember(context) { DefaultDataRepository.getInstance(context) }
    val allTransactions by repository.allTransactions.collectAsState()
    val pocketsData by repository.pocketsData.collectAsState()
    val assetsData by repository.assetsData.collectAsState()

    val liveTx = remember(allTransactions, detail.id) {
        allTransactions.find { it.id == detail.id }
    }
    val activeDetail = remember(liveTx, detail) {
        liveTx?.toDetail() ?: detail
    }
    val activeCategoryType = liveTx?.categoryType ?: when {
        activeDetail.amount >= 0L -> CategoryType.INCOME
        activeDetail.category.contains("Makan", ignoreCase = true) -> CategoryType.FOOD
        activeDetail.category.contains("Transport", ignoreCase = true) -> CategoryType.TRANSPORT
        activeDetail.category.contains("Hiburan", ignoreCase = true) -> CategoryType.ENTERTAINMENT
        else -> CategoryType.GENERAL
    }
    val linkedAssetName = remember(assetsData, activeDetail.assetId) {
        assetsData.assets.find { it.id == activeDetail.assetId }?.name
    }
    val receiptBitmap = ImageUtils.rememberFileBitmap(activeDetail.receiptImagePath)

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings

    var showReceiptPreview by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }

    SakuAdaptiveFormScaffold(
        includeImePadding = false,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { innerPadding, adaptive ->
        val hPad = adaptiveHorizontalPadding(adaptive)
        val maxContentWidth = 600.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Bar: Back + Title + Share
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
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
                                .clickable(onClick = onNavigateBack),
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
                            text = strings.transactionDetailTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = sakuColors.title,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .shadow(2.dp, CircleShape, spotColor = sakuColors.cardShadow)
                                .clip(CircleShape)
                                .background(sakuColors.surface)
                                .border(1.dp, sakuColors.border, CircleShape)
                                .clickable {
                                    try {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "SAKU ${strings.transactionDetailTitle}:\n${strings.localizeTransactionTitle(activeDetail.title)} (${strings.localizeCategory(activeCategoryType)})\n${strings.transactionAmountLabel}: ${formatRupiah(activeDetail.amount)}\n${strings.detailSourcePocket}: ${strings.localizePocketName(activeDetail.pocket)}\n${strings.detailTime}: ${activeDetail.date}\n${strings.detailMethod}: ${activeDetail.method}\n${strings.detailNotes}: ${activeDetail.notes}"
                                            )
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, strings.detailShareBtn))
                                    } catch (e: Exception) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (isEn) "Failed to share transaction details"
                                                else "Gagal membagikan rincian transaksi"
                                            )
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = SakuIcons.Share),
                                contentDescription = strings.detailShareBtn,
                                tint = sakuColors.title,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 2. Receipt Hero Box
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(24.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(24.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(24.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(SakuAmberBg, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.forCategoryType(activeCategoryType)),
                                    contentDescription = null,
                                    tint = SakuAmber,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = strings.localizeTransactionTitle(activeDetail.title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            AutoFitSingleLineText(
                                text = if (activeDetail.amount < 0) "-${formatRupiah(abs(activeDetail.amount))}" else "+${formatRupiah(activeDetail.amount)}",
                                color = if (activeDetail.amount < 0) SakuExpenseRed else SakuEmerald,
                                maxFontSize = 30.sp,
                                minFontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .background(if (sakuColors.isDark) Color(0xFF133E2B) else Color(0xFFECFDF5), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(id = SakuIcons.Check),
                                        contentDescription = null,
                                        tint = SakuEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = strings.success,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SakuEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Metadata Key-Value Details Card
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(20.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(20.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(20.dp))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            DetailRow(
                                if (isEn) "Transaction Type" else "Jenis Transaksi",
                                if (activeDetail.amount < 0) (if (isEn) "Expense (Debit)" else "Pengeluaran (Debit)") else (if (isEn) "Income (Credit)" else "Pemasukan (Kredit)"),
                                isHighlightRed = activeDetail.amount < 0
                            )
                            DetailDivider()
                            DetailRow(strings.detailCategory, strings.localizeCategory(activeCategoryType))
                            DetailDivider()
                            DetailRow(strings.detailSourcePocket, strings.localizePocketName(activeDetail.pocket))
                            if (!linkedAssetName.isNullOrBlank()) {
                                DetailDivider()
                                DetailRow(
                                    if (isEn) "Linked Asset" else "Akun Aset",
                                    linkedAssetName
                                )
                            }
                            DetailDivider()
                            DetailRow(strings.detailTime, activeDetail.date)
                            DetailDivider()
                            DetailRow(strings.detailMethod, activeDetail.method, isHighlightGreen = true)
                            DetailDivider()
                            DetailRow(strings.detailNotes, activeDetail.notes)
                        }
                    }
                }
            }

            // 4. Struk Belanja Terlampir Card (Real receipt preview if saved)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(2.dp, RoundedCornerShape(16.dp), spotColor = sakuColors.cardShadow)
                            .background(sakuColors.surface, RoundedCornerShape(16.dp))
                            .border(1.dp, sakuColors.border, RoundedCornerShape(16.dp))
                            .clickable(enabled = receiptBitmap != null) {
                                showReceiptPreview = true
                            }
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(sakuColors.pillBg, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Description,
                                        contentDescription = null,
                                        tint = sakuColors.pillText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isEn) "Attached Purchase Receipt" else "Struk Belanja Terlampir",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = sakuColors.textDark
                                    )
                                    Text(
                                        text = if (receiptBitmap != null) {
                                            if (isEn) "Tap to preview original receipt photo" else "Ketuk untuk melihat foto struk asli"
                                        } else {
                                            if (isEn) "No receipt photo attached" else "Tidak ada foto struk terlampir"
                                        },
                                        fontSize = 11.sp,
                                        color = sakuColors.textSecondary
                                    )
                                }
                            }

                            if (receiptBitmap != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isEn) "View ›" else "Lihat ›",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SakuEmerald,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 5. Action Buttons (Edit Transaksi & Hapus Transaksi)
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = sakuColors.cardShadow)
                                .clip(RoundedCornerShape(16.dp))
                                .background(sakuColors.title)
                                .clickable(enabled = liveTx != null) { showEditSheet = true }
                                .padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Edit),
                                    contentDescription = null,
                                    tint = if (sakuColors.isDark) Color(0xFF0F241C) else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isEn) "Edit Transaction" else "Edit Transaksi",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sakuColors.isDark) Color(0xFF0F241C) else Color.White
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(sakuColors.logoutBg)
                                .border(1.dp, sakuColors.logoutBorder, RoundedCornerShape(16.dp))
                                .clickable {
                                    repository.deleteTransaction(activeDetail.id)
                                    onNavigateBack()
                                }
                                .padding(vertical = 15.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = SakuIcons.Delete),
                                    contentDescription = null,
                                    tint = sakuColors.logoutText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.detailDeleteBtn,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = sakuColors.logoutText
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showReceiptPreview && receiptBitmap != null) {
        AlertDialog(
            onDismissRequest = { showReceiptPreview = false },
            containerColor = sakuColors.surface,
            title = {
                Text(
                    text = if (isEn) "Original Receipt Photo" else "Foto Struk Belanja",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.title
                )
            },
            text = {
                Image(
                    bitmap = receiptBitmap,
                    contentDescription = activeDetail.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            confirmButton = {
                TextButton(onClick = { showReceiptPreview = false }) {
                    Text(
                        text = strings.close,
                        color = sakuColors.title,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    if (showEditSheet && liveTx != null) {
        val pocketOptions = remember(pocketsData, liveTx.isExpense) {
            if (liveTx.isExpense) {
                pocketsData.pockets.map { it.name }.distinct()
            } else {
                val savings = pocketsData.pockets
                    .filter { it.category == PocketCategory.TABUNGAN || it.category == PocketCategory.DARURAT }
                    .map { it.name }
                (listOf("Kas Likuid") + savings).distinct()
            }
        }
        val assetOptions = remember(assetsData) { assetsData.assets }

        EditTransactionBottomSheet(
            tx = liveTx,
            pocketOptions = pocketOptions,
            assetOptions = assetOptions,
            isEn = isEn,
            onDismiss = { showEditSheet = false },
            onSave = { newTitle, newAmount, newCategory, newPocket, newDate, newNotes, newAssetId ->
                val newMillis = SakuDateUtils.parseDateTextToMillis(newDate, liveTx.timestampMillis)
                repository.updateTransaction(
                    id = liveTx.id,
                    title = newTitle,
                    amount = newAmount,
                    isExpense = liveTx.isExpense,
                    categoryType = newCategory,
                    pocketName = newPocket,
                    dateText = newDate.ifBlank { SakuDateUtils.formatTimestamp(newMillis, isEn) },
                    notes = newNotes,
                    timestampMillis = newMillis,
                    assetId = newAssetId
                )
                showEditSheet = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        if (isEn) "Transaction updated!" else "Transaksi berhasil diperbarui!"
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditTransactionBottomSheet(
    tx: com.saku.app.data.TransactionItem,
    pocketOptions: List<String>,
    assetOptions: List<com.saku.app.data.AssetItem>,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Long, CategoryType, String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var titleInput by remember(tx.id) { mutableStateOf(tx.title) }
    var amountInput by remember(tx.id) { mutableLongStateOf(abs(tx.amount)) }
    var amountText by remember(tx.id) { mutableStateOf(abs(tx.amount).toString()) }
    var categoryInput by remember(tx.id) { mutableStateOf(tx.categoryType) }
    var pocketInput by remember(tx.id) { mutableStateOf(tx.pocketName) }
    var dateInput by remember(tx.id) { mutableStateOf(tx.dateText) }
    var notesInput by remember(tx.id) { mutableStateOf(tx.notes) }
    var assetInput by remember(tx.id) { mutableStateOf(tx.assetId) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = sakuColors.surfaceVariant,
        unfocusedContainerColor = sakuColors.surfaceVariant,
        focusedBorderColor = sakuColors.title,
        unfocusedBorderColor = sakuColors.border,
        focusedTextColor = sakuColors.textDark,
        unfocusedTextColor = sakuColors.textDark
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sakuColors.surface,
        contentColor = sakuColors.textDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isEn) "Edit Transaction" else "Edit Transaksi",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = sakuColors.title
            )

            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                label = { Text(if (isEn) "Title / Merchant" else "Judul / Merchant") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(12)
                    amountText = digits
                    amountInput = digits.toLongOrNull() ?: 0L
                },
                label = { Text(strings.transactionAmountLabel) },
                prefix = { Text("Rp ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                textStyle = TextStyle(fontFeatureSettings = "tnum"),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (tx.isExpense) {
                Text(
                    text = if (isEn) "Category" else "Kategori",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        CategoryType.FOOD,
                        CategoryType.TRANSPORT,
                        CategoryType.ENTERTAINMENT,
                        CategoryType.GENERAL
                    ).forEach { cat ->
                        val isSelected = categoryInput == cat
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) sakuColors.title else sakuColors.surfaceVariant)
                                .border(1.dp, if (isSelected) sakuColors.title else sakuColors.border, RoundedCornerShape(10.dp))
                                .clickable { categoryInput = cat }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.localizeCategory(cat),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) sakuColors.chipActiveText else sakuColors.textDark
                            )
                        }
                    }
                }
            }

            if (pocketOptions.isNotEmpty()) {
                Text(
                    text = strings.detailSourcePocket,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pocketOptions.forEach { pkt ->
                        val isSelected = pocketInput.equals(pkt, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) sakuColors.title else sakuColors.surfaceVariant)
                                .border(1.dp, if (isSelected) sakuColors.title else sakuColors.border, RoundedCornerShape(10.dp))
                                .clickable { pocketInput = pkt }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.localizePocketName(pkt),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) sakuColors.chipActiveText else sakuColors.textDark
                            )
                        }
                    }
                }
            }

            if (assetOptions.isNotEmpty()) {
                Text(
                    text = if (isEn) "Linked Asset" else "Akun Aset",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = sakuColors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    assetOptions.forEach { asset ->
                        val isSelected = assetInput == asset.id
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) sakuColors.pillBg else sakuColors.surfaceVariant)
                                .border(1.dp, if (isSelected) sakuColors.title else sakuColors.border, RoundedCornerShape(10.dp))
                                .clickable { assetInput = asset.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = asset.name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) sakuColors.pillText else sakuColors.textDark
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = dateInput,
                onValueChange = { dateInput = it },
                label = { Text(strings.transactionDateLabel) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notesInput,
                onValueChange = { notesInput = it },
                label = { Text(strings.detailNotes) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.title)
                    .clickable(enabled = amountInput > 0L) {
                        onSave(
                            titleInput.trim().ifBlank { tx.title },
                            amountInput.coerceAtLeast(1L),
                            categoryInput,
                            pocketInput,
                            dateInput.trim(),
                            notesInput.trim(),
                            assetInput
                        )
                    }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.saveChangesBtn,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = sakuColors.chipActiveText
                )
            }
        }
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    isHighlightRed: Boolean = false,
    isHighlightGreen: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = sakuColors.textSecondary,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                isHighlightRed -> SakuExpenseRed
                isHighlightGreen -> SakuEmerald
                else -> sakuColors.textDark
            },
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
fun DetailDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(sakuColors.divider)
    )
}

@Preview(name = "Transaction Detail", showBackground = true, device = Devices.PIXEL_7)
@Composable
fun TransactionDetailPreview() {
    SAKUTheme {
        TransactionDetailScreen()
    }
}
