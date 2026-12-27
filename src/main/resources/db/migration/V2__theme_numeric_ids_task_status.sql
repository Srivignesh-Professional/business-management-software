-- Business code (1001, 1002, ...) and per-business user numbers (10001, 10002, ...). Login ID = code || user_no.
CREATE SEQUENCE business_code_seq START 1001;
ALTER TABLE business ADD COLUMN code INT, ADD COLUMN next_user_no INT NOT NULL DEFAULT 10001,
  ADD COLUMN color_primary VARCHAR(7) NOT NULL DEFAULT '#7BC4C4', ADD COLUMN color_secondary VARCHAR(7) NOT NULL DEFAULT '#1F6F72', ADD COLUMN color_tertiary VARCHAR(7) NOT NULL DEFAULT '#F0EEE9';
UPDATE business b SET code = 1000 + s.rn FROM (SELECT id, row_number() OVER (ORDER BY id) rn FROM business) s WHERE s.id = b.id;
SELECT setval('business_code_seq', COALESCE((SELECT max(code) FROM business), 1000));
ALTER TABLE business ALTER COLUMN code SET NOT NULL;
CREATE UNIQUE INDEX ux_business_code ON business(code);
ALTER TABLE app_user ALTER COLUMN login_id TYPE VARCHAR(36);
ALTER TABLE app_user ADD COLUMN user_no INT;
UPDATE app_user u SET user_no = 10000 + s.rn FROM (SELECT id, row_number() OVER (PARTITION BY business_id ORDER BY id) rn FROM app_user WHERE business_id IS NOT NULL) s WHERE s.id = u.id;
UPDATE app_user u SET login_id = b.code::text || u.user_no::text FROM business b WHERE b.id = u.business_id;
UPDATE business b SET next_user_no = COALESCE((SELECT max(user_no) + 1 FROM app_user u WHERE u.business_id = b.id), 10001);
CREATE UNIQUE INDEX ux_user_no ON app_user(business_id, user_no) WHERE user_no IS NOT NULL;
-- Task statuses: TODO is split into CREATED (no assignee) and ASSIGNED (has an assignee, not started).
ALTER TABLE task ADD COLUMN assigned_at timestamptz;
UPDATE task SET status = CASE WHEN assignee_id IS NULL THEN 'CREATED' ELSE 'ASSIGNED' END WHERE status = 'TODO';
UPDATE task SET assigned_at = updated_at WHERE assignee_id IS NOT NULL;
ALTER TABLE task ALTER COLUMN status SET DEFAULT 'CREATED';
