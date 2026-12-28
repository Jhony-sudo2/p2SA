# ADR-0023: consultar el correo del destinatario al recibir el evento

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

`notificacion` necesita la dirección del ciudadano, que pertenece al módulo de usuarios del monolito. Los
eventos no deben llevar más datos personales que los necesarios para su propósito.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Incluir el correo en el evento | Sin llamadas adicionales | El correo quedaría en las colas, en la DLQ y en la consola de RabbitMQ. `empadronamiento` tendría que conocerlo sin usarlo |
| Copia local de los correos | Sin llamadas al enviar | Duplica datos personales de todos los usuarios y hay que mantenerlos al día |
| **Consultarlo por HTTP con el id del usuario** | El evento solo lleva un id. Se usa la dirección vigente | `notificacion` necesita al monolito para procesar un evento |

## Decisión

Los eventos llevan el **id del usuario**, y `notificacion` pide el correo al monolito en
`GET /api/internal/v1/users/{userId}/email`.

## Consecuencias

- **Positivas:** los mensajes de RabbitMQ no contienen correo, CUI ni nombre del destinatario.
- **Negativas:** si el monolito no responde, el evento se reintenta y, si se agotan los intentos, queda en la
  cola de fallidos ([ADR-0011](0011-cola-de-eventos-fallidos.md)).
- La dirección usada se guarda en `notification`, para poder reintentar el envío y consultar el registro.
