# Standard rules

These checks apply across SQLDelight dialects. A rule marked **On** runs when the analyzed file and
statement match its scope. To opt into a rule marked **Off**, set `enabled` for its full ID.

```kotlin
sqldelightCheck {
    rules {
        rule("standard:keyword-case") {
            enabled.set(true)
        }
    }
}
```

Run `./gradlew sqldelightCheck` to inspect diagnostics. Use `./gradlew sqldelightFix` to apply safe fixes.
Unsafe fixes require `sqldelightCheck { fix { unsafe.set(true) } }`. Review changes before committing them.
Examples below illustrate a single rule at a time.

## Rule summary

| Rule ID | Default | Severity | Fix | Purpose |
| --- | --- | --- | --- | --- |
| [`standard:avoid-model-bound-insert-for-public-api`](#standardavoid-model-bound-insert-for-public-api) | On | Info | None | Discourage SQLDelight model-bound `INSERT ... VALUES ?` APIs. |
| [`standard:blank-line-between-statements`](#standardblank-line-between-statements) | On | Warning | Safe | Require a blank line between adjacent top-level SQLDelight statements. |
| [`standard:blocked-words`](#standardblocked-words) | On | Warning | None | Report configured blocked words outside comments and quoted text by default. |
| [`standard:case-branch-newline`](#standardcase-branch-newline) | On | Warning | Safe | Require multiline `CASE` branch keywords to start their own line. |
| [`standard:clause-keyword-newline`](#standardclause-keyword-newline) | On | Warning | Safe | Require major top-level `SELECT` clause keywords to start their own line in multiline statements. |
| [`standard:consistent-column-references`](#standardconsistent-column-references) | On | Warning | None | Disallow mixing ordinal and named references in `GROUP BY` and `ORDER BY`. |
| [`standard:consistent-not-equal-operator`](#standardconsistent-not-equal-operator) | On | Warning | Unsafe | Keep `!=` and `<>` not-equal operators consistent within a file. |
| [`standard:consistent-order-by-direction`](#standardconsistent-order-by-direction) | On | Warning | Safe | Require all or none of the `ORDER BY` items to specify `ASC` or `DESC`. |
| [`standard:consistent-parameter-names`](#standardconsistent-parameter-names) | On | Warning | None | Require repeated predicates on the same column to reuse the same named parameter. |
| [`standard:consistent-reference-qualification`](#standardconsistent-reference-qualification) | On | Warning | None | Require single-table SELECT result columns to qualify references consistently. |
| [`standard:consistent-set-operation-column-count`](#standardconsistent-set-operation-column-count) | On | Warning | None | Require adjacent set-operation SELECT lists to return the same number of columns. |
| [`standard:constraint-newline`](#standardconstraint-newline) | On | Warning | Safe | Require multiline `CREATE TABLE` constraints to start their own line. |
| [`standard:cte-newline`](#standardcte-newline) | On | Warning | Safe | Require each CTE definition in a multiline `WITH` clause to start its own line. |
| [`standard:data-type-case`](#standarddata-type-case) | On | Warning | Unsafe | Prefer uppercase common SQL data type names outside comments and quoted text. |
| [`standard:explicit-cross-join`](#standardexplicit-cross-join) | On | Warning | Unsafe | Require `CROSS JOIN` when a join has no `ON` or `USING` condition. |
| [`standard:explicit-inner-join`](#standardexplicit-inner-join) | On | Warning | Unsafe | Require `INNER JOIN` instead of bare `JOIN` when `ON` or `USING` is present. |
| [`standard:explicit-union-operator`](#standardexplicit-union-operator) | On | Warning | Safe | Require `UNION ALL` or `UNION DISTINCT` instead of bare `UNION`. |
| [`standard:final-newline`](#standardfinal-newline) | On | Warning | Safe | Require files to end with one LF newline. |
| [`standard:function-name-case`](#standardfunction-name-case) | On | Warning | Unsafe | Prefer uppercase common SQL function names outside comments and quoted text. |
| [`standard:group-by-target-newline`](#standardgroup-by-target-newline) | On | Warning | Safe | Require one grouping expression per line in multiline `GROUP BY` clauses. |
| [`standard:group-statement-count-limit`](#standardgroup-statement-count-limit) | On | Info | None | Limit the number of statements in a SQLDelight grouped statement block. |
| [`standard:grouped-statement-has-single-purpose`](#standardgrouped-statement-has-single-purpose) | On | Info | None | Discourage SQLDelight grouped statements that mix reads and writes. |
| [`standard:import-order`](#standardimport-order) | On | Warning | Safe | Require SQLDelight imports to be sorted by package group and name. |
| [`standard:insert-values-newline`](#standardinsert-values-newline) | On | Warning | Safe | Require multiline `INSERT` column and `VALUES` lists to use one item per line. |
| [`standard:join-newline`](#standardjoin-newline) | On | Warning | Safe | Require top-level `JOIN` clauses to start their own line in multiline statements. |
| [`standard:keyword-case`](#standardkeyword-case) | Off | Warning | Unsafe | Prefer uppercase common SQL keywords outside comments and quoted text. |
| [`standard:line-ending-lf`](#standardline-ending-lf) | On | Warning | Safe | Replace CRLF or CR line endings with LF. |
| [`standard:literal-case`](#standardliteral-case) | On | Warning | Unsafe | Prefer uppercase `NULL`, `TRUE`, and `FALSE` literals. |
| [`standard:mapped-type-name-case`](#standardmapped-type-name-case) | On | Info | None | Require SQLDelight mapped type names to look like Kotlin type names. |
| [`standard:max-blank-lines`](#standardmax-blank-lines) | On | Warning | Safe | Disallow more than one consecutive blank line. |
| [`standard:max-case-depth`](#standardmax-case-depth) | On | Warning | None | Disallow `CASE` expressions nested deeper than `maxDepth`. |
| [`standard:max-joins`](#standardmax-joins) | On | Warning | None | Disallow statements with more than `max` `JOIN` clauses. |
| [`standard:max-line-length`](#standardmax-line-length) | On | Warning | None | Report non-blank lines longer than 120 characters. |
| [`standard:max-subquery-depth`](#standardmax-subquery-depth) | On | Warning | None | Disallow nested `SELECT` statements deeper than `maxDepth`. |
| [`standard:no-blank-line-after-query-label`](#standardno-blank-line-after-query-label) | On | Warning | Safe | Disallow blank lines between a SQLDelight query label and its statement body. |
| [`standard:no-blank-lines-in-statement`](#standardno-blank-lines-in-statement) | On | Warning | Safe | Disallow blank lines inside a SQL statement. |
| [`standard:no-composite-primary-key`](#standardno-composite-primary-key) | Off | Warning | None | Disallow composite primary key table constraints. |
| [`standard:no-consecutive-semicolons`](#standardno-consecutive-semicolons) | On | Warning | Safe | Disallow directly repeated semicolon tokens. |
| [`standard:no-delete-all`](#standardno-delete-all) | On | Error | None | Disallow `DELETE` statements with obviously always-true `WHERE` predicates. |
| [`standard:no-delete-without-where`](#standardno-delete-without-where) | On | Error | None | Disallow `DELETE` statements without a top-level `WHERE`. |
| [`standard:no-distinct-parentheses`](#standardno-distinct-parentheses) | On | Warning | Safe | Disallow parentheses immediately after `SELECT DISTINCT`. |
| [`standard:no-drop-column-in-migration`](#standardno-drop-column-in-migration) | On | Error | None | Disallow destructive `DROP COLUMN` operations in SQLDelight migration files. |
| [`standard:no-drop-table-in-migration`](#standardno-drop-table-in-migration) | On | Error | None | Disallow destructive `DROP TABLE` statements in SQLDelight migration files. |
| [`standard:no-duplicate-import`](#standardno-duplicate-import) | On | Warning | Safe | Disallow repeated SQLDelight import lines. |
| [`standard:no-duplicate-query-label`](#standardno-duplicate-query-label) | On | Warning | None | Disallow duplicate SQLDelight query or grouped statement labels in one file. |
| [`standard:no-else-null`](#standardno-else-null) | On | Warning | Unsafe | Disallow redundant `ELSE NULL` branches in `CASE` expressions. |
| [`standard:no-from-subquery`](#standardno-from-subquery) | On | Warning | None | Prefer CTEs over top-level `FROM (SELECT ...)` and `JOIN (SELECT ...)` subqueries. |
| [`standard:no-implicit-cross-join-comma`](#standardno-implicit-cross-join-comma) | On | Warning | Unsafe | Disallow comma-separated `FROM` sources that imply a cross join. |
| [`standard:no-leading-blank-lines`](#standardno-leading-blank-lines) | On | Warning | Safe | Disallow blank lines before the first content line. |
| [`standard:no-leading-comma`](#standardno-leading-comma) | On | Warning | Unsafe | Disallow comma tokens as the first non-whitespace character on a line. |
| [`standard:no-leading-whitespace`](#standardno-leading-whitespace) | On | Warning | Safe | Disallow any whitespace before the first file content. |
| [`standard:no-leading-wildcard-like`](#standardno-leading-wildcard-like) | On | Warning | None | Disallow `LIKE` patterns that start with `%` or `_`. |
| [`standard:no-not-in-nullable-subquery`](#standardno-not-in-nullable-subquery) | On | Warning | None | Require `NOT IN` subqueries to exclude `NULL` values or use `NOT EXISTS`. |
| [`standard:no-offset-pagination`](#standardno-offset-pagination) | On | Info | None | Prefer keyset pagination over `OFFSET` pagination. |
| [`standard:no-order-by-ordinal`](#standardno-order-by-ordinal) | On | Warning | None | Disallow ordinal references in `GROUP BY` and `ORDER BY`. |
| [`standard:no-redundant-semicolons`](#standardno-redundant-semicolons) | On | Warning | Safe | Disallow repeated semicolons separated only by whitespace. |
| [`standard:no-rename-column-in-migration`](#standardno-rename-column-in-migration) | On | Error | None | Disallow column rename operations in SQLDelight migration files. |
| [`standard:no-rename-table-in-migration`](#standardno-rename-table-in-migration) | On | Error | None | Disallow table rename operations in SQLDelight migration files. |
| [`standard:no-right-join`](#standardno-right-join) | On | Warning | None | Prefer writing joins as `LEFT JOIN` instead of `RIGHT JOIN`. |
| [`standard:no-select-distinct-with-group-by`](#standardno-select-distinct-with-group-by) | On | Warning | Unsafe | Disallow `SELECT DISTINCT` and `GROUP BY` in the same statement. |
| [`standard:no-select-star-in-view`](#standardno-select-star-in-view) | On | Warning | None | Disallow `SELECT *` in `CREATE VIEW` definitions. |
| [`standard:no-select-star`](#standardno-select-star) | On | Warning | None | Disallow `SELECT *` result columns. |
| [`standard:no-select-trailing-comma`](#standardno-select-trailing-comma) | On | Warning | Unsafe | Disallow trailing commas at the end of `SELECT` clauses. |
| [`standard:no-self-alias`](#standardno-self-alias) | On | Warning | Unsafe | Disallow table aliases that repeat the table name they alias. |
| [`standard:no-self-column-alias`](#standardno-self-column-alias) | On | Warning | Unsafe | Disallow SELECT result aliases that repeat the source column name. |
| [`standard:no-space-after-dot`](#standardno-space-after-dot) | On | Warning | Safe | Disallow inline whitespace immediately after `.`. |
| [`standard:no-space-after-opening-parenthesis`](#standardno-space-after-opening-parenthesis) | On | Warning | Safe | Disallow inline whitespace immediately after `(`. |
| [`standard:no-space-before-closing-parenthesis`](#standardno-space-before-closing-parenthesis) | On | Warning | Safe | Disallow inline whitespace immediately before `)`. |
| [`standard:no-space-before-comma`](#standardno-space-before-comma) | On | Warning | Safe | Disallow inline whitespace before `,`. |
| [`standard:no-space-before-dot`](#standardno-space-before-dot) | On | Warning | Safe | Disallow inline whitespace immediately before `.`. |
| [`standard:no-space-before-function-parenthesis`](#standardno-space-before-function-parenthesis) | On | Warning | Safe | Disallow inline whitespace between common SQL function names and `(`. |
| [`standard:no-space-before-semicolon`](#standardno-space-before-semicolon) | On | Warning | Safe | Disallow inline whitespace before `;`. |
| [`standard:no-special-character-identifiers`](#standardno-special-character-identifiers) | On | Warning | None | Disallow quoted identifiers that need non-portable special characters. |
| [`standard:no-tab-indentation`](#standardno-tab-indentation) | On | Warning | Safe | Replace leading indentation tabs with spaces. |
| [`standard:no-trailing-blank-lines`](#standardno-trailing-blank-lines) | On | Warning | Safe | Disallow blank lines after the last content line. |
| [`standard:no-trailing-whitespace`](#standardno-trailing-whitespace) | On | Warning | Safe | Remove spaces or tabs at line ends. |
| [`standard:no-transaction-in-migration`](#standardno-transaction-in-migration) | On | Warning | Unsafe | Disallow explicit transaction statements in SQLDelight migration files. |
| [`standard:no-unbounded-select`](#standardno-unbounded-select) | On | Info | None | Warn on SQLDelight query `SELECT`s without a top-level `WHERE` or `LIMIT`. |
| [`standard:no-unknown-qualifier`](#standardno-unknown-qualifier) | On | Warning | None | Disallow qualified column references whose qualifier is not visible in `FROM`. |
| [`standard:no-unnecessary-statement-parentheses`](#standardno-unnecessary-statement-parentheses) | On | Warning | Unsafe | Disallow redundant parentheses around whole top-level `SELECT` statements. |
| [`standard:no-unused-cte`](#standardno-unused-cte) | On | Warning | None | Disallow CTEs that are never referenced later in the statement. |
| [`standard:no-unused-join`](#standardno-unused-join) | On | Warning | None | Disallow JOIN sources that are not referenced by later qualified column reads. |
| [`standard:no-update-all`](#standardno-update-all) | On | Error | None | Disallow `UPDATE` statements with obviously always-true `WHERE` predicates. |
| [`standard:no-update-without-where`](#standardno-update-without-where) | On | Error | None | Disallow `UPDATE` statements without a top-level `WHERE`. |
| [`standard:no-wildcard-import`](#standardno-wildcard-import) | On | Warning | None | Disallow wildcard SQLDelight imports. |
| [`standard:operator-line-position`](#standardoperator-line-position) | On | Warning | Unsafe | Require multiline comparison and binary operators to trail the previous line. |
| [`standard:order-by-target-newline`](#standardorder-by-target-newline) | On | Warning | Safe | Require one ordering expression per line in multiline `ORDER BY` clauses. |
| [`standard:parameter-name-case`](#standardparameter-name-case) | On | Warning | None | Require SQLDelight named parameters to use lower camel case. |
| [`standard:parameter-name-matches-column`](#standardparameter-name-matches-column) | On | Info | None | Prefer parameter names that match simple equality predicate column names. |
| [`standard:prefer-between-for-inclusive-range`](#standardprefer-between-for-inclusive-range) | On | Info | Unsafe | Prefer `BETWEEN` for simple inclusive ranges on the same expression. |
| [`standard:prefer-coalesce`](#standardprefer-coalesce) | On | Warning | Unsafe | Prefer `COALESCE` over `IFNULL` and `NVL`. |
| [`standard:prefer-count-star`](#standardprefer-count-star) | On | Warning | Unsafe | Prefer `COUNT(*)` for row counts instead of `COUNT(1)` or `COUNT(0)`. |
| [`standard:prefer-exists-over-count-for-existence`](#standardprefer-exists-over-count-for-existence) | On | Warning | None | Prefer `EXISTS` over `COUNT(*) > 0` when only existence is needed. |
| [`standard:prefer-explicit-column-list-in-insert`](#standardprefer-explicit-column-list-in-insert) | On | Warning | None | Require explicit target columns in `INSERT` statements. |
| [`standard:prefer-imported-mapped-type`](#standardprefer-imported-mapped-type) | On | Info | Safe | Prefer SQLDelight imports over fully qualified mapped type names. |
| [`standard:prefer-named-parameters`](#standardprefer-named-parameters) | On | Warning | None | Prefer named SQLDelight parameters over anonymous `?` parameters. |
| [`standard:prefer-simple-boolean-case`](#standardprefer-simple-boolean-case) | On | Warning | None | Prefer direct boolean predicates over simple `CASE` expressions returning `TRUE` and `FALSE`. |
| [`standard:query-label-matches-operation`](#standardquery-label-matches-operation) | On | Info | None | Prefer SQLDelight query labels whose leading verb matches the statement operation. |
| [`standard:query-name-case`](#standardquery-name-case) | On | Warning | None | Require SQLDelight query labels to use lower camel case. |
| [`standard:require-alias-for-duplicate-result-names`](#standardrequire-alias-for-duplicate-result-names) | On | Warning | None | Require aliases when a SELECT list exposes duplicate result names. |
| [`standard:require-column-alias-as`](#standardrequire-column-alias-as) | On | Warning | Unsafe | Require `AS` for SELECT result column aliases. |
| [`standard:require-explicit-null-ordering`](#standardrequire-explicit-null-ordering) | On | Info | None | Require `NULLS FIRST` or `NULLS LAST` with explicit `ORDER BY` directions. |
| [`standard:require-like-escape-for-user-input`](#standardrequire-like-escape-for-user-input) | On | Info | None | Require `ESCAPE` on parameterized `LIKE` predicates. |
| [`standard:require-order-by-with-limit`](#standardrequire-order-by-with-limit) | On | Warning | None | Require `ORDER BY` when top-level `SELECT` statements use `LIMIT` or `OFFSET`. |
| [`standard:require-parentheses-for-mixed-boolean-operators`](#standardrequire-parentheses-for-mixed-boolean-operators) | On | Warning | None | Require parentheses when `AND` and `OR` are mixed at the same predicate level. |
| [`standard:require-query-label`](#standardrequire-query-label) | On | Warning | None | Require executable statements in `.sq` files to have SQLDelight query labels. |
| [`standard:require-result-column-alias`](#standardrequire-result-column-alias) | On | Warning | None | Require aliases for computed `SELECT` result columns. |
| [`standard:require-table-alias-as`](#standardrequire-table-alias-as) | On | Warning | Unsafe | Require `AS` for table aliases. |
| [`standard:require-table-alias-for-subquery`](#standardrequire-table-alias-for-subquery) | On | Warning | None | Require aliases for top-level `FROM (SELECT ...)` and `JOIN (SELECT ...)` subqueries. |
| [`standard:require-where-index-friendly-predicate`](#standardrequire-where-index-friendly-predicate) | On | Info | None | Flag common function-wrapped `WHERE` predicates that can be hard to use with indexes. |
| [`standard:result-alias-name-case`](#standardresult-alias-name-case) | On | Info | None | Require SELECT result aliases to use snake case. |
| [`standard:select-comma-line-position`](#standardselect-comma-line-position) | On | Warning | Unsafe | Require multiline `SELECT` list commas to trail the previous result expression. |
| [`standard:select-modifier-line-position`](#standardselect-modifier-line-position) | On | Warning | Unsafe | Require `SELECT DISTINCT` and `SELECT ALL` modifiers to stay on the `SELECT` line. |
| [`standard:select-target-newline`](#standardselect-target-newline) | On | Warning | Safe | Require one result expression per line in multiline `SELECT` lists. |
| [`standard:set-operator-line-position`](#standardset-operator-line-position) | On | Warning | Safe | Require multiline set operators to begin their own line after indentation. |
| [`standard:source-indentation`](#standardsource-indentation) | On | Warning | Safe | Align multiline SQL indentation from dialect-aware source blocks. |
| [`standard:space-after-block-comment-start`](#standardspace-after-block-comment-start) | On | Warning | Safe | Require one space after a block comment opening marker. |
| [`standard:space-after-comma`](#standardspace-after-comma) | On | Warning | Safe | Require one inline space after `,` when another token follows. |
| [`standard:space-after-line-comment-marker`](#standardspace-after-line-comment-marker) | On | Warning | Safe | Require one space after `--` when comment text follows. |
| [`standard:space-around-binary-operators`](#standardspace-around-binary-operators) | On | Warning | Unsafe | Prefer one inline space around binary arithmetic and concatenation operators. |
| [`standard:space-around-comparison-operators`](#standardspace-around-comparison-operators) | On | Warning | Unsafe | Prefer one inline space around comparison operators. |
| [`standard:space-before-block-comment-end`](#standardspace-before-block-comment-end) | On | Warning | Safe | Require one space before a block comment closing marker. |
| [`standard:statement-terminator`](#standardstatement-terminator) | On | Warning | Unsafe | Require statement blocks to end with semicolons. |
| [`standard:unique-column-aliases`](#standardunique-column-aliases) | On | Warning | None | Require SELECT result column aliases to be unique within a SELECT list. |
| [`standard:unique-table-aliases`](#standardunique-table-aliases) | On | Warning | None | Require top-level table aliases to be unique within a statement. |
| [`standard:use-is-null`](#standarduse-is-null) | On | Warning | Unsafe | Prefer `IS NULL` and `IS NOT NULL` over equality comparisons to `NULL`. |
| [`standard:view-name-case`](#standardview-name-case) | On | Info | None | Require `CREATE VIEW` names to use snake case. |
| [`standard:where-condition-newline`](#standardwhere-condition-newline) | On | Warning | Safe | Require same-level boolean operators to start their own lines in multiline `WHERE` clauses. |

## Names, aliases and references

### `standard:blocked-words`

Reports configured words that should not appear in SQL source.

Configure words with the comma-separated `words` option. Matching is case-insensitive by default. Set `matchCase=true`
to require exact-case matches. Comments are ignored by default; set `ignoreComments=false` to also scan line and block
comments.

**Invalid with `words=deprecated`**

```sql
selectDeprecated:
SELECT deprecated
FROM player;
```

**Valid**

```sql
selectPlayer:
SELECT id
FROM player;
```

- String literals and quoted identifiers are ignored.

### `standard:no-self-alias`

Reports table aliases that repeat the table name they alias.

**Invalid**

```sql
selectPlayers:
SELECT player.id
FROM player AS player;
```

**Valid**

```sql
selectPlayers:
SELECT p.id
FROM player AS p;
```

### `standard:no-self-column-alias`

Reports SELECT result aliases that repeat the source column name.

**Invalid**

```sql
selectPlayers:
SELECT name AS name
FROM player;
```

**Invalid**

```sql
selectPlayers:
SELECT player.name AS name
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT name AS playerName
FROM player;
```

- Computed expressions are ignored because their alias can intentionally match an output concept.
- Quoted identifiers are ignored because quoting semantics are dialect-specific.

### `standard:no-special-character-identifiers`

Reports quoted identifiers that contain characters outside letters, digits, and `_`.

**Invalid**

```sql
CREATE TABLE "player score" (
  id INTEGER NOT NULL PRIMARY KEY
);
```

**Valid**

```sql
CREATE TABLE player_score (
  id INTEGER NOT NULL PRIMARY KEY
);
```

- Single-quoted string literals and comments are ignored.

### `standard:source-indentation`

Reports multiline SQL lines whose indentation does not match their dialect-aware source block layout.

Configure the number of spaces per indentation level with the positive integer `indentSize` option. The default is `4`.

**Invalid**

```sql
selectPlayers:
SELECT id,
name
  FROM player
WHERE active = 1
AND (
score > 10
 OR score IS NULL
);
```

**Valid**

```sql
selectPlayers:
SELECT id,
    name
FROM player
WHERE active = 1
    AND (
        score > 10
        OR score IS NULL
    );
```

Closing parentheses and `END` align with the line that opens each block. The next column or
clause resumes the enclosing indentation. In a SQLDelight statement group, member statements
start one level inside the braces. Standalone single-line statements are ignored.

```sql
findItems:
SELECT
    COALESCE(
        (SELECT MAX(price) FROM prices WHERE item_id = i.id),
        :fallback
    ) AS price,
    i.name
FROM items AS i
WHERE EXISTS (
    SELECT 1
    FROM stock AS s
    WHERE s.item_id = i.id
        AND (
            s.available
            OR s.restocking
        )
)
ORDER BY i.name;
```

Leading indentation uses spaces. Whitespace inside multiline literals is preserved.
In a multiline `CREATE INDEX`, indent the `ON` line by one level. Its column list follows
the same opening and closing parenthesis alignment as other expressions.

### `standard:require-column-alias-as`

Reports SELECT result aliases that omit `AS`.

**Invalid**

```sql
selectStats:
SELECT count(*) total
FROM player;
```

**Valid**

```sql
selectStats:
SELECT count(*) AS total
FROM player;
```

### `standard:no-unused-cte`

Reports `WITH name AS (...)` CTEs that are never referenced by a later CTE or the main query.
References in a separate statement do not count.

**Invalid**

```sql
selectPlayers:
WITH ranked AS (
  SELECT id
  FROM player
)
SELECT id
FROM player;
```

**Valid**

```sql
selectPlayers:
WITH ranked AS (
  SELECT id
  FROM player
)
SELECT id
FROM ranked;
```

### `standard:no-unknown-qualifier`

Reports qualified column references whose qualifier is not declared by a table reference in the same statement.

**Invalid**

```sql
selectPlayers:
SELECT missing.id
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT p.id
FROM player AS p;
```

- The rule checks table names and aliases only. SQLDelight resolves column names.
- An alias declared in a subquery is visible within that subquery and its nested queries.
- Schema-qualified table references in `FROM` and `JOIN` are ignored.

### `standard:no-unused-join`

Reports JOIN sources whose alias or table name is not used as a later qualified column reference.

**Invalid**

```sql
selectPlayers:
SELECT p.id
FROM player AS p
JOIN team AS t ON p.team_id IS NOT NULL;
```

**Valid**

```sql
selectPlayers:
SELECT p.id
FROM player AS p
JOIN team AS t ON t.id = p.team_id;
```

- The rule ignores comments and string literals when checking for qualified references.

### `standard:require-table-alias-as`

Reports table aliases that omit `AS`.

**Invalid**

```sql
selectPlayers:
SELECT p.id
FROM player p;
```

**Valid**

```sql
selectPlayers:
SELECT p.id
FROM player AS p;
```

### `standard:require-table-alias-for-subquery`

Reports top-level `FROM` and `JOIN` subqueries that do not declare a table alias.

**Invalid**

```sql
selectPlayers:
SELECT id
FROM (SELECT id FROM player);
```

**Valid**

```sql
selectPlayers:
SELECT ranked.id
FROM (SELECT id FROM player) AS ranked;
```

- Nested subqueries are ignored until SQLDelight-derived parse facts are available.

### `standard:unique-table-aliases`

Reports duplicate top-level table aliases within the same statement.

**Invalid**

```sql
selectPlayers:
SELECT p.id
FROM player AS p
JOIN team AS p ON p.id = player.team_id;
```

**Valid**

```sql
selectPlayers:
SELECT p.id
FROM player AS p
JOIN team AS t ON t.id = p.team_id;
```

- Nested aliases are not compared with outer statement aliases.

### `standard:require-result-column-alias`

Reports computed SELECT targets that do not have a result column alias.

**Invalid**

```sql
selectStats:
SELECT count(*)
FROM player;
```

**Valid**

```sql
selectStats:
SELECT count(*) AS result
FROM player;
```

### `standard:unique-column-aliases`

Reports duplicate aliases within the same SELECT list.

**Invalid**

```sql
selectStats:
SELECT count(*) AS total, max(score) AS total
FROM player;
```

**Valid**

```sql
selectStats:
SELECT count(*) AS total, max(score) AS max_score
FROM player;
```

- Nested SELECT lists are checked independently from outer SELECT lists.

## Whitespace and line endings

### `standard:final-newline`

Checks that a non-empty `.sq` or `.sqm` file ends with a newline. A file whose last bytes are
`SELECT 1;` triggers this rule. The safe fix appends a single LF, producing `SELECT 1;\n`.

### `standard:line-ending-lf`

Reports CRLF (`\r\n`) and lone CR (`\r`) line endings.

SQLDelight projects commonly run across macOS, Linux, and CI environments. Normalizing to LF keeps generated reports,
line/column locations, and review diffs predictable.

**Invalid**

```text
CREATE TABLE player (\r\n
  id INTEGER NOT NULL PRIMARY KEY\r\n
);\r\n
```

**Valid**

```sql
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

- Replaces CRLF and CR with LF.
- Reports each non-LF line ending.

### `standard:no-trailing-whitespace`

Reports spaces and tabs at the end of a line.

This is intentionally limited to spaces and tabs. It does not try to classify every Unicode whitespace character,
because SQL dialects and editors can disagree on how those characters should be displayed or preserved.

**Invalid**

```sql
SELECT 1;··
```

**Valid**

```sql
SELECT 1;
```

In the invalid example, `··` represents two trailing spaces.

- Removes trailing spaces and tabs from each affected line.
- Keeps the line ending unchanged.

### `standard:no-tab-indentation`

Reports tab characters in leading indentation.

The rule only checks leading whitespace. Tabs inside SQL string literals, comments, quoted identifiers, or expression
text are not targeted by this rule unless they are part of indentation at the beginning of a line.

**Invalid**

```sql
→SELECT *
→FROM player;
```

**Valid**

```sql
    SELECT *
    FROM player;
```

In the invalid example, `→` represents a tab.

- Replaces each indentation tab with four spaces.
- Leaves non-leading tab characters alone.

**Rationale**

- This is a formatting baseline, not a full indentation engine.
- A future formatter can replace this with dialect-aware indentation rules while keeping this rule as a simple guard.

### `standard:max-blank-lines`

Reports runs with more than one consecutive blank line.

The rule allows one blank line because SQLDelight files often group schema declarations, queries, and migrations into
small sections. Larger gaps usually come from editing churn and make files harder to scan.

**Invalid**

```sql
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);

selectAll:
SELECT * FROM player;
```

**Valid**

```sql
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);

selectAll:
SELECT * FROM player;
```

- Removes extra blank lines after the first blank line in a run.
- Treats whitespace-only lines as blank.

### `standard:blank-line-between-statements`

Reports adjacent top-level SQLDelight statements that are not separated by a
blank line.

A named group enclosed in braces counts as one top-level statement. Its members
can follow each other without blank lines.

SQLDelight files commonly mix schema declarations, migrations, and generated
query declarations. Keeping statement boundaries visually separated makes the
generated API surface easier to scan and keeps diffs stable when new statements
are added.

**Invalid**

```sql
selectAll:
SELECT * FROM player;
selectById:
SELECT * FROM player WHERE id = :id;
```

**Valid**

```sql
selectAll:
SELECT * FROM player;

selectById:
SELECT * FROM player WHERE id = :id;
```

- Inserts one blank line before the next adjacent statement or query label.
- Only considers top-level semicolon statement boundaries.
- Leaves runs of multiple blank lines to `standard:max-blank-lines`.

### `standard:no-leading-blank-lines`

Reports blank lines before the first non-blank line in a file.

SQLDelight files are often navigated by declaration names and generated query names. Leading whitespace makes file
headers less predictable and adds noise to formatting diffs.

**Invalid**

```sql

CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

**Valid**

```sql
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

- Removes all blank lines before the first non-blank line.
- Does not report files that contain only blank lines.

### `standard:no-blank-line-after-query-label`

Reports blank lines between a SQLDelight query label and the statement body it
names.

SQLDelight labels define generated API members. Keeping the label attached to
the statement body makes it clear which SQL text belongs to the generated
function.

**Invalid**

```sql
selectAll:

SELECT * FROM player;
```

**Valid**

```sql
selectAll:
SELECT * FROM player;
```

- Removes blank lines after SQLDelight `name:` labels and grouped `name {`
  labels.
- Applies only to `.sq` files.

### `standard:no-blank-lines-in-statement`

Reports blank lines inside a SQL statement.

Statement bodies should stay visually contiguous. Blank lines between statements
are still allowed and are governed by `standard:blank-line-between-statements`.

**Invalid**

```sql
selectById:
SELECT id, name
FROM player

WHERE id = :id;
```

**Valid**

```sql
selectById:
SELECT id, name
FROM player
WHERE id = :id;
```

- Removes blank lines between the first and last content line of a statement.
- Treats whitespace-only lines as blank.
- Does not report the required blank line between adjacent statements.

### `standard:no-trailing-blank-lines`

Reports blank lines after the last non-blank line in a file.

This complements `standard:final-newline`: files should end with a single newline, not with visually empty trailing
space. The rule preserves the newline that terminates the final content line and removes the extra blank area after it.

**Invalid**

```sql
SELECT 1;

```

**Valid**

```sql
SELECT 1;
```

- Removes blank or whitespace-only lines after the final content line.
- Leaves the final newline itself to `standard:final-newline`.

## Punctuation and operators

### `standard:no-space-before-comma`

Reports spaces and tabs before comma tokens outside comments and quoted text.

Commas bind to the item before them in common SQL style. Keeping commas tight on the left also makes column lists,
function arguments, and `VALUES` lists easier to scan.

**Invalid**

```sql
SELECT id , name
FROM player;
```

**Valid**

```sql
SELECT id, name
FROM player;
```

**Ignored**

```sql
-- SELECT id , name
SELECT 'id , name';
```

- Removes inline spaces and tabs immediately before `,`.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-leading-comma`

Reports comma tokens in multiline SQL when the comma is the first non-whitespace character on a line.

This rule follows the standard rule set's conservative SQL style. The standard style keeps commas trailing, matching the
other comma spacing rules in this rule set.

**Invalid**

```sql
selectPlayers:
SELECT id
  , name
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT id,
  name
FROM player;
```

- The unsafe fix places the comma after the preceding expression, before any trailing comment.
  If the comma was alone on its line, the fix removes that line.
- Single-line SQL is accepted.
- Skips comments, string literals, and quoted identifiers.

### `standard:select-comma-line-position`

Reports multiline `SELECT` list commas that do not trail the previous result
expression.

This rule is the positive `SELECT`-list companion to `standard:no-leading-comma`.
It makes the preferred trailing-comma style explicit for multiline result lists.

**Invalid**

```sql
selectPlayers:
SELECT
  id
  , name
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT
  id,
  name
FROM player;
```

- The unsafe fix places the comma before any trailing comment on the preceding result expression.
- Single-line `SELECT` lists are accepted.
- Skips comments, string literals, and quoted identifiers.

### `standard:space-after-comma`

Reports commas that are not followed by exactly one inline space when another token follows on the same line.

**Invalid**

```sql
SELECT id,name
FROM player;
```

**Invalid**

```sql
SELECT id,   name
FROM player;
```

**Valid**

```sql
SELECT id, name
FROM player;
```

**Valid**

```sql
SELECT
  id,
  name
FROM player;
```

- Inserts one space after `,` when the next token is on the same line.
- Collapses repeated spaces or tabs after `,` to one space.
- Does not require a space before `)`, `]`, `}`, `;`, or another comma.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-space-before-semicolon`

Reports spaces and tabs before semicolon tokens outside comments and quoted text.

SQLDelight statements commonly use semicolons as terminators. Keeping the semicolon tight to the previous token avoids
style drift between schema statements and named queries.

**Invalid**

```sql
SELECT 1 ;
```

**Valid**

```sql
SELECT 1;
```

- Removes inline spaces and tabs immediately before `;`.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-space-before-dot`

Reports spaces and tabs immediately before `.` outside comments and quoted text.

Qualified column references are common in SQLDelight query files when joins are introduced. Keeping the dot tight on
both sides prevents `table . column` variants from drifting through a codebase.

**Invalid**

```sql
selectPlayer:
SELECT player .id
FROM player;
```

**Valid**

```sql
selectPlayer:
SELECT player.id
FROM player;
```

- Removes inline spaces and tabs immediately before `.`.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-space-after-dot`

Reports spaces and tabs immediately after `.` outside comments and quoted text.

**Invalid**

```sql
selectPlayer:
SELECT player. id
FROM player;
```

**Valid**

```sql
selectPlayer:
SELECT player.id
FROM player;
```

- Removes inline spaces and tabs immediately after `.`.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-consecutive-semicolons`

Reports directly repeated semicolon tokens outside comments and quoted text.

This is a small structure rule for repeated punctuation. In SQLDelight source, consecutive
terminators normally represent accidental empty statements rather than useful syntax.

**Invalid**

```sql
SELECT 1;;
```

**Valid**

```sql
SELECT 1;
```

**Ignored**

```sql
-- SELECT 1;;
SELECT ';;';
```

- Removes extra adjacent semicolons and leaves the first semicolon.
- Only targets directly adjacent semicolon runs such as `;;`.

### `standard:no-space-after-opening-parenthesis`

Reports spaces and tabs immediately after `(` outside comments and quoted text.

The rule is intentionally inline-only. It does not object to multiline layouts where the token after `(` starts on the
next line; future formatter rules can handle indentation for those cases.

**Invalid**

```sql
SELECT COUNT( id)
FROM player;
```

**Valid**

```sql
SELECT COUNT(id)
FROM player;
```

- Removes inline spaces and tabs immediately after `(`.
- Does not remove newlines.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-space-before-closing-parenthesis`

Reports spaces and tabs immediately before `)` outside comments and quoted text.

**Invalid**

```sql
SELECT COUNT(id )
FROM player;
```

**Valid**

```sql
SELECT COUNT(id)
FROM player;
```

- Removes inline spaces and tabs immediately before `)`.
- Does not remove newlines.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-space-before-function-parenthesis`

Reports spaces and tabs between a recognized SQL function name and the following `(`.

Function calls are easier to distinguish from grouping expressions when the function token is tight to its argument
list. The rule uses the same common function-name catalog as `standard:function-name-case`.

**Invalid**

```sql
selectPlayerStats:
SELECT COUNT (*), COALESCE (MAX(score), 0)
FROM player;
```

**Valid**

```sql
selectPlayerStats:
SELECT COUNT(*), COALESCE(MAX(score), 0)
FROM player;
```

**Ignored**

```sql
selectWrapped:
SELECT *
FROM (SELECT id FROM player) AS nested_player;
```

- Removes inline spaces and tabs between a recognized function token and `(`.
- Skips grouping parentheses that are not preceded by a recognized function name.
- Skips comments, string literals, and quoted identifiers.

### `standard:space-around-binary-operators`

Reports binary arithmetic and concatenation operators that do not have exactly one inline space on both sides.

**Covered operators**

```text
+, -, *, /, %, ||
```

**Invalid**

```sql
updateScore:
UPDATE player
SET score=score+1
WHERE id = ?;
```

**Valid**

```sql
updateScore:
UPDATE player
SET score=score + 1
WHERE id = ?;
```

**Ignored**

```sql
selectConstants:
SELECT +2, -4, COUNT(*)
FROM player;
```

- Replaces surrounding inline spaces or tabs with one space on each side.
- Skips operators split across lines.
- Skips common unary plus/minus cases and `*` in `SELECT *` or `COUNT(*)`.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- Dialects and extensions can define operator behavior that is difficult to infer from source text alone.
- Unary and binary operator roles can be context-sensitive.

### `standard:space-around-comparison-operators`

Reports comparison operators that do not have exactly one inline space on both sides.

**Covered operators**

```text
=, !=, <>, <, <=, >, >=
```

**Invalid**

```sql
SELECT *
FROM player
WHERE id=1;
```

**Valid**

```sql
SELECT *
FROM player
WHERE id = 1;
```

- Replaces surrounding inline spaces or tabs with one space on each side.
- Skips operators split across lines.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- SQL dialects have operator families beyond the common comparison set.
- Some dialect-specific operators are visually similar to comparison operators.

### `standard:operator-line-position`

Reports comparison and binary operators in multiline SQL when the operator is the first non-whitespace character on a
line.

This rule follows the standard rule set's conservative SQL style. The standard style uses trailing operators because the
existing operator spacing rules keep operators between operands.

**Invalid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE score
  >= 10;
```

**Valid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE score >=
  10;
```

- The unsafe fix places the operator before any trailing comment on the preceding operand.
- Single-line SQL is accepted.
- Skips comments, string literals, and quoted identifiers.

### `standard:space-after-line-comment-marker`

Reports `--` line comments when comment text follows immediately without a space.

SQLDelight files often contain short comments above schema declarations, named queries, and migrations. Requiring
`-- comment` keeps those comments readable while leaving empty `--` separator comments alone.

**Invalid**

```sql
--Player lookup queries.
selectAll:
SELECT id, name
FROM player;
```

**Valid**

```sql
-- Player lookup queries.
selectAll:
SELECT id, name
FROM player;
```

**Valid**

```sql
--
selectAll:
SELECT id, name
FROM player;
```

- Inserts one space after `--` when another character follows on the same line.
- Skips `--` sequences inside string literals and quoted identifiers.

### `standard:space-after-block-comment-start`

Reports block comments when comment text follows the opening marker immediately without a space.

SQLDelight migrations often use inline notes next to schema changes. Requiring `/* comment */` keeps those comments
readable while leaving empty block comments and hint-like `/*+ ... */` comments alone.

**Invalid**

```sql
/*Player table.*/
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

**Valid**

```sql
/* Player table. */
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

**Ignored**

```sql
/**/
/*+ dialect-specific hint-like comment */
```

- Inserts one space after the opening marker when comment text follows immediately.
- Skips empty block comments and `/*+` comments.
- Skips block comment markers inside string literals and quoted identifiers.

### `standard:space-before-block-comment-end`

Reports block comments when comment text touches the closing marker without a preceding space.

**Invalid**

```sql
/* Player table.*/
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

**Valid**

```sql
/* Player table. */
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

- Inserts one space before the closing marker when comment text touches it.
- Skips empty block comments.
- Skips block comment markers inside string literals and quoted identifiers.

## Functions and expressions

### `standard:function-name-case`

Reports common SQL function names that are not uppercase.

This rule follows the standard rule set's conservative SQL style. sqldelight-check only checks recognized function-name
tokens followed by `(`, so function-like column names are left alone.

**Invalid**

```sql
selectPlayerStats:
SELECT count(*), coalesce(max(score), 0)
FROM player;
```

**Valid**

```sql
selectPlayerStats:
SELECT COUNT(*), COALESCE(MAX(score), 0)
FROM player;
```

- Replaces recognized function tokens with uppercase text.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- Function names can be dialect-specific.
- User-defined functions can use project-specific naming conventions.

**Current function coverage**

```text
ABS, AVG, COALESCE, COUNT, DATE, DATETIME, GROUP_CONCAT, HEX, IFNULL, INSTR,
JSON_EXTRACT, LENGTH, LOWER, LTRIM, MAX, MIN, NULLIF, RANDOM, REPLACE, ROUND,
RTRIM, STRFTIME, SUBSTR, SUBSTRING, SUM, TIME, TRIM, TYPEOF, UPPER
```

### `standard:data-type-case`

Reports common SQL data type names that are not uppercase.

This rule follows the standard rule set's conservative SQL style. It is intentionally conservative and only recognizes
common type names that appear in SQLDelight schema and migration files.

**Invalid**

```sql
CREATE TABLE player (
  id integer NOT NULL PRIMARY KEY,
  name text NOT NULL
);
```

**Valid**

```sql
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY,
  name TEXT NOT NULL
);
```

- Replaces recognized data type tokens with uppercase text.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- SQLDelight supports dialects and custom column adapters.
- Some projects may intentionally use custom type names or type aliases.

**Current data type coverage**

```text
BIGINT, BLOB, BOOL, BOOLEAN, CHAR, CLOB, DECIMAL, DOUBLE, FLOAT, INT, INTEGER,
NUMERIC, REAL, SMALLINT, TEXT, TIMESTAMP, VARCHAR
```

### `standard:literal-case`

Reports SQL literal tokens that are not uppercase.

This rule owns literal casing separately from `standard:keyword-case`, so projects can configure keyword and literal
style independently.

**Invalid**

```sql
selectActive:
SELECT id, name
FROM player
WHERE deleted_at IS null AND active = true;
```

**Valid**

```sql
selectActive:
SELECT id, name
FROM player
WHERE deleted_at IS NULL AND active = TRUE;
```

- Replaces `null`, `true`, and `false` variants with uppercase text.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- Literal case is normally behavior-preserving, but without SQLDelight PSI the rule cannot prove every unquoted token is
  syntactically a literal.

### `standard:prefer-coalesce`

Reports `IFNULL` and `NVL` calls.

This rule follows the standard rule set's conservative SQL style. `COALESCE` is the portable spelling and accepts more than
two arguments, so the standard rule set prefers it for SQLDelight projects that target multiple dialects.

**Invalid**

```sql
selectDisplayName:
SELECT IFNULL(nickname, name)
FROM player;
```

**Valid**

```sql
selectDisplayName:
SELECT COALESCE(nickname, name)
FROM player;
```

- Replaces the function token with `COALESCE`.
- Skips identifiers named `ifnull` or `nvl` when they are not followed by `(`.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- `IFNULL`, `NVL`, and `COALESCE` can differ in dialect support, type inference, and evaluation details.

### `standard:prefer-count-star`

Reports `COUNT(1)` and `COUNT(0)` when they are used as row-counting syntax.

This rule follows the standard rule set's conservative SQL style. The standard rule set defaults to `COUNT(*)` because it
is the explicit SQL spelling for counting rows.

**Invalid**

```sql
selectPlayerCount:
SELECT COUNT(1)
FROM player;
```

**Valid**

```sql
selectPlayerCount:
SELECT COUNT(*)
FROM player;
```

- Replaces the single `0` or `1` argument with `*`.
- Leaves `COUNT(column)`, `COUNT(DISTINCT column)`, and other aggregate expressions alone.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- `COUNT(1)` and `COUNT(*)` are equivalent for common row-counting use, but projects may still choose a house style or
  rely on dialect-specific explanation plans.

### `standard:prefer-exists-over-count-for-existence`

Reports `COUNT(*) > 0` when the expression is only checking whether at least one row exists.

`COUNT(*)` is correct when the count value is needed. For boolean existence checks, `EXISTS` communicates intent more
directly and can let the database stop after finding a matching row.

**Invalid**

```sql
hasPlayers:
SELECT COUNT(*) > 0
FROM player;
```

**Valid**

```sql
hasPlayers:
SELECT EXISTS(
  SELECT 1
  FROM player
);
```

- Reports only the conservative `COUNT(*) > 0` shape.
- Skips comments, string literals, and quoted identifiers.

### `standard:use-is-null`

Reports equality comparisons where `NULL` appears on the right-hand side.

SQL `NULL` semantics require `IS NULL` and `IS NOT NULL` for presence checks. This rule follows the standard rule set convention
rule while staying conservative around assignment contexts.

**Invalid**

```sql
selectMissingName:
SELECT id, name
FROM player
WHERE name = NULL;
```

**Valid**

```sql
selectMissingName:
SELECT id, name
FROM player
WHERE name IS NULL;
```

- Replaces `=` with `IS`.
- Replaces `!=` and `<>` with `IS NOT`.
- Skips `SET` clause assignments such as `SET deleted_at = NULL`.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- The replacement intentionally changes SQL behavior from equality comparison semantics to `NULL` predicate semantics.
- The first implementation uses source text to avoid `SET` clause assignments, not SQLDelight expression facts.

### `standard:consistent-not-equal-operator`

Reports files that mix `!=` and `<>` not-equal operators.

The first not-equal operator in a file defines the convention for that file. Later operators using the other spelling are
reported.

**Invalid**

```sql
selectMismatchedPlayers:
SELECT id, name
FROM player
WHERE name != 'admin' AND status <> 'deleted';
```

**Valid**

```sql
selectMismatchedPlayers:
SELECT id, name
FROM player
WHERE name != 'admin' AND status != 'deleted';
```

- Replaces later mismatched not-equal operators with the first not-equal operator spelling seen in the file.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- Not every dialect supports both not-equal spellings equally.

## Result sets and query layout

### `standard:explicit-union-operator`

Reports `UNION` operators that do not explicitly specify `ALL` or `DISTINCT`.

A bare `UNION` drops duplicates. Use `UNION ALL` if the caller needs duplicate rows.

**Invalid**

```sql
selectAllNames:
SELECT name FROM active_player
UNION
SELECT name FROM archived_player;
```

**Valid**

```sql
selectAllNames:
SELECT name FROM active_player
UNION DISTINCT
SELECT name FROM archived_player;
```

- The safe fix inserts `DISTINCT` to preserve the duplicate handling of a bare `UNION`.
- Skips comments, string literals, and quoted identifiers.

### `standard:set-operator-line-position`

Reports `UNION`, `EXCEPT`, and `INTERSECT` in multiline SQL when the set operator is not at the start of its own line
after indentation.

This rule follows the standard rule set's conservative SQL style. Keeping set operators line-leading makes compound
queries easier to scan and diff.

**Invalid**

```sql
selectAllNames:
SELECT name FROM active_player UNION
SELECT name FROM archived_player;
```

**Valid**

```sql
selectAllNames:
SELECT name FROM active_player
UNION
SELECT name FROM archived_player;
```

- A safe fix moves the set operator to its own line.
- Single-line SQL is accepted.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-select-distinct-with-group-by`

Reports statements that use both `SELECT DISTINCT` and `GROUP BY`.

This rule follows the standard rule set's conservative SQL style. `GROUP BY` already creates grouped output, so combining it
with `DISTINCT` is usually redundant or unclear.

**Invalid**

```sql
selectDistinctNames:
SELECT DISTINCT name
FROM player
GROUP BY name;
```

**Valid**

```sql
selectDistinctNames:
SELECT DISTINCT name
FROM player;
```

**Valid**

```sql
selectGroupedNames:
SELECT name
FROM player
GROUP BY name;
```

- The opt-in fix removes `DISTINCT`. Check whether separate groups can produce identical projected rows.
- Skips comments, string literals, and quoted identifiers.

### `standard:consistent-order-by-direction`

Reports `ORDER BY` clauses that mix explicit and implicit sort directions.

If one item specifies `ASC` or `DESC`, all items should do so. Otherwise all items can rely on the default direction.
Each subquery or window has its own ordering. The fix adds `ASC` after the complete expression,
before any `NULLS FIRST` or `NULLS LAST` modifier and before trailing comments.

**Invalid**

```sql
selectPlayers:
SELECT id, name, score
FROM player
ORDER BY name, score DESC;
```

**Valid**

```sql
selectPlayers:
SELECT id, name, score
FROM player
ORDER BY name ASC, score DESC;
```

**Valid**

```sql
selectPlayers:
SELECT id, name, score
FROM player
ORDER BY name, score;
```

```sql
SELECT
    ROW_NUMBER() OVER (
        ORDER BY
            score DESC,
            COALESCE(name, 'unknown') ASC NULLS LAST
    ) AS position,
    id
FROM player;
```

### `standard:consistent-set-operation-column-count`

Reports `UNION`, `INTERSECT`, and `EXCEPT` operations whose adjacent `SELECT` lists return different column counts.

**Invalid**

```sql
selectAllPlayers:
SELECT id, name
FROM active_player
UNION ALL
SELECT id
FROM archived_player;
```

**Valid**

```sql
selectAllPlayers:
SELECT id, name
FROM active_player
UNION ALL
SELECT id, name
FROM archived_player;
```

- No automatic fix is provided because the rule cannot know which branch should add or remove columns.
- Branches with wildcard targets are skipped because their result count is unknown.
- Skips comments, string literals, and quoted identifiers.

### `standard:consistent-reference-qualification`

Reports single-table `SELECT` result lists that mix qualified and unqualified simple column references.

**Invalid**

```sql
selectPlayers:
SELECT player.id, name
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT player.id, player.name
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT id, name
FROM player;
```

- Multi-table statements, expressions, and wildcard targets are ignored until name resolution can prove column origin.

### `standard:no-select-trailing-comma`

Reports trailing commas at the end of a `SELECT` clause.

This rule follows the standard rule set's conservative SQL style. Some dialects accept trailing select-list
commas, but sqldelight-check's standard style forbids them by default.

**Invalid**

```sql
selectPlayers:
SELECT id, name,
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT id, name
FROM player;
```

- Removes the trailing comma before `FROM`.
- Skips comments, string literals, and quoted identifiers.

**Why the fix is opt-in**

- Dialects differ on whether trailing select-list commas are accepted.
- The first implementation uses source text rather than SQLDelight select-clause facts.

### `standard:select-modifier-line-position`

Reports `SELECT DISTINCT` and `SELECT ALL` modifiers when the modifier is not on the same line as `SELECT`.

This rule follows the standard rule set's conservative SQL style. Keeping the modifier next to `SELECT` makes the row
deduplication or all-row intent visible at the statement start.

**Invalid**

```sql
selectNames:
SELECT
  DISTINCT name
FROM player;
```

**Valid**

```sql
selectNames:
SELECT DISTINCT name
FROM player;
```

- Skips comments, string literals, and quoted identifiers.

### `standard:select-target-newline`

Reports multiline `SELECT` lists that do not put every result expression on its
own line.

Single-line `SELECT` lists are accepted. The rule checks each list independently,
including lists without a `FROM` clause. `DISTINCT`, `DISTINCT ON (...)` and `ALL`
stay with `SELECT` when targets move. A leading comma stays with its target until a comma
position rule moves it. The same convention applies to `WITH`, `GROUP BY`, `ORDER BY` and
`INSERT` lists.

**Invalid**

```sql
selectPlayers:
SELECT id, name,
  age
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT
  id,
  name,
  age
FROM player;
```

- Only top-level `SELECT` list separators are considered.
- Skips comments, string literals, and quoted identifiers.

### `standard:clause-keyword-newline`

Reports major top-level `SELECT` clause keywords in multiline statements when the keyword does not start its own line
after indentation.

This is a conservative source-text rule. It checks top-level `SELECT`
statements and skips clauses inside parentheses.

**Checked clauses**

```text
FROM, WHERE, GROUP BY, HAVING, ORDER BY, LIMIT, OFFSET
```

**Invalid**

```sql
selectPlayers:
SELECT id FROM player WHERE score > 0
ORDER BY id LIMIT 10;
```

**Valid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE score > 0
ORDER BY id
LIMIT 10;
```

- Single-line SQL is accepted.
- Skips comments, string literals, quoted identifiers, and nested parenthesized clauses.

### `standard:cte-newline`

Reports multiline `WITH` clauses when a CTE definition does not start its own line after indentation.
For recursive queries, `WITH RECURSIVE` stays together.

**Invalid**

```sql
selectPlayers:
WITH recent AS (
  SELECT id FROM player
), active AS (
  SELECT id FROM player WHERE active = 1
)
SELECT id FROM recent;
```

**Valid**

```sql
selectPlayers:
WITH
  recent AS (
    SELECT id FROM player
  ),
  active AS (
    SELECT id FROM player WHERE active = 1
  )
SELECT id FROM recent;
```

- Single-line SQL is accepted.
- Skips comments, string literals, quoted identifiers, and nested parenthesized clauses.

### `standard:join-newline`

Reports top-level `JOIN` clauses in multiline statements when the join clause does not start its own line after
indentation. Join modifiers move together, including `LEFT OUTER JOIN`.

**Invalid**

```sql
selectPlayers:
SELECT player.id, team.name
FROM player INNER JOIN team ON team.id = player.team_id;
```

**Valid**

```sql
selectPlayers:
SELECT player.id, team.name
FROM player
INNER JOIN team ON team.id = player.team_id;
```

- Single-line SQL is accepted.
- Skips comments, string literals, quoted identifiers, and nested parenthesized joins.

### `standard:group-by-target-newline`

Reports multiline `GROUP BY` clauses when multiple grouping expressions share a line.

**Invalid**

```sql
selectScores:
SELECT team_id, age, COUNT(*)
FROM player
GROUP BY team_id, age,
  active;
```

**Valid**

```sql
selectScores:
SELECT team_id, age, COUNT(*)
FROM player
GROUP BY
  team_id,
  age,
  active;
```

- Single-line `GROUP BY` lists are accepted.
- Skips commas in nested expressions.

### `standard:order-by-target-newline`

Reports multiline `ORDER BY` clauses when multiple ordering expressions share a line.

**Invalid**

```sql
selectPlayers:
SELECT id, name, age
FROM player
ORDER BY name, age,
  id;
```

**Valid**

```sql
selectPlayers:
SELECT id, name, age
FROM player
ORDER BY
  name,
  age,
  id;
```

- Single-line `ORDER BY` lists are accepted.
- Skips commas in nested expressions.

### `standard:where-condition-newline`

Reports multiline `WHERE` clauses when same-level `AND` or `OR` operators do not start their own line after
indentation.

**Invalid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE active = 1 AND deleted_at IS NULL
  OR admin = 1;
```

**Valid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE active = 1
  AND deleted_at IS NULL
  OR admin = 1;
```

- Single-line `WHERE` clauses are accepted.
- Skips `AND` inside `BETWEEN ... AND ...`.

### `standard:case-branch-newline`

Reports multiline `CASE` expressions when `WHEN`, `THEN`, or `ELSE` branch keywords do not start their own line after
indentation.

**Invalid**

```sql
selectPlayers:
SELECT CASE WHEN active = 1 THEN 'active'
  ELSE 'inactive'
END AS status
FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT CASE
  WHEN active = 1
  THEN 'active'
  ELSE 'inactive'
END AS status
FROM player;
```

- Single-line `CASE` expressions are accepted.
- Skips comments, string literals, quoted identifiers, and nested branch keywords.

### `standard:constraint-newline`

Reports multiline `CREATE TABLE` definitions when table-level constraints or multiline column constraints do not start
their own line after indentation.

**Invalid**

```sql
CREATE TABLE player (
  id INTEGER PRIMARY KEY,
  name TEXT, UNIQUE (name)
);
```

**Valid**

```sql
CREATE TABLE player (
  id INTEGER PRIMARY KEY,
  name TEXT,
  UNIQUE (name)
);
```

- A safe fix moves the constraint to its own line using the current `CREATE TABLE` item indentation.
- Single-line `CREATE TABLE` definitions are accepted.
- Skips commas in nested expressions.

### `standard:insert-values-newline`

Reports multiline `INSERT` column and `VALUES` lists when multiple items share a line.

**Invalid**

```sql
INSERT INTO player (id, name,
  age)
VALUES (1, 'Ada',
  42);
```

**Valid**

```sql
INSERT INTO player (
  id,
  name,
  age
)
VALUES (
  1,
  'Ada',
  42
);
```

- Single-line `INSERT` column and `VALUES` lists are accepted.
- Skips commas in nested expressions.

## Joins and statement style

### `standard:no-right-join`

Reports `RIGHT JOIN` and `RIGHT OUTER JOIN`.

This rule follows the standard rule set's conservative SQL style. It has no automatic fix because rewriting the join safely
requires swapping relation order and preserving join predicates.

**Invalid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM player
RIGHT JOIN team ON team.id = player.team_id;
```

**Valid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM team
LEFT JOIN player ON team.id = player.team_id;
```

- Skips comments, string literals, and quoted identifiers.

### `standard:keyword-case`

Reports common SQL keywords that are not uppercase.

This rule is disabled by default. Enable `standard:keyword-case` explicitly when a project wants to enforce uppercase
SQL keywords.

This rule uses a conservative token scanner over SQLDelight source text and intentionally skips comments, string
literals, double-quoted identifiers, backtick identifiers, and bracket identifiers.

**Invalid**

```sql
select id, name
from player
where id is not null;
```

**Valid**

```sql
SELECT id, name
FROM player
WHERE id IS NOT NULL;
```

**Ignored**

```sql
-- select from where
SELECT 'select from where';
SELECT "from" FROM player;
```

- Replaces recognized keyword tokens with uppercase text.

**Why the fix is opt-in**

- SQL keywords are generally case-insensitive, but some dialects allow keyword-like identifiers in contexts that are
  difficult to classify without exposing SQLDelight PSI.
- The first implementation avoids comments and quoted text, but it does not yet use SQLDelight's AST to prove that a
  token is syntactically a keyword.

**Current keyword coverage**

```text
ADD, ALTER, AND, AS, ASC, BETWEEN, BY, CASE, CHECK, COLUMN, CONSTRAINT, CREATE,
DEFAULT, DELETE, DESC, DISTINCT, DROP, ELSE, END, EXISTS, FOREIGN, FROM, GROUP,
HAVING, IN, INDEX, INNER, INSERT, INTO, IS, JOIN, KEY, LEFT, LIKE, LIMIT, NOT,
ON, OR, ORDER, OUTER, PRIMARY, REFERENCES, RIGHT, SELECT, SET, TABLE, THEN,
UNION, UNIQUE, UPDATE, VALUES, WHEN, WHERE
```

### `standard:max-line-length`

Reports non-blank lines longer than 120 characters.

This rule follows the standard rule set's conservative SQL style. The first implementation is lint-only: it reports the
overflow range but does not attempt to reflow SQL, comments, or string literals.

**Invalid**

```sql
selectPlayers:
SELECT id, name, email, phone_number, address_line_1, address_line_2, city, region, postal_code, country, created_at, updated_at FROM player;
```

**Valid**

```sql
selectPlayers:
SELECT id, name, email
FROM player;
```

- Blank lines and whitespace-only lines are ignored.
- Comments and string literals count toward the line length because the rule checks source text length.

### `standard:no-leading-whitespace`

Reports files that start with spaces, tabs, CR, or LF before the first content character.

This is stricter than `standard:no-leading-blank-lines`: it also catches indentation before the first SQLDelight import,
schema statement, query label, or migration statement.

**Invalid**

```sql

CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

**Valid**

```sql
CREATE TABLE player (
  id INTEGER NOT NULL PRIMARY KEY
);
```

- Removes the leading whitespace range.
- Leaves empty files unchanged.

### `standard:statement-terminator`

Reports SQLDelight statement blocks that do not end with `;`.

For `.sqm` files, the rule checks migration statements. For `.sq` files, the rule uses SQLDelight labels and conservative
statement starts to avoid treating import lines or text inside strings as SQL statements.
In a named group, each member statement ends with `;` and the closing brace stands alone.

**Invalid**

```sql
selectAll:
SELECT id, name
FROM player
ORDER BY name
```

**Valid**

```sql
selectAll:
SELECT id, name
FROM player
ORDER BY name;
```

- Skips comments, string literals, and quoted identifiers.
- Skips trigger bodies until SQLDelight parser-backed statement ranges are exposed to rules.

### `standard:no-redundant-semicolons`

Reports repeated semicolon tokens separated only by whitespace.

This extends `standard:no-consecutive-semicolons`: it also catches cases such as `; ;` and a semicolon repeated on the
next line.

**Invalid**

```sql
selectAll:
SELECT id
FROM player;
;
```

**Valid**

```sql
selectAll:
SELECT id
FROM player;
```

- Keeps the first semicolon and removes the redundant semicolons plus safe surrounding whitespace.
- Skips comments, string literals, and quoted identifiers.

### `standard:consistent-column-references`

Reports `GROUP BY` and `ORDER BY` clauses that mix ordinal references with named or expression references.

Ordinal references such as `GROUP BY 1` are concise but become hard to read when mixed with names.

**Invalid**

```sql
selectScores:
SELECT team_id, name, SUM(score)
FROM player
GROUP BY 1, name;
```

**Valid**

```sql
selectScores:
SELECT team_id, name, SUM(score)
FROM player
GROUP BY team_id, name;
```

- `ORDER BY 1 DESC` and `ORDER BY 1 NULLS LAST` are treated as ordinal references.
- Parenthesized `ORDER BY` clauses, such as window clauses, are skipped by the source-text implementation.

### `standard:require-order-by-with-limit`

Reports top-level `SELECT` statements that use `LIMIT` or `OFFSET` without `ORDER BY`.

Rows returned by a limited query are not stable unless the query defines an ordering. The rule checks top-level SELECT
statements and ignores nested subqueries while the rule model remains source-text based.

**Invalid**

```sql
selectPlayers:
SELECT id, name
FROM player
LIMIT 10;
```

**Valid**

```sql
selectPlayers:
SELECT id, name
FROM player
ORDER BY name
LIMIT 10;
```

- Skips comments, string literals, quoted identifiers, and parenthesized nested query text.
- Compound SELECT and dialect-specific limit syntax may need parser-backed refinement.

### `standard:explicit-cross-join`

Reports `JOIN` clauses that do not provide `ON` or `USING` and are not explicitly written as `CROSS JOIN` or
`NATURAL JOIN`.

The rule makes intentional cartesian joins visible. It does not rewrite joins automatically because changing join type
syntax can affect readability and dialect behavior.

**Invalid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM player
JOIN team;
```

**Valid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM player
CROSS JOIN team;
```

- `JOIN ... ON ...` and `JOIN ... USING (...)` are accepted.
- Complex nested join syntax is handled conservatively until parser-backed join ranges are exposed.

### `standard:explicit-inner-join`

Reports bare `JOIN` clauses that provide `ON` or `USING` instead of explicitly writing `INNER JOIN`.

The rule keeps conditioned joins explicit while leaving outer, cross, and natural join syntax alone.

**Invalid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM player
JOIN team ON team.id = player.team_id;
```

**Valid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM player
INNER JOIN team ON team.id = player.team_id;
```

- `LEFT`, `RIGHT`, `FULL`, `CROSS`, `NATURAL`, and `INNER` joins are accepted.
- Complex nested join syntax is handled conservatively until parser-backed join ranges are exposed.

### `standard:no-distinct-parentheses`

Reports `SELECT DISTINCT(...)` syntax.

`DISTINCT` applies to the selected row, not to a function argument. Removing the parentheses makes the SQL intent match
the syntax more directly.

**Invalid**

```sql
selectNames:
SELECT DISTINCT(name)
FROM player;
```

**Valid**

```sql
selectNames:
SELECT DISTINCT name
FROM player;
```

- Removes parentheses for simple identifiers, dotted identifiers, and `*`.
- Reports complex or multiline expressions without a fix.

### `standard:no-else-null`

Reports `CASE` expressions with an explicit `ELSE NULL` branch.

`CASE` already returns `NULL` when no branch matches and no `ELSE` branch is provided, so the explicit null branch is
usually redundant.

**Invalid**

```sql
selectPlayerStatus:
SELECT CASE
  WHEN score > 10 THEN 'starter'
  ELSE NULL
END AS status
FROM player;
```

**Valid**

```sql
selectPlayerStatus:
SELECT CASE
  WHEN score > 10 THEN 'starter'
END AS status
FROM player;
```

- Skips comments, string literals, and quoted identifiers.

### `standard:no-unnecessary-statement-parentheses`

Reports redundant parentheses around a whole top-level `SELECT` statement.

This is a conservative source-text rule for statement parentheses. It only reports statement-level shapes such as a
SQLDelight query body or migration statement written as `(SELECT ...);`; expression parentheses and subquery parentheses
are left alone.

**Invalid**

```sql
selectPlayers:
(SELECT id, name
FROM player);
```

**Valid**

```sql
selectPlayers:
SELECT id, name
FROM player;
```

- Skips comments, string literals, and quoted identifiers.
- Skips compound or ambiguous parenthesized constructs.

### `standard:prefer-simple-boolean-case`

Reports `CASE WHEN predicate THEN TRUE ELSE FALSE END` and the inverse
`CASE WHEN predicate THEN FALSE ELSE TRUE END`.

These expressions can often be written as the predicate or its negation, but no fix is provided because SQL
three-valued logic can make an automatic rewrite change `NULL` behavior.

**Invalid**

```sql
selectActive:
SELECT CASE WHEN score > 10 THEN TRUE ELSE FALSE END AS active
FROM player;
```

**Valid**

```sql
selectActive:
SELECT score > 10 AS active
FROM player;
```

- Reports only exact single-branch boolean literal cases.
- Skips comments, string literals, and quoted identifiers.

### `standard:require-parentheses-for-mixed-boolean-operators`

Reports `WHERE`, `HAVING`, and join `ON` predicates that mix same-level `AND`
and `OR` operators without explicit parentheses.
Each parenthesized group and each subquery is checked separately.

SQL precedence makes `AND` bind more tightly than `OR`, but indentation alone
can make the intended grouping hard to review. This rule requires grouping to be
visible in the SQL text.

**Invalid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE active = 1
  AND deleted_at IS NULL
  OR admin = 1;
```

**Valid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE (active = 1 AND deleted_at IS NULL)
  OR admin = 1;
```

**Valid**

```sql
selectPlayers:
SELECT id
FROM player
WHERE active = 1
  AND (deleted_at IS NULL OR admin = 1);
```

- No automatic fix is provided because the correct grouping is semantic.
- Ignores the `AND` in `BETWEEN ... AND ...`.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-from-subquery`

Reports top-level `FROM (SELECT ...)` and `JOIN (SELECT ...)` subqueries.

This is a conservative source-text rule for subquery structure. It encourages moving the subquery to a CTE when the
subquery is a direct table expression in the top-level `FROM` or `JOIN` list.

**Invalid**

```sql
selectPlayers:
SELECT ranked.id
FROM (SELECT id FROM player) AS ranked;
```

**Valid**

```sql
selectPlayers:
WITH ranked AS (
  SELECT id
  FROM player
)
SELECT ranked.id
FROM ranked;
```

- Skips comments, string literals, quoted identifiers, and nested subqueries.
- Skips ambiguous constructs until parser-backed table-expression ranges are exposed.

### `standard:no-implicit-cross-join-comma`

Reports comma-separated `FROM` sources.

Comma joins hide the cross-join behavior inside punctuation. Prefer explicit `CROSS JOIN` so reviews can distinguish an
intentional Cartesian product from a missing join condition.

**Invalid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM player, team;
```

**Valid**

```sql
selectPlayerTeams:
SELECT player.id, team.name
FROM player
CROSS JOIN team;
```

- Reports each top-level comma in a `FROM` source list.
- Skips comments, string literals, quoted identifiers, and commas inside parentheses.

## Migrations and pagination

### `standard:no-transaction-in-migration`

Reports explicit transaction statements in SQLDelight `.sqm` migration files.

SQLDelight may run migrations in a transaction when the driver supports it. Explicit transaction statements in migration
files can conflict with that execution model and reduce portability across drivers.

**Invalid in `.sqm` files**

```sql
BEGIN TRANSACTION;
ALTER TABLE player ADD COLUMN score INTEGER;
COMMIT;
```

**Valid**

```sql
ALTER TABLE player ADD COLUMN score INTEGER;
```

- Applies only to `.sqm` files.
- Reports `BEGIN`, `COMMIT`, `ROLLBACK`, and `END TRANSACTION` outside comments, string literals, and quoted
  identifiers.

### `standard:no-drop-table-in-migration`

Reports `DROP TABLE` statements in SQLDelight `.sqm` migration files.

Dropping a table is a destructive migration. When it is intentional, keep the
exception explicit with a suppression comment and a reason.

**Invalid in `.sqm` files**

```sql
DROP TABLE player;
```

- Defaults to `Severity.Error`.
- Applies only to `.sqm` files.
- Skips comments, string literals, and quoted identifiers.

### `standard:no-offset-pagination`

Reports top-level `OFFSET` clauses.

Offset pagination can become slow on later pages and can skip or duplicate rows
when concurrent writes happen. Prefer keyset pagination for long-lived
SQLDelight APIs.

**Invalid**

```sql
listPlayers:
SELECT id, name
FROM player
ORDER BY id
LIMIT :limit OFFSET :offset;
```

**Valid**

```sql
listPlayersAfter:
SELECT id, name
FROM player
WHERE id > :lastSeenId
ORDER BY id
LIMIT :limit;
```

- Defaults to `Severity.Info`.

### `standard:no-order-by-ordinal`

Reports ordinal references in `GROUP BY` and `ORDER BY`.

Ordinal references silently change meaning when the select list changes. Named
references are safer in reviewed SQL and generated SQLDelight APIs.

**Invalid**

```sql
listPlayers:
SELECT id, name
FROM player
ORDER BY 2;
```

**Valid**

```sql
listPlayers:
SELECT id, name
FROM player
ORDER BY name;
```

- Accepts named references and expressions.

## SQLDelight parameters and declarations

### `standard:prefer-imported-mapped-type`

Reports fully qualified SQLDelight mapped type names in `.sq` files.

Importing mapped Kotlin types keeps SQL type declarations short while still making dependencies explicit at the top of
the file.

**Invalid**

```sql
CREATE TABLE user (
  id TEXT AS com.example.UserId NOT NULL
);
```

**Valid**

```sql
import com.example.UserId;

CREATE TABLE user (
  id TEXT AS UserId NOT NULL
);
```

- Adds the fully qualified type to the SQLDelight import block and replaces matching mapped type usages with the simple
  name.
- Leaves already imported types, wildcard-imported packages, and conflicting simple names alone.
- Applies only to `.sq` files.
- Defaults to `Severity.Info`.

### `standard:prefer-named-parameters`

Reports anonymous SQLDelight `?` parameters in `.sq` files.

Named parameters make generated Kotlin method signatures easier to read and keep argument order changes visible in code
review. SQLDelight variable arguments such as `IN ?` are allowed because they have a distinct call-site shape.

**Invalid**

```sql
selectByNameAndScore:
SELECT id, name
FROM player
WHERE name = ?
  AND score > ?;
```

**Valid**

```sql
selectByNameAndScore:
SELECT id, name
FROM player
WHERE name = :name
  AND score > :minimumScore;
```

- Applies only to `.sq` files.
- Skips `IN ?` variable arguments.
- Skips comments, string literals, and quoted identifiers.

### `standard:parameter-name-case`

Reports SQLDelight named parameters that are not lower camel case.

Named parameters become generated Kotlin parameter names. Lower camel case
keeps the generated API idiomatic and consistent with query label casing.

**Invalid**

```sql
selectByName:
SELECT id, name
FROM player
WHERE name = :PlayerName;
```

**Valid**

```sql
selectByName:
SELECT id, name
FROM player
WHERE name = :playerName;
```

- Applies only to `.sq` files.

### `standard:query-name-case`

Reports SQLDelight query labels that are not lower camel case.

Query labels become generated API members. Keeping them lower camel case makes the generated Kotlin API idiomatic and
predictable.

**Invalid**

```sql
Select_All:
SELECT id, name
FROM player;
```

**Valid**

```sql
selectAll:
SELECT id, name
FROM player;
```

- Applies only to `.sq` files.
- Checks labels that appear at the start of a source line.
- Leaves grouped statement names such as `upsertPlayer { ... }` alone when they are already lower camel case.

### `standard:avoid-model-bound-insert-for-public-api`

Reports SQLDelight model-bound inserts that use `INSERT INTO table VALUES ?`.

Model-bound inserts are concise, but they couple the generated method signature to the full table row shape. Explicit
column lists and named values are less fragile when generated APIs are public or shared across modules.

**Advisory**

```sql
insertPlayer:
INSERT INTO player
VALUES ?;
```

**Preferred for stable APIs**

```sql
insertPlayer:
INSERT INTO player(id, name)
VALUES (:id, :name);
```

- Defaults to `Severity.Info`.
- Applies only to `.sq` files.
- Skips comments, string literals, and quoted identifiers.

### `standard:consistent-parameter-names`

Reports repeated predicates on the same column that use different SQLDelight named parameters.

The rule is intentionally conservative. It only checks direct comparison predicates such as `name = :name` and
`name = :otherName`; it does not try to infer semantic equivalence across transformed expressions.

**Invalid**

```sql
selectByName:
SELECT id, name
FROM player
WHERE name = :name
   OR name = :otherName;
```

**Valid**

```sql
selectByName:
SELECT id, name
FROM player
WHERE name = :name
   OR name = :name;
```

- Applies only to `.sq` files.
- Checks direct named-parameter comparison predicates.

### `standard:require-query-label`

Reports executable statements in `.sq` files that are not introduced by a SQLDelight query label.

Executable SQL in `.sq` files becomes part of the generated API. Requiring labels makes that API surface intentional.

**Invalid**

```sql
SELECT id, name
FROM player;
```

**Valid**

```sql
selectAll:
SELECT id, name
FROM player;
```

- Applies only to `.sq` files.
- Excludes schema statements such as `CREATE TABLE`.
- A single label covers every statement in a grouped SQLDelight block, up to the closing `}`.

### `standard:grouped-statement-has-single-purpose`

Reports SQLDelight grouped statement blocks that mix reads and writes.

SQLDelight groups execute multiple statements together. Mixing `SELECT` with mutating statements makes generated APIs
harder to name and review. Write-only groups such as upserts are accepted.

**Invalid**

```sql
updateAndRead {
  UPDATE player
  SET name = :name
  WHERE id = :id;

  SELECT id, name
  FROM player;
}
```

**Valid**

```sql
upsertPlayer {
  UPDATE player
  SET name = :name
  WHERE id = :id;

  INSERT INTO player(id, name)
  VALUES (:id, :name);
}
```

- Defaults to `Severity.Info`.
- Applies only to `.sq` files.

## Predicates and ordering

### `standard:no-not-in-nullable-subquery`

Reports `NOT IN (SELECT ...)` subqueries that do not exclude `NULL` values.

`NOT IN` can produce surprising results when the subquery returns `NULL`. Prefer `NOT EXISTS`, or filter `NULL` values
inside the subquery.

**Invalid**

```sql
selectTeams:
SELECT id
FROM team
WHERE id NOT IN (
  SELECT team_id
  FROM player
);
```

**Valid**

```sql
selectTeams:
SELECT id
FROM team
WHERE id NOT IN (
  SELECT team_id
  FROM player
  WHERE team_id IS NOT NULL
);
```

- Reports `NOT IN` subqueries that do not contain an `IS NOT NULL` predicate.
- Skips `NOT IN` value lists.

### `standard:require-like-escape-for-user-input`

Reports parameterized `LIKE` predicates without an `ESCAPE` clause.

`%` and `_` in user input are wildcards unless escaping is explicit. Adding an
`ESCAPE` clause documents the escaping contract at the SQL boundary.

**Invalid**

```sql
searchPlayers:
SELECT id, name
FROM player
WHERE name LIKE :namePattern;
```

**Valid**

```sql
searchPlayers:
SELECT id, name
FROM player
WHERE name LIKE :namePattern ESCAPE '\';
```

- Defaults to `Severity.Info`.
- Reports parameterized patterns, not string literal patterns.

### `standard:require-where-index-friendly-predicate`

Reports common function-wrapped `WHERE` predicates such as `LOWER(name) = :name`.

Wrapping the column side of a predicate in a function can prevent ordinary indexes from being used. The rule only checks
common function-call comparison shapes and leaves schema-specific tuning to the database.

**Invalid**

```sql
selectByName:
SELECT id, name
FROM player
WHERE LOWER(name) = :name;
```

**Valid**

```sql
selectByName:
SELECT id, name
FROM player
WHERE normalized_name = :name;
```

- Defaults to `Severity.Info`.
- Checks `WHERE` clauses only.

### `standard:prefer-between-for-inclusive-range`

Reports simple inclusive ranges that can be written with `BETWEEN`.

The rule only checks direct `column >= lower AND column <= upper` shapes on the same expression. More complex boolean
logic is left alone.

**Invalid**

```sql
selectByScore:
SELECT id, name
FROM player
WHERE score >= :minimumScore AND score <= :maximumScore;
```

**Valid**

```sql
selectByScore:
SELECT id, name
FROM player
WHERE score BETWEEN :minimumScore AND :maximumScore;
```

- Provides an unsafe fix that rewrites `column >= lower AND column <= upper` as `column BETWEEN lower AND upper`.
- Defaults to `Severity.Info`.
- Reports only simple inclusive ranges on the same expression.

### `standard:require-explicit-null-ordering`

Reports `ORDER BY` items that specify `ASC` or `DESC` without `NULLS FIRST` or `NULLS LAST`.

Null ordering differs across databases. Making it explicit keeps sorted query results stable across dialects and
database settings.

**Invalid**

```sql
selectAll:
SELECT id, name
FROM player
ORDER BY name ASC;
```

**Valid**

```sql
selectAll:
SELECT id, name
FROM player
ORDER BY name ASC NULLS LAST;
```

- Defaults to `Severity.Info`.
- Reports explicit `ASC` and `DESC` directions that do not specify `NULLS FIRST` or `NULLS LAST`.

## Imports, labels and mapped types

### `standard:import-order`

Reports SQLDelight imports that are not sorted by package group and name.

**Invalid**

```sql
import com.example.UserType;
import kotlin.time.Instant;
```

**Valid**

```sql
import kotlin.time.Instant;
import com.example.UserType;
```

- A safe fix sorts the import block.
- Applies to `.sq` files only.

### `standard:no-duplicate-import`

Reports repeated SQLDelight import lines in `.sq` files.

- A safe fix removes the duplicate import line.

### `standard:no-wildcard-import`

Reports wildcard SQLDelight imports.

**Invalid**

```sql
import com.example.*;
```

### `standard:no-duplicate-query-label`

Reports duplicate SQLDelight query or grouped statement labels in one `.sq` file.

**Invalid**

```sql
selectAll:
SELECT id FROM player;

selectAll:
SELECT name FROM player;
```

### `standard:query-label-matches-operation`

Reports SQLDelight query labels whose leading verb does not match the labeled statement operation.

**Invalid**

```sql
deletePlayer:
SELECT id FROM player;
```

**Valid**

```sql
findPlayer:
SELECT id FROM player;
```

- Defaults to `Severity.Info`.

### `standard:mapped-type-name-case`

Reports SQLDelight mapped type names that do not look like Kotlin type names.

**Invalid**

```sql
CREATE TABLE player (
  enabled INTEGER AS boolean NOT NULL
);
```

**Valid**

```sql
CREATE TABLE player (
  enabled INTEGER AS Boolean NOT NULL
);
```

- Defaults to `Severity.Info`.
- The rule checks spelling style only; it does not resolve Kotlin types or column adapters.

### `standard:parameter-name-matches-column`

Reports simple equality predicates whose named SQLDelight parameter does not match the compared column name.

**Invalid**

```sql
findByUser:
SELECT id
FROM player
WHERE user_id = :id;
```

**Valid**

```sql
findByUser:
SELECT id
FROM player
WHERE user_id = :userId;
```

- Defaults to `Severity.Info`.
- Applies to simple `column = :parameter` predicates in `.sq` files.

### `standard:result-alias-name-case`

Reports result column aliases that are not snake case.

**Invalid**

```sql
selectPlayer:
SELECT player.name AS playerName
FROM player;
```

**Valid**

```sql
selectPlayer:
SELECT player.name AS player_name
FROM player;
```

- Defaults to `Severity.Info`.

### `standard:require-alias-for-duplicate-result-names`

Reports SELECT lists that expose the same result name more than once.

**Invalid**

```sql
playerWithTeam:
SELECT player.name, team.name
FROM player
JOIN team;
```

**Valid**

```sql
playerWithTeam:
SELECT player.name AS player_name, team.name AS team_name
FROM player
JOIN team;
```

### `standard:group-statement-count-limit`

Reports SQLDelight grouped statement blocks with more statements than the configured maximum.

**Configuration**

- `max`: maximum statement count, default `3`.

- Defaults to `Severity.Info`.

### `standard:view-name-case`

Reports `CREATE VIEW` names that are not snake case.

**Invalid**

```sql
CREATE VIEW ActiveUsers AS
SELECT id FROM users;
```

**Valid**

```sql
CREATE VIEW active_users AS
SELECT id FROM users;
```

- Defaults to `Severity.Info`.

### `standard:no-select-star-in-view`

Reports `SELECT *` in `CREATE VIEW` definitions.

**Invalid**

```sql
CREATE VIEW active_users AS
SELECT * FROM users WHERE active = 1;
```

**Valid**

```sql
CREATE VIEW active_users AS
SELECT id, name FROM users WHERE active = 1;
```

## Query complexity

### `standard:max-case-depth`

The outermost `CASE` counts as level one. The default `maxDepth` is `2`. Set it to a positive integer to change
the limit. This example exceeds a limit of `1` because the second `CASE` starts inside the first one.

```sql
SELECT CASE WHEN active THEN
  CASE WHEN paid THEN 'member' ELSE 'trial' END
ELSE 'inactive' END AS tier
FROM customer;
```

A flat `CASE` can test `active AND paid` first, then `active`.

### `standard:max-joins`

Counts `JOIN` clauses at the same parenthesis depth as the `SELECT`. The first excess join is reported.
The `max` option accepts a positive integer and defaults to `8`. With `max=1`, the join to `team` exceeds the limit.

```sql
SELECT player.name, team.name
FROM player
INNER JOIN membership ON membership.player_id = player.id
INNER JOIN team ON team.id = membership.team_id;
```

### `standard:max-subquery-depth`

Counts nested subquery blocks. The outer query does not count, and extra parentheses around expressions do not
increase the depth. Set `maxDepth` to a positive integer. The default is `3`.

With `maxDepth=1` the lookup in `league` is too deep. A join inside the first subquery can replace the second lookup.

```sql
SELECT name FROM player
WHERE team_id IN (
  SELECT id FROM team
  WHERE league_id IN (SELECT id FROM league WHERE active = 1)
);
```

## Schema changes and data access

### `standard:no-composite-primary-key`

This opt-in rule flags table-level primary keys with more than one column in `CREATE TABLE` statements.

```sql
CREATE TABLE membership (
  player_id INTEGER NOT NULL,
  team_id INTEGER NOT NULL,
  PRIMARY KEY (player_id, team_id)
);
```

Enable it when your application requires a single key. If you introduce a separate ID, keep a
`UNIQUE (player_id, team_id)` constraint to prevent duplicate memberships.

### `standard:no-delete-all`

Reports an explicit predicate that trivially matches every row, such as `WHERE 1 = 1` or `WHERE TRUE`.

```sql
DELETE FROM session WHERE 1 = 1;
```

To purge expired sessions, use a real cutoff such as `WHERE expires_at < :now`.

### `standard:no-delete-without-where`

A `DELETE` needs a `WHERE` at the same nesting level. A filter inside a subquery cannot restrict the outer
deletion. The rule skips foreign-key actions such as `ON DELETE CASCADE`.

```sql
DELETE FROM session;
```

For a single user, write `DELETE FROM session WHERE user_id = :userId;`.

### `standard:no-drop-column-in-migration`

Reports `ALTER TABLE … DROP COLUMN` in a `.sqm` migration. Older clients and queries may still read the column.

```sql
ALTER TABLE player DROP COLUMN nickname;
```

Stop using the column first. Plan how to retain or migrate existing values before dropping it.

### `standard:no-leading-wildcard-like`

Checks a quoted `LIKE` pattern whose first character is `%` or `_`. A leading wildcard can prevent a prefix
index lookup. The rule cannot inspect patterns passed through bind parameters.

```sql
SELECT id FROM player WHERE name LIKE '%son';
```

For a prefix search, put the wildcard at the end, as in `LIKE 'Son%'`. Keep the original pattern when a
suffix search is intentional.

### `standard:no-rename-column-in-migration`

Reports column renames in `.sqm` files. An application still selecting `nickname` would fail after this change.

```sql
ALTER TABLE player RENAME COLUMN nickname TO display_name;
```

When old and new clients overlap, add and populate the new column before retiring the old name.

### `standard:no-rename-table-in-migration`

Reports `ALTER TABLE … RENAME TO` in `.sqm` files. Existing queries that use the previous table name
need to move with the schema change.

```sql
ALTER TABLE player RENAME TO account;
```

Check joins, views and writes that still use `player` before scheduling the migration.

### `standard:no-select-star`

Flags a wildcard at the result-list level of a `SELECT … FROM` query. This includes `player.*`.
The star inside `COUNT(*)` is nested in a function and is ignored.

```sql
selectPlayer:
SELECT *
FROM player
WHERE id = :id;
```

List the result columns explicitly, for example `SELECT id, name FROM player WHERE id = :id;`.
A new column will then leave the generated result type unchanged.

### `standard:no-unbounded-select`

Checks named, top-level `SELECT` queries in `.sq` files for an outer `WHERE` or `LIMIT`. An `ORDER BY`
alone leaves the result unbounded. Aggregate-only queries such as `SELECT COUNT(*) FROM player` are exempt.

```sql
recentPlayers:
SELECT id, name FROM player ORDER BY joined_at DESC;
```

Use `LIMIT :pageSize` if the caller only displays the most recent players.

### `standard:no-update-all`

Reports updates guarded by an obvious always-true predicate such as `WHERE TRUE` or `WHERE 1 = 1`.

```sql
UPDATE player SET active = 0 WHERE TRUE;
```

Use a condition that selects the intended rows, such as `WHERE last_seen < :cutoff`.

### `standard:no-update-without-where`

Checks for a `WHERE` on the update itself. The filter in this subquery chooses a value but leaves every
player eligible for the update.

```sql
UPDATE player SET team_id = (SELECT id FROM team WHERE name = :teamName);
```

Add `WHERE id = :playerId` after the subquery. The rule skips the `DO UPDATE` action in an upsert.

### `standard:prefer-explicit-column-list-in-insert`

Flags an `INSERT INTO … VALUES` statement without a column list. For example,
`INSERT INTO player VALUES (:id, :name);` depends on the order of the columns in the table.

```sql
INSERT INTO player (id, name) VALUES (:id, :name);
```

The explicit list keeps the binding clear if a later migration adds an optional column.
