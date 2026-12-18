package com.example

import com.example.core.localization.formatMoneyMinor
import com.example.domain.FinanceCalculator
import com.example.domain.LedgerTransaction
import com.example.domain.model.CurrencyDisplayMode
import com.example.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCalculatorTest {

    @Test
    fun parseMajorToMinor_avoidsFloatingPointErrorsAndRejectsInvalid() {
        assertEquals(125050L, FinanceCalculator.parseMajorToMinor("1250.50"))
        assertEquals(1999L, FinanceCalculator.parseMajorToMinor("19.99"))
        assertEquals(50000L, FinanceCalculator.parseMajorToMinor("500"))
        assertEquals(100000L, FinanceCalculator.parseMajorToMinor("৳1,000"))
        assertNull(FinanceCalculator.parseMajorToMinor("0"))
        assertNull(FinanceCalculator.parseMajorToMinor("-100"))
        assertNull(FinanceCalculator.parseMajorToMinor("abc"))
        assertNull(FinanceCalculator.parseMajorToMinor(""))
    }

    @Test
    fun calculateTotals_computesIncomeExpenseAndNetCashFlow() {
        val txs = listOf(
            LedgerTransaction("1", TransactionType.INCOME, 500000L, "BDT", "cat_salary", 1000L, "", 1000L),
            LedgerTransaction("2", TransactionType.EXPENSE, 125050L, "BDT", "cat_food", 2000L, "", 2000L),
            LedgerTransaction("3", TransactionType.EXPENSE, 50000L, "BDT", "cat_transport", 3000L, "", 3000L),
            // Outside date range:
            LedgerTransaction("4", TransactionType.INCOME, 999900L, "BDT", "cat_salary", 10000L, "", 10000L)
        )

        val totals = FinanceCalculator.calculateTotals(txs, startMillis = 0L, endMillisExclusive = 5000L)
        assertEquals(500000L, totals.incomeMinor)
        assertEquals(175050L, totals.expenseMinor)
        assertEquals(324950L, totals.netCashFlowMinor)
    }

    @Test
    fun calculateBudgetUsage_detectsWarningAndOverBudget() {
        val txs = listOf(
            LedgerTransaction("1", TransactionType.EXPENSE, 85000L, "BDT", "cat_food", 1000L, "", 1000L),
            LedgerTransaction("2", TransactionType.INCOME, 500000L, "BDT", "cat_salary", 1500L, "", 1500L)
        )
        val nearLimit = FinanceCalculator.calculateBudgetUsage(
            budgetId = "b1",
            categoryId = "cat_food",
            limitMinor = 100000L,
            alertThresholdPercent = 80,
            transactions = txs,
            monthStartMillis = 0L,
            monthEndMillisExclusive = 5000L
        )
        assertEquals(85000L, nearLimit.usedMinor)
        assertEquals(15000L, nearLimit.remainingMinor)
        assertEquals(85, nearLimit.rawPercentage)
        assertTrue(nearLimit.isWarning)
        assertFalse(nearLimit.isOverBudget)

        val overLimit = FinanceCalculator.calculateBudgetUsage(
            budgetId = "b2",
            categoryId = "cat_food",
            limitMinor = 80000L,
            alertThresholdPercent = 80,
            transactions = txs,
            monthStartMillis = 0L,
            monthEndMillisExclusive = 5000L
        )
        assertEquals(-5000L, overLimit.remainingMinor)
        assertTrue(overLimit.isOverBudget)
    }

    @Test
    fun calculateGoalProgress_capsVisualFractionWhileKeepingOverfundedPercent() {
        val overfunded = FinanceCalculator.calculateGoalProgress(
            savedMinor = 150000L,
            targetMinor = 100000L
        )
        assertEquals(1.0f, overfunded.visualFraction, 0.0001f)
        assertEquals(150, overfunded.actualPercent)
        assertTrue(overfunded.isCompleted)
        assertTrue(overfunded.isOverfunded)
        assertEquals(0L, overfunded.remainingMinor)
    }

    @Test
    fun formatMoneyMinor_handlesBdtSymbolAndCode() {
        assertEquals("+৳5,000", formatMoneyMinor(500000L, CurrencyDisplayMode.SYMBOL, TransactionType.INCOME))
        assertEquals("-BDT 1,250.50", formatMoneyMinor(125050L, CurrencyDisplayMode.CODE, TransactionType.EXPENSE))
    }
}
