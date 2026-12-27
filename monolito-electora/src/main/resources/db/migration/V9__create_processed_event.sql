-- Eventos ya procesados: RabbitMQ puede entregar el mismo evento mas de una vez.
CREATE TABLE elections.processed_event (
    event_id UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
