-- Seed common specialisations (idempotent)
INSERT INTO specialisations (name, description) VALUES
 ('General Medicine', 'General physician consultations'),
 ('Cardiology', 'Heart and cardiovascular care'),
 ('Dermatology', 'Skin conditions'),
 ('Paediatrics', 'Child health'),
 ('Orthopaedics', 'Bones and joints'),
 ('ENT', 'Ear, nose and throat')
ON CONFLICT (name) DO NOTHING;
