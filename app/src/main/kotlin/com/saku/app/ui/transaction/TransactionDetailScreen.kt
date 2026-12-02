package com.saku.app.ui.transaction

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
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.saku.app.data.ExpenseSourceMode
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
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuExpenseRed
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.sakuColors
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

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isEn = strings == EnglishStrings

    var showEditSheet by remember { mutableStateOf(false) }

    val formattedDateTime = remember(activeDetail.date, activeDetail.timestampMillis, isEn) {
        when {
            activeDetail.timestampMillis > 0L -> SakuDateUtils.formatTimestamp(activeDetail.timestampMillis, isEn)
            activeDetail.date.isNotBlank() -> SakuDateUtils.normalizeToDisplayDate(activeDetail.date, isEn)
            else -> SakuDateUtils.currentFormattedDateTime(isEn)
        }
    }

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
            // 1. Top Bar: Back + Dead-center Title
            item {
                AdaptiveCenteredItem(maxWidth = maxContentWidth, horizontalPadding = hPad) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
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
                                .align(Alignment.Center)
                                .padding(horizontal = 52.dp)
                        )
                    }
                }
            }

            // 2. Total Amount Hero Card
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
                            Text(
                                text = strings.localizeTransactionTitle(activeDetail.title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sakuColors.textDark,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = if (isEn) "Total Amount" else "Jumlah Total",
                                fontSize = 12.sp,
                                color = sakuColors.textSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            AutoFitSingleLineText(
                                text = if (activeDetail.amount < 0) "-${formatRupiah(abs(activeDetail.amount))}" else "+${formatRupiah(activeDetail.amount)}",
                                color = if (activeDetail.amount < 0) SakuExpenseRed else SakuEmerald,
                                maxFontSize = 30.sp,
                                minFontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 3. Minimal Metadata Card: Tipe Transaksi, Jumlah Total, Tanggal & Waktu, Catatan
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
                                label = if (isEn) "Transaction Type" else "Tipe Transaksi",
                                value = if (activeDetail.amount < 0) {
                                    if (isEn) "Expense" else "Pengeluaran"
                                } else {
                                    if (isEn) "Income" else "Pemasukan"
                                },
                                isHighlightRed = activeDetail.amount < 0,
                                isHighlightGreen = activeDetail.amount >= 0
                            )
                            DetailDivider()
                            DetailRow(
                                label = if (isEn) "Total Amount" else "Jumlah Total",
                                value = formatRupiah(abs(activeDetail.amount))
                            )
                            DetailDivider()
                            DetailRow(
                                label = if (isEn) "Date" else "Tanggal",
                                value = formattedDateTime
                            )
                            DetailDivider()
                            DetailRow(
                                label = if (isEn) "Notes" else "Catatan",
                                value = activeDetail.notes.ifBlank { "-" }
                            )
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

    if (showEditSheet && liveTx != null) {
        val pocketOptions = remember(pocketsData) {
            pocketsData.pockets.map { it.name }.distinct()
        }

        EditTransactionBottomSheet(
            tx = liveTx,
            pocketOptions = pocketOptions,
            pocketDetails = pocketsData.pockets,
            assetOptions = assetsData.assets,
            isEn = isEn,
            onDismiss = { showEditSheet = false },
            onSave = { newTitle, newAmount, newCategory, newPocket, newDate, newNotes, newAssetId, newDirectAsset ->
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
                    assetId = newAssetId,
                    isDirectAssetExpense = newDirectAsset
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
    pocketDetails: List<com.saku.app.data.PocketDetailItem>,
    assetOptions: List<com.saku.app.data.AssetItem>,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Long, CategoryType, String, String, String, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var titleInput by remember(tx.id) { mutableStateOf(tx.title) }
    var amountInput by remember(tx.id) { mutableLongStateOf(abs(tx.amount)) }
    var amountText by remember(tx.id) { mutableStateOf(abs(tx.amount).toString()) }
    var categoryInput by remember(tx.id) { mutableStateOf(tx.categoryType) }
    var sourceModeInput by remember(tx.id) {
        mutableStateOf(
            if (tx.isExpense && (tx.isDirectAssetExpense || tx.pocketName.isBlank())) {
                ExpenseSourceMode.DIRECT_ASSET
            } else {
                ExpenseSourceMode.POCKET
            }
        )
    }
    var pocketInput by remember(tx.id) {
        mutableStateOf(tx.pocketName.ifBlank { pocketOptions.firstOrNull().orEmpty() })
    }
    var dateInput by remember(tx.id) { mutableStateOf(tx.dateText) }
    var notesInput by remember(tx.id) { mutableStateOf(tx.notes) }
    var assetInput by remember(tx.id) {
        mutableStateOf(tx.assetId.ifBlank { assetOptions.firstOrNull()?.id.orEmpty() })
    }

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

            TransactionSourceSelectorSection(
                isEn = isEn,
                isExpense = tx.isExpense,
                expenseSourceMode = sourceModeInput,
                onExpenseSourceModeChange = { sourceModeInput = it },
                availablePocketNames = pocketOptions,
                pocketDetails = pocketDetails,
                selectedPocket = pocketInput,
                onSelectPocket = { pocketInput = it },
                availableAssets = assetOptions,
                selectedAssetId = assetInput,
                onSelectAsset = { assetInput = it }
            )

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

            val isDirectAsset = tx.isExpense && sourceModeInput == ExpenseSourceMode.DIRECT_ASSET
            val hasValidSource = if (tx.isExpense) {
                if (isDirectAsset) assetInput.isNotBlank() else pocketInput.isNotBlank()
            } else {
                assetInput.isNotBlank()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(sakuColors.title)
                    .clickable(enabled = amountInput > 0L && hasValidSource) {
                        onSave(
                            titleInput.trim().ifBlank { tx.title },
                            amountInput.coerceAtLeast(1L),
                            categoryInput,
                            if (tx.isExpense && !isDirectAsset) pocketInput else "",
                            dateInput.trim(),
                            notesInput.trim(),
                            if (!tx.isExpense || isDirectAsset) assetInput else "",
                            isDirectAsset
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
