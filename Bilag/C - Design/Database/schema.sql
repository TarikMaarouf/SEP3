-- ShiftMatch – databaseskema (PostgreSQL)
-- Svarer til designdokumentets kapitel 6. Navne følger DD6.

-- Vikarer og arbejdsgivere gemmes i samme tabel (DD7).
CREATE TABLE bruger (
    id               BIGSERIAL    PRIMARY KEY,
    navn             VARCHAR(100) NOT NULL,
    email            VARCHAR(254) NOT NULL,
    adgangskode_hash VARCHAR(100) NOT NULL,                       -- kun hash (NFR-03)
    rolle            VARCHAR(20)  NOT NULL CHECK (rolle IN ('VIKAR', 'ARBEJDSGIVER'))
);
CREATE UNIQUE INDEX bruger_email_unik ON bruger (lower(email));  -- e-mailen må kun findes én gang (FR-02)

-- Kompetencer gemmes én gang med normaliseret navn (DD2).
CREATE TABLE kompetence (
    id   BIGSERIAL    PRIMARY KEY,
    navn VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE vikar_kompetence (
    vikar_id      BIGINT NOT NULL REFERENCES bruger (id) ON DELETE CASCADE,
    kompetence_id BIGINT NOT NULL REFERENCES kompetence (id),
    PRIMARY KEY (vikar_id, kompetence_id)                         -- samme kompetence kun én gang (UC-3 4a)
);

CREATE TABLE tilgaengelighed (
    id             BIGSERIAL   PRIMARY KEY,
    vikar_id       BIGINT      NOT NULL REFERENCES bruger (id) ON DELETE CASCADE,
    starttidspunkt TIMESTAMPTZ NOT NULL,
    sluttidspunkt  TIMESTAMPTZ NOT NULL,
    CHECK (sluttidspunkt > starttidspunkt)                        -- UC-3 6a
);
CREATE INDEX tilgaengelighed_vikar ON tilgaengelighed (vikar_id);

CREATE TABLE vagt (
    id              BIGSERIAL   PRIMARY KEY,
    arbejdsgiver_id BIGINT      NOT NULL REFERENCES bruger (id),
    starttidspunkt  TIMESTAMPTZ NOT NULL,
    sluttidspunkt   TIMESTAMPTZ NOT NULL,
    beskrivelse     TEXT        NOT NULL,
    status          VARCHAR(10) NOT NULL DEFAULT 'LEDIG' CHECK (status IN ('LEDIG', 'TILDELT')),
    version         BIGINT      NOT NULL DEFAULT 0,                -- optimistisk låsning (NFR-05)
    CHECK (sluttidspunkt > starttidspunkt)                        -- UC-4 5a
);
CREATE INDEX vagt_arbejdsgiver ON vagt (arbejdsgiver_id);
CREATE INDEX vagt_ledige ON vagt (starttidspunkt) WHERE status = 'LEDIG';

CREATE TABLE vagt_kompetencekrav (
    vagt_id       BIGINT NOT NULL REFERENCES vagt (id) ON DELETE CASCADE,
    kompetence_id BIGINT NOT NULL REFERENCES kompetence (id),
    PRIMARY KEY (vagt_id, kompetence_id)
);

CREATE TABLE ansoegning (
    id       BIGSERIAL   PRIMARY KEY,
    vikar_id BIGINT      NOT NULL REFERENCES bruger (id),
    vagt_id  BIGINT      NOT NULL REFERENCES vagt (id),
    status   VARCHAR(10) NOT NULL DEFAULT 'AFVENTER' CHECK (status IN ('AFVENTER', 'GODKENDT', 'AFVIST')),
    UNIQUE (vikar_id, vagt_id)                                    -- én ansøgning pr. vikar pr. vagt (FR-12)
);
CREATE INDEX ansoegning_vagt ON ansoegning (vagt_id);
CREATE UNIQUE INDEX ansoegning_en_godkendt ON ansoegning (vagt_id) WHERE status = 'GODKENDT';  -- NFR-05
