ALTER TABLE session_attendances
    ADD COLUMN attendance_context VARCHAR(30) NOT NULL DEFAULT 'ASSOCIATION';
