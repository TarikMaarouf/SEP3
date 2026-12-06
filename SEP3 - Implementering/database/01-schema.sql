-- ShiftMatch – database schema (PostgreSQL)
-- Matches chapter 6 of the design document. Names follow DD6.

-- Substitutes and employers are stored in the same table (DD7).
-- The table is called app_user, because user is a reserved word in PostgreSQL.
CREATE TABLE app_user (
    id            BIGSERIAL    PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,  -- hash only (NFR-03)
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('SUBSTITUTE', 'EMPLOYER'))
);
-- An e-mail can only exist once, regardless of upper and lower case (FR-02)
CREATE UNIQUE INDEX app_user_email_unique ON app_user (lower(email));

-- Each competence is stored once with a normalized name (DD2).
CREATE TABLE competence (
    id   BIGSERIAL    PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE substitute_competence (
    substitute_id BIGINT NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    competence_id BIGINT NOT NULL REFERENCES competence (id),
    PRIMARY KEY (substitute_id, competence_id)    -- the same competence only once (UC-3 4a)
);

CREATE TABLE availability (
    id            BIGSERIAL   PRIMARY KEY,
    substitute_id BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    start_time    TIMESTAMPTZ NOT NULL,
    end_time      TIMESTAMPTZ NOT NULL,
    CHECK (end_time > start_time)                -- UC-3 6a
);
CREATE INDEX availability_substitute ON availability (substitute_id);

CREATE TABLE shift (
    id          BIGSERIAL   PRIMARY KEY,
    employer_id BIGINT      NOT NULL REFERENCES app_user (id),
    start_time  TIMESTAMPTZ NOT NULL,
    end_time    TIMESTAMPTZ NOT NULL,
    description TEXT        NOT NULL,
    status      VARCHAR(10) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ASSIGNED')),
    version     BIGINT      NOT NULL DEFAULT 0,  -- optimistic locking (NFR-05)
    CHECK (end_time > start_time)                -- UC-4 5a
);
CREATE INDEX shift_employer ON shift (employer_id);
CREATE INDEX shift_open ON shift (start_time) WHERE status = 'OPEN';

CREATE TABLE shift_required_competence (
    shift_id      BIGINT NOT NULL REFERENCES shift (id) ON DELETE CASCADE,
    competence_id BIGINT NOT NULL REFERENCES competence (id),
    PRIMARY KEY (shift_id, competence_id)
);

CREATE TABLE application (
    id            BIGSERIAL   PRIMARY KEY,
    substitute_id BIGINT      NOT NULL REFERENCES app_user (id),
    shift_id      BIGINT      NOT NULL REFERENCES shift (id),
    status        VARCHAR(10) NOT NULL DEFAULT 'PENDING'
                  CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    UNIQUE (substitute_id, shift_id)  -- one application per substitute per shift (FR-12)
);
CREATE INDEX application_shift ON application (shift_id);
-- At most one approved application per shift (NFR-05)
CREATE UNIQUE INDEX application_one_approved ON application (shift_id) WHERE status = 'APPROVED';

-- Messages between the school and the substitute about an assigned shift (FR-19)
CREATE TABLE message (
    id        BIGSERIAL   PRIMARY KEY,
    shift_id  BIGINT      NOT NULL REFERENCES shift (id) ON DELETE CASCADE,
    sender_id BIGINT      NOT NULL REFERENCES app_user (id),
    text      TEXT        NOT NULL CHECK (length(text) <= 1000),
    sent_at   TIMESTAMPTZ NOT NULL
);
CREATE INDEX message_shift ON message (shift_id, sent_at);

-- Notifications shown on the dashboard: new applicant, approved, rejected and new message (FR-20)
CREATE TABLE notification (
    id           BIGSERIAL   PRIMARY KEY,
    recipient_id BIGINT      NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    shift_id     BIGINT      NOT NULL REFERENCES shift (id) ON DELETE CASCADE,
    type         VARCHAR(10) NOT NULL CHECK (type IN ('APPLIED', 'APPROVED', 'REJECTED', 'MESSAGE')),
    text         TEXT        NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL,
    is_read      BOOLEAN     NOT NULL DEFAULT FALSE
);
CREATE INDEX notification_recipient ON notification (recipient_id, created_at DESC);
