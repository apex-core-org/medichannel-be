-- Permission catalog: MODULE_READ | MODULE_WRITE | MODULE_UPDATE (idempotent)
INSERT INTO permissions (code, module, action, description) VALUES
 ('USER_READ',              'USER',            'READ',   'List and view users'),
 ('USER_WRITE',             'USER',            'WRITE',  'Create staff accounts'),
 ('USER_UPDATE',            'USER',            'UPDATE', 'Activate, deactivate, or reset staff passwords'),

 ('ROLE_READ',              'ROLE',            'READ',   'List roles and view permission matrix'),
 ('ROLE_WRITE',             'ROLE',            'WRITE',  'Create custom roles'),
 ('ROLE_UPDATE',            'ROLE',            'UPDATE', 'Edit role permission grants'),

 ('ACCESS_READ',            'ACCESS',          'READ',   'View a user''s role and extra grants'),
 ('ACCESS_UPDATE',          'ACCESS',          'UPDATE', 'Assign primary role and user_permissions'),

 ('SPECIALISATION_READ',    'SPECIALISATION',  'READ',   'List specialisations'),
 ('SPECIALISATION_WRITE',   'SPECIALISATION',  'WRITE',  'Create specialisations'),
 ('SPECIALISATION_UPDATE',  'SPECIALISATION',  'UPDATE', 'Edit or activate specialisations'),

 ('ROOM_READ',              'ROOM',            'READ',   'List rooms'),
 ('ROOM_WRITE',             'ROOM',            'WRITE',  'Create rooms'),
 ('ROOM_UPDATE',            'ROOM',            'UPDATE', 'Edit or activate rooms'),

 ('DOCTOR_PROFILE_READ',    'DOCTOR_PROFILE',  'READ',   'List doctor profiles'),
 ('DOCTOR_PROFILE_WRITE',   'DOCTOR_PROFILE',  'WRITE',  'Create doctor profiles'),
 ('DOCTOR_PROFILE_UPDATE',  'DOCTOR_PROFILE',  'UPDATE', 'Edit or activate doctor profiles'),

 ('SESSION_READ',           'SESSION',         'READ',   'List and view centre sessions'),
 ('SESSION_WRITE',          'SESSION',         'WRITE',  'Create sessions'),
 ('SESSION_UPDATE',         'SESSION',         'UPDATE', 'Edit, delay, or cancel sessions'),

 ('QUEUE_READ',             'QUEUE',           'READ',   'View own sessions and live queue'),
 ('QUEUE_WRITE',            'QUEUE',           'WRITE',  'Start or end a session'),
 ('QUEUE_UPDATE',           'QUEUE',           'UPDATE', 'Call next, complete, or mark no-show'),

 ('RECEPTION_READ',         'RECEPTION',       'READ',   'Search appointments and mark arrived'),
 ('RECEPTION_WRITE',        'RECEPTION',       'WRITE',  'Book walk-in appointments'),
 ('RECEPTION_UPDATE',       'RECEPTION',       'UPDATE', 'Record payments'),

 ('CONTENT_READ',           'CONTENT',         'READ',   'List notices and feedback'),
 ('CONTENT_WRITE',          'CONTENT',         'WRITE',  'Create notices or feedback'),
 ('CONTENT_UPDATE',         'CONTENT',         'UPDATE', 'Moderate, publish, or hide content'),

 ('REPORT_READ',            'REPORT',          'READ',   'View dashboards and reports'),

 ('AUDIT_READ',             'AUDIT',           'READ',   'View audit log and system dashboard'),

 ('APPOINTMENT_READ',       'APPOINTMENT',     'READ',   'View own appointments'),
 ('APPOINTMENT_WRITE',      'APPOINTMENT',     'WRITE',  'Book an appointment'),
 ('APPOINTMENT_UPDATE',     'APPOINTMENT',     'UPDATE', 'Cancel own appointment'),

 ('CONSULTATION_READ',      'CONSULTATION',    'READ',   'View consultation summary or room'),
 ('CONSULTATION_WRITE',     'CONSULTATION',    'WRITE',  'Join chat (patient) or conduct and write notes (doctor)'),

 ('PROFILE_READ',           'PROFILE',         'READ',   'View own profile and notifications'),
 ('PROFILE_UPDATE',         'PROFILE',         'UPDATE', 'Edit own profile')
ON CONFLICT (code) DO UPDATE
SET module = EXCLUDED.module,
    action = EXCLUDED.action,
    description = EXCLUDED.description;
