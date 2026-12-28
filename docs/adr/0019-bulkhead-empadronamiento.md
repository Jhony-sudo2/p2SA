# ADR-0019: limitar las llamadas simultáneas al monolito con un bulkhead

- **Estado:** aceptado
- **Fecha:** 2026-12-27

## Contexto

Se pide otro patrón de resiliencia, distinto del circuit breaker, en otra llamada. Cerca de la fecha
límite, los empadronamientos se acumulan y cada uno hace varias llamadas al monolito, que también atiende
el inicio de sesión y la administración de la elección.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| *Rate limiter* | Limita cuántas llamadas se hacen por segundo | El problema no es la frecuencia, sino cuántas quedan esperando cuando el monolito está lento |
| Respuesta alternativa (*fallback*) | Oculta el fallo | No hay un lugar que se pueda asignar sin consultar al monolito |
| **Bulkhead** | Un monolito lento solo ocupa una parte de los hilos de `empadronamiento`. También evita saturarlo | En un pico, algunas solicitudes se rechazan y el ciudadano debe repetirlas |

## Decisión

Un **bulkhead** de Resilience4j en la llamada `empadronamiento → monolito`:

| Parámetro | Valor | Variable |
|---|---|---|
| Llamadas simultáneas | 20 | `BULKHEAD_MAX_CONCURRENT_CALLS` |
| Espera por un lugar libre | 500 ms | `BULKHEAD_MAX_WAIT` |

Se aplica a cada intento, así que una llamada que espera para reintentar no ocupa un lugar. Con el límite
lleno se responde `503` sin enviar la llamada.

## Consecuencias

- **Positivas:** las consultas que no dependen del monolito, como el estado de una solicitud, siguen
  respondiendo aunque el monolito esté lento.
- **Negativas:**
  - El límite es por réplica: con dos réplicas, el monolito puede recibir 40 llamadas simultáneas.
  - La liberación de un lugar comparte el límite. Si se rechaza, la SAGA sigue en `COMPENSANDO` y se
    retoma después ([ADR-0006](0006-recuperacion-de-sagas.md)).
