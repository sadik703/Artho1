package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.GoalContributionEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class TransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "EXPENSE",
    val amountMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val categoryId: String = "",
    val transactionDateMillis: Long = 0L,
    val note: String = "",
    val updatedAtMillis: Long = 0L,
    val deletedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nameKey: String? = null,
    val customName: String? = null,
    val type: String = "EXPENSE",
    val iconKey: String = "category",
    val colorHex: Long = 0xFF123D30L,
    val defaultItem: Boolean = false,
    val archived: Boolean = false,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String? = null,
    val amountMinor: Long = 0L,
    val currencyCode: String = "BDT",
    val yearMonth: String = "",
    val alertThresholdPercent: Long = 80L,
    val updatedAtMillis: Long = 0L,
    val deletedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsGoalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmountMinor: Long = 0L,
    val savedAmountMinor: Long = 0L,
    val targetDateMillis: Long? = null,
    val iconKey: String = "savings",
    val updatedAtMillis: Long = 0L,
    val deletedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GoalContributionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goalId: String = "",
    val amountMinor: Long = 0L,
    val contributionDateMillis: Long = 0L,
    val note: String = "",
    val updatedAtMillis: Long = 0L,
    val deletedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    val userId: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "en",
    val currencySymbolMode: String = "symbol",
    val themeMode: String = "system",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Suppress("UNCHECKED_CAST")
fun TransactionEntity.toCreateMap(userId: String): Map<String, Any> =
    mapOf(
        "userId" to userId,
        "type" to type,
        "amountMinor" to amountMinor,
        "currencyCode" to currencyCode,
        "categoryId" to categoryId,
        "transactionDateMillis" to transactionDateMillis,
        "note" to note.take(300),
        "updatedAtMillis" to updatedAtMillis,
        "deletedAtMillis" to deletedAtMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

@Suppress("UNCHECKED_CAST")
fun TransactionEntity.toUpdateMap(): Map<String, Any> {
    val map = mutableMapOf<String, Any>(
        "type" to type,
        "amountMinor" to amountMinor,
        "currencyCode" to currencyCode,
        "categoryId" to categoryId,
        "transactionDateMillis" to transactionDateMillis,
        "note" to note.take(300),
        "updatedAtMillis" to updatedAtMillis,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (deletedAtMillis != null) {
        map["deletedAtMillis"] = deletedAtMillis
    } else {
        map["deletedAtMillis"] = FieldValue.delete()
    }
    return map
}

@Suppress("UNCHECKED_CAST")
fun CategoryEntity.toCreateMap(userId: String): Map<String, Any> =
    mapOf(
        "userId" to userId,
        "nameKey" to nameKey,
        "customName" to customName?.take(64),
        "type" to type,
        "iconKey" to iconKey,
        "colorHex" to colorHex,
        "defaultItem" to isDefault,
        "archived" to isArchived,
        "updatedAtMillis" to updatedAtMillis.coerceAtLeast(1L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

@Suppress("UNCHECKED_CAST")
fun CategoryEntity.toUpdateMap(): Map<String, Any> =
    mapOf(
        "nameKey" to nameKey,
        "customName" to customName?.take(64),
        "type" to type,
        "iconKey" to iconKey,
        "colorHex" to colorHex,
        "defaultItem" to isDefault,
        "archived" to isArchived,
        "updatedAtMillis" to updatedAtMillis.coerceAtLeast(1L),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

@Suppress("UNCHECKED_CAST")
fun BudgetEntity.toCreateMap(userId: String): Map<String, Any> =
    mapOf(
        "userId" to userId,
        "categoryId" to categoryId,
        "amountMinor" to amountMinor,
        "currencyCode" to currencyCode,
        "yearMonth" to yearMonth,
        "alertThresholdPercent" to alertThresholdPercent.toLong(),
        "updatedAtMillis" to updatedAtMillis,
        "deletedAtMillis" to deletedAtMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

fun BudgetEntity.toUpdateMap(): Map<String, Any> {
    val map = mutableMapOf<String, Any>(
        "amountMinor" to amountMinor,
        "currencyCode" to currencyCode,
        "yearMonth" to yearMonth,
        "alertThresholdPercent" to alertThresholdPercent.toLong(),
        "updatedAtMillis" to updatedAtMillis,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (categoryId != null) map["categoryId"] = categoryId else map["categoryId"] = FieldValue.delete()
    if (deletedAtMillis != null) map["deletedAtMillis"] = deletedAtMillis else map["deletedAtMillis"] = FieldValue.delete()
    return map
}

@Suppress("UNCHECKED_CAST")
fun SavingsGoalEntity.toCreateMap(userId: String): Map<String, Any> =
    mapOf(
        "userId" to userId,
        "title" to title.take(80),
        "targetAmountMinor" to targetAmountMinor,
        "savedAmountMinor" to savedAmountMinor,
        "targetDateMillis" to targetDateMillis,
        "iconKey" to iconKey,
        "updatedAtMillis" to updatedAtMillis,
        "deletedAtMillis" to deletedAtMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

fun SavingsGoalEntity.toUpdateMap(): Map<String, Any> {
    val map = mutableMapOf<String, Any>(
        "title" to title.take(80),
        "targetAmountMinor" to targetAmountMinor,
        "savedAmountMinor" to savedAmountMinor,
        "iconKey" to iconKey,
        "updatedAtMillis" to updatedAtMillis,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (targetDateMillis != null) map["targetDateMillis"] = targetDateMillis else map["targetDateMillis"] = FieldValue.delete()
    if (deletedAtMillis != null) map["deletedAtMillis"] = deletedAtMillis else map["deletedAtMillis"] = FieldValue.delete()
    return map
}

@Suppress("UNCHECKED_CAST")
fun GoalContributionEntity.toCreateMap(userId: String): Map<String, Any> =
    mapOf(
        "userId" to userId,
        "goalId" to goalId,
        "amountMinor" to amountMinor,
        "contributionDateMillis" to contributionDateMillis,
        "note" to note.take(200),
        "updatedAtMillis" to updatedAtMillis,
        "deletedAtMillis" to deletedAtMillis,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

fun GoalContributionEntity.toUpdateMap(): Map<String, Any> {
    val map = mutableMapOf<String, Any>(
        "goalId" to goalId,
        "amountMinor" to amountMinor,
        "contributionDateMillis" to contributionDateMillis,
        "note" to note.take(200),
        "updatedAtMillis" to updatedAtMillis,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    if (deletedAtMillis != null) map["deletedAtMillis"] = deletedAtMillis else map["deletedAtMillis"] = FieldValue.delete()
    return map
}
