-- Eventos ya procesados: RabbitMQ puede entregar el mismo evento más de una vez.
CREATE TABLE processed_event (
    event_id UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
