-- =====================================================================
-- Public notices
-- =====================================================================

CREATE TABLE notices (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title          VARCHAR(200) NOT NULL,
    body           TEXT         NOT NULL,
    status         VARCHAR(10)  NOT NULL DEFAULT 'PUBLISHED',
    publish_from   TIMESTAMPTZ,
    publish_until  TIMESTAMPTZ,
    created_by     BIGINT       NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_notices_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_notices_status  CHECK (status IN ('PUBLISHED','HIDDEN','REMOVED')),
    CONSTRAINT ck_notices_period  CHECK (publish_until IS NULL OR publish_from IS NULL OR publish_until > publish_from)
);
