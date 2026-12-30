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

enum class CashFlowGranularity {
    DAILY,
    WEEKLY,
    MONTHLY
}

data class CashFlowPoint(
    val id: String,
    val startMillis: Long,
    val endMillisExclusive: Long,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val netMinor: Long,
    val cumulativeNetMinor: Long
)

enum class BudgetPeriod {
    WEEKLY,
    MONTHLY
}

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

    fun hasMathOperator(rawInput: String): Boolean =
        rawInput.any { it == '+' || it == '-' || it == '−' || it == '*' || it == '×' || it == '/' || it == '÷' }

    /**
     * Evaluates simple arithmetic expressions (+, -, multiply, divide) with standard precedence
     * using BigDecimal and returns the result in integer minor units (poisha).
     * Trailing incomplete operators are ignored so live preview stays smooth while typing.
     */
    fun evaluateExpressionToMinor(rawInput: String): Long? {
        val normalized = rawInput
            .replace(",", "")
            .replace("৳", "")
            .replace(" ", "")
            .replace('−', '-')
            .replace('×', '*')
            .replace('÷', '/')
            .trimEnd('+', '-', '*', '/')
        if (normalized.isEmpty()) return null
        if (!hasMathOperator(normalized)) return parseMajorToMinor(normalized)

        return try {
            val parser = ExpressionParser(normalized)
            val result = parser.parseExpression() ?: return null
            if (!parser.isAtEnd()) return null
            if (result <= BigDecimal.ZERO) return null
            val minor = result.multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            if (minor <= 0L || minor > MAX_AMOUNT_MINOR) null else minor
        } catch (_: Exception) {
            null
        }
    }

    private class ExpressionParser(private val input: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        fun parseExpression(): BigDecimal? {
            var left = parseTerm() ?: return null
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> {
                        pos++
                        val right = parseTerm() ?: return null
                        left = left.add(right)
                    }
                    '-' -> {
                        pos++
                        val right = parseTerm() ?: return null
                        left = left.subtract(right)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): BigDecimal? {
            var left = parseNumber() ?: return null
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> {
                        pos++
                        val right = parseNumber() ?: return null
                        left = left.multiply(right)
                    }
                    '/' -> {
                        pos++
                        val right = parseNumber() ?: return null
                        if (right.compareTo(BigDecimal.ZERO) == 0) return null
                        left = left.divide(right, 6, RoundingMode.HALF_UP)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseNumber(): BigDecimal? {
            val start = pos
            var hasDot = false
            while (pos < input.length) {
                val ch = input[pos]
                if (ch.isDigit()) {
                    pos++
                } else if (ch == '.' && !hasDot) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            if (pos == start) return null
            val token = input.substring(start, pos)
            if (token == ".") return null
            return BigDecimal(token)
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

    fun calculateCashFlowSeries(
        transactions: List<LedgerTransaction>,
        granularity: CashFlowGranularity,
        anchorYear: Int,
        anchorMonthZeroBased: Int,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<CashFlowPoint> {
        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val isCurrentMonth = nowCal.get(Calendar.YEAR) == anchorYear &&
            nowCal.get(Calendar.MONTH) == anchorMonthZeroBased

        // Anchor to today when viewing the current month; otherwise end of the selected month
        val anchorDayCal = Calendar.getInstance(timeZone).apply {
            if (isCurrentMonth) {
                timeInMillis = nowMillis
            } else {
                set(Calendar.YEAR, anchorYear)
                set(Calendar.MONTH, anchorMonthZeroBased)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val buckets: List<Triple<String, Long, Long>> = when (granularity) {
            CashFlowGranularity.DAILY -> {
                val days = 14
                (days - 1 downTo 0).map { offset ->
                    val startCal = (anchorDayCal.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, -offset)
                    }
                    val endCal = (startCal.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                    val key = String.format(
                        Locale.US,
                        "d_%04d-%02d-%02d",
                        startCal.get(Calendar.YEAR),
                        startCal.get(Calendar.MONTH) + 1,
                        startCal.get(Calendar.DAY_OF_MONTH)
                    )
                    Triple(key, startCal.timeInMillis, endCal.timeInMillis)
                }
            }
            CashFlowGranularity.WEEKLY -> {
                val weeks = 8
                // End of current week bucket is tomorrow relative to anchor day (rolling 7-day windows)
                val anchorEndExclusive = (anchorDayCal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                (weeks - 1 downTo 0).map { offset ->
                    val endCal = (anchorEndExclusive.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, -offset * 7)
                    }
                    val startCal = (endCal.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, -7)
                    }
                    val key = String.format(
                        Locale.US,
                        "w_%04d-%02d-%02d",
                        startCal.get(Calendar.YEAR),
                        startCal.get(Calendar.MONTH) + 1,
                        startCal.get(Calendar.DAY_OF_MONTH)
                    )
                    Triple(key, startCal.timeInMillis, endCal.timeInMillis)
                }
            }
            CashFlowGranularity.MONTHLY -> {
                val months = 6
                (months - 1 downTo 0).map { offset ->
                    val c = Calendar.getInstance(timeZone).apply {
                        set(Calendar.YEAR, anchorYear)
                        set(Calendar.MONTH, anchorMonthZeroBased)
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, -offset)
                    }
                    val y = c.get(Calendar.YEAR)
                    val m = c.get(Calendar.MONTH)
                    val (s, e) = monthBounds(y, m, timeZone)
                    Triple("m_${toYearMonthKey(y, m)}", s, e)
                }
            }
        }

        var runningCumulative = 0L
        return buckets.map { (id, start, end) ->
            val totals = calculateTotals(transactions, start, end)
            runningCumulative += totals.netCashFlowMinor
            CashFlowPoint(
                id = id,
                startMillis = start,
                endMillisExclusive = end,
                incomeMinor = totals.incomeMinor,
                expenseMinor = totals.expenseMinor,
                netMinor = totals.netCashFlowMinor,
                cumulativeNetMinor = runningCumulative
            )
        }
    }

    private const val WEEKLY_BUDGET_PREFIX = "weekly__"
    private const val WEEKLY_OVERALL_BUDGET_ID = "weekly__overall"

    fun encodeBudgetCategoryId(categoryId: String?, period: BudgetPeriod): String? =
        when (period) {
            BudgetPeriod.MONTHLY -> categoryId
            BudgetPeriod.WEEKLY -> if (categoryId.isNullOrBlank()) WEEKLY_OVERALL_BUDGET_ID else "$WEEKLY_BUDGET_PREFIX$categoryId"
        }

    fun decodeBudgetPeriod(storedCategoryId: String?): BudgetPeriod =
        if (storedCategoryId != null && storedCategoryId.startsWith(WEEKLY_BUDGET_PREFIX)) {
            BudgetPeriod.WEEKLY
        } else {
            BudgetPeriod.MONTHLY
        }

    fun decodeBudgetCategoryId(storedCategoryId: String?): String? = when {
        storedCategoryId == null -> null
        storedCategoryId == WEEKLY_OVERALL_BUDGET_ID -> null
        storedCategoryId.startsWith(WEEKLY_BUDGET_PREFIX) -> storedCategoryId.removePrefix(WEEKLY_BUDGET_PREFIX)
        else -> storedCategoryId
    }

    fun weekBounds(
        dayMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long, Long> {
        val startCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = dayMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val firstDow = firstDayOfWeek
            while (get(Calendar.DAY_OF_WEEK) != firstDow) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 7)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }

    private const val SAVINGS_POCKET_PREFIX = "pocket:"
    const val SAVINGS_POCKET_TARGET_SENTINEL = 1L
    private const val SAVINGS_WITHDRAW_NOTE_PREFIX = "[WITHDRAW]"

    fun isSavingsPocket(iconKey: String): Boolean =
        iconKey.startsWith(SAVINGS_POCKET_PREFIX)

    fun encodePocketIconKey(kind: String): String =
        "$SAVINGS_POCKET_PREFIX${kind.trim().lowercase(Locale.US).ifBlank { "general" }}"

    fun decodePocketKind(iconKey: String): String =
        iconKey.removePrefix(SAVINGS_POCKET_PREFIX).ifBlank { "general" }

    fun isWithdrawalContribution(note: String): Boolean =
        note.startsWith(SAVINGS_WITHDRAW_NOTE_PREFIX)

    fun encodeWithdrawalNote(rawNote: String): String {
        val clean = rawNote.trim().removePrefix(SAVINGS_WITHDRAW_NOTE_PREFIX).trim()
        val maxBody = (200 - SAVINGS_WITHDRAW_NOTE_PREFIX.length - 1).coerceAtLeast(0)
        return if (clean.isEmpty()) {
            SAVINGS_WITHDRAW_NOTE_PREFIX
        } else {
            "$SAVINGS_WITHDRAW_NOTE_PREFIX ${clean.take(maxBody)}"
        }
    }

    fun decodeContributionNote(rawNote: String): String =
        if (isWithdrawalContribution(rawNote)) {
            rawNote.removePrefix(SAVINGS_WITHDRAW_NOTE_PREFIX).trim()
        } else {
            rawNote.trim()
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
