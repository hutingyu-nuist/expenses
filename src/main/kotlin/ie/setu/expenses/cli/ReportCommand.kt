package ie.setu.expenses.cli

import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import ie.setu.expenses.core.ExpenseBook
import ie.setu.expenses.core.Money
import ie.setu.expenses.core.MonthlyReport
import ie.setu.expenses.core.TopCategories
import java.time.YearMonth

/**
 * Reports spending: one month, a range of months, or every month on record.
 *
 * `--top N` uses the bounded heap rather than printing every category; the
 * command exists to answer "where did the money go", and three lines answer it
 * better than thirty.
 */
class ReportCommand : DataCommand("report", "Monthly totals and the per-category breakdown.") {

    internal val monthText: String? by option("-m", "--month", help = "One month, as YYYY-MM.")

    internal val fromText: String? by option("--from", help = "First month of a range, as YYYY-MM.")

    internal val toText: String? by option("--to", help = "Last month of a range, as YYYY-MM.")

    internal val top: Int? by option("-t", "--top", help = "Show only the N largest categories.")
        .int()

    override fun run() {
        val book = load()
        val month = monthText?.let(::parseMonthOrFail)
        when {
            month != null -> printMonth(book, month)
            fromText != null || toText != null -> printRange(book)
            else -> printEveryMonth(book)
        }
    }

    private fun printMonth(book: ExpenseBook, month: YearMonth) {
        val report = MonthlyReport.of(book, month)
        if (report.total == Money.ZERO) {
            echo("no expenses recorded in $month")
            return
        }
        echo("$month  total ${report.total}")
        val limit = top
        val shares = if (limit == null) {
            report.categories
        } else {
            val kept = TopCategories.of(book.totalsByCategory(book.inMonth(month)), limit)
                .map { it.category }
                .toSet()
            report.categories.filter { it.category in kept }
        }
        shares.forEach { share ->
            echo("  ${share.category.name.padEnd(CATEGORY_WIDTH)}  ${share.amount}  ${share.percentage()}")
        }
    }

    /**
     * A range with only one end given runs to the other end of what exists:
     * `--from 2026-01` means "from January onwards", not "January only".
     */
    private fun printRange(book: ExpenseBook) {
        val everyMonth = book.monthlyTotals()
        if (everyMonth.isEmpty()) {
            echo("no expenses recorded")
            return
        }
        val from = fromText?.let(::parseMonthOrFail) ?: everyMonth.firstKey()
        val to = toText?.let(::parseMonthOrFail) ?: everyMonth.lastKey()
        val totals: Map<YearMonth, Money> = if (from.isAfter(to)) {
            emptyMap()
        } else {
            everyMonth.subMap(from, true, to, true)
        }
        if (totals.isEmpty()) {
            echo("no expenses between $from and $to")
            return
        }
        totals.forEach { (month, total) -> echo("$month  $total") }
        echo("total  ${book.total(book.between(from.atDay(1), to.atEndOfMonth()))}")
    }

    private fun printEveryMonth(book: ExpenseBook) {
        val totals = book.monthlyTotals()
        if (totals.isEmpty()) {
            echo("no expenses recorded")
            return
        }
        totals.forEach { (month, total) -> echo("$month  $total") }
        echo("total  ${book.total()}")
    }
}
