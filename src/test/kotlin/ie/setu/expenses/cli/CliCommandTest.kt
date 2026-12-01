package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.parse
import ie.setu.expenses.core.Category
import ie.setu.expenses.core.ExpenseBook
import ie.setu.expenses.core.Money
import ie.setu.expenses.storage.JsonExpenseStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate

/**
 * Command-line tests.
 *
 * Clikt's `parse` also runs the command, so these exercise the whole path from
 * argument text to a written file, which is what the brief asks for when it
 * asks for tests of command-line parsing. Every test points `--data` at a
 * temporary file; nothing here touches the user's real book.
 */
class CliCommandTest {

    @TempDir
    lateinit var directory: Path

    private val dataFile: Path
        get() = directory.resolve("expenses.json")

    private fun args(vararg parts: String): Array<String> =
        arrayOf(*parts, "--data", dataFile.toString())

    private fun book(): ExpenseBook = JsonExpenseStore(dataFile).load().getOrThrow()

    @Test
    fun `add records the expense in the given file`() {
        AddCommand().parse(args("12.34", "--category", "Groceries", "-d", "2026-12-01", "-n", "weekly"))

        val recorded = book().all().single()
        assertEquals(Money.ofMinorUnits(1234), recorded.amount)
        assertEquals("groceries", recorded.category.name)
        assertEquals(LocalDate.of(2026, 12, 1), recorded.date)
        assertEquals("weekly", recorded.note)
    }

    @Test
    fun `add normalises the category it is given`() {
        AddCommand().parse(args("1.00", "-c", "  Eating   Out "))

        assertEquals("eating out", book().all().single().category.name)
    }

    @Test
    fun `add refuses an amount that is not a number`() {
        val failure = assertThrows<UsageError> {
            AddCommand().parse(args("twelve", "--category", "groceries"))
        }

        assertTrue(failure.message.orEmpty().contains("not an amount"))
        assertTrue(Files.notExists(dataFile))
    }

    @Test
    fun `add refuses a missing category`() {
        assertThrows<CliktError> { AddCommand().parse(args("12.34")) }
    }

    @Test
    fun `add refuses a date that is not a date`() {
        val failure = assertThrows<UsageError> {
            AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-13-45"))
        }

        assertTrue(failure.message.orEmpty().contains("not a date"))
    }

    @Test
    fun `delete removes an existing expense`() {
        AddCommand().parse(args("1.00", "-c", "gym"))

        DeleteCommand().parse(args("1"))

        assertTrue(book().all().isEmpty())
    }

    @Test
    fun `delete refuses an identifier that does not exist`() {
        val failure = assertThrows<UsageError> { DeleteCommand().parse(args("99")) }

        assertTrue(failure.message.orEmpty().contains("no expense with id 99"))
    }

    @Test
    fun `delete refuses an identifier that is not a number`() {
        assertThrows<CliktError> { DeleteCommand().parse(args("first")) }
    }

    @Test
    fun `list runs against a book with expenses in it`() {
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-12-01"))
        AddCommand().parse(args("2.00", "-c", "travel", "-d", "2027-01-01"))

        ListCommand().parse(args("--month", "2026-12"))

        assertEquals(2, book().all().size)
    }

    @Test
    fun `report accepts a month and a top limit`() {
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-12-01"))

        ReportCommand().parse(args("--month", "2026-12", "--top", "3"))

        assertEquals(Category.parse("gym").getOrThrow(), book().all().single().category)
    }

    @Test
    fun `report accepts a range of months`() {
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-12-01"))
        AddCommand().parse(args("2.00", "-c", "gym", "-d", "2027-02-01"))

        ReportCommand().parse(args("--from", "2026-12", "--to", "2027-01"))
    }

    @Test
    fun `a damaged data file is reported rather than ignored`() {
        Files.writeString(dataFile, "not json at all")

        val failure = assertThrows<UsageError> { ListCommand().parse(args()) }

        assertTrue(failure.message.orEmpty().contains("cannot read"))
    }
}
