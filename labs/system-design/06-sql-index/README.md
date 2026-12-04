# Lab 6 (day 16): indexes make or break queries

> **NOT VERIFIED.** There was no Docker daemon or Postgres available when this lab was written, so none of
> the SQL or the compose file has been executed. The SQL targets PostgreSQL 16 and was written carefully, but
> if a statement errors, treat that as a (small) debugging exercise, and please fix the file.

## Start Postgres
```bash
cd labs/system-design/06-sql-index
docker compose up -d                  # Postgres 16 on localhost:5433, db "tripdesk", password "pw"
docker compose ps                     # wait for (healthy)
```
No Docker? Any local Postgres works: `psql -f sql/01_schema.sql` etc. (create a database first).

## Load the data (about 2M rows, ~150 MB)
```bash
docker compose exec -T pg psql -U postgres -d tripdesk -f /lab/01_schema.sql
docker compose exec -T pg psql -U postgres -d tripdesk -f /lab/02_data.sql
```

## Do the tasks
Open an interactive session and paste the sections of `sql/03_tasks.sql` one by one:
```bash
docker compose exec pg psql -U postgres -d tripdesk
```
Nine tasks: baseline `EXPLAIN (ANALYZE, BUFFERS)`, composite index, column order, leftmost prefix, low cardinality,
covering index, write cost of indexes, when the planner ignores an index, keyset vs OFFSET pagination.
Write each answer as a comment, then compare with `solution/04_indexes.sql`.

## Stop
```bash
docker compose down -v
```
Numbers differ by machine; compare the *shape* of the plans (Seq Scan vs Index Scan, presence of a Sort node,
buffers touched), which is what an interviewer cares about.
