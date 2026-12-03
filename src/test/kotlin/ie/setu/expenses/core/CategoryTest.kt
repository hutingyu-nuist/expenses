package ie.setu.expenses.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class CategoryTest {

    @Test
    fun `normalises case and surrounding whitespace`() {
        val category = Category.parse("  Eating Out  ").getOrThrow()

        assertEquals("eating out", category.name)
    }

    @Test
    fun `collapses internal whitespace so one category cannot become two`() {
        val first = Category.parse("eating   out").getOrThrow()
        val second = Category.parse("Eating Out").getOrThrow()

        assertEquals(first, second)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   ", "\t\n"])
    fun `rejects blank names`(raw: String) {
        val result = Category.parse(raw)

        assertEquals(true, result.isFailure)
    }

    @Test
    fun `rejects a name with no letters`() {
        assertEquals(true, Category.parse("123").isFailure)
    }

    @Test
    fun `rejects names longer than the limit`() {
        val tooLong = "a".repeat(Category.MAX_LENGTH + 1)

        assertEquals(true, Category.parse(tooLong).isFailure)
    }

    @Test
    fun `accepts a name at exactly the limit`() {
        val atLimit = "a".repeat(Category.MAX_LENGTH)

        assertEquals(Category.MAX_LENGTH, Category.parse(atLimit).getOrThrow().name.length)
    }

    @Test
    fun `orders alphabetically`() {
        val food = Category.parse("food").getOrThrow()
        val travel = Category.parse("travel").getOrThrow()

        assertEquals(true, food < travel)
    }
}
