# Software Development Tools: Assignment 1

## Individual project report

**Name:** Hu Tingyu\
**Student number:** 202583930007\
**Repository:** https://github.com/hutingyu-nuist/expenses\
**Release:** tag `v1.0.0` — https://github.com/hutingyu-nuist/expenses/releases/tag/v1.0.0

---

## 1. What was built

An expense tracker that runs entirely from the command line. There are five
commands: `add` records an expense against a category, `list` shows what has
been recorded, `report` shows a monthly total with the share taken by each
category, `delete` removes an expense by its identifier, and `version` prints
the build that is running.

The data lives in one JSON file, by default `~/.expenses/expenses.json`, and
every command that touches data accepts `--data PATH` to point somewhere else,
which is what the tests and the demonstration use.

The scope was kept deliberately small. The assessment is about the toolchain
around the code, and every extra feature would have taken time from the tests
and the analysis that carry forty per cent of the marks between them.

## 2. Environment

| Item | Version |
| --- | --- |
| Operating system | Windows 10 (build 26200) |
| JDK | 17 (Oracle, 17+35-LTS) |
| Build system | Gradle 9.9.3, through the committed wrapper |
| Language | Kotlin 2.4.21 |
| Libraries | Clikt 5.2.1, kotlinx.serialization 1.13.0 |
| Test framework | JUnit 6.1.3 |
| Static analysis | detekt 1.23.8 |
| Source control | Git 2.45, GitHub |

## 3. Repository and workflow

`main` is the only long-lived branch and it is protected. A direct push is
refused by the repository ruleset, and the `build` check must pass before the
merge button becomes available. Every change therefore arrives through a
short-lived branch and a pull request.

The branching model is written down in `docs/branching-model.md` before the
first branch was cut. It chooses GitHub Flow over Git Flow: a permanent
integration branch exists to separate a stabilisation period from feature work,
which pays off when several people release on a schedule, and here there is one
developer and one deliverable.

Branches are merged with `--no-ff`, so each one is visible in the history as a
branch that was merged rather than a set of commits that appeared. The history
reads as a sequence of decisions. The table below lists the pull requests that
changed the deliverable. The pull requests that only correct the numbers in
this document come after it and are visible in the repository graph, which is
the authority on how many there are:

| Pull request | Branch | What it added |
| --- | --- | --- |
| #1 | `feat/expense-model` | `Category`, normalised on construction, and a trie for completion |
| #2 | `feat/persistence` | `Expense`, `ExpenseBook`, and atomic JSON persistence |
| #3 | `feat/monthly-report` | Monthly totals, category shares, range queries |
| #4 | `feat/top-categories` | Top-N categories with a bounded heap |
| #5 | `feat/cli-commands` | The command set and the `--data` override |
| #6 | `docs/week4-record` | Project record, README, coverage gate |
| #7 | `test/coverage-pass` | The tests that closed the coverage gap |
| #8 | `docs/week6-report` | The report source, the demonstration script and the reflection |
| #9 | `docs/report-header` | The report header set on separate lines |
| #10 | `fix/report-consistency` | Numbers, version and wording made to agree |
| #11 | `docs/final-polish` | Report, demonstration and disclosure brought into line |
| #12 | `feat/category-letter-rule` | A category name must contain a letter |
| #13 | `docs/test-count` | The test count after the letter rule |
| #14 | `docs/final-counts` | Table, demonstration count, release notes and week 6 entry |

Each pull request states the problem, the approach, what was verified, and what
was deliberately left out. None of them is a single commit that appears without
explanation.

## 4. The build

`./gradlew build` resolves the dependency versions, compiles, runs the tests,
writes the coverage report, runs static analysis and verifies the coverage gate.
A clean clone needs nothing else: the wrapper is committed and the toolchain is
pinned.

Three decisions make that reproducible on another machine:

1. **The wrapper and its checksum.** `gradle/wrapper/gradle-wrapper.properties`
   pins the distribution by `distributionSha256Sum`, so a substituted or
   corrupted download fails instead of running.
2. **A version catalogue.** Every dependency version is declared once, in
   `gradle/libs.versions.toml`; the build script contains no version literals.
3. **Dependency locking.** `gradle.lockfile` pins every transitive version that
   was actually resolved, not only the direct dependencies a human chose.

The same workflow runs on a tag. A tagged commit that passes the build becomes
a release, and the workflow attaches the runnable jar to that release rather
than a person uploading it by hand, so the artefact offered for download is the
one the pipeline built and tested from that tag.

## 5. Architecture

Three packages, with one rule between them: `core` imports nothing from `cli` or
`storage`. That rule is what allows the domain to be tested without a terminal,
a file or a working directory.

- `core` holds `Money` (integer minor units, never floating point), `Category`,
  `Expense`, `ExpenseBook`, `MonthlyReport` and `TopCategories`.
- `storage` holds `JsonExpenseStore` and its own record types. The domain is not
  annotated for serialisation: the file holds minor units and ISO dates while
  the domain holds `Money` and `LocalDate`, and the mapping is the single place
  to review when the format changes.
- `cli` translates arguments into domain calls and results into output.
  `DataCommand` declares `--data` once for all sub-commands.

Three data structures are there because the problem needs them, not because a
syllabus mentions them:

| Structure | Used for | Without it |
| --- | --- | --- |
| Trie | category completion and correction | a scan of every category per keystroke |
| `TreeMap` | monthly totals and range queries | a full sort of every month on every report |
| Min-heap | `report --top N` | a full ranking to show three numbers |

## 6. Testing and coverage

The suite has 107 tests at 95% line coverage. The coverage report is a build
task, and a verification rule inside `check` fails the build below 80%, so a
change that adds code without tests cannot be merged quietly.

`MainKt` is excluded from the measurement, and the reason is written next to
the exclusion in `build.gradle.kts`: its only statement hands the argument array
to Clikt, which calls `exitProcess` on a usage error, so a test that covered it
would have to terminate the test JVM.

The command tests capture standard output and standard error and assert on the
text a user would read, which is how the message for an empty month or the
warning about a near-miss category is covered. Writing those tests found a
defect rather than confirming the code, described in section 8.

## 7. Static analysis

detekt runs inside `check` with `maxIssues: 0`, so any finding fails the build
and a green build is the evidence that the analysis is clean.

There is exactly one override in `config/detekt/detekt.yml`: the maximum line
length is 120, chosen so that the formatter and the analyser agree. It is
recorded with its reason in `docs/static-analysis.md`, which also records that
no baseline file is used, because a baseline freezes findings so that they stop
being visible.

During development the analyser raised five findings and all five were fixed in
the code: `ReturnCount` in `Category.parse`, `UseCheckOrError` for a thrown
`IllegalStateException`, `TooManyFunctions` on `ExpenseBook`, and
`MaxLineLength` twice in new test code.

## 8. Problems and solutions

**The build was green locally and red on CI.** `gradlew` had been committed
with mode 100644. Git for Windows reports `core.filemode=false`, so `chmod +x`
in a checkout changes nothing and the executable bit never reached the
repository; a Linux runner refuses to execute a script without it. The fix was
`git update-index --chmod=+x gradlew`, which sets the mode on the index entry
itself, followed by a re-push and a second green run.

**A class grew until the analyser objected.** `ExpenseBook` reached eleven
functions and `TooManyFunctions` fired. Raising the threshold was possible and
wrong; narrowing the return type of `monthlyTotals()` to `NavigableMap` - the
type that actually offers an inclusive `subMap` - removed the private helper
that existed only to reach that API.

**The testing module for the command-line library is not published.** Clikt's
guide describes a `test` extension, but the artefact does not exist for version
5.2.1 on Maven Central. The tests use `parse`, which parses and runs, so each
case goes from argument text to a written file and back in a temporary
directory. That turned out to be a better test than a parsing-only one.

**A test found a defect rather than confirming a feature.** The first version of
`--from` and `--to` treated a single end of the range as "that month only", so
`--from 2026-11` reported November and stopped. The behaviour is now "from that
month onwards" and "up to that month", which is what the option names say.

## 9. Reflection: what the toolchain changed

Before this assignment I thought a build tool was the thing that turned source
code into a jar, and that tests were something to run at the end if there was
time. Three things changed in how I work.

The first is that "it builds on my machine" stopped being something I say. The
pipeline is now the definition of "it builds", because it was the pipeline that
caught the executable bit that two local builds could not see.

The second is that the analyser became part of writing rather than a check at
the end. Changing the code five times is slower than changing the configuration
once, and it produced a better design in at least one case. The analyser is
useful in proportion to how much it is allowed to disagree with me.

The third is about what tests are for. A test written to increase a percentage
found a real defect in an option's meaning. That is the argument for writing
tests that assert behaviour rather than tests that touch lines.

What I would do differently: cut the first branch in week 2 rather than after
the build baseline. The workflow only became real when the first pull request
had to pass a check before it could be merged; before that, the branching model
was a document rather than a constraint.

## 10. Reproducing the result

```bash
git clone https://github.com/hutingyu-nuist/expenses.git
cd expenses
git checkout v1.0.0
./gradlew build
```

On Windows, `gradlew.bat build`. The final artefact for the demonstration is
built by `./gradlew installDist` and run from `build/install/expenses/bin`.

The repository URL and the release tag above are the two parts of the submission
beyond this report: https://github.com/hutingyu-nuist/expenses and
`v1.0.0`.

## Appendix: use of external material and assistance

Libraries, documentation and assistance are listed in the repository README
under "Use of external material and assistance". In summary: Clikt, kotlinx
serialization, JUnit and detekt, each pinned in the version catalogue; the Clikt,
Gradle, detekt and GitHub documentation; and an AI assistant that drafted code
and documentation under my direction, with the decisions recorded in
`docs/project-record.md` and every result in this report produced by running
the build on this machine. The letter rule in `Category.parse` and its test
were written without assistance, and are offered as an example of what I can
write and test unaided rather than as the boundary of what is mine.
