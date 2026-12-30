package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.FixSafety
import kotlin.test.Test
import kotlin.test.assertEquals

class NoLeadingCommaRuleTest {
    @Test
    fun `list newline rules leave a leading comma with its item`() {
        val query =
            """
            WITH
                a AS (SELECT id, name FROM items)
                , b AS (SELECT id, name FROM a)
            SELECT
                id
                , name
            FROM b
            GROUP BY
                id
                , name
            ORDER BY
                id
                ,name;
            """.asSqlDelightFile()
        val rules = listOf(CteNewlineRule(), SelectTargetNewlineRule(), GroupByTargetNewlineRule(), OrderByTargetNewlineRule())
        for (rule in rules) {
            assertEquals(emptyList(), rule.diagnostics(query), rule.id.toString())
        }
        NoLeadingCommaRule().assertDiagnosticCount(query, 4)
        InsertValuesNewlineRule().assertDiagnosticCount(
            "INSERT INTO items (\n    id\n    , name\n) VALUES (\n    :id\n    , :name\n);\n",
            0,
        )
    }

    @Test
    fun `moves a standalone comma before comments without leaving an empty line`() {
        val input = "SELECT\r\n    id -- keep\r\n    /* next */\r\n    ,\r\n    name\r\nFROM items;\r\n"
        val expected = "SELECT\r\n    id, -- keep\r\n    /* next */\r\n    name\r\nFROM items;\r\n"

        NoLeadingCommaRule().assertAllFixes(input, expected)
        SelectCommaLinePositionRule().assertAllFixes(input, expected)
    }

    @Test
    fun `keeps a comma outside a line comment after a quoted expression`() {
        val input = "SELECT\n    '--' -- literal\n    , name\nFROM items;\n"
        val expected = "SELECT\n    '--', -- literal\n     name\nFROM items;\n"

        NoLeadingCommaRule().assertAllFixes(input, expected)
        SelectCommaLinePositionRule().assertAllFixes(input, expected)
    }

    @Test
    fun `reports line-leading commas in sq queries`() {
        val content =
            """
            selectNames:
            SELECT id
              , name
              , score
            FROM player;
            """.asSqlDelightFile()
        val diagnostics = NoLeadingCommaRule().diagnostics(content)

        assertEquals(2, diagnostics.size)
        assertEquals(FixSafety.Unsafe, diagnostics.first().fixes.single().safety)
        NoLeadingCommaRule().assertAllFixes(
            content,
            """
            selectNames:
            SELECT id,
               name,
               score
            FROM player;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `reports line-leading commas in migration files`() {
        NoLeadingCommaRule().assertDiagnosticCount(
            """
            CREATE TABLE player (
              id INTEGER NOT NULL
              , name TEXT NOT NULL
            );
            """.asSqlDelightFile(),
            1,
            path = MIGRATION_SQM_PATH,
        )
    }

    @Test
    fun `accepts trailing commas and single line sql`() {
        NoLeadingCommaRule().assertDiagnosticCount(
            """
            selectNames:
            SELECT id,
              name,
              score
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
        NoLeadingCommaRule().assertDiagnosticCount("SELECT id, name FROM player;", 0)
    }

    @Test
    fun `ignores comments strings and quoted identifiers`() {
        NoLeadingCommaRule().assertDiagnosticCount(
            """
            selectLiteral:
            -- , name
            SELECT ', name', ", name", `, name`, [, name]
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }
}
