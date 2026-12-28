# ADR-0013: mantener una copia local de la elección alimentada por eventos

- **Estado:** aceptado
- **Fecha:** 2026-12-26, revisado el 2026-12-27

## Contexto

`empadronamiento` necesita la fecha límite de la elección, y `votacion` su estado, su horario y la papeleta.
El dueño de esos datos es el monolito. El enunciado pide que lleguen mediante los eventos de elección.

Al pasar a `PROGRAMADA`, la estructura de la elección queda congelada: las candidaturas aprobadas ya no
cambian.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Consultar al monolito en cada operación | Siempre actual | Cada voto dependería del monolito. No cumple con el enunciado |
| Evento que solo avisa y consulta posterior por HTTP | Mensaje pequeño | Una llamada más que puede fallar al procesar el evento |
| **Copia local con los datos dentro del evento** | No depende del monolito después de recibirlo. La papeleta congelada no se desactualiza | Los datos están en dos lugares |

## Decisión

Cada servicio guarda **solo lo que usa** de la elección, tomado del evento:

| Servicio | Tabla | Eventos | Datos |
|---|---|---|---|
| `empadronamiento` | `election` | `EleccionProgramada` | Código, nombre, fecha límite, fecha de inicio |
| `votacion` | `election`, `election_candidacy` | `EleccionProgramada`, `EleccionAbierta`, `EleccionCerrada` | Horario, estado y candidaturas aprobadas |

**Vigencia:** la papeleta y las fechas no cambian después de `PROGRAMADA`. El estado puede llegar con el
retraso de la cola.

## Riesgos

- **`empadronamiento` no recibe la apertura.** Su copia sigue en `PROGRAMADA`. No permite empadronar de
  más: valida la fecha límite y, además, el monolito rechaza la reserva si la elección ya no está
  `PROGRAMADA`.
- **Un evento de elección perdido** deja la copia sin actualizar
  ([ADR-0009](0009-publicar-eventos-despues-del-commit.md)).
- **Un voto entre el cierre en el monolito y la llegada de `EleccionCerrada`.** `votacion` ya conoce el
  horario: rechaza un voto con fecha posterior al cierre. Uno con fecha dentro de la jornada se acepta y
  entra en el conteo, porque el escrutinio empieza al recibir el evento.

## Consecuencias

- **Positivas:** la papeleta y la validación de las candidaturas no hacen llamadas al monolito.
- **Negativas:** un servicio nuevo, o una base recreada, no conoce las elecciones programadas antes.
