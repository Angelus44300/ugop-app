-- Ajoute le numéro de téléphone aux utilisateurs
ALTER TABLE users
    ADD COLUMN phone VARCHAR(10);