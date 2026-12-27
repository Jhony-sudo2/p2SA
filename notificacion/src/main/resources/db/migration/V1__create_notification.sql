-- Registro de notificaciones. recipient_user_id es un identificador lógico del monolito.
CREATE TABLE notification (
    id BIGSERIAL PRIMARY KEY,
    recipient_user_id BIGINT NOT NULL,
    recipient_email VARCHAR(254) NOT NULL,
    related_type VARCHAR(50) NOT NULL,
    related_id VARCHAR(100) NOT NULL,
    template VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    last_attempt_at TIMESTAMPTZ,
    failure_summary VARCHAR(200),
    CONSTRAINT chk_notification_status CHECK (status IN ('PENDIENTE', 'ENVIADA', 'FALLIDA')),
    CONSTRAINT chk_notification_attempts CHECK (attempts >= 0),
    CONSTRAINT chk_notification_attempt_state CHECK (
        (status = 'PENDIENTE' AND attempts = 0 AND last_attempt_at IS NULL)
        OR (status IN ('ENVIADA', 'FALLIDA') AND attempts > 0 AND last_attempt_at IS NOT NULL)
    )
);

CREATE INDEX ix_notification_status_attempted ON notification (status, last_attempt_at DESC);
CREATE INDEX ix_notification_recipient_email ON notification (LOWER(recipient_email));

-- Eventos ya procesados: RabbitMQ puede entregar el mismo mensaje más de una vez.
CREATE TABLE processed_event (
    event_id UUID PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL
);
