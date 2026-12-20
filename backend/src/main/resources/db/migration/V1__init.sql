-- ClauseQueue core schema: matters moving through a durable queue, plus an
-- append-only audit log of every state transition.
CREATE TABLE matters (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(300) NOT NULL,
    matter_type VARCHAR(100) NOT NULL,
    details     TEXT,
    state       VARCHAR(20)  NOT NULL,
    claimed_by  VARCHAR(100),
    claimed_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0
);

-- The claim query scans queued matters oldest-first.
CREATE INDEX idx_matters_queue ON matters (state, created_at, id);

CREATE TABLE audit_log (
    id         BIGSERIAL PRIMARY KEY,
    matter_id  BIGINT       NOT NULL REFERENCES matters (id),
    actor      VARCHAR(100) NOT NULL,
    action     VARCHAR(40)  NOT NULL,
    from_state VARCHAR(20),
    to_state   VARCHAR(20)  NOT NULL,
    at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_matter ON audit_log (matter_id, at);
