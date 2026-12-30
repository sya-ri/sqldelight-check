package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.FixSafety
import kotlin.test.Test
import kotlin.test.assertEquals

class RequireColumnAliasAsRuleTest {
    @Test
    fun `never inserts AS into a qualified name or the last operand`() {
        val input =
            """
            SELECT i.id, i.price + i.tax, price + tax, CAST(i.id AS TEXT), i.name title
            FROM items AS i;
            """.asSqlDelightFile()

        RequireColumnAliasAsRule().assertAllFixes(input, input.replace("i.name title", "i.name AS title"))
    }

    @Test
    fun `reports implicit result aliases`() {
        val content =
            """
            selectStats:
            SELECT count(*) total, score + 1 next_score
            FROM player;
            """.asSqlDelightFile()
        val diagnostics = RequireColumnAliasAsRule().diagnostics(content)

        assertEquals(2, diagnostics.size)
        assertEquals("Column aliases should use AS.", diagnostics.first().message)
        assertEquals(FixSafety.Unsafe, diagnostics.first().fixes.single().safety)
        RequireColumnAliasAsRule().assertAllFixes(
            content,
            """
            selectStats:
            SELECT count(*) AS total, score + 1 AS next_score
            FROM player;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `accepts explicit result aliases`() {
        RequireColumnAliasAsRule().assertDiagnosticCount(
            """
            selectStats:
            SELECT count(*) AS total, score + 1 AS next_score
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `ignores unaliased simple columns and computed expressions`() {
        RequireColumnAliasAsRule().assertDiagnosticCount(
            """
            selectStats:
            SELECT id, score + 1
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `tracks nested select aliases independently`() {
        RequireColumnAliasAsRule().assertDiagnosticCount(
            """
            selectStats:
            SELECT total
            FROM (
              SELECT count(*) total
              FROM player
            ) AS ranked;
            """.asSqlDelightFile(),
            1,
        )
    }
}
