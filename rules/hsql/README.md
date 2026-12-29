# HSQL rules

For an HSQL database, sqldelight-check looks for administrative commands and file dependencies in SQLDelight sources. It checks each statement separately and ignores keywords in comments and string literals.

## Rule summary

| Rule ID | Default | Severity | Fix | Purpose |
| --- | --- | --- | --- | --- |
| [`hsql:no-database-file-settings`](#hsqlno-database-file-settings) | On | Error | None | Configure storage settings when provisioning the database. |
| [`hsql:no-system-operations`](#hsqlno-system-operations) | On | Error | None | Run administrative commands separately from schema changes. |
| [`hsql:no-text-table-source`](#hsqlno-text-table-source) | On | Warning | None | Avoid dependencies on external files in a schema. |

## `hsql:no-database-file-settings`

`SET DATABASE` and `SET FILES` change settings for the whole database. The following statements change the default table type and the delay before writes reach disk.

```sql
SET DATABASE DEFAULT TABLE TYPE CACHED;
SET FILES WRITE DELAY 10;
```

Apply these settings when provisioning the database so each environment can choose its own storage policy.

## `hsql:no-system-operations`

The rule reports `BACKUP DATABASE`, `CHECKPOINT`, `PERFORM EXPORT`, `PERFORM IMPORT`, `SCRIPT` and `SHUTDOWN`. For example, a migration containing this command would also reorganize the database files.

```sql
CHECKPOINT DEFRAG;
```

Schedule the operation in a maintenance job so you can control when it runs.

## `hsql:no-text-table-source`

Both `CREATE TEXT TABLE` and `SET TABLE … SOURCE` trigger a warning. This example depends on a CSV file that may be missing when the same schema runs on another machine.

```sql
CREATE TEXT TABLE player (id BIGINT PRIMARY KEY, name VARCHAR(128));
SET TABLE player SOURCE 'player.csv;fs=,';
```

If the CSV only supplies initial data, create a regular table and import the rows in a separate setup step.
