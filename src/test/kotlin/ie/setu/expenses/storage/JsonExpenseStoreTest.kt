package ie.setu.expenses.storage

import ie.setu.expenses.core.Category
import ie.setu.expenses.core.ExpenseBook
import ie.setu.expenses.core.Money
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

class JsonExpenseStoreTest {

    @TempDir
    lateinit var directory: Path

    private fun store(): JsonExpenseStore = JsonExpenseStore(directory.resolve("expenses.json"))

    @Test
    fun `the default location sits under the user home`() {
        val expected = Path.of(System.getProperty("user.home"), ".expenses", "expenses.json")

        assertEquals(expected, JsonExpenseStore.defaultFile())
    }

    @Test
    fun `loads an empty book when nothing has been saved`() {
        val loaded = store().load().getOrThrow()

        assertTrue(loaded.all().isEmpty())
        assertEquals(1, loaded.upcomingId)
    }

    @Test
    fun `round trips every field of a saved book`() {
        val book = ExpenseBook()
        val groceries = Category.parse("Groceries").getOrThrow()
        book.record(Money.ofMinorUnits(1250), groceries, LocalDate.of(2026, 12, 1), "weekly shop")
        book.record(Money.ofMinorUnits(340), groceries, LocalDate.of(2026, 12, 2))
        val store = store()

        store.save(book).getOrThrow()
        val loaded = store.load().getOrThrow()

        assertEquals(book.all(), loaded.all())
        assertEquals(book.upcomingId, loaded.upcomingId)
    }

    @Test
    fun `creates a missing parent directory`() {
        val nested = JsonExpenseStore(directory.resolve("nested/deeper/expenses.json"))
        val book = ExpenseBook()
        val category = Category.parse("travel").getOrThrow()
        book.record(Money.ofMinorUnits(100), category, LocalDate.of(2026, 12, 3))

        nested.save(book).getOrThrow()

        assertTrue(Files.exists(nested.location))
    }

    @Test
    fun `treats an empty file as an empty book`() {
        val file = directory.resolve("expenses.json")
        Files.writeString(file, "")

        assertTrue(JsonExpenseStore(file).load().getOrThrow().all().isEmpty())
    }

    @Test
    fun `reports a file that is not JSON as a failure`() {
        val file = directory.resolve("expenses.json")
        Files.writeString(file, "this is not json")

        assertTrue(JsonExpenseStore(file).load().isFailure)
    }

    @Test
    fun `refuses a document written in an unknown format version`() {
        val file = directory.resolve("expenses.json")
        Files.writeString(file, """{"version": 999, "nextId": 1, "expenses": []}""")

        val result = JsonExpenseStore(file).load()

        assertTrue(result.isFailure)
        assertEquals(
            "unsupported data format version 999, expected 1",
            result.exceptionOrNull()?.message,
        )
    }

    @Test
    fun `overwrites the previous document rather than appending to it`() {
        val store = store()
        val category = Category.parse("gym").getOrThrow()
        val first = ExpenseBook()
        first.record(Money.ofMinorUnits(100), category, LocalDate.of(2026, 12, 1))
        store.save(first).getOrThrow()

        val second = ExpenseBook()
        second.record(Money.ofMinorUnits(200), category, LocalDate.of(2026, 12, 2))
        second.record(Money.ofMinorUnits(300), category, LocalDate.of(2026, 12, 3))
        store.save(second).getOrThrow()

        assertEquals(2, store.load().getOrThrow().all().size)
    }
}
