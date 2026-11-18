-- =====================================================================
-- Manager profile table (extra details beyond users login account)
-- =====================================================================

CREATE TABLE managers (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    phone_enc     TEXT         NOT NULL,
    designation   VARCHAR(100),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_managers_user UNIQUE (user_id),
    CONSTRAINT fk_managers_user FOREIGN KEY (user_id) REFERENCES users(id)
);
