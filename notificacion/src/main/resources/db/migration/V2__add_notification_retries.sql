-- El contenido se guarda para poder reenviar el mismo correo sin volver a recibir el evento.
ALTER TABLE notification
    ADD COLUMN subject VARCHAR(200) NOT NULL DEFAULT '',
    ADD COLUMN body TEXT NOT NULL DEFAULT '',
    ADD COLUMN next_attempt_at TIMESTAMPTZ;

ALTER TABLE notification
    ALTER COLUMN subject DROP DEFAULT,
    ALTER COLUMN body DROP DEFAULT;

-- Una notificación sigue PENDIENTE entre un intento fallido y el siguiente.
ALTER TABLE notification DROP CONSTRAINT chk_notification_attempt_state;
ALTER TABLE notification ADD CONSTRAINT chk_notification_attempt_state CHECK (
    status = 'PENDIENTE' OR (attempts > 0 AND last_attempt_at IS NOT NULL)
);

CREATE INDEX ix_notification_next_attempt ON notification (next_attempt_at) WHERE status = 'PENDIENTE';
