package ie.setu.expenses.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context

/**
 * Root command. Sub-commands (add, list, report, ...) are attached in [ie.setu.expenses.main].
 *
 * The root does nothing on its own: running `expenses` without a sub-command
 * prints usage rather than silently succeeding.
 */
class ExpensesCommand : CliktCommand(name = APP_NAME) {
    override fun help(context: Context): String =
        "Track expenses by category and report monthly totals."

    override fun run() = Unit
}

/** Prints the version of the build that is running, for the demonstration and for support. */
class VersionCommand : CliktCommand(name = "version") {
    override fun help(context: Context): String = "Print the application version."

    override fun run() {
        echo("$APP_NAME $APP_VERSION")
    }
}

const val APP_NAME: String = "expenses"
const val APP_VERSION: String = "1.0.0"
