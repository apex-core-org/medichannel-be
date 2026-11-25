-- Allow session-start pushes to booked patients
ALTER TABLE notifications
    DROP CONSTRAINT ck_notif_type;

ALTER TABLE notifications
    ADD CONSTRAINT ck_notif_type CHECK (
        type IN (
            'THREE_AWAY',
            'CALLED',
            'SESSION_DELAYED',
            'SESSION_CANCELLED',
            'CONSULTATION_STARTED',
            'SESSION_STARTED'
        )
    );

DROP INDEX IF EXISTS uq_notif_once;

CREATE UNIQUE INDEX uq_notif_once ON notifications(appointment_id, type)
    WHERE type IN ('THREE_AWAY', 'CALLED', 'CONSULTATION_STARTED', 'SESSION_STARTED');
