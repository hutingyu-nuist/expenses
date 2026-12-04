# Ten-minute demonstration script

The brief asks for the build, the tests and the analysis to be run live,
followed by questions. This is the order, the commands, and what each step is
there to prove. Times are a guide; the total is about nine minutes, which
leaves a minute for something going wrong.

Run everything from a terminal in the repository root, with the font large
enough to read from the back of the room.

---

## 0:00 — What the application is (45 s)

Say: "A command-line expense tracker. `add` records an expense against a
category, `list` shows them, `report` shows monthly totals and the share of
each category. Four commands, one JSON file, about 900 lines including tests."

Do not open the code yet. The first thirty seconds are for the audience to know
what they are about to watch.

## 0:45 — A clean clone builds (2 min)

```bash
cd /tmp && rm -rf demo-clone
git clone https://github.com/hutingyu-nuist/expenses.git demo-clone
cd demo-clone
./gradlew build
```

While it runs, say: "The wrapper is committed, so no Gradle installation is
needed. The distribution is pinned by the checksum in
`gradle/wrapper/gradle-wrapper.properties`, so a substituted download fails
instead of running. Every dependency version is in
`gradle/libs.versions.toml`, and every resolved version is locked in
`gradle.lockfile`. This is the same command CI runs on every pull request."

Point at the last lines of the output: tests run, coverage report written,
detekt run, build successful.

## 2:45 — The application (2 min)

```bash
D=/tmp/demo-data.json
./build/install/expenses/bin/expenses add 12.34 -c Groceries -d 2026-12-01 -n "weekly shop" --data $D
./build/install/expenses/bin/expenses add 45.00 -c transport -d 2026-12-03 --data $D
./build/install/expenses/bin/expenses add 8.50 -c gym -d 2026-12-05 --data $D
./build/install/expenses/bin/expenses list --data $D
./build/install/expenses/bin/expenses report --month 2026-12 --top 2 --data $D
```

Say: "The category is normalised when it is stored, so 'Groceries' and
' groceries ' are one category and the report does not split them. The share is
held in basis points, not a floating-point percentage - money never touches
binary floating point anywhere in this program."

If using `./gradlew installDist` was not run, use
`./gradlew run --args="..."` instead.

## 4:45 — Failure is a first-class case (1 min)

```bash
./build/install/expenses/bin/expenses add abc -c gym --data $D; echo "exit=$?"
./build/install/expenses/bin/expenses delete 99 --data $D; echo "exit=$?"
```

Say: "Invalid input is a usage error with a sentence and exit status 1, not a
stack trace. A damaged data file fails the same way rather than being read as
an empty book, because silently losing records is the worst thing an expense
tracker can do."

Clean up the data file: `rm -f $D`.

## 5:45 — Tests and coverage (1.5 min)

```bash
./gradlew test
./gradlew jacocoTestReport
start build/reports/jacoco/test/html/index.html
```

Say: "107 tests. 95% line coverage. The coverage gate is part of `check` and
sits at 80%, so a change that adds code without tests fails the build. `MainKt`
is excluded, and the reason is written next to the exclusion: covering it would
mean terminating the test JVM."

Open one test file to show that tests assert behaviour, not lines:

```bash
start src/test/kotlin/ie/setu/expenses/cli/CliCommandTest.kt
```

## 7:15 — Static analysis (1 min)

```bash
./gradlew detekt
start build/reports/detekt/detekt.html
```

Say: "Zero findings. `maxIssues: 0`, so the build fails on any finding. During
development detekt raised five issues - ReturnCount, UseCheckOrError,
TooManyFunctions and MaxLineLength twice - and all five were fixed in the code.
There is exactly one override in `config/detekt/detekt.yml`, and
`docs/static-analysis.md` records why."

If asked for the most interesting one: "TooManyFunctions fired when
ExpenseBook reached eleven functions. The first instinct was to raise the
threshold; the better fix was to narrow the return type of `monthlyTotals()` to
`NavigableMap`, which removed a helper that existed only to reach an API."

## 8:15 — The workflow (45 s)

Open the repository on GitHub: the network graph and the pull request list.

Say: "Every change came through a pull request, each merged with a merge commit,
so the branches are visible in the history rather than squashed away. `main` is protected: a direct
push is refused, and the `build` check must pass before the merge button
unlocks."

Show the refused push if time allows:

```bash
cd /tmp/demo-clone && git commit --allow-empty -m "probe" && git push origin main
```

Expected: `GH013: Repository rule violations found` - "Changes must be made
through a pull request."

If asked who pushed: the pushes authenticate as `woshijinli3`, a second account
of mine that is a collaborator on the repository; every commit is authored by
`hutingyu-nuist`.

## 9:00 — The record (30 s)

Open `docs/project-record.md`.

Say: "The record follows the stages of the work in the order they were carried
out, with the decisions and the reasons for them; the commit timestamps are the
authority on when each piece happened. The branching model in
`docs/branching-model.md` was written before the first branch was cut."

---

## Questions to expect

| Question | Where the answer lives |
| --- | --- |
| Why JSON and not SQLite? | Few hundred rows, read once per command; a database adds a dependency and a schema to migrate for no query the book cannot answer. `docs/project-record.md`, week 4. |
| Why a trie for categories? | Completion and "did you mean" in time proportional to the prefix. A scan of every category per keystroke is the alternative. README, architecture table. |
| Why not squash merges? | Squash erases the branch, and the brief asks for branches that can be seen to have been merged. `docs/branching-model.md`. |
| What happens if two expenses are added at once? | They cannot: the file is written atomically by replacing it, and the book is loaded and saved by one process. The identifier is allocated by the book, so two writers would need coordination the tool does not claim to have. |
| Why is coverage 80% and not 95%? | The gate is a floor, not a target; setting it at the current figure turns every refactor into a negotiation. `build.gradle.kts`, week 5 record. |
| What did the AI do? | Answer honestly and specifically, from the disclosure section of the README. |
