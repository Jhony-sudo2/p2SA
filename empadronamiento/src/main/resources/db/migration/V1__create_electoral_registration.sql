-- Padrón electoral. election_id, user_id y electoral_table_id son identificadores lógicos de datos
-- que pertenecen al monolito; no hay claves foráneas entre servicios.
CREATE TABLE electoral_registration (
    id BIGSERIAL PRIMARY KEY,
    election_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    electoral_table_id BIGINT NOT NULL,
    department_code VARCHAR(10) NOT NULL,
    municipality_code VARCHAR(10) NOT NULL,
    enabled_at_registration BOOLEAN NOT NULL,
    registered_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_registration_election_user UNIQUE (election_id, user_id)
);

CREATE INDEX ix_registration_election_table
    ON electoral_registration (election_id, electoral_table_id);
CREATE INDEX ix_registration_election_municipality
    ON electoral_registration (election_id, municipality_code);
