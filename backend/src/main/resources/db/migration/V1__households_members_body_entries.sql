CREATE TABLE households (
    id          UUID PRIMARY KEY,
    name        VARCHAR(80)  NOT NULL,
    invite_code VARCHAR(20)  NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE TABLE members (
    id                 UUID PRIMARY KEY,
    household_id       UUID         NOT NULL REFERENCES households (id),
    email              VARCHAR(254) NOT NULL UNIQUE,
    password_hash      VARCHAR(200) NOT NULL,
    display_name       VARCHAR(60)  NOT NULL,
    goal               VARCHAR(20)  NOT NULL,
    sex                VARCHAR(10),
    birth_year         INTEGER,
    height_cm          NUMERIC(5, 1),
    timezone           VARCHAR(64)  NOT NULL,
    coach_tone         VARCHAR(20)  NOT NULL,
    share_weight       BOOLEAN      NOT NULL DEFAULT FALSE,
    share_measurements BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMPTZ  NOT NULL
);

CREATE INDEX members_household_idx ON members (household_id);

CREATE TABLE body_entries (
    id         UUID PRIMARY KEY,
    member_id  UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    entry_date DATE          NOT NULL,
    weight_kg  NUMERIC(5, 2),
    waist_cm   NUMERIC(5, 1),
    hips_cm    NUMERIC(5, 1),
    updated_at TIMESTAMPTZ   NOT NULL,
    CONSTRAINT body_entries_one_per_day UNIQUE (member_id, entry_date)
);
