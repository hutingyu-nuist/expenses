package ie.setu.expenses.core

/**
 * A monetary amount held as a whole number of minor units (pence, cents).
 *
 * Binary floating point cannot represent a value such as `0.10` exactly, so
 * every sum of such values accumulates error. Keeping the amount as an integer
 * makes addition and comparison exact, and confines the conversion to and from
 * decimal text to a single, tested place.
 */
@JvmInline
value class Money private constructor(val minorUnits: Long) : Comparable<Money> {

    operator fun plus(other: Money): Money = Money(Math.addExact(minorUnits, other.minorUnits))

    operator fun minus(other: Money): Money = Money(Math.subtractExact(minorUnits, other.minorUnits))

    override fun compareTo(other: Money): Int = minorUnits.compareTo(other.minorUnits)

    /** Renders the amount with exactly [SCALE] decimal places, for example `-12.05`. */
    override fun toString(): String {
        val sign = if (minorUnits < 0) "-" else ""
        val magnitude = if (minorUnits < 0) -minorUnits else minorUnits
        val whole = magnitude / SCALE
        val fraction = magnitude % SCALE
        return "$sign$whole.${fraction.toString().padStart(2, '0')}"
    }

    companion object {
        /** Number of minor units in one major unit. */
        const val SCALE: Long = 100

        val ZERO: Money = Money(0)

        fun ofMinorUnits(minorUnits: Long): Money = Money(minorUnits)

        /**
         * Parses a decimal amount such as `12`, `12.5` or `-12.50`.
         *
         * Rejects anything that would lose precision: more than two decimal
         * places, thousands separators, and empty or non-numeric input.
         */
        fun parse(text: String): Result<Money> {
            val match = AMOUNT.matchEntire(text.trim())
                ?: return Result.failure(
                    IllegalArgumentException("'$text' is not an amount; expected a value such as 12.34"),
                )
            val (sign, wholeDigits, fractionDigits) = match.destructured
            val magnitude = wholeDigits.toLong() * SCALE + fractionDigits.padEnd(2, '0').toLong()
            return Result.success(Money(if (sign == "-") -magnitude else magnitude))
        }

        private val AMOUNT = Regex("""^([+-]?)(\d{1,15})(?:\.(\d{1,2}))?$""")
    }
}
