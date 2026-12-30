package dev.s7a.sqldelight.check.api

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SqlDialectSourcePatternExpressionTest {
    @Test
    fun `role and source token matching agree for alternatives and optional leading terms`() {
        val role = SqlDialectSourcePatternRole.ClauseBoundary
        val alternatives = SqlDialectSourcePattern.parse("{LEFT|RIGHT} [OUTER] JOIN", role)
        val optional = SqlDialectSourcePattern.parse("[NATURAL] JOIN", role)
        for (patterns in listOf(setOf(alternatives), setOf(alternatives, optional))) {
            val dialect = SqlDialectSourcePatterns(patterns)
            for (sql in listOf("Left Outer Join", "RIGHT JOIN", "JOIN", "NATURAL JOIN", "OTHER")) {
                val terms = sql.split(" ")
                val expected = patterns.mapNotNull { it.expression.matchPrefix(terms) }.maxOrNull()
                assertEquals(expected, dialect.matchPrefix(role, terms), sql)
                assertEquals(expected, SqlSourceStructure.parse(sql, dialect).tokens.first().matchLength(role), sql)
            }
        }
        val optionalOnly = SqlDialectSourcePatterns(setOf(SqlDialectSourcePattern.parse("[ONLY]", role)))
        assertEquals(0, optionalOnly.matchPrefix(role, emptyList()))
    }

    @Test
    fun `parses required optional and alternative pattern parts`() {
        val expression = SqlDialectSourcePatternExpression.parse("FETCH {FIRST|NEXT} [ROW]")

        assertEquals(
            listOf(
                SqlDialectSourcePatternPart(setOf("fetch")),
                SqlDialectSourcePatternPart(setOf("first", "next")),
                SqlDialectSourcePatternPart(setOf("row"), optional = true),
            ),
            expression.parts,
        )
    }

    @Test
    fun `normalizes parsed pattern part alternatives`() {
        val expression = SqlDialectSourcePatternExpression.parse("LEFT [OUTER] JOIN")

        assertEquals(setOf("left"), expression.parts[0].alternatives)
        assertFalse(expression.parts[0].optional)
        assertEquals(setOf("outer"), expression.parts[1].alternatives)
        assertTrue(expression.parts[1].optional)
        assertEquals(setOf("join"), expression.parts[2].alternatives)
        assertFalse(expression.parts[2].optional)
    }

    @Test
    fun `matches required terms`() {
        val expression = SqlDialectSourcePatternExpression.parse("ORDER BY")

        assertEquals(2, expression.matchPrefix(listOf("order", "by", "name")))
        assertNull(expression.matchPrefix(listOf("order")))
    }

    @Test
    fun `matches optional terms`() {
        val expression = SqlDialectSourcePatternExpression.parse("LEFT [OUTER] JOIN")

        assertEquals(2, expression.matchPrefix(listOf("left", "join")))
        assertEquals(3, expression.matchPrefix(listOf("left", "outer", "join")))
    }

    @Test
    fun `matches term alternatives`() {
        val expression = SqlDialectSourcePatternExpression.parse("FETCH {FIRST|NEXT} [ROW]")

        assertEquals(2, expression.matchPrefix(listOf("fetch", "first", "10")))
        assertEquals(3, expression.matchPrefix(listOf("fetch", "next", "row", "only")))
        assertNull(expression.matchPrefix(listOf("fetch", "prior")))
    }

    @Test
    fun `matches optional term alternatives`() {
        val expression = SqlDialectSourcePatternExpression.parse("FETCH {FIRST|NEXT} [ROW|ROWS]")

        assertEquals(2, expression.matchPrefix(listOf("fetch", "first", "10")))
        assertEquals(3, expression.matchPrefix(listOf("fetch", "next", "row", "only")))
        assertEquals(3, expression.matchPrefix(listOf("fetch", "next", "rows", "only")))
        assertEquals(2, expression.matchPrefix(listOf("fetch", "next", "rowz", "only")))
    }

    @Test
    fun `source patterns choose longest prefix for role`() {
        val sourcePatterns =
            SqlDialectSourcePatterns(
                patterns =
                    setOf(
                        SqlDialectSourcePattern.parse("ORDER", SqlDialectSourcePatternRole.ClauseBoundary),
                        SqlDialectSourcePattern.parse("ORDER BY", SqlDialectSourcePatternRole.ClauseBoundary),
                    ),
            )

        assertEquals(2, sourcePatterns.matchPrefix(SqlDialectSourcePatternRole.ClauseBoundary, listOf("order", "by", "name")))
    }

    @Test
    fun `source pattern helpers support custom dialect definitions`() {
        val sourcePatterns =
            SqlDialectSourcePatterns(
                patterns =
                    SqlDialectSourcePatterns.SourceScannerDefault.patterns
                        .withoutExpressions("RIGHT [OUTER] JOIN") +
                        sourcePatterns(
                            "QUALIFY",
                            roles = setOf(SqlDialectSourcePatternRole.ClauseBoundary),
                        ),
            )

        assertNull(sourcePatterns.matchPrefix(SqlDialectSourcePatternRole.ClauseBoundary, listOf("right", "join", "team")))
        assertEquals(1, sourcePatterns.matchPrefix(SqlDialectSourcePatternRole.ClauseBoundary, listOf("qualify", "rank")))
    }

    @Test
    fun `source pattern helper attaches roles to every parsed expression`() {
        val patterns =
            sourcePatterns(
                "ORDER BY",
                "FETCH {FIRST|NEXT}",
                roles = setOf(SqlDialectSourcePatternRole.ClauseBoundary, SqlDialectSourcePatternRole.OrderByBoundary),
            )

        assertEquals(
            setOf(
                SqlDialectSourcePattern.parse(
                    "ORDER BY",
                    SqlDialectSourcePatternRole.ClauseBoundary,
                    SqlDialectSourcePatternRole.OrderByBoundary,
                ),
                SqlDialectSourcePattern.parse(
                    "FETCH {FIRST|NEXT}",
                    SqlDialectSourcePatternRole.ClauseBoundary,
                    SqlDialectSourcePatternRole.OrderByBoundary,
                ),
            ),
            patterns,
        )
    }

    @Test
    fun `without expressions removes matching parsed expressions only`() {
        val patterns =
            setOf(
                SqlDialectSourcePattern.parse("RIGHT", SqlDialectSourcePatternRole.TableReferenceBoundary),
                SqlDialectSourcePattern.parse("RIGHT [OUTER] JOIN", SqlDialectSourcePatternRole.ClauseBoundary),
                SqlDialectSourcePattern.parse("LEFT [OUTER] JOIN", SqlDialectSourcePatternRole.ClauseBoundary),
            )

        assertEquals(
            setOf(
                SqlDialectSourcePattern.parse("RIGHT", SqlDialectSourcePatternRole.TableReferenceBoundary),
                SqlDialectSourcePattern.parse("LEFT [OUTER] JOIN", SqlDialectSourcePatternRole.ClauseBoundary),
            ),
            patterns.withoutExpressions("RIGHT [OUTER] JOIN"),
        )
    }

    @Test
    fun `default source scanner keeps standard rule oriented roles populated`() {
        val roles =
            listOf(
                SqlDialectSourcePatternRole.AliasBoundary,
                SqlDialectSourcePatternRole.TableReferenceBoundary,
                SqlDialectSourcePatternRole.JoinModifier,
                SqlDialectSourcePatternRole.StatementStart,
                SqlDialectSourcePatternRole.SqlDelightStatementStart,
                SqlDialectSourcePatternRole.SqlDelightExecutableStatementStart,
                SqlDialectSourcePatternRole.StatementContinuation,
                SqlDialectSourcePatternRole.SelectListStart,
                SqlDialectSourcePatternRole.ClauseBoundary,
                SqlDialectSourcePatternRole.MajorClauseStart,
                SqlDialectSourcePatternRole.PredicateStart,
                SqlDialectSourcePatternRole.PredicateBoundary,
                SqlDialectSourcePatternRole.JoinConditionBoundary,
                SqlDialectSourcePatternRole.BooleanOperator,
                SqlDialectSourcePatternRole.SetOperator,
                SqlDialectSourcePatternRole.ColumnConstraintStart,
                SqlDialectSourcePatternRole.TableConstraintStart,
                SqlDialectSourcePatternRole.GroupByBoundary,
                SqlDialectSourcePatternRole.OrderByBoundary,
                SqlDialectSourcePatternRole.KeywordCaseTarget,
                SqlDialectSourcePatternRole.CommonFunctionName,
                SqlDialectSourcePatternRole.CoalesceAlternativeFunction,
                SqlDialectSourcePatternRole.IndexUnfriendlyFunction,
                SqlDialectSourcePatternRole.DataTypeName,
                SqlDialectSourcePatternRole.SqlDelightMappableStorageTypeName,
                SqlDialectSourcePatternRole.ExpressionContinuation,
                SqlDialectSourcePatternRole.ParenthesizedExpressionContinuation,
            )

        roles.forEach { role ->
            assertTrue(
                SqlDialectSourcePatterns.SourceScannerDefault.patternsFor(role).isNotEmpty(),
                "Expected default source scanner patterns for $role",
            )
        }
    }
}
