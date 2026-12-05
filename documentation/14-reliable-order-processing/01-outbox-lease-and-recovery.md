# Outbox lease and recovery

## Design

Order, items, steps, history, and the `ORDER_RECEIVED` outbox event are persisted in the same database transaction. A worker claims due rows in a short transaction using PostgreSQL `FOR UPDATE SKIP LOCKED`, assigns `worker_id`, a UUID `claim_token`, `claimed_at`, and `lease_until`, increments the attempt count, then commits before SOAP I/O.

Acknowledgement, retry scheduling, and terminal review updates require the current claim token. If a lease expires, a later poll returns the row to `PENDING`; a stale worker cannot overwrite the new claim. A crash after remote acceptance may cause redelivery, so delivery is at least once.

## Fields

V7 adds `claimed_at`, `lease_until`, `worker_id`, `claim_token`, and `last_outcome`. Existing `attempts`, `next_attempt_at`, `last_error_code`, and `published_at` remain. No raw SOAP XML is persisted.

## Recovery

Every polling cycle sweeps expired leases and exhausted attempts. The attempt is counted when claimed, so repeated crashes still reach the configured attempt limit. Exhausted rows move to `REVIEW`; no event is silently deleted. These are technical POC semantics, not verified legacy rules.

The locking mechanism is PostgreSQL-specific. The lease/token ownership model is portable; another database must provide equivalent atomic claim and compare-token update semantics before adoption.
