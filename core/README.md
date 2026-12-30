# Suppressions and baselines

Use a SQL comment for a deliberate exception that belongs with the query. Use a baseline when you
want to start checking a project with many existing findings. Both approaches keep new diagnostics visible.

## Suppress one line

Put the directive immediately above the line that triggers the diagnostic. The query label and
the `SELECT` are different lines. Here the exception applies only to the wildcard.

```sql
exportPlayers:
-- sqldelight-check-disable-next-line standard:no-select-star -- The export includes every stored column
SELECT *
FROM player
WHERE team_id = :teamId;
```

Use the full rule ID. To suppress several rules, separate the IDs with commas.
Omitting the list suppresses **all** rule diagnostics in scope.

## Suppress a block or file

```sql
-- sqldelight-check-disable standard:no-select-star -- Legacy export uses the full row
exportAll:
SELECT * FROM player;

exportActive:
SELECT * FROM player WHERE active = 1;
-- sqldelight-check-enable standard:no-select-star
```

The block suppresses the wildcard rule. Other checks, such as `standard:no-unbounded-select`
on `exportAll`, still run. A bare `-- sqldelight-check-enable` ends all active block suppressions.

Use `disable-file` for an exception that covers the entire file.

```sql
-- sqldelight-check-disable-file standard:max-line-length -- Generated fixture
```

## Core diagnostics

Two warnings come from the engine after it processes SQL comments.

| Diagnostic | What to change |
| --- | --- |
| `core:require-suppression-reason` | Add a second `--` and the reason on the same line as the disable directive. A reason on the query or on `enable` has no effect. |
| `core:no-redundant-suppression` | Remove a directive that suppressed nothing. A query changed to `SELECT id, name` no longer needs a wildcard exception. |

These diagnostics have no automatic fixes. Configure them like any other rule. To require a reason
before CI can pass, set its severity in `build.gradle.kts`.

```kotlin
import dev.s7a.sqldelight.check.api.Severity

sqldelightCheck {
    rules {
        rule("core:require-suppression-reason") {
            severity.set(Severity.Error)
        }
    }
}
```

## Baseline

First run the baseline task in the module you want to adopt. For a single-module project, run this
from the Gradle root.

```sh
./gradlew sqldelightCheckBaseline
```

By default the task writes `sqldelight-check-baseline.txt` in the module directory.
Review that file. To apply it during checks and fixes, add the following to the module's `build.gradle.kts`.

```kotlin
sqldelightCheck {
    baselineFile.set(layout.projectDirectory.file("sqldelight-check-baseline.txt"))
}
```

Run `./gradlew sqldelightCheck` again. The recorded diagnostics should disappear from the report.
Keep the file alongside the configuration so CI reads the same entries. If you choose a custom path,
set `baselineFile` first and run `sqldelightCheckBaseline` to write that file before checking.

The task writes UTF-8 text. Each entry has six tab-separated fields in this order.

```text
# database	ruleId	path	line	column	message
Database	standard:no-select-star	src/main/sqldelight/com/example/Player.sq	7	8	Avoid SELECT * and list result columns explicitly.
```

All six fields must match. Moving a statement to another line can make a known diagnostic reappear.
Blank lines and lines starting with `#` are ignored. In text fields, use `\t`, `\n`, `\r` and `\\`
for a tab, newline, carriage return and backslash.

Rerunning `sqldelightCheckBaseline` replaces the baseline with the current findings. Review the diff
before accepting it, especially when the same change introduces new SQL.
