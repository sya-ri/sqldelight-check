# MySQL rules

For a MySQL database, sqldelight-check looks for SQL patterns that can block writes, change data or make a schema harder to migrate. It checks the source files without connecting to a server. The table rename check runs only on `.sqm` migrations.

## Rule summary

| Rule ID | Default | Severity | Fix | Purpose |
| --- | --- | --- | --- | --- |
| [`mysql:no-utf8-charset`](#mysqlno-utf8-charset) | On | Warning | None | Prefer `utf8mb4` for new tables. |
| [`mysql:no-copy-algorithm`](#mysqlno-copy-algorithm) | On | Warning | None | Avoid forcing a table copy during an online migration. |
| [`mysql:no-exclusive-lock`](#mysqlno-exclusive-lock) | On | Error | None | Avoid blocking all access to a table during a change. |
| [`mysql:no-rename-table-in-migration`](#mysqlno-rename-table-in-migration) | On | Error | None | Keep table names available to older app versions. |
| [`mysql:no-replace-into`](#mysqlno-replace-into) | On | Error | None | Avoid deleting and reinserting a row when updating it. |
| [`mysql:no-zero-date-default`](#mysqlno-zero-date-default) | On | Warning | None | Avoid zero dates as column defaults. |
| [`mysql:no-display-width-integer`](#mysqlno-display-width-integer) | On | Warning | None | Remove deprecated integer display widths. |
| [`mysql:require-index-prefix-length`](#mysqlrequire-index-prefix-length) | On | Warning | None | Specify a prefix length when indexing `TEXT` or `BLOB` columns. |
| [`mysql:risky-alter-table`](#mysqlrisky-alter-table) | On | Warning | None | Review column changes that can lock or rebuild a table. |

## `mysql:no-utf8-charset`

The rule matches `CHARSET=utf8` and `CHARACTER SET utf8`. MySQL's legacy `utf8` character set supports up to three bytes per character.

```sql
CREATE TABLE player (name TEXT) CHARSET=utf8;
```

Use `CHARSET=utf8mb4` to support characters that need four bytes.

## `mysql:no-copy-algorithm`

An explicit `ALGORITHM=COPY` requests a table copy, which can block writes for the duration of the copy.

```sql
ALTER TABLE player ADD COLUMN score INT, ALGORITHM=COPY;
```

Check whether the operation, storage engine and server version support `ALGORITHM=INSTANT` or `ALGORITHM=INPLACE` before choosing an alternative.

## `mysql:no-exclusive-lock`

`LOCK=EXCLUSIVE` prevents other sessions from reading or writing the table during the change.

```sql
ALTER TABLE player ADD COLUMN score INT, LOCK=EXCLUSIVE;
```

If the operation must allow concurrent reads and writes, check whether it supports `LOCK=NONE`. MySQL rejects the request when that level of concurrency is unavailable.

## `mysql:no-rename-table-in-migration`

A statement starting with `RENAME TABLE` in a `.sqm` file triggers an error. The same statement in a `.sq` file is outside this rule's scope.

```sql
RENAME TABLE player TO user_player;
```

Older app versions still query `player`. Keep the old name available until all callers can use the new schema.

## `mysql:no-replace-into`

The rule looks for the first `REPLACE INTO` in a file. When a key conflicts, MySQL can delete the existing row and insert a new one. Columns omitted from the new row can lose their previous values.

```sql
REPLACE INTO player (id, name) VALUES (1, 'Ada');
```

Use `UPDATE player SET name = 'Ada' WHERE id = 1` to change an existing name. If a missing row should be created, consider `INSERT … ON DUPLICATE KEY UPDATE`.

## `mysql:no-zero-date-default`

The rule scans the source text for a quoted `0000-00-00` after `DEFAULT`, optionally followed by a time inside the quotes. Strict SQL modes can reject these defaults.

```sql
CREATE TABLE event (created_at DATE DEFAULT '0000-00-00');
```

Use `DATE DEFAULT NULL` if an unknown date is valid, or require the caller to provide a real date.

## `mysql:no-display-width-integer`

A parenthesized width on `TINYINT`, `SMALLINT`, `MEDIUMINT`, `INT`, `INTEGER` or `BIGINT` triggers a warning. The width has no effect on the range of values the column can store.

```sql
CREATE TABLE player (score INT(11));
```

Use `score INT` for the same numeric range.

## `mysql:require-index-prefix-length`

The rule compares columns in `CREATE INDEX` and `CREATE UNIQUE INDEX` with text and BLOB column names declared in the same file. It matches by column name across the file, so check the table when several tables share a column name.

```sql
CREATE TABLE player (name TEXT);
CREATE INDEX player_name ON player(name);
```

Use a prefix such as `CREATE INDEX player_name ON player(name(32))`. Choose a length that distinguishes enough values for your queries. A unique prefix index enforces uniqueness on the prefix alone.

## `mysql:risky-alter-table`

The rule reports `ALTER TABLE` statements containing `MODIFY COLUMN`, `CHANGE COLUMN` or `DROP COLUMN`. A simple `ADD COLUMN` or `RENAME COLUMN` doesn't trigger this check.

```sql
ALTER TABLE player MODIFY COLUMN name VARCHAR(255);
```

Check the algorithm and lock level for the change on the target MySQL version. Test it with a table of comparable size before scheduling the migration.
