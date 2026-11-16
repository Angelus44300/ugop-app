-- The new Activity entity uses max_capacity and does not populate these legacy columns.
ALTER TABLE activities
    ALTER COLUMN capacity DROP NOT NULL,
    ALTER COLUMN registration_deadline DROP NOT NULL;
