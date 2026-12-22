package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.LedgerFlowDatabase
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.QuickLogPresetEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.BackupSnapshotValidator
import com.example.data.model.DefaultCategories
import com.example.data.model.DefaultQuickLogPresets
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanDirection
import com.example.data.model.LoanStatus
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

sealed interface WalletRemovalResult {
    data object Deleted : WalletRemovalResult
    data class Archived(val entryCount: Int) : WalletRemovalResult
}

class LedgerRepository(private val db: LedgerFlowDatabase) {
    private val walletDao = db.walletDao()
    private val transactionDao = db.transactionDao()
    private val categoryDao = db.categoryDao()
    private val budgetDao = db.budgetDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val loanDueDao = db.loanDueDao()
    private val quickLogPresetDao = db.quickLogPresetDao()

    val activeWallets: Flow<List<WalletEntity>> = walletDao.observeActiveWallets()
    val allWallets: Flow<List<WalletEntity>> = walletDao.observeAllWallets()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val allBudgets: Flow<List<BudgetEntity>> = budgetDao.observeAllBudgets()
    val allSavingsGoals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAllGoals()
    val allLoansDues: Flow<List<LoanDueEntity>> = loanDueDao.observeAllLoans()
    val allQuickLogPresets: Flow<List<QuickLogPresetEntity>> = quickLogPresetDao.observeAllPresets()

    suspend fun ensureDefaultCategories() {
        db.withTransaction {
            if (categoryDao.countCategories() == 0) {
                val defaults = DefaultCategories.seed.map { (name, group, style) ->
                    CategoryEntity(
                        name = name,
                        groupType = group.name,
                        colorHex = style.first,
                        iconKey = style.second,
                        isCustom = false
                    )
                }
                categoryDao.insertAll(defaults)
            }
        }
    }

    suspend fun seedDefaultQuickLogPresetsIfEmpty() {
        db.withTransaction {
            if (quickLogPresetDao.countPresets() == 0) {
                val now = System.currentTimeMillis()
                val defaults = DefaultQuickLogPresets.seed.mapIndexed { index, item ->
                    QuickLogPresetEntity(
                        title = item.title,
                        category = item.category,
                        type = item.type.name,
                        amountCents = item.amountCents,
                        note = item.note,
                        sortOrder = index,
                        createdAtMillis = now + index
                    )
                }
                quickLogPresetDao.insertAll(defaults)
            }
        }
    }

    suspend fun saveQuickLogPreset(preset: QuickLogPresetEntity): Long {
        return db.withTransaction {
            if (preset.id == 0L) {
                val nextOrder = (quickLogPresetDao.getMaxSortOrder() ?: -1) + 1
                quickLogPresetDao.insert(preset.copy(sortOrder = nextOrder))
            } else {
                val existing = quickLogPresetDao.getById(preset.id)
                val merged = if (existing != null) {
                    preset.copy(
                        sortOrder = existing.sortOrder,
                        createdAtMillis = existing.createdAtMillis
                    )
                } else {
                    preset
                }
                quickLogPresetDao.update(merged)
                preset.id
            }
        }
    }

    suspend fun reorderQuickLogPresets(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                quickLogPresetDao.updateSortOrder(id, index)
            }
        }
    }

    suspend fun deleteQuickLogPreset(presetId: Long) {
        quickLogPresetDao.deleteById(presetId)
    }

    suspend fun addCategory(category: CategoryEntity): Long = categoryDao.insert(category)

    suspend fun updateCategory(oldCategory: CategoryEntity, updatedCategory: CategoryEntity) {
        db.withTransaction {
            categoryDao.update(updatedCategory)
            if (oldCategory.name != updatedCategory.name) {
                transactionDao.renameCategory(oldCategory.name, updatedCategory.name)
                budgetDao.renameCategory(oldCategory.name, updatedCategory.name)
                quickLogPresetDao.renameCategory(oldCategory.name, updatedCategory.name)
            }
        }
    }

    suspend fun deleteCategory(categoryId: Long) = categoryDao.deleteById(categoryId)

    suspend fun saveWallet(wallet: WalletEntity): Long {
        return db.withTransaction {
            if (wallet.id == 0L) {
                val nextOrder = (walletDao.getMaxSortOrder() ?: -1) + 1
                walletDao.insert(wallet.copy(sortOrder = nextOrder))
            } else {
                val existing = walletDao.getWalletById(wallet.id)
                val merged = if (existing != null) {
                    wallet.copy(
                        isArchived = existing.isArchived,
                        sortOrder = existing.sortOrder,
                        createdAtMillis = existing.createdAtMillis
                    )
                } else {
                    wallet
                }
                walletDao.update(merged)
                wallet.id
            }
        }
    }

    suspend fun reorderWallets(orderedWalletIds: List<Long>) {
        db.withTransaction {
            orderedWalletIds.forEachIndexed { index, id ->
                walletDao.updateSortOrder(id, index)
            }
        }
    }

    suspend fun countLinkedEntriesForWallet(walletId: Long): Int {
        return transactionDao.countForWallet(walletId) +
            loanDueDao.countForWallet(walletId) +
            savingsGoalDao.countForWallet(walletId)
    }

    suspend fun removeOrArchiveWallet(walletId: Long): WalletRemovalResult {
        return db.withTransaction {
            val linkedCount = countLinkedEntriesForWallet(walletId)
            if (linkedCount > 0) {
                walletDao.setArchived(walletId, archived = true)
                WalletRemovalResult.Archived(linkedCount)
            } else {
                walletDao.deleteById(walletId)
                WalletRemovalResult.Deleted
            }
        }
    }

    suspend fun unarchiveWallet(walletId: Long) {
        db.withTransaction {
            val nextOrder = (walletDao.getMaxSortOrder() ?: -1) + 1
            walletDao.setArchived(walletId, archived = false)
            walletDao.updateSortOrder(walletId, nextOrder)
        }
    }

    suspend fun deleteWallet(walletId: Long) {
        removeOrArchiveWallet(walletId)
    }

    private suspend fun applyTransactionBalance(tx: TransactionEntity, multiplier: Int) {
        val m = multiplier.toLong()
        when (TransactionType.fromRaw(tx.type)) {
            TransactionType.INCOME -> {
                walletDao.adjustBalance(tx.walletId, tx.amountCents * m)
            }
            TransactionType.EXPENSE -> {
                walletDao.adjustBalance(tx.walletId, -(tx.amountCents + tx.feeCents) * m)
            }
            TransactionType.TRANSFER -> {
                walletDao.adjustBalance(tx.walletId, -(tx.amountCents + tx.feeCents) * m)
                tx.destinationWalletId?.let { destId ->
                    walletDao.adjustBalance(destId, tx.amountCents * m)
                }
            }
        }
    }

    suspend fun addTransaction(tx: TransactionEntity) {
        db.withTransaction {
            transactionDao.insert(tx)
            applyTransactionBalance(tx, multiplier = 1)
        }
    }

    suspend fun updateTransaction(oldTx: TransactionEntity, newTx: TransactionEntity) {
        db.withTransaction {
            applyTransactionBalance(oldTx, multiplier = -1)
            val updated = newTx.copy(id = oldTx.id)
            transactionDao.update(updated)
            applyTransactionBalance(updated, multiplier = 1)
        }
    }

    suspend fun deleteTransaction(tx: TransactionEntity) {
        db.withTransaction {
            applyTransactionBalance(tx, multiplier = -1)
            transactionDao.deleteById(tx.id)
        }
    }

    suspend fun upsertBudget(category: String, monthKey: String, limitCents: Long) {
        db.withTransaction {
            val existing = budgetDao.getByCategoryAndMonth(category, monthKey)
            if (existing != null) {
                budgetDao.insert(existing.copy(limitCents = limitCents))
            } else {
                budgetDao.insert(
                    BudgetEntity(
                        category = category,
                        monthKey = monthKey,
                        limitCents = limitCents
                    )
                )
            }
        }
    }

    suspend fun deleteBudget(budgetId: Long) {
        budgetDao.deleteById(budgetId)
    }

    suspend fun saveSavingsGoal(goal: SavingsGoalEntity) {
        db.withTransaction {
            if (goal.id == 0L) {
                savingsGoalDao.insert(goal)
            } else {
                val existing = savingsGoalDao.getGoalById(goal.id)
                val merged = if (existing != null) {
                    goal.copy(
                        savedCents = existing.savedCents,
                        createdAtMillis = existing.createdAtMillis
                    )
                } else {
                    goal
                }
                savingsGoalDao.update(merged)
            }
        }
    }

    suspend fun contributeToSavingsGoal(
        goalId: Long,
        amountCents: Long,
        sourceWalletId: Long?,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        db.withTransaction {
            val goal = savingsGoalDao.getGoalById(goalId) ?: return@withTransaction
            savingsGoalDao.update(goal.copy(savedCents = goal.savedCents + amountCents))
            if (sourceWalletId != null) {
                walletDao.adjustBalance(sourceWalletId, -amountCents)
                transactionDao.insert(
                    TransactionEntity(
                        walletId = sourceWalletId,
                        type = TransactionType.EXPENSE.name,
                        category = "Savings Contribution",
                        amountCents = amountCents,
                        note = "Deposit to ${goal.name}",
                        timestampMillis = timestampMillis
                    )
                )
            }
        }
    }

    suspend fun withdrawFromSavingsGoal(
        goalId: Long,
        amountCents: Long,
        destinationWalletId: Long?,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        db.withTransaction {
            val goal = savingsGoalDao.getGoalById(goalId) ?: return@withTransaction
            val withdrawAmount = amountCents.coerceAtMost(goal.savedCents)
            if (withdrawAmount <= 0L) return@withTransaction
            savingsGoalDao.update(
                goal.copy(savedCents = (goal.savedCents - withdrawAmount).coerceAtLeast(0L))
            )
            if (destinationWalletId != null) {
                walletDao.adjustBalance(destinationWalletId, withdrawAmount)
                transactionDao.insert(
                    TransactionEntity(
                        walletId = destinationWalletId,
                        type = TransactionType.INCOME.name,
                        category = "Savings Withdrawal",
                        amountCents = withdrawAmount,
                        note = "Withdrawn from ${goal.name}",
                        timestampMillis = timestampMillis
                    )
                )
            }
        }
    }

    suspend fun deleteSavingsGoal(goalId: Long) {
        savingsGoalDao.deleteById(goalId)
    }

    suspend fun saveLoanDue(loan: LoanDueEntity) {
        db.withTransaction {
            if (loan.id == 0L) {
                loanDueDao.insert(loan)
                if (loan.affectWallet && loan.walletId != null && loan.principalCents > 0L) {
                    val isGiven = LoanDirection.fromRaw(loan.direction) == LoanDirection.LENT
                    val delta = if (isGiven) -loan.principalCents else loan.principalCents
                    val txType = if (isGiven) TransactionType.EXPENSE else TransactionType.INCOME
                    val txCategory = if (isGiven) "Loan Given" else "Loan Taken"
                    val txNote = buildString {
                        append(if (isGiven) "Given to ${loan.counterparty}" else "Taken from ${loan.counterparty}")
                        if (loan.note.isNotBlank()) append(" • ${loan.note}")
                    }
                    walletDao.adjustBalance(loan.walletId, delta)
                    transactionDao.insert(
                        TransactionEntity(
                            walletId = loan.walletId,
                            type = txType.name,
                            category = txCategory,
                            amountCents = loan.principalCents,
                            note = txNote,
                            timestampMillis = loan.createdAtMillis
                        )
                    )
                }
            } else {
                val existing = loanDueDao.getLoanById(loan.id)
                if (existing != null) {
                    val preservedSettled = existing.settledCents.coerceAtMost(loan.principalCents)
                    val recomputedStatus = when {
                        preservedSettled >= loan.principalCents -> LoanStatus.SETTLED.name
                        preservedSettled > 0L -> LoanStatus.PARTIAL.name
                        else -> LoanStatus.ACTIVE.name
                    }
                    loanDueDao.update(
                        loan.copy(
                            settledCents = preservedSettled,
                            dueDateMillis = loan.dueDateMillis ?: existing.dueDateMillis,
                            status = recomputedStatus,
                            affectWallet = existing.affectWallet,
                            walletId = existing.walletId
                        )
                    )
                } else {
                    loanDueDao.update(loan)
                }
            }
        }
    }

    suspend fun recordLoanPayment(
        loanId: Long,
        paymentCents: Long,
        walletId: Long?,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        db.withTransaction {
            val loan = loanDueDao.getLoanById(loanId) ?: return@withTransaction
            val newSettled = (loan.settledCents + paymentCents).coerceAtMost(loan.principalCents)
            val newStatus = if (newSettled >= loan.principalCents) {
                LoanStatus.SETTLED.name
            } else {
                LoanStatus.PARTIAL.name
            }
            loanDueDao.update(
                loan.copy(
                    settledCents = newSettled,
                    status = newStatus
                )
            )
            if (walletId != null) {
                val isLent = LoanDirection.fromRaw(loan.direction) == LoanDirection.LENT
                val txType = if (isLent) TransactionType.INCOME else TransactionType.EXPENSE
                val delta = if (isLent) paymentCents else -paymentCents
                walletDao.adjustBalance(walletId, delta)
                transactionDao.insert(
                    TransactionEntity(
                        walletId = walletId,
                        type = txType.name,
                        category = if (isLent) "Due Collected" else "Loan Repayment",
                        amountCents = paymentCents,
                        note = if (isLent) "Received from ${loan.counterparty}" else "Paid to ${loan.counterparty}",
                        timestampMillis = timestampMillis
                    )
                )
            }
        }
    }

    suspend fun deleteLoanDue(loanId: Long) {
        loanDueDao.deleteById(loanId)
    }

    suspend fun exportBackupSnapshot(
        currencySymbol: String,
        sourceDeviceId: String = "",
        sourceDeviceName: String = "",
        exportedAtMillis: Long = System.currentTimeMillis()
    ): LedgerFlowBackupSnapshot {
        return db.withTransaction {
            LedgerFlowBackupSnapshot(
                schemaVersion = 3,
                exportedAtMillis = exportedAtMillis,
                sourceDeviceId = sourceDeviceId,
                sourceDeviceName = sourceDeviceName,
                currencySymbol = currencySymbol,
                wallets = walletDao.getAllWalletsOnce(),
                transactions = transactionDao.getAllTransactionsOnce(),
                budgets = budgetDao.getAllBudgetsOnce(),
                savingsGoals = savingsGoalDao.getAllGoalsOnce(),
                loansDues = loanDueDao.getAllLoansOnce(),
                categories = categoryDao.getAllCategoriesOnce(),
                quickLogPresets = quickLogPresetDao.getAllPresetsOnce()
            )
        }
    }

    suspend fun restoreFromBackup(snapshot: LedgerFlowBackupSnapshot) {
        BackupSnapshotValidator.validate(snapshot)
        db.withTransaction {
            transactionDao.clearAll()
            budgetDao.clearAll()
            savingsGoalDao.clearAll()
            loanDueDao.clearAll()
            walletDao.clearAll()
            if (snapshot.categories.isNotEmpty()) {
                categoryDao.clearAll()
                categoryDao.insertAll(snapshot.categories)
            }
            if (snapshot.schemaVersion >= 3 || snapshot.quickLogPresets.isNotEmpty()) {
                quickLogPresetDao.clearAll()
                if (snapshot.quickLogPresets.isNotEmpty()) {
                    quickLogPresetDao.insertAll(snapshot.quickLogPresets)
                }
            }

            if (snapshot.wallets.isNotEmpty()) walletDao.insertAll(snapshot.wallets)
            if (snapshot.transactions.isNotEmpty()) transactionDao.insertAll(snapshot.transactions)
            if (snapshot.budgets.isNotEmpty()) budgetDao.insertAll(snapshot.budgets)
            if (snapshot.savingsGoals.isNotEmpty()) savingsGoalDao.insertAll(snapshot.savingsGoals)
            if (snapshot.loansDues.isNotEmpty()) loanDueDao.insertAll(snapshot.loansDues)
        }
    }
}
