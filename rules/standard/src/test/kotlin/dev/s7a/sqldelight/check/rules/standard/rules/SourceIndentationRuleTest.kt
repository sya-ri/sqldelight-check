package dev.s7a.sqldelight.check.rules.standard.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class SourceIndentationRuleTest {
    @Test
    fun `restores column and statement indentation after references and index expressions`() {
        assertIndentation(
            """
            CREATE TABLE notes (
                id INTEGER PRIMARY KEY,
                parent_id INTEGER
                    REFERENCES notes (id)
                    ON DELETE CASCADE
                    ON UPDATE CASCADE,
                title TEXT
            );

            CREATE UNIQUE INDEX notes_by_title
                ON notes (
                    LOWER(
                        title
                    ),
                    parent_id
                )
            WHERE title IS NOT NULL;

            SELECT id
            FROM notes;
            """,
        )
    }

    @Test
    fun `aligns window clauses and resets before a write following a CTE`() {
        assertIndentation(
            """
            WITH ranked AS (
                SELECT
                    id,
                    ROW_NUMBER() OVER (
                        PARTITION BY kind
                        ORDER BY
                            created_at DESC,
                            id ASC
                        ROWS BETWEEN 1 PRECEDING AND CURRENT ROW
                    ) AS position,
                    name
                FROM items
            )
            INSERT INTO results (id, name)
            SELECT id, name
            FROM ranked
            WHERE position = 1;
            """,
        )
    }

    @Test
    fun `restores indentation after column checks without treating values as constraints`() {
        assertIndentation(
            """
            CREATE TABLE items (
                id INTEGER PRIMARY KEY,
                price INTEGER
                    CHECK (
                        price IS NULL
                            OR price >= 0
                    ),
                title TEXT
            );

            SELECT
                COALESCE(
                    price,
                    NULL
                ) AS cost
            FROM items;
            """,
        )
    }

    @Test
    fun `closing parentheses return to the level of the line that opened them`() {
        assertIndentation(
            """
            findBooks:
            SELECT
                COALESCE(
                    NULLIF(
                        title,
                        ''
                    ),
                    :fallback
                ) AS display_title,
                "order"
            FROM books
            WHERE (
                status = :status
                OR (
                    status IS NULL
                    AND visible = 1
                )
            )
                AND (
                    price > :price
                    OR price IS NULL
                )
            ORDER BY title;
            """,
        )
    }

    @Test
    fun `nested subqueries restore the enclosing select predicate and next statement`() {
        assertIndentation(
            """
            findItems:
            SELECT
                (
                    SELECT MAX(price)
                    FROM prices
                    WHERE item_id = i.id
                ) AS price,
                i.name
            FROM (
                SELECT id, name
                FROM (
                    SELECT id, name
                    FROM items
                ) AS source
                WHERE active = 1
            ) AS i
            WHERE EXISTS (
                SELECT 1
                FROM details AS d
                WHERE d.item_id = i.id
                    AND EXISTS (
                        SELECT 1
                        FROM tags
                        WHERE detail_id = d.id
                    )
            )
                AND i.id > :after
            ORDER BY i.name;

            findAll:
            SELECT id
            FROM items;
            """,
        )
    }

    @Test
    fun `nested case expressions return to each case and then the select list`() {
        assertIndentation(
            """
            SELECT
                CASE
                    WHEN enabled
                    THEN
                        CASE
                            WHEN archived
                            THEN 'archived'
                            ELSE 'active'
                        END
                    ELSE 'disabled'
                END AS state,
                name
            FROM items;
            """,
        )
    }

    @Test
    fun `keeps sibling CTEs aligned and restores the outer statement`() {
        assertIndentation(
            """
            WITH
                first_set AS (
                    SELECT id
                    FROM items
                ),
                second_set AS (
                    SELECT id
                    FROM first_set
                )
            SELECT id
            FROM second_set;
            """,
        )
    }

    @Test
    fun `indents grouped statements and resets after the closing brace`() {
        assertIndentation(
            """
            saveAndRead {
                INSERT INTO items (
                    id,
                    name
                )
                VALUES (
                    :id,
                    COALESCE(
                        :name,
                        'unknown'
                    )
                );
                SELECT id
                FROM items
                WHERE id = :id;
            }

            readAll:
            SELECT id
            FROM items;
            """,
        )
    }

    @Test
    fun `does not reindent text inside multiline literals and comments`() {
        val sql =
            """
            SELECT
                'first line
            :not_a_bind
            ''quoted''
            last line' AS note,
                /* (
            :not_a_bind
            ) */
                :value AS value
            FROM items;
            """.asSqlDelightFile()

        SourceIndentationRule().assertDiagnosticCount(sql, 0)
    }

    private fun assertIndentation(sql: String) {
        val expected = sql.asSqlDelightFile()
        val rule = SourceIndentationRule()
        val unindented = expected.lines().joinToString("\n") { it.trimStart() }
        assertEquals(expected, rule.applyAllFixes(unindented))
        val overindented = expected.lines().joinToString("\n") { if (it.isBlank()) it else "\t    $it" }
        assertEquals(expected, rule.applyAllFixes(overindented))
        rule.assertDiagnosticCount(expected, 0)
    }

    @Test
    fun `fixes indentation for complex multiline query layout`() {
        val input =
            """
            selectComplex:
            SELECT id,
            name,
              CASE
            WHEN EXISTS (
            SELECT 1
               FROM orders
            WHERE orders.account_id = player.id
            AND orders.deleted_at IS NULL
            ) THEN 'active'
            ELSE 'inactive'
            END AS state
              FROM player
            WHERE active = 1
            AND (
            score > 10
             OR score IS NULL
            )
               ORDER BY name,
            id;
            """.asSqlDelightFile()

        val expected =
            """
            selectComplex:
            SELECT id,
                name,
                CASE
                    WHEN EXISTS (
                        SELECT 1
                        FROM orders
                        WHERE orders.account_id = player.id
                            AND orders.deleted_at IS NULL
                    ) THEN 'active'
                    ELSE 'inactive'
                END AS state
            FROM player
            WHERE active = 1
                AND (
                    score > 10
                    OR score IS NULL
                )
            ORDER BY name,
                id;
            """.asSqlDelightFile()

        assertEquals(expected, SourceIndentationRule().applyAllFixes(input))
    }

    @Test
    fun `accepts one line statements`() {
        SourceIndentationRule().assertDiagnosticCount("SELECT id FROM player WHERE id = ?;", 0)
    }

    @Test
    fun `fixes multiline exists predicate subquery indentation`() {
        val input =
            """
            SELECT EXISTS(
            SELECT 1
            FROM accounts
            WHERE email = :email
            );
            """.asSqlDelightFile()

        val expected =
            """
            SELECT EXISTS(
                SELECT 1
                FROM accounts
                WHERE email = :email
            );
            """.asSqlDelightFile()

        assertEquals(expected, SourceIndentationRule().applyAllFixes(input))
    }

    @Test
    fun `uses configured indentation size`() {
        val input =
            """
            SELECT id,
            name
            FROM player
            WHERE active = 1
            AND (
            score > 10
            OR score IS NULL
            );
            """.asSqlDelightFile()

        val expected =
            """
            SELECT id,
              name
            FROM player
            WHERE active = 1
              AND (
                score > 10
                OR score IS NULL
              );
            """.asSqlDelightFile()

        assertEquals(expected, SourceIndentationRule().applyAllFixes(input, options = mapOf("indentSize" to "2")))
    }

    @Test
    fun `aligns query body from the file base indentation`() {
        val input =
            """
            selectById:
              SELECT id,
            name
              FROM player
            """.asSqlDelightFile()

        val expected =
            """
            selectById:
            SELECT id,
                name
            FROM player
            """.asSqlDelightFile()

        assertEquals(expected, SourceIndentationRule().applyAllFixes(input))
    }

    @Test
    fun `fixes table and check constraint indentation`() {
        val input =
            """
            CREATE TABLE sample (
            id uuid NOT NULL PRIMARY KEY,
               reason TEXT NOT NULL,
            detail TEXT,
              CHECK (
            (reason = 'OTHER' AND detail IS NOT NULL AND detail != '')
            OR (reason != 'OTHER' AND detail IS NULL)
              )
                );
            """.asSqlDelightFile()

        val expected =
            """
            CREATE TABLE sample (
                id uuid NOT NULL PRIMARY KEY,
                reason TEXT NOT NULL,
                detail TEXT,
                CHECK (
                    (reason = 'OTHER' AND detail IS NOT NULL AND detail != '')
                        OR (reason != 'OTHER' AND detail IS NULL)
                )
            );
            """.asSqlDelightFile()

        assertEquals(expected, SourceIndentationRule().applyAllFixes(input))
    }

    @Test
    fun `accepts multiline insert column and values lists`() {
        val input =
            """
            insertItem:
            INSERT INTO items (
                id,
                name,
                description
            )
            VALUES (
                :id,
                :name,
                :description
            );
            """.asSqlDelightFile()

        SourceIndentationRule().assertDiagnosticCount(input, 0)
    }

    @Test
    fun `accepts multiline insert with on conflict`() {
        val input =
            """
            insertItem:
            INSERT INTO items (
                id,
                name,
                description
            )
            VALUES (
                :id,
                :name,
                :description
            )
            ON CONFLICT (id) DO NOTHING;
            """.asSqlDelightFile()

        SourceIndentationRule().assertDiagnosticCount(input, 0)
    }

    @Test
    fun `accepts indented create index target table line`() {
        val input =
            """
            CREATE TABLE sample_items (
                id UUID NOT NULL PRIMARY KEY,
                owner_id TEXT NOT NULL,
                name TEXT AS com.example.NonEmptyString NOT NULL
                    CHECK (name != ''),
                created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
            );

            CREATE INDEX sample_items_owner_created_at_idx
                ON sample_items (owner_id, created_at DESC);
            """.asSqlDelightFile()

        SourceIndentationRule().assertDiagnosticCount(input, 0)
    }

    @Test
    fun `accepts mapped types in create table constraints`() {
        val input =
            """
            CREATE TABLE items (
                id UUID AS kotlin.uuid.Uuid NOT NULL PRIMARY KEY,
                name TEXT AS com.example.NonEmptyString NOT NULL,
                PRIMARY KEY (id, name)
            );
            """.asSqlDelightFile()

        SourceIndentationRule().assertDiagnosticCount(input, 0)
    }

    @Test
    fun `accepts mapped types with multiline check constraints`() {
        val input =
            """
            CREATE TABLE items (
                id UUID AS kotlin.uuid.Uuid NOT NULL PRIMARY KEY,
                name TEXT AS com.example.NonEmptyString NOT NULL
                    CHECK (name <> '')
            );
            """.asSqlDelightFile()

        SourceIndentationRule().assertDiagnosticCount(input, 0)
    }

    @Test
    fun `accepts composite primary key after cascading reference column`() {
        val input =
            """
            CREATE TABLE sample_parent (
                id UUID NOT NULL PRIMARY KEY
            );

            CREATE TABLE sample_children (
                parent_id UUID NOT NULL REFERENCES sample_parent (id) ON DELETE CASCADE,
                code TEXT NOT NULL,
                PRIMARY KEY (parent_id, code)
            );
            """.asSqlDelightFile()

        assertEquals(
            emptyList(),
            SourceIndentationRule().diagnostics(input).map { diagnostic -> diagnostic.range },
        )
    }

    @Test
    fun `accepts multiline generic mapped types in create table columns`() {
        val input =
            """
            CREATE TABLE example (
                display_primary_codes TEXT[]
                    AS kotlin.collections.List<com.example.domain.PrimaryCode> NOT NULL DEFAULT '{}',
                display_secondary_codes TEXT[]
                    AS kotlin.collections.Map<kotlin.String, kotlin.collections.List<com.example.domain.SecondaryCode>> NOT NULL
            );
            """.asSqlDelightFile()

        assertEquals(
            emptyList(),
            SourceIndentationRule().diagnostics(input).map { diagnostic -> diagnostic.range },
        )
    }
}
