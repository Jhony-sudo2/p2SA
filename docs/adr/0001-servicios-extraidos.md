# ADR-0001: extraer empadronamiento, votación y notificaciones como tres servicios

- **Estado:** aceptado
- **Fecha:** 2026-12-24

## Contexto

El empadronamiento y la votación concentran la mayor parte del tráfico, cada uno en su propio periodo.
El envío de notificaciones depende de un proveedor externo cuyos fallos no deben afectar a los trámites.

El enunciado obliga a sacar del monolito el padrón, la votación y las notificaciones, y a dejar en él la
capacidad y la ocupación de las mesas. Queda por decidir si el padrón y la votación van juntos o
separados, y si se extrae algo más.

## Alternativas consideradas

| Alternativa | Ventajas | Desventajas |
|---|---|---|
| Padrón y votación en un solo servicio, más notificaciones | El voto consulta el padrón en su propia base, sin red. Menos piezas | Dos cargas que ocurren en periodos distintos se despliegan y escalan juntas. Un fallo del empadronamiento puede afectar a la jornada |
| **Empadronamiento, votación y notificaciones por separado** | Cada proceso escala y falla por su cuenta. El servicio de votación no guarda datos personales del padrón | Votación necesita el padrón de otro servicio. Más infraestructura |
| Lo anterior, más un servicio de archivos | Aísla el almacenamiento | Los archivos solo los usan partidos y candidaturas, que siguen en el monolito. Agrega una llamada remota sin resolver un problema actual |

## Decisión

Se extraen **tres servicios**: `empadronamiento`, `votacion` y `notificacion`.

El monolito conserva usuarios y autenticación, elecciones y calendario, centros y mesas (con su
ocupación), partidos, candidaturas, archivos y catálogo territorial.

## Consecuencias

- **Positivas:**
  - Se puede detener `empadronamiento` o `notificacion` sin detener los demás servicios.
  - El escrutinio y los resultados quedan junto a las papeletas, en un solo servicio.
- **Negativas:**
  - El empadronamiento ya no cabe en una transacción local y necesita una SAGA
    ([ADR-0003](0003-saga-orquestada.md)).
  - Para votar hay que consultar el padrón a otro servicio
    ([ADR-0012](0012-padron-por-http.md)).
