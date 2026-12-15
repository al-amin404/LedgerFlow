package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val balanceCents: Long,
    val colorHex: Long,
    val iconKey: String = "WALLET",
    val feeType: String = "PERCENT",
    val feeValue: Double = 0.0,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val walletId: Long,
    val destinationWalletId: Long? = null,
    val type: String,
    val category: String,
    val amountCents: Long,
    val feeCents: Long = 0L,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val groupType: String,
    val colorHex: Long,
    val iconKey: String = "OTHER",
    val isCustom: Boolean = false
)

@Serializable
@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val monthKey: String,
    val limitCents: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetCents: Long,
    val savedCents: Long = 0L,
    val targetDateMillis: Long? = null,
    val walletId: Long? = null,
    val colorHex: Long = 0xFF0B6E4F,
    val iconKey: String = "SAVINGS",
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "loans_dues")
data class LoanDueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val direction: String,
    val category: String = "OTHERS",
    val counterparty: String,
    val principalCents: Long,
    val settledCents: Long = 0L,
    val dueDateMillis: Long? = null,
    val note: String = "",
    val status: String = "ACTIVE",
    val affectWallet: Boolean = false,
    val walletId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "quick_log_presets")
data class QuickLogPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val type: String = "EXPENSE",
    val amountCents: Long,
    val note: String = "",
    val sortOrder: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

