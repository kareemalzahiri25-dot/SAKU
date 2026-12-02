package com.saku.app.data.local

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetDeduction
import com.saku.app.data.AssetItem
import com.saku.app.data.CategoryType
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.PocketFundingSource
import com.saku.app.data.TransactionItem
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "pockets")
data class PocketEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val spent: Long,
    val limitAmount: Long,
    val remaining: Long,
    val statusText: String,
    val statusColorArgb: Int,
    val statusBgArgb: Int,
    val accentColorArgb: Int,
    val bgColorArgb: Int,
    val categoryType: String,
    val iconRes: Int?,
    val alertEnabled: Boolean,
    val resetCycle: String,
    val sortOrder: Int,
    val fundingSourcesJson: String = "[]",
    val categoryId: String = "",
    val categoryLabel: String = ""
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val amount: Long,
    val isExpense: Boolean,
    val categoryType: String,
    val pocketName: String,
    val dateText: String,
    val method: String,
    val notes: String,
    val timestampMillis: Long,
    val assetId: String,
    val receiptImagePath: String?,
    val isDirectAssetExpense: Boolean = false,
    val assetDeductionsJson: String = "[]"
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val institution: String,
    val amount: Long,
    val sharePercent: Int,
    val badgeText: String,
    val badgeColorArgb: Int,
    val badgeBgArgb: Int,
    val accentColorArgb: Int,
    val bgColorArgb: Int,
    val assetClass: String,
    val isLiquid: Boolean,
    val includeInBalance: Boolean,
    val sortOrder: Int,
    val iconKey: String = "bank",
    val customIconPath: String? = null
)

internal fun encodeFundingSourcesJson(sources: List<PocketFundingSource>): String {
    val array = JSONArray()
    sources.forEach { src ->
        if (src.assetId.isNotBlank() && src.allocatedAmount > 0L) {
            array.put(
                JSONObject().apply {
                    put("assetId", src.assetId)
                    put("allocatedAmount", src.allocatedAmount)
                    put("spentAmount", src.spentAmount)
                }
            )
        }
    }
    return array.toString()
}

internal fun decodeFundingSourcesJson(raw: String): List<PocketFundingSource> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val assetId = obj.optString("assetId", "")
                val allocated = obj.optLong("allocatedAmount", 0L).coerceAtLeast(0L)
                val spent = obj.optLong("spentAmount", 0L).coerceAtLeast(0L)
                if (assetId.isNotBlank() && allocated > 0L) {
                    add(PocketFundingSource(assetId = assetId, allocatedAmount = allocated, spentAmount = spent))
                }
            }
        }
    }.getOrDefault(emptyList())
}

internal fun encodeAssetDeductionsJson(deductions: List<AssetDeduction>): String {
    val array = JSONArray()
    deductions.forEach { d ->
        if (d.assetId.isNotBlank() && d.amount > 0L) {
            array.put(
                JSONObject().apply {
                    put("assetId", d.assetId)
                    put("amount", d.amount)
                }
            )
        }
    }
    return array.toString()
}

internal fun decodeAssetDeductionsJson(raw: String): List<AssetDeduction> {
    if (raw.isBlank() || raw == "[]") return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val assetId = obj.optString("assetId", "")
                val amount = obj.optLong("amount", 0L).coerceAtLeast(0L)
                if (assetId.isNotBlank() && amount > 0L) {
                    add(AssetDeduction(assetId = assetId, amount = amount))
                }
            }
        }
    }.getOrDefault(emptyList())
}

fun PocketEntity.toModel(): PocketDetailItem {
    val parsedCategory = runCatching { PocketCategory.valueOf(category) }.getOrDefault(PocketCategory.POKOK)
    return PocketDetailItem(
        id = id,
        name = name,
        category = parsedCategory,
        spent = spent,
        limit = limitAmount,
        remaining = remaining,
        statusText = statusText,
        statusColor = Color(statusColorArgb),
        statusBg = Color(statusBgArgb),
        accentColor = Color(accentColorArgb),
        bgColor = Color(bgColorArgb),
        categoryType = runCatching { CategoryType.valueOf(categoryType) }.getOrDefault(CategoryType.GENERAL),
        iconRes = iconRes,
        alertEnabled = alertEnabled,
        resetCycle = resetCycle,
        fundingSources = decodeFundingSourcesJson(fundingSourcesJson),
        categoryId = categoryId.ifBlank { parsedCategory.name },
        categoryLabel = categoryLabel
    )
}

fun PocketDetailItem.toEntity(sortOrder: Int): PocketEntity = PocketEntity(
    id = id,
    name = name,
    category = category.name,
    spent = spent,
    limitAmount = limit,
    remaining = remaining,
    statusText = statusText,
    statusColorArgb = statusColor.toArgb(),
    statusBgArgb = statusBg.toArgb(),
    accentColorArgb = accentColor.toArgb(),
    bgColorArgb = bgColor.toArgb(),
    categoryType = categoryType.name,
    iconRes = iconRes,
    alertEnabled = alertEnabled,
    resetCycle = resetCycle,
    sortOrder = sortOrder,
    fundingSourcesJson = encodeFundingSourcesJson(fundingSources),
    categoryId = categoryId.ifBlank { category.name },
    categoryLabel = categoryLabel
)

fun TransactionEntity.toModel(): TransactionItem = TransactionItem(
    id = id,
    title = title,
    subtitle = subtitle,
    amount = amount,
    isExpense = isExpense,
    categoryType = runCatching { CategoryType.valueOf(categoryType) }.getOrDefault(CategoryType.GENERAL),
    pocketName = pocketName,
    dateText = dateText,
    method = method,
    notes = notes,
    timestampMillis = timestampMillis,
    assetId = assetId,
    receiptImagePath = receiptImagePath,
    isDirectAssetExpense = isDirectAssetExpense,
    assetDeductions = decodeAssetDeductionsJson(assetDeductionsJson)
)

fun TransactionItem.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    title = title,
    subtitle = subtitle,
    amount = amount,
    isExpense = isExpense,
    categoryType = categoryType.name,
    pocketName = pocketName,
    dateText = dateText,
    method = method,
    notes = notes,
    timestampMillis = timestampMillis,
    assetId = assetId,
    receiptImagePath = receiptImagePath,
    isDirectAssetExpense = isDirectAssetExpense,
    assetDeductionsJson = encodeAssetDeductionsJson(assetDeductions)
)

fun AssetEntity.toModel(): AssetItem = AssetItem(
    id = id,
    name = name,
    institution = institution,
    amount = amount,
    sharePercent = sharePercent,
    badgeText = badgeText,
    badgeColor = Color(badgeColorArgb),
    badgeBg = Color(badgeBgArgb),
    accentColor = Color(accentColorArgb),
    bgColor = Color(bgColorArgb),
    assetClass = runCatching { AssetClass.valueOf(assetClass) }.getOrDefault(AssetClass.CASH),
    isLiquid = isLiquid,
    includeInBalance = includeInBalance,
    iconKey = iconKey.ifBlank { "bank" },
    customIconPath = customIconPath?.takeIf { it.isNotBlank() }
)

fun AssetItem.toEntity(sortOrder: Int): AssetEntity = AssetEntity(
    id = id,
    name = name,
    institution = institution,
    amount = amount,
    sharePercent = sharePercent,
    badgeText = badgeText,
    badgeColorArgb = badgeColor.toArgb(),
    badgeBgArgb = badgeBg.toArgb(),
    accentColorArgb = accentColor.toArgb(),
    bgColorArgb = bgColor.toArgb(),
    assetClass = assetClass.name,
    isLiquid = isLiquid,
    includeInBalance = includeInBalance,
    sortOrder = sortOrder,
    iconKey = iconKey.ifBlank { "bank" },
    customIconPath = customIconPath?.takeIf { it.isNotBlank() }
)
