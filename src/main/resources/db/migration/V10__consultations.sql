-- =====================================================================
-- Consultations and encrypted chat messages
-- =====================================================================

CREATE TABLE consultations (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    appointment_id    BIGINT      NOT NULL,
    doctor_id         BIGINT      NOT NULL,
    status            VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
    diagnosis_enc     TEXT,
    advice_enc        TEXT,
    prescription_enc  TEXT,
    started_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at          TIMESTAMPTZ,
    CONSTRAINT uq_consult_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_consult_appt   FOREIGN KEY (appointment_id) REFERENCES appointments(id),
    CONSTRAINT fk_consult_doctor FOREIGN KEY (doctor_id)      REFERENCES doctors(id),
    CONSTRAINT ck_consult_status CHECK (status IN ('ACTIVE','ENDED')),
    CONSTRAINT ck_consult_times  CHECK (ended_at IS NULL OR ended_at >= started_at)
);

CREATE TABLE chat_messages (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    consultation_id  BIGINT      NOT NULL,
    sender_user_id   BIGINT      NOT NULL,
    content_enc      TEXT        NOT NULL,
    sent_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_chat_consult FOREIGN KEY (consultation_id) REFERENCES consultations(id),
    CONSTRAINT fk_chat_sender  FOREIGN KEY (sender_user_id)  REFERENCES users(id)
);

CREATE INDEX idx_chat_consultation_time ON chat_messages(consultation_id, sent_at);
