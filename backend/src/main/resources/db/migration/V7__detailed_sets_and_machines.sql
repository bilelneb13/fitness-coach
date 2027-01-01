-- The equipment in the gym. Shared by the household; history on it stays personal (it lives in set_logs).
CREATE TABLE machines (
    id           UUID PRIMARY KEY,
    household_id UUID         NOT NULL REFERENCES households (id) ON DELETE CASCADE,
    exercise_id  VARCHAR(40)  NOT NULL,
    brand        VARCHAR(40)  NOT NULL,
    loading      VARCHAR(20)  NOT NULL,
    step_kg      NUMERIC(4, 2),
    created_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX machines_household_exercise_idx ON machines (household_id, exercise_id);

-- Small weights that go on top of a stack, such as 1.75 and 3.5 kg.
CREATE TABLE machine_addons (
    machine_id UUID          NOT NULL REFERENCES machines (id) ON DELETE CASCADE,
    position   INTEGER       NOT NULL,
    weight_kg  NUMERIC(5, 2) NOT NULL,
    PRIMARY KEY (machine_id, position)
);

-- Seat and pin settings are personal.
CREATE TABLE machine_seats (
    id         UUID PRIMARY KEY,
    machine_id UUID        NOT NULL REFERENCES machines (id) ON DELETE CASCADE,
    member_id  UUID        NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    note       VARCHAR(80) NOT NULL,
    CONSTRAINT machine_seats_one_per_member UNIQUE (machine_id, member_id)
);

-- The machine chosen for an exercise in one session. A null machine means "not noted".
CREATE TABLE session_machines (
    id          UUID PRIMARY KEY,
    session_id  UUID        NOT NULL REFERENCES workout_sessions (id) ON DELETE CASCADE,
    exercise_id VARCHAR(40) NOT NULL,
    machine_id  UUID        REFERENCES machines (id) ON DELETE CASCADE,
    CONSTRAINT session_machines_one_per_exercise UNIQUE (session_id, exercise_id)
);

-- Existing sets become normal sets, done with both sides, without a machine.
ALTER TABLE set_logs
    ADD COLUMN set_type        VARCHAR(10)   NOT NULL DEFAULT 'NORMAL',
    ADD COLUMN sides           VARCHAR(12)   NOT NULL DEFAULT 'BOTH',
    ADD COLUMN machine_id      UUID          REFERENCES machines (id) ON DELETE SET NULL,
    ADD COLUMN addon_kg        NUMERIC(5, 2) NOT NULL DEFAULT 0,
    ADD COLUMN other_side_reps INTEGER,
    ADD COLUMN pause_seconds   INTEGER,
    ADD COLUMN hold_seconds    INTEGER;

-- The lighter stages of a drop set, in order. The first weight is the set itself.
CREATE TABLE set_drops (
    set_id    UUID          NOT NULL REFERENCES set_logs (id) ON DELETE CASCADE,
    position  INTEGER       NOT NULL,
    weight_kg NUMERIC(6, 2) NOT NULL,
    addon_kg  NUMERIC(5, 2) NOT NULL DEFAULT 0,
    reps      INTEGER       NOT NULL,
    PRIMARY KEY (set_id, position)
);
