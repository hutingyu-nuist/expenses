package ie.setu.expenses.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class TopCategoriesTest {

    private val groceries = Category.parse("groceries").getOrThrow()
    private val transport = Category.parse("transport").getOrThrow()
    private val gym = Category.parse("gym").getOrThrow()
    private val travel = Category.parse("travel").getOrThrow()

    private fun totals(vararg entries: Pair<Category, Long>): Map<Category, Money> =
        entries.associate { (category, amount) -> category to Money.ofMinorUnits(amount) }

    @Test
    fun `returns the largest categories, largest first`() {
        val all = totals(groceries to 100, transport to 900, gym to 500)

        val top = TopCategories.of(all, 2)

        assertEquals(listOf(transport, gym), top.map { it.category })
    }

    @Test
    fun `returns fewer than the limit when there are fewer categories`() {
        val all = totals(groceries to 100)

        assertEquals(1, TopCategories.of(all, 5).size)
    }

    @Test
    fun `breaks ties by name so the ranking is stable`() {
        val all = totals(travel to 500, gym to 500)

        assertEquals(listOf(gym, travel), TopCategories.of(all, 2).map { it.category })
    }

    @Test
    fun `breaks a tie at the boundary in favour of the alphabetically first`() {
        val all = totals(travel to 500, gym to 500, transport to 900)

        val top = TopCategories.of(all, 2)

        assertEquals(listOf(transport, gym), top.map { it.category })
    }

    @Test
    fun `keeps the amounts with the categories`() {
        val all = totals(transport to 900)

        assertEquals(Money.ofMinorUnits(900), TopCategories.of(all, 1).single().amount)
    }

    @Test
    fun `returns nothing for an empty map`() {
        assertTrue(TopCategories.of(emptyMap(), 3).isEmpty())
    }

    @Test
    fun `rejects a non-positive limit`() {
        assertThrows<IllegalArgumentException> { TopCategories.of(emptyMap(), 0) }
    }
}
