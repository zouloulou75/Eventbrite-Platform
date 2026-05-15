INSERT INTO roles (name)
SELECT 'ROLE_ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'ROLE_ADMIN');

INSERT INTO roles (name)
SELECT 'ROLE_ORGANIZER'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'ROLE_ORGANIZER');

INSERT INTO roles (name)
SELECT 'ROLE_PARTICIPANT'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'ROLE_PARTICIPANT');

INSERT INTO users (email, password, first_name, last_name, phone, enabled, created_at)
SELECT 'admin@eventbrite.com',
       '$2a$10$RzakAia3CzcfTYNJm/qQ/exg30HQUR6gTHbPis1.v1ZoC/cuC8Hyq',
       'Admin',
       'User',
       '1234567890',
       true,
       CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'admin@eventbrite.com');

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON r.name = 'ROLE_ADMIN'
WHERE u.email = 'admin@eventbrite.com'
  AND NOT EXISTS (
      SELECT 1
      FROM user_roles ur
      WHERE ur.user_id = u.id
        AND ur.role_id = r.id
  );
