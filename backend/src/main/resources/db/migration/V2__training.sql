-- Phase 2: training. Built-in exercises live in code (ExerciseCatalog); only custom ones are stored.

ALTER TABLE members
    ADD COLUMN default_time_slot VARCHAR(20),
    ADD COLUMN bedtime           TIME    NOT NULL DEFAULT '23:00',
    ADD COLUMN takes_creatine    BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN uses_caffeine     BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN daily_step_target INTEGER NOT NULL DEFAULT 8000;

CREATE TABLE custom_exercises (
    id             VARCHAR(40) PRIMARY KEY,
    household_id   UUID        NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    name           VARCHAR(80) NOT NULL,
    primary_muscle VARCHAR(30) NOT NULL,
    pattern        VARCHAR(30) NOT NULL,
    equipment      VARCHAR(20) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX custom_exercises_household_idx ON custom_exercises (household_id);

CREATE TABLE programs (
    id           UUID PRIMARY KEY,
    member_id    UUID        NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    name         VARCHAR(80) NOT NULL,
    source       VARCHAR(20) NOT NULL,
    template_key VARCHAR(40),
    active       BOOLEAN     NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    updated_at   TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX programs_one_active_per_member ON programs (member_id) WHERE active;

CREATE TABLE program_days (
    id              UUID PRIMARY KEY,
    program_id      UUID        NOT NULL REFERENCES programs (id) ON DELETE CASCADE,
    position        INTEGER     NOT NULL,
    name            VARCHAR(60) NOT NULL,
    cardio_finisher BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE INDEX program_days_program_idx ON program_days (program_id);

CREATE TABLE program_slots (
    id             UUID PRIMARY KEY,
    day_id         UUID        NOT NULL REFERENCES program_days (id) ON DELETE CASCADE,
    position       INTEGER     NOT NULL,
    exercise_id    VARCHAR(40) NOT NULL,
    sets           INTEGER     NOT NULL,
    rep_min        INTEGER     NOT NULL,
    rep_max        INTEGER     NOT NULL,
    rest_seconds   INTEGER,
    weight_step_kg NUMERIC(4, 2),
    notes          VARCHAR(200)
);

CREATE INDEX program_slots_day_idx ON program_slots (day_id);

CREATE TABLE program_proposals (
    id          UUID PRIMARY KEY,
    program_id  UUID         NOT NULL REFERENCES programs (id) ON DELETE CASCADE,
    rule_key    VARCHAR(120) NOT NULL,
    change_type VARCHAR(20)  NOT NULL,
    title       VARCHAR(160) NOT NULL,
    rationale   VARCHAR(600) NOT NULL,
    day_id      UUID,
    slot_id     UUID,
    exercise_id VARCHAR(40),
    sets        INTEGER,
    rep_min     INTEGER,
    rep_max     INTEGER,
    status      VARCHAR(10)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    decided_at  TIMESTAMPTZ
);

CREATE INDEX program_proposals_program_idx ON program_proposals (program_id);

CREATE TABLE together_sessions (
    id           UUID PRIMARY KEY,
    household_id UUID        NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    created_by   UUID        NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    session_date DATE        NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL
);

CREATE TABLE workout_sessions (
    id              UUID PRIMARY KEY,
    member_id       UUID        NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    program_day_id  UUID        REFERENCES program_days (id) ON DELETE SET NULL,
    day_name        VARCHAR(60) NOT NULL,
    session_date    DATE        NOT NULL,
    time_slot       VARCHAR(20) NOT NULL,
    together_id     UUID        REFERENCES together_sessions (id) ON DELETE SET NULL,
    mobility_status VARCHAR(10),
    cardio_planned  BOOLEAN     NOT NULL,
    cardio_status   VARCHAR(10),
    lead_with       VARCHAR(10),
    started_at      TIMESTAMPTZ NOT NULL,
    finished_at     TIMESTAMPTZ
);

CREATE INDEX workout_sessions_member_date_idx ON workout_sessions (member_id, session_date);

-- A swap made for one session. slot_id has no foreign key: the slot may be edited away later.
CREATE TABLE session_swaps (
    id          UUID PRIMARY KEY,
    session_id  UUID        NOT NULL REFERENCES workout_sessions (id) ON DELETE CASCADE,
    slot_id     UUID        NOT NULL,
    exercise_id VARCHAR(40) NOT NULL,
    CONSTRAINT session_swaps_one_per_slot UNIQUE (session_id, slot_id)
);

CREATE TABLE set_logs (
    id          UUID PRIMARY KEY,
    session_id  UUID          NOT NULL REFERENCES workout_sessions (id) ON DELETE CASCADE,
    slot_id     UUID,
    exercise_id VARCHAR(40)   NOT NULL,
    set_number  INTEGER       NOT NULL,
    weight_kg   NUMERIC(6, 2) NOT NULL,
    reps        INTEGER       NOT NULL,
    rir         INTEGER,
    logged_at   TIMESTAMPTZ   NOT NULL
);

CREATE INDEX set_logs_session_idx ON set_logs (session_id);
CREATE INDEX set_logs_exercise_idx ON set_logs (exercise_id);

CREATE TABLE daily_checkins (
    id            UUID PRIMARY KEY,
    member_id     UUID        NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    checkin_date  DATE        NOT NULL,
    sleep_hours   NUMERIC(3, 1),
    sleep_quality INTEGER,
    steps         INTEGER,
    creatine      BOOLEAN     NOT NULL DEFAULT FALSE,
    caffeine_at   TIME,
    updated_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT daily_checkins_one_per_day UNIQUE (member_id, checkin_date)
);
