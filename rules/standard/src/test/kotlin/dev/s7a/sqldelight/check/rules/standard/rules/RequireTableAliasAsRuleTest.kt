package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.FixSafety
import kotlin.test.Test
import kotlin.test.assertEquals

class RequireTableAliasAsRuleTest {
    @Test
    fun `a sibling SELECT cannot be the alias of the first subquery table`() {
        val input =
            """
            SELECT
                (SELECT MAX(id) FROM items) AS highest,
                (SELECT MIN(id) FROM tags t) AS lowest
            FROM stock;
            """.asSqlDelightFile()

        RequireTableAliasAsRule().assertAllFixes(input, input.replace("tags t", "tags AS t"))
    }

    @Test
    fun `reports implicit table aliases`() {
        val content =
            """
            selectPlayers:
            SELECT p.id
            FROM player p
            JOIN team t ON t.id = p.team_id;
            """.asSqlDelightFile()
        val diagnostics = RequireTableAliasAsRule().diagnostics(content)

        assertEquals(2, diagnostics.size)
        assertEquals("Table aliases should use AS.", diagnostics.first().message)
        assertEquals(FixSafety.Unsafe, diagnostics.first().fixes.single().safety)
        RequireTableAliasAsRule().assertAllFixes(
            content,
            """
            selectPlayers:
            SELECT p.id
            FROM player AS p
            JOIN team AS t ON t.id = p.team_id;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `reports implicit subquery aliases`() {
        RequireTableAliasAsRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT ranked.id
            FROM (SELECT id FROM player) ranked;
            """.asSqlDelightFile(),
            1,
        )
    }

    @Test
    fun `accepts explicit aliases and unaliased tables`() {
        RequireTableAliasAsRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT p.id, team.name
            FROM player AS p
            JOIN team ON team.id = p.team_id;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `ignores comments and strings`() {
        RequireTableAliasAsRule().assertDiagnosticCount(
            """
            selectPlayers:
            -- FROM player p
            SELECT 'FROM player p'
            FROM player AS p;
            """.asSqlDelightFile(),
            0,
        )
    }
}
