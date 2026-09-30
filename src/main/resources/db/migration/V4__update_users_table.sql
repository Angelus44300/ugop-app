DO $$
BEGIN
    -- Ajout de la colonne 'role' si elle n'existe pas
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='users' AND column_name='role') THEN
        ALTER TABLE users ADD COLUMN role VARCHAR(30) DEFAULT 'EXTERNAL_USER' NOT NULL;
    END IF;

    -- Ajout de la colonne 'enabled' si elle n'existe pas
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='users' AND column_name='enabled') THEN
        ALTER TABLE users ADD COLUMN enabled BOOLEAN DEFAULT TRUE NOT NULL;
    END IF;

    -- Ajout de la colonne 'last_password_reset_date' si elle n'existe pas
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='users' AND column_name='last_password_reset_date') THEN
        ALTER TABLE users ADD COLUMN last_password_reset_date TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL;
    END IF;
END $$;

-- Création des index
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);
CREATE INDEX IF NOT EXISTS idx_users_enabled ON users(enabled);