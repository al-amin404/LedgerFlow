package com.example.data.model

import kotlinx.serialization.Serializable

enum class WalletType(val label: String) {
    CASH("Cash"),
    MFS("MFS"),
    BANK("Bank"),
    CREDIT_CARD("Card"),
    SAVINGS("Savings");

    companion object {
        fun fromRaw(raw: String): WalletType =
            entries.firstOrNull { it.name == raw } ?: BANK
    }
}

enum class FeeType(val label: String) {
    PERCENT("%"),
    FIXED("Fixed");

    companion object {
        fun fromRaw(raw: String): FeeType =
            entries.firstOrNull { it.name == raw } ?: PERCENT
    }
}

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class CategoryGroup(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    SAVINGS("Savings");

    companion object {
        fun fromRaw(raw: String): CategoryGroup =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class LoanDirection(val label: String) {
    LENT("Given"),
    BORROWED("Taken");

    companion object {
        fun fromRaw(raw: String): LoanDirection =
            entries.firstOrNull { it.name == raw } ?: BORROWED
    }
}

enum class LoanCategory(val label: String) {
    PERSONAL("P2P"),
    SHOP_DUE("Shop Due"),
    BANK("Bank/MFS"),
    OTHERS("Others");

    companion object {
        fun fromRaw(raw: String): LoanCategory =
            entries.firstOrNull { it.name == raw } ?: OTHERS
    }
}

enum class LoanStatus(val label: String) {
    ACTIVE("Active"),
    PARTIAL("Partial"),
    SETTLED("Settled");

    companion object {
        fun fromRaw(raw: String): LoanStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class HistoryPeriodFilter(val label: String) {
    ALL_TIME("All Time"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_WEEK("This Week")
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String
)

object SupportedCurrencies {
    val all: List<CurrencyOption> = listOf(
        CurrencyOption("USD", "$", "US Dollar"),
        CurrencyOption("BDT", "৳", "Bangladeshi Taka"),
        CurrencyOption("EUR", "€", "Euro"),
        CurrencyOption("GBP", "£", "British Pound"),
        CurrencyOption("INR", "₹", "Indian Rupee"),
        CurrencyOption("JPY", "¥", "Japanese Yen"),
        CurrencyOption("CAD", "C$", "Canadian Dollar"),
        CurrencyOption("AUD", "A$", "Australian Dollar"),
        CurrencyOption("SGD", "S$", "Singapore Dollar"),
        CurrencyOption("AED", "د.إ", "UAE Dirham"),
        CurrencyOption("SAR", "﷼", "Saudi Riyal"),
        CurrencyOption("MYR", "RM", "Malaysian Ringgit"),
        CurrencyOption("THB", "฿", "Thai Baht"),
        CurrencyOption("IDR", "Rp", "Indonesian Rupiah"),
        CurrencyOption("PHP", "₱", "Philippine Peso"),
        CurrencyOption("PKR", "₨", "Pakistani Rupee"),
        CurrencyOption("KRW", "₩", "South Korean Won"),
        CurrencyOption("CNY", "¥", "Chinese Yuan"),
        CurrencyOption("CHF", "CHF", "Swiss Franc"),
        CurrencyOption("SEK", "kr", "Swedish Krona"),
        CurrencyOption("NOK", "kr", "Norwegian Krone"),
        CurrencyOption("NZD", "NZ$", "New Zealand Dollar"),
        CurrencyOption("ZAR", "R", "South African Rand"),
        CurrencyOption("BRL", "R$", "Brazilian Real"),
        CurrencyOption("MXN", "MX$", "Mexican Peso"),
        CurrencyOption("TRY", "₺", "Turkish Lira"),
        CurrencyOption("NGN", "₦", "Nigerian Naira"),
        CurrencyOption("EGP", "E£", "Egyptian Pound"),
        CurrencyOption("VND", "₫", "Vietnamese Dong"),
        CurrencyOption("PLN", "zł", "Polish Zloty"),
        CurrencyOption("HKD", "HK$", "Hong Kong Dollar"),
        CurrencyOption("QAR", "QR", "Qatari Riyal"),
        CurrencyOption("KWD", "KD", "Kuwaiti Dinar")
    )
}

object DefaultCategories {
    val seed = listOf(
        // Expense (7)
        Triple("Food", CategoryGroup.EXPENSE, 0xFFF59E0B to "FOOD"),
        Triple("Transport", CategoryGroup.EXPENSE, 0xFF0EA5E9 to "TRANSPORT"),
        Triple("Bills & Utilities", CategoryGroup.EXPENSE, 0xFF64748B to "BILLS"),
        Triple("Shopping", CategoryGroup.EXPENSE, 0xFF8B5CF6 to "SHOPPING"),
        Triple("Health", CategoryGroup.EXPENSE, 0xFFEF4444 to "HEALTH"),
        Triple("Entertainment", CategoryGroup.EXPENSE, 0xFFF97316 to "ENTERTAINMENT"),
        Triple("Other Expense", CategoryGroup.EXPENSE, 0xFF78716C to "OTHER"),
        // Income (7)
        Triple("Salary", CategoryGroup.INCOME, 0xFF10B981 to "SALARY"),
        Triple("Business", CategoryGroup.INCOME, 0xFFA855F7 to "BUSINESS"),
        Triple("Freelance", CategoryGroup.INCOME, 0xFF06B6D4 to "FREELANCE"),
        Triple("Investment", CategoryGroup.INCOME, 0xFFEAB308 to "INVESTMENT"),
        Triple("Allowance", CategoryGroup.INCOME, 0xFF14B8A6 to "ALLOWANCE"),
        Triple("Gift", CategoryGroup.INCOME, 0xFFEC4899 to "GIFT"),
        Triple("Other Income", CategoryGroup.INCOME, 0xFF64748B to "INCOME_OTHER"),
        // Savings (5)
        Triple("Emergency Fund", CategoryGroup.SAVINGS, 0xFF0B6E4F to "SAVINGS"),
        Triple("Retirement", CategoryGroup.SAVINGS, 0xFF2563EB to "SAVINGS"),
        Triple("Education", CategoryGroup.SAVINGS, 0xFF7C3AED to "EDUCATION"),
        Triple("Travel", CategoryGroup.SAVINGS, 0xFF0891B2 to "TRAVEL"),
        Triple("Major Purchase", CategoryGroup.SAVINGS, 0xFFD97706 to "SHOPPING")
    )
}

object DefaultQuickLogPresets {
    data class SeedItem(
        val title: String,
        val category: String,
        val type: TransactionType,
        val amountCents: Long,
        val note: String
    )

    val seed: List<SeedItem> = listOf(
        SeedItem("Morning Coffee", "Food", TransactionType.EXPENSE, 5_00L, "Coffee"),
        SeedItem("Local Commute", "Transport", TransactionType.EXPENSE, 10_00L, "Commute"),
        SeedItem("Quick Meal", "Food", TransactionType.EXPENSE, 15_00L, "Meal"),
        SeedItem("Groceries Run", "Shopping", TransactionType.EXPENSE, 35_00L, "Groceries")
    )
}

@Serializable
data class LedgerFlowBackupSnapshot(
    val schemaVersion: Int = 2,
    val exportedAtMillis: Long,
    val currencySymbol: String = "$",
    val wallets: List<com.example.data.local.entity.WalletEntity>,
    val transactions: List<com.example.data.local.entity.TransactionEntity>,
    val budgets: List<com.example.data.local.entity.BudgetEntity>,
    val savingsGoals: List<com.example.data.local.entity.SavingsGoalEntity>,
    val loansDues: List<com.example.data.local.entity.LoanDueEntity>,
    val categories: List<com.example.data.local.entity.CategoryEntity> = emptyList(),
    val quickLogPresets: List<com.example.data.local.entity.QuickLogPresetEntity> = emptyList(),
    val sourceDeviceId: String = "",
    val sourceDeviceName: String = ""
)

