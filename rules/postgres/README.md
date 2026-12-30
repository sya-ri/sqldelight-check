# PostgreSQL rules

For a PostgreSQL database, sqldelight-check looks for SQL that can block writes, scan existing rows or break older clients. It checks the statements in each file without querying the live schema. Three deprecated rule IDs remain available for existing configurations. Automatic checks use their `standard` replacements.

## Rule summary

| Rule ID | Default | Severity | Fix | Purpose |
| --- | --- | --- | --- | --- |
| [`postgres:excessive-locks`](#postgresexcessive-locks) | On | Warning | None | Flag index builds that can block writes. |
| [`postgres:require-concurrent-index`](#postgresrequire-concurrent-index) | On | Warning | None | Build indexes concurrently on existing tables. |
| [`postgres:no-concurrent-index-in-transaction`](#postgresno-concurrent-index-in-transaction) | On | Warning | None | Keep concurrent index creation outside transactions. |
| [`postgres:require-not-valid-constraint`](#postgresrequire-not-valid-constraint) | On | Warning | None | Separate adding a constraint from validating existing rows. |
| [`postgres:no-set-not-null-on-existing-column`](#postgresno-set-not-null-on-existing-column) | On | Warning | None | Plan how to validate an existing column before requiring a value. |
| [`postgres:no-add-column-with-volatile-default`](#postgresno-add-column-with-volatile-default) | On | Warning | None | Review computed defaults on newly added columns. |
| [`postgres:prefer-identity-over-serial`](#postgresprefer-identity-over-serial) | On | Warning | None | Use identity columns for generated keys. |
| [`postgres:no-drop-column`](#postgresno-drop-column) | Off | Error | None | Deprecated check for dropping columns. |
| [`postgres:no-rename-column`](#postgresno-rename-column) | Off | Error | None | Deprecated check for renaming columns. |
| [`postgres:no-rename-table`](#postgresno-rename-table) | Off | Error | None | Deprecated check for renaming tables. |
| [`postgres:reindex-concurrently`](#postgresreindex-concurrently) | On | Warning | None | Rebuild indexes without blocking normal writes. |
| [`postgres:risky-alter-table`](#postgresrisky-alter-table) | On | Warning | None | Review table changes that can hold strong locks. |

## `postgres:excessive-locks`

This rule checks `CREATE INDEX` and `CREATE UNIQUE INDEX` without `CONCURRENTLY`. A regular index build can block writes to the table until the build finishes.

```sql
CREATE INDEX player_name ON player(name);
```

The detection and exceptions are the same as for [`postgres:require-concurrent-index`](#postgresrequire-concurrent-index). If you see both warnings on one statement, you can disable either rule and keep the other.

## `postgres:require-concurrent-index`

For an existing table, add `CONCURRENTLY` to a regular or unique index build.

```sql
CREATE UNIQUE INDEX CONCURRENTLY player_email ON player(email);
```

The check skips indexes on tables created earlier in the same `.sqm` migration. An earlier `CREATE TABLE IF NOT EXISTS` still allows a pre-existing table, so the check continues to apply.

## `postgres:no-concurrent-index-in-transaction`

PostgreSQL rejects a concurrent index build inside a transaction. The rule tracks `BEGIN` or `START TRANSACTION` through `COMMIT` or `END` in the same file.

```sql
BEGIN;
CREATE INDEX CONCURRENTLY player_name ON player(name);
COMMIT;
```

Run the index statement separately. Check whether the migration runner also wraps the file in a transaction, since the rule only sees explicit SQL.

## `postgres:require-not-valid-constraint`

The rule flags `ALTER TABLE … ADD CONSTRAINT` without `NOT VALID`. For a check constraint or foreign key, you can enforce it on new writes first and validate existing rows in a later migration.

```sql
ALTER TABLE player
    ADD CONSTRAINT player_name_check CHECK (name <> '') NOT VALID;
```

After resolving any violations, run `ALTER TABLE player VALIDATE CONSTRAINT player_name_check;`. The rule can also flag constraint types that PostgreSQL cannot add with `NOT VALID`. For a unique constraint, consider building a unique index concurrently and attaching it with `UNIQUE USING INDEX`.

## `postgres:no-set-not-null-on-existing-column`

`ALTER COLUMN … SET NOT NULL` can require scanning existing rows while holding a strong lock.

```sql
ALTER TABLE player ALTER COLUMN name SET NOT NULL;
```

Backfill missing values and validate a `CHECK (name IS NOT NULL)` constraint before setting `NOT NULL`. The check still reports the statement because it doesn't inspect previously validated constraints.

## `postgres:no-add-column-with-volatile-default`

The rule looks for `ALTER TABLE … ADD COLUMN … DEFAULT` followed by `CURRENT_TIMESTAMP`, `now`, `gen_random_uuid`, `random` or `uuid_generate_v4`. This list includes stable expressions such as `now()`, so a warning alone doesn't establish that PostgreSQL will rewrite the table.

```sql
ALTER TABLE player ADD COLUMN public_id UUID DEFAULT gen_random_uuid();
```

For a large table, add the column without a default, set a default for future inserts and backfill existing rows in batches.

## `postgres:prefer-identity-over-serial`

The rule matches `SMALLSERIAL`, `SERIAL` and `BIGSERIAL` in a statement.

```sql
CREATE TABLE player (id BIGSERIAL PRIMARY KEY);
```

Use `id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY` to allow explicit IDs, or `GENERATED ALWAYS AS IDENTITY` if ordinary inserts should use generated IDs.

## `postgres:no-drop-column`

This deprecated rule matches `ALTER TABLE … DROP COLUMN` when explicitly enabled. Use `standard:no-drop-column-in-migration` for migration files.

```sql
ALTER TABLE player DROP COLUMN old_name;
```

Remove reads and writes to `old_name` before dropping it. Allow time for older app versions to stop using the column.

## `postgres:no-rename-column`

This deprecated rule matches `ALTER TABLE … RENAME COLUMN` when explicitly enabled. Use `standard:no-rename-column-in-migration` for migration files.

```sql
ALTER TABLE player RENAME COLUMN name TO display_name;
```

If old and new clients must coexist, add the new column first, keep both values in sync and move callers before retiring the old column.

## `postgres:no-rename-table`

This deprecated rule matches `ALTER TABLE … RENAME TO` when explicitly enabled. Use `standard:no-rename-table-in-migration` for migration files.

```sql
ALTER TABLE player RENAME TO players;
```

Check which queries, jobs and deployed app versions still use `player` before changing the name.

## `postgres:reindex-concurrently`

The rule warns on `REINDEX` without `CONCURRENTLY`. It skips `REINDEX SYSTEM` because PostgreSQL doesn't support concurrent reindexing of system catalogs.

```sql
REINDEX INDEX player_name_idx;
```

For an eligible index, use `REINDEX INDEX CONCURRENTLY player_name_idx;` outside a transaction block.

## `postgres:risky-alter-table`

The rule flags `DROP COLUMN`, `ALTER COLUMN … TYPE`, `ALTER COLUMN … SET NOT NULL` and `ADD CONSTRAINT` without `NOT VALID`. A single statement can also trigger a more specific check.

```sql
ALTER TABLE player ALTER COLUMN name TYPE text;
```

Check the lock duration and whether the conversion rewrites the table on your PostgreSQL version. If a rewrite would block traffic for too long, consider adding a new column and copying data in batches.
