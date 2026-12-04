-- Run this file section by section in psql (or: docker compose exec pg psql -U postgres -d tripdesk -f /lab/03_tasks.sql).
-- Write your answers as comments in the marked places, then compare with solution/04_indexes.sql.
\timing on

-- =====================================================================================
-- TASK 1: baseline. Before any index.
-- Record: plan node type, "Execution Time", "Buffers: shared hit/read".
-- =====================================================================================
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM bookings
WHERE traveller_id = 4242 AND status = 'PAID'
ORDER BY created_at DESC
LIMIT 10;
-- ANSWER: node =            time =            buffers =

-- =====================================================================================
-- TASK 2: create the composite index from the day-16 notes, then re-run TASK 1.
--   Expect: Index Scan (no Sort node), time down by 2-3 orders of magnitude.
-- =====================================================================================
CREATE INDEX idx_bookings_traveller_status_created
    ON bookings (traveller_id, status, created_at DESC);

EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM bookings
WHERE traveller_id = 4242 AND status = 'PAID'
ORDER BY created_at DESC
LIMIT 10;
-- ANSWER: why did the Sort disappear?

-- =====================================================================================
-- TASK 3: column ORDER matters. Create the "wrong" order and compare plans for the same query.
--   Which index does the planner pick? Why is (created_at, ...) bad for an equality-on-traveller query?
-- =====================================================================================
CREATE INDEX idx_bookings_wrong_order ON bookings (created_at DESC, status, traveller_id);

EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM bookings
WHERE traveller_id = 4242 AND status = 'PAID'
ORDER BY created_at DESC
LIMIT 10;
-- Now hide the good index inside a transaction and see what the planner does with only the wrong one:
BEGIN;
DROP INDEX idx_bookings_traveller_status_created;     -- DDL is transactional in Postgres
EXPLAIN (ANALYZE, BUFFERS)
SELECT * FROM bookings
WHERE traveller_id = 4242 AND status = 'PAID'
ORDER BY created_at DESC
LIMIT 10;
ROLLBACK;                                              -- the good index is back
DROP INDEX idx_bookings_wrong_order;
-- ANSWER: rule for ordering columns in a composite index (equality first, then range/sort):

-- =====================================================================================
-- TASK 4: the leftmost-prefix rule. Which of these can use idx_bookings_traveller_status_created efficiently?
--   (a) WHERE traveller_id = 4242
--   (b) WHERE status = 'PAID'
--   (c) WHERE traveller_id = 4242 AND created_at > now() - interval '30 days'
-- =====================================================================================
EXPLAIN (ANALYZE, BUFFERS) SELECT count(*) FROM bookings WHERE traveller_id = 4242;
EXPLAIN (ANALYZE, BUFFERS) SELECT count(*) FROM bookings WHERE status = 'PAID';
EXPLAIN (ANALYZE, BUFFERS) SELECT count(*) FROM bookings
    WHERE traveller_id = 4242 AND created_at > now() - interval '30 days';
-- ANSWER (a): ...   (b): ...   (c): ...

-- =====================================================================================
-- TASK 5: low cardinality. status has 3 values, so ~1/3 of the table matches.
--   Create an index on status alone and look at the plan for status = 'PAID'.
--   Does the planner use it? Why (or why not)? What does it prefer instead?
-- =====================================================================================
CREATE INDEX idx_bookings_status ON bookings (status);
ANALYZE bookings;
EXPLAIN (ANALYZE, BUFFERS) SELECT count(*) FROM bookings WHERE status = 'PAID';
EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM bookings WHERE status = 'PAID' LIMIT 10;
-- ANSWER:

-- =====================================================================================
-- TASK 6: covering index. Dashboard query only needs (traveller_id, status, amount_cents).
--   Add INCLUDE so Postgres can answer from the index alone ("Index Only Scan", Heap Fetches ~ 0).
--   Hint: VACUUM sets the visibility map that makes index-only scans possible.
-- =====================================================================================
VACUUM (ANALYZE) bookings;
EXPLAIN (ANALYZE, BUFFERS)
SELECT status, amount_cents FROM bookings WHERE traveller_id = 4242 AND status = 'PAID';
-- TODO: write the CREATE INDEX ... INCLUDE (...) statement, re-run, and note "Index Only Scan" + "Heap Fetches".

-- =====================================================================================
-- TASK 7: what indexes cost on writes. Time a bulk insert with 0, then 3 indexes.
--   (this inserts 200k rows into a scratch copy, so the main table stays untouched)
-- =====================================================================================
DROP TABLE IF EXISTS bookings_scratch;
CREATE TABLE bookings_scratch (LIKE bookings INCLUDING DEFAULTS);
-- 7a: no secondary indexes
INSERT INTO bookings_scratch (trip_id, traveller_id, status, amount_cents, created_at)
SELECT trip_id, traveller_id, status, amount_cents, created_at FROM bookings LIMIT 200000;
-- note the time, then:
TRUNCATE bookings_scratch;
CREATE INDEX ON bookings_scratch (traveller_id, status, created_at DESC);
CREATE INDEX ON bookings_scratch (trip_id);
CREATE INDEX ON bookings_scratch (created_at);
-- 7b: three secondary indexes
INSERT INTO bookings_scratch (trip_id, traveller_id, status, amount_cents, created_at)
SELECT trip_id, traveller_id, status, amount_cents, created_at FROM bookings LIMIT 200000;
-- ANSWER: slowdown factor = ...   (each insert must update every index)
DROP TABLE bookings_scratch;

-- =====================================================================================
-- TASK 8: when the planner ignores an index. Run each and explain the plan.
-- =====================================================================================
-- (a) function on the column defeats a plain index:
EXPLAIN SELECT * FROM bookings WHERE traveller_id::text = '4242';
-- (b) fetching most of the table: seq scan wins
EXPLAIN SELECT * FROM bookings WHERE traveller_id < 40000;
-- (c) stale statistics: delete a big chunk without ANALYZE and compare estimated vs actual rows
-- ANSWER (a): ...   (b): ...

-- =====================================================================================
-- TASK 9: keyset pagination vs OFFSET. Page deep into one traveller's bookings.
-- =====================================================================================
EXPLAIN (ANALYZE) SELECT * FROM bookings ORDER BY created_at DESC OFFSET 1000000 LIMIT 20;
-- compare with a keyset query on an indexed column:
CREATE INDEX IF NOT EXISTS idx_bookings_created ON bookings (created_at DESC, id DESC);
EXPLAIN (ANALYZE)
SELECT * FROM bookings
WHERE (created_at, id) < (now() - interval '100 days', 9223372036854775807)
ORDER BY created_at DESC, id DESC
LIMIT 20;
-- ANSWER: why does OFFSET get slower the deeper you page, and keyset does not?
