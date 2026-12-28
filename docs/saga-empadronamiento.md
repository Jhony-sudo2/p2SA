# SAGA de empadronamiento

La orquesta el servicio `empadronamiento`. Las decisiones están en los ADR
[0003](adr/0003-saga-orquestada.md), [0004](adr/0004-reserva-identificada-por-saga.md),
[0005](adr/0005-respuesta-sincrona-del-empadronamiento.md) y [0006](adr/0006-recuperacion-de-sagas.md).

## Pasos

| Paso | Dónde | Acción | Compensación |
|---|---|---|---|
| `VALIDAR_ELECCION` | empadronamiento | Elección `PROGRAMADA`, dentro del plazo y sin empadronamiento previo | Ninguna |
| `VALIDAR_CIUDADANO` | monolito y RENAP, solo lectura | Cuenta activa; ciudadano existente, habilitado y mayor de 18 años el día de la elección | Ninguna |
| `RESERVAR_LUGAR` | monolito | Toma un lugar en una mesa del municipio de residencia | `LIBERAR_LUGAR` |
| `REGISTRAR_PADRON` | empadronamiento | Guarda al ciudadano en el padrón con su mesa | Se revierte con su transacción |
| `CONFIRMAR` | empadronamiento | Marca la SAGA `COMPLETADA`, en la misma transacción que el padrón | — |

Después de confirmar se publica `EmpadronamientoConfirmado`. Si la publicación falla, el empadronamiento
sigue siendo válido.

`RECUPERAR` es el paso que se registra cuando la tarea programada da por fallida una SAGA abandonada.

## Estados

| Estado | Significado | Puede pasar a |
|---|---|---|
| `INICIADA` | En curso | `COMPLETADA`, `COMPENSANDO`, `FALLIDA` |
| `COMPLETADA` | Empadronado. Final | — |
| `COMPENSANDO` | Falló y falta liberar el lugar | `COMPENSADA` |
| `COMPENSADA` | Falló y el lugar quedó libre. Final | — |
| `FALLIDA` | Falló sin haber reservado. Final | — |

Los cambios permitidos están en `RegistrationSaga` (`domain`). `COMPENSANDO` se agregó a los estados de
ejemplo del enunciado para distinguir una compensación pendiente de una terminada.

## Camino exitoso

1. El ciudadano envía `POST /api/v1/elections/{electionId}/register`.
2. Se crea la SAGA `INICIADA`.
3. Se valida la elección con la copia local.
4. Se obtiene la cuenta del monolito y se valida al ciudadano en RENAP.
5. Se guarda `seat_requested = true` y se llama a `PUT /internal/v1/seat-reservations/{sagaId}`.
6. El monolito reserva y devuelve la mesa.
7. En una sola transacción, la SAGA queda `COMPLETADA` y el ciudadano queda en el padrón.
8. Se publica `EmpadronamientoConfirmado` y se responde `201` con la mesa.

## Camino compensado

1. Los pasos 1 a 6 ocurren igual.
2. Falla el registro en el padrón.
3. La SAGA pasa a `COMPENSANDO` con el motivo del fallo.
4. Se llama a `DELETE /internal/v1/seat-reservations/{sagaId}`.
5. El monolito marca la reserva `LIBERADA` y devuelve el lugar a la mesa.
6. La SAGA queda `COMPENSADA` y el ciudadano recibe el error. Puede volver a solicitarlo.

## Qué ocurre en cada fallo

| Fallo | Estado final | Lugar | Respuesta |
|---|---|---|---|
| Elección no `PROGRAMADA`, fuera de plazo o ya empadronado | `FALLIDA` | No se reservó | `409` |
| Ciudadano inexistente en RENAP, inhabilitado o menor de edad | `FALLIDA` | No se reservó | `422` |
| RENAP no responde | `FALLIDA` | No se reservó | `504`, `503` o `502` |
| Sin cupo en el municipio | `FALLIDA` | No se reservó | `409` |
| El monolito no responde a la reserva | `COMPENSADA` | Se libera por si llegó a reservar | `503` |
| Falla el registro del padrón | `COMPENSADA` | Se libera | `500` o `503`, según el fallo |
| El monolito no responde a la liberación | `COMPENSANDO` | Se reintenta cada 10 s | El error original |
| `empadronamiento` se detiene a medias | `COMPENSADA` o `FALLIDA` | Se libera si se había pedido | La petición se corta |

Si la liberación llega antes que una reserva retrasada, el monolito rechaza esa reserva.

## Consultas

| Quién | Endpoint |
|---|---|
| Ciudadano | `GET /api/v1/elections/{electionId}/registration-requests`: sus solicitudes, con estado y motivo |
| Administrador | `GET /api/v1/registration-sagas`: todas las ejecuciones |
| Administrador | `GET /api/v1/registration-sagas/{sagaId}`: una ejecución con sus pasos |

## Consistencia eventual

Entre la reserva en el monolito y la confirmación del padrón hay una ventana en la que **un lugar está
ocupado sin un empadronamiento confirmado**.

| Caso | Duración de la ventana |
|---|---|
| Normal | Lo que tarda la transacción del padrón, muy poco tiempo |
| Falla el registro del padrón | Hasta que responde la liberación |
| El servicio se detiene a medias | Unos 2 minutos (`SAGA_STALE_AFTER`) más el siguiente ciclo de recuperación (10 s) |
| El monolito no responde a la liberación | Hasta que vuelva a estar disponible |

El lugar cuenta como ocupado durante toda la ventana, así que **nunca se excede la capacidad**. El efecto
contrario sí es posible: rechazar por falta de cupo a alguien mientras el último lugar está en una SAGA que
luego se compensa. Ese ciudadano puede volver a intentarlo.

### Cómo se ve en el reporte de ocupación

`GET /api/v1/elections/{electionId}/electoral-roll` combina dos fuentes por mesa:

| Dato | Origen |
|---|---|
| Ocupados | Empadronados en el padrón (`empadronamiento`) |
| Disponibles | Lugares libres (monolito), que ya descuentan las reservas |
| Capacidad total | Ocupados más disponibles |

Durante la ventana, el lugar reservado no aparece como ocupado ni como disponible, y **la capacidad total
de esa mesa se muestra con un lugar menos**. Al terminar la SAGA vuelve a su valor: el lugar aparece como
ocupado si se completó, o como disponible si se compensó.

Una diferencia que no desaparece indica una SAGA en `COMPENSANDO`, que se puede ver en
`GET /api/v1/registration-sagas`.

## Pruebas

- `RegistrationSagaTest`: camino exitoso, compensación, reserva sin respuesta y recuperación.
- `SeatReservationIT`: repetición, orden invertido y concurrencia contra PostgreSQL.
- Demostración: [demostraciones.md](demostraciones.md).
