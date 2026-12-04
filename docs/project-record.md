# Project record

The brief requires this record to be kept as the work happens rather than
reconstructed at the end. The sections below follow the stages of the work in
the order they were carried out; each was drafted while that increment was
being built and corrected when the build or the pipeline disagreed with the
plan. The commit timestamps in the repository are the authority on when each
piece of work happened, and they are visible to anyone reading it.

Format for each entry: what was decided, why, what was rejected, what is
currently broken, and what happens next. Decisions matter more than activity
lists: "wrote the persistence layer" says nothing, "chose a JSON file over
SQLite because the dataset is a few hundred rows and a database adds a
dependency without buying a query I need" can be defended in the demonstration.

---

## Week 2 — domain assigned, repository and branching model

**Decisions**

- Domain: expense tracker with categories and monthly totals.
- Branching model: GitHub Flow, written in
  [branching-model.md](branching-model.md), chosen over Git Flow because a
  single developer with a single deliverable gains nothing from a permanent
  integration branch.
- Package name `ie.setu.expenses`; the application is invoked as `expenses`.

**Rejected**

- ...

**Open / next**

- Cut the first feature branch rather than committing to `main`.

---

## Week 3 — build baseline

**Decisions**

- Gradle 9.9.3 through the wrapper; the wrapper jar and properties are
  committed, and `distributionSha256Sum` pins the exact distribution so a
  compromised mirror cannot substitute one.
- All dependency versions live in `gradle/libs.versions.toml`; the build script
  contains no version literals.
- Dependency locking enabled (`dependencyLocking { lockAllConfigurations() }`),
  lock files committed. The catalogue pins the version a human chose; the lock
  file pins every transitive version the resolver actually picked.
- Kotlin warnings are errors (`allWarningsAsErrors`), so the compiler cannot
  accumulate warnings that nobody reads.
- JVM toolchain 17: the laboratory machines have 17, and pinning the toolchain
  means the build fails loudly on a wrong JDK instead of silently using it.
- Coverage verification is wired into `check` with a threshold of zero for now,
  so the wiring is proven before the gate is raised in week 5.

**Rejected**

- Shadow or equivalent fat-jar plugin for a single runnable artefact: a plain
  `Jar` task over `runtimeClasspath` does the same job without another plugin
  to keep up to date.
- Gradle's configuration cache for now: the static analysis plugin emits
  deprecation warnings on this Gradle version, and turning the cache on before
  the plugin set is stable would mix two problems together.

**Verified**

- `./gradlew build` from a clean clone: wrapper downloads, dependencies
  resolve, 27 tests pass, coverage report generated, detekt clean.
- First push to GitHub: the workflow failed. `gradlew` had been committed with
  mode 100644. Git for Windows reports `core.filemode=false`, so `chmod +x` in a
  checkout changes nothing and the executable bit never reached the repository;
  the Linux runner then refuses to execute the script. Fixed with
  `git update-index --chmod=+x gradlew`, re-pushed as `d048e37`, second run
  green.
- This is the practical content of the brief's "a build that reproduces
  elsewhere": the local build was green on both commits, and only a different
  operating system exposed the difference. The pipeline is what turns "it works
  on my machine" into evidence.

**Open / next**

- The placeholder `Money` type exists only to give the build something real to
  compile, test and analyse. It is owned from week 4 onward.
- Branch protection on `main` is being enabled after the first green run, so the
  two bootstrap commits (`8c6ae52`, `d048e37`) landed directly on `main`. Every
  change after this point arrives on a branch and through a pull request; the
  protection rule is what makes that structural rather than a promise.

---

## Week 4 — domain model, persistence and the command line

**Decisions**

- Domain: `Category` normalises its name on construction. "Eating Out",
  "eating  out" and " eating out " become one category; without that, the
  monthly report splits the user's spending between three categories and looks
  broken.
- Persistence: a single JSON document, not SQLite. A few hundred rows read once
  per command do not need an engine, a schema to migrate, or a dependency to
  explain.
- Money never touches binary floating point, and neither does the report: the
  share of a total is held in basis points and converted once, with `BigDecimal`
  and half-up rounding.
- `ExpenseBook` allocates identifiers, so two expenses cannot share one and a
  deleted identifier is never reused.
- Storage keeps its own record type instead of annotating the domain class.
  A change to the file format then cannot quietly change the domain, and the
  mapping is one place to review.
- Saves go to a temporary file in the same directory and are then moved into
  place, so a crash mid-write leaves the previous document intact.
- `--data` is declared once in a base class, so every sub-command has the
  override by construction instead of by remembering.
- Four feature branches, one pull request each, merged with a merge commit:
  `feat/expense-model`, `feat/persistence`, `feat/monthly-report`,
  `feat/top-categories`, followed by `feat/cli-commands`.

**Rejected**

- Annotating the domain with `@Serializable`: fewer lines, but it couples the
  model to the storage format and makes a format change a domain change.
- Sorting every category in `report top`: the user asked for three numbers.
- Squash merges: they would erase the branch from the history, and the brief
  asks for branches that can be seen to have been merged.

**What the toolchain caught**

- `ReturnCount` in `Category.parse` (three returns). Rewritten as one `when`.
- `UseCheckOrError` for a thrown `IllegalStateException`. Replaced with `check`,
  which also enables the smart cast.
- `TooManyFunctions` when `ExpenseBook` reached eleven. Rather than relax the
  rule, the return type of `monthlyTotals()` became `NavigableMap` - the type
  that actually offers an inclusive `subMap` - which removed the helper that
  existed only to reach it.
- `com.github.ajalt.clikt:clikt-testing` is not published for 5.2.1. The
  command tests use `parse`, which parses and runs; the result is closer to what
  the brief asks for than a parsing-only test would have been.

No rule was suppressed to make any of this pass.

**Verified**

- 94 tests, 88% line coverage, detekt clean, `./gradlew build` green.
- Every pull request ran the same pipeline before merge; the merge button is
  disabled until `build` passes.
- Manual run: `add`, `list`, `report --top`, and two failure cases that exit
  with status 1 and an actionable message.

**Open / next**

- The coverage gate is at 80%. The uncovered lines are mostly command output.
- Week 5 is the test and analysis milestone: raise coverage with tests that
  assert behaviour worth asserting, and record any remaining suppression.

---

## Week 5 — tests, coverage and analysis

**Decisions**

- Coverage is measured on what can be tested meaningfully, not on every line.
  `MainKt` is excluded, with the reason written next to the exclusion in
  `build.gradle.kts`: its only statement hands the argument array to Clikt,
  which calls `exitProcess` on a usage error, so a test that covered it would
  have to terminate the test JVM. Everything it wires together is tested
  directly.
- Command tests capture `System.out` and `System.err` and assert on what the
  user would read. Asserting on output is the only way to test that a report
  says "no expenses matched" instead of printing an empty table.
- The gate stays at 80% while actual coverage is 95%. The gap is deliberate: a
  gate set at the current figure turns every refactor into a negotiation, and
  the uncovered lines are branches that exist to be defensive.

**Found by writing the tests**

- The first version of `--from`/`--to` treated a single end as "that one month
  only", so `--from 2026-11` reported November and nothing after it. The test
  written for that branch failed, the behaviour was wrong, and the semantics
  became "from that month onwards" and "up to that month". This is the case
  that argues for tests as a design tool rather than as a receipt for work
  already done.

**What the toolchain caught**

- `MaxLineLength` twice in the new test code. Both fixed by reformatting rather
  than by raising the limit.
- Still no suppressions: the only entry in `docs/static-analysis.md` remains
  the line-length override that makes the formatter and the analyser agree.

**Verified**

- 106 tests, 95% line coverage, detekt clean, `./gradlew build` green.
- The coverage report is a build task and the gate is part of `check`, so the
  figures above cannot drift from the code without the build noticing.

**Open / next**

- Week 6: the report as PDF, a release tag, and the ten-minute demonstration.
- The README's reflection section and the disclosure of assistance are still
  owed and are the last pieces of the written submission.

---

## Week 6 — submission

**Decisions**

- The submission is the PDF, the repository URL and the tag `v1.0.0`. The tag
  points at the merge commit of the last pull request, and the release carries
  the jar the pipeline built from that tag rather than one uploaded by hand.
- One rule was written by hand rather than drafted: a category name must
  contain at least one letter, so `123` and `!!!` are refused instead of
  sitting in the report forever. It has a test, and the build shows it passing.
- The report, the demonstration and this record were read back against the
  repository. Where a number had drifted, the number was corrected rather than
  the sentence softened.

**What the re-read found**

- The report's pull request table said seven, then nine, then ten as the work
  continued; it now lists all thirteen.
- Three documents said 106 tests after the letter rule had made it 107.
- The release notes on GitHub said 106 while the repository said 107.

**Open / next**

- Nothing outstanding for Assignment 1. The demonstration script is the
  remaining rehearsal.

---

## Template for later weeks

```markdown
## Week N — <milestone>

**Decisions**
- <decision> — because <reason>. Rejected <alternative> because <reason>.

**Evidence**
- <command run, output summary, link to pull request>

**Broken / risks**
- <what does not work yet, and the plan>

**Next**
- <the next step, and who owns it>
```
