-- Align hash columns with Hibernate VARCHAR mapping (hex digests are fixed length anyway)
ALTER TABLE users ALTER COLUMN email_hash TYPE VARCHAR(64);
ALTER TABLE patients ALTER COLUMN nic_hash TYPE VARCHAR(64);
