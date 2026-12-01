package ie.setu.expenses.core

import java.time.LocalDate
import java.time.YearMonth
import java.util.NavigableMap
import java.util.SortedMap
import java.util.TreeMap

/**
 * The set of recorded expenses and the questions asked of it.
 *
 * The book owns identifier allocation and keeps the expenses unique by id.
 * Aggregation lives here rather than in the command line so that the report
 * can be tested without a terminal, and so that "total for a month" has one
 * definition rather than one per caller.
 */
class ExpenseBook(
    initialExpenses: List<Expense> = emptyList(),
    initialNextId: Long = 1,
) {
    private val expenses: MutableList<Expense> = initialExpenses.toMutableList()
    private var nextId: Long = initialNextId

    /** Identifier the next recorded expense will receive. */
    val upcomingId: Long
        get() = nextId

    fun record(amount: Money, category: Category, date: LocalDate, note: String? = null): Expense {
        val expense = Expense(nextId, amount, category, date, note)
        nextId++
        expenses.add(expense)
        return expense
    }

    /** Removes the expense with [id]; returns false when no such expense exists. */
    fun delete(id: Long): Boolean = expenses.removeIf { it.id == id }

    fun all(): List<Expense> = expenses.toList()

    fun find(id: Long): Expense? = expenses.firstOrNull { it.id == id }

    fun inMonth(month: YearMonth): List<Expense> =
        expenses.filter { YearMonth.from(it.date) == month }

    fun between(from: LocalDate, to: LocalDate): List<Expense> =
        expenses.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }

    /** Sum of [selection], zero when it is empty. */
    fun total(selection: List<Expense> = all()): Money =
        selection.fold(Money.ZERO) { running, expense -> running + expense.amount }

    /**
     * Totals per category, largest first.
     *
     * A map that iterates in a defined order is worth the few lines: a report
     * whose category order changes between runs looks broken even when the
     * numbers are right.
     */
    fun totalsByCategory(selection: List<Expense> = all()): Map<Category, Money> {
        val totals = HashMap<Category, Money>()
        for (expense in selection) {
            totals[expense.category] = (totals[expense.category] ?: Money.ZERO) + expense.amount
        }
        return totals.entries
            .sortedWith(compareByDescending<Map.Entry<Category, Money>> { it.value }.thenBy { it.key })
            .associate { it.key to it.value }
    }

    /**
     * Totals per calendar month.
     *
     * A [TreeMap] keeps the months in chronological order and answers a range
     * query (`--from`/`--to`) without a full sort, which a plain map would
     * require on every report.
     */
    fun monthlyTotals(): NavigableMap<YearMonth, Money> {
        val totals = TreeMap<YearMonth, Money>()
        for (expense in expenses) {
            val month = YearMonth.from(expense.date)
            totals[month] = (totals[month] ?: Money.ZERO) + expense.amount
        }
        return totals
    }

    /**
     * Totals for the months in [from]..[to], inclusive.
     *
     * The TreeMap is what makes this a range lookup rather than a filter: the
     * months are already ordered, so the sub-map is a boundary search, not a
     * scan of every month ever recorded.
     */
    fun monthlyTotals(from: YearMonth, to: YearMonth): SortedMap<YearMonth, Money> {
        require(!from.isAfter(to)) { "the range must start on or before it ends" }
        return monthlyTotals().subMap(from, true, to, true)
    }
}
