# ADR-0008: distribuir los eventos con un exchange directo y una cola por consumidor

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

Los hechos ya ocurridos (una elección se programó, un ciudadano quedó empadronado) se comunican con
eventos por RabbitMQ. `EleccionProgramada` tiene dos consumidores y cada uno debe recibir su copia, aunque
el otro esté detenido.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Una cola compartida por evento | Menos colas | Los consumidores se reparten los mensajes: cada evento llega a uno solo |
| Exchange *fanout* por evento | Todos reciben todo | Un exchange por cada evento |
| Exchange *topic* | Suscripciones por patrón | Ningún consumidor necesita patrones |
| **Un exchange directo y una cola por evento y consumidor** | Cada consumidor recibe su copia y a su ritmo. Las colas se leen con facilidad en la consola | Más colas que declarar |

## Decisión

Un exchange directo, `elecciones.exchange`, con una clave por evento y **una cola durable por cada
consumidor de cada evento**. Cada servicio declara solo las colas que consume, en su `RabbitConfig`.

El nombre de la cola indica quién consume y qué: `votacion.eleccion-programada.queue`.

## Consecuencias

- **Positivas:** si un consumidor se detiene, sus mensajes esperan en su cola sin afectar a los demás.
- **Negativas:**
  - Una cola existe a partir del primer arranque de su consumidor. Un evento publicado antes se pierde. En
    Compose, el Gateway arranca al final para que las colas ya existan.
  - El orden solo se conserva dentro de una cola. Si `EleccionAbierta` se adelanta a
    `EleccionProgramada`, el consumidor falla y el evento se reintenta.
