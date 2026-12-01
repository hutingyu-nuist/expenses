package ie.setu.expenses.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth

/**
 * One category's contribution to a report, with its share of the total.
 *
 * The share is held in basis points - hundredths of a percent - rather than as
 * a floating-point percentage. Money in this project never touches binary
 * floating point, and a report that is the sum of exact amounts should not
 * reintroduce the error in its own arithmetic. One basis point is 0.01%.
 */
data class CategoryShare(
    val category: Category,
    val amount: Money,
    val shareBasisPoints: Int,
) {
    /** The share as a percentage with one decimal place, for display. */
    fun percentage(): String {
        val whole = shareBasisPoints / BASIS_POINTS_PER_PERCENT
        val tenth = shareBasisPoints % BASIS_POINTS_PER_PERCENT / BASIS_POINTS_PER_TENTH
        return "$whole.$tenth%"
    }

    companion object {
        /** Basis points in one percent. */
        const val BASIS_POINTS_PER_PERCENT: Int = 100

        /** Basis points in one tenth of a percent. */
        const val BASIS_POINTS_PER_TENTH: Int = 10
    }
}

/**
 * Spending for one month: the total and the per-category breakdown.
 *
 * Built from an [ExpenseBook] rather than from a command, so the arithmetic
 * that decides what a month cost has a single definition and can be tested
 * without a terminal.
 */
data class MonthlyReport(
    val month: YearMonth,
    val total: Money,
    val categories: List<CategoryShare>,
) {
    companion object {
        /** Basis points in 100%, i.e. the shares of a complete total. */
        const val FULL_SHARE: Int = 10_000

        fun of(book: ExpenseBook, month: YearMonth): MonthlyReport {
            val selection = book.inMonth(month)
            val total = book.total(selection)
            val shares = book.totalsByCategory(selection).map { (category, amount) ->
                CategoryShare(category, amount, shareOf(amount, total))
            }
            return MonthlyReport(month, total, shares)
        }

        private fun shareOf(amount: Money, total: Money): Int {
            if (total == Money.ZERO) return 0
            return BigDecimal(amount.minorUnits)
                .multiply(BigDecimal(FULL_SHARE))
                .divide(BigDecimal(total.minorUnits), 0, RoundingMode.HALF_UP)
                .toInt()
        }
    }
}
