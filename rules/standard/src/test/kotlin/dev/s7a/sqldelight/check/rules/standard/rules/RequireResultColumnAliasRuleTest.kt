package dev.s7a.sqldelight.check.rules.standard.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class RequireResultColumnAliasRuleTest {
    @Test
    fun `AS inside a cast or subquery does not alias the containing expression`() {
        RequireResultColumnAliasRule().assertDiagnosticCount(
            """
            SELECT CAST(i.id AS TEXT), (SELECT MAX(t.price) AS high FROM tags AS t),
                COALESCE(i.price, 0) price, i.id, COUNT(*) AS "total"
            FROM items AS i;
            """.asSqlDelightFile(),
            2,
        )
    }

    @Test
    fun `reports computed result column without alias`() {
        val diagnostics =
            RequireResultColumnAliasRule().diagnostics(
                """
                selectStats:
                SELECT id, count(*), score + 1 AS next_score, max(score) max_score
                FROM player;
                """.asSqlDelightFile(),
            )

        assertEquals(1, diagnostics.size)
        assertEquals(2, diagnostics.single().range?.start?.line)
        assertEquals(0, diagnostics.single().fixes.size)
    }

    @Test
    fun `accepts simple columns and aliased computed columns`() {
        RequireResultColumnAliasRule().assertDiagnosticCount(
            """
            selectStats:
            SELECT id, player.name, count(*) AS score_count, score + 1 next_score
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `reports case expression without alias`() {
        RequireResultColumnAliasRule().assertDiagnosticCount(
            """
            selectBucket:
            SELECT CASE WHEN score > 0 THEN 1 ELSE 0 END
            FROM player;
            """.asSqlDelightFile(),
            1,
        )
    }
}
