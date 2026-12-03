package ie.setu.expenses.core

/**
 * A spending category.
 *
 * The name is normalised on construction: surrounding whitespace removed,
 * internal runs of whitespace collapsed, and case folded. Without that,
 * "Eating Out", "eating  out" and " eating out " would become three separate
 * categories in the monthly report, and the user would not understand why.
 */
@JvmInline
value class Category private constructor(val name: String) : Comparable<Category> {

    override fun compareTo(other: Category): Int = name.compareTo(other.name)

    override fun toString(): String = name

    companion object {
        /** Longest accepted name, in characters after normalisation. */
        const val MAX_LENGTH: Int = 40

        private val WHITESPACE = Regex("\\s+")

        /**
         * Validates and normalises [raw] into a category.
         *
         * Returns a failure rather than throwing: a category typed at the
         * command line is user input, and the caller decides how to report it.
         */
        fun parse(raw: String): Result<Category> {
            val normalised = raw.trim().replace(WHITESPACE, " ").lowercase()
            return when {
                normalised.isEmpty() ->
                    Result.failure(IllegalArgumentException("a category name must not be empty"))

                normalised.none { it.isLetter() } ->
                    Result.failure(
                        IllegalArgumentException("'$normalised' must contain at least one letter"),
                    )

                normalised.length > MAX_LENGTH ->
                    Result.failure(
                        IllegalArgumentException("'$normalised' is longer than $MAX_LENGTH characters"),
                    )

                else -> Result.success(Category(normalised))
            }
        }
    }
}
