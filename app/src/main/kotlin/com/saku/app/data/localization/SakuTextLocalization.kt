package com.saku.app.data.localization

/**
 * Pure JVM-safe text localization helpers shared by UI [AppStrings] and [com.saku.app.util.SakuExcelExporter].
 */
object SakuTextLocalization {

    fun localizePocketName(name: String, isEn: Boolean): String {
        if (!isEn) return name
        return when (name) {
            "Kebutuhan Pokok" -> "Essential Needs"
            "Dana Darurat" -> "Emergency Fund"
            "Tabungan Masa Depan" -> "Future Savings"
            "Keinginan & Hiburan" -> "Wants & Entertainment"
            "Tagihan & Utilitas" -> "Bills & Utilities"
            "Hiburan & Hobi" -> "Entertainment & Hobbies"
            "Langganan & Hiburan Digital" -> "Digital Subscriptions & Fun"
            "Makan & Minum" -> "Food & Beverage"
            "Transportasi" -> "Transportation"
            "Hiburan" -> "Entertainment"
            else -> name
        }
    }

    fun localizeTransactionTitle(title: String, isEn: Boolean): String {
        if (!isEn) return title
        return when (title) {
            "Belanja Supermarket" -> "Supermarket Groceries"
            "Bensin Pertamax & Tol" -> "Pertamax Fuel & Toll"
            "Gaji Bulanan Pokok" -> "Monthly Base Salary"
            "Top Up Reksadana Saham" -> "Equity Mutual Fund Top Up"
            "Nonton Bioskop & Jajan" -> "Cinema & Snacks"
            "Beli Emas Antam 1 Gram" -> "Buy 1g Gold Bar"
            "Fee Proyek Desain UI" -> "UI Design Project Fee"
            "Token Listrik & Air PDAM" -> "Electricity & Water Bills"
            "Tagihan Internet Fiber" -> "Fiber Internet Bill"
            "Belanja Sayur & Dapur" -> "Fresh Groceries & Produce"
            "Langganan Streaming & Musik" -> "Streaming & Music Subscriptions"
            "Ojek Online & Commuter" -> "Ride-Hailing & Commuter"
            "Apotek & Vitamin Harian" -> "Pharmacy & Daily Vitamins"
            "Servis Rutin & Ganti Oli" -> "Routine Service & Oil Change"
            "Makan Malam Keluarga" -> "Family Dinner"
            "Makan Siang & Kopi" -> "Lunch & Coffee"
            "Hangout Kafe Akhir Pekan" -> "Weekend Cafe Hangout"
            "Token Listrik & Internet" -> "Electricity & Internet Bills"
            "Tagihan Utilitas & BBM" -> "Utilities & Fuel"
            else -> title
        }
    }
}
