-- =====================================================================
-- MediChannel RBAC: users + roles / permissions / grants (DDL only)
-- Seed data lives in classpath:db/seed (Flyway repeatable migrations)
-- =====================================================================

-- ---------- users (FK parent for user_roles) ----------
CREATE TABLE users (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email_enc             TEXT         NOT NULL,
    email_hash            CHAR(64)     NOT NULL,
    password_hash         VARCHAR(100) NOT NULL,
    full_name_enc         TEXT         NOT NULL,
    is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_login_count    SMALLINT     NOT NULL DEFAULT 0,
    locked_until          TIMESTAMPTZ,
    must_change_password  BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at         TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_email_hash UNIQUE (email_hash),
    CONSTRAINT ck_users_failed CHECK (failed_login_count >= 0)
);

-- ---------- RBAC: roles ----------
CREATE TABLE roles (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(30)  NOT NULL,
    description  VARCHAR(200),
    is_system    BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_roles_name UNIQUE (name)
);

-- ---------- RBAC: permissions ----------
CREATE TABLE permissions (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code         VARCHAR(50)  NOT NULL,
    module       VARCHAR(30)  NOT NULL,
    description  VARCHAR(200) NOT NULL,
    CONSTRAINT uq_permissions_code UNIQUE (code)
);

-- ---------- RBAC: role_permissions ----------
CREATE TABLE role_permissions (
    role_id        BIGINT      NOT NULL,
    permission_id  BIGINT      NOT NULL,
    granted_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role       FOREIGN KEY (role_id)       REFERENCES roles(id)       ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
);
CREATE INDEX idx_role_permissions_perm ON role_permissions(permission_id);

-- ---------- RBAC: user_roles ----------
CREATE TABLE user_roles (
    user_id      BIGINT      NOT NULL,
    role_id      BIGINT      NOT NULL,
    assigned_by  BIGINT,
    assigned_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user     FOREIGN KEY (user_id)     REFERENCES users(id),
    CONSTRAINT fk_ur_role     FOREIGN KEY (role_id)     REFERENCES roles(id),
    CONSTRAINT fk_ur_assigner FOREIGN KEY (assigned_by) REFERENCES users(id)
);
CREATE INDEX idx_user_roles_role ON user_roles(role_id);
-- Exactly one role per account (matches the brief)
CREATE UNIQUE INDEX uq_user_roles_one_role ON user_roles(user_id);
