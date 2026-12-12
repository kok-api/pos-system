INSERT INTO roles (name, code, created_at, updated_at)
SELECT defaults.name, defaults.code, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES ('User', 'USER'), ('Administrator', 'ADMIN')) AS defaults(name, code)
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE UPPER(roles.code) = defaults.code)
ON CONFLICT (code) DO NOTHING;

INSERT INTO permissions (name, code, description, created_at, updated_at)
SELECT defaults.name, defaults.code, defaults.description, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM (VALUES
    ('Read own profile', 'READ_OWN_PROFILE', 'View the authenticated user profile.'),
    ('Update own profile', 'UPDATE_OWN_PROFILE', 'Update the authenticated user profile.'),
    ('Change own password', 'CHANGE_OWN_PASSWORD', 'Change the authenticated user password.'),
    ('Manage own addresses', 'MANAGE_OWN_ADDRESSES', 'Manage the authenticated user addresses.')
) AS defaults(name, code, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE UPPER(permissions.code) = defaults.code)
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permissions (role_id, permission_id)
SELECT roles.id, permissions.id
FROM roles
CROSS JOIN permissions
WHERE UPPER(roles.code) IN ('USER', 'ADMIN')
  AND roles.deleted_at IS NULL
  AND UPPER(permissions.code) IN ('READ_OWN_PROFILE', 'UPDATE_OWN_PROFILE', 'CHANGE_OWN_PASSWORD', 'MANAGE_OWN_ADDRESSES')
  AND permissions.deleted_at IS NULL
  AND NOT EXISTS (
      SELECT 1
      FROM role_permissions
      WHERE role_permissions.role_id = roles.id
        AND role_permissions.permission_id = permissions.id
  )
ON CONFLICT DO NOTHING;
