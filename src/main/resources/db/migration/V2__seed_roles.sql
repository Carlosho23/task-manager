-- Seed the three roles expected by RoleType enum.
-- ON CONFLICT protects re-runs on existing databases.
INSERT INTO TB_ROLES (role_id, role_name)
VALUES
    (gen_random_uuid(), 'ROLE_USER'),
    (gen_random_uuid(), 'ROLE_ADMIN'),
    (gen_random_uuid(), 'ROLE_MEMBER')
ON CONFLICT (role_name) DO NOTHING;
