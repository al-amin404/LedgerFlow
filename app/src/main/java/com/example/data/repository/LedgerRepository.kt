package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.LedgerFlowDatabase
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanDirection
import com.example.data.model.LoanStatus
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

class LedgerRepository(private val db: LedgerFlowDatabase) {
    private val walletDao = db.walletDao()
    private val transactionDao = db.transactionDao()
    private val categoryDao = db.categoryDao()
    private val budgetDao = db.budgetDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val loanDueDao = db.loanDueDao()

    val activeWallets: Flow<List<WalletEntity>> = walletDao.observeActiveWallets()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()
    val allBudgets: Flow<List<BudgetEntity>> = budgetDao.observeAllBudgets()
    val allSavingsGoals: Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAllGoals()
    val allLoansDues: Flow<List<LoanDueEntity>> = loanDueDao.observeAllLoans()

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

    suspend fun addCategory(category: CategoryEntity): Long = categoryDao.insert(category)

    suspend fun updateCategory(oldCategory: CategoryEntity, updatedCategory: CategoryEntity) {
        db.withTransaction {
            categoryDao.update(updatedCategory)
            if (oldCategory.name != updatedCategory.name) {
                transactionDao.renameCategory(oldCategory.name, updatedCategory.name)
                budgetDao.renameCategory(oldCategory.name, updatedCategory.name)
            }
        }
    }

    suspend fun deleteCategory(categoryId: Long) = categoryDao.deleteById(categoryId)

    suspend fun saveWallet(wallet: WalletEntity): Long {
        return if (wallet.id == 0L) walletDao.insert(wallet)
        else {
            walletDao.update(wallet)
            wallet.id
        }
    }

    suspend fun deleteWallet(walletId: Long) {
        walletDao.deleteById(walletId)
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
        if (goal.id == 0L) savingsGoalDao.insert(goal)
        else savingsGoalDao.update(goal)
    }

    suspend fun contributeToSavingsGoal(
        goalId: Long,
        amountCents: Long,
        sourceWalletId: Long?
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
                        note = "Contribution to ${goal.name}",
                        timestampMillis = System.currentTimeMillis()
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
                loanDueDao.update(loan)
            }
        }
    }

    suspend fun recordLoanPayment(
        loanId: Long,
        paymentCents: Long,
        walletId: Long?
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
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun deleteLoanDue(loanId: Long) {
        loanDueDao.deleteById(loanId)
    }

    suspend fun exportBackupSnapshot(currencySymbol: String): LedgerFlowBackupSnapshot {
        return db.withTransaction {
            LedgerFlowBackupSnapshot(
                schemaVersion = 2,
                exportedAtMillis = System.currentTimeMillis(),
                currencySymbol = currencySymbol,
                wallets = walletDao.getAllWalletsOnce(),
                transactions = transactionDao.getAllTransactionsOnce(),
                budgets = budgetDao.getAllBudgetsOnce(),
                savingsGoals = savingsGoalDao.getAllGoalsOnce(),
                loansDues = loanDueDao.getAllLoansOnce(),
                categories = categoryDao.getAllCategoriesOnce()
            )
        }
    }

    suspend fun restoreFromBackup(snapshot: LedgerFlowBackupSnapshot) {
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

            if (snapshot.wallets.isNotEmpty()) walletDao.insertAll(snapshot.wallets)
            if (snapshot.transactions.isNotEmpty()) transactionDao.insertAll(snapshot.transactions)
            if (snapshot.budgets.isNotEmpty()) budgetDao.insertAll(snapshot.budgets)
            if (snapshot.savingsGoals.isNotEmpty()) savingsGoalDao.insertAll(snapshot.savingsGoals)
            if (snapshot.loansDues.isNotEmpty()) loanDueDao.insertAll(snapshot.loansDues)
        }
    }
}
