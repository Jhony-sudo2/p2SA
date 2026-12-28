# ADR-0005: responder el empadronamiento de forma síncrona

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

La solicitud puede responderse cuando la SAGA termina, dentro de un tiempo máximo configurable, o de
inmediato con `202 Accepted` y un recurso para consultar el estado.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| `202 Accepted` y consulta posterior | El cliente no espera a RENAP. Soporta mejor los picos | El cliente debe preguntar hasta tener el resultado. Requiere ejecutar la SAGA en segundo plano |
| **Respuesta síncrona** | El ciudadano recibe su mesa, o el motivo del rechazo, en la misma petición. Conserva el contrato del Proyecto 1 | La petición dura lo que tarden RENAP y el monolito |

## Decisión

`POST /v1/elections/{electionId}/register` responde de forma **síncrona**: `201` con la mesa asignada, o
Problem Details con el motivo.

No hay un único límite para toda la petición: el máximo resulta de los límites de cada llamada, todos
configurables.

| Llamada | Límite | Variable |
|---|---|---|
| RENAP | 3 s de conexión y 8 s de lectura | `RENAP_READ_TIMEOUT` (lectura) |
| Monolito, por intento | 2 s de conexión y 5 s de lectura | `HTTP_CONNECT_TIMEOUT_MS`, `HTTP_READ_TIMEOUT_MS` |
| Monolito, intentos | 3, con 300 ms y 600 ms de espera | `HTTP_RETRY_MAX_ATTEMPTS`, `HTTP_RETRY_INITIAL_INTERVAL` |

## Consecuencias

- **Positivas:** el cliente no necesita consultar el estado en el caso normal.
- **Negativas:** si un servicio no responde, la petición puede tardar varios segundos antes de fallar.
- Si el cliente pierde la conexión, puede consultar el resultado en
  `GET /v1/elections/{electionId}/registration-requests`.
