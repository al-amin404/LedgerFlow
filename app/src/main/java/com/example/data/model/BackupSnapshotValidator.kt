package com.example.data.model

object BackupSnapshotValidator {
    const val MIN_SCHEMA_VERSION = 1
    const val MAX_SCHEMA_VERSION = 3
    const val MAX_BACKUP_JSON_BYTES = 10 * 1024 * 1024 // 10 MB

    private const val MAX_WALLETS = 10_000
    private const val MAX_TRANSACTIONS = 250_000
    private const val MAX_BUDGETS = 50_000
    private const val MAX_GOALS = 10_000
    private const val MAX_LOANS = 50_000
    private const val MAX_CATEGORIES = 10_000
    private const val MAX_PRESETS = 10_000
    private val MONTH_KEY_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])$")

    fun validate(snapshot: LedgerFlowBackupSnapshot) {
        require(snapshot.schemaVersion in MIN_SCHEMA_VERSION..MAX_SCHEMA_VERSION) {
            "Unsupported backup schema version (${snapshot.schemaVersion})."
        }
        require(snapshot.exportedAtMillis > 0L) {
            "Backup file has an invalid export timestamp."
        }
        require(snapshot.currencySymbol.isNotBlank() && snapshot.currencySymbol.length <= 8) {
            "Backup file has an invalid currency symbol."
        }
        require(snapshot.wallets.size <= MAX_WALLETS) { "Backup contains too many wallets." }
        require(snapshot.transactions.size <= MAX_TRANSACTIONS) { "Backup contains too many transactions." }
        require(snapshot.budgets.size <= MAX_BUDGETS) { "Backup contains too many budgets." }
        require(snapshot.savingsGoals.size <= MAX_GOALS) { "Backup contains too many savings goals." }
        require(snapshot.loansDues.size <= MAX_LOANS) { "Backup contains too many loan records." }
        require(snapshot.categories.size <= MAX_CATEGORIES) { "Backup contains too many categories." }
        require(snapshot.quickLogPresets.size <= MAX_PRESETS) { "Backup contains too many quick log items." }

        snapshot.wallets.forEachIndexed { idx, w ->
            require(w.name.isNotBlank()) { "Wallet #${idx + 1} has a blank name." }
            require(WalletType.entries.any { it.name == w.type }) {
                "Wallet '${w.name}' has an invalid type."
            }
            require(FeeType.entries.any { it.name == w.feeType }) {
                "Wallet '${w.name}' has an invalid fee type."
            }
            require(!w.feeValue.isNaN() && !w.feeValue.isInfinite() && w.feeValue >= 0.0) {
                "Wallet '${w.name}' has an invalid fee value."
            }
        }

        snapshot.transactions.forEachIndexed { idx, tx ->
            require(TransactionType.entries.any { it.name == tx.type }) {
                "Transaction #${idx + 1} has an invalid type."
            }
            require(tx.category.isNotBlank()) { "Transaction #${idx + 1} has a blank category." }
            require(tx.amountCents >= 0L) { "Transaction #${idx + 1} has a negative amount." }
            require(tx.feeCents >= 0L) { "Transaction #${idx + 1} has a negative fee." }
        }

        snapshot.budgets.forEachIndexed { idx, b ->
            require(b.category.isNotBlank()) { "Budget #${idx + 1} has a blank category." }
            require(MONTH_KEY_REGEX.matches(b.monthKey)) {
                "Budget #${idx + 1} has an invalid month key."
            }
            require(b.limitCents >= 0L) { "Budget #${idx + 1} has a negative limit." }
        }

        snapshot.savingsGoals.forEachIndexed { idx, g ->
            require(g.name.isNotBlank()) { "Savings goal #${idx + 1} has a blank name." }
            require(g.targetCents > 0L) { "Savings goal '${g.name}' must have a positive target." }
            require(g.savedCents >= 0L) { "Savings goal '${g.name}' has a negative saved balance." }
        }

        snapshot.loansDues.forEachIndexed { idx, l ->
            require(LoanDirection.entries.any { it.name == l.direction }) {
                "Loan #${idx + 1} has an invalid direction."
            }
            require(LoanCategory.entries.any { it.name == l.category }) {
                "Loan #${idx + 1} has an invalid category."
            }
            require(LoanStatus.entries.any { it.name == l.status }) {
                "Loan #${idx + 1} has an invalid status."
            }
            require(l.counterparty.isNotBlank()) { "Loan #${idx + 1} has a blank counterparty." }
            require(l.principalCents > 0L) { "Loan #${idx + 1} must have a positive principal." }
            require(l.settledCents in 0L..l.principalCents) {
                "Loan #${idx + 1} settled amount exceeds principal."
            }
        }

        snapshot.categories.forEachIndexed { idx, c ->
            require(c.name.isNotBlank()) { "Category #${idx + 1} has a blank name." }
            require(CategoryGroup.entries.any { it.name == c.groupType }) {
                "Category '${c.name}' has an invalid group."
            }
        }

        snapshot.quickLogPresets.forEachIndexed { idx, p ->
            require(p.title.isNotBlank()) { "Quick log item #${idx + 1} has a blank title." }
            require(p.category.isNotBlank()) { "Quick log item '${p.title}' has a blank category." }
            require(TransactionType.entries.any { it.name == p.type }) {
                "Quick log item '${p.title}' has an invalid type."
            }
            require(p.amountCents > 0L) { "Quick log item '${p.title}' must have a positive amount." }
        }
    }
}
