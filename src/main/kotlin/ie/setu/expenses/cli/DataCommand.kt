package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.defaultLazy
import com.github.ajalt.clikt.parameters.options.option
import ie.setu.expenses.core.ExpenseBook
import ie.setu.expenses.storage.JsonExpenseStore
import java.nio.file.Path

/**
 * Base for the commands that read and write the expense book.
 *
 * `--data` is declared once here rather than in every sub-command, so the
 * override exists everywhere by construction instead of by remembering to add
 * it. The default is the per-user file; a test or a demonstration can point it
 * anywhere without touching the real one.
 */
abstract class DataCommand(
    name: String,
    internal val summary: String,
) : CliktCommand(name = name) {

    override fun help(context: Context): String = summary

    internal val dataFile: String by option(
        "--data",
        metavar = "PATH",
        help = "Where the expenses are kept (default: ~/.expenses/expenses.json).",
    ).defaultLazy { JsonExpenseStore.defaultFile().toString() }

    protected val store: JsonExpenseStore
        get() = JsonExpenseStore(Path.of(dataFile))

    /** Loads the book, turning a damaged or unreadable file into a usage error. */
    protected fun load(): ExpenseBook =
        store.load().getOrElse { failure ->
            throw UsageError("cannot read ${store.location}: ${failure.message}")
        }

    protected fun save(book: ExpenseBook) {
        store.save(book).onFailure { failure ->
            throw UsageError("cannot write ${store.location}: ${failure.message}")
        }
    }
}
