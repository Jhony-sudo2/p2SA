# ADR-0017: reintentar solo los fallos transitorios de las llamadas HTTP

- **Estado:** aceptado
- **Fecha:** 2026-12-27

## Contexto

Las llamadas entre servicios pueden fallar por un corte breve o un reinicio. Los reintentos deben ser
coherentes con el tipo de error, y una operación que modifica datos solo puede repetirse si es idempotente.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Sin reintentos | Respuesta de error inmediata | Un corte de un segundo rechaza la solicitud |
| Reintentar cualquier error | Sencillo | Repite errores que siempre darán lo mismo (400, 404, 409) |
| **Reintentar solo fallos transitorios, con espera creciente** | Supera cortes breves sin insistir en errores definitivos | Hace más lenta la respuesta cuando el servicio está caído |

## Decisión

`empadronamiento` y `votacion` hacen **3 intentos en total, con esperas de 300 y 600 ms**, solo ante:

- falta de respuesta: conexión rechazada o tiempo agotado;
- `502`, `503` o `504`.

Ningún error `4xx` se reintenta, y tampoco un `500`. La regla está en
`ResilienceConfiguration.isTransient`, y se aplica en `RemoteCalls`.

La reserva y la liberación de lugares modifican datos, pero se pueden repetir porque van identificadas con
el id de la SAGA ([ADR-0004](0004-reserva-identificada-por-saga.md)).

`notificacion` no usa este mecanismo: su única llamada ocurre al procesar un evento, y se repite con los
reintentos del evento ([ADR-0011](0011-cola-de-eventos-fallidos.md)).

## Consecuencias

- **Positivas:** un reinicio breve no se nota. Agotados los intentos, se responde `503` con Problem Details.
- **Negativas:** si el otro servicio acepta la conexión pero no responde, la espera puede llegar a unos
  16 s (3 lecturas de 5 s más las esperas).
