-- Extend the activities table created by V7 while preserving its legacy columns,
-- which are still used by registrations.
ALTER TABLE activities
    ALTER COLUMN title TYPE VARCHAR,
    ALTER COLUMN start_date DROP NOT NULL,
    ALTER COLUMN end_date DROP NOT NULL,
    ADD COLUMN description TEXT,
    ADD COLUMN status VARCHAR NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN min_age INT DEFAULT 6,
    ADD COLUMN max_age INT DEFAULT 16,
    ADD COLUMN max_capacity INT,
    ADD COLUMN price DECIMAL(10, 2) DEFAULT 0.0,
    ADD COLUMN room_id BIGINT,
    ADD COLUMN psychologist_name VARCHAR,
    ADD COLUMN updated_at TIMESTAMP;

UPDATE activities
SET type = CASE type
    WHEN 'ANNUAL' THEN 'ATELIER_MERCREDI'
    WHEN 'LEISURE_CENTER_SHORT' THEN 'LOISIRS_PETITES_VACANCES'
    WHEN 'LEISURE_CENTER_SUMMER' THEN 'LOISIRS_ETE'
    WHEN 'PARENT_CAFE' THEN 'CAFE_PARENTS'
    ELSE type
END;

UPDATE activities
SET max_capacity = capacity;

ALTER TABLE activities
    ALTER COLUMN max_capacity SET NOT NULL,
    ADD CONSTRAINT chk_activities_type
        CHECK (type IN (
            'ATELIER_MERCREDI',
            'LOISIRS_PETITES_VACANCES',
            'LOISIRS_ETE',
            'CAFE_PARENTS',
            'SEJOUR'
        )),
    ADD CONSTRAINT chk_activities_status
        CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED'));

CREATE TABLE activity_sessions (
    id BIGSERIAL PRIMARY KEY,
    activity_id BIGINT NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    topic VARCHAR
);

CREATE TABLE activity_animators (
    activity_id BIGINT NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    animator_id BIGINT NOT NULL,
    PRIMARY KEY (activity_id, animator_id)
);

CREATE TABLE session_attendances (
    id BIGSERIAL PRIMARY KEY,
    session_id BIGINT NOT NULL REFERENCES activity_sessions(id) ON DELETE CASCADE,
    child_id BIGINT NOT NULL,
    is_present BOOLEAN DEFAULT FALSE,
    recorded_at TIMESTAMP
);

CREATE INDEX idx_activity_sessions_activity ON activity_sessions(activity_id);
CREATE INDEX idx_session_attendances_session ON session_attendances(session_id);
