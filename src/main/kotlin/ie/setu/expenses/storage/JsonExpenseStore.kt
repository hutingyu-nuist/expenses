package ie.setu.expenses.storage

import ie.setu.expenses.core.Category
import ie.setu.expenses.core.Expense
import ie.setu.expenses.core.ExpenseBook
import ie.setu.expenses.core.Money
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDate

/**
 * Reads and writes the expense book as a single JSON document.
 *
 * JSON rather than a database because the dataset is a few hundred rows read
 * once per command; SQLite would add a dependency, a schema to migrate and an
 * engine to explain, and buy no query the in-memory book does not answer. The
 * document carries a `version`, so a future format change can be detected
 * instead of silently misread.
 *
 * Writes go to a temporary file in the same directory and are then moved into
 * place. A crash halfway through then leaves the previous file intact rather
 * than a half-written one, which is the difference between losing a command and
 * losing every record.
 */
class JsonExpenseStore(private val file: Path = defaultFile()) {

    val location: Path
        get() = file

    fun load(): Result<ExpenseBook> = runCatching {
        if (Files.notExists(file)) return@runCatching ExpenseBook()
        val text = Files.readString(file)
        if (text.isBlank()) return@runCatching ExpenseBook()
        val document = JSON.decodeFromString<ExpenseFile>(text)
        require(document.version == FORMAT_VERSION) {
            "unsupported data format version ${document.version}, expected $FORMAT_VERSION"
        }
        ExpenseBook(document.expenses.map(ExpenseRecord::toExpense), document.nextId)
    }

    fun save(book: ExpenseBook): Result<Unit> = runCatching {
        val document = ExpenseFile(
            version = FORMAT_VERSION,
            nextId = book.upcomingId,
            expenses = book.all().map(ExpenseRecord::from),
        )
        writeAtomically(JSON.encodeToString(document))
    }

    private fun writeAtomically(text: String) {
        val directory = file.toAbsolutePath().parent
        check(directory != null) { "$file has no parent directory" }
        Files.createDirectories(directory)
        val temporary = Files.createTempFile(directory, "expenses-", ".json.tmp")
        try {
            Files.writeString(temporary, text)
            moveIntoPlace(temporary)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun moveIntoPlace(temporary: Path) {
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: AtomicMoveNotSupportedException) {
            // Some filesystems cannot rename atomically; a plain replace is still
            // better than writing straight into the target.
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        /** Current format version, written into every saved document. */
        const val FORMAT_VERSION: Int = 1

        private const val DIRECTORY_NAME = ".expenses"
        private const val FILE_NAME = "expenses.json"

        /** `~/.expenses/expenses.json`; the CLI may override it with `--data`. */
        fun defaultFile(): Path = Path.of(System.getProperty("user.home"), DIRECTORY_NAME, FILE_NAME)

        private val JSON = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }
    }
}

@Serializable
internal data class ExpenseFile(
    val version: Int,
    val nextId: Long,
    val expenses: List<ExpenseRecord>,
)

/**
 * Storage shape of one expense, deliberately separate from [Expense].
 *
 * The domain type holds a [Money] and a [LocalDate]; the file holds a number of
 * minor units and an ISO date string. Keeping the two apart means a change to
 * the storage format cannot quietly change the domain, and the mapping is a
 * single place to review.
 */
@Serializable
internal data class ExpenseRecord(
    val id: Long,
    val amountMinorUnits: Long,
    val category: String,
    val date: String,
    val note: String? = null,
) {
    fun toExpense(): Expense = Expense(
        id = id,
        amount = Money.ofMinorUnits(amountMinorUnits),
        category = Category.parse(category).getOrThrow(),
        date = LocalDate.parse(date),
        note = note,
    )

    companion object {
        fun from(expense: Expense): ExpenseRecord = ExpenseRecord(
            id = expense.id,
            amountMinorUnits = expense.amount.minorUnits,
            category = expense.category.name,
            date = expense.date.toString(),
            note = expense.note,
        )
    }
}
