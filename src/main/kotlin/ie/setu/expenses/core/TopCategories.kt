package ie.setu.expenses.core

import java.util.PriorityQueue

/** A category and how much was spent in it. */
data class CategoryTotal(
    val category: Category,
    val amount: Money,
)

/**
 * Selects the largest categories without sorting the whole set.
 *
 * A bounded min-heap of size `limit` walks the totals once, keeping the largest
 * entries and discarding the smallest whenever it overflows. Ranking every
 * category would be O(n log n); this is O(n log k), and for a report that shows
 * "your top three" the difference is work the user never asked for.
 *
 * Ties are broken by name, ascending, so the same data always produces the same
 * report - a ranking that reshuffles between runs looks like a defect.
 */
object TopCategories {

    /** The [limit] largest categories in [totals], largest first. */
    fun of(totals: Map<Category, Money>, limit: Int): List<CategoryTotal> {
        require(limit > 0) { "limit must be positive" }
        val smallestFirst = compareBy<Map.Entry<Category, Money>> { it.value }
            .thenByDescending { it.key }
        val heap = PriorityQueue(smallestFirst)
        for (entry in totals.entries) {
            heap.add(entry)
            if (heap.size > limit) heap.poll()
        }
        return heap
            .sortedWith(compareByDescending<Map.Entry<Category, Money>> { it.value }.thenBy { it.key })
            .map { CategoryTotal(it.key, it.value) }
    }
}
