# Branching model

This is the model the repository actually follows. It was written in week 2,
before the first feature branch was cut, and is revised only when practice
turns out to disagree with it; any revision is recorded in
[project-record.md](project-record.md) with the reason.

## The model in one page

`main` is the only long-lived branch. Every change reaches it through a short
lived branch and a pull request, and `main` is never left in a state where
`./gradlew build` fails.

```
main    ──●──────────●──────────●──────────●──────────●──
           \        /  \       /  \       /  \       /
feat/*      ●──●──●    ●──●──●    ●──●──●    ●──●──●
           (PR)       (PR)       (PR)       (PR)
```

This is GitHub Flow rather than Git Flow. Git Flow's `develop` branch and
`release/*` branches exist to keep a stabilisation period separate from feature
work, which pays off when several people release on a schedule. Here there is
one developer and one deliverable, so a permanent integration branch would add
a merge step that carries no information: it would simply be `main` one step
further away. The assessment also looks for a history a reviewer can follow,
and a straight line with visible, named branches reads better than a graph with
two heads.

## Rules

1. **`main` is protected.** Direct pushes are refused; every change arrives by
   pull request, and the pull request must show a passing build before it is
   merged.
2. **One branch, one purpose.** A branch is cut from `main`, does one thing, and
   is merged or deleted within a few days. A branch that has drifted for more
   than a week is rebased or abandoned, not quietly merged.
3. **Branches merge with `--no-ff`.** The merge commit is what makes the branch
   visible in `git log --graph`; a fast-forward merge would erase the fact that
   the work was done on a branch at all, and a squash merge would collapse it
   into one anonymous commit.
4. **A pull request describes the change, not the files.** What problem, what
   approach, what was verified, what was deliberately left out.
5. **Commit messages are read as a narrative.** Subject in the imperative mood,
   at most 72 characters, no trailing full stop; the body explains *why* the
   change was needed and what alternative was rejected. A commit that only says
   "fix" or "update" is not a commit message.
6. **Nothing is merged that has not been built.** `./gradlew build` on the branch
   must pass, including tests, coverage verification and static analysis.
7. **Generated files and credentials never enter the repository.** `build/`,
   `.gradle/`, IDE state and any file holding a path or a secret stay ignored.

## Branch naming

| Prefix    | Use                                                       |
| --------- | --------------------------------------------------------- |
| `feat/`   | a user-visible capability                                 |
| `fix/`    | a defect in behaviour already on `main`                   |
| `test/`   | test-only work, where the tests are the deliverable       |
| `docs/`   | documentation, including this file and the README         |
| `chore/`  | build, tooling, dependency updates                        |

Names are lower case, hyphen separated, and specific: `feat/monthly-report`,
not `feat/work`.

## The four feature branches required by the brief

The brief asks for at least four feature branches merged through pull requests.
The branches that were actually cut, one per increment of the application:

| Branch | Increment |
| ------ | --------- |
| `feat/expense-model` | Category normalisation and a prefix trie for completion |
| `feat/persistence` | Expense, ExpenseBook and atomic JSON persistence |
| `feat/monthly-report` | Monthly totals, category shares and range queries |
| `feat/top-categories` | Top-N selection with a bounded heap |
| `feat/cli-commands` | The four commands and the `--data` override |
| `test/coverage-pass` | The tests that closed the coverage gap |
| `docs/*` | The project record, the README, the report and this model |

Further branches are cut as needed; the requirement is a floor, not a target.

## Review when there is no second developer

Assignment 1 is individual, so there is no second author to approve a pull
request. Each pull request is nevertheless written for a reviewer and then
reviewed before merge, using this checklist, and the checklist result is
recorded in the pull request itself:

- [ ] The description states the problem and the approach, not just the diff.
- [ ] `./gradlew build` passes on the branch, and the output is pasted or linked.
- [ ] New behaviour has a test that fails without the change.
- [ ] No suppression was added to silence the analyser without a stated reason.
- [ ] Nothing generated, nothing secret, nothing unrelated to the branch.
- [ ] The commit subjects still read as a sequence if the merge commit is skipped.

A reviewer from another team in the laboratory may be asked to read the pull
request; the discussion, not the approval click, is the evidence.
