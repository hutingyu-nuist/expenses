package ie.setu.expenses.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.YearMonth

class MonthlyReportTest {

    private val groceries = Category.parse("groceries").getOrThrow()
    private val transport = Category.parse("transport").getOrThrow()
    private val december = YearMonth.of(2026, 12)

    private fun bookWith(vararg entries: Triple<String, Long, LocalDate>): ExpenseBook {
        val book = ExpenseBook()
        for ((category, amount, date) in entries) {
            book.record(Money.ofMinorUnits(amount), Category.parse(category).getOrThrow(), date)
        }
        return book
    }

    @Test
    fun `totals a month and ranks categories by amount`() {
        val book = bookWith(
            Triple("groceries", 1000, LocalDate.of(2026, 12, 1)),
            Triple("transport", 3000, LocalDate.of(2026, 12, 2)),
            Triple("groceries", 500, LocalDate.of(2026, 12, 3)),
        )

        val report = MonthlyReport.of(book, december)

        assertEquals(Money.ofMinorUnits(4500), report.total)
        assertEquals(listOf(transport, groceries), report.categories.map { it.category })
        assertEquals(Money.ofMinorUnits(3000), report.categories.first().amount)
    }

    @Test
    fun `shares of a complete total add up to one hundred percent`() {
        val book = bookWith(
            Triple("groceries", 1000, LocalDate.of(2026, 12, 1)),
            Triple("transport", 3000, LocalDate.of(2026, 12, 2)),
        )

        val report = MonthlyReport.of(book, december)
        val sum = report.categories.sumOf { it.shareBasisPoints }

        assertEquals(MonthlyReport.FULL_SHARE, sum)
    }

    @Test
    fun `computes a share in basis points`() {
        val book = bookWith(
            Triple("groceries", 2500, LocalDate.of(2026, 12, 1)),
            Triple("transport", 7500, LocalDate.of(2026, 12, 2)),
        )

        val report = MonthlyReport.of(book, december)

        assertEquals(2500, report.categories.first { it.category == groceries }.shareBasisPoints)
        assertEquals(7500, report.categories.first { it.category == transport }.shareBasisPoints)
    }

    @Test
    fun `renders a share as a percentage with one decimal place`() {
        val share = CategoryShare(groceries, Money.ofMinorUnits(4320), 4320)

        assertEquals("43.2%", share.percentage())
    }

    @Test
    fun `reports an empty month without dividing by zero`() {
        val report = MonthlyReport.of(bookWith(), december)

        assertEquals(Money.ZERO, report.total)
        assertTrue(report.categories.isEmpty())
    }

    @Test
    fun `ignores expenses outside the month`() {
        val book = bookWith(
            Triple("groceries", 1000, LocalDate.of(2026, 12, 31)),
            Triple("groceries", 2000, LocalDate.of(2027, 1, 1)),
        )

        assertEquals(Money.ofMinorUnits(1000), MonthlyReport.of(book, december).total)
    }

    @Test
    fun `totals a range of months inclusively`() {
        val book = bookWith(
            Triple("groceries", 1000, LocalDate.of(2026, 1, 10)),
            Triple("groceries", 2000, LocalDate.of(2026, 2, 10)),
            Triple("groceries", 4000, LocalDate.of(2026, 3, 10)),
        )

        val range = book.monthlyTotals(YearMonth.of(2026, 1), YearMonth.of(2026, 2))

        assertEquals(
            listOf(YearMonth.of(2026, 1), YearMonth.of(2026, 2)),
            range.keys.toList(),
        )
    }

    @Test
    fun `rejects a range that starts after it ends`() {
        val book = bookWith()

        assertThrows<IllegalArgumentException> {
            book.monthlyTotals(YearMonth.of(2026, 3), YearMonth.of(2026, 1))
        }
    }
}
