-- The rest actually taken before a set. Null when unknown: the first set of a session, and sets logged before this.
ALTER TABLE set_logs
    ADD COLUMN rest_seconds   INTEGER,
    ADD COLUMN rest_estimated BOOLEAN NOT NULL DEFAULT FALSE;
