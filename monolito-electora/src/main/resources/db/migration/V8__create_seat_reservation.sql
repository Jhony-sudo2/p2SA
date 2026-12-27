-- Reserva de un lugar en una mesa durante la SAGA de empadronamiento.
-- electoral_table.capacity guarda los lugares que quedan; esta tabla recuerda que SAGA tomo cada uno,
-- para que repetir la reserva o la liberacion no lo descuente ni lo devuelva dos veces.
-- La mesa queda vacia solo cuando la liberacion llego antes que la reserva: esa SAGA ya no puede reservar.

CREATE TABLE elections.seat_reservation (
    saga_id UUID PRIMARY KEY,
    electoral_table_id BIGINT REFERENCES elections.electoral_table (id),
    state VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_seat_reservation_state CHECK (state IN ('RESERVADA', 'LIBERADA')),
    CONSTRAINT chk_seat_reservation_table CHECK (state = 'LIBERADA' OR electoral_table_id IS NOT NULL)
);

CREATE INDEX ix_seat_reservation_table ON elections.seat_reservation (electoral_table_id, state);
