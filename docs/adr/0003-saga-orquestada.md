# ADR-0003: orquestar la SAGA de empadronamiento

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

La ocupación de la mesa está en el monolito y el padrón en `empadronamiento`. Si la reserva del lugar y
el registro en el padrón no se completan ambos, ninguno debe quedar vigente. No hay una transacción que
cubra las dos bases, así que hace falta una SAGA con compensación. Puede ser orquestada o coreografiada.

## Alternativas consideradas

| Criterio | **Orquestación** | Coreografía |
|---|---|---|
| Quién conoce el flujo | Un solo lugar: `RegisterElectoralUseCase` | Repartido entre los consumidores de cada servicio |
| Estado consultable | Lo guarda el orquestador en `registration_saga` | Hay que reconstruirlo con los eventos recibidos |
| Compensación | El orquestador sabe qué pidió y qué debe deshacer | Cada participante debe reaccionar a un evento de fallo |
| Respuesta al ciudadano | Puede ser inmediata | Es asíncrona por naturaleza |
| Eventos adicionales | Ninguno | Al menos lugar solicitado, reservado, rechazado y liberado |
| Acoplamiento | `empadronamiento` conoce el contrato de reserva del monolito | Los servicios solo conocen eventos |
| Conviene cuando | Hay pocos participantes y un flujo definido | Hay muchos participantes independientes |

## Decisión

**Orquestación** desde el servicio de empadronamiento. Son dos participantes, un solo paso remoto que
modifica datos y una sola compensación. La coreografía agregaría cuatro eventos sin quitar ninguna regla.

- `RegisterElectoralUseCase.execute` recorre los pasos.
- `RegistrationSaga` (dominio) define los estados y qué cambios permite.
- `RegistrationSagaService` guarda cada avance en su propia transacción.
- `SeatCompensator.compensate` libera el lugar.

El detalle de pasos y estados está en [saga-empadronamiento.md](../saga-empadronamiento.md).

## Consecuencias

- **Positivas:**
  - El flujo completo se lee en un solo método.
  - Cada ejecución queda guardada con sus pasos y su motivo de fallo, para el ciudadano y el administrador.
- **Negativas:**
  - Si el monolito no está disponible, no se puede empadronar a nadie.
  - El orquestador debe ocuparse de las ejecuciones que quedaron a medias
    ([ADR-0006](0006-recuperacion-de-sagas.md)).
