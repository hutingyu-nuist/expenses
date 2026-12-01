package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.options.option
import ie.setu.expenses.core.Category
import java.time.YearMonth

/** Lists expenses, optionally narrowed to a month or a category. */
class ListCommand : DataCommand("list", "List recorded expenses.") {

    internal val monthText: String? by option("-m", "--month", help = "Only this month, as YYYY-MM.")

    internal val categoryText: String? by option("-c", "--category", help = "Only this category.")

    override fun run() {
        val book = load()
        val month = monthText?.let(::parseMonthOrFail)
        val category = categoryText?.let {
            Category.parse(it).getOrElse { failure -> throw UsageError(failure.message ?: "invalid category") }
        }
        val selection = book.all()
            .filter { month == null || YearMonth.from(it.date) == month }
            .filter { category == null || it.category == category }
            .sortedBy { it.date }

        if (selection.isEmpty()) {
            echo("no expenses matched")
            return
        }
        selection.forEach { echo(formatExpense(it)) }
        echo("${selection.size} expense(s), total ${book.total(selection)}")
    }
}
