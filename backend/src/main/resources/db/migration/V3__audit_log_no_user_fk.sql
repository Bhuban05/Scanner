-- Audit entries are written in their own transaction (so failed actions are still recorded)
-- and must outlive the user they describe; a foreign key to users prevents both.
ALTER TABLE audit_logs DROP CONSTRAINT IF EXISTS audit_logs_user_id_fkey;
