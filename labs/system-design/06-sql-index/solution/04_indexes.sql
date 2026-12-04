-- Reference answers for 03_tasks.sql. NOT VERIFIED against a live Postgres: numbers will differ on your machine,
-- the SHAPE of the plans is what to compare.

-- TASK 1 (no index): Seq Scan (or Parallel Seq Scan) on bookings with Filter + Sort (top-N heapsort),
--   Execution Time in the hundreds of ms, Buffers: thousands of pages (the whole ~150 MB table is read).
-- TASK 2: CREATE INDEX idx_bookings_traveller_status_created ON bookings (traveller_id, status, created_at DESC);
--   Plan becomes "Limit -> Index Scan using idx_bookings_traveller_status_created", no Sort node, ~0.05 ms, a handful of buffers.
--   Reason: entries for (traveller_id=4242, status='PAID') are stored contiguously and already ordered by created_at DESC,
--   so the first 10 index entries ARE the answer (LIMIT stops early).
-- TASK 3: with created_at first, rows for one traveller are scattered across the index. The planner either
--   walks the index in created_at order filtering as it goes (can scan a huge part of it) or ignores it.
--   Rule: equality columns first (in any order, most selective first is a tie-breaker), then the range / ORDER BY column last.
-- TASK 4: (a) yes: leftmost prefix. (b) no: status is not a prefix; expect Seq Scan (or a full index scan at best).
--   (c) yes for traveller_id; created_at is NOT usable as a range after skipping the status column,
--   so it is applied as an index filter / heap filter. A different index (traveller_id, created_at) would serve (c) directly.
-- TASK 5: status alone has 3 distinct values; each matches ~1/3 of the rows. Reading 666k index entries + random heap
--   fetches costs more than one sequential pass, so the planner uses a Seq Scan (or Parallel Seq Scan; an Index Only Scan
--   after VACUUM for count(*)). With LIMIT 10 an index/seq scan stops after 10 matches so either is fast.
--   Low-cardinality columns are only useful as the TRAILING part of a composite index or in a partial index, e.g.
--   CREATE INDEX ON bookings (traveller_id) WHERE status = 'PAID';
-- TASK 6:
CREATE INDEX idx_bookings_covering
    ON bookings (traveller_id, status) INCLUDE (amount_cents);
VACUUM (ANALYZE) bookings;
-- EXPLAIN now shows "Index Only Scan using idx_bookings_covering" with Heap Fetches: 0.
-- A covering index answers from the index without touching the table, at the price of a bigger index.
-- TASK 7: with 3 indexes the 200k-row insert is typically 2-4x slower: every insert maintains every index.
--   Index only what read paths need; drop unused ones (see pg_stat_user_indexes.idx_scan = 0).
-- TASK 8: (a) the expression traveller_id::text is not the indexed expression -> Seq Scan. Fix: compare with the
--   column's own type (traveller_id = 4242) or create an expression index. (b) ~80% of rows match: Seq Scan is cheaper
--   than 1.6M random heap reads. (c) the planner's row estimates come from ANALYZE statistics; stale stats -> bad plans.
-- TASK 9: OFFSET N must produce and discard N rows every time (cost grows linearly with depth).
--   Keyset (WHERE (created_at, id) < (last_seen...)) seeks straight to the position via the index: constant cost per page.
