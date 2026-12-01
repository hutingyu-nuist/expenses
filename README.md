# expenses

A command-line expense tracker: record expenses against categories and read
back monthly totals. Written in Kotlin, built with Gradle, and assessed as
Assignment 1 of Software Development Tools.

> **Status:** week 3 of the schedule. The build, test and analysis baseline is
> in place and green. The domain model and the command set are the week 4
> increment; sections marked *planned* are not implemented yet and say so
> rather than describing an intention as a fact.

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
java -jar build/libs/expenses-0.1.0-all.jar --help
```

## Commands

| Command   | Purpose                                   | Status     |
| --------- | ----------------------------------------- | ---------- |
| `version` | Print the application version             | implemented |
| `add`     | Record an expense                         | planned (week 4) |
| `list`    | List recorded expenses                    | planned (week 4) |
| `report`  | Monthly totals and per-category breakdown | planned (week 5) |

## Project structure

```
src/main/kotlin/ie/setu/expenses/
  Main.kt              entry point; wires the sub-commands to the root command
  cli/                 command-line surface
  core/                domain types and rules (no I/O)
src/test/kotlin/       tests mirroring the package structure
gradle/libs.versions.toml  every dependency version, in one place
gradle.lockfile            every resolved transitive version, pinned
config/detekt/detekt.yml   static analysis decisions and their reasons
docs/                      branching model, project record, analysis policy
```

## Architecture

*Planned (week 4).* The intended shape, to be confirmed when the domain is
built: a `core` package of types with no dependencies on the command line or
the filesystem, a `storage` package that implements a narrow repository
interface over a JSON file, and a `cli` package that translates between
arguments and domain calls. The rule that keeps it testable is that `core`
never imports anything from `cli` or `storage`.

## Testing

```bash
./gradlew test              # tests only
./gradlew jacocoTestReport  # HTML coverage report
```

The report is written to `build/reports/jacoco/test/html/index.html`.

Current state: 27 tests, covering the `Money` value type — parsing, rejection
of imprecise input, exact addition, formatting and overflow. Coverage of the
command-line surface is the week 5 increment.

## Static analysis

```bash
./gradlew detekt
```

Reports: `build/reports/detekt/detekt.html`.

`check` fails on any finding, so a green build is the evidence that the
analysis is clean at submission. Suppressions are recorded with their reasons
in [docs/static-analysis.md](docs/static-analysis.md); a suppression without a
stated reason is treated as a defect.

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
history that reads as a narrative. Decisions and their reasons accumulate in
[docs/project-record.md](docs/project-record.md) week by week.

## Use of external material and assistance

- *To be completed before submission.* Libraries used, documentation consulted
  and assistance received (including generated code) are listed here with a
  note on what was verified.
