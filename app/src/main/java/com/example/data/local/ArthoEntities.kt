package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["transactionDateMillis"]),
        Index(value = ["categoryId"]),
        Index(value = ["deletedAtMillis"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String, // "EXPENSE" | "INCOME"
    val amountMinor: Long,
    val currencyCode: String = "BDT",
    val categoryId: String,
    val transactionDateMillis: Long,
    val note: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val deletedAtMillis: Long? = null,
    val syncStatus: String = "LOCAL_ONLY",
    val cloudSynced: Boolean = false
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val nameKey: String? = null,
    val customName: String? = null,
    val type: String, // "EXPENSE" | "INCOME"
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false,
    val updatedAtMillis: Long = 0L,
    val cloudSynced: Boolean = false
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["yearMonth"]), Index(value = ["deletedAtMillis"])]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val categoryId: String? = null,
    val amountMinor: Long,
    val currencyCode: String = "BDT",
    val yearMonth: String,
    val alertThresholdPercent: Int = 80,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val deletedAtMillis: Long? = null,
    val syncStatus: String = "LOCAL_ONLY",
    val cloudSynced: Boolean = false
)

@Entity(
    tableName = "savings_goals",
    indices = [Index(value = ["deletedAtMillis"])]
)
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long,
    val targetDateMillis: Long? = null,
    val iconKey: String = "savings",
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val deletedAtMillis: Long? = null,
    val syncStatus: String = "LOCAL_ONLY",
    val cloudSynced: Boolean = false
)

@Entity(
    tableName = "goal_contributions",
    indices = [Index(value = ["goalId"]), Index(value = ["deletedAtMillis"])]
)
data class GoalContributionEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val amountMinor: Long,
    val contributionDateMillis: Long,
    val note: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val deletedAtMillis: Long? = null,
    val syncStatus: String = "LOCAL_ONLY",
    val cloudSynced: Boolean = false
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String, // "UPSERT" | "DELETE"
    val createdAtMillis: Long,
    val retryCount: Int = 0,
    val lastError: String? = null
)
