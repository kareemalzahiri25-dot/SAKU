package com.saku.app.data.localization

data class ChartsUiStrings(
    val navCharts: String,
    val granularityWeek: String,
    val granularityMonth: String,
    val granularityYear: String,
    val granularityPeriod: String,
    val thisWeek: String,
    val lastWeek: String,
    val thisMonth: String,
    val lastMonth: String,
    val thisYear: String,
    val lastYear: String,
    val selectPeriodDialogTitle: String,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val cancelAction: String,
    val confirmAction: String,
    val noRecords: String,
    val totalPrefix: String,
    val averagePrefix: String,
    val othersCategory: String,
    val sortByAmount: String,
    val sortByDate: String,
    val loadPreviousYearDesc: String,
    val selectGranularityDesc: String,
    val weekPrefix: String,
    val periodChipLabel: String
)

private val IndonesianChartsUiStrings = ChartsUiStrings(
    navCharts = "Grafik",
    granularityWeek = "Pekan",
    granularityMonth = "Bulan",
    granularityYear = "Tahun",
    granularityPeriod = "Periode",
    thisWeek = "Minggu ini",
    lastWeek = "Minggu lalu",
    thisMonth = "Bulan ini",
    lastMonth = "Bulan lalu",
    thisYear = "Tahun ini",
    lastYear = "Tahun lalu",
    selectPeriodDialogTitle = "Pilih Periode",
    startTimeLabel = "Waktu mulai",
    endTimeLabel = "Waktu selesai",
    cancelAction = "Batalkan",
    confirmAction = "Konfirmasi",
    noRecords = "Tidak ada catatan",
    totalPrefix = "Total",
    averagePrefix = "Rata-rata",
    othersCategory = "Lainnya",
    sortByAmount = "Urutkan berdasarkan jumlah",
    sortByDate = "Urutkan berdasarkan tanggal",
    loadPreviousYearDesc = "Tampilkan tahun sebelumnya",
    selectGranularityDesc = "Pilih rentang waktu grafik",
    weekPrefix = "Minggu",
    periodChipLabel = "Periode"
)

private val EnglishChartsUiStrings = ChartsUiStrings(
    navCharts = "Charts",
    granularityWeek = "Week",
    granularityMonth = "Month",
    granularityYear = "Year",
    granularityPeriod = "Period",
    thisWeek = "This week",
    lastWeek = "Last week",
    thisMonth = "This month",
    lastMonth = "Last month",
    thisYear = "This year",
    lastYear = "Last year",
    selectPeriodDialogTitle = "Select Period",
    startTimeLabel = "Start time",
    endTimeLabel = "End time",
    cancelAction = "Cancel",
    confirmAction = "Confirm",
    noRecords = "No records",
    totalPrefix = "Total",
    averagePrefix = "Average",
    othersCategory = "Others",
    sortByAmount = "Sort by amount",
    sortByDate = "Sort by date",
    loadPreviousYearDesc = "Load previous year",
    selectGranularityDesc = "Select chart timeframe",
    weekPrefix = "Week",
    periodChipLabel = "Period"
)

fun chartsUiStringsFor(isEn: Boolean): ChartsUiStrings =
    if (isEn) EnglishChartsUiStrings else IndonesianChartsUiStrings

val AppStrings.chartsUi: ChartsUiStrings
    get() = chartsUiStringsFor(this === EnglishStrings)

val AppStrings.navCharts: String
    get() = chartsUi.navCharts
