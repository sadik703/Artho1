package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.ArthoDatabase
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.GoalContributionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.SyncQueueEntity
import com.example.data.local.TransactionEntity
import com.example.domain.model.RecordSyncStatus
import com.example.domain.model.SyncEntityType
import com.example.domain.model.SyncOperation
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class SyncReport(
    val pushedCount: Int,
    val pulledCount: Int,
    val failedCount: Int
)

class CloudSyncEngine(
    private val dbProvider: () -> FirebaseFirestore,
    private val localDb: ArthoDatabase,
    private val authProvider: () -> FirebaseAuth = { Firebase.auth }
) {
    private val db: FirebaseFirestore by lazy { dbProvider() }
    private val auth: FirebaseAuth by lazy { authProvider() }

    constructor(context: Context, localDb: ArthoDatabase) : this(
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        },
        localDb = localDb
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before syncing.")
        }
        return uid
    }

    suspend fun syncUserProfile(
        displayName: String,
        preferredLanguage: String,
        currencySymbolMode: String,
        themeMode: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.ifBlank { "ARTHO User" }.take(80)
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "preferredLanguage" to preferredLanguage,
                        "currencySymbolMode" to currencySymbolMode,
                        "themeMode" to themeMode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "preferredLanguage" to preferredLanguage,
                        "currencySymbolMode" to currencySymbolMode,
                        "themeMode" to themeMode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun runFullSync(
        displayName: String,
        preferredLanguage: String,
        currencySymbolMode: String,
        themeMode: String
    ): Result<SyncReport> {
        return try {
            val uid = requireUserId()
            syncUserProfile(displayName, preferredLanguage, currencySymbolMode, themeMode)

            // 1. Push any local records that haven't been queued yet (e.g. created while local-only)
            enqueueUnpushedLocalRecords()

            // 2. Process sync queue
            val queueDao = localDb.syncQueueDao()
            val queueItems = queueDao.getAll()
            var pushed = 0
            var failed = 0

            for (item in queueItems) {
                val pushResult = pushQueueItem(uid, item)
                if (pushResult.isSuccess) {
                    queueDao.deleteById(item.id)
                    pushed++
                } else {
                    failed++
                    val errMsg = pushResult.exceptionOrNull()?.localizedMessage ?: "Sync error"
                    queueDao.markFailed(item.id, errMsg)
                }
            }

            // 3. Pull remote changes and merge using updatedAtMillis + soft-delete tombstones
            val pulled = pullAndMerge(uid)

            Result.success(SyncReport(pushedCount = pushed, pulledCount = pulled, failedCount = failed))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid ?: "unauthenticated"}")
            Result.failure(e)
        }
    }

    private suspend fun enqueueUnpushedLocalRecords() {
        val queueDao = localDb.syncQueueDao()
        val now = System.currentTimeMillis()
        val existingQueueKeys = queueDao.getAll().map { "${it.entityType}:${it.entityId}" }.toSet()

        for (cat in localDb.categoryDao().getAll()) {
            if (!cat.isDefault && !cat.cloudSynced && "CATEGORY:${cat.id}" !in existingQueueKeys) {
                queueDao.enqueue(
                    SyncQueueEntity(
                        id = java.util.UUID.randomUUID().toString(),
                        entityType = SyncEntityType.CATEGORY.name,
                        entityId = cat.id,
                        operation = "UPSERT",
                        createdAtMillis = now
                    )
                )
            }
        }
        for (tx in localDb.transactionDao().getAllIncludingDeleted()) {
            if (!tx.cloudSynced && "TRANSACTION:${tx.id}" !in existingQueueKeys) {
                queueDao.enqueue(
                    SyncQueueEntity(
                        id = java.util.UUID.randomUUID().toString(),
                        entityType = SyncEntityType.TRANSACTION.name,
                        entityId = tx.id,
                        operation = if (tx.deletedAtMillis != null) "DELETE" else "UPSERT",
                        createdAtMillis = now
                    )
                )
            }
        }
        for (budget in localDb.budgetDao().getAllIncludingDeleted()) {
            if (!budget.cloudSynced && "BUDGET:${budget.id}" !in existingQueueKeys) {
                queueDao.enqueue(
                    SyncQueueEntity(
                        id = java.util.UUID.randomUUID().toString(),
                        entityType = SyncEntityType.BUDGET.name,
                        entityId = budget.id,
                        operation = if (budget.deletedAtMillis != null) "DELETE" else "UPSERT",
                        createdAtMillis = now
                    )
                )
            }
        }
        for (goal in localDb.savingsGoalDao().getAllIncludingDeleted()) {
            if (!goal.cloudSynced && "GOAL:${goal.id}" !in existingQueueKeys) {
                queueDao.enqueue(
                    SyncQueueEntity(
                        id = java.util.UUID.randomUUID().toString(),
                        entityType = SyncEntityType.GOAL.name,
                        entityId = goal.id,
                        operation = if (goal.deletedAtMillis != null) "DELETE" else "UPSERT",
                        createdAtMillis = now
                    )
                )
            }
        }
        for (contrib in localDb.goalContributionDao().getAllIncludingDeleted()) {
            if (!contrib.cloudSynced && "CONTRIBUTION:${contrib.id}" !in existingQueueKeys) {
                queueDao.enqueue(
                    SyncQueueEntity(
                        id = java.util.UUID.randomUUID().toString(),
                        entityType = SyncEntityType.CONTRIBUTION.name,
                        entityId = contrib.id,
                        operation = if (contrib.deletedAtMillis != null) "DELETE" else "UPSERT",
                        createdAtMillis = now
                    )
                )
            }
        }
    }

    private suspend fun pushQueueItem(uid: String, item: SyncQueueEntity): Result<Unit> {
        val type = SyncEntityType.fromRaw(item.entityType) ?: return Result.success(Unit)
        return when (type) {
            SyncEntityType.TRANSACTION -> {
                val tx = localDb.transactionDao().getById(item.entityId) ?: return Result.success(Unit)
                val path = "users/$uid/transactions/${tx.id}"
                try {
                    val docRef = db.collection("users").document(uid).collection("transactions").document(tx.id)
                    if (!docRef.get().await().exists()) {
                        docRef.set(tx.toCreateMap(uid)).await()
                    } else {
                        docRef.update(tx.toUpdateMap()).await()
                    }
                    localDb.transactionDao().upsert(
                        tx.copy(syncStatus = RecordSyncStatus.SYNCED.name, cloudSynced = true)
                    )
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, path)
                    localDb.transactionDao().upsert(tx.copy(syncStatus = RecordSyncStatus.ERROR.name))
                    Result.failure(e)
                }
            }

            SyncEntityType.CATEGORY -> {
                val docRef = db.collection("users").document(uid).collection("categories").document(item.entityId)
                val path = "users/$uid/categories/${item.entityId}"
                if (item.operation == SyncOperation.DELETE.name) {
                    return try {
                        docRef.delete().await()
                        Result.success(Unit)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.DELETE, path)
                        Result.failure(e)
                    }
                }
                val cat = localDb.categoryDao().getById(item.entityId) ?: return Result.success(Unit)
                try {
                    if (!docRef.get().await().exists()) {
                        docRef.set(cat.toCreateMap(uid)).await()
                    } else {
                        docRef.update(cat.toUpdateMap()).await()
                    }
                    localDb.categoryDao().upsert(cat.copy(cloudSynced = true))
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, path)
                    Result.failure(e)
                }
            }

            SyncEntityType.BUDGET -> {
                val budget = localDb.budgetDao().getById(item.entityId) ?: return Result.success(Unit)
                val path = "users/$uid/budgets/${budget.id}"
                try {
                    val docRef = db.collection("users").document(uid).collection("budgets").document(budget.id)
                    if (!docRef.get().await().exists()) {
                        docRef.set(budget.toCreateMap(uid)).await()
                    } else {
                        docRef.update(budget.toUpdateMap()).await()
                    }
                    localDb.budgetDao().upsert(
                        budget.copy(syncStatus = RecordSyncStatus.SYNCED.name, cloudSynced = true)
                    )
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, path)
                    localDb.budgetDao().upsert(budget.copy(syncStatus = RecordSyncStatus.ERROR.name))
                    Result.failure(e)
                }
            }

            SyncEntityType.GOAL -> {
                val goal = localDb.savingsGoalDao().getById(item.entityId) ?: return Result.success(Unit)
                val path = "users/$uid/goals/${goal.id}"
                try {
                    val docRef = db.collection("users").document(uid).collection("goals").document(goal.id)
                    if (!docRef.get().await().exists()) {
                        docRef.set(goal.toCreateMap(uid)).await()
                    } else {
                        docRef.update(goal.toUpdateMap()).await()
                    }
                    localDb.savingsGoalDao().upsert(
                        goal.copy(syncStatus = RecordSyncStatus.SYNCED.name, cloudSynced = true)
                    )
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, path)
                    localDb.savingsGoalDao().upsert(goal.copy(syncStatus = RecordSyncStatus.ERROR.name))
                    Result.failure(e)
                }
            }

            SyncEntityType.CONTRIBUTION -> {
                val contrib = localDb.goalContributionDao().getById(item.entityId) ?: return Result.success(Unit)
                val path = "users/$uid/goal_contributions/${contrib.id}"
                try {
                    val docRef = db.collection("users").document(uid).collection("goal_contributions").document(contrib.id)
                    if (!docRef.get().await().exists()) {
                        docRef.set(contrib.toCreateMap(uid)).await()
                    } else {
                        docRef.update(contrib.toUpdateMap()).await()
                    }
                    localDb.goalContributionDao().upsert(
                        contrib.copy(syncStatus = RecordSyncStatus.SYNCED.name, cloudSynced = true)
                    )
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.WRITE, path)
                    localDb.goalContributionDao().upsert(contrib.copy(syncStatus = RecordSyncStatus.ERROR.name))
                    Result.failure(e)
                }
            }
        }
    }

    private suspend fun pullAndMerge(uid: String): Int {
        var merged = 0

        // Pull Categories
        val catPath = "users/$uid/categories"
        try {
            val catSnap = db.collection("users").document(uid).collection("categories").get().await()
            val remoteCats = catSnap.toObjects(CategoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (doc in remoteCats) {
                if (doc.id.isBlank()) continue
                val local = localDb.categoryDao().getById(doc.id)
                if (local == null || doc.updatedAtMillis > local.updatedAtMillis) {
                    localDb.categoryDao().upsert(
                        CategoryEntity(
                            id = doc.id,
                            nameKey = doc.nameKey,
                            customName = doc.customName,
                            type = doc.type,
                            iconKey = doc.iconKey,
                            colorHex = doc.colorHex,
                            isDefault = doc.defaultItem,
                            isArchived = doc.archived,
                            updatedAtMillis = doc.updatedAtMillis,
                            cloudSynced = true
                        )
                    )
                    merged++
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, catPath)
            throw e
        }

        // Pull Transactions
        val txPath = "users/$uid/transactions"
        try {
            val txSnap = db.collection("users").document(uid).collection("transactions").get().await()
            val remoteTxs = txSnap.toObjects(TransactionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (doc in remoteTxs) {
                if (doc.id.isBlank()) continue
                val local = localDb.transactionDao().getById(doc.id)
                if (local == null || doc.updatedAtMillis > local.updatedAtMillis) {
                    localDb.transactionDao().upsert(
                        TransactionEntity(
                            id = doc.id,
                            type = doc.type,
                            amountMinor = doc.amountMinor,
                            currencyCode = doc.currencyCode,
                            categoryId = doc.categoryId,
                            transactionDateMillis = doc.transactionDateMillis,
                            note = doc.note,
                            createdAtMillis = local?.createdAtMillis ?: doc.createdAt?.toDate()?.time ?: doc.updatedAtMillis,
                            updatedAtMillis = doc.updatedAtMillis,
                            deletedAtMillis = doc.deletedAtMillis,
                            syncStatus = RecordSyncStatus.SYNCED.name,
                            cloudSynced = true
                        )
                    )
                    merged++
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, txPath)
            throw e
        }

        // Pull Budgets
        val budgetPath = "users/$uid/budgets"
        try {
            val bSnap = db.collection("users").document(uid).collection("budgets").get().await()
            val remoteBudgets = bSnap.toObjects(BudgetDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (doc in remoteBudgets) {
                if (doc.id.isBlank()) continue
                val local = localDb.budgetDao().getById(doc.id)
                if (local == null || doc.updatedAtMillis > local.updatedAtMillis) {
                    localDb.budgetDao().upsert(
                        BudgetEntity(
                            id = doc.id,
                            categoryId = doc.categoryId,
                            amountMinor = doc.amountMinor,
                            currencyCode = doc.currencyCode,
                            yearMonth = doc.yearMonth,
                            alertThresholdPercent = doc.alertThresholdPercent.toInt(),
                            createdAtMillis = local?.createdAtMillis ?: doc.createdAt?.toDate()?.time ?: doc.updatedAtMillis,
                            updatedAtMillis = doc.updatedAtMillis,
                            deletedAtMillis = doc.deletedAtMillis,
                            syncStatus = RecordSyncStatus.SYNCED.name,
                            cloudSynced = true
                        )
                    )
                    merged++
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, budgetPath)
            throw e
        }

        // Pull Savings Goals
        val goalsPath = "users/$uid/goals"
        try {
            val gSnap = db.collection("users").document(uid).collection("goals").get().await()
            val remoteGoals = gSnap.toObjects(SavingsGoalDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (doc in remoteGoals) {
                if (doc.id.isBlank()) continue
                val local = localDb.savingsGoalDao().getById(doc.id)
                if (local == null || doc.updatedAtMillis > local.updatedAtMillis) {
                    localDb.savingsGoalDao().upsert(
                        SavingsGoalEntity(
                            id = doc.id,
                            title = doc.title,
                            targetAmountMinor = doc.targetAmountMinor,
                            savedAmountMinor = doc.savedAmountMinor,
                            targetDateMillis = doc.targetDateMillis,
                            iconKey = doc.iconKey,
                            createdAtMillis = local?.createdAtMillis ?: doc.createdAt?.toDate()?.time ?: doc.updatedAtMillis,
                            updatedAtMillis = doc.updatedAtMillis,
                            deletedAtMillis = doc.deletedAtMillis,
                            syncStatus = RecordSyncStatus.SYNCED.name,
                            cloudSynced = true
                        )
                    )
                    merged++
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, goalsPath)
            throw e
        }

        // Pull Goal Contributions
        val contribPath = "users/$uid/goal_contributions"
        try {
            val cSnap = db.collection("users").document(uid).collection("goal_contributions").get().await()
            val remoteContribs = cSnap.toObjects(GoalContributionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (doc in remoteContribs) {
                if (doc.id.isBlank()) continue
                val local = localDb.goalContributionDao().getById(doc.id)
                if (local == null || doc.updatedAtMillis > local.updatedAtMillis) {
                    localDb.goalContributionDao().upsert(
                        GoalContributionEntity(
                            id = doc.id,
                            goalId = doc.goalId,
                            amountMinor = doc.amountMinor,
                            contributionDateMillis = doc.contributionDateMillis,
                            note = doc.note,
                            createdAtMillis = local?.createdAtMillis ?: doc.createdAt?.toDate()?.time ?: doc.updatedAtMillis,
                            updatedAtMillis = doc.updatedAtMillis,
                            deletedAtMillis = doc.deletedAtMillis,
                            syncStatus = RecordSyncStatus.SYNCED.name,
                            cloudSynced = true
                        )
                    )
                    merged++
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, contribPath)
            throw e
        }

        return merged
    }

    suspend fun deleteAllCloudData(): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) return Result.failure(IllegalStateException("Not signed in"))
        val userDoc = db.collection("users").document(uid)
        val subcollections = listOf("transactions", "categories", "budgets", "goals", "goal_contributions")
        return try {
            for (sub in subcollections) {
                val colPath = "users/$uid/$sub"
                try {
                    val docs = userDoc.collection(sub).get().await()
                    for (doc in docs.documents) {
                        doc.reference.delete().await()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    handleFirestoreError(e, OperationType.DELETE, colPath)
                    throw e
                }
            }
            val profileSnap = userDoc.get().await()
            if (profileSnap.exists()) {
                userDoc.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
