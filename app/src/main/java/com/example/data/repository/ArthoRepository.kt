package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.ArthoDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DefaultCategories
import com.example.data.local.GoalContributionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SyncQueueEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.CloudSyncEngine
import com.example.data.remote.SyncReport
import com.example.domain.FinanceCalculator
import com.example.domain.model.RecordSyncStatus
import com.example.domain.model.SyncEntityType
import com.example.domain.model.SyncOperation
import com.example.domain.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ArthoRepository(
    private val localDb: ArthoDatabase,
    private val prefsRepo: UserPreferencesRepository,
    private val cloudSyncEngine: CloudSyncEngine
) {
    val transactionsFlow: Flow<List<TransactionEntity>> = localDb.transactionDao().observeActiveTransactions()
    val categoriesFlow: Flow<List<CategoryEntity>> = localDb.categoryDao().observeAllCategories()
    val budgetsFlow: Flow<List<BudgetEntity>> = localDb.budgetDao().observeActiveBudgets()
    val goalsFlow: Flow<List<SavingsGoalEntity>> = localDb.savingsGoalDao().observeActiveGoals()
    val contributionsFlow: Flow<List<GoalContributionEntity>> = localDb.goalContributionDao().observeActiveContributions()
    val pendingSyncCountFlow: Flow<Int> = localDb.syncQueueDao().observePendingCount()
    val errorSyncCountFlow: Flow<Int> = localDb.syncQueueDao().observeErrorCount()
    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    suspend fun ensureDefaultCategories() {
        val existing = localDb.categoryDao().getAll()
        if (existing.isEmpty()) {
            localDb.categoryDao().upsertAll(DefaultCategories.list())
        }
    }

    private fun isSignedIn(): Boolean = try {
        Firebase.auth.currentUser != null
    } catch (_: Exception) {
        false
    }

    private fun initialSyncStatus(): String =
        if (isSignedIn()) RecordSyncStatus.PENDING.name else RecordSyncStatus.LOCAL_ONLY.name

    suspend fun addTransaction(
        type: TransactionType,
        amountMinor: Long,
        categoryId: String,
        transactionDateMillis: Long,
        note: String
    ): Result<String> {
        if (amountMinor <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive"))
        if (categoryId.isBlank()) return Result.failure(IllegalArgumentException("Category is required"))
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val entity = TransactionEntity(
            id = id,
            type = type.name,
            amountMinor = amountMinor,
            currencyCode = "BDT",
            categoryId = categoryId,
            transactionDateMillis = transactionDateMillis,
            note = note.trim().take(300),
            createdAtMillis = now,
            updatedAtMillis = now,
            deletedAtMillis = null,
            syncStatus = initialSyncStatus(),
            cloudSynced = false
        )
        localDb.withTransaction {
            localDb.transactionDao().upsert(entity)
            enqueue(SyncEntityType.TRANSACTION, id, SyncOperation.UPSERT, now)
        }
        return Result.success(id)
    }

    suspend fun updateTransaction(
        id: String,
        type: TransactionType,
        amountMinor: Long,
        categoryId: String,
        transactionDateMillis: Long,
        note: String
    ): Result<Unit> {
        if (amountMinor <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive"))
        if (categoryId.isBlank()) return Result.failure(IllegalArgumentException("Category is required"))
        val existing = localDb.transactionDao().getById(id)
            ?: return Result.failure(IllegalStateException("Transaction not found"))
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            type = type.name,
            amountMinor = amountMinor,
            categoryId = categoryId,
            transactionDateMillis = transactionDateMillis,
            note = note.trim().take(300),
            updatedAtMillis = now,
            syncStatus = initialSyncStatus()
        )
        localDb.withTransaction {
            localDb.transactionDao().upsert(updated)
            enqueue(SyncEntityType.TRANSACTION, id, SyncOperation.UPSERT, now)
        }
        return Result.success(Unit)
    }

    suspend fun softDeleteTransaction(id: String): Result<Unit> {
        val existing = localDb.transactionDao().getById(id)
            ?: return Result.failure(IllegalStateException("Transaction not found"))
        val now = System.currentTimeMillis()
        val deleted = existing.copy(
            deletedAtMillis = now,
            updatedAtMillis = now,
            syncStatus = initialSyncStatus()
        )
        localDb.withTransaction {
            localDb.transactionDao().upsert(deleted)
            enqueue(SyncEntityType.TRANSACTION, id, SyncOperation.DELETE, now)
        }
        return Result.success(Unit)
    }

    suspend fun restoreTransaction(id: String): Result<Unit> {
        val existing = localDb.transactionDao().getById(id)
            ?: return Result.failure(IllegalStateException("Transaction not found"))
        val now = System.currentTimeMillis()
        val restored = existing.copy(
            deletedAtMillis = null,
            updatedAtMillis = now,
            syncStatus = initialSyncStatus()
        )
        localDb.withTransaction {
            localDb.transactionDao().upsert(restored)
            enqueue(SyncEntityType.TRANSACTION, id, SyncOperation.UPSERT, now)
        }
        return Result.success(Unit)
    }

    suspend fun saveBudget(
        existingId: String?,
        categoryId: String?,
        amountMinor: Long,
        yearMonth: String,
        alertThresholdPercent: Int = 80
    ): Result<String> {
        if (amountMinor <= 0L) return Result.failure(IllegalArgumentException("Budget amount must be positive"))
        val now = System.currentTimeMillis()
        val existing = if (existingId != null) localDb.budgetDao().getById(existingId) else null
        val id = existing?.id ?: UUID.randomUUID().toString()
        val entity = BudgetEntity(
            id = id,
            categoryId = categoryId,
            amountMinor = amountMinor,
            currencyCode = "BDT",
            yearMonth = yearMonth,
            alertThresholdPercent = alertThresholdPercent.coerceIn(1, 100),
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            deletedAtMillis = null,
            syncStatus = initialSyncStatus(),
            cloudSynced = existing?.cloudSynced ?: false
        )
        localDb.withTransaction {
            localDb.budgetDao().upsert(entity)
            enqueue(SyncEntityType.BUDGET, id, SyncOperation.UPSERT, now)
        }
        return Result.success(id)
    }

    suspend fun softDeleteBudget(id: String): Result<Unit> {
        val existing = localDb.budgetDao().getById(id) ?: return Result.success(Unit)
        val now = System.currentTimeMillis()
        localDb.withTransaction {
            localDb.budgetDao().upsert(
                existing.copy(
                    deletedAtMillis = now,
                    updatedAtMillis = now,
                    syncStatus = initialSyncStatus()
                )
            )
            enqueue(SyncEntityType.BUDGET, id, SyncOperation.DELETE, now)
        }
        return Result.success(Unit)
    }

    suspend fun copyBudgetsFromMonth(
        sourceYearMonth: String,
        targetYearMonth: String
    ): Result<Int> {
        if (sourceYearMonth == targetYearMonth) return Result.success(0)
        val allActive = localDb.budgetDao().getAllIncludingDeleted()
            .filter { it.deletedAtMillis == null }
        val sourceBudgets = allActive.filter { it.yearMonth == sourceYearMonth }
        if (sourceBudgets.isEmpty()) return Result.success(0)

        val existingTargetKeys = allActive
            .filter { it.yearMonth == targetYearMonth }
            .map { it.categoryId ?: "__OVERALL__" }
            .toSet()

        val toCopy = sourceBudgets.filter { (it.categoryId ?: "__OVERALL__") !in existingTargetKeys }
        if (toCopy.isEmpty()) return Result.success(0)

        val now = System.currentTimeMillis()
        localDb.withTransaction {
            for (src in toCopy) {
                val id = UUID.randomUUID().toString()
                val copyEntity = BudgetEntity(
                    id = id,
                    categoryId = src.categoryId,
                    amountMinor = src.amountMinor,
                    currencyCode = src.currencyCode,
                    yearMonth = targetYearMonth,
                    alertThresholdPercent = src.alertThresholdPercent,
                    createdAtMillis = now,
                    updatedAtMillis = now,
                    deletedAtMillis = null,
                    syncStatus = initialSyncStatus(),
                    cloudSynced = false
                )
                localDb.budgetDao().upsert(copyEntity)
                enqueue(SyncEntityType.BUDGET, id, SyncOperation.UPSERT, now)
            }
        }
        return Result.success(toCopy.size)
    }

    suspend fun saveSavingsGoal(
        existingId: String?,
        title: String,
        targetAmountMinor: Long,
        initialSavedMinor: Long = 0L,
        targetDateMillis: Long?,
        iconKey: String = "savings"
    ): Result<String> {
        val trimmedTitle = title.trim().take(80)
        if (trimmedTitle.isBlank()) return Result.failure(IllegalArgumentException("Goal title required"))
        if (targetAmountMinor <= 0L) return Result.failure(IllegalArgumentException("Target must be positive"))
        val now = System.currentTimeMillis()
        val existing = if (existingId != null) localDb.savingsGoalDao().getById(existingId) else null
        val id = existing?.id ?: UUID.randomUUID().toString()
        val entity = SavingsGoalEntity(
            id = id,
            title = trimmedTitle,
            targetAmountMinor = targetAmountMinor,
            savedAmountMinor = existing?.savedAmountMinor ?: initialSavedMinor.coerceAtLeast(0L),
            targetDateMillis = targetDateMillis,
            iconKey = iconKey,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            deletedAtMillis = null,
            syncStatus = initialSyncStatus(),
            cloudSynced = existing?.cloudSynced ?: false
        )
        localDb.withTransaction {
            localDb.savingsGoalDao().upsert(entity)
            enqueue(SyncEntityType.GOAL, id, SyncOperation.UPSERT, now)
        }
        return Result.success(id)
    }

    suspend fun addGoalContribution(
        goalId: String,
        amountMinor: Long,
        note: String
    ): Result<Unit> {
        if (amountMinor <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive"))
        val goal = localDb.savingsGoalDao().getById(goalId)
            ?: return Result.failure(IllegalStateException("Goal not found"))
        val now = System.currentTimeMillis()
        val contribId = UUID.randomUUID().toString()
        val contrib = GoalContributionEntity(
            id = contribId,
            goalId = goalId,
            amountMinor = amountMinor,
            contributionDateMillis = now,
            note = note.trim().take(200),
            createdAtMillis = now,
            updatedAtMillis = now,
            deletedAtMillis = null,
            syncStatus = initialSyncStatus(),
            cloudSynced = false
        )
        val updatedGoal = goal.copy(
            savedAmountMinor = goal.savedAmountMinor + amountMinor,
            updatedAtMillis = now,
            syncStatus = initialSyncStatus()
        )
        localDb.withTransaction {
            localDb.goalContributionDao().upsert(contrib)
            localDb.savingsGoalDao().upsert(updatedGoal)
            enqueue(SyncEntityType.CONTRIBUTION, contribId, SyncOperation.UPSERT, now)
            enqueue(SyncEntityType.GOAL, goalId, SyncOperation.UPSERT, now)
        }
        return Result.success(Unit)
    }

    suspend fun withdrawFromGoal(
        goalId: String,
        amountMinor: Long,
        note: String
    ): Result<Unit> {
        if (amountMinor <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive"))
        val goal = localDb.savingsGoalDao().getById(goalId)
            ?: return Result.failure(IllegalStateException("Pocket not found"))
        if (amountMinor > goal.savedAmountMinor) {
            return Result.failure(IllegalArgumentException("Insufficient balance"))
        }
        val now = System.currentTimeMillis()
        val contribId = UUID.randomUUID().toString()
        val contrib = GoalContributionEntity(
            id = contribId,
            goalId = goalId,
            amountMinor = amountMinor,
            contributionDateMillis = now,
            note = FinanceCalculator.encodeWithdrawalNote(note),
            createdAtMillis = now,
            updatedAtMillis = now,
            deletedAtMillis = null,
            syncStatus = initialSyncStatus(),
            cloudSynced = false
        )
        val updatedGoal = goal.copy(
            savedAmountMinor = (goal.savedAmountMinor - amountMinor).coerceAtLeast(0L),
            updatedAtMillis = now,
            syncStatus = initialSyncStatus()
        )
        localDb.withTransaction {
            localDb.goalContributionDao().upsert(contrib)
            localDb.savingsGoalDao().upsert(updatedGoal)
            enqueue(SyncEntityType.CONTRIBUTION, contribId, SyncOperation.UPSERT, now)
            enqueue(SyncEntityType.GOAL, goalId, SyncOperation.UPSERT, now)
        }
        return Result.success(Unit)
    }

    suspend fun softDeleteGoal(goalId: String): Result<Unit> {
        val goal = localDb.savingsGoalDao().getById(goalId) ?: return Result.success(Unit)
        val now = System.currentTimeMillis()
        localDb.withTransaction {
            localDb.savingsGoalDao().upsert(
                goal.copy(
                    deletedAtMillis = now,
                    updatedAtMillis = now,
                    syncStatus = initialSyncStatus()
                )
            )
            enqueue(SyncEntityType.GOAL, goalId, SyncOperation.DELETE, now)
        }
        return Result.success(Unit)
    }

    suspend fun addCustomCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long
    ): Result<String> {
        val trimmed = name.trim().take(64)
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Category name required"))
        val now = System.currentTimeMillis()
        val id = "cat_${UUID.randomUUID()}"
        val category = CategoryEntity(
            id = id,
            nameKey = null,
            customName = trimmed,
            type = type.name,
            iconKey = iconKey,
            colorHex = colorHex,
            isDefault = false,
            isArchived = false,
            updatedAtMillis = now,
            cloudSynced = false
        )
        localDb.withTransaction {
            localDb.categoryDao().upsert(category)
            enqueue(SyncEntityType.CATEGORY, id, SyncOperation.UPSERT, now)
        }
        return Result.success(id)
    }

    suspend fun updateCustomCategory(
        categoryId: String,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long
    ): Result<Unit> {
        val cat = localDb.categoryDao().getById(categoryId)
            ?: return Result.failure(IllegalStateException("Category not found"))
        if (cat.isDefault) {
            return Result.failure(IllegalArgumentException("Default categories cannot be edited"))
        }
        val trimmed = name.trim().take(64)
        if (trimmed.isBlank()) return Result.failure(IllegalArgumentException("Category name required"))
        val now = System.currentTimeMillis()
        localDb.withTransaction {
            localDb.categoryDao().upsert(
                cat.copy(
                    customName = trimmed,
                    type = type.name,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    updatedAtMillis = now
                )
            )
            enqueue(SyncEntityType.CATEGORY, categoryId, SyncOperation.UPSERT, now)
        }
        return Result.success(Unit)
    }

    suspend fun deleteCustomCategory(categoryId: String): Result<Unit> {
        val cat = localDb.categoryDao().getById(categoryId) ?: return Result.success(Unit)
        if (cat.isDefault) {
            return Result.failure(IllegalArgumentException("Default categories cannot be deleted"))
        }
        val now = System.currentTimeMillis()
        localDb.withTransaction {
            localDb.categoryDao().deleteCustomById(categoryId)
            enqueue(SyncEntityType.CATEGORY, categoryId, SyncOperation.DELETE, now)
        }
        return Result.success(Unit)
    }

    suspend fun toggleCategoryArchived(categoryId: String): Result<Unit> {
        val cat = localDb.categoryDao().getById(categoryId) ?: return Result.success(Unit)
        if (cat.isDefault) return Result.failure(IllegalStateException("Default categories cannot be archived"))
        val now = System.currentTimeMillis()
        localDb.withTransaction {
            localDb.categoryDao().upsert(
                cat.copy(isArchived = !cat.isArchived, updatedAtMillis = now)
            )
            enqueue(SyncEntityType.CATEGORY, categoryId, SyncOperation.UPSERT, now)
        }
        return Result.success(Unit)
    }

    private suspend fun enqueue(
        entityType: SyncEntityType,
        entityId: String,
        operation: SyncOperation,
        now: Long
    ) {
        localDb.syncQueueDao().deleteForEntity(entityType.name, entityId)
        localDb.syncQueueDao().enqueue(
            SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityType = entityType.name,
                entityId = entityId,
                operation = operation.name,
                createdAtMillis = now
            )
        )
    }

    suspend fun syncNow(): Result<SyncReport> {
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.cloudSyncEnabled) {
            return Result.success(SyncReport(0, 0, 0))
        }
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Not signed in"))
        val result = cloudSyncEngine.runFullSync(
            displayName = user.displayName ?: "ARTHO User",
            preferredLanguage = prefs.language.code,
            currencySymbolMode = prefs.currencyDisplayMode.code,
            themeMode = prefs.themePreference.code
        )
        if (result.isSuccess && (result.getOrNull()?.failedCount ?: 0) == 0) {
            prefsRepo.setLastSyncMillis(System.currentTimeMillis())
        }
        return result
    }

    suspend fun deleteCloudData(): Result<Unit> = cloudSyncEngine.deleteAllCloudData()

    suspend fun clearAllLocalData() {
        localDb.withTransaction {
            localDb.transactionDao().clearAll()
            localDb.budgetDao().clearAll()
            localDb.goalContributionDao().clearAll()
            localDb.savingsGoalDao().clearAll()
            localDb.categoryDao().deleteCustomCategories()
            localDb.syncQueueDao().clearAll()
        }
        prefsRepo.setLastSyncMillis(0L)
    }

    suspend fun exportTransactionsCsv(
        yearMonth: String?,
        categoryNameResolver: (CategoryEntity?) -> String
    ): String {
        val allTx = localDb.transactionDao().getAllIncludingDeleted().filter { it.deletedAtMillis == null }
        val cats = localDb.categoryDao().getAll().associateBy { it.id }
        val bounds = yearMonth?.let { FinanceCalculator.parseYearMonthKey(it) }?.let { (y, m) ->
            FinanceCalculator.monthBounds(y, m)
        }
        val filtered = if (bounds != null) {
            allTx.filter { it.transactionDateMillis in bounds.first until bounds.second }
        } else {
            allTx
        }.sortedByDescending { it.transactionDateMillis }

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,Amount(BDT),Currency,Note")
        for (tx in filtered) {
            val dateStr = sdf.format(Date(tx.transactionDateMillis))
            val catName = categoryNameResolver(cats[tx.categoryId])
            val amountDecimal = FinanceCalculator.formatMinorForInput(tx.amountMinor)
            sb.appendLine(
                listOf(
                    FinanceCalculator.escapeCsvField(dateStr),
                    FinanceCalculator.escapeCsvField(tx.type),
                    FinanceCalculator.escapeCsvField(catName),
                    FinanceCalculator.escapeCsvField(amountDecimal),
                    FinanceCalculator.escapeCsvField(tx.currencyCode),
                    FinanceCalculator.escapeCsvField(tx.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val txArr = JSONArray()
        for (tx in localDb.transactionDao().getAllIncludingDeleted()) {
            txArr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type)
                    put("amountMinor", tx.amountMinor)
                    put("currencyCode", tx.currencyCode)
                    put("categoryId", tx.categoryId)
                    put("transactionDateMillis", tx.transactionDateMillis)
                    put("note", tx.note)
                    put("createdAtMillis", tx.createdAtMillis)
                    put("updatedAtMillis", tx.updatedAtMillis)
                    tx.deletedAtMillis?.let { put("deletedAtMillis", it) }
                }
            )
        }
        root.put("transactions", txArr)

        val catArr = JSONArray()
        for (c in localDb.categoryDao().getAll().filter { !it.isDefault }) {
            catArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    c.customName?.let { put("customName", it) }
                    put("type", c.type)
                    put("iconKey", c.iconKey)
                    put("colorHex", c.colorHex)
                    put("isArchived", c.isArchived)
                    put("updatedAtMillis", c.updatedAtMillis)
                }
            )
        }
        root.put("customCategories", catArr)

        val budgetArr = JSONArray()
        for (b in localDb.budgetDao().getAllIncludingDeleted()) {
            budgetArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    b.categoryId?.let { put("categoryId", it) }
                    put("amountMinor", b.amountMinor)
                    put("currencyCode", b.currencyCode)
                    put("yearMonth", b.yearMonth)
                    put("alertThresholdPercent", b.alertThresholdPercent)
                    put("createdAtMillis", b.createdAtMillis)
                    put("updatedAtMillis", b.updatedAtMillis)
                    b.deletedAtMillis?.let { put("deletedAtMillis", it) }
                }
            )
        }
        root.put("budgets", budgetArr)

        val goalArr = JSONArray()
        for (g in localDb.savingsGoalDao().getAllIncludingDeleted()) {
            goalArr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("targetAmountMinor", g.targetAmountMinor)
                    put("savedAmountMinor", g.savedAmountMinor)
                    g.targetDateMillis?.let { put("targetDateMillis", it) }
                    put("iconKey", g.iconKey)
                    put("createdAtMillis", g.createdAtMillis)
                    put("updatedAtMillis", g.updatedAtMillis)
                    g.deletedAtMillis?.let { put("deletedAtMillis", it) }
                }
            )
        }
        root.put("goals", goalArr)

        val contribArr = JSONArray()
        for (c in localDb.goalContributionDao().getAllIncludingDeleted()) {
            contribArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("goalId", c.goalId)
                    put("amountMinor", c.amountMinor)
                    put("contributionDateMillis", c.contributionDateMillis)
                    put("note", c.note)
                    put("createdAtMillis", c.createdAtMillis)
                    put("updatedAtMillis", c.updatedAtMillis)
                    c.deletedAtMillis?.let { put("deletedAtMillis", it) }
                }
            )
        }
        root.put("goalContributions", contribArr)

        return root.toString(2)
    }

    suspend fun restoreBackupJson(jsonString: String): Result<Int> {
        return try {
            val root = JSONObject(jsonString)
            var count = 0
            val now = System.currentTimeMillis()
            val status = initialSyncStatus()

            localDb.withTransaction {
                val catArr = root.optJSONArray("customCategories") ?: JSONArray()
                for (i in 0 until catArr.length()) {
                    val obj = catArr.getJSONObject(i)
                    val id = obj.getString("id")
                    val cat = CategoryEntity(
                        id = id,
                        nameKey = null,
                        customName = obj.optString("customName").takeIf { it.isNotBlank() },
                        type = obj.optString("type", "EXPENSE"),
                        iconKey = obj.optString("iconKey", "category"),
                        colorHex = obj.optLong("colorHex", 0xFF123D30L),
                        isDefault = false,
                        isArchived = obj.optBoolean("isArchived", false),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                        cloudSynced = false
                    )
                    localDb.categoryDao().upsert(cat)
                    enqueue(SyncEntityType.CATEGORY, id, SyncOperation.UPSERT, now)
                    count++
                }

                val txArr = root.optJSONArray("transactions") ?: JSONArray()
                for (i in 0 until txArr.length()) {
                    val obj = txArr.getJSONObject(i)
                    val id = obj.getString("id")
                    val deletedAt = if (obj.has("deletedAtMillis")) obj.getLong("deletedAtMillis") else null
                    val tx = TransactionEntity(
                        id = id,
                        type = obj.getString("type"),
                        amountMinor = obj.getLong("amountMinor"),
                        currencyCode = obj.optString("currencyCode", "BDT"),
                        categoryId = obj.getString("categoryId"),
                        transactionDateMillis = obj.getLong("transactionDateMillis"),
                        note = obj.optString("note", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", now),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                        deletedAtMillis = deletedAt,
                        syncStatus = status,
                        cloudSynced = false
                    )
                    localDb.transactionDao().upsert(tx)
                    enqueue(SyncEntityType.TRANSACTION, id, if (deletedAt != null) SyncOperation.DELETE else SyncOperation.UPSERT, now)
                    count++
                }

                val bArr = root.optJSONArray("budgets") ?: JSONArray()
                for (i in 0 until bArr.length()) {
                    val obj = bArr.getJSONObject(i)
                    val id = obj.getString("id")
                    val deletedAt = if (obj.has("deletedAtMillis")) obj.getLong("deletedAtMillis") else null
                    val budget = BudgetEntity(
                        id = id,
                        categoryId = if (obj.has("categoryId")) obj.getString("categoryId") else null,
                        amountMinor = obj.getLong("amountMinor"),
                        currencyCode = obj.optString("currencyCode", "BDT"),
                        yearMonth = obj.getString("yearMonth"),
                        alertThresholdPercent = obj.optInt("alertThresholdPercent", 80),
                        createdAtMillis = obj.optLong("createdAtMillis", now),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                        deletedAtMillis = deletedAt,
                        syncStatus = status,
                        cloudSynced = false
                    )
                    localDb.budgetDao().upsert(budget)
                    enqueue(SyncEntityType.BUDGET, id, if (deletedAt != null) SyncOperation.DELETE else SyncOperation.UPSERT, now)
                    count++
                }

                val gArr = root.optJSONArray("goals") ?: JSONArray()
                for (i in 0 until gArr.length()) {
                    val obj = gArr.getJSONObject(i)
                    val id = obj.getString("id")
                    val deletedAt = if (obj.has("deletedAtMillis")) obj.getLong("deletedAtMillis") else null
                    val targetDate = if (obj.has("targetDateMillis")) obj.getLong("targetDateMillis") else null
                    val goal = SavingsGoalEntity(
                        id = id,
                        title = obj.getString("title"),
                        targetAmountMinor = obj.getLong("targetAmountMinor"),
                        savedAmountMinor = obj.getLong("savedAmountMinor"),
                        targetDateMillis = targetDate,
                        iconKey = obj.optString("iconKey", "savings"),
                        createdAtMillis = obj.optLong("createdAtMillis", now),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                        deletedAtMillis = deletedAt,
                        syncStatus = status,
                        cloudSynced = false
                    )
                    localDb.savingsGoalDao().upsert(goal)
                    enqueue(SyncEntityType.GOAL, id, if (deletedAt != null) SyncOperation.DELETE else SyncOperation.UPSERT, now)
                    count++
                }

                val cArr = root.optJSONArray("goalContributions") ?: JSONArray()
                for (i in 0 until cArr.length()) {
                    val obj = cArr.getJSONObject(i)
                    val id = obj.getString("id")
                    val deletedAt = if (obj.has("deletedAtMillis")) obj.getLong("deletedAtMillis") else null
                    val contrib = GoalContributionEntity(
                        id = id,
                        goalId = obj.getString("goalId"),
                        amountMinor = obj.getLong("amountMinor"),
                        contributionDateMillis = obj.getLong("contributionDateMillis"),
                        note = obj.optString("note", ""),
                        createdAtMillis = obj.optLong("createdAtMillis", now),
                        updatedAtMillis = obj.optLong("updatedAtMillis", now),
                        deletedAtMillis = deletedAt,
                        syncStatus = status,
                        cloudSynced = false
                    )
                    localDb.goalContributionDao().upsert(contrib)
                    enqueue(SyncEntityType.CONTRIBUTION, id, if (deletedAt != null) SyncOperation.DELETE else SyncOperation.UPSERT, now)
                    count++
                }
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
