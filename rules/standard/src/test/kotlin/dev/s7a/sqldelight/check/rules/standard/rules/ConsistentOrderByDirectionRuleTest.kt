package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.FixSafety
import kotlin.test.Test
import kotlin.test.assertEquals

class ConsistentOrderByDirectionRuleTest {
    @Test
    fun `does not insert ASC before an explicit USING operator`() {
        ConsistentOrderByDirectionRule().assertDiagnosticCount("SELECT id, name FROM items ORDER BY id DESC, name USING <;\n", 0)
    }

    @Test
    fun `only adds directions inside the window and after complete expressions`() {
        ConsistentOrderByDirectionRule().assertAllFixes(
            """
            SELECT
                ROW_NUMBER() OVER (
                    ORDER BY created_at DESC,
                        COALESCE(priority, 0) NULLS LAST, id
                ) AS position,
                name
            FROM items;
            """.asSqlDelightFile(),
            """
            SELECT
                ROW_NUMBER() OVER (
                    ORDER BY created_at DESC,
                        COALESCE(priority, 0) ASC NULLS LAST, id ASC
                ) AS position,
                name
            FROM items;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `does not append ASC to a comment or a window frame`() {
        ConsistentOrderByDirectionRule().assertAllFixes(
            """
            SELECT SUM(price) OVER (
                ORDER BY created_at DESC, "key" -- tie breaker
                ROWS BETWEEN 1 PRECEDING AND CURRENT ROW
            ) AS amount
            FROM items;
            """.asSqlDelightFile(),
            """
            SELECT SUM(price) OVER (
                ORDER BY created_at DESC, "key" ASC -- tie breaker
                ROWS BETWEEN 1 PRECEDING AND CURRENT ROW
            ) AS amount
            FROM items;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `reports mixed explicit and implicit order by directions`() {
        val content =
            """
            selectPlayers:
            SELECT id, name, score
            FROM player
            ORDER BY name, score DESC;
            """.asSqlDelightFile()
        val diagnostics = ConsistentOrderByDirectionRule().diagnostics(content)

        assertEquals(1, diagnostics.size)
        assertEquals(FixSafety.Safe, diagnostics.single().fixes.single().safety)
        ConsistentOrderByDirectionRule().assertAllFixes(
            content,
            """
            selectPlayers:
            SELECT id, name, score
            FROM player
            ORDER BY name ASC, score DESC;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `reports mixed order by directions in migration files`() {
        val diagnostics =
            ConsistentOrderByDirectionRule().diagnostics(
                """
                INSERT INTO player_rank_snapshot(player_id, score)
                SELECT id, score
                FROM player
                ORDER BY score DESC, id;
                """.asSqlDelightFile(),
                path = MIGRATION_SQM_PATH,
            )

        assertEquals(1, diagnostics.size)
    }

    @Test
    fun `accepts all explicit and all implicit directions`() {
        ConsistentOrderByDirectionRule().assertDiagnosticCount(
            """
            selectPlayersByName:
            SELECT id, name, score
            FROM player
            ORDER BY name, score;

            selectPlayersByScore:
            SELECT id, name, score
            FROM player
            ORDER BY score DESC, name ASC;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `stops order by at limit`() {
        ConsistentOrderByDirectionRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT id, name, score
            FROM player
            ORDER BY score DESC
            LIMIT 10;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `ignores comments strings and quoted identifiers`() {
        ConsistentOrderByDirectionRule().assertDiagnosticCount(
            """
            selectLiteral:
            -- ORDER BY name, score DESC
            SELECT 'ORDER BY name, score DESC', "ORDER", `BY`, [ORDER BY]
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }
}
