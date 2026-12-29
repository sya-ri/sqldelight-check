---
layout: home
title: sqldelight-check
titleTemplate: SQLDelight linting and formatting
hero:
  name: sqldelight-check
  text: Check SQL in Gradle
  tagline: Lint SQLDelight queries and migrations, apply formatting fixes and review diagnostics in CI.
  actions:
    - theme: brand
      text: Check your first query
      link: /getting-started
    - theme: alt
      text: Find a rule
      link: /rules/
---

<div class="home-example">
<div>

## Catch a query that returns too much

```sql
selectAll:
SELECT *
FROM player
ORDER BY name ASC;
```

[`standard:no-select-star`](./rules/standard.md#standardno-select-star) flags the wildcard.
List the columns your caller needs so that adding a column to `player` leaves this result unchanged.

</div>
<div>

## In an existing project

- [Set rule severity](./configuration.md) for a single database.
- [Record a baseline](./suppressions.md#baseline) to check new work first.
- [Publish a report](./reports.md) when a pull request fails.
- [Write a rule](./rule-set-authors.md) for a convention unique to your project.

</div>
</div>
