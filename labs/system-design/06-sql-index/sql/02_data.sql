-- 2,000,000 synthetic bookings. Takes roughly 10-40 seconds.
-- floor(random()*3) gives 0,1,2 uniformly, so the array index 1 + floor(...) gives 1..3 uniformly.
INSERT INTO bookings (trip_id, traveller_id, status, amount_cents, created_at)
SELECT
    (random() * 100000)::int,
    (random() * 50000)::int,
    (ARRAY['NEW', 'PAID', 'CANCELLED'])[1 + floor(random() * 3)::int],
    (5000 + random() * 200000)::int,
    now() - (random() * 365) * interval '1 day'
FROM generate_series(1, 2000000);

-- refresh planner statistics; without this the plans in the tasks can be misleading
ANALYZE bookings;

SELECT count(*) AS row_count,
       pg_size_pretty(pg_total_relation_size('bookings')) AS table_plus_index_size
FROM bookings;
