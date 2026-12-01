package ie.setu.expenses

import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import ie.setu.expenses.cli.AddCommand
import ie.setu.expenses.cli.DeleteCommand
import ie.setu.expenses.cli.ExpensesCommand
import ie.setu.expenses.cli.ListCommand
import ie.setu.expenses.cli.ReportCommand
import ie.setu.expenses.cli.VersionCommand

fun main(args: Array<String>) {
    ExpensesCommand()
        .subcommands(
            AddCommand(),
            ListCommand(),
            ReportCommand(),
            DeleteCommand(),
            VersionCommand(),
        )
        .main(args)
}
