# Catálogo de eventos

Todos se publican en el exchange directo `elecciones.exchange` de RabbitMQ, en JSON, después de confirmar la
transacción que los origina. La SAGA no usa eventos para coordinarse.

## Resumen

| Evento | Versión | Clave | Publica | Consume |
|---|---|---|---|---|
| [EleccionProgramada](#eleccionprogramada) | 1 | `eleccion.programada` | monolito | `votacion`, `empadronamiento` |
| [EleccionAbierta](#eleccionabierta) | 1 | `eleccion.abierta` | monolito | `votacion` |
| [EleccionCerrada](#eleccioncerrada) | 1 | `eleccion.cerrada` | monolito | `votacion` |
| [ResultadosDefinitivosPublicados](#resultadosdefinitivospublicados) | 1 | `resultados.definitivos-publicados` | `votacion` | monolito |
| [EmpadronamientoConfirmado](#empadronamientoconfirmado) | 1 | `empadronamiento.confirmado` | `empadronamiento` | `notificacion` |
| [RevisionResuelta](#revisionresuelta) | 1 | `revision.resuelta` | monolito | `notificacion` |

## Campos comunes

| Campo | Tipo | Descripción |
|---|---|---|
| `eventId` | UUID | Identificador único. El consumidor lo guarda en `processed_event` para ignorar duplicados |
| `type` | texto | Nombre del evento |
| `version` | número | Versión del contrato. Un consumidor rechaza una versión que no conoce |
| `occurredAt` | fecha | Momento en que se generó el evento |

Las fechas son ISO 8601 con zona horaria.

## Reglas

- **Entrega al menos una vez:** todos los consumidores son idempotentes
  ([ADR-0010](adr/0010-consumidores-idempotentes.md)).
- **Fallos:** 5 intentos con espera creciente y después la cola de fallidos del consumidor
  ([ADR-0011](adr/0011-cola-de-eventos-fallidos.md)).
- **Datos personales:** los destinatarios se identifican solo con su id. El único CUI que viaja es el de los
  candidatos, que ya es público en el catálogo electoral.
- **Privacidad del voto:** emitir un voto no publica ningún evento, y ninguno contiene selecciones.
- **Cambios:** agregar un campo opcional no cambia la versión, porque los consumidores declaran solo lo que
  usan. Quitar o cambiar el significado de un campo exige una versión nueva.

## EleccionProgramada

Habilitar el empadronamiento con su fecha límite y entregar a votación la papeleta congelada.

- **Se publica cuando:** la elección pasa de `CONFIGURACION` a `PROGRAMADA`.
- **Colas:** `votacion.eleccion-programada.queue`, `empadronamiento.eleccion-programada.queue`

| Campo | Tipo | Descripción |
|---|---|---|
| `electionId` | número | Id de la elección |
| `code` | texto | Código |
| `name` | texto | Nombre |
| `voterRegistrationDeadline` | fecha | Límite de empadronamiento. Lo usa `empadronamiento` |
| `startDate` | fecha | Inicio de la jornada |
| `endDate` | fecha | Cierre de la jornada. Lo usa `votacion` |
| `evaluationDate` | fecha | Fecha con que se evaluó la transición |
| `candidacies` | lista | Candidaturas aprobadas. Las usa `votacion` |
| `candidacies[].id` | número | Id de la candidatura |
| `candidacies[].partyCode` | texto | Código del partido |
| `candidacies[].candidateCui` | texto | CUI del candidato, ya público en el catálogo |
| `candidacies[].publicOffice` | texto | `PRESIDENCIA` o `ALCALDIA` |
| `candidacies[].municipalityCode` | texto o nulo | Solo en alcaldías |
| `candidacies[].departmentCode` | texto o nulo | Solo en alcaldías |
| `candidacies[].photoFileId` | texto | Id de la fotografía pública |

```json
{
  "eventId": "3f0c2a5e-7d41-4b8e-9a63-1c5d2e7f8001",
  "type": "EleccionProgramada",
  "version": 1,
  "occurredAt": "2027-02-10T14:00:01Z",
  "electionId": 12,
  "code": "GENERALES-2027",
  "name": "Elecciones generales 2027",
  "voterRegistrationDeadline": "2027-02-28T23:59:59-06:00",
  "startDate": "2027-03-05T07:00:00-06:00",
  "endDate": "2027-03-05T18:00:00-06:00",
  "evaluationDate": "2027-02-10T08:00:00-06:00",
  "candidacies": [
    {
      "id": 41,
      "partyCode": "PA",
      "candidateCui": "0000000000101",
      "publicOffice": "PRESIDENCIA",
      "municipalityCode": null,
      "departmentCode": null,
      "photoFileId": "foto-41"
    },
    {
      "id": 57,
      "partyCode": "PA",
      "candidateCui": "0000000000905",
      "publicOffice": "ALCALDIA",
      "municipalityCode": "0905",
      "departmentCode": "09",
      "photoFileId": "foto-57"
    }
  ]
}
```

## EleccionAbierta

Habilitar la recepción de papeletas.

- **Se publica cuando:** la elección pasa a `ABIERTA`.
- **Cola:** `votacion.eleccion-abierta.queue`

| Campo | Tipo | Descripción |
|---|---|---|
| `electionId` | número | Id de la elección |
| `evaluationDate` | fecha | Fecha con que se evaluó la transición |

```json
{
  "eventId": "3f0c2a5e-7d41-4b8e-9a63-1c5d2e7f8002",
  "type": "EleccionAbierta",
  "version": 1,
  "occurredAt": "2027-03-05T13:00:01Z",
  "electionId": 12,
  "evaluationDate": "2027-03-05T07:00:00-06:00"
}
```

## EleccionCerrada

Cerrar la recepción de papeletas y hacer el escrutinio.

- **Se publica cuando:** la elección pasa a `CERRADA`.
- **Cola:** `votacion.eleccion-cerrada.queue`

| Campo | Tipo | Descripción |
|---|---|---|
| `electionId` | número | Id de la elección |
| `evaluationDate` | fecha | Fecha con que se evaluó el cierre |

```json
{
  "eventId": "3f0c2a5e-7d41-4b8e-9a63-1c5d2e7f8003",
  "type": "EleccionCerrada",
  "version": 1,
  "occurredAt": "2027-03-06T00:00:01Z",
  "electionId": 12,
  "evaluationDate": "2027-03-05T18:00:00-06:00"
}
```

## ResultadosDefinitivosPublicados

Llevar la elección al estado `PUBLICADA`.

- **Se publica cuando:** el administrador publica los resultados definitivos.
- **Cola:** `monolito.resultados-definitivos-publicados.queue`

| Campo | Tipo | Descripción |
|---|---|---|
| `electionId` | número | Id de la elección |
| `publishedByUserId` | número | Administrador que publicó, para el historial |
| `publicationDate` | fecha | Fecha de publicación |

```json
{
  "eventId": "3f0c2a5e-7d41-4b8e-9a63-1c5d2e7f8004",
  "type": "ResultadosDefinitivosPublicados",
  "version": 1,
  "occurredAt": "2027-03-06T16:00:01Z",
  "electionId": 12,
  "publishedByUserId": 1,
  "publicationDate": "2027-03-06T10:00:00-06:00"
}
```

## EmpadronamientoConfirmado

Notificar al ciudadano su centro y su mesa.

- **Se publica cuando:** la SAGA queda `COMPLETADA`.
- **Cola:** `notificaciones.empadronamiento-confirmado.queue`

| Campo | Tipo | Descripción |
|---|---|---|
| `registrationId` | número | Id del empadronamiento |
| `electionId` | número | Id de la elección |
| `userId` | número | Destinatario |
| `pollingStationCode` | texto | Código del centro |
| `electoralTableCode` | texto | Código de la mesa |
| `registeredAt` | fecha | Fecha de asignación |

```json
{
  "eventId": "3f0c2a5e-7d41-4b8e-9a63-1c5d2e7f8005",
  "type": "EmpadronamientoConfirmado",
  "version": 1,
  "occurredAt": "2027-02-11T15:20:31Z",
  "registrationId": 350,
  "electionId": 12,
  "userId": 87,
  "pollingStationCode": "CV-0905-01",
  "electoralTableCode": "M-01",
  "registeredAt": "2027-02-11T00:00:00-06:00"
}
```

## RevisionResuelta

Notificar al representante el resultado de una revisión.

- **Se publica cuando:** un revisor resuelve la solicitud de un partido o de una candidatura.
- **Cola:** `notificaciones.revision-resuelta.queue`

| Campo | Tipo | Descripción |
|---|---|---|
| `recipientUserId` | número | Representante que recibe el correo |
| `itemType` | texto | `PARTY` o `CANDIDACY` |
| `itemId` | número | Id del partido o de la candidatura |
| `state` | texto | Estado en que quedó la solicitud |
| `reason` | texto o nulo | Motivo; puede faltar en una aprobación |

```json
{
  "eventId": "3f0c2a5e-7d41-4b8e-9a63-1c5d2e7f8006",
  "type": "RevisionResuelta",
  "version": 1,
  "occurredAt": "2027-01-20T16:05:12Z",
  "recipientUserId": 87,
  "itemType": "PARTY",
  "itemId": 9,
  "state": "OBSERVADO",
  "reason": "El documento legal no es legible"
}
```
