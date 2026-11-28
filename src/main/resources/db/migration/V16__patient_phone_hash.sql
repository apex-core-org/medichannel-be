-- Allow reception lookup by phone (HMAC), without breaking existing rows.
ALTER TABLE patients
    ADD COLUMN IF NOT EXISTS phone_hash VARCHAR(64);

CREATE UNIQUE INDEX IF NOT EXISTS uq_patients_phone_hash
    ON patients (phone_hash)
    WHERE phone_hash IS NOT NULL;
