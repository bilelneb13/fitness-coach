-- Phase 4: progress and coaching. Trends are computed on read; only decisions and notes are stored.

-- When the current goal started, for the recomp-to-lean-bulk review at 8-12 weeks.
ALTER TABLE members
    ADD COLUMN goal_started_on DATE NOT NULL DEFAULT CURRENT_DATE;

-- "My best before the break" per lift, typed by the owner. Private to them.
CREATE TABLE lift_references (
    id          UUID PRIMARY KEY,
    member_id   UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    exercise_id VARCHAR(40)   NOT NULL,
    e1rm_kg     NUMERIC(6, 1) NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL,
    CONSTRAINT lift_references_one_per_lift UNIQUE (member_id, exercise_id)
);

-- Proposals from the weekly check-in. Nothing applies until the owner accepts one. Private to them.
CREATE TABLE coach_proposals (
    id           UUID PRIMARY KEY,
    member_id    UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    week_start   DATE          NOT NULL,
    rule_key     VARCHAR(120)  NOT NULL,
    kind         VARCHAR(20)   NOT NULL,
    title        VARCHAR(160)  NOT NULL,
    rationale    VARCHAR(800)  NOT NULL,
    kcal_delta   INTEGER,
    new_goal     VARCHAR(20),
    new_pace_pct NUMERIC(4, 2),
    status       VARCHAR(10)   NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL,
    decided_at   TIMESTAMPTZ,
    CONSTRAINT coach_proposals_one_per_rule UNIQUE (member_id, rule_key)
);

CREATE INDEX coach_proposals_member_week_idx ON coach_proposals (member_id, week_start);

-- The coach's note for a week, written once (by the AI when set up, otherwise from a template).
CREATE TABLE weekly_notes (
    id         UUID PRIMARY KEY,
    member_id  UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    week_start DATE          NOT NULL,
    message    VARCHAR(2000) NOT NULL,
    by_ai      BOOLEAN       NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL,
    CONSTRAINT weekly_notes_one_per_week UNIQUE (member_id, week_start)
);
