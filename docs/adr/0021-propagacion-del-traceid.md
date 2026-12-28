# ADR-0021: propagar el traceId con Micrometer Tracing

- **Estado:** aceptado
- **Fecha:** 2026-12-27

## Contexto

Los logs deben llevar un `traceId` que se conserve entre servicios, por HTTP y por los mensajes de
RabbitMQ. La herramienta es decisión del estudiante. No se exige Zipkin ni Jaeger.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Encabezado propio y un filtro en cada servicio | Sin dependencias | Hay que programar el paso por Feign, RabbitMQ y el Gateway reactivo |
| Agente de OpenTelemetry | Sin cambios en el código | Un agente que instalar en cada contenedor, pensado para enviar a un recolector que no se usa |
| **Micrometer Tracing con Brave** | Integrado en Spring Boot: cubre HTTP, Feign y RabbitMQ. Agrega el `traceId` a los logs | Una dependencia más por servicio |

## Decisión

**Micrometer Tracing con Brave** en el Gateway, el monolito y los tres servicios. El identificador viaja en
el encabezado estándar `traceparent` (W3C), tanto en HTTP como en los mensajes. Las trazas no se envían a
ninguna herramienta: solo se usan en los logs.

## Consecuencias

- **Positivas:** con un `traceId` se siguen todas las líneas de una petición. Se comprobó en Docker desde el
  Gateway hasta `votacion`.
- **Negativas:** las tareas programadas (reintento de correos y recuperación de SAGAs) inician una traza
  nueva. Para unirlas con la petición original se usan los ids de la SAGA o de la notificación.
- El `traceId` no relaciona a un ciudadano con su voto, porque ningún log contiene selecciones.
