-- =====================================================================
-- MediChannel RBAC: users + roles / permissions / grants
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

-- ---------- RBAC seed data (system rows) ----------
INSERT INTO roles (name, description) VALUES
 ('CUSTOMER', 'Patient'),
 ('DOCTOR',   'Consultant'),
 ('MANAGER',  'Channelling Centre Manager'),
 ('ADMIN',    'IT Administrator');

INSERT INTO permissions (code, module, description) VALUES
 ('APPOINTMENT_BOOK',              'APPOINTMENT',  'Book a physical or online appointment'),
 ('APPOINTMENT_VIEW_OWN',          'APPOINTMENT',  'View own appointments'),
 ('APPOINTMENT_CANCEL_OWN',        'APPOINTMENT',  'Cancel own unpaid appointment (BR-07)'),
 ('QUEUE_VIEW',                    'SESSION',      'Follow the live queue'),
 ('CONSULTATION_JOIN',             'CONSULTATION', 'Join own online consultation chat'),
 ('CONSULTATION_SUMMARY_VIEW_OWN', 'CONSULTATION', 'Read and print own consultation summary'),
 ('FEEDBACK_CREATE',               'CONTENT',      'Give feedback for a completed appointment'),
 ('SESSION_VIEW_OWN',              'SESSION',      'View own sessions and patient lists'),
 ('SESSION_RUN_QUEUE',             'SESSION',      'Start session, call next, complete, no-show, end'),
 ('CONSULTATION_CONDUCT',          'CONSULTATION', 'Run an online consultation and chat'),
 ('CONSULTATION_NOTES_WRITE',      'CONSULTATION', 'Write diagnosis, advice and prescription'),
 ('SPECIALISATION_MANAGE',         'CATALOG',      'Manage specialisations'),
 ('ROOM_MANAGE',                   'CATALOG',      'Manage rooms'),
 ('DOCTOR_PROFILE_MANAGE',         'CATALOG',      'Manage doctor profiles'),
 ('SESSION_MANAGE',                'SESSION',      'Create, edit, delay and cancel sessions'),
 ('RECEPTION_CHECKIN',             'RECEPTION',    'Search today''s appointments and mark ARRIVED'),
 ('PAYMENT_RECORD',                'RECEPTION',    'Record payments'),
 ('APPOINTMENT_BOOK_WALKIN',       'RECEPTION',    'Book for walk-in patients'),
 ('NOTICE_MANAGE',                 'CONTENT',      'Publish, hide and remove notices'),
 ('FEEDBACK_MODERATE',             'CONTENT',      'Approve, hide or remove feedback'),
 ('REPORT_VIEW',                   'REPORT',       'View dashboard and reports'),
 ('USER_CREATE_STAFF',             'USER',         'Create DOCTOR and MANAGER accounts'),
 ('USER_VIEW',                     'USER',         'List and search users'),
 ('USER_STATUS_MANAGE',            'USER',         'Activate or deactivate accounts (not own)'),
 ('USER_PASSWORD_RESET',           'USER',         'Reset staff passwords'),
 ('AUDIT_VIEW',                    'AUDIT',        'View the audit log'),
 ('SYSTEM_DASHBOARD_VIEW',         'AUDIT',        'View the system dashboard'),
 ('PROFILE_MANAGE_OWN',            'PROFILE',      'Manage own profile'),
 ('NOTIFICATION_VIEW_OWN',         'PROFILE',      'Read own notifications');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES
 ('CUSTOMER','APPOINTMENT_BOOK'), ('CUSTOMER','APPOINTMENT_VIEW_OWN'), ('CUSTOMER','APPOINTMENT_CANCEL_OWN'),
 ('CUSTOMER','QUEUE_VIEW'), ('CUSTOMER','CONSULTATION_JOIN'), ('CUSTOMER','CONSULTATION_SUMMARY_VIEW_OWN'),
 ('CUSTOMER','FEEDBACK_CREATE'), ('CUSTOMER','PROFILE_MANAGE_OWN'), ('CUSTOMER','NOTIFICATION_VIEW_OWN'),

 ('DOCTOR','SESSION_VIEW_OWN'), ('DOCTOR','SESSION_RUN_QUEUE'), ('DOCTOR','QUEUE_VIEW'),
 ('DOCTOR','CONSULTATION_CONDUCT'), ('DOCTOR','CONSULTATION_NOTES_WRITE'),
 ('DOCTOR','PROFILE_MANAGE_OWN'), ('DOCTOR','NOTIFICATION_VIEW_OWN'),

 ('MANAGER','SPECIALISATION_MANAGE'), ('MANAGER','ROOM_MANAGE'), ('MANAGER','DOCTOR_PROFILE_MANAGE'),
 ('MANAGER','SESSION_MANAGE'), ('MANAGER','QUEUE_VIEW'), ('MANAGER','RECEPTION_CHECKIN'),
 ('MANAGER','PAYMENT_RECORD'), ('MANAGER','APPOINTMENT_BOOK_WALKIN'), ('MANAGER','NOTICE_MANAGE'),
 ('MANAGER','FEEDBACK_MODERATE'), ('MANAGER','REPORT_VIEW'),
 ('MANAGER','PROFILE_MANAGE_OWN'), ('MANAGER','NOTIFICATION_VIEW_OWN'),

 ('ADMIN','USER_CREATE_STAFF'), ('ADMIN','USER_VIEW'), ('ADMIN','USER_STATUS_MANAGE'),
 ('ADMIN','USER_PASSWORD_RESET'), ('ADMIN','AUDIT_VIEW'), ('ADMIN','SYSTEM_DASHBOARD_VIEW'),
 ('ADMIN','PROFILE_MANAGE_OWN'), ('ADMIN','NOTIFICATION_VIEW_OWN')
) AS m(role_name, perm_code)
JOIN roles r       ON r.name = m.role_name
JOIN permissions p ON p.code = m.perm_code;
