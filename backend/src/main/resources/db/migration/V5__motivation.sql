-- Phase 5: push notifications, life events (injury, illness, travel).

ALTER TABLE members
    ADD COLUMN notifications_on BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN quiet_start      TIME    NOT NULL DEFAULT '21:30',
    ADD COLUMN quiet_end        TIME    NOT NULL DEFAULT '07:30',
    ADD COLUMN morning_push_at  TIME    NOT NULL DEFAULT '07:45',
    ADD COLUMN evening_push_at  TIME    NOT NULL DEFAULT '20:00';

-- Server-wide settings, such as the generated VAPID key pair.
CREATE TABLE app_settings (
    setting_key VARCHAR(60) PRIMARY KEY,
    value       TEXT        NOT NULL
);

-- One per browser or phone that allowed notifications.
CREATE TABLE push_subscriptions (
    id           UUID PRIMARY KEY,
    member_id    UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    endpoint     VARCHAR(1000) NOT NULL UNIQUE,
    p256dh       VARCHAR(200)  NOT NULL,
    auth         VARCHAR(100)  NOT NULL,
    user_agent   VARCHAR(300),
    created_at   TIMESTAMPTZ   NOT NULL,
    last_sent_at TIMESTAMPTZ
);

CREATE INDEX push_subscriptions_member_idx ON push_subscriptions (member_id);

-- Every notification decided for a person. The key stops repeats; the date enforces the daily cap.
CREATE TABLE notification_log (
    id         UUID PRIMARY KEY,
    member_id  UUID         NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    kind       VARCHAR(20)  NOT NULL,
    dedupe_key VARCHAR(120) NOT NULL,
    local_date DATE         NOT NULL,
    title      VARCHAR(120) NOT NULL,
    body       VARCHAR(400) NOT NULL,
    delivered  INTEGER      NOT NULL,
    sent_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT notification_log_once UNIQUE (member_id, dedupe_key)
);

CREATE INDEX notification_log_member_date_idx ON notification_log (member_id, local_date);

-- Injury, illness, travel or a busy week: a temporary plan while it lasts. Private to its owner.
CREATE TABLE life_events (
    id             UUID PRIMARY KEY,
    member_id      UUID          NOT NULL REFERENCES members (id) ON DELETE CASCADE,
    kind           VARCHAR(10)   NOT NULL,
    started_on     DATE          NOT NULL,
    ended_on       DATE,
    body_area      VARCHAR(20),
    pain           INTEGER,
    pain_type      VARCHAR(10),
    answers        VARCHAR(300)  NOT NULL DEFAULT '',
    red_flags      VARCHAR(600)  NOT NULL DEFAULT '',
    note           VARCHAR(500),
    coach_note     VARCHAR(1200),
    gym            VARCHAR(10),
    closed         BOOLEAN       NOT NULL DEFAULT FALSE,
    saved_kcal     INTEGER,
    saved_protein  INTEGER,
    saved_carbs    INTEGER,
    saved_fat      INTEGER,
    created_at     TIMESTAMPTZ   NOT NULL
);

CREATE INDEX life_events_member_idx ON life_events (member_id);
