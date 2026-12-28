# Contratos de la API

Los clientes entran por el Gateway, en `http://localhost:8080/api/v1`. Con el sistema en marcha, los
contratos se consultan en `http://localhost:8080/swagger-ui.html`.

| Servicio | Contrato exportado | En el Gateway |
|---|---|---|
| monolito | [monolito-electora.yaml](openapi/monolito-electora.yaml) | `/api/elecciones/v3/api-docs` |
| empadronamiento | [empadronamiento.yaml](openapi/empadronamiento.yaml) | `/api/empadronamiento/v3/api-docs` |
| votacion | [votacion.yaml](openapi/votacion.yaml) | `/api/votacion/v3/api-docs` |
| notificacion | [notificacion.yaml](openapi/notificacion.yaml) | `/api/notificacion/v3/api-docs` |

Los archivos se exportaron el 2026-12-27 de los servicios en ejecución, con el perfil `demo`. Describen las rutas
propias de cada servicio; las públicas se llaman a través del Gateway, con el prefijo `/api`. Los endpoints
internos llevan la etiqueta `Interno`.

Los errores usan Problem Details (RFC 9457). También los `401` y `403`, tanto del Gateway como
de cada servicio.

## Endpoints internos

**Solo los usan otros servicios.** Exigen un token de servicio ([ADR-0015](adr/0015-token-de-servicio.md)) y el
Gateway no tiene ruta hacia ellos.

### Monolito (`/api/internal/v1`)

| Endpoint | Lo usa | Para qué |
|---|---|---|
| `PUT /seat-reservations/{sagaId}` | empadronamiento | Reservar un lugar. Repetible |
| `DELETE /seat-reservations/{sagaId}` | empadronamiento | Liberar el lugar. Repetible |
| `GET /users/{userId}` | empadronamiento | CUI y estado de la cuenta |
| `GET /users/{userId}/email` | notificacion | Correo del destinatario |
| `GET /elections/{electionId}/tables` | empadronamiento | Mesas, para el reporte de ocupación |
| `GET /elections/{electionId}/polling-stations` | empadronamiento | Centros, para el reporte de ocupación |
| `GET /tables/{tableId}` | empadronamiento | Mesa asignada a un ciudadano |
| `GET /polling-stations/{stationId}` | empadronamiento | Centro asignado a un ciudadano |
| `GET /elections/{electionId}/tables/available` | Ninguno por ahora | Mesas con cupo de un municipio |

### Empadronamiento (`/internal/v1`)

| Endpoint | Lo usa | Para qué |
|---|---|---|
| `GET /elections/{electionId}/registrations/{userId}` | votacion | Empadronamiento de un votante |
| `GET /elections/{electionId}/registered-voters` | votacion | Empadronados por municipio |

`votacion` y `notificacion` no tienen endpoints internos.

## Endpoints para clientes

Rutas relativas a `/api/v1`. «Autenticado» es cualquier usuario con sesión; donde aplica, solo ve sus propios
datos.

### Monolito

| Endpoint | Acceso |
|---|---|
| `POST /login` | Público |
| `POST /users` | Público |
| `GET /users/profile` | Autenticado |
| `POST /elections` | Administrador |
| `PUT /elections/{code}/calendar` | Administrador |
| `PATCH /elections/{code}/state` | Administrador |
| `GET /elections/{code}/catalog` | Público |
| `GET`, `POST /elections/{electionCode}/polling-stations` | Administrador |
| `PUT`, `DELETE /polling-stations/{stationId}` | Administrador |
| `GET`, `POST /polling-stations/{stationId}/tables` | Administrador |
| `PUT`, `DELETE /electoral-tables/{tableId}` | Administrador |
| `POST /elections/{electionCode}/parties` | Ciudadano |
| `PUT /parties/{partyId}` | Representante del partido |
| `GET /parties/mine` | Autenticado |
| `POST /parties/{partyId}/review` | Revisor o administrador |
| `POST /elections/{electionCode}/parties/{partyId}/candidacies` | Representante del partido |
| `PUT /candidacies/{candidacyId}` | Representante del partido |
| `GET /candidacies/mine` | Autenticado |
| `POST /candidacies/{candidacyId}/review` | Revisor o administrador |
| `GET /files` | Autenticado, según el archivo |
| `GET /api/files` (sin `/v1`) | Público, solo archivos aprobados |

El paso a `PUBLICADA` no se hace aquí: ocurre al publicar los resultados definitivos en `votacion`.

### Empadronamiento

| Endpoint | Acceso |
|---|---|
| `POST /elections/{electionId}/register` | Autenticado |
| `GET /elections/{electionId}/registration` | Autenticado |
| `GET /elections/{electionId}/registration-requests` | Autenticado |
| `GET /elections/{electionId}/electoral-roll` | Administrador |
| `GET /registration-sagas` | Administrador |
| `GET /registration-sagas/{sagaId}` | Administrador |
| `POST /demo/registration-fault` | Administrador. Solo existe con el perfil `demo` |

### Votación

| Endpoint | Acceso |
|---|---|
| `GET /elections/{electionId}/ballot` | Autenticado |
| `POST /elections/{electionId}/votes` | Autenticado |
| `GET /elections/{electionId}/participation` | Público |
| `GET /elections/{electionId}/results/preliminary` | Público |
| `GET /elections/{electionId}/results/final` | Público. JSON o PDF |
| `POST /elections/{electionId}/results/preliminary/publication` | Administrador |
| `POST /elections/{electionId}/results/final/publication` | Administrador |

### Notificaciones

| Endpoint | Acceso |
|---|---|
| `GET /notifications` | Administrador |
