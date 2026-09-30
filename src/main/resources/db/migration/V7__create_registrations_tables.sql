-- Table des activités
CREATE TABLE activities (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    type VARCHAR(30) NOT NULL, -- ANNUAL, LEISURE_CENTER_SHORT, LEISURE_CENTER_SUMMER, PARENT_CAFE
    capacity INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    registration_deadline DATE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Table des inscriptions
CREATE TABLE registrations (
    id BIGSERIAL PRIMARY KEY,
    member_id BIGINT REFERENCES members(id) ON DELETE CASCADE, -- Optionnel si Café des parents (lié à la famille)
    family_id BIGINT NOT NULL REFERENCES families(id) ON DELETE CASCADE,
    activity_id BIGINT NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    status VARCHAR(20) DEFAULT 'PENDING' NOT NULL, -- PENDING, VALIDATED, REJECTED
    will_participate_stay BOOLEAN DEFAULT FALSE, -- Séjours de vacances
    children_count INT DEFAULT 1 NOT NULL, -- Spécifique au Café des parents
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- Table des présences prévisionnelles
CREATE TABLE planned_attendances (
    id BIGSERIAL PRIMARY KEY,
    registration_id BIGINT NOT NULL REFERENCES registrations(id) ON DELETE CASCADE,
    attendance_date DATE NOT NULL,
    is_present BOOLEAN DEFAULT TRUE NOT NULL
);

-- Table des signalements d'absences
CREATE TABLE absence_notifications (
    id BIGSERIAL PRIMARY KEY,
    registration_id BIGINT NOT NULL REFERENCES registrations(id) ON DELETE CASCADE,
    absence_date DATE NOT NULL,
    reason TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX idx_registrations_family ON registrations(family_id);
CREATE INDEX idx_registrations_activity ON registrations(activity_id);
CREATE INDEX idx_registrations_status ON registrations(status);