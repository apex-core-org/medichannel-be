-- =====================================================================
-- Auth profile tables: patients, specialisations, doctors
-- =====================================================================

CREATE TABLE patients (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT      NOT NULL,
    nic_enc      TEXT        NOT NULL,
    nic_hash     CHAR(64)    NOT NULL,
    dob_enc      TEXT        NOT NULL,
    gender       VARCHAR(10) NOT NULL,
    phone_enc    TEXT        NOT NULL,
    address_enc  TEXT        NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_patients_user UNIQUE (user_id),
    CONSTRAINT uq_patients_nic_hash UNIQUE (nic_hash),
    CONSTRAINT fk_patients_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT ck_patients_gender CHECK (gender IN ('MALE', 'FEMALE', 'OTHER'))
);

CREATE TABLE specialisations (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_specialisations_name UNIQUE (name)
);

CREATE TABLE doctors (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id            BIGINT        NOT NULL,
    specialisation_id  BIGINT        NOT NULL,
    display_name       VARCHAR(150)  NOT NULL,
    slmc_reg_number    VARCHAR(20)   NOT NULL,
    qualifications     VARCHAR(500),
    consultation_fee   NUMERIC(10,2) NOT NULL,
    bio                TEXT,
    is_active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uq_doctors_user UNIQUE (user_id),
    CONSTRAINT uq_doctors_slmc UNIQUE (slmc_reg_number),
    CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_doctors_spec FOREIGN KEY (specialisation_id) REFERENCES specialisations(id),
    CONSTRAINT ck_doctors_fee CHECK (consultation_fee >= 0)
);

CREATE INDEX idx_doctors_specialisation ON doctors(specialisation_id);
