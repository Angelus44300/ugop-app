UPDATE users
SET role = 'EXTERNAL_USER'
WHERE role = 'USER' OR role IS NULL;