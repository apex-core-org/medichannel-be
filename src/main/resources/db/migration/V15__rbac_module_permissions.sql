-- =====================================================================
-- MediChannel RBAC: module READ/WRITE/UPDATE catalog + user_permissions
-- Clears legacy action-style permission codes; repeatable R__02/R__03 reseed.
-- =====================================================================

DELETE FROM role_permissions;
DELETE FROM permissions;

ALTER TABLE permissions
    ADD COLUMN IF NOT EXISTS action VARCHAR(10);

UPDATE permissions
SET action = CASE
    WHEN code LIKE '%\_READ' ESCAPE '\' THEN 'READ'
    WHEN code LIKE '%\_WRITE' ESCAPE '\' THEN 'WRITE'
    WHEN code LIKE '%\_UPDATE' ESCAPE '\' THEN 'UPDATE'
    ELSE action
END
WHERE action IS NULL;

-- Backfill is a no-op until R__02 runs; enforce NOT NULL after seeds via check once populated.
-- Leave nullable for the brief window between this migration and repeatable seed.

CREATE TABLE user_permissions (
    user_id        BIGINT      NOT NULL,
    permission_id  BIGINT      NOT NULL,
    granted_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    granted_by     BIGINT,
    PRIMARY KEY (user_id, permission_id),
    CONSTRAINT fk_up_user       FOREIGN KEY (user_id)       REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_up_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE,
    CONSTRAINT fk_up_grantor    FOREIGN KEY (granted_by)    REFERENCES users(id)
);

CREATE INDEX idx_user_permissions_perm ON user_permissions(permission_id);
