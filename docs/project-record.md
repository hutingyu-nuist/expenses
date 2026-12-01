# Project record

The brief requires this record to be written as the work happens, not
reconstructed at the end. One section per week, added at the end of the week,
in the same week. A later edit is marked with the date it was made and the
reason.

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
