-- Lease-based claiming for the outbox (POC).
--
-- Before this migration a claimed row was marked IN_PROGRESS and stayed that way
-- forever if the worker died. The lease columns make a claim self-expiring and
-- let a different worker reclaim the row without manual SQL.
--
-- A claim is identified by claim_token (UUID). Every ack (publish/retry/review)
-- must match event_id AND claim_token, so a worker whose lease expired can no
-- longer overwrite the row after another worker reclaimed it.

ALTER TABLE integration.outbox_events
    ADD COLUMN claimed_at   TIMESTAMP(3) WITH TIME ZONE,
    ADD COLUMN lease_until  TIMESTAMP(3) WITH TIME ZONE,
    ADD COLUMN worker_id    VARCHAR(80),
    ADD COLUMN claim_token  VARCHAR(36),
    ADD COLUMN last_outcome VARCHAR(40);

ALTER TABLE integration.outbox_events DROP CONSTRAINT ck_outbox_status;
ALTER TABLE integration.outbox_events
    ADD CONSTRAINT ck_outbox_status CHECK (status IN (
        'PENDING', 'IN_PROGRESS', 'PUBLISHED', 'FAILED', 'REVIEW'));

CREATE INDEX ix_outbox_lease ON integration.outbox_events (status, lease_until);

COMMENT ON COLUMN integration.outbox_events.claim_token IS
    'Fencing token: an ack only applies when it matches the current claim';
COMMENT ON COLUMN integration.outbox_events.last_outcome IS
    'Last technical classification (for example TRANSPORT_TIMEOUT or BUSINESS_ERROR)';

-- New attempt outcomes: the old check only allowed five coarse values, which
-- could not distinguish a connect timeout from a read timeout or a malformed
-- response from an unverified structure.
ALTER TABLE integration.integration_attempts DROP CONSTRAINT ck_attempt_outcome;
ALTER TABLE integration.integration_attempts
    ADD CONSTRAINT ck_attempt_outcome CHECK (outcome IN (
        'SUCCEEDED', 'SOAP_FAULT', 'BUSINESS_ERROR', 'TRANSPORT_ERROR', 'CONTRACT_NOT_VERIFIED',
        'CONNECT_TIMEOUT', 'READ_TIMEOUT', 'HTTP_ERROR', 'MALFORMED_RESPONSE',
        'UNEXPECTED_STRUCTURE', 'PERMANENT_CONFIGURATION', 'DUPLICATE_SUPPRESSED',
        'INTERNAL_ERROR'));
