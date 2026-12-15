package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.QuickLogPresetEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WalletDao {
    @Query("SELECT * FROM wallets WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAtMillis ASC, id ASC")
    fun observeActiveWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY isArchived ASC, sortOrder ASC, createdAtMillis ASC, id ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY sortOrder ASC, createdAtMillis ASC, id ASC")
    suspend fun getAllWalletsOnce(): List<WalletEntity>

    @Query("SELECT MAX(sortOrder) FROM wallets")
    suspend fun getMaxSortOrder(): Int?

    @Query("SELECT * FROM wallets WHERE id = :id LIMIT 1")
    suspend fun getWalletById(id: Long): WalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(wallet: WalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(wallets: List<WalletEntity>)

    @Update
    suspend fun update(wallet: WalletEntity)

    @Query("UPDATE wallets SET sortOrder = :sortOrder WHERE id = :walletId")
    suspend fun updateSortOrder(walletId: Long, sortOrder: Int)

    @Query("UPDATE wallets SET isArchived = :archived WHERE id = :walletId")
    suspend fun setArchived(walletId: Long, archived: Boolean)

    @Query("UPDATE wallets SET balanceCents = balanceCents + :deltaCents WHERE id = :walletId")
    suspend fun adjustBalance(walletId: Long, deltaCents: Long)

    @Query("DELETE FROM wallets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM wallets")
    suspend fun clearAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    fun observeAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC, id DESC")
    suspend fun getAllTransactionsOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("UPDATE transactions SET category = :newCategory WHERE category = :oldCategory")
    suspend fun renameCategory(oldCategory: String, newCategory: String)

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :walletId OR destinationWalletId = :walletId")
    suspend fun countForWallet(walletId: Long): Int

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getAllCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM categories")
    suspend fun clearAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY monthKey DESC, category ASC")
    fun observeAllBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY monthKey DESC, category ASC")
    suspend fun getAllBudgetsOnce(): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE category = :category AND monthKey = :monthKey LIMIT 1")
    suspend fun getByCategoryAndMonth(category: String, monthKey: String): BudgetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Query("UPDATE budgets SET category = :newCategory WHERE category = :oldCategory")
    suspend fun renameCategory(oldCategory: String, newCategory: String)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budgets")
    suspend fun clearAll()
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC")
    fun observeAllGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC")
    suspend fun getAllGoalsOnce(): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingsGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(goals: List<SavingsGoalEntity>)

    @Update
    suspend fun update(goal: SavingsGoalEntity)

    @Query("SELECT COUNT(*) FROM savings_goals WHERE walletId = :walletId")
    suspend fun countForWallet(walletId: Long): Int

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM savings_goals")
    suspend fun clearAll()
}

@Dao
interface LoanDueDao {
    @Query("SELECT * FROM loans_dues ORDER BY CASE WHEN status = 'SETTLED' THEN 1 ELSE 0 END ASC, dueDateMillis ASC, createdAtMillis DESC")
    fun observeAllLoans(): Flow<List<LoanDueEntity>>

    @Query("SELECT * FROM loans_dues ORDER BY createdAtMillis DESC")
    suspend fun getAllLoansOnce(): List<LoanDueEntity>

    @Query("SELECT * FROM loans_dues WHERE id = :id LIMIT 1")
    suspend fun getLoanById(id: Long): LoanDueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(loan: LoanDueEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(loans: List<LoanDueEntity>)

    @Update
    suspend fun update(loan: LoanDueEntity)

    @Query("SELECT COUNT(*) FROM loans_dues WHERE walletId = :walletId")
    suspend fun countForWallet(walletId: Long): Int

    @Query("DELETE FROM loans_dues WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM loans_dues")
    suspend fun clearAll()
}

@Dao
interface QuickLogPresetDao {
    @Query("SELECT * FROM quick_log_presets ORDER BY sortOrder ASC, createdAtMillis ASC, id ASC")
    fun observeAllPresets(): Flow<List<QuickLogPresetEntity>>

    @Query("SELECT * FROM quick_log_presets ORDER BY sortOrder ASC, createdAtMillis ASC, id ASC")
    suspend fun getAllPresetsOnce(): List<QuickLogPresetEntity>

    @Query("SELECT COUNT(*) FROM quick_log_presets")
    suspend fun countPresets(): Int

    @Query("SELECT MAX(sortOrder) FROM quick_log_presets")
    suspend fun getMaxSortOrder(): Int?

    @Query("SELECT * FROM quick_log_presets WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): QuickLogPresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: QuickLogPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<QuickLogPresetEntity>)

    @Update
    suspend fun update(preset: QuickLogPresetEntity)

    @Query("UPDATE quick_log_presets SET sortOrder = :sortOrder WHERE id = :presetId")
    suspend fun updateSortOrder(presetId: Long, sortOrder: Int)

    @Query("UPDATE quick_log_presets SET category = :newCategory WHERE category = :oldCategory")
    suspend fun renameCategory(oldCategory: String, newCategory: String)

    @Query("DELETE FROM quick_log_presets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quick_log_presets")
    suspend fun clearAll()
}

