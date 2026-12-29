# Add a dialect

A dialect provider tells the checker which rules and source patterns apply to a SQLDelight database.
It maps a Gradle artifact coordinate to a set of dialect IDs and scanner patterns.
SQLDelight still parses the SQL and checks the dialect syntax.

For an existing integration, look for separate artifacts for the SQLDelight compiler dialect, checker
metadata and any extra rules. For example, [sqldelight-oracle](https://github.com/sya-ri/sqldelight-oracle)
supplies an Oracle dialect for SQLDelight, a provider for `sqldelightCheckDialects` and an optional
Oracle rule set for `sqldelightCheckRuleSet`.

## Compile against the public API

Add this dependency to the provider library.

```kotlin
dependencies {
    compileOnly("dev.s7a:sqldelight-check-api:0.3.3")
}
```

In the module being checked, add the metadata artifact alongside your SQLDelight setup. Substitute your library coordinate for the example.

```kotlin
dependencies {
    sqldelightCheckDialects("com.example:my-sqldelight-dialects:1.0.0")
}
```

## Match a dialect coordinate

Implement `SqlDialectProvider` and return dialect metadata for coordinates your provider owns.

```kotlin
package com.example.sqldelight.dialects

import dev.s7a.sqldelight.check.api.DialectId
import dev.s7a.sqldelight.check.api.SqlDialect
import dev.s7a.sqldelight.check.api.SqlDialectCoordinate
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ClauseBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TableReferenceBoundary
import dev.s7a.sqldelight.check.api.SqlDialectProvider
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.sourcePatterns

class ExampleDialectProvider : SqlDialectProvider {
    override fun resolve(coordinate: SqlDialectCoordinate): SqlDialect? {
        if (coordinate.group != "com.example") return null
        if (coordinate.module != "example-dialect") return null

        return SqlDialect(
            ids = setOf(DialectId("example")),
            sourcePatterns =
                SqlDialectSourcePatterns(
                    patterns =
                        SqlDialectSourcePatterns.SourceScannerDefault.patterns +
                            sourcePatterns("SAMPLE", roles = setOf(TableReferenceBoundary)) +
                            sourcePatterns(
                                "QUALIFY",
                                "MATCH RECOGNIZE",
                                roles = setOf(ClauseBoundary),
                            ),
                ),
        )
    }
}
```

Create the following service file in your provider module.

```text
src/main/resources/META-INF/services/dev.s7a.sqldelight.check.api.SqlDialectProvider
```

The file contains the fully qualified class name.

```text
com.example.sqldelight.dialects.ExampleDialectProvider
```

## Check provider resolution

sqldelight-check resolves the SQLDelight dialect artifact coordinate for each database and asks discovered dialect
providers for metadata. Providers from `sqldelightCheckDialects` are consulted before bundled providers, so a project can
override built-in SQLDelight dialect metadata when needed. Third-party providers should still return `null` for
unrelated coordinates.

When no provider resolves a coordinate, sqldelight-check falls back to `DialectId.Unknown` with
`SqlDialectSourcePatterns.SourceScannerDefault`.

Test the provider with one matching and one unrelated coordinate. Then run
`./gradlew -PsqldelightCheck.logLevel=debug sqldelightCheck` in the consumer. Check the rule trace for
a rule targeting the new dialect. For a file with a diagnostic, also inspect `database.dialect.ids` in the
[JSON report](./reports.md). If the ID is missing, check the service descriptor and the dialect coordinate
declared on that database.

## Define scanner patterns

`SqlDialectSourcePatterns` configures conservative source-text facts used by rules. It is not a parser grammar and does
not validate whether a statement is accepted by a specific engine version. SQLDelight's parser is responsible for
accepting or rejecting concrete SQL. Built-in presets describe broad dialect ID syntax so source-text rules do not
misread valid-looking dialect constructs. Each source pattern has one or more roles describing what the syntax means to
source-text rules. Start from `SourceScannerDefault.patterns` and add dialect-specific patterns.

```kotlin
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ClauseBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.JoinModifier
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TableReferenceBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.sourcePatterns
import dev.s7a.sqldelight.check.api.withoutExpressions

val patterns = SqlDialectSourcePatterns(
    patterns =
        SqlDialectSourcePatterns.SourceScannerDefault.patterns
            .withoutExpressions("RIGHT [OUTER] JOIN") +
            sourcePatterns("FOR", roles = setOf(TableReferenceBoundary, ClauseBoundary)) +
            sourcePatterns(
                "QUALIFY",
                "MATCH RECOGNIZE",
                "FETCH {FIRST|NEXT} [ROW|ROWS]",
                roles = setOf(ClauseBoundary),
            ) +
            sourcePatterns("NATURAL", roles = setOf(JoinModifier)),
)
```

Source patterns are shared across conservative source-text rules. For example, `TableReferenceBoundary` ends table
reference scanning, `AliasBoundary` prevents reserved constructs from being treated as implicit aliases, and
`StatementStart` marks top-level statement boundaries. Patterns support required terms, optional terms with `[TERM]`,
alternatives with `{A|B}`, and optional alternatives with `[A|B]`. Use `sourcePatterns` when adding patterns with the
same roles, and use `withoutExpressions` when a dialect removes or changes a default source pattern.

`SqlSourceStructure.parse(source, sourcePatterns)` combines these patterns with token nesting and conservative source
blocks. It returns source tokens annotated with statement index, parenthesis depth, `CASE` depth, and the dialect pattern
matches that start at each token. It also returns statement, clause, parenthesized, subquery, and `CASE` blocks with
parent-child relationships. Dialect-specific constructs such as `QUALIFY`, `FETCH {FIRST|NEXT} [ROW|ROWS]`, or custom
clause boundaries should be registered as source patterns so source scanners can use the same structure across engines.
For dialects that need different statement separators, parenthesis depth terms, paired blocks, or parenthesized block
classification, pass `blockPatterns = SqlDialectSourceBlockPatterns(...)` to `SqlDialectSourcePatterns`.
Common `SqlDialectSourcePatternRole` and `SqlSourceBlockKind` values describe rule-facing meanings. Dialects should map
their syntax to those meanings through source and block patterns. A custom dialect or custom rule can still define
additional role or block-kind implementations when it needs a meaning that the built-in rules do not share.

Built-in SQLDelight dialect metadata lives in dedicated dialect modules, with source pattern presets such as
`MySqlDialectSourcePatterns` and `PostgresDialectSourcePatterns`.

## Handle dialect-specific findings

Use dialect metadata for shared source structure. When a standard rule
reports a false positive because a token has dialect-specific meaning, register a [diagnostic refinement](./rule-set-authors.md#refine-a-diagnostic) in the dialect rule set.

For example, PostgreSQL trigger events can contain `BEFORE UPDATE ON ...`. The `UPDATE` token is not an `UPDATE`
statement, but that fact is PostgreSQL trigger knowledge. The PostgreSQL rule set refines
`standard:no-update-without-where` diagnostics for that syntax instead of teaching the standard rule about PostgreSQL
triggers.

Projects that publish a custom dialect and also need these refinements should publish a rule set artifact through
`sqldelightCheckRuleSet` in addition to the dialect artifact through `sqldelightCheckDialects`.
