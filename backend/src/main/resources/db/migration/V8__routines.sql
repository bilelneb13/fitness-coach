-- Warm-up and stretching routines per area trained. Only changed routines are stored; the rest come from code.
CREATE TABLE routines (
    id        UUID PRIMARY KEY,
    member_id UUID        NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    area      VARCHAR(20) NOT NULL,
    phase     VARCHAR(10) NOT NULL,
    CONSTRAINT routines_one_per_area UNIQUE (member_id, area, phase)
);

CREATE TABLE routine_drills (
    routine_id UUID        NOT NULL REFERENCES routines (id) ON DELETE CASCADE,
    position   INTEGER     NOT NULL,
    drill_id   VARCHAR(40) NOT NULL,
    PRIMARY KEY (routine_id, position)
);

-- routine_area is set only when the person picks another area than the one the workout suggests.
ALTER TABLE workout_sessions ADD COLUMN routine_area VARCHAR(20);
ALTER TABLE workout_sessions ADD COLUMN stretching_status VARCHAR(10);

CREATE TABLE session_drills (
    session_id UUID        NOT NULL REFERENCES workout_sessions (id) ON DELETE CASCADE,
    drill_id   VARCHAR(40) NOT NULL,
    PRIMARY KEY (session_id, drill_id)
);
