package ie.setu.expenses.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.YearMonth

class ExpenseBookTest {

    private val groceries = Category.parse("groceries").getOrThrow()
    private val transport = Category.parse("transport").getOrThrow()
    private val january = LocalDate.of(2026, 1, 15)

    private fun book(): ExpenseBook = ExpenseBook()

    @Test
    fun `assigns increasing identifiers`() {
        val book = book()

        val first = book.record(Money.ofMinorUnits(100), groceries, january)
        val second = book.record(Money.ofMinorUnits(200), transport, january)

        assertEquals(1, first.id)
        assertEquals(2, second.id)
        assertEquals(3, book.upcomingId)
    }

    @Test
    fun `deletes an existing expense`() {
        val book = book()
        val expense = book.record(Money.ofMinorUnits(100), groceries, january)

        assertTrue(book.delete(expense.id))
        assertTrue(book.all().isEmpty())
    }

    @Test
    fun `reports deletion of an unknown identifier rather than throwing`() {
        val book = book()

        assertFalse(book.delete(999))
    }

    @Test
    fun `does not reuse the identifier of a deleted expense`() {
        val book = book()
        val first = book.record(Money.ofMinorUnits(100), groceries, january)
        book.delete(first.id)

        val second = book.record(Money.ofMinorUnits(200), transport, january)

        assertEquals(2, second.id)
        assertNull(book.find(first.id))
    }

    @Test
    fun `finds an expense by identifier`() {
        val book = book()
        val recorded = book.record(Money.ofMinorUnits(100), groceries, january)

        assertEquals(recorded, book.find(recorded.id))
    }

    @Test
    fun `filters by month`() {
        val book = book()
        book.record(Money.ofMinorUnits(100), groceries, LocalDate.of(2026, 1, 31))
        book.record(Money.ofMinorUnits(200), groceries, LocalDate.of(2026, 2, 1))

        assertEquals(1, book.inMonth(YearMonth.of(2026, 1)).size)
        assertEquals(1, book.inMonth(YearMonth.of(2026, 2)).size)
        assertEquals(0, book.inMonth(YearMonth.of(2026, 3)).size)
    }

    @Test
    fun `filters a date range inclusively`() {
        val book = book()
        book.record(Money.ofMinorUnits(100), groceries, LocalDate.of(2026, 1, 1))
        book.record(Money.ofMinorUnits(200), groceries, LocalDate.of(2026, 1, 15))
        book.record(Money.ofMinorUnits(300), groceries, LocalDate.of(2026, 1, 31))

        val found = book.between(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31))

        assertEquals(3, found.size)
    }

    @Test
    fun `totals a selection`() {
        val book = book()
        book.record(Money.ofMinorUnits(100), groceries, january)
        book.record(Money.ofMinorUnits(250), transport, january)

        assertEquals(Money.ofMinorUnits(350), book.total())
    }

    @Test
    fun `totals nothing as zero`() {
        assertEquals(Money.ZERO, book().total())
    }

    @Test
    fun `totals per category, largest first`() {
        val book = book()
        book.record(Money.ofMinorUnits(100), groceries, january)
        book.record(Money.ofMinorUnits(900), transport, january)
        book.record(Money.ofMinorUnits(50), groceries, january)

        val totals = book.totalsByCategory()

        assertEquals(listOf(transport, groceries), totals.keys.toList())
        assertEquals(Money.ofMinorUnits(900), totals[transport])
        assertEquals(Money.ofMinorUnits(150), totals[groceries])
    }

    @Test
    fun `totals per month in chronological order`() {
        val book = book()
        book.record(Money.ofMinorUnits(100), groceries, LocalDate.of(2026, 3, 2))
        book.record(Money.ofMinorUnits(200), groceries, LocalDate.of(2026, 1, 2))
        book.record(Money.ofMinorUnits(300), groceries, LocalDate.of(2026, 1, 20))

        val totals = book.monthlyTotals()

        assertEquals(
            listOf(YearMonth.of(2026, 1), YearMonth.of(2026, 3)),
            totals.keys.toList(),
        )
        assertEquals(Money.ofMinorUnits(500), totals[YearMonth.of(2026, 1)])
        assertEquals(Money.ofMinorUnits(100), totals[YearMonth.of(2026, 3)])
    }
}
