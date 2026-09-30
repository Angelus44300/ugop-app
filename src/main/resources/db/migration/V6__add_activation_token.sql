DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='users' AND column_name='activation_token') THEN
        ALTER TABLE users ADD COLUMN activation_token VARCHAR(255);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name='users' AND column_name='activation_token_expiry') THEN
        ALTER TABLE users ADD COLUMN activation_token_expiry TIMESTAMP WITH TIME ZONE;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_users_activation_token ON users(activation_token);