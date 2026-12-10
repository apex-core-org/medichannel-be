-- =====================================================================
-- Patient feedback / ratings
-- =====================================================================

CREATE TABLE feedback (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    appointment_id  BIGINT        NOT NULL,
    patient_id      BIGINT        NOT NULL,
    doctor_id       BIGINT        NOT NULL,
    rating          SMALLINT      NOT NULL,
    comment         VARCHAR(1000),
    status          VARCHAR(10)   NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    moderated_at    TIMESTAMPTZ,
    moderated_by    BIGINT,
    CONSTRAINT uq_feedback_appointment UNIQUE (appointment_id),
    CONSTRAINT fk_fb_appt    FOREIGN KEY (appointment_id) REFERENCES appointments(id),
    CONSTRAINT fk_fb_patient FOREIGN KEY (patient_id)     REFERENCES patients(id),
    CONSTRAINT fk_fb_doctor  FOREIGN KEY (doctor_id)      REFERENCES doctors(id),
    CONSTRAINT fk_fb_mod     FOREIGN KEY (moderated_by)   REFERENCES users(id),
    CONSTRAINT ck_fb_rating  CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT ck_fb_status  CHECK (status IN ('PENDING','APPROVED','HIDDEN','REMOVED'))
);

CREATE INDEX idx_feedback_doctor_status ON feedback(doctor_id, status);
