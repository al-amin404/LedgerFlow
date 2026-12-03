package com.example.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.AppSignatureInspector
import com.example.cloud.AppSigningInfo
import com.example.cloud.BackupScheduler
import com.example.cloud.DriveAuthOutcome
import com.example.cloud.GoogleDriveBackupManager
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.BackupFrequency
import com.example.data.model.CategoryGroup
import com.example.data.model.FeeType
import com.example.data.model.HistoryPeriodFilter
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanCategory
import com.example.data.model.LoanDirection
import com.example.data.model.LoanStatus
import com.example.data.model.ThemeMode
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LedgerRepository
import com.example.export.ReportExporter
import com.example.util.FinanceFormatters
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategorySpend(
    val category: String,
    val amountCents: Long,
    val percentage: Float
)

data class MonthlyCashflow(
    val monthKey: String,
    val label: String,
    val incomeCents: Long,
    val expenseCents: Long
)

data class DailySpendPoint(
    val day: Int,
    val cumulativeCents: Long
)

data class BudgetProgress(
    val budget: BudgetEntity,
    val spentCents: Long,
    val ratio: Float
)

sealed interface DrivePendingAction {
    data object ConnectOnly : DrivePendingAction
    data object BackupNow : DrivePendingAction
    data object FetchForRestore : DrivePendingAction
}

data class LedgerUiState(
    val preferences: UserPreferences = UserPreferences(),
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val incomeCategories: List<CategoryEntity> = emptyList(),
    val savingsCategories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val historyTransactions: List<TransactionEntity> = emptyList(),
    val historyPeriodFilter: HistoryPeriodFilter = HistoryPeriodFilter.ALL_TIME,
    val historyIncomeCents: Long = 0L,
    val historyExpenseCents: Long = 0L,
    val budgets: List<BudgetProgress> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val loansDues: List<LoanDueEntity> = emptyList(),
    val selectedMonthKey: String = FinanceFormatters.currentMonthKey(),
    val selectedWalletFilterId: Long? = null,
    val selectedCategoriesFilter: Set<String> = emptySet(),
    val minAmountFilterCents: Long? = null,
    val maxAmountFilterCents: Long? = null,
    val maxTransactionAmountCents: Long = 100_00L,
    val txTypeFilter: TransactionType? = null,
    val searchQuery: String = "",
    val totalNetWorthCents: Long = 0L,
    val monthlyIncomeCents: Long = 0L,
    val monthlyExpenseCents: Long = 0L,
    val monthlyNetCents: Long = 0L,
    val totalBudgetLimitCents: Long = 0L,
    val totalReceivableCents: Long = 0L,
    val totalPayableCents: Long = 0L,
    val categoryBreakdown: List<CategorySpend> = emptyList(),
    val sixMonthCashflow: List<MonthlyCashflow> = emptyList(),
    val dailyCumulativeSpend: List<DailySpendPoint> = emptyList(),
    val weeklyDailySpend: List<DailySpendPoint> = emptyList(),
    val weeklySpendTotalCents: Long = 0L,
    val isDriveBusy: Boolean = false,
    val pendingRestoreSnapshot: LedgerFlowBackupSnapshot? = null,
    val appSigningInfo: AppSigningInfo? = null,
    val driveSetupError: DriveAuthOutcome.ConfigurationError? = null
) {
    val hasActiveAdvancedFilters: Boolean
        get() = selectedWalletFilterId != null ||
            selectedCategoriesFilter.isNotEmpty() ||
            minAmountFilterCents != null ||
            maxAmountFilterCents != null ||
            searchQuery.isNotBlank()
}

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class LaunchDriveConsent(val pendingIntent: PendingIntent) : UiEvent
    data object OpenDriveSetupGuide : UiEvent
    data class ShareFile(val uri: Uri, val mimeType: String, val title: String) : UiEvent
}

private data class AdvancedFilterCriteria(
    val walletId: Long? = null,
    val categories: Set<String> = emptySet(),
    val minAmountCents: Long? = null,
    val maxAmountCents: Long? = null,
    val query: String = ""
)

private data class FilterState(
    val monthKey: String = FinanceFormatters.currentMonthKey(),
    val historyPeriod: HistoryPeriodFilter = HistoryPeriodFilter.ALL_TIME,
    val txType: TransactionType? = null,
    val advanced: AdvancedFilterCriteria = AdvancedFilterCriteria(),
    val isDriveBusy: Boolean = false,
    val pendingRestore: LedgerFlowBackupSnapshot? = null,
    val driveSetupError: DriveAuthOutcome.ConfigurationError? = null
)

private data class DomainBundle(
    val prefs: UserPreferences,
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val goals: List<SavingsGoalEntity>,
    val loans: List<LoanDueEntity>
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val driveManager: GoogleDriveBackupManager,
    private val appContext: Context
) : ViewModel() {

    private val selectedMonthKey = MutableStateFlow(FinanceFormatters.currentMonthKey())
    private val historyPeriodFilter = MutableStateFlow(HistoryPeriodFilter.ALL_TIME)
    private val txTypeFilter = MutableStateFlow<TransactionType?>(null)
    private val advancedFilters = MutableStateFlow(AdvancedFilterCriteria())
    private val isDriveBusy = MutableStateFlow(false)
    private val pendingRestoreSnapshot = MutableStateFlow<LedgerFlowBackupSnapshot?>(null)
    private val driveSetupError = MutableStateFlow<DriveAuthOutcome.ConfigurationError?>(null)
    private val signingInfo: AppSigningInfo by lazy { AppSignatureInspector.inspect(appContext) }
    private var pendingDriveAction: DrivePendingAction? = null

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
        }
    }

    private val filterFlow = combine(
        selectedMonthKey,
        historyPeriodFilter,
        txTypeFilter,
        advancedFilters,
        isDriveBusy,
        pendingRestoreSnapshot,
        driveSetupError
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        FilterState(
            monthKey = arr[0] as String,
            historyPeriod = arr[1] as HistoryPeriodFilter,
            txType = arr[2] as TransactionType?,
            advanced = arr[3] as AdvancedFilterCriteria,
            isDriveBusy = arr[4] as Boolean,
            pendingRestore = arr[5] as LedgerFlowBackupSnapshot?,
            driveSetupError = arr[6] as DriveAuthOutcome.ConfigurationError?
        )
    }

    private val domainFlow = combine(
        prefsRepo.preferencesFlow,
        repository.activeWallets,
        repository.allCategories,
        repository.allTransactions,
        repository.allBudgets,
        repository.allSavingsGoals,
        repository.allLoansDues
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        DomainBundle(
            prefs = arr[0] as UserPreferences,
            wallets = arr[1] as List<WalletEntity>,
            categories = arr[2] as List<CategoryEntity>,
            transactions = arr[3] as List<TransactionEntity>,
            budgets = arr[4] as List<BudgetEntity>,
            goals = arr[5] as List<SavingsGoalEntity>,
            loans = arr[6] as List<LoanDueEntity>
        )
    }

    val uiState: StateFlow<LedgerUiState> = combine(domainFlow, filterFlow) { domain, filter ->
        val adv = filter.advanced
        val monthTxs = domain.transactions.filter { tx ->
            FinanceFormatters.monthKeyFromMillis(tx.timestampMillis) == filter.monthKey &&
                (adv.walletId == null || tx.walletId == adv.walletId || tx.destinationWalletId == adv.walletId)
        }

        val now = System.currentTimeMillis()
        val currentMonth = FinanceFormatters.currentMonthKey()
        val lastMonth = FinanceFormatters.shiftMonthKey(currentMonth, -1)
        val weekCutoff = now - 7L * 24L * 60L * 60L * 1000L

        val periodTxs = domain.transactions.filter { tx ->
            val walletOk = adv.walletId == null || tx.walletId == adv.walletId || tx.destinationWalletId == adv.walletId
            val periodOk = when (filter.historyPeriod) {
                HistoryPeriodFilter.ALL_TIME -> true
                HistoryPeriodFilter.THIS_MONTH -> FinanceFormatters.monthKeyFromMillis(tx.timestampMillis) == currentMonth
                HistoryPeriodFilter.LAST_MONTH -> FinanceFormatters.monthKeyFromMillis(tx.timestampMillis) == lastMonth
                HistoryPeriodFilter.THIS_WEEK -> tx.timestampMillis >= weekCutoff
            }
            val categoryOk = adv.categories.isEmpty() || adv.categories.contains(tx.category)
            val totalAmt = tx.amountCents + tx.feeCents
            val minOk = adv.minAmountCents == null || totalAmt >= adv.minAmountCents
            val maxOk = adv.maxAmountCents == null || totalAmt <= adv.maxAmountCents
            walletOk && periodOk && categoryOk && minOk && maxOk
        }

        val filteredHistory = periodTxs.filter { tx ->
            val typeOk = filter.txType == null || tx.type == filter.txType.name
            val q = adv.query.trim().lowercase()
            val queryOk = q.isEmpty() ||
                tx.category.lowercase().contains(q) ||
                tx.note.lowercase().contains(q)
            typeOk && queryOk
        }

        val historyIncomeCents = periodTxs
            .filter { it.type == TransactionType.INCOME.name }
            .sumOf { it.amountCents }
        val historyExpenseCents = periodTxs
            .filter { it.type == TransactionType.EXPENSE.name }
            .sumOf { it.amountCents + it.feeCents }

        val incomeCents = monthTxs
            .filter { it.type == TransactionType.INCOME.name }
            .sumOf { it.amountCents }

        val expenseTxs = monthTxs.filter { it.type == TransactionType.EXPENSE.name }
        val expenseCents = expenseTxs.sumOf { it.amountCents + it.feeCents }

        val categoryTotals = expenseTxs
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountCents + it.feeCents } }
            .entries
            .sortedByDescending { it.value }

        val breakdown = categoryTotals.map { (cat, amt) ->
            CategorySpend(
                category = cat,
                amountCents = amt,
                percentage = if (expenseCents > 0L) (amt.toFloat() / expenseCents.toFloat()) else 0f
            )
        }

        val monthBudgets = domain.budgets
            .filter { it.monthKey == filter.monthKey }
            .map { b ->
                val spent = expenseTxs
                    .filter { it.category == b.category }
                    .sumOf { it.amountCents + it.feeCents }
                val ratio = if (b.limitCents > 0L) spent.toFloat() / b.limitCents.toFloat() else 0f
                BudgetProgress(budget = b, spentCents = spent, ratio = ratio)
            }

        val sixMonths = (-5..0).map { offset ->
            val key = FinanceFormatters.shiftMonthKey(filter.monthKey, offset)
            val txsForMonth = domain.transactions.filter {
                FinanceFormatters.monthKeyFromMillis(it.timestampMillis) == key &&
                    (adv.walletId == null || it.walletId == adv.walletId)
            }
            MonthlyCashflow(
                monthKey = key,
                label = FinanceFormatters.formatShortMonthLabel(key),
                incomeCents = txsForMonth.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountCents },
                expenseCents = txsForMonth.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountCents + it.feeCents }
            )
        }

        val daysCount = FinanceFormatters.daysInMonth(filter.monthKey)
        val spendByDay = expenseTxs.groupBy { FinanceFormatters.dayOfMonth(it.timestampMillis) }
            .mapValues { (_, list) -> list.sumOf { it.amountCents + it.feeCents } }
        var running = 0L
        val dailyCumulative = (1..daysCount).map { day ->
            running += (spendByDay[day] ?: 0L)
            DailySpendPoint(day = day, cumulativeCents = running)
        }

        // Last 7 days daily spend for Home Week toggle
        val weekExpenses = domain.transactions.filter {
            it.type == TransactionType.EXPENSE.name && it.timestampMillis >= weekCutoff
        }
        var weekRun = 0L
        val oneDayMs = 24L * 60L * 60L * 1000L
        val weeklyDaily = (6 downTo 0).mapIndexed { idx, daysAgo ->
            val start = now - (daysAgo + 1) * oneDayMs
            val end = now - daysAgo * oneDayMs
            val dayAmt = weekExpenses
                .filter { it.timestampMillis in start..end }
                .sumOf { it.amountCents + it.feeCents }
            weekRun += dayAmt
            DailySpendPoint(day = idx + 1, cumulativeCents = weekRun)
        }

        val activeLoans = domain.loans.filter { it.status != LoanStatus.SETTLED.name }
        val receivable = activeLoans
            .filter { it.direction == LoanDirection.LENT.name }
            .sumOf { (it.principalCents - it.settledCents).coerceAtLeast(0L) }
        val payable = activeLoans
            .filter { it.direction == LoanDirection.BORROWED.name }
            .sumOf { (it.principalCents - it.settledCents).coerceAtLeast(0L) }

        LedgerUiState(
            preferences = domain.prefs,
            wallets = domain.wallets,
            categories = domain.categories,
            expenseCategories = domain.categories.filter { it.groupType == CategoryGroup.EXPENSE.name },
            incomeCategories = domain.categories.filter { it.groupType == CategoryGroup.INCOME.name },
            savingsCategories = domain.categories.filter { it.groupType == CategoryGroup.SAVINGS.name },
            transactions = domain.transactions,
            historyTransactions = filteredHistory,
            historyPeriodFilter = filter.historyPeriod,
            historyIncomeCents = historyIncomeCents,
            historyExpenseCents = historyExpenseCents,
            budgets = monthBudgets,
            savingsGoals = domain.goals,
            loansDues = domain.loans,
            selectedMonthKey = filter.monthKey,
            selectedWalletFilterId = adv.walletId,
            selectedCategoriesFilter = adv.categories,
            minAmountFilterCents = adv.minAmountCents,
            maxAmountFilterCents = adv.maxAmountCents,
            maxTransactionAmountCents = (domain.transactions.maxOfOrNull { it.amountCents + it.feeCents } ?: 0L).coerceAtLeast(100_00L),
            txTypeFilter = filter.txType,
            searchQuery = adv.query,
            totalNetWorthCents = domain.wallets.sumOf { it.balanceCents },
            monthlyIncomeCents = incomeCents,
            monthlyExpenseCents = expenseCents,
            monthlyNetCents = incomeCents - expenseCents,
            totalBudgetLimitCents = monthBudgets.sumOf { it.budget.limitCents },
            totalReceivableCents = receivable,
            totalPayableCents = payable,
            categoryBreakdown = breakdown,
            sixMonthCashflow = sixMonths,
            dailyCumulativeSpend = dailyCumulative,
            weeklyDailySpend = weeklyDaily,
            weeklySpendTotalCents = weekRun,
            isDriveBusy = filter.isDriveBusy,
            pendingRestoreSnapshot = filter.pendingRestore,
            appSigningInfo = signingInfo,
            driveSetupError = filter.driveSetupError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LedgerUiState()
    )

    fun shiftMonth(delta: Int) {
        selectedMonthKey.value = FinanceFormatters.shiftMonthKey(selectedMonthKey.value, delta)
    }

    fun selectHistoryPeriod(period: HistoryPeriodFilter) {
        historyPeriodFilter.value = period
    }

    fun selectWalletFilter(walletId: Long?) {
        advancedFilters.value = advancedFilters.value.copy(walletId = walletId)
    }

    fun selectTxTypeFilter(type: TransactionType?) {
        txTypeFilter.value = type
    }

    fun updateSearchQuery(query: String) {
        advancedFilters.value = advancedFilters.value.copy(query = query)
    }

    fun applyAdvancedFilters(
        walletId: Long?,
        categories: Set<String>,
        minAmountCents: Long?,
        maxAmountCents: Long?,
        query: String
    ) {
        advancedFilters.value = AdvancedFilterCriteria(
            walletId = walletId,
            categories = categories,
            minAmountCents = minAmountCents,
            maxAmountCents = maxAmountCents,
            query = query
        )
    }

    fun resetAdvancedFilters() {
        advancedFilters.value = AdvancedFilterCriteria()
    }

    fun saveWallet(
        existingId: Long = 0L,
        name: String,
        type: WalletType,
        balanceCents: Long,
        colorHex: Long,
        feeType: FeeType = FeeType.PERCENT,
        feeValue: Double = 0.0
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveWallet(
                WalletEntity(
                    id = existingId,
                    name = name.trim(),
                    type = type.name,
                    balanceCents = balanceCents,
                    colorHex = colorHex,
                    iconKey = type.name,
                    feeType = feeType.name,
                    feeValue = feeValue.coerceAtLeast(0.0)
                )
            )
            _events.emit(UiEvent.ShowMessage(if (existingId == 0L) "Wallet created" else "Wallet updated"))
        }
    }

    fun deleteWallet(walletId: Long) {
        viewModelScope.launch {
            repository.deleteWallet(walletId)
            if (advancedFilters.value.walletId == walletId) {
                advancedFilters.value = advancedFilters.value.copy(walletId = null)
            }
            _events.emit(UiEvent.ShowMessage("Wallet deleted"))
        }
    }

    fun addCategory(name: String, group: CategoryGroup, colorHex: Long, iconKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addCategory(
                CategoryEntity(
                    name = name.trim(),
                    groupType = group.name,
                    colorHex = colorHex,
                    iconKey = iconKey,
                    isCustom = true
                )
            )
            _events.emit(UiEvent.ShowMessage("Category '${name.trim()}' added"))
        }
    }

    fun updateCategory(
        oldCategory: CategoryEntity,
        name: String,
        group: CategoryGroup,
        colorHex: Long,
        iconKey: String
    ) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.updateCategory(
                oldCategory = oldCategory,
                updatedCategory = oldCategory.copy(
                    name = trimmed,
                    groupType = group.name,
                    colorHex = colorHex,
                    iconKey = iconKey
                )
            )
            _events.emit(UiEvent.ShowMessage("Category '$trimmed' updated"))
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
            _events.emit(UiEvent.ShowMessage("Category removed"))
        }
    }

    fun addTransaction(
        walletId: Long,
        destinationWalletId: Long?,
        type: TransactionType,
        category: String,
        amountCents: Long,
        feeCents: Long,
        note: String,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            repository.addTransaction(
                TransactionEntity(
                    walletId = walletId,
                    destinationWalletId = destinationWalletId,
                    type = type.name,
                    category = if (type == TransactionType.TRANSFER) "Transfer" else category,
                    amountCents = amountCents,
                    feeCents = feeCents.coerceAtLeast(0L),
                    note = note.trim(),
                    timestampMillis = timestampMillis
                )
            )
            _events.emit(UiEvent.ShowMessage("${type.label} recorded"))
        }
    }

    fun updateTransaction(
        oldTx: TransactionEntity,
        walletId: Long,
        destinationWalletId: Long?,
        type: TransactionType,
        category: String,
        amountCents: Long,
        feeCents: Long,
        note: String,
        timestampMillis: Long = oldTx.timestampMillis
    ) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            repository.updateTransaction(
                oldTx = oldTx,
                newTx = oldTx.copy(
                    walletId = walletId,
                    destinationWalletId = destinationWalletId,
                    type = type.name,
                    category = if (type == TransactionType.TRANSFER) "Transfer" else category,
                    amountCents = amountCents,
                    feeCents = feeCents.coerceAtLeast(0L),
                    note = note.trim(),
                    timestampMillis = timestampMillis
                )
            )
            _events.emit(UiEvent.ShowMessage("Transaction updated"))
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _events.emit(UiEvent.ShowMessage("Transaction deleted & balance updated"))
        }
    }

    fun saveBudget(category: String, limitCents: Long) {
        if (limitCents <= 0L) return
        viewModelScope.launch {
            repository.upsertBudget(category, selectedMonthKey.value, limitCents)
            _events.emit(UiEvent.ShowMessage("Budget saved for $category"))
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            repository.deleteBudget(budgetId)
            _events.emit(UiEvent.ShowMessage("Budget removed"))
        }
    }

    fun saveSavingsGoal(
        existingId: Long = 0L,
        name: String,
        targetCents: Long,
        savedCents: Long,
        walletId: Long?,
        colorHex: Long
    ) {
        if (name.isBlank() || targetCents <= 0L) return
        viewModelScope.launch {
            repository.saveSavingsGoal(
                SavingsGoalEntity(
                    id = existingId,
                    name = name.trim(),
                    targetCents = targetCents,
                    savedCents = savedCents,
                    walletId = walletId,
                    colorHex = colorHex
                )
            )
            _events.emit(UiEvent.ShowMessage("Savings goal saved"))
        }
    }

    fun contributeToSavings(goalId: Long, amountCents: Long, sourceWalletId: Long?) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            repository.contributeToSavingsGoal(goalId, amountCents, sourceWalletId)
            _events.emit(UiEvent.ShowMessage("Contribution added to savings goal"))
        }
    }

    fun deleteSavingsGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goalId)
            _events.emit(UiEvent.ShowMessage("Savings goal removed"))
        }
    }

    fun saveLoanDue(
        existingId: Long = 0L,
        direction: LoanDirection,
        category: LoanCategory,
        counterparty: String,
        principalCents: Long,
        dueDateMillis: Long? = null,
        note: String,
        affectWallet: Boolean = false,
        walletId: Long? = null,
        createdAtMillis: Long = System.currentTimeMillis()
    ) {
        if (counterparty.isBlank() || principalCents <= 0L) return
        viewModelScope.launch {
            val resolvedWalletId = if (affectWallet) walletId else null
            repository.saveLoanDue(
                LoanDueEntity(
                    id = existingId,
                    direction = direction.name,
                    category = category.name,
                    counterparty = counterparty.trim(),
                    principalCents = principalCents,
                    dueDateMillis = dueDateMillis,
                    note = note.trim(),
                    affectWallet = affectWallet && resolvedWalletId != null,
                    walletId = resolvedWalletId,
                    createdAtMillis = createdAtMillis
                )
            )
            _events.emit(UiEvent.ShowMessage("${direction.label} record saved"))
        }
    }

    fun recordLoanPayment(loanId: Long, paymentCents: Long, walletId: Long?) {
        if (paymentCents <= 0L) return
        viewModelScope.launch {
            repository.recordLoanPayment(loanId, paymentCents, walletId)
            _events.emit(UiEvent.ShowMessage("Payment recorded"))
        }
    }

    fun deleteLoanDue(loanId: Long) {
        viewModelScope.launch {
            repository.deleteLoanDue(loanId)
            _events.emit(UiEvent.ShowMessage("Record deleted"))
        }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { prefsRepo.setUserName(name) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch {
            prefsRepo.setCurrencySymbol(symbol)
            _events.emit(UiEvent.ShowMessage("Currency updated to ${symbol.trim()}"))
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricLockEnabled(enabled) }
    }

    fun setBackupFrequency(frequency: BackupFrequency) {
        viewModelScope.launch {
            prefsRepo.setBackupFrequency(frequency)
            BackupScheduler.scheduleBackup(appContext, frequency)
            _events.emit(UiEvent.ShowMessage("Backup frequency set to ${frequency.label}"))
        }
    }

    fun disconnectGoogleDrive() {
        viewModelScope.launch {
            driveSetupError.value = null
            prefsRepo.setConnectedDriveEmail(null)
            prefsRepo.setBackupFrequency(BackupFrequency.MANUAL)
            BackupScheduler.scheduleBackup(appContext, BackupFrequency.MANUAL)
            _events.emit(UiEvent.ShowMessage("Google Drive disconnected"))
        }
    }

    fun dismissDriveSetupError() {
        driveSetupError.value = null
    }

    fun connectGoogleDrive(interactiveContext: Context) {
        runDriveAction(interactiveContext, DrivePendingAction.ConnectOnly)
    }

    fun backupNowToDrive(interactiveContext: Context) {
        runDriveAction(interactiveContext, DrivePendingAction.BackupNow)
    }

    fun fetchBackupFromDrive(interactiveContext: Context) {
        runDriveAction(interactiveContext, DrivePendingAction.FetchForRestore)
    }

    private fun runDriveAction(interactiveContext: Context, action: DrivePendingAction) {
        viewModelScope.launch {
            isDriveBusy.value = true
            pendingDriveAction = action
            when (val outcome = driveManager.authorizeDrive(interactiveContext)) {
                is DriveAuthOutcome.Authorized -> {
                    driveSetupError.value = null
                    executeAuthorizedDriveAction(outcome.accessToken, outcome.email, action)
                }
                is DriveAuthOutcome.NeedsResolution -> {
                    isDriveBusy.value = false
                    _events.emit(UiEvent.LaunchDriveConsent(outcome.pendingIntent))
                }
                is DriveAuthOutcome.ConfigurationError -> {
                    isDriveBusy.value = false
                    pendingDriveAction = null
                    driveSetupError.value = outcome
                    _events.emit(UiEvent.OpenDriveSetupGuide)
                }
                is DriveAuthOutcome.Failed -> {
                    isDriveBusy.value = false
                    pendingDriveAction = null
                    _events.emit(UiEvent.ShowMessage(outcome.message))
                }
            }
        }
    }

    fun onDriveConsentResult(interactiveContext: Context, data: Intent?) {
        val action = pendingDriveAction ?: DrivePendingAction.ConnectOnly
        viewModelScope.launch {
            isDriveBusy.value = true
            when (val outcome = driveManager.extractAuthorizationFromIntent(interactiveContext, data)) {
                is DriveAuthOutcome.Authorized -> {
                    driveSetupError.value = null
                    executeAuthorizedDriveAction(outcome.accessToken, outcome.email, action)
                }
                is DriveAuthOutcome.NeedsResolution -> {
                    isDriveBusy.value = false
                    _events.emit(UiEvent.ShowMessage("Additional Google consent is required."))
                }
                is DriveAuthOutcome.ConfigurationError -> {
                    isDriveBusy.value = false
                    driveSetupError.value = outcome
                    _events.emit(UiEvent.OpenDriveSetupGuide)
                }
                is DriveAuthOutcome.Failed -> {
                    isDriveBusy.value = false
                    _events.emit(UiEvent.ShowMessage(outcome.message))
                }
            }
            pendingDriveAction = null
        }
    }

    private suspend fun executeAuthorizedDriveAction(
        accessToken: String,
        email: String?,
        action: DrivePendingAction
    ) {
        if (!email.isNullOrBlank()) {
            prefsRepo.setConnectedDriveEmail(email)
        } else if (uiState.value.preferences.connectedDriveEmail == null) {
            prefsRepo.setConnectedDriveEmail("Connected Google Account")
        }

        when (action) {
            DrivePendingAction.ConnectOnly -> {
                isDriveBusy.value = false
                _events.emit(UiEvent.ShowMessage("Connected Google Drive${email?.let { " ($it)" }.orEmpty()}"))
            }
            DrivePendingAction.BackupNow -> {
                val snapshot = repository.exportBackupSnapshot(uiState.value.preferences.currencySymbol)
                val res = driveManager.uploadBackup(accessToken, snapshot)
                isDriveBusy.value = false
                res.fold(
                    onSuccess = { msg ->
                        prefsRepo.updateBackupResult(System.currentTimeMillis(), "Synced successfully")
                        _events.emit(UiEvent.ShowMessage(msg))
                    },
                    onFailure = { err ->
                        val errMsg = err.localizedMessage ?: "Drive backup failed"
                        prefsRepo.updateBackupResult(System.currentTimeMillis(), "Sync error: $errMsg")
                        _events.emit(UiEvent.ShowMessage(errMsg))
                    }
                )
            }
            DrivePendingAction.FetchForRestore -> {
                val res = driveManager.downloadLatestBackup(accessToken)
                isDriveBusy.value = false
                res.fold(
                    onSuccess = { snapshot -> pendingRestoreSnapshot.value = snapshot },
                    onFailure = { err ->
                        _events.emit(UiEvent.ShowMessage(err.localizedMessage ?: "Could not load backup from Drive"))
                    }
                )
            }
        }
    }

    fun confirmRestoreSnapshot() {
        val snapshot = pendingRestoreSnapshot.value ?: return
        viewModelScope.launch {
            repository.restoreFromBackup(snapshot)
            prefsRepo.setCurrencySymbol(snapshot.currencySymbol)
            pendingRestoreSnapshot.value = null
            _events.emit(UiEvent.ShowMessage("Data restored successfully"))
        }
    }

    fun dismissRestoreSnapshot() {
        pendingRestoreSnapshot.value = null
    }

    fun shareCsvReport() {
        val state = uiState.value
        viewModelScope.launch {
            try {
                val uri = ReportExporter.exportMonthlyCsvFile(
                    context = appContext,
                    monthKey = state.selectedMonthKey,
                    currencySymbol = state.preferences.currencySymbol,
                    wallets = state.wallets,
                    transactions = state.transactions,
                    budgets = state.budgets.map { it.budget },
                    goals = state.savingsGoals,
                    loans = state.loansDues
                )
                _events.emit(UiEvent.ShareFile(uri, "text/csv", "Share CSV Financial Report"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.localizedMessage ?: "CSV export failed"))
            }
        }
    }

    fun saveCsvToUri(uri: Uri) {
        val state = uiState.value
        viewModelScope.launch {
            try {
                ReportExporter.writeCsvToUri(
                    context = appContext,
                    uri = uri,
                    monthKey = state.selectedMonthKey,
                    currencySymbol = state.preferences.currencySymbol,
                    wallets = state.wallets,
                    transactions = state.transactions,
                    budgets = state.budgets.map { it.budget },
                    goals = state.savingsGoals,
                    loans = state.loansDues
                )
                _events.emit(UiEvent.ShowMessage("CSV report saved"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.localizedMessage ?: "Failed to save CSV"))
            }
        }
    }

    fun sharePdfReport() {
        val state = uiState.value
        viewModelScope.launch {
            try {
                val uri = ReportExporter.exportMonthlyPdfFile(
                    context = appContext,
                    monthKey = state.selectedMonthKey,
                    currencySymbol = state.preferences.currencySymbol,
                    wallets = state.wallets,
                    transactions = state.transactions,
                    budgets = state.budgets.map { it.budget },
                    goals = state.savingsGoals,
                    loans = state.loansDues
                )
                _events.emit(UiEvent.ShareFile(uri, "application/pdf", "Share PDF Financial Statement"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.localizedMessage ?: "PDF export failed"))
            }
        }
    }

    fun savePdfToUri(uri: Uri) {
        val state = uiState.value
        viewModelScope.launch {
            try {
                ReportExporter.writePdfToUri(
                    context = appContext,
                    uri = uri,
                    monthKey = state.selectedMonthKey,
                    currencySymbol = state.preferences.currencySymbol,
                    wallets = state.wallets,
                    transactions = state.transactions,
                    budgets = state.budgets.map { it.budget },
                    goals = state.savingsGoals,
                    loans = state.loansDues
                )
                _events.emit(UiEvent.ShowMessage("PDF statement saved"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.localizedMessage ?: "Failed to save PDF"))
            }
        }
    }

    fun exportLocalJsonToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val snapshot = repository.exportBackupSnapshot(uiState.value.preferences.currencySymbol)
                ReportExporter.writeJsonBackupToUri(appContext, uri, snapshot)
                _events.emit(UiEvent.ShowMessage("Local JSON backup saved"))
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.localizedMessage ?: "Backup export failed"))
            }
        }
    }

    fun importLocalJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val snapshot = ReportExporter.readJsonBackupFromUri(appContext, uri)
                pendingRestoreSnapshot.value = snapshot
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.localizedMessage ?: "Invalid backup file"))
            }
        }
    }
}
