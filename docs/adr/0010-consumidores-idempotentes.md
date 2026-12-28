# ADR-0010: registrar cada evento procesado en la base del consumidor

- **Estado:** aceptado
- **Fecha:** 2026-12-26

## Contexto

RabbitMQ entrega «al menos una vez»: un evento puede llegar repetido. Procesarlo dos veces enviaría dos
correos o contaría dos veces los votos.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Confiar en las reglas del dominio | Sin tablas | Solo sirve si el estado ya impide repetir. Un duplicado se vería como un error |
| Guardar los ids en memoria o en Redis | Rápido | Se pierde al reiniciar, o agrega infraestructura y no comparte transacción con los datos |
| **Tabla `processed_event` en la base de cada consumidor** | El registro y el efecto se confirman juntos | Una escritura más por evento |

## Decisión

Todo consumidor guarda el `eventId` en su tabla `processed_event`, **en la misma transacción que el
efecto**:

```sql
INSERT INTO processed_event (event_id) VALUES (:eventId) ON CONFLICT DO NOTHING
```

Si no se insertó ninguna fila, el evento es un duplicado: se escribe `Duplicate event ignored` en el log y
se termina sin error.

## Consecuencias

- **Positivas:**
  - Si el procesamiento falla, también se revierte el registro, y el reintento vuelve a procesarlo.
  - Dos entregas simultáneas del mismo evento no producen dos efectos: la clave primaria lo impide.
- **Negativas:** la tabla crece y no hay limpieza automática.
- Pruebas: `aDuplicatedEventIsNotTalliedAgain`, `aDuplicatedEventHasNoSecondEffect` y
  `savesTheFrozenBallotOnlyOnceWhenTheEventIsDuplicated`.
