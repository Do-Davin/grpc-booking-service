-- Development rooms and tables for TK (branch 1) and BKK (branch 2).
-- Safe to run again: existing places are left unchanged.
-- psql -v ON_ERROR_STOP=1 -h localhost -U postgres -d booking_db -f scripts/seed-places.sql

BEGIN;

DO $$
BEGIN
    IF (SELECT name FROM branches WHERE id = 1) IS DISTINCT FROM 'TK'
            OR (SELECT name FROM branches WHERE id = 2) IS DISTINCT FROM 'BKK' THEN
        RAISE EXCEPTION 'Expected branch 1 = TK and branch 2 = BKK';
    END IF;
END $$;

INSERT INTO places (branch_id, type, name, capacity, is_active, created_at, updated_at)
VALUES
    (1, 'ROOM',  'TK-R01',  8,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (1, 'ROOM',  'TK-R02',  12, true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (1, 'TABLE', 'TK-T01',  2,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (1, 'TABLE', 'TK-T02',  4,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (1, 'TABLE', 'TK-T03',  4,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (1, 'TABLE', 'TK-T04',  6,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (1, 'TABLE', 'TK-T05',  4,  false, LOCALTIMESTAMP, LOCALTIMESTAMP),
    (2, 'ROOM',  'BKK-R01', 10, true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (2, 'TABLE', 'BKK-T01', 2,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (2, 'TABLE', 'BKK-T02', 4,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP),
    (2, 'TABLE', 'BKK-T03', 6,  true,  LOCALTIMESTAMP, LOCALTIMESTAMP)
ON CONFLICT ON CONSTRAINT places_branch_id_type_name_key DO NOTHING;

COMMIT;
