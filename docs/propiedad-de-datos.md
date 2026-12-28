# Propiedad de los datos

Cada servicio es el único que lee y escribe su base. Los datos ajenos se obtienen por su contrato HTTP o
por eventos.

## Datos propios

| Servicio | Base | Datos | Tablas |
|---|---|---|---|
| `monolito-electora` | `elecciones` | Cuentas | `users.users` |
| | | Elecciones, partidos y candidaturas, con su historial | `elections.elections`, `election_change`, `political_party`, `candidacy`, `review_history` |
| | | Centros, mesas y ocupación | `elections.polling_station`, `electoral_table`, `seat_reservation` |
| | | Catálogo territorial | `territories.department`, `municipality` |
| `empadronamiento` | `empadronamiento_db` | Padrón | `electoral_registration` |
| | | Ejecuciones de la SAGA | `registration_saga`, `registration_saga_step` |
| `votacion` | `votacion_db` | Participación | `voter_participation` |
| | | Papeletas y selecciones | `ballot`, `ballot_selection` |
| | | Resultados y su publicación | `election_result`, `election_result_detail` |
| `notificacion` | `notificacion_db` | Notificaciones, con estado e intentos | `notification` |

Los cuatro tienen además `processed_event`, con los eventos ya procesados. Los archivos están en el
almacenamiento de objetos, y solo el monolito los usa.

La base del monolito conserva los esquemas `votaciones` y `notifications` del Proyecto 1. Los crean sus
migraciones originales, que Flyway no permite modificar, pero **ningún código los usa**: los datos vigentes
están en los servicios extraídos.

## Datos de otros servicios

| Servicio | Necesita | De | Cómo | Vigencia |
|---|---|---|---|---|
| `empadronamiento` | Código, nombre, plazo e inicio de la elección | monolito | Copia local (`EleccionProgramada`) | No cambian después de `PROGRAMADA` |
| `empadronamiento` | Cuenta y CUI del ciudadano | monolito | HTTP | Actual |
| `empadronamiento` | Reserva de lugar | monolito | HTTP | Actual |
| `empadronamiento` | Centros y mesas | monolito | HTTP | Actual |
| `empadronamiento` | Habilitación, edad y residencia | RENAP | HTTP | Actual |
| `votacion` | Horario, estado y papeleta | monolito | Copia local (tres eventos) | Papeleta congelada; estado con el retraso de la cola |
| `votacion` | Empadronamiento del votante | empadronamiento | HTTP | Actual |
| `votacion` | Empadronados por municipio | empadronamiento | HTTP | Actual |
| `notificacion` | Datos del trámite | monolito, empadronamiento | Eventos | Los del momento del evento |
| `notificacion` | Correo del destinatario | monolito | HTTP | Actual al recibir el evento |
| monolito | Publicación de definitivos | votacion | Evento | Con el retraso de la cola |

**Criterio:** se copia lo que ya no cambia y se necesita con frecuencia; se consulta lo que debe estar
vigente o contiene datos personales. La justificación está en los ADR
[0012](adr/0012-padron-por-http.md), [0013](adr/0013-copia-local-de-la-eleccion.md) y
[0023](adr/0023-correo-del-destinatario.md).

## Datos congelados al empadronar

`electoral_registration` guarda el departamento, el municipio y la habilitación que devolvió RENAP en ese
momento. No es una copia que deba actualizarse: es el dato con el que se asignó la mesa y con el que se vota.

## Identificadores entre servicios

`election_id`, `user_id`, `electoral_table_id` y `candidacy_id` son los del monolito. En las demás bases son
identificadores lógicos, sin clave foránea.
