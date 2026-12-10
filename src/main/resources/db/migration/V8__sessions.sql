-- =====================================================================
-- Sessions (booking engine) with overlap exclusion constraints
-- =====================================================================

CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE sessions (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor_id            BIGINT        NOT NULL,
    room_id              BIGINT,
    session_date         DATE          NOT NULL,
    start_time           TIME          NOT NULL,
    end_time             TIME          NOT NULL,
    time_range           TSRANGE GENERATED ALWAYS AS
                           (tsrange(session_date + start_time, session_date + end_time, '[)')) STORED,
    session_type         VARCHAR(10)   NOT NULL,
    max_patients         SMALLINT      NOT NULL,
    minutes_per_patient  SMALLINT      NOT NULL,
    fee_lkr              NUMERIC(10,2) NOT NULL,
    status               VARCHAR(15)   NOT NULL DEFAULT 'SCHEDULED',
    delay_minutes        SMALLINT      NOT NULL DEFAULT 0,
    last_number_issued   SMALLINT      NOT NULL DEFAULT 0,
    now_serving_number   SMALLINT      NOT NULL DEFAULT 0,
    cancel_reason        VARCHAR(300),
    created_by           BIGINT        NOT NULL,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_sessions_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors(id),
    CONSTRAINT fk_sessions_room    FOREIGN KEY (room_id)    REFERENCES rooms(id),
    CONSTRAINT fk_sessions_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_sessions_type    CHECK (session_type IN ('PHYSICAL','ONLINE')),
    CONSTRAINT ck_sessions_status  CHECK (status IN ('SCHEDULED','OPEN','IN_PROGRESS','COMPLETED','CANCELLED')),
    CONSTRAINT ck_sessions_times   CHECK (end_time > start_time),
    CONSTRAINT ck_sessions_max     CHECK (max_patients BETWEEN 1 AND 60),
    CONSTRAINT ck_sessions_minutes CHECK (minutes_per_patient BETWEEN 5 AND 30),
    CONSTRAINT ck_sessions_fee     CHECK (fee_lkr >= 0),
    CONSTRAINT ck_sessions_delay   CHECK (delay_minutes >= 0),
    CONSTRAINT ck_sessions_counter CHECK (last_number_issued BETWEEN 0 AND max_patients),
    CONSTRAINT ck_sessions_serving CHECK (now_serving_number BETWEEN 0 AND max_patients),
    CONSTRAINT ck_sessions_room_rule CHECK (
        (session_type = 'PHYSICAL' AND room_id IS NOT NULL) OR
        (session_type = 'ONLINE'   AND room_id IS NULL)
    ),
    -- BR-02: no overlapping sessions for one doctor
    CONSTRAINT ex_sessions_doctor_overlap EXCLUDE USING gist
        (doctor_id WITH =, time_range WITH &&) WHERE (status <> 'CANCELLED'),
    -- BR-02: no overlapping use of one room
    CONSTRAINT ex_sessions_room_overlap EXCLUDE USING gist
        (room_id WITH =, time_range WITH &&) WHERE (room_id IS NOT NULL AND status <> 'CANCELLED')
);

CREATE INDEX idx_sessions_search      ON sessions(session_date, session_type, status);
CREATE INDEX idx_sessions_doctor_date ON sessions(doctor_id, session_date);
