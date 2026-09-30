ALTER TABLE users
    ADD COLUMN role VARCHAR(30) DEFAULT 'EXTERNAL_USER' NOT NULL,
    ADD COLUMN enabled BOOLEAN DEFAULT TRUE NOT NULL,
    ADD COLUMN last_password_reset_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL;

-- Index pour accélérer la recherche par rôle et statut
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_enabled ON users(enabled);