-- Ejecuciones de la SAGA de empadronamiento, orquestada por este servicio.
-- seat_requested se guarda antes de llamar al monolito: si no hay respuesta, igual se sabe que hay
-- que liberar el lugar.
CREATE TABLE registration_saga (
    id UUID PRIMARY KEY,
    election_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    state VARCHAR(20) NOT NULL,
    seat_requested BOOLEAN NOT NULL,
    electoral_table_id BIGINT,
    failure_reason VARCHAR(300),
    release_attempts INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_registration_saga_state
        CHECK (state IN ('INICIADA', 'COMPLETADA', 'COMPENSANDO', 'COMPENSADA', 'FALLIDA'))
);

-- Un ciudadano no puede tener dos solicitudes en curso para la misma elección.
CREATE UNIQUE INDEX uq_registration_saga_in_progress
    ON registration_saga (election_id, user_id) WHERE state = 'INICIADA';
CREATE INDEX ix_registration_saga_state ON registration_saga (state, updated_at);
CREATE INDEX ix_registration_saga_user ON registration_saga (user_id, election_id);

CREATE TABLE registration_saga_step (
    id BIGSERIAL PRIMARY KEY,
    saga_id UUID NOT NULL REFERENCES registration_saga (id),
    step VARCHAR(30) NOT NULL,
    result VARCHAR(20) NOT NULL,
    detail VARCHAR(300),
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_registration_saga_step_saga ON registration_saga_step (saga_id, id);
