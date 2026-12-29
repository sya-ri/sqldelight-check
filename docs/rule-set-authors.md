# Write a rule set

A rule set is a JVM library. It registers a provider with Java `ServiceLoader`, inspects the SQL
for each database and reports diagnostics. The
[example project](https://github.com/sya-ri/sqldelight-check/tree/main/examples/custom-extensions)
reports `example:no-select-star` with a message chosen by the consuming project.

## Compile against the rule API

Add this dependency in the rule library. The Gradle plugin supplies the API at runtime.

```kotlin
dependencies {
    compileOnly("dev.s7a:sqldelight-check-rule-api:0.3.3")
}
```

## Report a diagnostic

The following class comes from the runnable example. It checks query files and points at the
wildcard so editors can highlight the exact character.

<<< ../examples/custom-extensions/custom-ruleset/src/main/kotlin/com/example/sqldelight/rules/NoSelectStarRule.kt{kotlin}

The regular expression keeps the example short. It can also match text inside comments or literals.
For checks that depend on SQL structure, use the [token and source helpers](#work-with-sql-structure).

## Register the provider

The provider supplies the `example` prefix. Use a distinct prefix for your own library and
return one `RuleProvider` per rule.

<<< ../examples/custom-extensions/custom-ruleset/src/main/kotlin/com/example/sqldelight/rules/ExampleRuleSetProvider.kt{kotlin}

Create the service file at this path in the library.

```text
src/main/resources/META-INF/services/dev.s7a.sqldelight.check.rule.api.RuleSetProvider
```

Put the fully qualified provider class name on its own line.

```text
com.example.sqldelight.rules.ExampleRuleSetProvider
```

## Load and test the rule

Add your library to the module being checked. Replace the example coordinate if you published it
under a different name.

```kotlin
dependencies {
    sqldelightCheckRuleSet("com.example:custom-ruleset:1.0.0")
}

sqldelightCheck {
    rules {
        rule("example:no-select-star") {
            options.put("message", "List the fields returned by this query.")
        }
    }
}
```

To test the included implementation from a checkout of sqldelight-check, run the following command.

```sh
./gradlew -p examples/custom-extensions sqldelightCheck
```

Look for `example:no-select-star` in `examples/custom-extensions/build/reports/sqldelight-check/report.json`.
The built-in `standard:no-select-star` can also appear for the same query. If your rule is missing, check that the
JAR contains the service file, the provider can be constructed and the ID in Gradle matches the composed ID.

## Work with SQL structure

Use the data on `RuleContext`. The published API keeps custom rules independent of SQLDelight and IntelliJ PSI versions.

| Need | API |
| --- | --- |
| Input text and query or migration scope | `context.file.content` and `context.file.kind` |
| Database and [dialect metadata](./dialects-authors.md) | `context.database.dialect` |
| Statement facts and shared blocks | `context.facts` and `context.sourceStructure` |
| Convert offsets to a diagnostic range | `String.rangeAtOffsets(startOffset, endOffset)` |
| Ignore comments and quoted text | `String.sqlTokens()` or `String.maskSqlCommentsAndQuotedText()` |
| Match dialect patterns | `List<SqlToken>.findSourcePattern(...)` |
| Report matching statements | `Rule.reportSqlStatementMatches(...)` |

Set `targetDialect` to restrict automatic selection by database. Override `isApplicable` to restrict it further,
for example to `SourceFileKind.Query`. Use `defaultEnable = false` for an opt-in rule. Explicitly enabling a rule
bypasses automatic selection. Keep essential checks inside `run` if the rule cannot handle some inputs.

## Declare options

Declare each option as a delegate on the rule, then read it from `context.options`.
For example, `private val maxOption by positiveIntOption("max", 8)` accepts positive integers and returns
`8` when omitted. In `run`, read it with `context.options[maxOption]`. Helpers without a default produce
nullable options. The checker warns about unknown and deprecated options.

| Value | Single option | List option |
| --- | --- | --- |
| Custom parser | `option(...)` / `option(..., defaultValue)` | `listOption(...)` / `listOption(..., defaultValue)` |
| Raw string | `stringOption(...)` | `stringListOption(...)` |
| Non-blank string | `nonBlankStringOption(...)` |  |
| Boolean | `booleanOption(...)` |  |
| Integer | `intOption(...)` | `intListOption(...)` |
| Long integer | `longOption(...)` | `longListOption(...)` |
| Positive integer | `positiveIntOption(...)` | `positiveIntListOption(...)` |
| Non-negative integer | `nonNegativeIntOption(...)` | `nonNegativeIntListOption(...)` |
| Enum name, case-insensitive | `enumOption(...)` | `enumListOption(...)` |
| `KeyedEnum.key`, case-insensitive | `keyedEnumOption(...)` | `keyedEnumListOption(...)` |

For a shared custom format, wrap `option` or `listOption` in a reusable delegate. For example, convert a pattern to a regular
expression in the option parser.

```kotlin
private val patternOption by option("pattern", Regex("""\btmp_""")) { Regex(it) }
```

## Refine a diagnostic

A dialect may know that a finding from a standard rule is a false positive. For example, `UPDATE` inside
a PostgreSQL trigger declaration describes an event. It does not change rows.

Register a `DiagnosticRefinementProvider` through `RuleSetProvider.diagnosticRefinementProviders()`.
Set `targetRuleId` to the full ID, such as `QualifiedRuleId("standard:no-update-without-where")`.
In `refine`, examine the reported range in its surrounding statement. Return the diagnostic to keep it
or `null` to suppress it. Refinement runs after ID and severity resolution and before SQL comment suppressions.

See the [PostgreSQL provider and its refinements](https://github.com/sya-ri/sqldelight-check/tree/main/rules/postgres/src/main/kotlin/dev/s7a/sqldelight/check/rules/postgres)
for a working implementation.

## Offer a fix

Attach `Fix` values with `TextEdit` ranges to the diagnostic. Mark an edit `FixSafety.Safe` only if it
preserves the intended behavior. An edit that could change a result needs `FixSafety.Unsafe` and
[explicit opt-in](./configuration.md#fixes). Test the edited SQL twice to catch a fix that keeps changing
the same statement. Include tests for overlapping edits and comments around the affected range.
