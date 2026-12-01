package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.long

/** Removes one expense by its identifier. */
class DeleteCommand : DataCommand("delete", "Remove an expense by its identifier.") {

    internal val id: Long by argument("id", help = "Identifier shown by `list`.").long()

    override fun run() {
        val book = load()
        val target = book.find(id)
            ?: throw UsageError("no expense with id $id")
        book.delete(id)
        save(book)
        echo("deleted #${target.id}  ${target.date}  ${target.category}  ${target.amount}")
    }
}
