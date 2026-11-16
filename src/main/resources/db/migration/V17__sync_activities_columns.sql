ALTER TABLE activities
    ADD COLUMN IF NOT EXISTS required_animators INT,
    ADD COLUMN IF NOT EXISTS planning_open_date DATE,
    ADD COLUMN IF NOT EXISTS registration_close_date DATE,
    ADD COLUMN IF NOT EXISTS room_reservation_id BIGINT;
