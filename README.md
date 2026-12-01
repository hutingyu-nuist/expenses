# expenses

A command-line expense tracker: record expenses against categories and read
back monthly totals. Written in Kotlin, built with Gradle, and assessed as
Assignment 1 of Software Development Tools.

> **Status:** week 6 — submitted. The domain, the persistence layer and the
> command set are implemented and covered by tests; the build, test and
> analysis pipeline runs on every pull request. Week 5 is the test and analysis
> milestone, and sections are marked *planned* only where that is still true.

## Requirements

- JDK 17 (the build pins the toolchain, so a different JDK fails loudly
  rather than producing a subtly different build)
- No Gradle installation is needed: the wrapper is committed

## Build

```bash
./gradlew build
```

That resolves the locked dependency versions, compiles, runs the tests, writes
the coverage report, runs static analysis, and verifies the coverage gate.
A clean clone needs nothing else.

Windows: `gradlew.bat build`.

## Run

```bash
./gradlew run --args="version"       # one sub-command
./gradlew run --args="--help"        # usage
```

Or install a launcher script and run the application without Gradle:

```bash
./gradlew installDist
./build/install/expenses/bin/expenses --help
```

Or a single runnable jar, which is the artefact used in the demonstration:

```bash
./gradlew fatJar
java -jar build/libs/expenses-1.0.0-all.jar --help
```

## Commands

| Command               | Purpose                                                   |
| --------------------- | --------------------------------------------------------- |
| `add <amount>`        | Record an expense; `-c` category, `-d` date, `-n` note      |
| `list`                | List expenses; `-m` month, `-c` category                    |
| `report`              | Monthly totals; `-m` month, `--from`/`--to` range, `-t N`   |
| `delete <id>`         | Remove an expense by identifier                            |
| `version`             | Print the application version                              |

Every command that touches data accepts `--data PATH`, which overrides the
default `~/.expenses/expenses.json`. That is what the tests and a demonstration
use, so neither has to touch the real book.

Examples:

```bash
expenses add 12.34 -c Groceries -d 2026-12-01 -n "weekly shop"
expenses list --month 2026-12
expenses report --month 2026-12 --top 3
expenses delete 2
```

A failure exits with status 1 and one sentence, for example:

```
Error: 'abc' is not an amount; expected a value such as 12.34
```

`add` also warns when the category typed is a near miss for one already in use,
using the trie described below. It warns rather than refuses: creating the new
category is the user's decision.

## Project structure

```
src/main/kotlin/ie/setu/expenses/
  Main.kt              entry point; wires the sub-commands to the root command
  cli/                 command line: parsing, validation, output
  core/                domain types and rules; no I/O
  storage/             JSON persistence and the mapping to and from the file
src/test/kotlin/       tests mirroring the package structure
gradle/libs.versions.toml  every dependency version, in one place
gradle.lockfile            every resolved transitive version, pinned
config/detekt/detekt.yml   static analysis decisions and their reasons
docs/                      branching model, project record, analysis policy
```

## Architecture

Three packages, with one rule between them: `core` imports nothing from `cli`
or `storage`. That is what lets the domain be tested without a terminal, a file
or a working directory.

- `core` holds `Money` (minor units, never floating point), `Category`
  (normalised on construction), `Expense` (immutable, validated), `ExpenseBook`
  (identifier allocation and aggregation), `MonthlyReport` and `TopCategories`.
- `storage` holds `JsonExpenseStore` and its own record types. The domain is
  not annotated for serialisation: the file holds minor units and ISO dates,
  the domain holds `Money` and `LocalDate`, and the mapping between them is the
  one place to review when the format changes.
- `cli` translates arguments into domain calls and domain results into output.
  `DataCommand` declares `--data` once for all of them.

### Where the data structures earn their place

| Structure    | Used for                          | Without it                                        |
| ------------ | --------------------------------- | ------------------------------------------------- |
| Trie         | category completion and correction | a scan of every category per keystroke           |
| `TreeMap`    | monthly totals and range queries   | a full sort of every month on every report        |
| Min-heap     | `report --top N`                   | a full ranking to show three numbers              |

## Testing

```bash
./gradlew test              # tests only
./gradlew jacocoTestReport  # HTML coverage report
```

The report is written to `build/reports/jacoco/test/html/index.html`.

Current state: 106 tests across the domain, the storage layer and the command
surface, at 95% line coverage. The coverage gate in `check` fails the build
below 80%, so a change that adds code without tests cannot be merged quietly.
`MainKt` is excluded from the measurement, and the exclusion carries its reason
next to it in the build file rather than in a conversation.

## Static analysis

```bash
./gradlew detekt
```

Reports: `build/reports/detekt/detekt.html`.

`check` fails on any finding, so a green build is the evidence that the
analysis is clean at submission. Suppressions are recorded with their reasons
in [docs/static-analysis.md](docs/static-analysis.md); a suppression without a
stated reason is treated as a defect.

So far the analyser has raised five findings during development -
`ReturnCount`, `UseCheckOrError`, `TooManyFunctions` and `MaxLineLength` twice -
and all five were fixed in the code rather than silenced. The single recorded
override is a line length of 120, chosen so that the formatter and the analyser
agree.

## Dependency management

- Every version is declared once, in `gradle/libs.versions.toml`.
- `gradle.lockfile` pins every transitive dependency to the exact version that
  was tested. To change a version deliberately:

  ```bash
  ./gradlew dependencies --write-locks   # after editing the catalogue
  ```

- The Gradle distribution itself is pinned by `distributionSha256Sum` in
  `gradle/wrapper/gradle-wrapper.properties`.

## Workflow

The repository follows [docs/branching-model.md](docs/branching-model.md):
short-lived branches, a pull request each, `--no-ff` merges, and a commit
history that reads as a narrative. Decisions and their reasons are recorded in
[docs/project-record.md](docs/project-record.md) in the order the work was
done.

## Reflection: what the toolchain changed

Before this assignment I thought a build tool was the thing that turned source
code into a jar, and that tests were something to run at the end if there was
time. Three things changed in how I work.

The first is that "it builds on my machine" stopped being something I say. In
week 3 the build was green twice locally and failed the first time it ran on
GitHub. The cause was small: `gradlew` had been committed without the executable
bit, because Git for Windows does not track that bit and `chmod +x` in a
checkout therefore changes nothing. Only a different operating system exposed
it. I fixed the mode in the index with `git update-index --chmod=+x`, and
pinned the Gradle distribution by its published checksum so a substituted
download fails instead of running. Since then I treat the pipeline as the
definition of "it builds", not my laptop.

The second is that the analyser became part of writing rather than a check at
the end. Detekt stopped me five times, and each time I changed the code instead
of the configuration. The most useful was `TooManyFunctions` on `ExpenseBook`:
my first reaction was to raise the threshold, and the better answer was to see
that the class was carrying a helper that existed only to reach an API, and to
narrow the return type of `monthlyTotals()` to `NavigableMap` so the helper
disappeared. That is a design change I would not have made on my own at that
point in the work.

The third is about what tests are for. I used to write tests to prove that code
I had just written worked. In week 5, writing the tests for the report range,
one of them failed: `--from 2026-11` reported November and stopped, because a
single end of the range was treated as "that month only". The test was right
and the code was wrong, and fixing it changed what the option means. A test
that only confirmed what I had already decided would not have found it.

What I would do differently: I would cut the first branch in week 2 rather than
after the build baseline, because the workflow only became real when the first
pull request had to pass a check before it could be merged. Before that, the
branching model was a document rather than a constraint.

## Use of external material and assistance

- **Libraries**: Clikt 5.2.1 (command line parsing), kotlinx.serialization
  1.13.0 (JSON), JUnit 6.1.3 (tests), detekt 1.23.8 (static analysis),
  Gradle 9.9.3. All are cited here and version-pinned in
  `gradle/libs.versions.toml`.
- **Documentation consulted**: the Clikt guide (for the 5.x API, including that
  `parse` runs the command and that the testing module is not published for
  this version), the Gradle dependency-locking and wrapper documentation, the
  detekt rule documentation, and the GitHub rulesets documentation.
- **AI assistance**: an AI assistant was used throughout the assignment. It
  drafted the Gradle configuration, the domain types, the command classes and
  most of the tests, and drafted the first versions of this README and the
  project record. My part was the direction and the decisions: I chose the
  domain and the scope, made the choices recorded in `docs/project-record.md`
  (JSON rather than SQLite, a default data file with a `--data` override,
  deleting by identifier), followed each change as it was made and redirected
  it where I disagreed, and ran the build, the tests and the analysis after
  each change and read the output. Everything submitted has been run on this
  machine, and the demonstration will show it being run again.
