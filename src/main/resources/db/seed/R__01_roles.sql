-- System roles (idempotent)
INSERT INTO roles (name, description) VALUES
 ('CUSTOMER', 'Patient'),
 ('DOCTOR',   'Consultant'),
 ('MANAGER',  'Channelling Centre Manager'),
 ('ADMIN',    'IT Administrator')
ON CONFLICT (name) DO NOTHING;
