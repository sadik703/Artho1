package com.example.domain

import com.example.domain.model.TransactionType
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class LedgerTransaction(
    val id: String,
    val type: TransactionType,
    val amountMinor: Long,
    val currencyCode: String,
    val categoryId: String,
    val transactionDateMillis: Long,
    val note: String,
    val updatedAtMillis: Long
)

data class MonthlyTotals(
    val incomeMinor: Long,
    val expenseMinor: Long,
    val netCashFlowMinor: Long
)

data class BudgetComputation(
    val budgetId: String,
    val categoryId: String?,
    val limitMinor: Long,
    val usedMinor: Long,
    val remainingMinor: Long,
    val progressFraction: Float,
    val rawPercentage: Int,
    val isWarning: Boolean,
    val isOverBudget: Boolean
)

data class GoalProgressComputation(
    val savedMinor: Long,
    val targetMinor: Long,
    val visualFraction: Float,
    val actualPercent: Int,
    val isCompleted: Boolean,
    val isOverfunded: Boolean,
    val remainingMinor: Long
)

data class CategoryBreakdownItem(
    val categoryId: String,
    val totalMinor: Long,
    val percentage: Float,
    val transactionCount: Int
)

object FinanceCalculator {

    private val MAX_AMOUNT_MINOR = 100_000_000_000L // 1 billion BDT in poisha

    /**
     * Converts a decimal user input string (e.g. "1250.50") to integer minor units (poisha)
     * without binary floating-point rounding errors. Returns null if invalid or <= 0.
     */
    fun parseMajorToMinor(rawInput: String): Long? {
        val cleaned = rawInput.trim().replace(",", "").replace("৳", "")
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            if (bd <= BigDecimal.ZERO) return null
            val minor = bd.multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (minor <= 0L || minor > MAX_AMOUNT_MINOR) null else minor
        } catch (_: Exception) {
            null
        }
    }

    fun formatMinorForInput(amountMinor: Long): String {
        val whole = amountMinor / 100L
        val poisha = kotlin.math.abs(amountMinor % 100L)
        return if (poisha == 0L) {
            whole.toString()
        } else {
            String.format(Locale.US, "%d.%02d", whole, poisha)
        }
    }

    fun calculateTotals(
        transactions: List<LedgerTransaction>,
        startMillis: Long,
        endMillisExclusive: Long
    ): MonthlyTotals {
        var income = 0L
        var expense = 0L
        for (tx in transactions) {
            if (tx.transactionDateMillis in startMillis until endMillisExclusive) {
                when (tx.type) {
                    TransactionType.INCOME -> income += tx.amountMinor
                    TransactionType.EXPENSE -> expense += tx.amountMinor
                }
            }
        }
        return MonthlyTotals(
            incomeMinor = income,
            expenseMinor = expense,
            netCashFlowMinor = income - expense
        )
    }

    fun calculateBudgetUsage(
        budgetId: String,
        categoryId: String?,
        limitMinor: Long,
        alertThresholdPercent: Int,
        transactions: List<LedgerTransaction>,
        monthStartMillis: Long,
        monthEndMillisExclusive: Long
    ): BudgetComputation {
        var used = 0L
        for (tx in transactions) {
            if (tx.type == TransactionType.EXPENSE &&
                tx.transactionDateMillis in monthStartMillis until monthEndMillisExclusive &&
                (categoryId == null || tx.categoryId == categoryId)
            ) {
                used += tx.amountMinor
            }
        }
        val remaining = limitMinor - used
        val rawPercent = if (limitMinor > 0L) {
            ((used * 100L) / limitMinor).toInt()
        } else {
            0
        }
        val visualFraction = if (limitMinor > 0L) {
            (used.toDouble() / limitMinor.toDouble()).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        return BudgetComputation(
            budgetId = budgetId,
            categoryId = categoryId,
            limitMinor = limitMinor,
            usedMinor = used,
            remainingMinor = remaining,
            progressFraction = visualFraction,
            rawPercentage = rawPercent,
            isWarning = rawPercent >= alertThresholdPercent && used <= limitMinor,
            isOverBudget = used > limitMinor
        )
    }

    fun calculateGoalProgress(
        savedMinor: Long,
        targetMinor: Long
    ): GoalProgressComputation {
        val safeTarget = targetMinor.coerceAtLeast(1L)
        val visualFraction = (savedMinor.toDouble() / safeTarget.toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
        val actualPercent = ((savedMinor * 100L) / safeTarget).toInt()
        return GoalProgressComputation(
            savedMinor = savedMinor,
            targetMinor = targetMinor,
            visualFraction = visualFraction,
            actualPercent = actualPercent,
            isCompleted = savedMinor >= targetMinor,
            isOverfunded = savedMinor > targetMinor,
            remainingMinor = (targetMinor - savedMinor).coerceAtLeast(0L)
        )
    }

    fun calculateCategoryBreakdown(
        transactions: List<LedgerTransaction>,
        type: TransactionType,
        startMillis: Long,
        endMillisExclusive: Long
    ): List<CategoryBreakdownItem> {
        val filtered = transactions.filter {
            it.type == type && it.transactionDateMillis in startMillis until endMillisExclusive
        }
        val total = filtered.sumOf { it.amountMinor }
        if (total <= 0L) return emptyList()

        return filtered.groupBy { it.categoryId }
            .map { (catId, list) ->
                val catSum = list.sumOf { it.amountMinor }
                CategoryBreakdownItem(
                    categoryId = catId,
                    totalMinor = catSum,
                    percentage = (catSum.toDouble() / total.toDouble()).toFloat(),
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.totalMinor }
    }

    fun monthBounds(
        year: Int,
        monthZeroBased: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long, Long> {
        val startCal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    fun toYearMonthKey(year: Int, monthZeroBased: Int): String =
        String.format(Locale.US, "%04d-%02d", year, monthZeroBased + 1)

    fun parseYearMonthKey(yearMonth: String): Pair<Int, Int>? {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (m !in 1..12) return null
        return y to (m - 1)
    }

    fun escapeCsvField(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
