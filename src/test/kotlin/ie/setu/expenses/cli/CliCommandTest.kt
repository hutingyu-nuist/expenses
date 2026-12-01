package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.parse
import ie.setu.expenses.core.Category
import ie.setu.expenses.core.ExpenseBook
import ie.setu.expenses.core.Money
import ie.setu.expenses.storage.JsonExpenseStore
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.PrintStream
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

    @Test
    fun `version prints the name and the version`() {
        val text = outputOf { VersionCommand().parse(emptyArray()) }

        assertTrue(text.contains("expenses 1.0.0"))
    }

    @Test
    fun `list prints the total of what it selected`() {
        AddCommand().parse(args("1.50", "-c", "gym", "-d", "2026-12-01"))

        val text = outputOf { ListCommand().parse(args()) }

        assertTrue(text.contains("total 1.50"), text)
    }

    @Test
    fun `list says so when nothing matches`() {
        val text = outputOf { ListCommand().parse(args("--month", "2026-03")) }

        assertTrue(text.contains("no expenses matched"), text)
    }

    @Test
    fun `report on an empty book says there is nothing`() {
        val text = outputOf { ReportCommand().parse(args()) }

        assertTrue(text.contains("no expenses recorded"), text)
    }

    @Test
    fun `report names the month when that month is empty`() {
        val text = outputOf { ReportCommand().parse(args("--month", "2026-03")) }

        assertTrue(text.contains("no expenses recorded in 2026-03"), text)
    }

    @Test
    fun `report shows the breakdown with shares`() {
        AddCommand().parse(args("3.00", "-c", "transport", "-d", "2026-12-01"))
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-12-02"))

        val text = outputOf { ReportCommand().parse(args("--month", "2026-12")) }

        assertTrue(text.contains("total 4.00"), text)
        assertTrue(text.contains("transport"), text)
        assertTrue(text.contains("75.0%"), text)
    }

    @Test
    fun `report with a top limit keeps only the largest categories`() {
        AddCommand().parse(args("10.00", "-c", "transport", "-d", "2026-12-01"))
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-12-02"))

        val text = outputOf { ReportCommand().parse(args("--month", "2026-12", "--top", "1")) }

        assertTrue(text.contains("transport"), text)
        assertFalse(text.contains("gym"), text)
    }

    @Test
    fun `report with only a start month runs to the latest month`() {
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-11-15"))
        AddCommand().parse(args("2.00", "-c", "gym", "-d", "2026-12-15"))

        val text = outputOf { ReportCommand().parse(args("--from", "2026-12")) }

        assertTrue(text.contains("2026-12"), text)
        assertFalse(text.contains("2026-11"), text)
    }

    @Test
    fun `report with only an end month starts from the earliest month`() {
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-01-15"))
        AddCommand().parse(args("2.00", "-c", "gym", "-d", "2026-12-15"))

        val text = outputOf { ReportCommand().parse(args("--to", "2026-06")) }

        assertTrue(text.contains("2026-01"), text)
        assertFalse(text.contains("2026-12"), text)
    }

    @Test
    fun `report says when a range contains no expenses`() {
        AddCommand().parse(args("1.00", "-c", "gym", "-d", "2026-12-01"))

        val text = outputOf { ReportCommand().parse(args("--from", "2027-01")) }

        assertTrue(text.contains("no expenses between"), text)
    }

    @Test
    fun `add warns when the category is a near miss for an existing one`() {
        AddCommand().parse(args("1.00", "-c", "groceries"))

        val warnings = errorOutputOf { AddCommand().parse(args("2.00", "-c", "grocery")) }

        assertTrue(warnings.contains("closest existing category is 'groceries'"), warnings)
    }

    private fun outputOf(block: () -> Unit): String = capture(System.out, block) { System.setOut(it) }

    private fun errorOutputOf(block: () -> Unit): String = capture(System.err, block) { System.setErr(it) }

    private inline fun capture(
        original: PrintStream,
        block: () -> Unit,
        install: (PrintStream) -> Unit,
    ): String {
        val buffer = ByteArrayOutputStream()
        install(PrintStream(buffer, true, Charsets.UTF_8))
        try {
            block()
        } finally {
            install(original)
        }
        return buffer.toString(Charsets.UTF_8)
    }
}
