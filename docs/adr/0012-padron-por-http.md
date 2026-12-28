# ADR-0012: consultar el padrón por HTTP desde votación

- **Estado:** aceptado
- **Fecha:** 2026-12-26, revisado el 2026-12-27

## Contexto

Para mostrar la papeleta y aceptar un voto, `votacion` necesita saber si el ciudadano está empadronado, en
qué mesa y en qué municipio. Ese dato pertenece a `empadronamiento`.

## Alternativas consideradas

| Criterio | **Consulta HTTP** | Copia local con `EmpadronamientoConfirmado` |
|---|---|---|
| Vigencia | Siempre el dato actual | Con retraso: un evento perdido deja a un ciudadano sin poder votar |
| Si `empadronamiento` se cae | No se puede votar | Se sigue votando |
| Datos personales | Quedan en un solo servicio | Se duplican en dos bases |
| Carga | Una llamada por papeleta y por voto | Ninguna durante la jornada |
| Carga inicial y correcciones | No aplica | Hay que resolver empadronados anteriores y eventos perdidos |

## Decisión

`votacion` **consulta el padrón por HTTP** en cada operación y no guarda copia.

- `GET /internal/v1/elections/{electionId}/registrations/{userId}`: empadronamiento de un ciudadano.
- `GET /internal/v1/elections/{electionId}/registered-voters`: cantidad por municipio, para la
  participación.

**Vigencia:** el dato es el del momento de la consulta. El padrón ya no cambia durante la jornada, porque
solo se puede empadronar con la elección `PROGRAMADA`.

## Riesgos

| Riesgo | Tratamiento |
|---|---|
| `empadronamiento` no disponible durante la jornada | Se responde `503` sin guardar nada y el ciudadano puede reintentar. Reintentos y circuit breaker limitan la espera |
| Respuesta lenta | La llamada ocurre antes de bloquear la elección, para no detener los demás votos |
| Conexión retenida | La llamada ocurre dentro de la transacción del voto, que mantiene ocupada una conexión a la base mientras espera. Se acepta porque el circuito abierto corta la espera |

## Consecuencias

- **Positivas:** una sola fuente del padrón, sin sincronización.
- **Negativas:** la disponibilidad de la votación depende de la de `empadronamiento`. Es el costo principal
  de esta decisión.
