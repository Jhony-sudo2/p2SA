# ADR-0011: apartar en una cola de fallidos los eventos que no se pudieron procesar

- **Estado:** aceptado
- **Fecha:** 2026-12-26, revisado el 2026-12-27

## Contexto

Un evento puede fallar por algo pasajero (la base no responde) o definitivo (contenido inválido, una
cuenta que no existe). Por defecto, un mensaje rechazado vuelve a la cola y se procesa sin fin.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Devolverlo a la cola | No se pierde | Un mensaje dañado se repite para siempre y consume el servicio |
| Descartarlo tras los reintentos | Sencillo | Se pierde sin dejar rastro |
| **Cola de fallidos (DLQ) tras los reintentos** | El mensaje se conserva y se puede revisar y reenviar | Alguien debe revisarla |

## Decisión

Un evento que agota sus reintentos va a la **cola de fallidos de su consumidor**, a través de
`elecciones.dlx`:

| Consumidor | Cola |
|---|---|
| `notificacion` | `elecciones.notificaciones.dlq` |
| `empadronamiento` | `elecciones.empadronamiento.dlq` |
| `votacion` | `elecciones.votacion.dlq` |
| monolito | `elecciones.monolito.dlq` |

Antes se hacen 5 intentos en total, con esperas de 2, 4, 8 y 16 s (`EVENT_MAX_RETRIES`,
`EVENT_RETRY_INITIAL_INTERVAL`). En `notificacion`, un error 4xx del monolito no se reintenta
(`EventRetryConfiguration.isRetryable`), porque daría lo mismo cada vez.

## Consecuencias

- **Positivas:** un mensaje dañado no bloquea la cola. Se comprobó en Docker que un mensaje inválido
  termina en la DLQ.
- **Negativas:** no hay reproceso automático. Una caída de más de unos 30 s puede dejar eventos en la DLQ,
  que se reenvían a mano desde la consola de RabbitMQ. Reenviarlos es seguro por el
  [ADR-0010](0010-consumidores-idempotentes.md).
