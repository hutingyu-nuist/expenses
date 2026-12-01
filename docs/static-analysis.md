# Static analysis policy

Detekt runs as part of `check`, configured in
[`config/detekt/detekt.yml`](../config/detekt/detekt.yml) on top of the default
rule set.

## Policy

1. **A finding is fixed, not silenced.** The default response to a finding is
   to change the code.
2. **A suppressed finding is a written argument.** `@Suppress` in code and a
   rule override in `detekt.yml` must both appear in the log below, with the
   reason the rule does not apply and what would have to change for it to
   apply again.
3. **`maxIssues: 0`.** The build fails on any finding, so the state of the
   analysis is not a matter of opinion at submission time.
4. **No baseline file is used.** A baseline freezes existing findings so they
   stop being visible; with one developer and a clean start, it would only hide
   work. If a future change needs one, that decision is recorded here.

## How the rules were chosen

The default set is used with only two changes, both recorded in the
configuration file with their reasons. Turning individual rules off is the
easiest way to make an analyser quiet and the hardest decision to defend, so
the bar for doing it is a written argument, not a preference.

## Log of suppressions and overrides

| Date       | Rule / check        | Where              | Reason | Would apply again if |
| ---------- | ------------------- | ------------------ | ------ | -------------------- |
| 2026-12-01 | `MaxLineLength` raised to 120 | `detekt.yml` | Matches `.editorconfig`, so the formatter and the analyser cannot disagree | The team standard changes, or the line length in `.editorconfig` changes |

Nothing else is suppressed. As of the week 3 baseline the default rule set
reports no findings.
