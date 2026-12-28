# ADR-0020: reintentar los correos desde la tabla de notificaciones

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

Un envío fallido debe reintentarse con espera creciente hasta un máximo configurable. Al agotarse los
intentos, la notificación queda `FALLIDA`. El administrador debe ver el estado, los intentos y la fecha.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Reintentar dentro del consumidor | Sin tarea programada | Ocupa el consumidor durante minutos y detiene los demás eventos |
| Devolver el evento a RabbitMQ | Usa los reintentos que ya existen | El estado queda repartido entre la cola y la tabla |
| **Guardar el próximo intento en la base** | El estado consultable y el mecanismo son el mismo dato. Sobrevive a reinicios | Consulta periódica a la tabla |

## Decisión

La notificación se guarda `PENDIENTE` con su contenido y el evento se da por procesado. Si el envío falla,
se guarda la fecha del próximo intento y una **tarea programada** lo retoma.

| Parámetro | Valor | Variable |
|---|---|---|
| Intentos en total | 5 | `NOTIFICATION_MAX_ATTEMPTS` |
| Primera espera, que se duplica | 30 s | `NOTIFICATION_RETRY_INITIAL_INTERVAL` |
| Espera máxima | 10 min | `NOTIFICATION_RETRY_MAX_INTERVAL` |
| Frecuencia de revisión | 10 s | `NOTIFICATION_RETRY_CHECK_INTERVAL` |

La regla está en el dominio: `Notification` (`sent` y `failed`) y `RetryPolicy` (`waitAfter`).

## Consecuencias

- **Positivas:** una caída del proveedor no bloquea la recepción de eventos ni afecta a otros servicios.
- **Negativas:**
  - Si el servicio cae justo después de enviar y antes de guardarlo, el correo se repite. SMTP no permite
    evitarlo.
  - La tarea supone una sola réplica: con varias, dos podrían tomar la misma notificación.
