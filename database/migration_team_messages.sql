-- ============================================================================
-- HRMS — TEAM MESSAGES
-- A lightweight channel for a team lead to message their own team. Distinct from
-- announcements (which are broadcast + notification): these are scoped to the
-- lead's team and read by that team only.
--
-- Run once:
--   psql -U postgres -d hrms_db -f database/migration_team_messages.sql
-- ============================================================================

CREATE TABLE IF NOT EXISTS team_messages (
    message_id    BIGSERIAL PRIMARY KEY,
    -- The team lead (manager) who owns this thread. Team membership is resolved
    -- via employees.manager_id = manager_id at read time.
    manager_id    BIGINT NOT NULL REFERENCES employees(employee_id) ON DELETE CASCADE,
    sender_id     BIGINT REFERENCES employees(employee_id) ON DELETE SET NULL,
    sender_name   VARCHAR(200),
    body          TEXT NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_team_messages_manager ON team_messages (manager_id, created_at DESC);
