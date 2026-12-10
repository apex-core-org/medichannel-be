-- =====================================================================
-- Rooms catalogue
-- =====================================================================

CREATE TABLE rooms (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    room_code  VARCHAR(20)  NOT NULL,
    name       VARCHAR(100) NOT NULL,
    floor      VARCHAR(20),
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_rooms_code UNIQUE (room_code)
);
