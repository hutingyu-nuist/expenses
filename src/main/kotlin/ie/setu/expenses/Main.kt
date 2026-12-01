package ie.setu.expenses

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import ie.setu.expenses.cli.ExpensesCommand
import ie.setu.expenses.cli.VersionCommand

fun main(args: Array<String>) {
    ExpensesCommand().subcommands(VersionCommand()).main(args)
}
