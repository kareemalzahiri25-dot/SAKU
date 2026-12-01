package com.saku.app.data

import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.core.content.FileProvider
import com.saku.app.data.local.SakuDao
import com.saku.app.data.local.SakuDatabase
import com.saku.app.data.local.toEntity
import com.saku.app.data.local.toModel
import com.saku.app.data.preference.AppPreferences
import com.saku.app.data.seed.DummyReceiptImageGenerator
import com.saku.app.data.seed.SakuDummyDataFactory
import com.saku.app.data.seed.SakuDummyDataset
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.ui.theme.SakuPurpleBg
import com.saku.app.util.SakuDateUtils
import com.saku.app.util.SakuExcelExporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.Executors
import kotlin.math.abs

enum class ExportFormat {
    XLSX,
    CSV
}

interface DataRepository {
    val dashboardData: StateFlow<DashboardSummary>
    val pocketsData: StateFlow<PocketsOverviewData>
    val assetsData: StateFlow<AssetsOverviewData>
    val allTransactions: StateFlow<List<TransactionItem>>

    fun addTransaction(
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType = CategoryType.GENERAL,
        pocketName: String = "",
        dateText: String = SakuDateUtils.currentFormattedDateTime(),
        notes: String = "",
        method: String = "Manual"
    )

    fun recordTransaction(
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType = CategoryType.GENERAL,
        pocketName: String = "",
        dateText: String = SakuDateUtils.currentFormattedDateTime(),
        notes: String = "",
        method: String = "Manual",
        timestampMillis: Long = SakuDateUtils.parseDateTextToMillis(dateText),
        assetId: String = "",
        receiptImagePath: String? = null
    ) {
        addTransaction(title, amount, isExpense, categoryType, pocketName, dateText, notes, method)
    }

    fun updateTransaction(
        id: String,
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType,
        pocketName: String,
        dateText: String,
        notes: String,
        timestampMillis: Long = SakuDateUtils.parseDateTextToMillis(dateText),
        assetId: String? = null
    ) {}

    fun deleteTransaction(id: String)

    fun addPocket(
        name: String,
        category: PocketCategory,
        limit: Long,
        accentColor: Color = SakuAmber,
        bgColor: Color = SakuAmberBg,
        categoryType: CategoryType = CategoryType.GENERAL,
        @DrawableRes iconRes: Int? = null
    )

    fun addPocketWithOptions(
        name: String,
        category: PocketCategory,
        limit: Long,
        accentColor: Color = SakuAmber,
        bgColor: Color = SakuAmberBg,
        categoryType: CategoryType = CategoryType.GENERAL,
        @DrawableRes iconRes: Int? = null,
        alertEnabled: Boolean = true,
        resetCycle: String = "Setiap Tanggal 1 Awal Bulan"
    ) {
        addPocket(name, category, limit, accentColor, bgColor, categoryType, iconRes)
    }

    fun updatePocket(
        id: String,
        name: String,
        category: PocketCategory,
        limit: Long
    )

    fun updatePocketWithOptions(
        id: String,
        name: String,
        category: PocketCategory,
        limit: Long,
        alertEnabled: Boolean? = null,
        resetCycle: String? = null
    ) {
        updatePocket(id, name, category, limit)
    }

    fun deletePocket(id: String)

    fun addAsset(
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String = "+5.0%"
    )

    fun addAssetWithLiquidity(
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String = "+5.0%",
        isLiquid: Boolean = assetClass != AssetClass.INVESTMENT
    ) {
        addAsset(name, institution, amount, assetClass, yieldText)
    }

    fun addAssetWithOptions(
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String = "+5.0%",
        isLiquid: Boolean = assetClass != AssetClass.INVESTMENT,
        includeInBalance: Boolean = (assetClass == AssetClass.CASH || assetClass == AssetClass.CASH_RESERVE)
    ) {
        addAssetWithLiquidity(name, institution, amount, assetClass, yieldText, isLiquid)
    }

    fun updateAsset(
        id: String,
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String
    ) {}

    fun updateAssetWithLiquidity(
        id: String,
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String,
        isLiquid: Boolean? = null
    ) {
        updateAsset(id, name, institution, amount, assetClass, yieldText)
    }

    fun updateAssetWithOptions(
        id: String,
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String,
        isLiquid: Boolean? = null,
        includeInBalance: Boolean? = null
    ) {
        updateAssetWithLiquidity(id, name, institution, amount, assetClass, yieldText, isLiquid)
    }

    fun setAssetsIncludedInBalance(includedAssetIds: Set<String>) {}

    fun deleteAsset(id: String) {}

    fun updateUserName(name: String)

    fun seedDummyData(replaceExisting: Boolean = false) {}

    fun clearAllData() {}

    fun exportTransactionsCsv(
        context: Context,
        transactions: List<TransactionItem>? = null,
        periodName: String = "Semua Periode"
    ): Uri?

    fun exportTransactionsExcel(
        context: Context,
        transactions: List<TransactionItem>? = null,
        metadata: SakuExcelExporter.ExportMetadata
    ): Uri? = null

    fun exportTransactionsCsvWithMeta(
        context: Context,
        transactions: List<TransactionItem>? = null,
        metadata: SakuExcelExporter.ExportMetadata
    ): Uri? = exportTransactionsCsv(context, transactions, metadata.periodLabel)

    fun writeTransactionsExportToUri(
        context: Context,
        targetUri: Uri,
        format: ExportFormat,
        transactions: List<TransactionItem>? = null,
        metadata: SakuExcelExporter.ExportMetadata
    ): Boolean = false
}

class DefaultDataRepository internal constructor(
    private val dao: SakuDao? = null,
    private val prefs: AppPreferences? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val appContext: Context? = null
) : DataRepository {

    private val dbDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val dbScope = CoroutineScope(SupervisorJob() + dbDispatcher)

    private var currentUserName = prefs?.userName?.value ?: ""
    private val idSequence = AtomicLong(0L)

    // Master Pockets
    private val _pocketsList = MutableStateFlow<List<PocketDetailItem>>(emptyList())

    // Master Transactions
    private val _transactionsList = MutableStateFlow<List<TransactionItem>>(emptyList())

    // Master Assets
    private val _assetsList = MutableStateFlow<List<AssetItem>>(emptyList())

    init {
        if (dao != null) {
            runBlocking(Dispatchers.IO) {
                if (prefs != null && !prefs.isLegacyDummyPurged()) {
                    dao.deletePocketsByIds(LEGACY_POCKET_IDS)
                    dao.deleteTransactionsByIds(LEGACY_TRANSACTION_IDS)
                    dao.deleteAssetsByIds(LEGACY_ASSET_IDS)
                    prefs.markLegacyDummyPurged()
                }
                var existingPockets = dao.getAllPockets()
                var existingTxs = dao.getAllTransactions()
                var existingAssets = dao.getAllAssets()

                val isDbEmpty = existingPockets.isEmpty() && existingTxs.isEmpty() && existingAssets.isEmpty()
                if (isDbEmpty && prefs != null && !prefs.isDummySeededOnce()) {
                    val seeded = createSeededDataset()
                    dao.replaceAllData(
                        pockets = seeded.pockets.mapIndexed { idx, item -> item.toEntity(idx) },
                        transactions = seeded.transactions.map { it.toEntity() },
                        assets = seeded.assets.mapIndexed { idx, item -> item.toEntity(idx) }
                    )
                    applyDemoProfileIfBlank(seeded)
                    prefs.markDummySeededOnce()
                    existingPockets = dao.getAllPockets()
                    existingTxs = dao.getAllTransactions()
                    existingAssets = dao.getAllAssets()
                } else if (!isDbEmpty && prefs != null && !prefs.isDummySeededOnce()) {
                    prefs.markDummySeededOnce()
                }

                _pocketsList.value = existingPockets.map { it.toModel() }
                _transactionsList.value = existingTxs.map { it.toModel() }
                _assetsList.value = existingAssets.map { it.toModel() }
                prefs?.markDatabaseSeeded()
            }
        }
    }

    // Exposed Flows
    private val _dashboardData = MutableStateFlow(buildDashboardSummary())
    override val dashboardData: StateFlow<DashboardSummary> = _dashboardData.asStateFlow()

    private val _pocketsData = MutableStateFlow(buildPocketsOverview())
    override val pocketsData: StateFlow<PocketsOverviewData> = _pocketsData.asStateFlow()

    private val _assetsData = MutableStateFlow(buildAssetsOverview())
    override val assetsData: StateFlow<AssetsOverviewData> = _assetsData.asStateFlow()

    override val allTransactions: StateFlow<List<TransactionItem>> = _transactionsList.asStateFlow()

    private fun persistPockets() {
        val snapshot = _pocketsList.value
        dao?.let { sakuDao ->
            dbScope.launch {
                sakuDao.upsertPockets(snapshot.mapIndexed { idx, item -> item.toEntity(idx) })
            }
        }
    }

    private fun persistAssets() {
        val snapshot = _assetsList.value
        dao?.let { sakuDao ->
            dbScope.launch {
                sakuDao.upsertAssets(snapshot.mapIndexed { idx, item -> item.toEntity(idx) })
            }
        }
    }

    private fun persistTransaction(tx: TransactionItem) {
        dao?.let { sakuDao ->
            dbScope.launch {
                sakuDao.upsertTransaction(tx.toEntity())
            }
        }
    }

    private fun recomputeState() {
        _dashboardData.value = buildDashboardSummary()
        _pocketsData.value = buildPocketsOverview()
        _assetsData.value = buildAssetsOverview()
    }

    private fun buildDashboardSummary(): DashboardSummary {
        val txs = _transactionsList.value
        val (currentYear, currentMonth) = SakuDateUtils.yearMonthOf(clockMillis())
        val monthTxs = txs.filter { SakuDateUtils.isInYearMonth(it.timestampMillis, currentYear, currentMonth) }
        val totalIncome = monthTxs.filter { !it.isExpense }.sumOf { it.amount }
        val totalExpense = monthTxs.filter { it.isExpense }.sumOf { abs(it.amount) }

        // Total Saldo Anda = penjumlahan seluruh aset yang dipilih pengguna (includeInBalance == true)
        val includedBalance = _assetsList.value
            .filter { it.includeInBalance }
            .sumOf { it.amount.coerceAtLeast(0L) }
        val totalAllAssets = _assetsList.value.sumOf { it.amount.coerceAtLeast(0L) }
        val includedCount = _assetsList.value.count { it.includeInBalance }
        val totalCount = _assetsList.value.size

        val dashboardPockets = _pocketsList.value.map { p ->
            val limitDisplay = formatCompactLimit(p.limit)
            PocketItem(
                id = p.id,
                name = p.name,
                spent = p.spent,
                limit = p.limit,
                remaining = p.remaining,
                spentText = "Rp ${formatThousand(p.spent)} / $limitDisplay",
                accentColor = p.accentColor,
                bgColor = p.bgColor,
                categoryType = p.categoryType,
                iconRes = p.iconRes
            )
        }

        val sortedRecent = txs.sortedByDescending { it.timestampMillis }.take(5)

        return DashboardSummary(
            userName = currentUserName.split(" ").firstOrNull()?.ifBlank { currentUserName } ?: currentUserName,
            totalBalance = includedBalance,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            includedAssetCount = includedCount,
            totalAssetCount = totalCount,
            totalAllAssets = totalAllAssets,
            pockets = dashboardPockets,
            recentTransactions = sortedRecent
        )
    }

    private fun buildPocketsOverview(): PocketsOverviewData {
        val pockets = _pocketsList.value
        val totalBudget = pockets.sumOf { it.limit }
        val totalSpent = pockets.sumOf { it.spent }
        val remaining = (totalBudget - totalSpent).coerceAtLeast(0L)
        val percent = if (totalBudget > 0) ((totalSpent.toFloat() / totalBudget) * 100).toInt().coerceIn(0, 100) else 0

        return PocketsOverviewData(
            totalBudget = totalBudget,
            usedAmount = totalSpent,
            remainingQuota = remaining,
            percentUsed = percent,
            pockets = pockets
        )
    }

    private fun buildAssetsOverview(): AssetsOverviewData {
        val assets = _assetsList.value
        val total = assets.sumOf { it.amount.coerceAtLeast(0L) }
        val itemShares = computeSharePercentages(assets.map { it.amount })
        val updatedAssets = assets.mapIndexed { index, asset ->
            asset.copy(sharePercent = itemShares[index])
        }
        val classTotals = listOf(
            AssetClass.CASH,
            AssetClass.EMERGENCY,
            AssetClass.INVESTMENT,
            AssetClass.CASH_RESERVE
        ).map { assetClass ->
            assets.filter { it.assetClass == assetClass }.sumOf { it.amount.coerceAtLeast(0L) }
        }
        val classShares = computeSharePercentages(classTotals)

        val (currentYear, currentMonth) = SakuDateUtils.yearMonthOf(clockMillis())
        val monthTxs = _transactionsList.value.filter {
            SakuDateUtils.isInYearMonth(it.timestampMillis, currentYear, currentMonth)
        }
        val monthNet = monthTxs.sumOf { if (it.isExpense) -abs(it.amount) else abs(it.amount) }
        val growthDisplay = if (total > 0L && monthTxs.isNotEmpty()) {
            val baseWorth = (total - monthNet).coerceAtLeast(1L)
            val pct = (monthNet.toDouble() / baseWorth.toDouble()) * 100.0
            val sign = if (pct >= 0.0) "+" else ""
            String.format(Locale.US, "%s%.1f%%", sign, pct)
        } else {
            "0.0%"
        }

        return AssetsOverviewData(
            totalNetWorth = total,
            monthlyGrowth = growthDisplay,
            kasShare = classShares[0],
            daruratShare = classShares[1],
            investShare = classShares[2],
            tunaiShare = classShares[3],
            assets = updatedAssets
        )
    }

    private fun adjustPocketSpent(
        pocketName: String,
        categoryType: CategoryType,
        delta: Long
    ) {
        val current = _pocketsList.value
        val hasExactNameMatch = current.any { it.name.equals(pocketName, ignoreCase = true) }
        _pocketsList.value = current.map { pocket ->
            val shouldUpdate = if (hasExactNameMatch) {
                pocket.name.equals(pocketName, ignoreCase = true)
            } else {
                categoryType != CategoryType.GENERAL && pocket.categoryType == categoryType
            }
            if (shouldUpdate) {
                val newSpent = (pocket.spent + delta).coerceAtLeast(0L)
                val newRemaining = (pocket.limit - newSpent).coerceAtLeast(0L)
                val (statusText, statusColor, statusBg) = computePocketStatus(newSpent, pocket.limit)
                pocket.copy(
                    spent = newSpent,
                    remaining = newRemaining,
                    statusText = statusText,
                    statusColor = statusColor,
                    statusBg = statusBg
                )
            } else {
                pocket
            }
        }
        persistPockets()
    }

    private fun adjustPocketAllocation(
        pocketName: String,
        delta: Long
    ) {
        val current = _pocketsList.value
        if (!current.any { it.name.equals(pocketName, ignoreCase = true) }) return
        _pocketsList.value = current.map { pocket ->
            if (pocket.name.equals(pocketName, ignoreCase = true)) {
                val newLimit = (pocket.limit + delta).coerceAtLeast(0L)
                val newRemaining = (newLimit - pocket.spent).coerceAtLeast(0L)
                val (statusText, statusColor, statusBg) = computePocketStatus(pocket.spent, newLimit)
                pocket.copy(
                    limit = newLimit,
                    remaining = newRemaining,
                    statusText = statusText,
                    statusColor = statusColor,
                    statusBg = statusBg
                )
            } else {
                pocket
            }
        }
        persistPockets()
    }

    private fun resolveTargetAssetId(requestedAssetId: String): String {
        val assets = _assetsList.value
        if (requestedAssetId.isNotBlank() && assets.any { it.id == requestedAssetId }) {
            return requestedAssetId
        }
        return assets.firstOrNull { it.assetClass == AssetClass.CASH }?.id
            ?: assets.firstOrNull { it.assetClass == AssetClass.CASH_RESERVE }?.id
            ?: assets.firstOrNull()?.id
            ?: ""
    }

    private fun adjustAssetAmount(assetId: String, delta: Long) {
        if (assetId.isBlank() || delta == 0L) return
        val current = _assetsList.value
        if (current.none { it.id == assetId }) return
        _assetsList.value = current.map { asset ->
            if (asset.id == assetId) {
                asset.copy(amount = (asset.amount + delta).coerceAtLeast(0L))
            } else {
                asset
            }
        }
        persistAssets()
    }

    private fun applyTransactionImpact(tx: TransactionItem, direction: Int) {
        val absAmount = abs(tx.amount)
        if (tx.isExpense) {
            adjustPocketSpent(
                pocketName = tx.pocketName,
                categoryType = tx.categoryType,
                delta = direction * absAmount
            )
            adjustAssetAmount(tx.assetId, -direction * absAmount)
        } else {
            adjustPocketAllocation(
                pocketName = tx.pocketName,
                delta = direction * absAmount
            )
            adjustAssetAmount(tx.assetId, direction * absAmount)
        }
    }

    override fun addTransaction(
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType,
        pocketName: String,
        dateText: String,
        notes: String,
        method: String
    ) {
        recordTransaction(
            title = title,
            amount = amount,
            isExpense = isExpense,
            categoryType = categoryType,
            pocketName = pocketName,
            dateText = dateText,
            notes = notes,
            method = method,
            timestampMillis = SakuDateUtils.parseDateTextToMillis(dateText, clockMillis()),
            assetId = resolveTargetAssetId(""),
            receiptImagePath = null
        )
    }

    override fun recordTransaction(
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType,
        pocketName: String,
        dateText: String,
        notes: String,
        method: String,
        timestampMillis: Long,
        assetId: String,
        receiptImagePath: String?
    ) {
        val newId = "tx_${System.currentTimeMillis()}_${idSequence.incrementAndGet()}"
        val absAmount = abs(amount)
        val signedAmount = if (isExpense) -absAmount else absAmount
        val resolvedAssetId = resolveTargetAssetId(assetId)
        val normalizedDate = if (
            dateText.isBlank() ||
            dateText.equals("Hari ini", ignoreCase = true) ||
            dateText.equals("Today", ignoreCase = true)
        ) {
            SakuDateUtils.formatTimestamp(timestampMillis, isEn = false)
        } else {
            dateText
        }

        val categoryLabel = categoryLabelId(categoryType)
        val shortDate = SakuDateUtils.formatShortDayMonth(timestampMillis, isEn = false)
        val subtitle = "$shortDate • $categoryLabel"

        val newItem = TransactionItem(
            id = newId,
            title = title,
            subtitle = subtitle,
            amount = signedAmount,
            isExpense = isExpense,
            categoryType = categoryType,
            pocketName = pocketName,
            dateText = normalizedDate,
            method = method,
            notes = notes,
            timestampMillis = timestampMillis,
            assetId = resolvedAssetId,
            receiptImagePath = receiptImagePath
        )

        _transactionsList.value = (listOf(newItem) + _transactionsList.value)
            .sortedByDescending { it.timestampMillis }
        persistTransaction(newItem)

        applyTransactionImpact(newItem, direction = +1)
        recomputeState()
    }

    override fun updateTransaction(
        id: String,
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType,
        pocketName: String,
        dateText: String,
        notes: String,
        timestampMillis: Long,
        assetId: String?
    ) {
        val oldItem = _transactionsList.value.find { it.id == id } ?: return

        // Revert old impact on pockets & assets
        applyTransactionImpact(oldItem, direction = -1)

        val absAmount = abs(amount)
        val signedAmount = if (isExpense) -absAmount else absAmount
        val resolvedAssetId = resolveTargetAssetId(assetId ?: oldItem.assetId)
        val normalizedDate = if (dateText.isBlank()) {
            SakuDateUtils.formatTimestamp(timestampMillis, isEn = false)
        } else {
            dateText
        }
        val shortDate = SakuDateUtils.formatShortDayMonth(timestampMillis, isEn = false)
        val updatedItem = oldItem.copy(
            title = title.ifBlank { oldItem.title },
            subtitle = "$shortDate • ${categoryLabelId(categoryType)}",
            amount = signedAmount,
            isExpense = isExpense,
            categoryType = categoryType,
            pocketName = pocketName.ifBlank { oldItem.pocketName },
            dateText = normalizedDate,
            notes = notes,
            timestampMillis = timestampMillis,
            assetId = resolvedAssetId
        )

        _transactionsList.value = _transactionsList.value
            .map { if (it.id == id) updatedItem else it }
            .sortedByDescending { it.timestampMillis }
        persistTransaction(updatedItem)

        applyTransactionImpact(updatedItem, direction = +1)
        recomputeState()
    }

    override fun deleteTransaction(id: String) {
        val itemToDelete = _transactionsList.value.find { it.id == id } ?: return
        _transactionsList.value = _transactionsList.value.filter { it.id != id }
        dao?.let { sakuDao ->
            dbScope.launch { sakuDao.deleteTransactionById(id) }
        }

        applyTransactionImpact(itemToDelete, direction = -1)
        recomputeState()
    }

    override fun addPocket(
        name: String,
        category: PocketCategory,
        limit: Long,
        accentColor: Color,
        bgColor: Color,
        categoryType: CategoryType,
        @DrawableRes iconRes: Int?
    ) {
        addPocketWithOptions(
            name = name,
            category = category,
            limit = limit,
            accentColor = accentColor,
            bgColor = bgColor,
            categoryType = categoryType,
            iconRes = iconRes
        )
    }

    override fun addPocketWithOptions(
        name: String,
        category: PocketCategory,
        limit: Long,
        accentColor: Color,
        bgColor: Color,
        categoryType: CategoryType,
        @DrawableRes iconRes: Int?,
        alertEnabled: Boolean,
        resetCycle: String
    ) {
        val newId = "p_${System.currentTimeMillis()}_${idSequence.incrementAndGet()}"
        val safeLimit = limit.coerceAtLeast(0L)
        val (statusText, statusColor, statusBg) = computePocketStatus(0L, safeLimit)
        val newPocket = PocketDetailItem(
            id = newId,
            name = name,
            category = category,
            spent = 0L,
            limit = safeLimit,
            remaining = safeLimit,
            statusText = statusText,
            statusColor = statusColor,
            statusBg = statusBg,
            accentColor = accentColor,
            bgColor = bgColor,
            categoryType = categoryType,
            iconRes = iconRes,
            alertEnabled = alertEnabled,
            resetCycle = resetCycle
        )
        _pocketsList.value = _pocketsList.value + newPocket
        persistPockets()
        recomputeState()
    }

    override fun updatePocket(
        id: String,
        name: String,
        category: PocketCategory,
        limit: Long
    ) {
        updatePocketWithOptions(id, name, category, limit, null, null)
    }

    override fun updatePocketWithOptions(
        id: String,
        name: String,
        category: PocketCategory,
        limit: Long,
        alertEnabled: Boolean?,
        resetCycle: String?
    ) {
        val safeLimit = limit.coerceAtLeast(0L)
        val oldPocket = _pocketsList.value.find { it.id == id }
        val resolvedName = name.ifBlank { oldPocket?.name.orEmpty() }

        _pocketsList.value = _pocketsList.value.map { pocket ->
            if (pocket.id == id) {
                val newRemaining = (safeLimit - pocket.spent).coerceAtLeast(0L)
                val (statusText, statusColor, statusBg) = computePocketStatus(pocket.spent, safeLimit)
                pocket.copy(
                    name = resolvedName,
                    category = category,
                    limit = safeLimit,
                    remaining = newRemaining,
                    statusText = statusText,
                    statusColor = statusColor,
                    statusBg = statusBg,
                    alertEnabled = alertEnabled ?: pocket.alertEnabled,
                    resetCycle = resetCycle ?: pocket.resetCycle
                )
            } else {
                pocket
            }
        }
        persistPockets()

        if (oldPocket != null && resolvedName.isNotBlank() && !oldPocket.name.equals(resolvedName, ignoreCase = true)) {
            val updatedTxs = _transactionsList.value.map { tx ->
                if (tx.pocketName.equals(oldPocket.name, ignoreCase = true)) {
                    tx.copy(pocketName = resolvedName)
                } else {
                    tx
                }
            }
            _transactionsList.value = updatedTxs
            dao?.let { sakuDao ->
                dbScope.launch {
                    sakuDao.upsertTransactions(updatedTxs.map { it.toEntity() })
                }
            }
        }
        recomputeState()
    }

    override fun deletePocket(id: String) {
        _pocketsList.value = _pocketsList.value.filterNot { it.id == id }
        dao?.let { sakuDao ->
            dbScope.launch { sakuDao.deletePocketById(id) }
        }
        recomputeState()
    }

    private fun assetClassStyle(assetClass: AssetClass): Quad<Color, Color, Color, Color> {
        val (accent, bg) = assetClassColors(assetClass)
        return Quad(accent, bg, accent, bg)
    }

    override fun addAsset(
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String
    ) {
        addAssetWithLiquidity(
            name = name,
            institution = institution,
            amount = amount,
            assetClass = assetClass,
            yieldText = yieldText,
            isLiquid = assetClass != AssetClass.INVESTMENT
        )
    }

    override fun addAssetWithLiquidity(
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String,
        isLiquid: Boolean
    ) {
        addAssetWithOptions(
            name = name,
            institution = institution,
            amount = amount,
            assetClass = assetClass,
            yieldText = yieldText,
            isLiquid = isLiquid,
            includeInBalance = (assetClass == AssetClass.CASH || assetClass == AssetClass.CASH_RESERVE)
        )
    }

    override fun addAssetWithOptions(
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String,
        isLiquid: Boolean,
        includeInBalance: Boolean
    ) {
        val newId = "a_${System.currentTimeMillis()}_${idSequence.incrementAndGet()}"
        val (badgeColor, badgeBg, accentColor, bgColor) = assetClassStyle(assetClass)

        val newAsset = AssetItem(
            id = newId,
            name = name,
            institution = institution,
            amount = amount.coerceAtLeast(0L),
            sharePercent = 0,
            badgeText = yieldText,
            badgeColor = badgeColor,
            badgeBg = badgeBg,
            accentColor = accentColor,
            bgColor = bgColor,
            assetClass = assetClass,
            isLiquid = isLiquid,
            includeInBalance = includeInBalance
        )
        _assetsList.value = _assetsList.value + newAsset
        persistAssets()
        recomputeState()
    }

    override fun updateAsset(
        id: String,
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String
    ) {
        updateAssetWithOptions(id, name, institution, amount, assetClass, yieldText, null, null)
    }

    override fun updateAssetWithLiquidity(
        id: String,
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String,
        isLiquid: Boolean?
    ) {
        updateAssetWithOptions(id, name, institution, amount, assetClass, yieldText, isLiquid, null)
    }

    override fun updateAssetWithOptions(
        id: String,
        name: String,
        institution: String,
        amount: Long,
        assetClass: AssetClass,
        yieldText: String,
        isLiquid: Boolean?,
        includeInBalance: Boolean?
    ) {
        val (badgeColor, badgeBg, accentColor, bgColor) = assetClassStyle(assetClass)
        _assetsList.value = _assetsList.value.map { asset ->
            if (asset.id == id) {
                asset.copy(
                    name = name.ifBlank { asset.name },
                    institution = institution.ifBlank { asset.institution },
                    amount = amount.coerceAtLeast(0L),
                    badgeText = yieldText.ifBlank { asset.badgeText },
                    badgeColor = badgeColor,
                    badgeBg = badgeBg,
                    accentColor = accentColor,
                    bgColor = bgColor,
                    assetClass = assetClass,
                    isLiquid = isLiquid ?: asset.isLiquid,
                    includeInBalance = includeInBalance ?: asset.includeInBalance
                )
            } else {
                asset
            }
        }
        persistAssets()
        recomputeState()
    }

    override fun setAssetsIncludedInBalance(includedAssetIds: Set<String>) {
        _assetsList.value = _assetsList.value.map { asset ->
            asset.copy(includeInBalance = asset.id in includedAssetIds)
        }
        persistAssets()
        recomputeState()
    }

    override fun deleteAsset(id: String) {
        _assetsList.value = _assetsList.value.filterNot { it.id == id }
        dao?.let { sakuDao ->
            dbScope.launch { sakuDao.deleteAssetById(id) }
        }
        recomputeState()
    }

    override fun updateUserName(name: String) {
        currentUserName = name
        recomputeState()
    }

    override fun seedDummyData(replaceExisting: Boolean) {
        val hasExisting = _pocketsList.value.isNotEmpty() ||
            _transactionsList.value.isNotEmpty() ||
            _assetsList.value.isNotEmpty()
        if (!replaceExisting && hasExisting) return

        val seeded = createSeededDataset()
        _pocketsList.value = seeded.pockets
        _assetsList.value = seeded.assets
        _transactionsList.value = seeded.transactions
        applyDemoProfileIfBlank(seeded)
        prefs?.markDummySeededOnce()

        dao?.let { sakuDao ->
            val pocketEntities = seeded.pockets.mapIndexed { idx, item -> item.toEntity(idx) }
            val txEntities = seeded.transactions.map { it.toEntity() }
            val assetEntities = seeded.assets.mapIndexed { idx, item -> item.toEntity(idx) }
            dbScope.launch {
                sakuDao.replaceAllData(
                    pockets = pocketEntities,
                    transactions = txEntities,
                    assets = assetEntities
                )
            }
        }
        recomputeState()
    }

    override fun clearAllData() {
        _pocketsList.value = emptyList()
        _transactionsList.value = emptyList()
        _assetsList.value = emptyList()
        appContext?.let { DummyReceiptImageGenerator.cleanupDemoReceipts(it) }

        val preferences = prefs
        if (preferences != null &&
            preferences.userName.value == SakuDummyDataFactory.DEFAULT_USER_NAME &&
            preferences.userEmail.value == SakuDummyDataFactory.DEFAULT_USER_EMAIL
        ) {
            preferences.setUserIdentity("", "")
            currentUserName = ""
        }
        preferences?.markDummySeededOnce()

        dao?.let { sakuDao ->
            dbScope.launch {
                sakuDao.deleteAllData()
            }
        }
        recomputeState()
    }

    private fun createSeededDataset(): SakuDummyDataset {
        val now = clockMillis()
        val baseDataset = SakuDummyDataFactory.create(nowMillis = now)
        val ctx = appContext ?: return baseDataset
        val paths = DummyReceiptImageGenerator.generateDemoReceipts(
            context = ctx,
            supermarketDateText = baseDataset.supermarketDateText,
            cafeDateText = baseDataset.cafeDateText
        )
        val patchedTxs = baseDataset.transactions.map { tx ->
            when (tx.id) {
                SakuDummyDataFactory.TX_SUPERMARKET_ID -> tx.copy(receiptImagePath = paths.supermarketReceiptPath)
                SakuDummyDataFactory.TX_CAFE_ID -> tx.copy(receiptImagePath = paths.cafeReceiptPath)
                else -> tx
            }
        }
        return baseDataset.copy(transactions = patchedTxs)
    }

    private fun applyDemoProfileIfBlank(dataset: SakuDummyDataset) {
        val preferences = prefs ?: return
        if (preferences.userName.value.isBlank() && preferences.userEmail.value.isBlank()) {
            preferences.setUserIdentity(dataset.defaultUserName, dataset.defaultUserEmail)
            currentUserName = dataset.defaultUserName
        }
    }

    override fun exportTransactionsCsv(
        context: Context,
        transactions: List<TransactionItem>?,
        periodName: String
    ): Uri? {
        val metadata = SakuExcelExporter.ExportMetadata(
            periodLabel = periodName,
            dateRangeText = periodName,
            scopeLabel = periodName,
            exportedAtMillis = clockMillis()
        )
        return exportTransactionsCsvWithMeta(context, transactions, metadata)
    }

    override fun exportTransactionsCsvWithMeta(
        context: Context,
        transactions: List<TransactionItem>?,
        metadata: SakuExcelExporter.ExportMetadata
    ): Uri? {
        return createCachedExportUri(
            context = context,
            format = ExportFormat.CSV,
            transactions = transactions,
            metadata = metadata
        )
    }

    override fun exportTransactionsExcel(
        context: Context,
        transactions: List<TransactionItem>?,
        metadata: SakuExcelExporter.ExportMetadata
    ): Uri? {
        return createCachedExportUri(
            context = context,
            format = ExportFormat.XLSX,
            transactions = transactions,
            metadata = metadata
        )
    }

    override fun writeTransactionsExportToUri(
        context: Context,
        targetUri: Uri,
        format: ExportFormat,
        transactions: List<TransactionItem>?,
        metadata: SakuExcelExporter.ExportMetadata
    ): Boolean {
        return try {
            val listToExport = transactions ?: _transactionsList.value
            context.contentResolver.openOutputStream(targetUri)?.use { outputStream ->
                when (format) {
                    ExportFormat.XLSX -> SakuExcelExporter.writeXlsx(outputStream, listToExport, metadata)
                    ExportFormat.CSV -> SakuExcelExporter.writeCsv(outputStream, listToExport, metadata)
                }
                true
            } ?: false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun createCachedExportUri(
        context: Context,
        format: ExportFormat,
        transactions: List<TransactionItem>?,
        metadata: SakuExcelExporter.ExportMetadata
    ): Uri? {
        return try {
            val listToExport = transactions ?: _transactionsList.value
            val cacheDir = File(context.cacheDir, "exports")
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val ext = if (format == ExportFormat.XLSX) "xlsx" else "csv"
            val fileName = SakuExcelExporter.buildExportFileName(
                periodLabel = metadata.periodLabel,
                extension = ext,
                exportedAtMillis = metadata.exportedAtMillis
            )
            val exportFile = File(cacheDir, fileName)
            FileOutputStream(exportFile).use { fos ->
                when (format) {
                    ExportFormat.XLSX -> SakuExcelExporter.writeXlsx(fos, listToExport, metadata)
                    ExportFormat.CSV -> SakuExcelExporter.writeCsv(fos, listToExport, metadata)
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", exportFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        @Volatile
        private var instance: DefaultDataRepository? = null

        fun initialize(context: Context) {
            getInstance(context)
        }

        fun getInstance(context: Context? = null): DefaultDataRepository {
            val current = instance
            if (current != null && (context == null || current.dao != null)) {
                return current
            }
            return synchronized(this) {
                val existing = instance
                if (existing != null && (context == null || existing.dao != null)) {
                    existing
                } else if (context != null) {
                    val appContext = context.applicationContext
                    val dao = SakuDatabase.getInstance(appContext).sakuDao()
                    val prefs = AppPreferences.getInstance(appContext)
                    DefaultDataRepository(
                        dao = dao,
                        prefs = prefs,
                        appContext = appContext
                    ).also { instance = it }
                } else {
                    DefaultDataRepository().also { instance = it }
                }
            }
        }

        private val LEGACY_POCKET_IDS = listOf("p1", "p2", "p3", "p4", "p5")
        private val LEGACY_TRANSACTION_IDS = (1..16).map { "t$it" }
        private val LEGACY_ASSET_IDS = listOf("a1", "a2", "a3", "a4")
    }
}

private fun formatThousand(value: Long): String {
    val symbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID"))
    symbols.groupingSeparator = '.'
    return DecimalFormat("#,###", symbols).format(value)
}

private fun formatCompactLimit(value: Long): String {
    return when {
        value >= 1_000_000L -> {
            val whole = value / 1_000_000L
            val remainderTenths = (value % 1_000_000L) / 100_000L
            if (remainderTenths > 0L) "$whole,$remainderTenths Jt" else "$whole Jt"
        }
        value >= 1_000L -> "${value / 1_000L}rb"
        else -> value.toString()
    }
}

internal fun computeSharePercentages(amounts: List<Long>): List<Int> {
    if (amounts.isEmpty()) return emptyList()
    val positive = amounts.map { it.coerceAtLeast(0L) }
    val total = positive.sum()
    if (total <= 0L) return positive.map { 0 }

    val exacts = positive.map { it.toDouble() * 100.0 / total.toDouble() }
    val floors = exacts.map { it.toInt() }.toMutableList()
    val remainingPoints = (100 - floors.sum()).coerceAtLeast(0)
    val rankedIndices = exacts.indices.sortedWith(
        compareByDescending<Int> { exacts[it] - floors[it] }
            .thenByDescending { positive[it] }
            .thenBy { it }
    )
    for (i in 0 until minOf(remainingPoints, rankedIndices.size)) {
        floors[rankedIndices[i]] += 1
    }
    return floors
}

internal fun computePocketStatus(spent: Long, limit: Long): Triple<String, Color, Color> {
    val ratio = if (limit > 0) spent.toFloat() / limit.toFloat() else 0f
    val percent = (ratio * 100).toInt().coerceAtLeast(0)
    return when {
        ratio >= 1.0f -> Triple("Overbudget", Color(0xFFDC2626), Color(0xFFFFE4E6))
        ratio >= 0.8f -> Triple("Waspada ($percent%)", Color(0xFFD97706), Color(0xFFFEF3C7))
        else -> Triple("Aman ($percent%)", SakuEmerald, Color(0xFFE8F8F2))
    }
}

internal fun categoryLabelId(categoryType: CategoryType): String = when (categoryType) {
    CategoryType.FOOD -> "Makan & Minum"
    CategoryType.TRANSPORT -> "Transportasi"
    CategoryType.ENTERTAINMENT -> "Hiburan"
    CategoryType.INCOME -> "Pemasukan"
    CategoryType.GENERAL -> "Umum"
}

internal fun assetClassColors(assetClass: AssetClass): Pair<Color, Color> = when (assetClass) {
    AssetClass.CASH -> Color(0xFF2563EB) to Color(0xFFEFF6FF)
    AssetClass.EMERGENCY -> SakuEmerald to Color(0xFFECFDF5)
    AssetClass.INVESTMENT -> Color(0xFFD97706) to Color(0xFFFEF3C7)
    AssetClass.CASH_RESERVE -> Color(0xFF7C3AED) to Color(0xFFF5F3FF)
}
