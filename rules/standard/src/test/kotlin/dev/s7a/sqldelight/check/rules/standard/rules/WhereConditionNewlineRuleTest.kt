package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.FixSafety
import kotlin.test.Test
import kotlin.test.assertEquals

class WhereConditionNewlineRuleTest {
    @Test
    fun `does not join predicates from sibling subqueries or split a CASE condition`() {
        WhereConditionNewlineRule().assertDiagnosticCount(
            """
            SELECT id
            FROM items
            WHERE EXISTS (SELECT 1 FROM tags WHERE active AND visible)
                AND EXISTS (SELECT 1 FROM categories WHERE archived OR hidden)
                AND CASE WHEN a AND b THEN 1 ELSE 0 END = 1;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `reports boolean operators sharing a line with predicates`() {
        val content =
            """
            selectPlayers:
            SELECT id
            FROM player
            WHERE active = 1 AND deleted_at IS NULL
              AND team_id IS NOT NULL;
            """.asSqlDelightFile()
        val diagnostics = WhereConditionNewlineRule().diagnostics(content)

        assertEquals(1, diagnostics.size)
        assertEquals(FixSafety.Safe, diagnostics.single().fixes.single().safety)
        WhereConditionNewlineRule().assertAllFixes(
            content,
            """
            selectPlayers:
            SELECT id
            FROM player
            WHERE active = 1
            AND deleted_at IS NULL
              AND team_id IS NOT NULL;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `accepts boolean operators on their own lines`() {
        WhereConditionNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT id
            FROM player
            WHERE active = 1
              AND deleted_at IS NULL
              AND team_id IS NOT NULL;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `ignores between and operator`() {
        WhereConditionNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT id
            FROM player
            WHERE score BETWEEN 1 AND 10
              AND active = 1;
            """.asSqlDelightFile(),
            0,
        )
    }
}
