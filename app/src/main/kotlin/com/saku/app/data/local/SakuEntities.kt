package com.saku.app.data.local

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetItem
import com.saku.app.data.CategoryType
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.TransactionItem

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
    val sortOrder: Int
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
    val receiptImagePath: String?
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
    val sortOrder: Int
)

fun PocketEntity.toModel(): PocketDetailItem = PocketDetailItem(
    id = id,
    name = name,
    category = runCatching { PocketCategory.valueOf(category) }.getOrDefault(PocketCategory.POKOK),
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
    resetCycle = resetCycle
)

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
    sortOrder = sortOrder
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
    receiptImagePath = receiptImagePath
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
    receiptImagePath = receiptImagePath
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
    includeInBalance = includeInBalance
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
    sortOrder = sortOrder
)
