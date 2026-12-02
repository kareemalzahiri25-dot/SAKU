package com.saku.app.data.seed

import androidx.compose.ui.graphics.Color
import com.saku.app.data.AssetClass
import com.saku.app.data.AssetDeduction
import com.saku.app.data.AssetItem
import com.saku.app.data.CategoryType
import com.saku.app.data.PocketCategory
import com.saku.app.data.PocketDetailItem
import com.saku.app.data.PocketFundingSource
import com.saku.app.data.TransactionItem
import com.saku.app.data.assetClassColors
import com.saku.app.data.categoryLabelId
import com.saku.app.data.computePocketStatus
import com.saku.app.data.computeSharePercentages
import com.saku.app.data.distributeSpentAcrossSources
import com.saku.app.ui.theme.SakuAmber
import com.saku.app.ui.theme.SakuAmberBg
import com.saku.app.ui.theme.SakuBlue
import com.saku.app.ui.theme.SakuBlueBg
import com.saku.app.ui.theme.SakuEmerald
import com.saku.app.ui.theme.SakuIcons
import com.saku.app.ui.theme.SakuMintLight
import com.saku.app.ui.theme.SakuPurple
import com.saku.app.ui.theme.SakuPurpleBg
import com.saku.app.util.SakuDateUtils
import java.util.Calendar
import kotlin.math.abs

/**
 * Kumpulan dataset dummy lengkap untuk demo & evaluasi aplikasi SAKU.
 */
data class SakuDummyDataset(
    val defaultUserName: String,
    val defaultUserEmail: String,
    val assets: List<AssetItem>,
    val pockets: List<PocketDetailItem>,
    val transactions: List<TransactionItem>,
    val supermarketDateText: String,
    val cafeDateText: String
)

/**
 * Factory pembuat data dummy deterministik yang tanggalnya dihitung secara dinamis
 * relatif terhadap [nowMillis] agar grafik, saldo, dan kuota kantong selalu sinkron
 * dengan bulan & tahun perangkat saat ini.
 */
object SakuDummyDataFactory {

    const val DEFAULT_USER_NAME = "Nadia Kusuma"
    const val DEFAULT_USER_EMAIL = "nadia.kusuma@saku.id"

    const val ASSET_BCA_ID = "dummy_a_bca"
    const val ASSET_EWALLET_ID = "dummy_a_ewallet"
    const val ASSET_RDPU_ID = "dummy_a_rdpu"
    const val ASSET_INVEST_ID = "dummy_a_invest"
    const val ASSET_GOLD_ID = "dummy_a_gold"

    const val TX_SUPERMARKET_ID = "dummy_t_cur_exp_1"
    const val TX_CAFE_ID = "dummy_t_cur_exp_2"

    private data class PocketSeedSpec(
        val id: String,
        val name: String,
        val category: PocketCategory,
        val limit: Long,
        val accentColor: Color,
        val bgColor: Color,
        val categoryType: CategoryType,
        val iconRes: Int,
        val alertEnabled: Boolean,
        val resetCycle: String,
        val fundingSources: List<PocketFundingSource>
    )

    private data class CurrentTxSpec(
        val id: String,
        val title: String,
        val amount: Long,
        val isExpense: Boolean,
        val categoryType: CategoryType,
        val pocketName: String,
        val assetId: String,
        val method: String,
        val notes: String,
        val receiptImagePath: String? = null
    )

    private data class HistoricalMonthSpec(
        val monthsAgo: Int,
        val incomeAmount: Long,
        val foodExpense: Long,
        val transportExpense: Long,
        val entertainmentExpense: Long,
        val generalExpense: Long
    )

    fun create(
        nowMillis: Long = System.currentTimeMillis(),
        supermarketReceiptPath: String? = null,
        cafeReceiptPath: String? = null
    ): SakuDummyDataset {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH) + 1

        val assets = buildAssets()
        val currentTxSpecs = listOf(
            CurrentTxSpec(
                id = "dummy_t_cur_inc_1",
                title = "Gaji Bulanan Pokok",
                amount = 8_500_000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "",
                assetId = ASSET_BCA_ID,
                method = "Transfer Bank",
                notes = "Gaji bulanan bersih masuk ke rekening utama BCA"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_11",
                title = "Token Listrik & Air PDAM",
                amount = -445_000L,
                isExpense = true,
                categoryType = CategoryType.GENERAL,
                pocketName = "Tagihan & Utilitas",
                assetId = ASSET_BCA_ID,
                method = "Input Manual",
                notes = "Token listrik prabayar 200 kWh dan iuran air bulanan"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_12",
                title = "Tagihan Internet Fiber",
                amount = -250_000L,
                isExpense = true,
                categoryType = CategoryType.GENERAL,
                pocketName = "Tagihan & Utilitas",
                assetId = ASSET_BCA_ID,
                method = "Input Manual",
                notes = "Langganan WiFi rumah kecepatan 50 Mbps"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_5",
                title = "Bensin Pertamax & Tol",
                amount = -365_000L,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                assetId = ASSET_EWALLET_ID,
                method = "OCR Lokal (ML Kit)",
                notes = "Isi BBM full tank dan top up saldo kartu e-toll"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_3",
                title = "Belanja Sayur & Dapur",
                amount = -420_000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                assetId = ASSET_BCA_ID,
                method = "Input Manual",
                notes = "Belanja mingguan bahan segar: ayam, ikan, sayur mayur, dan buah"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_9",
                title = "Langganan Streaming & Musik",
                amount = -190_000L,
                isExpense = true,
                categoryType = CategoryType.ENTERTAINMENT,
                pocketName = "Keinginan & Hiburan",
                assetId = ASSET_EWALLET_ID,
                method = "Input Manual",
                notes = "Tagihan bulanan platform video streaming dan musik"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_6",
                title = "Ojek Online & Commuter",
                amount = -210_000L,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                assetId = ASSET_EWALLET_ID,
                method = "Input Manual",
                notes = "Mobilitas harian kantor dan stasiun"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_13",
                title = "Apotek & Vitamin Harian",
                amount = -250_000L,
                isExpense = true,
                categoryType = CategoryType.GENERAL,
                pocketName = "Dana Darurat",
                assetId = ASSET_RDPU_ID,
                method = "OCR Lokal (ML Kit)",
                notes = "Pembelian multivitamin, perlengkapan P3K, dan obat cadangan"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_8",
                title = "Nonton Bioskop & Jajan",
                amount = -270_000L,
                isExpense = true,
                categoryType = CategoryType.ENTERTAINMENT,
                pocketName = "Keinginan & Hiburan",
                assetId = ASSET_BCA_ID,
                method = "Input Manual",
                notes = "Tiket bioskop dua orang beserta popcorn caramel"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_7",
                title = "Servis Rutin & Ganti Oli",
                amount = -200_000L,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                assetId = ASSET_EWALLET_ID,
                method = "Input Manual",
                notes = "Perawatan berkala kendaraan harian"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_inc_2",
                title = "Fee Proyek Desain UI",
                amount = 1_250_000L,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "",
                assetId = ASSET_EWALLET_ID,
                method = "Input Manual",
                notes = "Pembayaran termin akhir proyek freelance desain aplikasi"
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_4",
                title = "Makan Malam Keluarga",
                amount = -300_000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                assetId = ASSET_BCA_ID,
                method = "Input Manual",
                notes = "Makan malam bersama keluarga di restoran terdekat"
            ),
            CurrentTxSpec(
                id = TX_CAFE_ID,
                title = "Makan Siang & Kopi",
                amount = -145_000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                assetId = ASSET_BCA_ID,
                method = "OCR Lokal (ML Kit)",
                notes = "Paket makan siang ayam bakar dan dua es kopi susu gula aren",
                receiptImagePath = cafeReceiptPath
            ),
            CurrentTxSpec(
                id = "dummy_t_cur_exp_10",
                title = "Hangout Kafe Akhir Pekan",
                amount = -460_000L,
                isExpense = true,
                categoryType = CategoryType.ENTERTAINMENT,
                pocketName = "Keinginan & Hiburan",
                assetId = ASSET_BCA_ID,
                method = "Gemini Vision AI",
                notes = "Ngopi sore dan dessert bersama rekan kerja"
            ),
            CurrentTxSpec(
                id = TX_SUPERMARKET_ID,
                title = "Belanja Supermarket",
                amount = -685_000L,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                assetId = ASSET_BCA_ID,
                method = "Gemini Vision AI",
                notes = "Belanja kebutuhan bulanan: beras, minyak goreng, susu, sayur & sabun",
                receiptImagePath = supermarketReceiptPath
            )
        )

        val currentTimestamps = buildCurrentMonthTimestamps(
            nowMillis = nowMillis,
            count = currentTxSpecs.size
        )

        val currentTransactions = currentTxSpecs.mapIndexed { idx, spec ->
            createTransactionItem(
                id = spec.id,
                title = spec.title,
                amount = spec.amount,
                isExpense = spec.isExpense,
                categoryType = spec.categoryType,
                pocketName = spec.pocketName,
                timestampMillis = currentTimestamps[idx],
                assetId = spec.assetId,
                method = spec.method,
                notes = spec.notes,
                receiptImagePath = spec.receiptImagePath
            )
        }

        val historicalTransactions = buildHistoricalTransactions(
            currentYear = currentYear,
            currentMonth = currentMonth
        )

        val allTransactions = (currentTransactions + historicalTransactions)
            .sortedByDescending { it.timestampMillis }

        val pockets = buildPockets(currentTransactions)

        val supermarketDate = currentTransactions.first { it.id == TX_SUPERMARKET_ID }.dateText
        val cafeDate = currentTransactions.first { it.id == TX_CAFE_ID }.dateText

        return SakuDummyDataset(
            defaultUserName = DEFAULT_USER_NAME,
            defaultUserEmail = DEFAULT_USER_EMAIL,
            assets = assets,
            pockets = pockets,
            transactions = allTransactions,
            supermarketDateText = supermarketDate,
            cafeDateText = cafeDate
        )
    }

    private fun buildAssets(): List<AssetItem> {
        data class AssetSeedSpec(
            val id: String,
            val name: String,
            val institution: String,
            val amount: Long,
            val badgeText: String,
            val assetClass: AssetClass,
            val isLiquid: Boolean,
            val includeInBalance: Boolean,
            val iconKey: String
        )

        val specs = listOf(
            AssetSeedSpec(ASSET_BCA_ID, "BCA Tahapan Utama", "Bank Central Asia • •••• 4821", 12_450_000L, "Kas Likuid", AssetClass.CASH, isLiquid = true, includeInBalance = true, iconKey = "bank"),
            AssetSeedSpec(ASSET_EWALLET_ID, "GoPay & QRIS Harian", "Dompet Digital • 0812-••••-9034", 1_850_000L, "0% (Kas)", AssetClass.CASH, isLiquid = true, includeInBalance = true, iconKey = "gopay"),
            AssetSeedSpec(ASSET_RDPU_ID, "Bibit Reksadana Pasar Uang", "Sucorinvest Money Market", 15_000_000L, "Bunga ~5%", AssetClass.EMERGENCY, isLiquid = true, includeInBalance = false, iconKey = "invest"),
            AssetSeedSpec(ASSET_INVEST_ID, "Portofolio Saham & Obligasi", "BBCA, BMRI & SBN ORI", 18_500_000L, "+11.2% Untung", AssetClass.INVESTMENT, isLiquid = false, includeInBalance = false, iconKey = "invest"),
            AssetSeedSpec(ASSET_GOLD_ID, "Emas Antam & Kas Tunai", "Pegadaian Digital & Dompet", 6_200_000L, "Tunai Aman", AssetClass.CASH_RESERVE, isLiquid = true, includeInBalance = true, iconKey = "gold")
        )

        val shares = computeSharePercentages(specs.map { it.amount })
        return specs.mapIndexed { idx, spec ->
            val (accentColor, bgColor) = assetClassColors(spec.assetClass)
            AssetItem(
                id = spec.id,
                name = spec.name,
                institution = spec.institution,
                amount = spec.amount,
                sharePercent = shares[idx],
                badgeText = spec.badgeText,
                badgeColor = accentColor,
                badgeBg = bgColor,
                accentColor = accentColor,
                bgColor = bgColor,
                assetClass = spec.assetClass,
                isLiquid = spec.isLiquid,
                includeInBalance = spec.includeInBalance,
                iconKey = spec.iconKey
            )
        }
    }

    private fun buildPockets(currentMonthTxs: List<TransactionItem>): List<PocketDetailItem> {
        val specs = listOf(
            PocketSeedSpec(
                id = "dummy_p_pokok",
                name = "Kebutuhan Pokok",
                category = PocketCategory.POKOK,
                limit = 2_500_000L,
                accentColor = SakuAmber,
                bgColor = SakuAmberBg,
                categoryType = CategoryType.FOOD,
                iconRes = SakuIcons.Groceries,
                alertEnabled = true,
                resetCycle = "Setiap Tanggal 1 Awal Bulan",
                fundingSources = listOf(
                    PocketFundingSource(ASSET_BCA_ID, 2_000_000L),
                    PocketFundingSource(ASSET_EWALLET_ID, 500_000L)
                )
            ),
            PocketSeedSpec(
                id = "dummy_p_transport",
                name = "Transportasi",
                category = PocketCategory.POKOK,
                limit = 900_000L,
                accentColor = SakuBlue,
                bgColor = SakuBlueBg,
                categoryType = CategoryType.TRANSPORT,
                iconRes = SakuIcons.Transport,
                alertEnabled = true,
                resetCycle = "Setiap Tanggal 1 Awal Bulan",
                fundingSources = listOf(
                    PocketFundingSource(ASSET_EWALLET_ID, 900_000L)
                )
            ),
            PocketSeedSpec(
                id = "dummy_p_keinginan",
                name = "Keinginan & Hiburan",
                category = PocketCategory.KEINGINAN,
                limit = 800_000L,
                accentColor = SakuPurple,
                bgColor = SakuPurpleBg,
                categoryType = CategoryType.ENTERTAINMENT,
                iconRes = SakuIcons.Entertainment,
                alertEnabled = true,
                resetCycle = "Setiap Tanggal 1 Awal Bulan",
                fundingSources = listOf(
                    PocketFundingSource(ASSET_EWALLET_ID, 400_000L),
                    PocketFundingSource(ASSET_BCA_ID, 400_000L)
                )
            ),
            PocketSeedSpec(
                id = "dummy_p_tagihan",
                name = "Tagihan & Utilitas",
                category = PocketCategory.POKOK,
                limit = 1_200_000L,
                accentColor = Color(0xFF4B5563),
                bgColor = Color(0xFFF3F4F6),
                categoryType = CategoryType.GENERAL,
                iconRes = SakuIcons.Bills,
                alertEnabled = true,
                resetCycle = "Setiap Tanggal 1 Awal Bulan",
                fundingSources = listOf(
                    PocketFundingSource(ASSET_BCA_ID, 1_200_000L)
                )
            ),
            PocketSeedSpec(
                id = "dummy_p_darurat",
                name = "Dana Darurat",
                category = PocketCategory.DARURAT,
                limit = 1_000_000L,
                accentColor = Color(0xFF059669),
                bgColor = Color(0xFFECFDF5),
                categoryType = CategoryType.GENERAL,
                iconRes = SakuIcons.Health,
                alertEnabled = true,
                resetCycle = "Setiap Tanggal 1 Awal Bulan",
                fundingSources = listOf(
                    PocketFundingSource(ASSET_RDPU_ID, 1_000_000L)
                )
            ),
            PocketSeedSpec(
                id = "dummy_p_tabungan",
                name = "Tabungan Masa Depan",
                category = PocketCategory.TABUNGAN,
                limit = 2_000_000L,
                accentColor = SakuEmerald,
                bgColor = SakuMintLight,
                categoryType = CategoryType.GENERAL,
                iconRes = SakuIcons.Savings,
                alertEnabled = false,
                resetCycle = "Setiap Tanggal 25 (Gajian)",
                fundingSources = listOf(
                    PocketFundingSource(ASSET_GOLD_ID, 2_000_000L)
                )
            )
        )

        return specs.map { spec ->
            val pocketTxs = currentMonthTxs
                .filter { it.isExpense && it.pocketName.equals(spec.name, ignoreCase = true) }
            val spent = pocketTxs.sumOf { abs(it.amount) }
            val remaining = (spec.limit - spent).coerceAtLeast(0L)
            val (statusText, statusColor, statusBg) = computePocketStatus(spent, spec.limit)
            val distributedSources = distributeSpentByAssetTransactions(
                totalSpent = spent,
                sources = spec.fundingSources,
                pocketTxs = pocketTxs
            )
            PocketDetailItem(
                id = spec.id,
                name = spec.name,
                category = spec.category,
                spent = spent,
                limit = spec.limit,
                remaining = remaining,
                statusText = statusText,
                statusColor = statusColor,
                statusBg = statusBg,
                accentColor = spec.accentColor,
                bgColor = spec.bgColor,
                categoryType = spec.categoryType,
                iconRes = spec.iconRes,
                alertEnabled = spec.alertEnabled,
                resetCycle = spec.resetCycle,
                fundingSources = distributedSources,
                categoryId = spec.category.name,
                categoryLabel = spec.category.label
            )
        }
    }

    private fun distributeSpentByAssetTransactions(
        totalSpent: Long,
        sources: List<PocketFundingSource>,
        pocketTxs: List<TransactionItem>
    ): List<PocketFundingSource> {
        if (sources.isEmpty()) return emptyList()
        val directSpentByAsset = mutableMapOf<String, Long>()
        pocketTxs.forEach { tx ->
            if (tx.assetId.isNotBlank()) {
                directSpentByAsset[tx.assetId] = (directSpentByAsset[tx.assetId] ?: 0L) + abs(tx.amount)
            }
        }
        val spentMap = linkedMapOf<String, Long>()
        var unattributedSpent = totalSpent.coerceAtLeast(0L)
        sources.forEach { src ->
            val alloc = src.allocatedAmount.coerceAtLeast(0L)
            val direct = directSpentByAsset[src.assetId] ?: 0L
            val absorbed = minOf(direct, alloc, unattributedSpent)
            spentMap[src.assetId] = absorbed
            unattributedSpent -= absorbed
        }
        if (unattributedSpent > 0L) {
            sources.forEach { src ->
                val alloc = src.allocatedAmount.coerceAtLeast(0L)
                val already = spentMap[src.assetId] ?: 0L
                val extra = minOf(unattributedSpent, (alloc - already).coerceAtLeast(0L))
                if (extra > 0L) {
                    spentMap[src.assetId] = already + extra
                    unattributedSpent -= extra
                }
            }
        }
        return sources.map { src ->
            val alloc = src.allocatedAmount.coerceAtLeast(0L)
            src.copy(allocatedAmount = alloc, spentAmount = spentMap[src.assetId] ?: 0L)
        }
    }

    /**
     * Menghasilkan timestamp berurutan naik di bulan berjalan dan selalu <= [nowMillis].
     */
    private fun buildCurrentMonthTimestamps(nowMillis: Long, count: Int): List<Long> {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = nowCal.get(Calendar.YEAR)
        val month0 = nowCal.get(Calendar.MONTH)
        val today = nowCal.get(Calendar.DAY_OF_MONTH)

        val startOfMonthMillis = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month0)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // Jika hari ini tanggal 1, sebar di dalam rentang [00:00 .. nowMillis] agar tetap masuk bulan berjalan
        if (today <= 1) {
            val span = (nowMillis - startOfMonthMillis).coerceAtLeast(0L)
            return (0 until count).map { idx ->
                val offset = if (span > 0L) (span * (idx + 1L)) / (count + 1L) else 0L
                (startOfMonthMillis + offset).coerceIn(startOfMonthMillis, nowMillis)
            }
        }

        // Jika hari >= 2, sebar alami dari tanggal 1 sampai hari ini (maksimal jam saat ini)
        val daytimeSlots = listOf(
            8 to 45, 10 to 15, 12 to 20, 14 to 10, 16 to 35,
            18 to 15, 19 to 30, 9 to 20, 11 to 40, 13 to 50,
            15 to 25, 17 to 5, 18 to 55, 20 to 10, 21 to 0
        )

        val raw = (0 until count).map { idx ->
            val targetDay = if (idx == 0) {
                1
            } else {
                1 + ((idx * (today - 1)) / (count - 1).coerceAtLeast(1))
            }.coerceIn(1, today)

            val (hour, minute) = daytimeSlots[idx % daytimeSlots.size]
            val candidate = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month0)
                set(Calendar.DAY_OF_MONTH, targetDay)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            if (candidate > nowMillis) {
                // Pastikan tidak pernah melebihi nowMillis dan tetap di bulan yang sama
                val backOff = ((count - idx) * 60_000L)
                (nowMillis - backOff).coerceAtLeast(startOfMonthMillis)
            } else {
                candidate
            }
        }.sorted()

        return raw.map { it.coerceIn(startOfMonthMillis, nowMillis) }
    }

    private fun buildHistoricalTransactions(
        currentYear: Int,
        currentMonth: Int
    ): List<TransactionItem> {
        val result = mutableListOf<TransactionItem>()

        // 1. Lima bulan terakhir sebelum bulan berjalan (mengisi grafik tren 6 bulan)
        val monthSpecs = listOf(
            HistoricalMonthSpec(1, 8_500_000L, 1_860_000L, 820_000L, 980_000L, 800_000L),
            HistoricalMonthSpec(2, 8_500_000L, 2_140_000L, 950_000L, 1_300_000L, 850_000L),
            HistoricalMonthSpec(3, 8_500_000L, 1_620_000L, 740_000L, 860_000L, 700_000L),
            HistoricalMonthSpec(4, 8_500_000L, 1_950_000L, 880_000L, 1_150_000L, 800_000L),
            HistoricalMonthSpec(5, 8_500_000L, 1_700_000L, 750_000L, 550_000L, 650_000L)
        )

        val coveredMonthsInCurrentYear = mutableSetOf(currentMonth)

        monthSpecs.forEach { spec ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, currentYear)
                set(Calendar.MONTH, (currentMonth - 1).coerceIn(0, 11))
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -spec.monthsAgo)
            }
            val targetYear = cal.get(Calendar.YEAR)
            val targetMonth1 = cal.get(Calendar.MONTH) + 1
            if (targetYear == currentYear) {
                coveredMonthsInCurrentYear.add(targetMonth1)
            }
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

            val suffix = "m${spec.monthsAgo}"
            result += createTransactionItem(
                id = "dummy_t_${suffix}_inc",
                title = "Gaji Bulanan Pokok",
                amount = spec.incomeAmount,
                isExpense = false,
                categoryType = CategoryType.INCOME,
                pocketName = "Kas Likuid",
                timestampMillis = buildMillis(targetYear, targetMonth1, 2, 9, 15),
                assetId = ASSET_BCA_ID,
                method = "Transfer Bank",
                notes = "Pemasukan gaji bulanan periode sebelumnya"
            )
            result += createTransactionItem(
                id = "dummy_t_${suffix}_food",
                title = "Belanja Supermarket",
                amount = -spec.foodExpense,
                isExpense = true,
                categoryType = CategoryType.FOOD,
                pocketName = "Kebutuhan Pokok",
                timestampMillis = buildMillis(targetYear, targetMonth1, minOf(12, maxDay), 16, 20),
                assetId = ASSET_BCA_ID,
                method = "OCR Lokal (ML Kit)",
                notes = "Rekap belanja kebutuhan pangan bulanan"
            )
            result += createTransactionItem(
                id = "dummy_t_${suffix}_trans",
                title = "Bensin Pertamax & Tol",
                amount = -spec.transportExpense,
                isExpense = true,
                categoryType = CategoryType.TRANSPORT,
                pocketName = "Transportasi",
                timestampMillis = buildMillis(targetYear, targetMonth1, minOf(19, maxDay), 11, 5),
                assetId = ASSET_EWALLET_ID,
                method = "Input Manual",
                notes = "Biaya BBM, parkir, dan transportasi komuter"
            )
            result += createTransactionItem(
                id = "dummy_t_${suffix}_ent",
                title = "Nonton Bioskop & Jajan",
                amount = -spec.entertainmentExpense,
                isExpense = true,
                categoryType = CategoryType.ENTERTAINMENT,
                pocketName = "Keinginan & Hiburan",
                timestampMillis = buildMillis(targetYear, targetMonth1, minOf(24, maxDay), 19, 40),
                assetId = ASSET_EWALLET_ID,
                method = "Input Manual",
                notes = "Hiburan akhir pekan dan langganan digital"
            )
            // Khusus M-1 ditempatkan pada hari terakhir bulan agar ikut mengisi grafik Mingguan saat awal bulan baru
            val generalDay = if (spec.monthsAgo == 1) maxDay else minOf(26, maxDay)
            result += createTransactionItem(
                id = "dummy_t_${suffix}_gen",
                title = "Token Listrik & Internet",
                amount = -spec.generalExpense,
                isExpense = true,
                categoryType = CategoryType.GENERAL,
                pocketName = "Tagihan & Utilitas",
                timestampMillis = buildMillis(targetYear, targetMonth1, generalDay, 14, 30),
                assetId = ASSET_BCA_ID,
                method = "Input Manual",
                notes = "Pembayaran utilitas listrik, air, dan internet bulanan"
            )
        }

        // 2. Kuartal awal di tahun berjalan yang belum tercakup M-5..M (agar grafik Tahunan Q1-Q4 lengkap)
        val currentQuarter = ((currentMonth - 1) / 3) + 1
        val quarterRepresentativeMonths = listOf(1 to 2, 2 to 5, 3 to 8, 4 to 11)
        quarterRepresentativeMonths.forEach { (q, repMonth) ->
            if (q < currentQuarter && repMonth !in coveredMonthsInCurrentYear) {
                val qPrefix = "q$q"
                result += createTransactionItem(
                    id = "dummy_t_${qPrefix}_inc",
                    title = "Gaji Bulanan Pokok",
                    amount = 8_500_000L,
                    isExpense = false,
                    categoryType = CategoryType.INCOME,
                    pocketName = "Kas Likuid",
                    timestampMillis = buildMillis(currentYear, repMonth, 2, 9, 0),
                    assetId = ASSET_BCA_ID,
                    method = "Transfer Bank",
                    notes = "Pemasukan gaji bulanan kuartal $q"
                )
                result += createTransactionItem(
                    id = "dummy_t_${qPrefix}_food",
                    title = "Belanja Supermarket",
                    amount = if (q == 1) -2_150_000L else -2_400_000L,
                    isExpense = true,
                    categoryType = CategoryType.FOOD,
                    pocketName = "Kebutuhan Pokok",
                    timestampMillis = buildMillis(currentYear, repMonth, 14, 15, 30),
                    assetId = ASSET_BCA_ID,
                    method = "Input Manual",
                    notes = "Rekap belanja kebutuhan pokok kuartal $q"
                )
                result += createTransactionItem(
                    id = "dummy_t_${qPrefix}_gen",
                    title = "Tagihan Utilitas & BBM",
                    amount = if (q == 1) -1_700_000L else -1_900_000L,
                    isExpense = true,
                    categoryType = CategoryType.GENERAL,
                    pocketName = "Tagihan & Utilitas",
                    timestampMillis = buildMillis(currentYear, repMonth, 21, 18, 10),
                    assetId = ASSET_BCA_ID,
                    method = "Input Manual",
                    notes = "Tagihan rumah tangga dan transportasi kuartal $q"
                )
            }
        }

        return result
    }

    private fun createTransactionItem(
        id: String,
        title: String,
        amount: Long,
        isExpense: Boolean,
        categoryType: CategoryType,
        pocketName: String,
        timestampMillis: Long,
        assetId: String,
        method: String,
        notes: String,
        receiptImagePath: String? = null
    ): TransactionItem {
        val dateText = SakuDateUtils.formatTimestamp(timestampMillis, isEn = false)
        val shortDate = SakuDateUtils.formatShortDayMonth(timestampMillis, isEn = false)
        return TransactionItem(
            id = id,
            title = title,
            subtitle = "$shortDate • ${categoryLabelId(categoryType)}",
            amount = amount,
            isExpense = isExpense,
            categoryType = categoryType,
            pocketName = pocketName,
            dateText = dateText,
            method = method,
            notes = notes,
            timestampMillis = timestampMillis,
            assetId = assetId,
            receiptImagePath = receiptImagePath,
            isDirectAssetExpense = isExpense && pocketName.isBlank(),
            assetDeductions = if (assetId.isNotBlank() && abs(amount) > 0L) {
                listOf(AssetDeduction(assetId, abs(amount)))
            } else {
                emptyList()
            }
        )
    }

    private fun buildMillis(year: Int, month1To12: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month1To12 - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
