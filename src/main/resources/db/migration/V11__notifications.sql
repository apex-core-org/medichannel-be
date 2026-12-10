-- =====================================================================
-- Real-time notifications
-- =====================================================================

CREATE TABLE notifications (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    type            VARCHAR(30)  NOT NULL,
    title           VARCHAR(150) NOT NULL,
    message         VARCHAR(500) NOT NULL,
    session_id      BIGINT,
    appointment_id  BIGINT,
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_notif_user  FOREIGN KEY (user_id)        REFERENCES users(id),
    CONSTRAINT fk_notif_sess  FOREIGN KEY (session_id)     REFERENCES sessions(id),
    CONSTRAINT fk_notif_appt  FOREIGN KEY (appointment_id) REFERENCES appointments(id),
    CONSTRAINT ck_notif_type  CHECK (type IN ('THREE_AWAY','CALLED','SESSION_DELAYED','SESSION_CANCELLED','CONSULTATION_STARTED'))
);

CREATE INDEX idx_notif_user_unread ON notifications(user_id, is_read, created_at DESC);

-- avoid duplicate "3 away" / "called" notifications for the same appointment
CREATE UNIQUE INDEX uq_notif_once ON notifications(appointment_id, type)
    WHERE type IN ('THREE_AWAY','CALLED','CONSULTATION_STARTED');
