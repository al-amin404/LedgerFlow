package com.example.ui.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.AppSignatureInspector
import com.example.cloud.AppSigningInfo
import com.example.cloud.BackupScheduler
import com.example.cloud.DriveAuthOutcome
import com.example.cloud.GoogleDriveBackupManager
import com.example.cloud.SyncDecision
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.QuickLogPresetEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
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
import com.example.data.repository.WalletRemovalResult
import com.example.export.ReportExporter
import com.example.update.GitHubReleaseUpdate
import com.example.update.GitHubUpdateManager
import com.example.update.UpdateCheckOutcome
import com.example.util.FinanceFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

data class SyncConflictState(
    val remote: LedgerFlowBackupSnapshot,
    val localWalletCount: Int,
    val localTransactionCount: Int,
    val localLoanCount: Int,
    val localLastEditMillis: Long
)

sealed interface DrivePendingAction {
    data object ConnectAndSync : DrivePendingAction
    data object SyncNow : DrivePendingAction
    data object FetchForRestore : DrivePendingAction
    data class ResolveKeepLocal(val remoteExportMillis: Long) : DrivePendingAction
}

data class LedgerUiState(
    val preferences: UserPreferences = UserPreferences(),
    val wallets: List<WalletEntity> = emptyList(),
    val archivedWallets: List<WalletEntity> = emptyList(),
    val allWallets: List<WalletEntity> = emptyList(),
    val walletEntryCounts: Map<Long, Int> = emptyMap(),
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
    val quickLogPresets: List<QuickLogPresetEntity> = emptyList(),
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
    val pendingSyncConflict: SyncConflictState? = null,
    val appSigningInfo: AppSigningInfo? = null,
    val driveSetupError: DriveAuthOutcome.ConfigurationError? = null,
    val appUpdate: AppUpdateState = AppUpdateState(),
    val effectiveHideBalances: Boolean = false
) {
    val hasActiveAdvancedFilters: Boolean
        get() = selectedWalletFilterId != null ||
            selectedCategoriesFilter.isNotEmpty() ||
            minAmountFilterCents != null ||
            maxAmountFilterCents != null ||
            searchQuery.isNotBlank()
}

data class AppUpdateState(
    val isChecking: Boolean = false,
    val statusMessage: String? = null,
    val lastCheckedMillis: Long? = null,
    val availableRelease: GitHubReleaseUpdate? = null,
    val showUpdateDialog: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val stageLabel: String? = null,
    val verifiedApkUri: Uri? = null,
    val verifiedSha256: String? = null,
    val downloadError: String? = null,
    val needsUnknownSourcesPermission: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class LaunchDriveConsent(val pendingIntent: PendingIntent) : UiEvent
    data object OpenDriveSetupGuide : UiEvent
    data class ShareFile(val uri: Uri, val mimeType: String, val title: String) : UiEvent
    data class LaunchApkInstaller(val apkUri: Uri) : UiEvent
    data object RequestUnknownSourcesPermission : UiEvent
    data class OpenExternalUrl(val url: String) : UiEvent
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
    val pendingSyncConflict: SyncConflictState? = null,
    val driveSetupError: DriveAuthOutcome.ConfigurationError? = null,
    val appUpdate: AppUpdateState = AppUpdateState(),
    val balanceVisibilityToggled: Boolean = false
)

private data class DomainBundle(
    val prefs: UserPreferences,
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val goals: List<SavingsGoalEntity>,
    val loans: List<LoanDueEntity>,
    val quickLogPresets: List<QuickLogPresetEntity>
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val driveManager: GoogleDriveBackupManager,
    private val appContext: Context,
    private val updateManager: GitHubUpdateManager = GitHubUpdateManager(appContext)
) : ViewModel() {

    private val selectedMonthKey = MutableStateFlow(FinanceFormatters.currentMonthKey())
    private val historyPeriodFilter = MutableStateFlow(HistoryPeriodFilter.ALL_TIME)
    private val txTypeFilter = MutableStateFlow<TransactionType?>(null)
    private val advancedFilters = MutableStateFlow(AdvancedFilterCriteria())
    private val isDriveBusy = MutableStateFlow(false)
    private val pendingRestoreSnapshot = MutableStateFlow<LedgerFlowBackupSnapshot?>(null)
    private val pendingSyncConflict = MutableStateFlow<SyncConflictState?>(null)
    private val driveSetupError = MutableStateFlow<DriveAuthOutcome.ConfigurationError?>(null)
    private val appUpdateState = MutableStateFlow(AppUpdateState())
    private val balanceVisibilityToggled = MutableStateFlow(false)
    private val signingInfo: AppSigningInfo by lazy { AppSignatureInspector.inspect(appContext) }
    private var pendingDriveAction: DrivePendingAction? = null
    private var pendingRestoreFromDrive = false
    private val syncMutex = Mutex()
    private var autoSyncJob: Job? = null
    private var updateDownloadJob: Job? = null

    private val _biometricSessionUnlocked = MutableStateFlow<Boolean?>(null)
    val biometricSessionUnlocked: StateFlow<Boolean?> = _biometricSessionUnlocked

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    fun initializeBiometricSessionIfNeeded(biometricLockEnabled: Boolean) {
        if (_biometricSessionUnlocked.value == null) {
            _biometricSessionUnlocked.value = !biometricLockEnabled
        }
    }

    fun markBiometricSessionUnlocked() {
        _biometricSessionUnlocked.value = true
    }

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
            val prefs = prefsRepo.getSnapshot()
            if (!prefs.quickLogDefaultsSeeded) {
                repository.seedDefaultQuickLogPresetsIfEmpty()
                prefsRepo.markQuickLogDefaultsSeeded()
            }
            prefsRepo.ensureDeviceId()
        }
    }

    private val filterFlow = combine(
        selectedMonthKey,
        historyPeriodFilter,
        txTypeFilter,
        advancedFilters,
        isDriveBusy,
        pendingRestoreSnapshot,
        pendingSyncConflict,
        driveSetupError,
        appUpdateState,
        balanceVisibilityToggled
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        FilterState(
            monthKey = arr[0] as String,
            historyPeriod = arr[1] as HistoryPeriodFilter,
            txType = arr[2] as TransactionType?,
            advanced = arr[3] as AdvancedFilterCriteria,
            isDriveBusy = arr[4] as Boolean,
            pendingRestore = arr[5] as LedgerFlowBackupSnapshot?,
            pendingSyncConflict = arr[6] as SyncConflictState?,
            driveSetupError = arr[7] as DriveAuthOutcome.ConfigurationError?,
            appUpdate = arr[8] as AppUpdateState,
            balanceVisibilityToggled = arr[9] as Boolean
        )
    }

    private val domainFlow = combine(
        prefsRepo.preferencesFlow,
        repository.allWallets,
        repository.allCategories,
        repository.allTransactions,
        repository.allBudgets,
        repository.allSavingsGoals,
        repository.allLoansDues,
        repository.allQuickLogPresets
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        DomainBundle(
            prefs = arr[0] as UserPreferences,
            wallets = arr[1] as List<WalletEntity>,
            categories = arr[2] as List<CategoryEntity>,
            transactions = arr[3] as List<TransactionEntity>,
            budgets = arr[4] as List<BudgetEntity>,
            goals = arr[5] as List<SavingsGoalEntity>,
            loans = arr[6] as List<LoanDueEntity>,
            quickLogPresets = arr[7] as List<QuickLogPresetEntity>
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

        val activeWallets = domain.wallets.filter { !it.isArchived }
        val archivedWallets = domain.wallets.filter { it.isArchived }
        val entryCounts = computeWalletEntryCounts(
            transactions = domain.transactions,
            loans = domain.loans,
            goals = domain.goals
        )

        LedgerUiState(
            preferences = domain.prefs,
            wallets = activeWallets,
            archivedWallets = archivedWallets,
            allWallets = domain.wallets,
            walletEntryCounts = entryCounts,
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
            quickLogPresets = domain.quickLogPresets,
            selectedMonthKey = filter.monthKey,
            selectedWalletFilterId = adv.walletId,
            selectedCategoriesFilter = adv.categories,
            minAmountFilterCents = adv.minAmountCents,
            maxAmountFilterCents = adv.maxAmountCents,
            maxTransactionAmountCents = (domain.transactions.maxOfOrNull { it.amountCents + it.feeCents } ?: 0L).coerceAtLeast(100_00L),
            txTypeFilter = filter.txType,
            searchQuery = adv.query,
            totalNetWorthCents = activeWallets.sumOf { it.balanceCents },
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
            pendingSyncConflict = filter.pendingSyncConflict,
            appSigningInfo = signingInfo,
            driveSetupError = filter.driveSetupError,
            appUpdate = filter.appUpdate,
            effectiveHideBalances = domain.prefs.hideBalances xor filter.balanceVisibilityToggled
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LedgerUiState()
    )

    private suspend fun markLocalEditedAndQueueSync() {
        prefsRepo.markLocalMutation()
        val prefs = prefsRepo.getSnapshot()
        if (prefs.autoSyncEnabled && !prefs.connectedDriveEmail.isNullOrBlank()) {
            BackupScheduler.schedulePendingSync(appContext)
            autoSyncJob?.cancel()
            autoSyncJob = viewModelScope.launch {
                delay(1800L)
                performTwoWaySync(
                    interactiveContext = appContext,
                    silent = true,
                    uploadWhenRemoteMissing = false
                )
            }
        }
    }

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
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage(if (existingId == 0L) "Wallet created" else "Wallet updated"))
        }
    }

    fun reorderWallets(orderedWalletIds: List<Long>) {
        if (orderedWalletIds.size < 2) return
        viewModelScope.launch {
            repository.reorderWallets(orderedWalletIds)
            markLocalEditedAndQueueSync()
        }
    }

    fun deleteWallet(walletId: Long) {
        viewModelScope.launch {
            when (val result = repository.removeOrArchiveWallet(walletId)) {
                is WalletRemovalResult.Deleted -> {
                    if (advancedFilters.value.walletId == walletId) {
                        advancedFilters.value = advancedFilters.value.copy(walletId = null)
                    }
                    markLocalEditedAndQueueSync()
                    _events.emit(UiEvent.ShowMessage("Wallet deleted"))
                }
                is WalletRemovalResult.Archived -> {
                    markLocalEditedAndQueueSync()
                    val plural = if (result.entryCount == 1) "entry" else "entries"
                    _events.emit(
                        UiEvent.ShowMessage(
                            "Wallet archived to preserve ${result.entryCount} linked $plural"
                        )
                    )
                }
            }
        }
    }

    fun unarchiveWallet(walletId: Long) {
        viewModelScope.launch {
            repository.unarchiveWallet(walletId)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Wallet restored to active wallets"))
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
            markLocalEditedAndQueueSync()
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
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Category '$trimmed' updated"))
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Category removed"))
        }
    }

    fun saveQuickLogPreset(
        existingId: Long = 0L,
        title: String,
        category: String,
        type: TransactionType,
        amountCents: Long,
        note: String
    ) {
        val cleanTitle = title.trim()
        val cleanCategory = category.trim()
        if (cleanTitle.isBlank() || cleanCategory.isBlank() || amountCents <= 0L) return
        val normalizedType = if (type == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
        viewModelScope.launch {
            repository.saveQuickLogPreset(
                QuickLogPresetEntity(
                    id = existingId,
                    title = cleanTitle,
                    category = cleanCategory,
                    type = normalizedType.name,
                    amountCents = amountCents,
                    note = note.trim()
                )
            )
            prefsRepo.markQuickLogDefaultsSeeded()
            markLocalEditedAndQueueSync()
            _events.emit(
                UiEvent.ShowMessage(
                    if (existingId == 0L) "Quick Log item added" else "Quick Log item updated"
                )
            )
        }
    }

    fun deleteQuickLogPreset(presetId: Long) {
        viewModelScope.launch {
            repository.deleteQuickLogPreset(presetId)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Quick Log item removed"))
        }
    }

    fun reorderQuickLogPresets(orderedIds: List<Long>) {
        if (orderedIds.size < 2) return
        viewModelScope.launch {
            repository.reorderQuickLogPresets(orderedIds)
            markLocalEditedAndQueueSync()
        }
    }

    fun restoreDefaultQuickLogPresets() {
        viewModelScope.launch {
            repository.seedDefaultQuickLogPresetsIfEmpty()
            prefsRepo.markQuickLogDefaultsSeeded()
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Default Quick Log items loaded"))
        }
    }

    fun setShowRecentInQuickLog(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setShowRecentInQuickLog(enabled)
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
            markLocalEditedAndQueueSync()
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
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Transaction updated"))
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Transaction deleted & balance updated"))
        }
    }

    fun saveBudget(category: String, limitCents: Long) {
        if (limitCents <= 0L) return
        viewModelScope.launch {
            repository.upsertBudget(category, selectedMonthKey.value, limitCents)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Budget saved for $category"))
        }
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            repository.deleteBudget(budgetId)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Budget removed"))
        }
    }

    fun saveSavingsGoal(
        existingId: Long = 0L,
        name: String,
        targetCents: Long,
        savedCents: Long = 0L,
        targetDateMillis: Long? = null,
        walletId: Long? = null,
        colorHex: Long,
        iconKey: String = "SAVINGS",
        note: String = ""
    ) {
        if (name.isBlank() || targetCents <= 0L) return
        viewModelScope.launch {
            repository.saveSavingsGoal(
                SavingsGoalEntity(
                    id = existingId,
                    name = name.trim(),
                    targetCents = targetCents,
                    savedCents = savedCents.coerceAtLeast(0L),
                    targetDateMillis = targetDateMillis,
                    walletId = walletId,
                    colorHex = colorHex,
                    iconKey = iconKey,
                    note = note.trim()
                )
            )
            markLocalEditedAndQueueSync()
            _events.emit(
                UiEvent.ShowMessage(
                    if (existingId == 0L) "Savings goal created" else "Savings goal updated"
                )
            )
        }
    }

    fun contributeToSavings(
        goalId: Long,
        amountCents: Long,
        sourceWalletId: Long?,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            repository.contributeToSavingsGoal(goalId, amountCents, sourceWalletId, timestampMillis)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Funds deposited to savings goal"))
        }
    }

    fun withdrawFromSavings(
        goalId: Long,
        amountCents: Long,
        destinationWalletId: Long?,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        if (amountCents <= 0L) return
        viewModelScope.launch {
            repository.withdrawFromSavingsGoal(goalId, amountCents, destinationWalletId, timestampMillis)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Funds withdrawn from savings goal"))
        }
    }

    fun deleteSavingsGoal(goalId: Long) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goalId)
            markLocalEditedAndQueueSync()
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
            markLocalEditedAndQueueSync()
            _events.emit(
                UiEvent.ShowMessage(
                    if (existingId == 0L) "${direction.label} record saved" else "${direction.label} record updated"
                )
            )
        }
    }

    fun recordLoanPayment(
        loanId: Long,
        paymentCents: Long,
        walletId: Long?,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        if (paymentCents <= 0L) return
        viewModelScope.launch {
            repository.recordLoanPayment(loanId, paymentCents, walletId, timestampMillis)
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Payment recorded"))
        }
    }

    fun deleteLoanDue(loanId: Long) {
        viewModelScope.launch {
            repository.deleteLoanDue(loanId)
            markLocalEditedAndQueueSync()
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
            markLocalEditedAndQueueSync()
            _events.emit(UiEvent.ShowMessage("Currency updated to ${symbol.trim()}"))
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricLockEnabled(enabled) }
    }

    fun setHideBalances(enabled: Boolean) {
        balanceVisibilityToggled.value = false
        viewModelScope.launch { prefsRepo.setHideBalances(enabled) }
    }

    fun toggleSessionBalanceVisibility() {
        balanceVisibilityToggled.value = !balanceVisibilityToggled.value
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoSyncEnabled(enabled)
            if (enabled) {
                val prefs = prefsRepo.getSnapshot()
                if (!prefs.connectedDriveEmail.isNullOrBlank()) {
                    BackupScheduler.schedulePendingSync(appContext)
                    performTwoWaySync(
                        interactiveContext = appContext,
                        silent = true,
                        uploadWhenRemoteMissing = false
                    )
                }
                _events.emit(UiEvent.ShowMessage("Auto-sync across devices enabled"))
            } else {
                autoSyncJob?.cancel()
                BackupScheduler.cancelPendingSync(appContext)
                _events.emit(UiEvent.ShowMessage("Auto-sync paused — use Sync Now anytime"))
            }
        }
    }

    fun disconnectGoogleDrive() {
        viewModelScope.launch {
            autoSyncJob?.cancel()
            BackupScheduler.cancelPendingSync(appContext)
            pendingSyncConflict.value = null
            driveSetupError.value = null
            prefsRepo.setAutoSyncEnabled(false)
            prefsRepo.setConnectedDriveEmail(null)
            _events.emit(UiEvent.ShowMessage("Google Drive disconnected — records kept offline"))
        }
    }

    fun dismissDriveSetupError() {
        driveSetupError.value = null
    }

    fun onAppForegrounded(interactiveContext: Context) {
        viewModelScope.launch {
            val prefs = prefsRepo.getSnapshot()
            if (!prefs.autoSyncEnabled || prefs.connectedDriveEmail.isNullOrBlank()) return@launch
            if (pendingSyncConflict.value != null) return@launch
            performTwoWaySync(
                interactiveContext = interactiveContext,
                silent = true,
                uploadWhenRemoteMissing = false
            )
        }
    }

    fun connectGoogleDrive(interactiveContext: Context) {
        runDriveAction(interactiveContext, DrivePendingAction.ConnectAndSync)
    }

    fun syncNowWithDrive(interactiveContext: Context) {
        runDriveAction(interactiveContext, DrivePendingAction.SyncNow)
    }

    fun fetchBackupFromDrive(interactiveContext: Context) {
        runDriveAction(interactiveContext, DrivePendingAction.FetchForRestore)
    }

    fun resolveConflictUseCloud() {
        val conflict = pendingSyncConflict.value ?: return
        viewModelScope.launch {
            syncMutex.withLock {
                val remote = conflict.remote
                repository.restoreFromBackup(remote)
                prefsRepo.setCurrencySymbol(remote.currencySymbol)
                val fromDevice = remote.sourceDeviceName.ifBlank { "cloud" }
                prefsRepo.markSyncCompleted(
                    cloudExportMillis = remote.exportedAtMillis,
                    status = "Resolved using $fromDevice"
                )
                BackupScheduler.cancelPendingSync(appContext)
                pendingSyncConflict.value = null
                _events.emit(UiEvent.ShowMessage("Synced using cloud version ($fromDevice)"))
            }
        }
    }

    fun resolveConflictKeepLocal(interactiveContext: Context) {
        val conflict = pendingSyncConflict.value ?: return
        runDriveAction(
            interactiveContext,
            DrivePendingAction.ResolveKeepLocal(conflict.remote.exportedAtMillis)
        )
    }

    fun dismissSyncConflict() {
        pendingSyncConflict.value = null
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
        val action = pendingDriveAction ?: DrivePendingAction.ConnectAndSync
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
            DrivePendingAction.ConnectAndSync -> {
                prefsRepo.setAutoSyncEnabled(true)
                isDriveBusy.value = false
                performTwoWaySync(
                    interactiveContext = appContext,
                    silent = false,
                    uploadWhenRemoteMissing = true,
                    alreadyAuthorizedToken = accessToken,
                    alreadyAuthorizedEmail = email
                )
            }
            DrivePendingAction.SyncNow -> {
                isDriveBusy.value = false
                performTwoWaySync(
                    interactiveContext = appContext,
                    silent = false,
                    uploadWhenRemoteMissing = true,
                    alreadyAuthorizedToken = accessToken,
                    alreadyAuthorizedEmail = email
                )
            }
            DrivePendingAction.FetchForRestore -> {
                val res = driveManager.downloadLatestBackup(accessToken)
                isDriveBusy.value = false
                res.fold(
                    onSuccess = { snapshot ->
                        pendingRestoreFromDrive = true
                        pendingRestoreSnapshot.value = snapshot
                    },
                    onFailure = { err ->
                        _events.emit(UiEvent.ShowMessage(err.localizedMessage ?: "Could not load backup from Drive"))
                    }
                )
            }
            is DrivePendingAction.ResolveKeepLocal -> {
                syncMutex.withLock {
                    try {
                        val deviceId = prefsRepo.ensureDeviceId()
                        val exportMillis = maxOf(System.currentTimeMillis(), action.remoteExportMillis + 1L)
                        val snapshot = repository.exportBackupSnapshot(
                            currencySymbol = uiState.value.preferences.currencySymbol,
                            sourceDeviceId = deviceId,
                            sourceDeviceName = Build.MODEL.orEmpty(),
                            exportedAtMillis = exportMillis
                        )
                        val res = driveManager.uploadBackup(accessToken, snapshot)
                        res.fold(
                            onSuccess = {
                                prefsRepo.markSyncCompleted(
                                    cloudExportMillis = snapshot.exportedAtMillis,
                                    status = "Resolved keeping this device"
                                )
                                BackupScheduler.cancelPendingSync(appContext)
                                pendingSyncConflict.value = null
                                _events.emit(UiEvent.ShowMessage("Synced keeping this device's data"))
                            },
                            onFailure = { err ->
                                _events.emit(UiEvent.ShowMessage(err.localizedMessage ?: "Failed to upload local copy"))
                            }
                        )
                    } finally {
                        isDriveBusy.value = false
                    }
                }
            }
        }
    }

    private suspend fun performTwoWaySync(
        interactiveContext: Context,
        silent: Boolean,
        uploadWhenRemoteMissing: Boolean,
        alreadyAuthorizedToken: String? = null,
        alreadyAuthorizedEmail: String? = null
    ) {
        syncMutex.withLock {
            val prefs = prefsRepo.getSnapshot()
            if (silent && (!prefs.autoSyncEnabled || prefs.connectedDriveEmail.isNullOrBlank())) {
                return@withLock
            }
            if (pendingSyncConflict.value != null && silent) {
                return@withLock
            }

            isDriveBusy.value = true
            try {
                val accessToken: String
                val email: String?
                if (alreadyAuthorizedToken != null) {
                    accessToken = alreadyAuthorizedToken
                    email = alreadyAuthorizedEmail
                } else {
                    when (val auth = driveManager.authorizeDrive(interactiveContext)) {
                        is DriveAuthOutcome.Authorized -> {
                            driveSetupError.value = null
                            accessToken = auth.accessToken
                            email = auth.email
                        }
                        is DriveAuthOutcome.NeedsResolution -> {
                            if (!silent) {
                                _events.emit(UiEvent.LaunchDriveConsent(auth.pendingIntent))
                            } else {
                                prefsRepo.updateBackupResult(
                                    System.currentTimeMillis(),
                                    "Re-authorization required in Settings"
                                )
                            }
                            return@withLock
                        }
                        is DriveAuthOutcome.ConfigurationError -> {
                            driveSetupError.value = auth
                            if (!silent) {
                                _events.emit(UiEvent.OpenDriveSetupGuide)
                            } else {
                                prefsRepo.updateBackupResult(
                                    System.currentTimeMillis(),
                                    "OAuth setup needed: ${auth.title}"
                                )
                            }
                            return@withLock
                        }
                        is DriveAuthOutcome.Failed -> {
                            if (!silent) {
                                _events.emit(UiEvent.ShowMessage(auth.message))
                            } else {
                                prefsRepo.updateBackupResult(
                                    System.currentTimeMillis(),
                                    "Auto-sync deferred: ${auth.message}"
                                )
                            }
                            return@withLock
                        }
                    }
                }

                if (!email.isNullOrBlank()) {
                    prefsRepo.setConnectedDriveEmail(email)
                } else if (prefsRepo.getSnapshot().connectedDriveEmail == null) {
                    prefsRepo.setConnectedDriveEmail("Connected Google Account")
                }

                val deviceId = prefsRepo.ensureDeviceId()
                val latestPrefs = prefsRepo.getSnapshot()
                val localSnapshot = repository.exportBackupSnapshot(
                    currencySymbol = latestPrefs.currencySymbol,
                    sourceDeviceId = deviceId,
                    sourceDeviceName = Build.MODEL.orEmpty()
                )
                val hasLocalData = localSnapshot.wallets.isNotEmpty() ||
                    localSnapshot.transactions.isNotEmpty() ||
                    localSnapshot.budgets.isNotEmpty() ||
                    localSnapshot.savingsGoals.isNotEmpty() ||
                    localSnapshot.loansDues.isNotEmpty()
                val hasLocalUnsynced = latestPrefs.hasPendingLocalChanges ||
                    (latestPrefs.lastSyncedCloudExportMillis == 0L && hasLocalData)

                val remote = driveManager.fetchLatestBackupOrNull(accessToken).getOrElse { err ->
                    val errMsg = err.localizedMessage ?: "Failed to check Google Drive"
                    prefsRepo.updateBackupResult(System.currentTimeMillis(), "Sync error: $errMsg")
                    if (latestPrefs.autoSyncEnabled) {
                        BackupScheduler.schedulePendingSync(appContext)
                    }
                    if (!silent) _events.emit(UiEvent.ShowMessage(errMsg))
                    return@withLock
                }

                when (
                    val decision = GoogleDriveBackupManager.evaluateSyncDecision(
                        hasLocalUnsyncedChanges = hasLocalUnsynced,
                        lastSyncedCloudExportMillis = latestPrefs.lastSyncedCloudExportMillis,
                        localDeviceId = deviceId,
                        remote = remote,
                        uploadWhenRemoteMissing = uploadWhenRemoteMissing
                    )
                ) {
                    is SyncDecision.AlreadyInSync -> {
                        if (remote != null && latestPrefs.lastSyncedCloudExportMillis == 0L) {
                            prefsRepo.markSyncCompleted(remote.exportedAtMillis, "Up to date")
                        } else {
                            prefsRepo.updateBackupResult(System.currentTimeMillis(), "Up to date")
                        }
                        BackupScheduler.cancelPendingSync(appContext)
                        if (!silent) _events.emit(UiEvent.ShowMessage("All data is up to date"))
                    }
                    is SyncDecision.UploadLocal -> {
                        driveManager.uploadBackup(accessToken, localSnapshot).fold(
                            onSuccess = {
                                prefsRepo.markSyncCompleted(
                                    cloudExportMillis = localSnapshot.exportedAtMillis,
                                    status = "Synced to Drive"
                                )
                                BackupScheduler.cancelPendingSync(appContext)
                                if (!silent) _events.emit(UiEvent.ShowMessage("Synced with Google Drive"))
                            },
                            onFailure = { err ->
                                val errMsg = err.localizedMessage ?: "Drive sync failed"
                                prefsRepo.updateBackupResult(System.currentTimeMillis(), "Sync error: $errMsg")
                                if (latestPrefs.autoSyncEnabled) {
                                    BackupScheduler.schedulePendingSync(appContext)
                                }
                                if (!silent) _events.emit(UiEvent.ShowMessage(errMsg))
                            }
                        )
                    }
                    is SyncDecision.PullRemote -> {
                        repository.restoreFromBackup(decision.remote)
                        prefsRepo.setCurrencySymbol(decision.remote.currencySymbol)
                        val fromDevice = decision.remote.sourceDeviceName.ifBlank { "other device" }
                        prefsRepo.markSyncCompleted(
                            cloudExportMillis = decision.remote.exportedAtMillis,
                            status = "Synced from $fromDevice"
                        )
                        BackupScheduler.cancelPendingSync(appContext)
                        _events.emit(UiEvent.ShowMessage("Updated from $fromDevice"))
                    }
                    is SyncDecision.Conflict -> {
                        pendingSyncConflict.value = SyncConflictState(
                            remote = decision.remote,
                            localWalletCount = localSnapshot.wallets.size,
                            localTransactionCount = localSnapshot.transactions.size,
                            localLoanCount = localSnapshot.loansDues.size,
                            localLastEditMillis = maxOf(
                                latestPrefs.lastLocalMutationMillis,
                                latestPrefs.lastBackupTimestampMillis ?: 0L
                            )
                        )
                        prefsRepo.updateBackupResult(
                            System.currentTimeMillis(),
                            "Sync conflict detected — choose version"
                        )
                        if (!silent) {
                            _events.emit(UiEvent.ShowMessage("Sync conflict detected — review options"))
                        }
                    }
                }
            } finally {
                isDriveBusy.value = false
            }
        }
    }

    fun confirmRestoreSnapshot() {
        val snapshot = pendingRestoreSnapshot.value ?: return
        val fromDrive = pendingRestoreFromDrive
        viewModelScope.launch {
            repository.restoreFromBackup(snapshot)
            prefsRepo.setCurrencySymbol(snapshot.currencySymbol)
            pendingRestoreSnapshot.value = null
            pendingRestoreFromDrive = false
            if (fromDrive) {
                prefsRepo.markSyncCompleted(
                    cloudExportMillis = snapshot.exportedAtMillis,
                    status = "Restored from Drive"
                )
            } else {
                markLocalEditedAndQueueSync()
            }
            _events.emit(UiEvent.ShowMessage("Data restored successfully"))
        }
    }

    fun dismissRestoreSnapshot() {
        pendingRestoreSnapshot.value = null
        pendingRestoreFromDrive = false
    }

    fun shareCsvReport() {
        val state = uiState.value
        viewModelScope.launch {
            try {
                val uri = ReportExporter.exportMonthlyCsvFile(
                    context = appContext,
                    monthKey = state.selectedMonthKey,
                    currencySymbol = state.preferences.currencySymbol,
                    wallets = state.allWallets,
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
                    wallets = state.allWallets,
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
                    wallets = state.allWallets,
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
                    wallets = state.allWallets,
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
                val deviceId = prefsRepo.ensureDeviceId()
                val snapshot = repository.exportBackupSnapshot(
                    currencySymbol = uiState.value.preferences.currencySymbol,
                    sourceDeviceId = deviceId,
                    sourceDeviceName = Build.MODEL.orEmpty()
                )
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
                pendingRestoreFromDrive = false
                pendingRestoreSnapshot.value = snapshot
            } catch (e: Exception) {
                _events.emit(UiEvent.ShowMessage(e.localizedMessage ?: "Invalid backup file"))
            }
        }
    }

    fun checkForUpdates() {
        val current = appUpdateState.value
        if (current.isChecking || current.isDownloading) return

        viewModelScope.launch {
            appUpdateState.value = current.copy(
                isChecking = true,
                downloadError = null,
                statusMessage = "Checking ${GitHubUpdateManager.GITHUB_OWNER}/${GitHubUpdateManager.GITHUB_REPO}..."
            )
            when (val outcome = updateManager.checkForUpdates()) {
                is UpdateCheckOutcome.UpdateAvailable -> {
                    val isSameCached = current.availableRelease?.tagName == outcome.release.tagName &&
                        current.verifiedApkUri != null
                    appUpdateState.value = AppUpdateState(
                        isChecking = false,
                        statusMessage = "Update available: ${outcome.release.tagName}",
                        lastCheckedMillis = System.currentTimeMillis(),
                        availableRelease = outcome.release,
                        showUpdateDialog = true,
                        verifiedApkUri = if (isSameCached) current.verifiedApkUri else null,
                        verifiedSha256 = if (isSameCached) current.verifiedSha256 else null
                    )
                }
                is UpdateCheckOutcome.UpToDate -> {
                    appUpdateState.value = AppUpdateState(
                        isChecking = false,
                        statusMessage = "You're up to date (v${outcome.currentVersion})",
                        lastCheckedMillis = System.currentTimeMillis(),
                        availableRelease = null,
                        showUpdateDialog = false
                    )
                    _events.emit(UiEvent.ShowMessage("HisabBee v${outcome.currentVersion} is up to date"))
                }
                is UpdateCheckOutcome.Error -> {
                    appUpdateState.value = current.copy(
                        isChecking = false,
                        lastCheckedMillis = System.currentTimeMillis(),
                        statusMessage = outcome.message
                    )
                    _events.emit(UiEvent.ShowMessage(outcome.message))
                }
            }
        }
    }

    fun openAvailableUpdateDialog() {
        val current = appUpdateState.value
        if (current.availableRelease != null) {
            appUpdateState.value = current.copy(showUpdateDialog = true)
        }
    }

    fun dismissUpdateDialog() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        val current = appUpdateState.value
        appUpdateState.value = current.copy(
            showUpdateDialog = false,
            isDownloading = false,
            stageLabel = if (current.isDownloading) null else current.stageLabel
        )
    }

    fun downloadAndInstallUpdate() {
        val current = appUpdateState.value
        val release = current.availableRelease ?: return
        if (current.isDownloading) return

        val readyUri = current.verifiedApkUri
        if (readyUri != null) {
            viewModelScope.launch {
                launchInstallerOrRequestPermission(readyUri)
            }
            return
        }

        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            appUpdateState.value = appUpdateState.value.copy(
                isDownloading = true,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes.coerceAtLeast(0L),
                stageLabel = "Preparing update...",
                downloadError = null,
                needsUnknownSourcesPermission = false
            )
            val result = updateManager.downloadAndVerifyUpdate(
                release = release,
                onStageChange = { stage ->
                    appUpdateState.value = appUpdateState.value.copy(stageLabel = stage)
                },
                onProgress = { downloaded, total ->
                    appUpdateState.value = appUpdateState.value.copy(
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                }
            )
            result.fold(
                onSuccess = { verified ->
                    appUpdateState.value = appUpdateState.value.copy(
                        isDownloading = false,
                        stageLabel = "SHA-256 verified",
                        verifiedApkUri = verified.apkUri,
                        verifiedSha256 = verified.sha256Hex,
                        downloadError = null
                    )
                    launchInstallerOrRequestPermission(verified.apkUri)
                },
                onFailure = { err ->
                    appUpdateState.value = appUpdateState.value.copy(
                        isDownloading = false,
                        stageLabel = null,
                        verifiedApkUri = null,
                        verifiedSha256 = null,
                        downloadError = err.localizedMessage ?: "Failed to download or verify APK."
                    )
                }
            )
        }
    }

    fun onUnknownSourcesPermissionResult() {
        val current = appUpdateState.value
        val readyUri = current.verifiedApkUri ?: return
        viewModelScope.launch {
            if (canInstallUnknownApps()) {
                appUpdateState.value = current.copy(
                    needsUnknownSourcesPermission = false,
                    downloadError = null
                )
                _events.emit(UiEvent.LaunchApkInstaller(readyUri))
            } else {
                appUpdateState.value = current.copy(
                    needsUnknownSourcesPermission = true,
                    downloadError = "Allow 'Install unknown apps' for HisabBee to install the verified APK."
                )
            }
        }
    }

    fun openUpdateReleaseInBrowser() {
        val url = appUpdateState.value.availableRelease?.htmlUrl ?: GitHubUpdateManager.RELEASES_PAGE_URL
        if (!GitHubUpdateManager.isTrustedGitHubUrl(url)) return
        viewModelScope.launch {
            _events.emit(UiEvent.OpenExternalUrl(url))
        }
    }

    private suspend fun launchInstallerOrRequestPermission(apkUri: Uri) {
        if (canInstallUnknownApps()) {
            appUpdateState.value = appUpdateState.value.copy(
                needsUnknownSourcesPermission = false,
                downloadError = null
            )
            _events.emit(UiEvent.LaunchApkInstaller(apkUri))
        } else {
            appUpdateState.value = appUpdateState.value.copy(
                needsUnknownSourcesPermission = true,
                downloadError = null
            )
            _events.emit(UiEvent.RequestUnknownSourcesPermission)
        }
    }

    private fun canInstallUnknownApps(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    companion object {
        fun computeWalletEntryCounts(
            transactions: List<TransactionEntity>,
            loans: List<LoanDueEntity>,
            goals: List<SavingsGoalEntity>
        ): Map<Long, Int> {
            val counts = mutableMapOf<Long, Int>()
            transactions.forEach { tx ->
                counts[tx.walletId] = (counts[tx.walletId] ?: 0) + 1
                val dest = tx.destinationWalletId
                if (dest != null && dest != tx.walletId) {
                    counts[dest] = (counts[dest] ?: 0) + 1
                }
            }
            loans.forEach { loan ->
                val wid = loan.walletId
                if (wid != null) {
                    counts[wid] = (counts[wid] ?: 0) + 1
                }
            }
            goals.forEach { goal ->
                val wid = goal.walletId
                if (wid != null) {
                    counts[wid] = (counts[wid] ?: 0) + 1
                }
            }
            return counts
        }
    }
}
