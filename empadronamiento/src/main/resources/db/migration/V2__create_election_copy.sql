-- Copia local de la elección. El dueño de los datos es el monolito electoral: el id es el suyo y
-- las filas se sincronizan mediante eventos.
CREATE TABLE election (
    id BIGINT PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(150) NOT NULL,
    voter_registration_deadline TIMESTAMPTZ NOT NULL,
    start_date TIMESTAMPTZ NOT NULL,
    state VARCHAR(20) NOT NULL,
    CONSTRAINT uq_election_code UNIQUE (code),
    CONSTRAINT chk_election_dates CHECK (voter_registration_deadline <= start_date),
    CONSTRAINT chk_election_state
        CHECK (state IN ('CONFIGURACION', 'PROGRAMADA', 'ABIERTA', 'CERRADA', 'PUBLICADA'))
);
