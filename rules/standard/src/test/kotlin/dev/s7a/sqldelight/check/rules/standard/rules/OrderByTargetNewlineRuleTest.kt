package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.FixSafety
import kotlin.test.Test
import kotlin.test.assertEquals

class OrderByTargetNewlineRuleTest {
    @Test
    fun `order by lists end at the closing parenthesis of each subquery`() {
        OrderByTargetNewlineRule().assertDiagnosticCount(
            """
            SELECT id
            FROM (
                SELECT id FROM items ORDER BY a, b
            ) AS x
            WHERE id IN (
                SELECT id FROM categories ORDER BY c, d
            );
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `reports multiline order by list with multiple targets on one line`() {
        val content =
            """
            selectPlayers:
            SELECT id, name, age
            FROM player
            ORDER BY name, age,
              id;
            """.asSqlDelightFile()
        val diagnostics = OrderByTargetNewlineRule().diagnostics(content)

        assertEquals(1, diagnostics.size)
        assertEquals(FixSafety.Safe, diagnostics.single().fixes.single().safety)
        OrderByTargetNewlineRule().assertAllFixes(
            content,
            """
            selectPlayers:
            SELECT id, name, age
            FROM player
            ORDER BY
            name,
            age,
              id;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `accepts one order by target per line`() {
        OrderByTargetNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT id, name, age
            FROM player
            ORDER BY
              name,
              age,
              id;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `accepts single line order by lists`() {
        OrderByTargetNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT id, name, age FROM player ORDER BY name, age;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `ignores commas in nested expressions`() {
        OrderByTargetNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT id, name, age
            FROM player
            ORDER BY
              COALESCE(name, 'missing'),
              age;
            """.asSqlDelightFile(),
            0,
        )
    }
}
