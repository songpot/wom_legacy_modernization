-- POC-only migration set (PostgreSQL).  Production DDL is NOT in scope.
-- Schema per module keeps write ownership explicit (ADR-001 / ADR-009).
CREATE SCHEMA IF NOT EXISTS event;
CREATE SCHEMA IF NOT EXISTS basedata;
CREATE SCHEMA IF NOT EXISTS security;
CREATE SCHEMA IF NOT EXISTS audit;
CREATE SCHEMA IF NOT EXISTS legacy_import;

COMMENT ON SCHEMA event IS 'Event Info module (read-only event records)';
COMMENT ON SCHEMA basedata IS 'Base Info module (reference type / reference code)';
COMMENT ON SCHEMA security IS 'Security module (user / profile / menu)';
COMMENT ON SCHEMA audit IS 'Shared audit module (ADR-006)';
COMMENT ON SCHEMA legacy_import IS 'Staging area for the approved Oracle SIT import';
