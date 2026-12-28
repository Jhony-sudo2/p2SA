# ADR-0004: identificar cada reserva de lugar con el id de la SAGA

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

En el Proyecto 1, reservar un lugar era restar uno a `electoral_table.capacity`. Con la SAGA, la reserva y
la liberación llegan por HTTP y se pueden repetir, perder o llegar en desorden:

- repetir la reserva no debe tomar dos lugares;
- liberar dos veces no debe devolver dos lugares;
- si la reserva no respondió, no se sabe si el monolito llegó a reservar.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Solo sumar y restar en `capacity` | Sin tablas nuevas | Repetir la liberación devuelve un lugar de más. No se sabe qué SAGA tomó cada lugar |
| Reservas con vencimiento automático | El lugar se recupera sin que nadie lo pida | Puede vencer mientras la SAGA aún está confirmando, y dejar a un empadronado sin lugar |
| **Tabla de reservas con el id de la SAGA como clave primaria** | Repetir es inofensivo. Se sabe qué SAGA tomó cada lugar | Una tabla más y un registro por solicitud |

## Decisión

El monolito guarda cada reserva en `elections.seat_reservation`, con `saga_id` como clave primaria y estado
`RESERVADA` o `LIBERADA`. La operación está en `ReserveSeatUseCase`:

| Situación | Resultado |
|---|---|
| Reservar otra vez con el mismo id | Devuelve la misma mesa y no descuenta otro lugar |
| Liberar otra vez | No hace nada |
| Liberar sin reserva previa | Guarda `LIBERADA`, y así rechaza una reserva que llegue tarde |

La capacidad la protege `ElectoralTable` en el dominio (`reserveSeat` y `releaseSeat`). La fila de la mesa se
bloquea mientras se cambia, para que dos SAGA no tomen el último lugar.

## Consecuencias

- **Positivas:**
  - Un resultado incierto se resuelve siempre igual: liberando con el mismo id.
  - La reserva y la liberación se pueden reintentar sin riesgo.
  - `SeatReservationIT` cubre repetición, desorden y concurrencia contra PostgreSQL.
- **Negativas:** la tabla crece con cada solicitud y no hay limpieza automática.
