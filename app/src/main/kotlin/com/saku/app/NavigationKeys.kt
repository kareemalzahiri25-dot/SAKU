package com.saku.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Main : NavKey

@Serializable
data object Charts : NavKey

@Serializable
data class CategoryChartDetail(
    val categoryKey: String,
    val categoryTitle: String,
    val isExpense: Boolean,
    val rangeStartMillis: Long,
    val rangeEndMillis: Long
) : NavKey

@Serializable
data class PocketsAndAssets(val initialTab: Int = 0) : NavKey

@Serializable
data object CreatePocket : NavKey

@Serializable
data object AddAsset : NavKey

@Serializable
data class AddTransaction(val initialTab: Int = 0) : NavKey

@Serializable
data class Reports(val initialTab: Int = 0) : NavKey

@Serializable
data object MonthlyStatistics : NavKey

@Serializable
data object HomeDisplaySettings : NavKey

@Serializable
data object BudgetAnalysis : NavKey

@Serializable
data object BudgetSettings : NavKey

@Serializable
data object TransactionHistory : NavKey

@Serializable
data class TransactionDetail(
    val id: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val category: String = "",
    val pocket: String = "",
    val date: String = "",
    val method: String = "",
    val notes: String = "",
    val timestampMillis: Long = 0L,
    val assetId: String = "",
    val receiptImagePath: String? = null,
    val isDirectAssetExpense: Boolean = false
) : NavKey

@Serializable
data object Profile : NavKey

@Serializable
data object EditProfile : NavKey

@Serializable
data object GeminiApiConfig : NavKey

@Serializable
data object BalanceSources : NavKey

@Serializable
data object AssetIcons : NavKey

@Serializable
data object BudgetCategories : NavKey

@Serializable
data object Login : NavKey

@Serializable
data object Register : NavKey

@Serializable
data object ForgotPassword : NavKey

@Serializable
data object OtpVerification : NavKey
