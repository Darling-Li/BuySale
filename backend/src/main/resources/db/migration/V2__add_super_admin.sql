INSERT INTO system_roles (code, name, description, enabled, created_at, updated_at)
SELECT 'SUPER_ADMIN', '超级管理员', '系统最高权限角色，仅允许 superAdmin 用户持有。', TRUE, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM system_roles WHERE code = 'SUPER_ADMIN'
);

INSERT INTO system_users (username, password_hash, display_name, enabled, created_at, updated_at)
SELECT 'superAdmin', '$2y$10$5IqYCL34bnr7iq/Im6s8fOyVGWetgnL8hzS/eX1LD3CSMb7D01iKW', '超级管理员', TRUE, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM system_users WHERE username = 'superAdmin'
);

DELETE ur
FROM system_user_roles ur
JOIN system_roles r ON r.id = ur.role_id
JOIN system_users u ON u.id = ur.user_id
WHERE r.code = 'SUPER_ADMIN'
  AND u.username <> 'superAdmin';

INSERT INTO system_user_roles (user_id, role_id)
SELECT u.id, r.id
FROM system_users u
JOIN system_roles r ON r.code = 'SUPER_ADMIN'
WHERE u.username = 'superAdmin'
  AND NOT EXISTS (
      SELECT 1
      FROM system_user_roles ur
      WHERE ur.user_id = u.id
        AND ur.role_id = r.id
  );
