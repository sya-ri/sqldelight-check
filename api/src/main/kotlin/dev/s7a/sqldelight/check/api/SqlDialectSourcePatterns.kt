package dev.s7a.sqldelight.check.api

import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.AliasBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.AlterTableStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.BooleanOperator
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ClauseBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.CoalesceAlternativeFunction
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ColumnAddOperation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ColumnAlterOperation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ColumnConstraintStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ColumnSetNotNullOperation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.CommonFunctionName
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ConstraintAddOperation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.CreateIndexStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.CreateTableStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.DataTypeName
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.DefaultValueClause
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ExpressionContinuation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.GroupByBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.IndexUnfriendlyFunction
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.JoinConditionBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.JoinModifier
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.KeywordCaseTarget
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.MajorClauseStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.OrderByBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.ParenthesizedExpressionContinuation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.PredicateBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.PredicateStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.PrimaryKeyConstraint
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SelectListStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SetOperator
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SqlDelightExecutableStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SqlDelightMappableStorageTypeName
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SqlDelightStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.StatementContinuation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.StatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TableConstraintStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TableReferenceBoundary
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TransactionEndStatement
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.TransactionStartStatement

/**
 * Dialect-specific source patterns used by conservative source-text scanners.
 *
 * These patterns are used by source-text rules; they are not a full parser
 * grammar. Each pattern declares the scanner role it fulfills, so custom
 * dialect integrations can register engine-specific syntax once and rules can
 * ask for the meaning they need.
 *
 * Dialect presets intentionally describe broad dialect-family syntax rather
 * than exact engine-version validity. SQLDelight's parser is responsible for
 * accepting or rejecting concrete SQL. These patterns only help source scanners
 * avoid misreading supported-looking syntax while linting.
 */
public class SqlDialectSourcePatterns(
    public val patterns: Set<SqlDialectSourcePattern> = SourceScannerDefault.patterns,
    public val blockPatterns: SqlDialectSourceBlockPatterns = SqlDialectSourceBlockPatterns.Default,
) {
    // A required first word rules out most patterns for each SQL token. A
    // custom pattern with an optional beginning can also match an empty prefix.
    private val byFirstTerm: Map<String, List<SqlDialectSourcePattern>>? =
        if (patterns.all { it.expression.parts.firstOrNull()?.optional == false }) {
            patterns
                .flatMap { pattern -> pattern.expression.parts.first().alternatives.map { it to pattern } }
                .groupBy({ it.first }, { it.second })
        } else {
            null
        }

    internal fun candidates(terms: List<String>): Collection<SqlDialectSourcePattern> {
        val index = byFirstTerm ?: return patterns
        if (terms.isEmpty()) return emptyList()
        return index[terms.first().lowercase()].orEmpty()
    }

    public fun matchPrefix(
        role: SqlDialectSourcePatternRole,
        terms: List<String>,
    ): Int? =
        candidates(terms)
            .asSequence()
            .filter { pattern -> role in pattern.roles }
            .mapNotNull { pattern -> pattern.expression.matchPrefix(terms) }
            .maxOrNull()

    public fun matches(
        role: SqlDialectSourcePatternRole,
        terms: List<String>,
    ): Boolean =
        matchPrefix(role, terms) != null

    public fun patternsFor(role: SqlDialectSourcePatternRole): Set<SqlDialectSourcePattern> =
        patterns.filterTo(mutableSetOf()) { pattern -> role in pattern.roles }

    override fun equals(other: Any?): Boolean =
        this === other ||
            other is SqlDialectSourcePatterns &&
            patterns == other.patterns &&
            blockPatterns == other.blockPatterns

    override fun hashCode(): Int = 31 * patterns.hashCode() + blockPatterns.hashCode()

    override fun toString(): String =
        "SqlDialectSourcePatterns(patterns=$patterns, blockPatterns=$blockPatterns)"

    public companion object {
        /**
         * Conservative fallback used by the source scanner when no known dialect preset applies.
         *
         * This is a broad SQL baseline, not a validation grammar.
         */
        public val SourceScannerDefault: SqlDialectSourcePatterns =
            SqlDialectSourcePatterns(
                patterns =
                    buildSet {
                        this += sourcePatterns(
                            "ALTER",
                            roles = setOf(StatementStart, SqlDelightStatementStart),
                        )
                        this += sourcePatterns(
                            "CREATE",
                            "DELETE",
                            "INSERT",
                            "SELECT",
                            "UPDATE",
                            "WITH",
                            roles = setOf(StatementStart, SqlDelightStatementStart),
                        )
                        this += sourcePatterns(
                            "DELETE",
                            "INSERT",
                            "SELECT",
                            "UPDATE",
                            roles = setOf(SqlDelightExecutableStatementStart),
                        )
                        this += sourcePatterns(
                            "DROP",
                            roles = setOf(StatementStart, SqlDelightStatementStart),
                        )
                        this += sourcePatterns(
                            "CREATE SELECT",
                            "CREATE WITH",
                            "INSERT SELECT",
                            "INSERT WITH",
                            "WITH DELETE",
                            "WITH INSERT",
                            "WITH SELECT",
                            "WITH UPDATE",
                            roles = setOf(StatementContinuation),
                        )
                        this += sourcePatterns(
                            "ALTER TABLE",
                            roles = setOf(AlterTableStatementStart),
                        )
                        this += sourcePatterns(
                            "ADD COLUMN",
                            roles = setOf(ColumnAddOperation),
                        )
                        this += sourcePatterns(
                            "ADD CONSTRAINT",
                            roles = setOf(ConstraintAddOperation),
                        )
                        this += sourcePatterns(
                            "ALTER COLUMN",
                            roles = setOf(ColumnAlterOperation),
                        )
                        this += sourcePatterns(
                            "SET NOT NULL",
                            roles = setOf(ColumnSetNotNullOperation),
                        )
                        this += sourcePatterns(
                            "CREATE INDEX",
                            "CREATE UNIQUE INDEX",
                            roles = setOf(CreateIndexStatementStart),
                        )
                        this += sourcePatterns(
                            "CREATE TABLE",
                            roles = setOf(CreateTableStatementStart),
                        )
                        this += sourcePatterns(
                            "BEGIN",
                            "START TRANSACTION",
                            roles = setOf(TransactionStartStatement),
                        )
                        this += sourcePatterns(
                            "COMMIT",
                            "END",
                            roles = setOf(TransactionEndStatement),
                        )
                        this += sourcePatterns(
                            "PRIMARY KEY",
                            roles = setOf(PrimaryKeyConstraint),
                        )
                        this += sourcePatterns(
                            "DEFAULT",
                            roles = setOf(DefaultValueClause),
                        )
                        this += sourcePatterns(
                            "CASE",
                            "CAST",
                            "COALESCE",
                            "COUNT",
                            "ELSE",
                            "END",
                            "FALSE",
                            "FILTER",
                            "FROM",
                            "NULL",
                            "OVER",
                            "THEN",
                            "TRUE",
                            "WHEN",
                            roles = setOf(AliasBoundary),
                        )
                        this += sourcePatterns(
                            "CROSS",
                            "EXCEPT",
                            "FULL",
                            "GROUP",
                            "HAVING",
                            "INNER",
                            "INTERSECT",
                            "JOIN",
                            "LEFT",
                            "LIMIT",
                            "NATURAL",
                            "OFFSET",
                            "ON",
                            "ORDER",
                            "RIGHT",
                            "UNION",
                            "USING",
                            "WHERE",
                            roles = setOf(TableReferenceBoundary),
                        )
                        this += sourcePatterns(
                            "CROSS",
                            "FULL",
                            "INNER",
                            "JOIN",
                            "LEFT",
                            "NATURAL",
                            "OUTER",
                            "RIGHT",
                            roles = setOf(JoinModifier),
                        )
                        this += sourcePatterns(
                            "BY",
                            "CROSS JOIN",
                            "EXCEPT",
                            "FETCH",
                            "FOR UPDATE",
                            "FROM",
                            "FULL [OUTER] JOIN",
                            "GROUP",
                            "GROUP BY",
                            "HAVING",
                            "INNER JOIN",
                            "INTERSECT",
                            "INTO",
                            "JOIN",
                            "LEFT [OUTER] JOIN",
                            "LIMIT",
                            "OFFSET",
                            "ON",
                            "ON CONFLICT",
                            "ORDER",
                            "ORDER BY",
                            "RETURNING",
                            "RIGHT [OUTER] JOIN",
                            "SET",
                            "UNION",
                            "USING",
                            "VALUES",
                            "WHERE",
                            "WINDOW",
                            roles = setOf(ClauseBoundary),
                        )
                        this += sourcePatterns(
                            "WHERE",
                            "HAVING",
                            "ON",
                            roles = setOf(PredicateStart),
                        )
                        this += sourcePatterns(
                            "FROM",
                            "GROUP BY",
                            "HAVING",
                            "LIMIT",
                            "OFFSET",
                            "ORDER BY",
                            "WHERE",
                            roles = setOf(MajorClauseStart),
                        )
                        this += sourcePatterns(
                            "EXCEPT",
                            "FETCH",
                            "GROUP",
                            "GROUP BY",
                            "HAVING",
                            "INTERSECT",
                            "LIMIT",
                            "OFFSET",
                            "ORDER",
                            "ORDER BY",
                            "UNION",
                            "WHERE",
                            "WINDOW",
                            roles = setOf(PredicateBoundary),
                        )
                        this += sourcePatterns(
                            "CROSS JOIN",
                            "EXCEPT",
                            "FETCH",
                            "FULL [OUTER] JOIN",
                            "GROUP",
                            "GROUP BY",
                            "HAVING",
                            "INNER JOIN",
                            "INTERSECT",
                            "JOIN",
                            "LEFT [OUTER] JOIN",
                            "LIMIT",
                            "NATURAL JOIN",
                            "NATURAL LEFT [OUTER] JOIN",
                            "OFFSET",
                            "ORDER",
                            "ORDER BY",
                            "RIGHT [OUTER] JOIN",
                            "UNION",
                            "WHERE",
                            "WINDOW",
                            roles = setOf(JoinConditionBoundary),
                        )
                        this += sourcePatterns(
                            "AND",
                            "OR",
                            roles = setOf(BooleanOperator),
                        )
                        this += sourcePatterns(
                            "EXCEPT",
                            "INTERSECT",
                            "UNION",
                            roles = setOf(SetOperator),
                        )
                        this += sourcePatterns(
                            "CHECK",
                            "COLLATE",
                            "CONSTRAINT",
                            "DEFAULT",
                            "GENERATED",
                            "NOT NULL",
                            "NULL",
                            "PRIMARY KEY",
                            "REFERENCES",
                            "UNIQUE",
                            roles = setOf(ColumnConstraintStart),
                        )
                        this += sourcePatterns(
                            "CHECK",
                            "CONSTRAINT",
                            "FOREIGN KEY",
                            "PRIMARY KEY",
                            "UNIQUE",
                            roles = setOf(TableConstraintStart),
                        )
                        this += sourcePatterns(
                            "EXCEPT",
                            "HAVING",
                            "INTERSECT",
                            "LIMIT",
                            "OFFSET",
                            "ORDER",
                            "ORDER BY",
                            "UNION",
                            "WHERE",
                            "WINDOW",
                            roles = setOf(GroupByBoundary),
                        )
                        this += sourcePatterns(
                            "EXCEPT",
                            "FETCH",
                            "INTERSECT",
                            "LIMIT",
                            "OFFSET",
                            "UNION",
                            "WHERE",
                            roles = setOf(OrderByBoundary),
                        )
                        this += sourcePatterns(
                            "ADD",
                            "ALTER",
                            "AND",
                            "AS",
                            "ASC",
                            "BETWEEN",
                            "BY",
                            "CASE",
                            "CHECK",
                            "COLUMN",
                            "CONSTRAINT",
                            "CREATE",
                            "DEFAULT",
                            "DELETE",
                            "DESC",
                            "DISTINCT",
                            "DROP",
                            "ELSE",
                            "END",
                            "EXISTS",
                            "FOREIGN",
                            "FROM",
                            "GROUP",
                            "HAVING",
                            "IN",
                            "INDEX",
                            "INNER",
                            "INSERT",
                            "INTO",
                            "IS",
                            "JOIN",
                            "KEY",
                            "LEFT",
                            "LIKE",
                            "LIMIT",
                            "NOT",
                            "ON",
                            "OR",
                            "ORDER",
                            "OUTER",
                            "PRIMARY",
                            "REFERENCES",
                            "RIGHT",
                            "SELECT",
                            "SET",
                            "TABLE",
                            "THEN",
                            "UNION",
                            "UNIQUE",
                            "UPDATE",
                            "VALUES",
                            "WHEN",
                            "WHERE",
                            roles = setOf(KeywordCaseTarget),
                        )
                        this += sourcePatterns(
                            "ABS",
                            "AVG",
                            "COALESCE",
                            "COUNT",
                            "DATE",
                            "DATETIME",
                            "GROUP_CONCAT",
                            "HEX",
                            "IFNULL",
                            "INSTR",
                            "JSON_EXTRACT",
                            "LENGTH",
                            "LOWER",
                            "LTRIM",
                            "MAX",
                            "MIN",
                            "NULLIF",
                            "RANDOM",
                            "REPLACE",
                            "ROUND",
                            "RTRIM",
                            "STRFTIME",
                            "SUBSTR",
                            "SUBSTRING",
                            "SUM",
                            "TIME",
                            "TRIM",
                            "TYPEOF",
                            "UPPER",
                            roles = setOf(CommonFunctionName),
                        )
                        this += sourcePatterns(
                            "IFNULL",
                            "NVL",
                            roles = setOf(CoalesceAlternativeFunction),
                        )
                        this += sourcePatterns(
                            "COALESCE",
                            "DATE",
                            "IFNULL",
                            "LOWER",
                            "SUBSTR",
                            "SUBSTRING",
                            "TRIM",
                            "UPPER",
                            roles = setOf(IndexUnfriendlyFunction),
                        )
                        this += sourcePatterns(
                            "BIGINT",
                            "BLOB",
                            "BOOL",
                            "BOOLEAN",
                            "CHAR",
                            "CLOB",
                            "DECIMAL",
                            "DOUBLE",
                            "FLOAT",
                            "INT",
                            "INTEGER",
                            "NUMERIC",
                            "REAL",
                            "SMALLINT",
                            "TEXT",
                            "TIMESTAMP",
                            "VARCHAR",
                            roles = setOf(DataTypeName),
                        )
                        this += sourcePatterns(
                            "ANY",
                            "BLOB",
                            "BOOLEAN",
                            "CHAR",
                            "CLOB",
                            "DATE",
                            "DATETIME",
                            "DECIMAL",
                            "DOUBLE",
                            "FLOAT",
                            "INT",
                            "INTEGER",
                            "NUMERIC",
                            "REAL",
                            "TEXT",
                            "TIME",
                            "TIMESTAMP",
                            "VARCHAR",
                            roles = setOf(SqlDelightMappableStorageTypeName),
                        )
                        this += sourcePatterns(
                            "SELECT",
                            roles = setOf(SelectListStart),
                        )
                        this += sourcePatterns(
                            "AND",
                            "ELSE",
                            "OR",
                            "OVER",
                            "PARTITION",
                            "RANGE",
                            "ROWS",
                            "THEN",
                            "WHEN",
                            roles = setOf(ExpressionContinuation),
                        )
                        this += sourcePatterns(
                            "OR",
                            "ORDER",
                            "ORDER BY",
                            "PARTITION",
                            "PARTITION BY",
                            "RANGE",
                            "ROWS",
                            roles = setOf(ParenthesizedExpressionContinuation),
                        )
                    },
            )

    }
}

/**
 * Parses source pattern [expressions] and attaches [roles] to each pattern.
 *
 * This is intended for dialect presets and custom dialect definitions that
 * extend or replace [SqlDialectSourcePatterns].
 */
public fun sourcePatterns(
    vararg expressions: String,
    roles: Set<SqlDialectSourcePatternRole>,
): Set<SqlDialectSourcePattern> =
    expressions
        .mapTo(mutableSetOf()) { expression ->
            SqlDialectSourcePattern(
                expression = SqlDialectSourcePatternExpression.parse(expression),
                roles = roles,
            )
        }

/**
 * Removes patterns whose expression exactly matches one of [expressions].
 *
 * This is useful for dialects that start from an existing preset and subtract
 * syntax that the target engine does not support.
 */
public fun Set<SqlDialectSourcePattern>.withoutExpressions(vararg expressions: String): Set<SqlDialectSourcePattern> {
    val removals = expressions.mapTo(mutableSetOf()) { expression -> SqlDialectSourcePatternExpression.parse(expression) }
    return filterTo(mutableSetOf()) { pattern -> pattern.expression !in removals }
}
