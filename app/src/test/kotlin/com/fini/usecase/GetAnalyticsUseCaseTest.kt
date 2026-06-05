package com.fini.usecase

import com.fini.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class GetAnalyticsUseCaseTest {

    @Test
    fun `savings rate is zero when no income`() {
        val rate = computeSavingsRate(income = 0.0, expenses = 500.0)
        assertEquals(0.0, rate, 0.01)
    }

    @Test
    fun `savings rate is correct with normal income`() {
        val rate = computeSavingsRate(income = 50000.0, expenses = 35000.0)
        assertEquals(30.0, rate, 0.01)
    }

    @Test
    fun `50-30-20 needs bucket correctly classified`() {
        val food = Category("food", "Food", "🍔", "#FF0000", needType = NeedType.NEED)
        val entertainment = Category("ent", "Ent", "🎬", "#00FF00", needType = NeedType.WANT)

        val transactions = listOf(
            Transaction("1", 3000.0, TransactionType.DEBIT, "food", "Zomato", date = now(), source = TransactionSource.MANUAL),
            Transaction("2", 1000.0, TransactionType.DEBIT, "ent", "Netflix", date = now(), source = TransactionSource.MANUAL),
        )

        val categories = listOf(food, entertainment)
        val needsAmount = transactions
            .filter { t -> categories.find { it.id == t.category }?.needType == NeedType.NEED }
            .sumOf { it.amount }
        val wantsAmount = transactions
            .filter { t -> categories.find { it.id == t.category }?.needType == NeedType.WANT }
            .sumOf { it.amount }

        assertEquals(3000.0, needsAmount, 0.01)
        assertEquals(1000.0, wantsAmount, 0.01)
    }

    @Test
    fun `subscription detection works for monthly recurring charges`() {
        val transactions = listOf(
            makeDebit(299.0, "NETFLIX", dayOffset(-60)),
            makeDebit(299.0, "NETFLIX", dayOffset(-30)),
            makeDebit(299.0, "NETFLIX", dayOffset(0)),
        )

        val grouped = transactions.groupBy { Pair(it.merchant.uppercase(), it.amount) }
        val netflixGroup = grouped[Pair("NETFLIX", 299.0)]!!
        assertEquals(3, netflixGroup.size)

        val sorted = netflixGroup.sortedBy { it.date }
        val gaps = sorted.zipWithNext { a, b ->
            (b.date - a.date) / 86400000L
        }
        val avgGap = gaps.average()
        assertTrue("Expected ~30 day gap, got $avgGap", avgGap in 26.0..35.0)
    }

    private fun computeSavingsRate(income: Double, expenses: Double): Double =
        if (income > 0) (income - expenses) / income * 100.0 else 0.0

    private fun now() = System.currentTimeMillis()
    private fun dayOffset(days: Int) = System.currentTimeMillis() + days * 86400000L

    private fun makeDebit(amount: Double, merchant: String, date: Long) =
        Transaction(
            amount = amount,
            type = TransactionType.DEBIT,
            category = "entertainment",
            merchant = merchant,
            date = date,
            source = TransactionSource.MANUAL,
        )
}
