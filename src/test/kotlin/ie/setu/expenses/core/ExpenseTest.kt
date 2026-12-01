package ie.setu.expenses.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate

class ExpenseTest {

    private val groceries = Category.parse("groceries").getOrThrow()
    private val date = LocalDate.of(2026, 12, 1)

    @Test
    fun `rejects a zero amount`() {
        assertThrows<IllegalArgumentException> { Expense(1, Money.ZERO, groceries, date) }
    }

    @Test
    fun `rejects a negative amount`() {
        assertThrows<IllegalArgumentException> {
            Expense(1, Money.ofMinorUnits(-500), groceries, date)
        }
    }

    @Test
    fun `rejects a note longer than the limit`() {
        val tooLong = "a".repeat(Expense.MAX_NOTE_LENGTH + 1)

        assertThrows<IllegalArgumentException> {
            Expense(1, Money.ofMinorUnits(500), groceries, date, tooLong)
        }
    }

    @Test
    fun `accepts a positive amount without a note`() {
        val expense = Expense(1, Money.ofMinorUnits(500), groceries, date)

        assertEquals(null, expense.note)
        assertEquals("groceries", expense.category.name)
    }
}
