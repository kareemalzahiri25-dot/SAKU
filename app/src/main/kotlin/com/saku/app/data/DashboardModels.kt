package com.saku.app.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.ui.theme.SakuPurpleBg

data class DashboardSummary(
    val userName: String = "",
    val totalBalance: Long = 0L,
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val includedAssetCount: Int = 0,
    val totalAssetCount: Int = 0,
    val totalAllAssets: Long = 0L,
    val pockets: List<PocketItem> = emptyList(),
    val recentTransactions: List<TransactionItem> = emptyList()
)

data class PocketItem(
    val id: String,
    val name: String,
    val spent: Long,
    val limit: Long,
    val remaining: Long,
    val spentText: String,
    val accentColor: Color,
    val bgColor: Color,
    val categoryType: CategoryType,
    @get:DrawableRes val iconRes: Int? = null
) {
    val progress: Float
        get() = if (limit > 0) (spent.toFloat() / limit.toFloat()).coerceIn(0f, 1f) else 0f
}

data class PocketFundingSource(
    val assetId: String,
    val allocatedAmount: Long,
    val spentAmount: Long = 0L
) {
    val remainingAmount: Long
        get() = (allocatedAmount - spentAmount).coerceAtLeast(0L)
}

data class AssetDeduction(
    val assetId: String,
    val amount: Long
)

enum class ExpenseSourceMode {
    POCKET,
    DIRECT_ASSET
}

data class TransactionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Long,
    val isExpense: Boolean,
    val categoryType: CategoryType,
    val pocketName: String = "",
    val dateText: String = "",
    val method: String = "Manual",
    val notes: String = "",
    val timestampMillis: Long = com.saku.app.util.SakuDateUtils.parseDateTextToMillis(dateText),
    val assetId: String = "",
    val receiptImagePath: String? = null,
    val isDirectAssetExpense: Boolean = false,
    val assetDeductions: List<AssetDeduction> = emptyList()
)

fun TransactionItem.toDetail(): com.saku.app.TransactionDetail {
    val catName = when (categoryType) {
        CategoryType.FOOD -> "Makan & Minum"
        CategoryType.TRANSPORT -> "Transportasi"
        CategoryType.ENTERTAINMENT -> "Hiburan"
        CategoryType.INCOME -> "Pemasukan"
        CategoryType.GENERAL -> "Umum"
    }
    return com.saku.app.TransactionDetail(
        id = id,
        title = title,
        amount = amount,
        category = catName,
        pocket = pocketName,
        date = dateText,
        method = method,
        notes = if (notes.isNotBlank()) notes else "Transaksi SAKU - $title",
        timestampMillis = timestampMillis,
        assetId = assetId,
        receiptImagePath = receiptImagePath,
        isDirectAssetExpense = isDirectAssetExpense
    )
}

enum class CategoryType {
    FOOD,
    TRANSPORT,
    ENTERTAINMENT,
    INCOME,
    GENERAL
}

// ==========================================
// POCKETS & ASSETS EXTENDED MODELS
// ==========================================

enum class PocketCategory(val label: String) {
    ALL("Semua"),
    POKOK("Pokok"),
    DARURAT("Darurat"),
    TABUNGAN("Tabungan"),
    KEINGINAN("Keinginan")
}

data class PocketDetailItem(
    val id: String,
    val name: String,
    val category: PocketCategory,
    val spent: Long,
    val limit: Long,
    val remaining: Long,
    val statusText: String,
    val statusColor: Color,
    val statusBg: Color,
    val accentColor: Color,
    val bgColor: Color,
    val categoryType: CategoryType = CategoryType.GENERAL,
    @get:DrawableRes val iconRes: Int? = null,
    val alertEnabled: Boolean = true,
    val resetCycle: String = "Setiap Tanggal 1 Awal Bulan",
    val fundingSources: List<PocketFundingSource> = emptyList(),
    val categoryId: String = category.name,
    val categoryLabel: String = ""
) {
    val progress: Float
        get() = if (limit > 0) (spent.toFloat() / limit.toFloat()).coerceIn(0f, 1f) else 0f
}

data class BudgetCategoryItem(
    val id: String,
    val name: String,
    val baseCategory: PocketCategory = PocketCategory.POKOK
)

data class BrandAssetLogo(
    val key: String,
    val label: String
)

data class PocketsOverviewData(
    val totalBudget: Long = 0L,
    val usedAmount: Long = 0L,
    val remainingQuota: Long = 0L,
    val percentUsed: Int = 0,
    val pockets: List<PocketDetailItem> = emptyList()
)

enum class AssetClass(val label: String) {
    CASH("Kas & Bank"),
    EMERGENCY("Darurat Likuid"),
    INVESTMENT("Investasi / Saham"),
    CASH_RESERVE("Tunai & Emas")
}

data class CustomAssetIcon(
    val id: String,
    val label: String,
    val imagePath: String,
    val createdAt: Long = 0L
)

data class AssetItem(
    val id: String,
    val name: String,
    val institution: String,
    val amount: Long,
    val sharePercent: Int,
    val badgeText: String,
    val badgeColor: Color,
    val badgeBg: Color,
    val accentColor: Color,
    val bgColor: Color,
    val assetClass: AssetClass,
    val isLiquid: Boolean = assetClass != AssetClass.INVESTMENT,
    val includeInBalance: Boolean = (assetClass == AssetClass.CASH || assetClass == AssetClass.CASH_RESERVE),
    val allocatedToPockets: Long = 0L,
    val availableForAllocation: Long = amount,
    val iconKey: String = "bank",
    val customIconPath: String? = null
)

data class AssetsOverviewData(
    val totalNetWorth: Long = 0L,
    val monthlyGrowth: String = "0%",
    val kasShare: Int = 0,
    val daruratShare: Int = 0,
    val investShare: Int = 0,
    val tunaiShare: Int = 0,
    val assets: List<AssetItem> = emptyList()
)
