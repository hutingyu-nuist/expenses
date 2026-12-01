package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.UsageError
import ie.setu.expenses.core.Expense
import java.time.YearMonth
import java.time.format.DateTimeParseException

/** Width the category column is padded to in list and report output. */
internal const val CATEGORY_WIDTH = 16

/** Parses `YYYY-MM`, turning a bad value into a usage error rather than a stack trace. */
internal fun parseMonthOrFail(text: String): YearMonth = try {
    YearMonth.parse(text)
} catch (_: DateTimeParseException) {
    throw UsageError("'$text' is not a month; expected a value such as 2026-12")
}

/** One line of list output: identifier, date, category, amount, and the note when present. */
internal fun formatExpense(expense: Expense): String {
    val note = expense.note?.let { "  $it" }.orEmpty()
    return "#${expense.id}  ${expense.date}  ${expense.category.name.padEnd(CATEGORY_WIDTH)}  ${expense.amount}$note"
}
