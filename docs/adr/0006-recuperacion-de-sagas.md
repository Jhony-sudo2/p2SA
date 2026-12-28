# ADR-0006: retomar las SAGAs pendientes con una tarea programada

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

Una SAGA puede quedar a medias si `empadronamiento` se detiene entre dos pasos, o si el monolito no
responde cuando hay que liberar el lugar. En ambos casos quedaría un lugar reservado sin empadronamiento.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Que el administrador la resuelva a mano | Nada que programar | El lugar queda ocupado hasta que alguien lo note |
| Mensaje con retraso en RabbitMQ | No consulta la base periódicamente | Si el mensaje se pierde, la SAGA queda olvidada. RabbitMQ necesita un plugin o colas con vencimiento |
| **Tarea programada que lee la tabla de SAGAs** | El estado ya está guardado. Sobrevive a reinicios | Consulta periódica a la base |

## Decisión

`SagaRecoveryScheduler` ejecuta `RecoverSagasUseCase` cada 10 s (`SAGA_RECOVERY_DELAY`):

- Una SAGA `INICIADA` sin avances durante 2 minutos (`SAGA_STALE_AFTER`) se da por fallida.
- Una SAGA en `COMPENSANDO` vuelve a intentar la liberación hasta lograrla.

Como `seat_requested` se guarda **antes** de llamar al monolito, siempre se sabe si pudo quedar un lugar
reservado.

## Consecuencias

- **Positivas:** todo lugar reservado termina con un empadronamiento o liberado, aunque el servicio se
  reinicie.
- **Negativas:**
  - Un lugar puede quedar ocupado hasta unos 2 minutos más el tiempo de liberación.
  - La liberación se reintenta sin límite mientras el monolito no responda; `release_attempts` cuenta los
    intentos.
- Si una petición lenta intenta confirmar después de que la recuperación la dio por fallida,
  `RegistrationSaga` lo rechaza y el padrón no se guarda.
