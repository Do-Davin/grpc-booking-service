-- Refuses a reservation for a room or table that is already booked at that time.
-- Load it after Hibernate has created the tables. Loading it again is safe.

CREATE OR REPLACE FUNCTION prevent_double_booking() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    -- Don't remove this lock. It makes other bookings for the same place wait here,
    -- so two customers booking at the same moment can't both get it.
    PERFORM 1 FROM places WHERE id = NEW.place_id FOR NO KEY UPDATE;

    IF EXISTS (
        SELECT 1 FROM reservation_places
        WHERE place_id = NEW.place_id
          AND reservation_id <> NEW.reservation_id
          AND starts_at < NEW.ends_at
          AND ends_at > NEW.starts_at
    ) THEN
        RAISE EXCEPTION 'Place % is already booked at that time', NEW.place_id
            USING ERRCODE = '23P01'; -- exclusion_violation
    END IF;

    RETURN NEW;
END $$;

CREATE OR REPLACE TRIGGER prevent_double_booking
    BEFORE INSERT OR UPDATE ON reservation_places
    FOR EACH ROW EXECUTE FUNCTION prevent_double_booking();
