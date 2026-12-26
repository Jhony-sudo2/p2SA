-- Copia local de la elección y de su papeleta congelada. El dueño de los datos es el monolito
-- electoral: los id son los suyos y las filas se sincronizan mediante eventos.
CREATE TABLE election (
    id BIGINT PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    start_date TIMESTAMPTZ NOT NULL,
    end_date TIMESTAMPTZ NOT NULL,
    state VARCHAR(20) NOT NULL,
    CONSTRAINT uq_election_code UNIQUE (code),
    CONSTRAINT chk_election_dates CHECK (start_date < end_date),
    CONSTRAINT chk_election_state
        CHECK (state IN ('CONFIGURACION', 'PROGRAMADA', 'ABIERTA', 'CERRADA', 'PUBLICADA'))
);

CREATE TABLE election_candidacy (
    id BIGINT PRIMARY KEY,
    election_id BIGINT NOT NULL REFERENCES election(id),
    party_code VARCHAR(50) NOT NULL,
    candidate_cui VARCHAR(20) NOT NULL,
    public_office VARCHAR(20) NOT NULL,
    municipality_code VARCHAR(10),
    photo_file_id VARCHAR(255) NOT NULL,
    CONSTRAINT chk_election_candidacy_office CHECK (
        (public_office = 'PRESIDENCIA' AND municipality_code IS NULL)
        OR (public_office = 'ALCALDIA' AND municipality_code IS NOT NULL)
    )
);

CREATE INDEX ix_election_candidacy_election ON election_candidacy (election_id);
