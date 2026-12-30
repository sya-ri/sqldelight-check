package dev.s7a.sqldelight.check.rules.standard.rules

import dev.s7a.sqldelight.check.api.FixSafety
import kotlin.test.Test
import kotlin.test.assertEquals

class SelectTargetNewlineRuleTest {
    @Test
    fun `does not add a second line break when a modifier already starts the first target line`() {
        for (modifier in listOf("DISTINCT", "ALL")) {
            SelectTargetNewlineRule().assertAllFixes(
                "SELECT\n    $modifier id, name,\n    price\nFROM items;\n",
                "SELECT\n    $modifier id,\nname,\n    price\nFROM items;\n",
            )
        }
    }

    @Test
    fun `a SELECT without FROM cannot borrow the FROM of a sibling subquery`() {
        SelectTargetNewlineRule().assertDiagnosticCount(
            """
            WITH a AS (SELECT 1 AS id),
                 b AS (SELECT id, name FROM items)
            SELECT name FROM b;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `recognizes targets without FROM and bind names that look like clauses`() {
        for (suffix in listOf(" FROM items", "")) {
            SelectTargetNewlineRule().assertAllFixes(
                "SELECT :from AS origin, :order AS ordering,\n    :limit AS maximum$suffix;\n",
                "SELECT\n:from AS origin,\n:order AS ordering,\n    :limit AS maximum$suffix;\n",
            )
        }
    }

    @Test
    fun `leaves DISTINCT ON parentheses on the SELECT line`() {
        SelectTargetNewlineRule().assertAllFixes(
            """
            SELECT DISTINCT ON (id, version) id,
                version
            FROM items;
            """.asSqlDelightFile(),
            """
            SELECT DISTINCT ON (id, version)
            id,
                version
            FROM items;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `keeps SELECT modifiers and trailing comments attached when moving targets`() {
        SelectTargetNewlineRule().assertAllFixes(
            """
            SELECT DISTINCT id, -- stable key
                name, category
            FROM items;
            """.asSqlDelightFile(),
            """
            SELECT DISTINCT
            id, -- stable key
                name,
            category
            FROM items;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `reports multiline select list with multiple targets on the select line`() {
        val content =
            """
            selectPlayers:
            SELECT id, name,
              age
            FROM player;
            """.asSqlDelightFile()
        val diagnostics = SelectTargetNewlineRule().diagnostics(content)

        assertEquals(1, diagnostics.size)
        assertEquals(FixSafety.Safe, diagnostics.single().fixes.single().safety)
        SelectTargetNewlineRule().assertAllFixes(
            content,
            """
            selectPlayers:
            SELECT
            id,
            name,
              age
            FROM player;
            """.asSqlDelightFile(),
        )
    }

    @Test
    fun `reports multiline select list with two targets on one line`() {
        SelectTargetNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT
              id, name,
              age
            FROM player;
            """.asSqlDelightFile(),
            1,
        )
    }

    @Test
    fun `accepts one target per line`() {
        SelectTargetNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT
              id,
              name,
              age
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `accepts single line select lists`() {
        SelectTargetNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT id, name, age FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }

    @Test
    fun `ignores commas in nested expressions`() {
        SelectTargetNewlineRule().assertDiagnosticCount(
            """
            selectPlayers:
            SELECT
              COALESCE(name, 'missing') AS displayName,
              age
            FROM player;
            """.asSqlDelightFile(),
            0,
        )
    }
}
