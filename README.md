# sqldelight-check

[![CI](https://github.com/sya-ri/sqldelight-check/actions/workflows/ci.yml/badge.svg)](https://github.com/sya-ri/sqldelight-check/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/dev.s7a/sqldelight-check-api?label=maven%20central)](https://central.sonatype.com/artifact/dev.s7a/sqldelight-check-api)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/dev.s7a.sqldelight.check?label=gradle%20plugin)](https://plugins.gradle.org/plugin/dev.s7a.sqldelight.check)

Lint and format SQLDelight queries (`.sq`) and migrations (`.sqm`) from Gradle. The plugin uses your
SQLDelight databases, source directories and dialects. It can catch an unfiltered `DELETE` before a
migration ships or fix whitespace during local development.

## Check a query

Add the plugin to the `plugins` block in the `build.gradle.kts` of a module that already uses SQLDelight.

```kotlin
plugins {
    id("dev.s7a.sqldelight.check") version "0.3.4"
}
```

Run the check from your Gradle project.

```sh
./gradlew sqldelightCheck
```

A query that uses `SELECT * FROM player` triggers [`standard:no-select-star`](https://sqldelight-check.s7a.dev/rules/standard.html#standardno-select-star).
List the columns you need and run the check again. The task leaves your SQL files untouched and
writes reports to `build/reports/sqldelight-check/` in the checked module.

Run `./gradlew sqldelightFix` to apply safe edits. Review the diff and resolve any remaining diagnostics by hand.

## Documentation

- [Check your first SQLDelight project](https://sqldelight-check.s7a.dev/getting-started.html) or run the [examples](examples/README.md).
- [Find a rule](https://sqldelight-check.s7a.dev/rules/) by ID, dialect, severity or available fix.
- [Configure checks per database](https://sqldelight-check.s7a.dev/configuration.html) and [record a baseline](https://sqldelight-check.s7a.dev/suppressions.html#baseline) for existing findings.
- [Use reports in CI](https://sqldelight-check.s7a.dev/reports.html) or [write your own rules](https://sqldelight-check.s7a.dev/rule-set-authors.html).

The [API reference](https://sqldelight-check.s7a.dev/api/) includes previous releases. See the
[changelog](CHANGELOG.md) for release notes and the [contribution guide](CONTRIBUTING.md) for local checks.

[SQLFluff](https://sqlfluff.com/) inspired many of the standard rule categories. sqldelight-check is available under the [MIT License](LICENSE).
