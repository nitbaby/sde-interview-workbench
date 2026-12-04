-- NOT VERIFIED against a live Postgres (no Docker available when written). PostgreSQL 16 syntax.
DROP TABLE IF EXISTS bookings;

CREATE TABLE bookings (
    id           bigserial PRIMARY KEY,
    trip_id      integer     NOT NULL,
    traveller_id integer     NOT NULL,
    status       text        NOT NULL CHECK (status IN ('NEW', 'PAID', 'CANCELLED')),
    amount_cents integer     NOT NULL,
    created_at   timestamptz NOT NULL
);
-- Deliberately NO secondary indexes yet: that is the lab.
