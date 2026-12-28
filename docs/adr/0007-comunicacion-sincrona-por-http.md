# ADR-0007: usar HTTP con OpenFeign y Eureka cuando se necesita una respuesta

- **Estado:** aceptado
- **Fecha:** 2026-12-25

## Contexto

Algunas operaciones no pueden continuar sin la respuesta de otro servicio: reservar un lugar, consultar
el padrón de un votante, leer una cuenta o su correo. Las llamadas deben resolverse por el nombre lógico
del servicio, sin direcciones fijas.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Petición y respuesta por RabbitMQ | Un solo medio de comunicación | Hay que relacionar respuestas con solicitudes y simular una llamada síncrona |
| `RestClient` con balanceo | Sin dependencias adicionales de clientes | Cada llamada se escribe a mano |
| **OpenFeign con Eureka** | El cliente es una interfaz con las mismas anotaciones que un controlador. Resuelve el nombre lógico y balancea | Una dependencia más. Los errores llegan como excepciones propias de Feign |

## Decisión

Las consultas y los comandos que necesitan respuesta se hacen por **HTTP directo entre servicios, con
OpenFeign**, que resuelve el nombre en Eureka. No pasan por el Gateway.

| Llama | Recibe | Para qué |
|---|---|---|
| `empadronamiento` | `elecciones` (monolito) | Reservar y liberar lugares, cuentas, centros y mesas |
| `votacion` | `empadronamiento` | Padrón de un votante y cantidad de empadronados |
| `notificacion` | `elecciones` (monolito) | Correo del destinatario |

El monolito no llama por HTTP a ningún servicio, así que no hay ciclos de llamadas síncronas.

## Consecuencias

- **Positivas:** los clientes quedan en `infrastructure`, detrás de puertos. Los casos de uso no conocen
  Feign y en `empadronamiento` y `votacion` las excepciones se traducen en `RemoteCalls`.
- **Negativas:** quien llama depende de que el otro servicio esté disponible. Por eso cada llamada tiene
  tiempo máximo y reintentos ([ADR-0017](0017-reintentos-http.md)).
