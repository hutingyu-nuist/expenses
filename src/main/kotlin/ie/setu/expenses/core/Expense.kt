package ie.setu.expenses.core

import java.time.LocalDate

/**
 * One recorded expense.
 *
 * Immutable, and validated at construction: an expense of zero or a negative
 * amount is not an expense, and letting one exist would corrupt every total
 * that reads it. The identifier is assigned by [ExpenseBook] rather than by the
 * caller, so two expenses cannot claim the same one.
 */
data class Expense(
    val id: Long,
    val amount: Money,
    val category: Category,
    val date: LocalDate,
    val note: String? = null,
) {
    init {
        require(amount > Money.ZERO) { "an expense must have a positive amount" }
        require(note == null || note.length <= MAX_NOTE_LENGTH) {
            "a note is limited to $MAX_NOTE_LENGTH characters"
        }
    }

    companion object {
        /** Longest accepted note, in characters. */
        const val MAX_NOTE_LENGTH: Int = 120
    }
}
