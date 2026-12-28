# ADR-0009: publicar los eventos después del commit, sin Outbox

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

La base de datos y RabbitMQ no comparten transacción. Si se publica antes del commit, puede anunciarse
algo que después se revierte. Si se publica después, el servicio puede caer entre ambos y perder el
evento. El enunciado pide publicar después de confirmar y no exige el patrón Outbox.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Publicar dentro de la transacción | Sencillo | Puede anunciar un hecho que no llegó a ocurrir |
| Patrón Outbox | No pierde eventos | Una tabla y un proceso de envío en cada servicio que publica. No se exige |
| **Publicar después del commit** | Solo se anuncian hechos confirmados. Un fallo de RabbitMQ no revierte el trámite | Un evento se puede perder |

## Decisión

Los eventos se publican **después de confirmar la transacción local**:

- el monolito y `votacion` usan `@TransactionalEventListener(phase = AFTER_COMMIT)`;
- `empadronamiento` publica al terminar la SAGA, cuando el padrón ya está confirmado.

Si la publicación falla, se registra un error en el log con el tipo de trámite y su id, y el trámite sigue
confirmado.

## Riesgo aceptado y mitigación

Un evento se pierde si el servicio cae entre el commit y la publicación, o si RabbitMQ no está disponible
en ese momento. **No hay reenvío automático.**

| Evento perdido | Efecto |
|---|---|
| `RevisionResuelta`, `EmpadronamientoConfirmado` | No se envía un correo. El trámite es válido y se puede consultar en la API |
| `EleccionProgramada`, `EleccionAbierta`, `EleccionCerrada` | Los servicios no se enteran del cambio y la elección no avanza en ellos |
| `ResultadosDefinitivosPublicados` | Los resultados son públicos, pero la elección sigue `CERRADA` en el monolito |

Mitigación elegida:

1. El log de error identifica el trámite que no se anunció.
2. El health check de cada servicio incluye RabbitMQ y pasa a `503` si no está disponible.
3. El administrador puede publicar el evento a mano desde la consola de RabbitMQ con los campos del
   [catálogo](../catalogo-eventos.md).

## Consecuencias

- **Positivas:** ningún consumidor recibe un hecho que no ocurrió.
- **Negativas:** los eventos de elección perdidos necesitan intervención manual. Si el sistema pasara a un
  uso real, Outbox sería el siguiente paso, empezando por el monolito.
