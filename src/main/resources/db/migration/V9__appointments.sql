-- =====================================================================
-- Appointments (booking + payment)
-- =====================================================================

CREATE TABLE appointments (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_reference   VARCHAR(20)   NOT NULL,
    session_id          BIGINT        NOT NULL,
    patient_id          BIGINT        NOT NULL,
    appointment_number  SMALLINT      NOT NULL,
    reason_enc          TEXT          NOT NULL,
    status              VARCHAR(15)   NOT NULL DEFAULT 'BOOKED',
    payment_status      VARCHAR(10)   NOT NULL DEFAULT 'PENDING',
    payment_method      VARCHAR(10),
    fee_amount          NUMERIC(10,2) NOT NULL,
    paid_at             TIMESTAMPTZ,
    booked_by           BIGINT        NOT NULL,
    booked_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    arrived_at          TIMESTAMPTZ,
    cancelled_at        TIMESTAMPTZ,
    cancelled_by        BIGINT,
    cancel_reason       VARCHAR(300),
    completed_at        TIMESTAMPTZ,
    CONSTRAINT uq_appt_reference      UNIQUE (booking_reference),
    CONSTRAINT uq_appt_session_number UNIQUE (session_id, appointment_number),
    CONSTRAINT fk_appt_session   FOREIGN KEY (session_id)   REFERENCES sessions(id),
    CONSTRAINT fk_appt_patient   FOREIGN KEY (patient_id)   REFERENCES patients(id),
    CONSTRAINT fk_appt_booked_by FOREIGN KEY (booked_by)    REFERENCES users(id),
    CONSTRAINT fk_appt_cancelled FOREIGN KEY (cancelled_by) REFERENCES users(id),
    CONSTRAINT ck_appt_number  CHECK (appointment_number >= 1),
    CONSTRAINT ck_appt_status  CHECK (status IN ('BOOKED','ARRIVED','IN_CONSULTATION','COMPLETED','NO_SHOW','CANCELLED')),
    CONSTRAINT ck_appt_payment CHECK (payment_status IN ('PENDING','PAID')),
    CONSTRAINT ck_appt_method  CHECK (payment_method IS NULL OR payment_method IN ('CASH','CARD')),
    CONSTRAINT ck_appt_paid    CHECK (payment_status = 'PENDING' OR payment_method IS NOT NULL),
    CONSTRAINT ck_appt_fee     CHECK (fee_amount >= 0)
);

-- BR-04: one active appointment per patient per session
CREATE UNIQUE INDEX uq_appt_active_patient
    ON appointments(session_id, patient_id) WHERE status <> 'CANCELLED';
CREATE INDEX idx_appt_patient        ON appointments(patient_id, booked_at DESC);
CREATE INDEX idx_appt_session_status ON appointments(session_id, status);
