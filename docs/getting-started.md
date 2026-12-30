# Getting started

Use sqldelight-check in a Gradle module that already builds a SQLDelight database.
SQLDelight checks syntax, types and dialect support. sqldelight-check adds rules for query patterns,
formatting and migration safety. You can run it without a live database.

## Apply the plugin

Add this line to the existing `plugins` block in the module's `build.gradle.kts`. Keep the
`app.cash.sqldelight` plugin and database configuration in place.

```kotlin
plugins {
    id("dev.s7a.sqldelight.check") version "0.3.4"
}
```

The [basic project](https://github.com/sya-ri/sqldelight-check/tree/main/examples/basic)
shows a complete SQLite setup. The plugin supplies the standard rules, dialect rules and reporters.

## Read your first diagnostic

Suppose `Player.sq` defines a `player` table with `id` and `name` columns. This query will
include every new column when the table changes.

```sql
selectAll:
SELECT *
FROM player
ORDER BY name ASC;
```

Run the task from the Gradle root. In a multi-module build, you can target one module with
`./gradlew :app:sqldelightCheck`.

```sh
./gradlew sqldelightCheck
```

Look for [`standard:no-select-star`](./rules/standard.md#standardno-select-star) at the wildcard.
Open `build/reports/sqldelight-check/report.json` in the checked module.
Look for [`standard:no-unbounded-select`](./rules/standard.md#standardno-unbounded-select)
because the named query can return every player. The wildcard is a warning.
The unbounded query is an informational finding. Neither fails the task by default.

If the screen only needs one page of results, change the query and supply `pageSize` from the caller.

```sql
selectPage:
SELECT id, name
FROM player
ORDER BY name, id
LIMIT :pageSize;
```

Run the check again and confirm those two diagnostics are gone. Choosing the columns and a
page size changes the query's contract, so the formatter leaves that choice to you.

## Check and fix in Gradle

| Task | Effect |
| --- | --- |
| `sqldelightCheck` | Reads the SQL, logs findings and writes [reports](./reports.md). Gradle's `check` task also runs it. |
| `sqldelightFix` | Applies [allowed edits](./configuration.md#fixes), analyzes changed sources again and reports what remains. |
| `sqldelightCheckBaseline` | Writes the current diagnostics to a [baseline](./suppressions.md#baseline) for review. |

The first two tasks write reports before failing on any remaining `Error` diagnostics. Warnings and
informational findings are visible in the reports even when the tasks succeed.

## If a file is missing

Run `./gradlew -PsqldelightCheck.logLevel=verbose sqldelightCheck` to list the discovered files per database.
Check that the module applies both plugins and that the SQL file is inside a source directory for that database.
The checker reads Gradle's SQLDelight task model. It does not search arbitrary folders for SQL files.
