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
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.ui.theme.SakuPurpleBg
import com.saku.app.util.SakuDateUtils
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
import java.io.OutputStreamWriter
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs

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
        pocketName: String = "Kebutuhan Pokok",
        dateText: String = SakuDateUtils.currentFormattedDateTime(),
        notes: String = "",
        method: String = "Manual"
    )

    fun recordTransaction(
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType = CategoryType.GENERAL,
        pocketName: String = "Kebutuhan Pokok",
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

    fun exportTransactionsCsv(
        context: Context,
        transactions: List<TransactionItem>? = null,
        periodName: String = "Semua Periode"
    ): Uri?
}

class DefaultDataRepository internal constructor(
    private val dao: SakuDao? = null,
    private val prefs: AppPreferences? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : DataRepository {

    private val dbDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val dbScope = CoroutineScope(SupervisorJob() + dbDispatcher)

    private var currentUserName = prefs?.userName?.value ?: "Damar Pratama"

    // Master Pockets
    private val _pocketsList = MutableStateFlow(defaultSeedPockets())

    // Master Transactions (aligned 1:1 with pocket spent totals for Nov 2026)
    private val _transactionsList = MutableStateFlow(defaultSeedTransactions())

    // Master Assets
    private val _assetsList = MutableStateFlow(defaultSeedAssets())

    init {
        if (dao != null) {
            runBlocking(Dispatchers.IO) {
                val existingPockets = dao.getAllPockets()
                val existingTxs = dao.getAllTransactions()
                val existingAssets = dao.getAllAssets()
                val alreadySeeded = prefs?.isDatabaseSeeded() == true ||
                    existingPockets.isNotEmpty() || existingTxs.isNotEmpty() || existingAssets.isNotEmpty()

                if (!alreadySeeded) {
                    dao.upsertPockets(_pocketsList.value.mapIndexed { idx, p -> p.toEntity(idx) })
                    dao.upsertTransactions(_transactionsList.value.map { it.toEntity() })
                    dao.upsertAssets(_assetsList.value.mapIndexed { idx, a -> a.toEntity(idx) })
                    prefs?.markDatabaseSeeded()
                } else {
                    _pocketsList.value = existingPockets.map { it.toModel() }
                    _transactionsList.value = existingTxs.map { it.toModel() }
                    _assetsList.value = existingAssets.map { it.toModel() }
                    prefs?.markDatabaseSeeded()
                }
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
        val itemShares = computePercentages(assets.map { it.amount })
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
        val classShares = computePercentages(classTotals)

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

    private fun computePercentages(amounts: List<Long>): List<Int> {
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

    private fun computePocketStatus(spent: Long, limit: Long): Triple<String, Color, Color> {
        val ratio = if (limit > 0) spent.toFloat() / limit.toFloat() else 0f
        val percent = (ratio * 100).toInt().coerceAtLeast(0)
        return when {
            ratio >= 1.0f -> Triple("Overbudget", Color(0xFFDC2626), Color(0xFFFFE4E6))
            ratio >= 0.8f -> Triple("Waspada ($percent%)", Color(0xFFD97706), Color(0xFFFEF3C7))
            else -> Triple("Aman ($percent%)", SakuEmerald, Color(0xFFE8F8F2))
        }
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
        val newId = "tx_${System.currentTimeMillis()}_${(_transactionsList.value.size + 1)}"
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
        val newId = "p_${System.currentTimeMillis()}"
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
        return when (assetClass) {
            AssetClass.CASH -> Quad(Color(0xFF2563EB), Color(0xFFEFF6FF), Color(0xFF2563EB), Color(0xFFEFF6FF))
            AssetClass.EMERGENCY -> Quad(SakuEmerald, Color(0xFFECFDF5), SakuEmerald, Color(0xFFECFDF5))
            AssetClass.INVESTMENT -> Quad(Color(0xFFD97706), Color(0xFFFEF3C7), Color(0xFFD97706), Color(0xFFFEF3C7))
            AssetClass.CASH_RESERVE -> Quad(Color(0xFF7C3AED), Color(0xFFF5F3FF), Color(0xFF7C3AED), Color(0xFFF5F3FF))
        }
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
        val newId = "a_${System.currentTimeMillis()}"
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

    override fun exportTransactionsCsv(
        context: Context,
        transactions: List<TransactionItem>?,
        periodName: String
    ): Uri? {
        return try {
            val listToExport = transactions ?: _transactionsList.value
            val safePeriod = periodName.replace(" ", "_").replace("▾", "").trim()
            val cacheDir = File(context.cacheDir, "exports")
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val csvFile = File(cacheDir, "Rekap_Keuangan_SAKU_${safePeriod}.csv")

            val totalIncome = listToExport.filter { !it.isExpense }.sumOf { it.amount }
            val totalExpense = listToExport.filter { it.isExpense }.sumOf { abs(it.amount) }
            val netBalance = totalIncome - totalExpense

            FileOutputStream(csvFile).use { fos ->
                OutputStreamWriter(fos, Charsets.UTF_8).use { writer ->
                    writer.write("\uFEFF")
                    writer.write("LAPORAN KEUANGAN SAKU\n")
                    writer.write("Periode Laporan;$periodName\n")
                    writer.write("Total Pemasukan;Rp ${formatThousand(totalIncome)}\n")
                    writer.write("Total Pengeluaran;Rp ${formatThousand(totalExpense)}\n")
                    writer.write("Saldo Bersih;Rp ${formatThousand(netBalance)}\n")
                    writer.write("Jumlah Transaksi;${listToExport.size}\n\n")

                    writer.write("ID;Tanggal;Nama Transaksi;Kategori;Pos Kantong;Tipe;Nominal (Rp);Metode;Catatan\n")
                    listToExport.forEach { tx ->
                        val typeStr = if (tx.isExpense) "Pengeluaran" else "Pemasukan"
                        val safeTitle = tx.title.replace("\"", "\"\"").replace(";", ",")
                        val safeNotes = tx.notes.replace("\"", "\"\"").replace(";", ",")
                        val safeCat = tx.categoryType.name
                        val safePocket = tx.pocketName.replace("\"", "\"\"").replace(";", ",")
                        val safeMethod = tx.method.replace("\"", "\"\"").replace(";", ",")
                        writer.write("\"${tx.id}\";\"${tx.dateText}\";\"$safeTitle\";\"$safeCat\";\"$safePocket\";\"$typeStr\";${tx.amount};\"$safeMethod\";\"$safeNotes\"\n")
                    }
                    writer.flush()
                }
            }

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", csvFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun categoryLabelId(categoryType: CategoryType): String = when (categoryType) {
        CategoryType.FOOD -> "Makan & Minum"
        CategoryType.TRANSPORT -> "Transportasi"
        CategoryType.ENTERTAINMENT -> "Hiburan"
        CategoryType.INCOME -> "Pemasukan"
        CategoryType.GENERAL -> "Umum"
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
                    DefaultDataRepository(dao = dao, prefs = prefs).also { instance = it }
                } else {
                    DefaultDataRepository().also { instance = it }
                }
            }
        }

        private fun defaultSeedPockets(): List<PocketDetailItem> = listOf(
            PocketDetailItem(
                id = "p1",
                name = "Kebutuhan Pokok",
                category = PocketCategory.POKOK,
                spent = 1500000L,
                limit = 2000000L,
                remaining = 500000L,
                statusText = "Aman (75%)",
                statusColor = SakuEmerald,
                statusBg = Color(0xFFE8F8F2),
                accentColor = SakuAmber,
                bgColor = SakuAmberBg,
                categoryType = CategoryType.FOOD
            ),
            PocketDetailItem(
                id = "p2",
                name = "Transportasi",
                category = PocketCategory.POKOK,
                spent = 480000L,
                limit = 800000L,
                remaining = 320000L,
                statusText = "Aman (60%)",
                statusColor = SakuEmerald,
                statusBg = Color(0xFFE8F8F2),
                accentColor = SakuBlue,
                bgColor = SakuBlueBg,
                categoryType = CategoryType.TRANSPORT
            ),
            PocketDetailItem(
                id = "p3",
                name = "Dana Darurat",
                category = PocketCategory.DARURAT,
                spent = 250000L,
                limit = 1000000L,
                remaining = 750000L,
                statusText = "Aman (25%)",
                statusColor = SakuEmerald,
                statusBg = Color(0xFFE8F8F2),
                accentColor = Color(0xFF059669),
                bgColor = Color(0xFFECFDF5),
                categoryType = CategoryType.GENERAL
            ),
            PocketDetailItem(
                id = "p4",
                name = "Tabungan Masa Depan",
                category = PocketCategory.TABUNGAN,
                spent = 600000L,
                limit = 1000000L,
                remaining = 400000L,
                statusText = "Aman (60%)",
                statusColor = SakuEmerald,
                statusBg = Color(0xFFE8F8F2),
                accentColor = SakuBlue,
                bgColor = SakuBlueBg,
                categoryType = CategoryType.GENERAL
            ),
            PocketDetailItem(
                id = "p5",
                name = "Keinginan & Hiburan",
                category = PocketCategory.KEINGINAN,
                spent = 900000L,
                limit = 1000000L,
                remaining = 100000L,
                statusText = "Waspada (90%)",
                statusColor = Color(0xFFD97706),
                statusBg = Color(0xFFFEF3C7),
                accentColor = SakuPurple,
                bgColor = SakuPurpleBg,
                categoryType = CategoryType.ENTERTAINMENT
            )
        )

        private fun defaultSeedTransactions(): List<TransactionItem> = listOf(
            TransactionItem(
                id = "t6",
                title = "Langganan WiFi & Listrik",
                subtitle = "22 Nov • Umum",
                amount = -150000L,
                isExpense = true,
                categoryType = CategoryType.GENERAL,
                pocketName = "Kebutuhan Pokok",
                dateText = "22 Nov 2026, 11:20",
                method = "Auto Debit BCA",
                notes = "Tagihan Listrik PLN & Indihome",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t5",
                title = "Nonton Bioskop & Snack",
                subtitle = "20 Nov • Hiburan",
                amount = -120000L,
                isExpense = true,
                categoryType = CategoryType.ENTERTAINMENT,
                pocketName = "Keinginan & Hiburan",
                dateText = "20 Nov 2026, 19:45",
                method = "QRIS BCA",
                notes = "XXI Cinema Premiere & Popcorn",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t1",
                title = "Belanja Supermarket",
                subtitle = "18 Nov • Makan & Minum",
                amount = -450000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                dateText = "18 Nov 2026, 14:32",
                method = "OCR Scan Struk (Gemini AI)",
                notes = "Superindo - Bahan Makanan Bulanan",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t2",
                title = "Bensin Pertamax & Tol",
                subtitle = "15 Nov • Transportasi",
                amount = -180000L,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                dateText = "15 Nov 2026, 09:15",
                method = "Input Manual",
                notes = "Pengisian BBM Pertamax & Tol Cawang",
                assetId = "a4"
            ),
            TransactionItem(
                id = "t3",
                title = "Bonus Insentif Proyek",
                subtitle = "14 Nov • Pemasukan",
                amount = 300000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "Kas Likuid",
                dateText = "14 Nov 2026, 17:00",
                method = "Transfer Bank Masuk",
                notes = "Bonus Sprint Milestone SAKU",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t12",
                title = "Belanja Dapur & Makan Mingguan",
                subtitle = "12 Nov • Makan & Minum",
                amount = -900000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                dateText = "12 Nov 2026, 13:10",
                method = "Debit BCA",
                notes = "Stok bahan makanan & keperluan rumah tangga",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t13",
                title = "Komuter & Transport Harian",
                subtitle = "10 Nov • Transportasi",
                amount = -300000L,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                dateText = "10 Nov 2026, 08:40",
                method = "Kartu Uang Elektronik",
                notes = "KRL, MRT, dan ojek online",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t14",
                title = "Alokasi Cek Kesehatan",
                subtitle = "08 Nov • Umum",
                amount = -250000L,
                isExpense = true,
                categoryType = CategoryType.GENERAL,
                pocketName = "Dana Darurat",
                dateText = "08 Nov 2026, 16:20",
                method = "Transfer Bank",
                notes = "Pemeriksaan & obat cadangan darurat",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t15",
                title = "Setoran Tabungan Berjangka",
                subtitle = "05 Nov • Umum",
                amount = -600000L,
                isExpense = true,
                categoryType = CategoryType.GENERAL,
                pocketName = "Tabungan Masa Depan",
                dateText = "05 Nov 2026, 09:00",
                method = "Auto Debit BCA",
                notes = "Rutin bulanan tabungan masa depan",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t16",
                title = "Makan Malam & Hobi",
                subtitle = "04 Nov • Hiburan",
                amount = -780000L,
                isExpense = true,
                categoryType = CategoryType.ENTERTAINMENT,
                pocketName = "Keinginan & Hiburan",
                dateText = "04 Nov 2026, 20:15",
                method = "QRIS BCA",
                notes = "Hangout akhir pekan & langganan musik",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t4",
                title = "Gaji Bulanan Pokok",
                subtitle = "01 Nov • Pemasukan",
                amount = 6500000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "Kas Likuid",
                dateText = "01 Nov 2026, 10:00",
                method = "Payroll Transfer BCA",
                notes = "Gaji Pokok Karyawan",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t7",
                title = "Belanja Bulanan Superindo",
                subtitle = "25 Okt • Makan & Minum",
                amount = -420000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                dateText = "25 Okt 2026, 16:10",
                method = "Debit BCA",
                notes = "Kebutuhan Dapur & Sayuran",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t8",
                title = "Servis Motor & Ganti Oli",
                subtitle = "18 Okt • Transportasi",
                amount = -280000L,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                dateText = "18 Okt 2026, 10:30",
                method = "Tunai",
                notes = "Bengkel Resmi AHASS",
                assetId = "a4"
            ),
            TransactionItem(
                id = "t9",
                title = "Gaji Bulanan Pokok",
                subtitle = "01 Okt • Pemasukan",
                amount = 6500000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "Kas Likuid",
                dateText = "01 Okt 2026, 10:00",
                method = "Payroll Transfer BCA",
                notes = "Gaji Pokok Karyawan",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t10",
                title = "Makan Malam Restoran",
                subtitle = "20 Sep • Makan & Minum",
                amount = -350000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                dateText = "20 Sep 2026, 20:15",
                method = "QRIS BCA",
                notes = "Makan Bersama Keluarga",
                assetId = "a1"
            ),
            TransactionItem(
                id = "t11",
                title = "Gaji Bulanan Pokok",
                subtitle = "01 Sep • Pemasukan",
                amount = 6500000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "Kas Likuid",
                dateText = "01 Sep 2026, 10:00",
                method = "Payroll Transfer BCA",
                notes = "Gaji Pokok Karyawan",
                assetId = "a1"
            )
        )

        private fun defaultSeedAssets(): List<AssetItem> = listOf(
            AssetItem(
                id = "a1",
                name = "Rekening Bank Utama",
                institution = "Bank BCA • 5271-xxxx",
                amount = 10000000L,
                sharePercent = 35,
                badgeText = "Kas Likuid",
                badgeColor = Color(0xFF2563EB),
                badgeBg = Color(0xFFEFF6FF),
                accentColor = Color(0xFF2563EB),
                bgColor = Color(0xFFEFF6FF),
                assetClass = AssetClass.CASH,
                isLiquid = true,
                includeInBalance = true
            ),
            AssetItem(
                id = "a2",
                name = "Dana Darurat Likuid",
                institution = "Pasar Uang • Reksadana",
                amount = 8500000L,
                sharePercent = 30,
                badgeText = "Bunga ~5%",
                badgeColor = SakuEmerald,
                badgeBg = Color(0xFFECFDF5),
                accentColor = SakuEmerald,
                bgColor = Color(0xFFECFDF5),
                assetClass = AssetClass.EMERGENCY,
                isLiquid = true,
                includeInBalance = false
            ),
            AssetItem(
                id = "a3",
                name = "Investasi Emas & Saham",
                institution = "Bibit / Pluang Portofolio",
                amount = 7000000L,
                sharePercent = 25,
                badgeText = "+11.2% Untung",
                badgeColor = Color(0xFFD97706),
                badgeBg = Color(0xFFFEF3C7),
                accentColor = Color(0xFFD97706),
                bgColor = Color(0xFFFEF3C7),
                assetClass = AssetClass.INVESTMENT,
                isLiquid = false,
                includeInBalance = false
            ),
            AssetItem(
                id = "a4",
                name = "Simpanan Kas Cadangan",
                institution = "Dompet Fisik / Tunai",
                amount = 3000000L,
                sharePercent = 10,
                badgeText = "Tunai Aman",
                badgeColor = Color(0xFF7C3AED),
                badgeBg = Color(0xFFF5F3FF),
                accentColor = Color(0xFF7C3AED),
                bgColor = Color(0xFFF5F3FF),
                assetClass = AssetClass.CASH_RESERVE,
                isLiquid = true,
                includeInBalance = true
            )
        )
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
