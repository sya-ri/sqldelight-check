# Run the examples

Use JDK 25 and the Gradle wrapper from the root of this repository. Both projects use
the sqldelight-check plugin from this checkout. The first build resolves SQLDelight and
the other dependencies from the configured repositories.

## Inspect a query

```sh
./gradlew -p examples/basic sqldelightCheck
```

Open [Player.sq](basic/src/main/sqldelight/com/example/Player.sq). The wildcard in `selectAll`
produces a `standard:no-select-star` warning. In `examples/basic/build/reports/sqldelight-check/report.json`,
look for the rule ID, database name and source range. The task also writes `report.sarif` and `report.text`.

Change `SELECT *` to `SELECT id, name` and run the command again. The wildcard warning should disappear.
The informational finding about an unbounded query remains until you add a filter or limit.
The [getting started guide](https://sqldelight-check.s7a.dev/getting-started.html) shows one way to paginate it.

## Load a rule and a reporter

The [second project](custom-extensions/build.gradle.kts) includes two builds. Each compiles against
its published API. Gradle substitutes the local modules for the example artifact coordinates, so
you can run both extensions without publishing a JAR.

```sh
./gradlew -p examples/custom-extensions sqldelightCheck
cat examples/custom-extensions/build/reports/sqldelight-check/custom.txt
```

- [custom-ruleset](custom-extensions/custom-ruleset) reports `example:no-select-star` in [Player.sq](custom-extensions/src/main/sqldelight/com/example/Player.sq).
- [custom-reporter](custom-extensions/custom-reporter) writes a title, count and findings to `custom.txt`.

Change the `message` option in [build.gradle.kts](custom-extensions/build.gradle.kts) and rerun the command.
Look for the new message on the line that starts with `example:no-select-star`. The built-in wildcard rule
has its own ID and message.
