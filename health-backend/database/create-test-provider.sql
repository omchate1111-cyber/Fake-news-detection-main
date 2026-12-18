-- Phase 6: run only in your own LOCAL development database using MySQL Workbench.
-- FIRST register a regular account with email provider@example.test using HealthAI.
-- Hibernate ddl-auto=update must have created doctor_profiles on startup.
USE healthai;
SET @provider_email = 'provider@example.test';

-- No passwords or personal health data are inserted.
-- Only explicitly labelled test-provider access is created.
INSERT INTO doctor_profiles (user_id, display_name, specialization, hospital, active, test_account)
SELECT id, 'Test Provider', 'General Medicine', 'HealthAI Local Test Clinic', TRUE, TRUE
FROM users
WHERE email = @provider_email
  AND NOT EXISTS (SELECT 1 FROM doctor_profiles p WHERE p.user_id = users.id);

SELECT p.id, p.display_name, p.specialization, p.hospital, p.active, p.test_account
FROM doctor_profiles p JOIN users u ON u.id = p.user_id
WHERE u.email = @provider_email;
