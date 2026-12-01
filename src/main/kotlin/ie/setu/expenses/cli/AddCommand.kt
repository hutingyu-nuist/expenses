package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.defaultLazy
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import ie.setu.expenses.core.Category
import ie.setu.expenses.core.CategoryTrie
import ie.setu.expenses.core.ExpenseBook
import ie.setu.expenses.core.Money
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Records one expense: `expenses add 12.34 --category groceries`. */
class AddCommand : DataCommand("add", "Record an expense.") {

    internal val amountText: String by argument("amount", help = "Amount, for example 12.34.")

    internal val categoryText: String by option("-c", "--category", help = "Spending category.")
        .required()

    internal val dateText: String by option("-d", "--date", help = "Date in ISO form; default today.")
        .defaultLazy { LocalDate.now().toString() }

    internal val note: String? by option("-n", "--note", help = "Free-text note.")

    override fun run() {
        val amount = Money.parse(amountText).getOrElse {
            throw UsageError("'$amountText' is not an amount; expected a value such as 12.34")
        }
        val category = Category.parse(categoryText).getOrElse {
            throw UsageError(it.message ?: "invalid category")
        }
        val book = load()
        remindAboutSimilarCategory(book, category)
        val expense = book.record(amount, category, parseDate(dateText), note)
        save(book)
        echo("recorded ${formatExpense(expense)}")
    }

    private fun parseDate(text: String): LocalDate = try {
        LocalDate.parse(text)
    } catch (_: DateTimeParseException) {
        throw UsageError("'$text' is not a date; expected YYYY-MM-DD")
    }

    /**
     * Points out a near-miss instead of silently creating a second category.
     *
     * A warning rather than a refusal: the user may genuinely want the new
     * category, and the tool should not decide that for them.
     */
    private fun remindAboutSimilarCategory(book: ExpenseBook, category: Category) {
        val known = book.all().map { it.category }.toSet()
        if (category in known || known.isEmpty()) return
        val closest = CategoryTrie().apply { insertAll(known) }.suggestions(category.name).firstOrNull()
        if (closest != null) {
            echo("note: '$category' is new; the closest existing category is '$closest'", err = true)
        }
    }
}
