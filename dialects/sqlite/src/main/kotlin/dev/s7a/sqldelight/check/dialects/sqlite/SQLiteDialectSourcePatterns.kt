package dev.s7a.sqldelight.check.dialects.sqlite

import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.DataTypeName
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.KeywordCaseTarget
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SqlDelightExecutableStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.SqlDelightStatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.StatementContinuation
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatternRole.StatementStart
import dev.s7a.sqldelight.check.api.SqlDialectSourcePatterns
import dev.s7a.sqldelight.check.api.sourcePatterns
import dev.s7a.sqldelight.check.api.withoutExpressions

/**
 * Source scanner patterns for SQLDelight's SQLite dialects.
 */
public val SQLiteDialectSourcePatterns: SqlDialectSourcePatterns =
    SqlDialectSourcePatterns(
        patterns =
            buildSet {
                this += SqlDialectSourcePatterns.SourceScannerDefault.patterns
                    .withoutExpressions("FULL", "RIGHT")
                    .withoutExpressions("FULL [OUTER] JOIN", "RIGHT [OUTER] JOIN")
                this += sourcePatterns(
                    "ANALYZE",
                    "ATTACH",
                    "BEGIN",
                    "COMMIT",
                    "DETACH",
                    "END",
                    "EXPLAIN",
                    "PRAGMA",
                    "REINDEX",
                    "RELEASE",
                    "REPLACE",
                    "ROLLBACK",
                    "SAVEPOINT",
                    "VACUUM",
                    roles = setOf(StatementStart, SqlDelightStatementStart),
                )
                this += sourcePatterns("REPLACE", roles = setOf(SqlDelightExecutableStatementStart))
                this += sourcePatterns("REPLACE INTO", roles = setOf(ReplaceIntoStatementStart))
                this += sourcePatterns("INSERT REPLACE", "WITH REPLACE", roles = setOf(StatementContinuation))
                this += sourcePatterns("INSERT OR REPLACE", roles = setOf(InsertOrReplaceStatementStart))
                this += sourcePatterns("ON CONFLICT", roles = setOf(OnConflictClause))
                this += sourcePatterns("DO UPDATE", roles = setOf(DoUpdateClause))
                this += sourcePatterns("PRAGMA FOREIGN_KEYS", roles = setOf(ForeignKeysPragmaStatementStart))
                this += sourcePatterns("OFF", roles = setOf(ForeignKeysOffValue))
                this += sourcePatterns("ON", roles = setOf(ForeignKeysOnValue))
                this += sourcePatterns(
                    "CONFLICT",
                    "DO",
                    "EXCLUDED",
                    "FAIL",
                    "IGNORE",
                    "REPLACE",
                    "ROLLBACK",
                    roles = setOf(KeywordCaseTarget),
                )
                this += sourcePatterns(
                    "ALTER COLUMN",
                    "ADD CONSTRAINT",
                    "DROP CONSTRAINT",
                    roles = setOf(ComplexAlterTableOperation),
                )
                this += sourcePatterns("AUTOINCREMENT", roles = setOf(AutoincrementKeyword))
                this += sourcePatterns("BIGINT", "INT", "LONG", roles = setOf(NonIntegerRowidPrimaryKeyType))
                this += sourcePatterns("WITHOUT ROWID", roles = setOf(WithoutRowidClause))
                this += sourcePatterns("FTS5", "JSON", roles = setOf(DataTypeName))
            },
    )
