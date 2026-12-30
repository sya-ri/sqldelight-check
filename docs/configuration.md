# Configure rules and fixes

Put `sqldelightCheck` in the same module as the SQLDelight database. Use the full ID from the
[rule index](./rules/) or a diagnostic. For example, a team may want new wildcard queries to fail
CI but permit them in an older reporting database.

## Set a rule for one database

```kotlin
import dev.s7a.sqldelight.check.api.Severity

sqldelightCheck {
    rules {
        rule("standard:no-select-star") {
            severity.set(Severity.Error)
        }
        rule("standard:max-joins") {
            options.put("max", "6")
        }
    }
    databases {
        database("Reporting") {
            rules {
                rule("standard:no-select-star") {
                    severity.set(Severity.Warning)
                }
                rule("standard:max-joins") {
                    options.put("max", "10")
                }
            }
        }
    }
}
```

Use the name passed to `create("Reporting")` in your SQLDelight configuration. Other databases keep the
module-wide settings. Severity falls back to the global rule and then to its built-in value. Options
are strings. A database overrides matching option keys and inherits the others.

| Severity | Build result |
| --- | --- |
| `Error` | Fails the check or fix task if the diagnostic remains. |
| `Warning` | Shows an issue without failing the task. |
| `Info` | Records an advisory finding. |

## Choose which rules run

Leave `enabled` unset for automatic selection. The plugin uses SQLDelight's declared dialect to choose the
matching [PostgreSQL](./rules/postgres.md), [MySQL](./rules/mysql.md), [SQLite](./rules/sqlite.md) or
[HSQL](./rules/hsql.md) checks. A project with multiple databases can therefore use different dialect
checks in the same Gradle invocation.

Use `false` to disable a rule or a set. Setting a rule to `true` explicitly runs it even when automatic
selection would skip it, including for a different dialect. An explicit rule value takes precedence
over its rule set. This example disables one dialect's checks and opts into uppercase keywords.

```kotlin
sqldelightCheck {
    ruleSets {
        postgres {
            enabled.set(false)
        }
    }
    rules {
        rule("standard:keyword-case") {
            enabled.set(true)
        }
        rule("standard:max-line-length") {
            options.put("max", "120")
        }
    }
}
```

To make a single exception, use a [SQL comment or baseline](./suppressions.md).

## Fixes

Run `./gradlew sqldelightFix` with a clean working tree so you can inspect the changes.
The task takes the first permitted fix for each diagnostic. Edits that fall between two changes in
the same fix can still be applied. For example, a function call can lose its extra spaces while
the surrounding `SELECT` list moves to separate lines.

On changed files, the task recalculates indentation after line breaks move and retries conflicting
standard rules once. This step applies only safe fixes and respects your rule settings and suppressions.
The [source indentation rule](./rules/standard.md#standardsource-indentation) uses four spaces per level
by default. Invalid or conflicting edits can still be skipped.

Review the **Unsafe** entries in the [rule index](./rules/) before enabling the following setting.
For example, rewriting keyword case can change an identifier that happens to look like a keyword.

```kotlin
sqldelightCheck {
    fix {
        unsafe.set(true)
    }
}
```

After the task finishes, inspect `git diff`, rerun `./gradlew sqldelightCheck` and run your SQLDelight
tests. A report may still contain findings that need a decision, such as a missing `WHERE` clause.

## Trace a check

The default `Info` level logs the summary and diagnostics. `Verbose` adds the resolved files.
`Debug` adds rule traces for each file. Use this command to inspect a single run.

```sh
./gradlew -PsqldelightCheck.logLevel=debug sqldelightCheck
```

To investigate a slow build, opt into timings for one run.

```sh
./gradlew -PsqldelightCheck.performanceMetrics=true sqldelightCheck
```

The task sorts rule timings by total duration for each database and also reports time spent
tokenizing SQL and collecting shared facts. To persist these settings, use the Gradle extension.

```kotlin
import dev.s7a.sqldelight.check.api.LogLevel

sqldelightCheck {
    logLevel.set(LogLevel.Verbose)
    performanceMetrics.set(true)
}
```

## Load an extension

Add only the artifacts you use. The coordinates below stand for your published implementations.

```kotlin
dependencies {
    sqldelightCheckRuleSet("com.example:my-sqldelight-rules:1.0.0")
    sqldelightCheckReporter("com.example:my-sqldelight-reporter:1.0.0")
    sqldelightCheckDialects("com.example:my-sqldelight-dialects:1.0.0")
}
```

See how to [write a rule set](./rule-set-authors.md), [build a reporter](./reporter-authors.md) or
[register a dialect](./dialects-authors.md). The
[custom extensions example](https://github.com/sya-ri/sqldelight-check/tree/main/examples/custom-extensions)
loads a local rule and reporter together.
