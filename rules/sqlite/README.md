# SQLite rules

For a SQLite database, sqldelight-check examines the SQL in each file for conflict handling, primary key declarations and schema changes. The foreign key check follows the order of statements within a single `.sqm` migration.

## Rule summary

| Rule ID | Default | Severity | Fix | Purpose |
| --- | --- | --- | --- | --- |
| [`sqlite:consistent-conflict-resolution`](#sqliteconsistent-conflict-resolution) | On | Warning | None | Use one conflict resolution style per file. |
| [`sqlite:foreign-keys-restored`](#sqliteforeign-keys-restored) | On | Warning | None | Restore foreign key enforcement after disabling it in a migration. |
| [`sqlite:prefer-integer-primary-key`](#sqliteprefer-integer-primary-key) | On | Warning | None | Use `INTEGER PRIMARY KEY` for a rowid alias. |
| [`sqlite:no-autoincrement-without-need`](#sqliteno-autoincrement-without-need) | On | Warning | None | Avoid the cost of `AUTOINCREMENT` when rowid reuse is acceptable. |
| [`sqlite:no-alter-table-complex-change`](#sqliteno-alter-table-complex-change) | On | Warning | None | Plan how to change columns and constraints in SQLite. |
| [`sqlite:prefer-without-rowid-for-composite-pk`](#sqliteprefer-without-rowid-for-composite-pk) | On | Warning | None | Consider storing rows by their composite primary key. |

## `sqlite:consistent-conflict-resolution`

The rule distinguishes `INSERT OR REPLACE`, `REPLACE INTO` and `ON CONFLICT … DO UPDATE`. Mixing two or more styles in one file produces a warning at each occurrence, even across different tables.

```sql
INSERT OR REPLACE INTO player (id, name) VALUES (1, 'Ada');
REPLACE INTO team (id, name) VALUES (1, 'Core');
```

The two statements above use equivalent replacement syntax, so you can use `INSERT OR REPLACE` for both. Check the intended behavior before changing an upsert. Replacement can delete an existing row, while `DO UPDATE` modifies it.

## `sqlite:foreign-keys-restored`

In a `.sqm` migration, the rule looks for the first `PRAGMA foreign_keys = OFF` and warns if no `PRAGMA foreign_keys = ON` follows it in the same file.

```sql
PRAGMA foreign_keys = OFF;
DROP TABLE player;
```

If the migration needs to disable enforcement, restore it with `PRAGMA foreign_keys = ON;` after the work. SQLite ignores changes to this setting inside a transaction, so check where the migration runner opens and commits transactions.

## `sqlite:prefer-integer-primary-key`

The rule matches `INT`, `BIGINT` or `LONG` immediately followed by `PRIMARY KEY`. In a rowid table the declaration below creates a separate key.

```sql
CREATE TABLE player (id INT PRIMARY KEY);
```

Use `id INTEGER PRIMARY KEY` if `id` should alias SQLite's internal rowid. SQLite can then assign an ID when you omit it on insert.

## `sqlite:no-autoincrement-without-need`

The rule flags `AUTOINCREMENT` whenever it appears. An `INTEGER PRIMARY KEY` already generates a rowid when you insert a row without specifying one.

```sql
CREATE TABLE player (id INTEGER PRIMARY KEY AUTOINCREMENT);
```

Keep `AUTOINCREMENT` if SQLite must avoid automatically reusing rowids from previously committed rows. That guarantee costs extra writes to `sqlite_sequence`.

## `sqlite:no-alter-table-complex-change`

The rule flags `ALTER COLUMN`, `ADD CONSTRAINT` and `DROP CONSTRAINT` in `ALTER TABLE` statements. For example, SQLite cannot add a unique constraint with this syntax.

```sql
ALTER TABLE player ADD CONSTRAINT player_name_unique UNIQUE (name);
```

For this uniqueness requirement, use `CREATE UNIQUE INDEX player_name_unique ON player(name)` after checking for duplicates. If the change requires a new table definition, rebuild the table and copy the data in a migration.

## `sqlite:prefer-without-rowid-for-composite-pk`

A `CREATE TABLE` statement with a multi-column `PRIMARY KEY` and no `WITHOUT ROWID` clause triggers a warning.

```sql
CREATE TABLE player_score (
    player_id INTEGER,
    season INTEGER,
    PRIMARY KEY (player_id, season)
);
```

Append `WITHOUT ROWID` after the closing parenthesis to store rows by `(player_id, season)`. Check that every key column has a value and that callers can work without a separate rowid.
