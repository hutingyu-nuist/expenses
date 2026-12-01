package ie.setu.expenses.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class MoneyTest {

    @ParameterizedTest
    @CsvSource(
        "12.34, 1234",
        "12, 1200",
        "0.5, 50",
        "0.05, 5",
        "0.00, 0",
        "+3.00, 300",
        "-4.20, -420",
        "999999999999999.99, 99999999999999999",
    )
    fun `parses decimal text into minor units`(text: String, expectedMinorUnits: Long) {
        val money = Money.parse(text).getOrThrow()

        assertEquals(expectedMinorUnits, money.minorUnits)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "  ", "abc", "1.234", "1,000", "12.", ".5", "--3", "1e5"])
    fun `rejects input that is not an amount`(text: String) {
        val result = Money.parse(text)

        assertEquals(true, result.isFailure, "expected '$text' to be rejected")
    }

    @Test
    fun `ignores surrounding whitespace`() {
        assertEquals(710, Money.parse("  7.10  ").getOrThrow().minorUnits)
    }

    @Test
    fun `addition is exact where decimal floating point is not`() {
        val tenPence = Money.parse("0.10").getOrThrow()
        val twentyPence = Money.parse("0.20").getOrThrow()

        assertEquals("0.30", (tenPence + twentyPence).toString())
    }

    @Test
    fun `subtraction can produce a negative amount`() {
        val result = Money.parse("5.00").getOrThrow() - Money.parse("12.50").getOrThrow()

        assertEquals("-7.50", result.toString())
        assertEquals(-750, result.minorUnits)
    }

    @ParameterizedTest
    @CsvSource(
        "0, 0.00",
        "5, 0.05",
        "50, 0.50",
        "1234, 12.34",
        "-750, -7.50",
    )
    fun `formats minor units with two decimal places`(minorUnits: Long, expected: String) {
        assertEquals(expected, Money.ofMinorUnits(minorUnits).toString())
    }

    @Test
    fun `compares by value`() {
        val small = Money.ofMinorUnits(100)
        val large = Money.ofMinorUnits(250)

        assertEquals(true, small < large)
        assertEquals(0, Money.ofMinorUnits(100).compareTo(Money.ofMinorUnits(100)))
    }

    @Test
    fun `addition that overflows fails rather than wrapping silently`() {
        val nearMaximum = Money.ofMinorUnits(Long.MAX_VALUE)

        assertThrows<ArithmeticException> { nearMaximum + Money.ofMinorUnits(1) }
    }
}
