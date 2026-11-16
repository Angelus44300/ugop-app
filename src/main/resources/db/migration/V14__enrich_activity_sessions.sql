ALTER TABLE activity_sessions
    ADD COLUMN psychologist_name VARCHAR,
    ADD COLUMN max_capacity INT,
    ADD COLUMN requires_valid_membership BOOLEAN DEFAULT FALSE,
    ADD COLUMN is_open_for_registration BOOLEAN DEFAULT FALSE;

CREATE TABLE session_animators (
    session_id BIGINT NOT NULL REFERENCES activity_sessions(id) ON DELETE CASCADE,
    animator_id BIGINT NOT NULL,
    PRIMARY KEY (session_id, animator_id)
);
