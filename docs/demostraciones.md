# Demostraciones

Pasos para mostrar los comportamientos distribuidos, con el sistema iniciado como indica el
[README principal](../README.md) y el perfil `demo`. `ELEC-CARGA-2027` tiene el id 900001.

Las peticiones de las secciones 1 a 5 están listas para ejecutar en
[`flujo-demostraciones.http`](../request/flujo-demostraciones.http).

En los ejemplos, `{{base}}` es `http://localhost:8080/api/v1`.

## 1. SAGA exitosa

Requiere una elección `PROGRAMADA`. La forma más corta de llegar es ejecutar
[`00-flujo-completo-demostracion.http`](../request/00-flujo-completo-demostracion.http) hasta la sección 7.

```http
POST {{base}}/elections/{{electionId}}/register
Authorization: Bearer {{tokenCiudadano}}
Content-Type: application/json

{ "registrationDate": "2027-02-11" }
```

La fecha debe estar dentro del plazo de la elección. **Esperado:** `201` con la mesa. En
`GET {{base}}/registration-sagas`, la ejecución aparece `COMPLETADA`.

## 2. SAGA compensada

Con la misma elección y **otro ciudadano que no esté empadronado**:

1. Como administrador, anotar los lugares disponibles de la mesa en
   `GET {{base}}/elections/{{electionId}}/electoral-roll`.
2. Como administrador, preparar el fallo. Solo afecta al siguiente empadronamiento y solo existe con el perfil
   `demo`:

   ```http
   POST {{base}}/demo/registration-fault
   Authorization: Bearer {{tokenAdmin}}
   ```

   **Esperado:** `204`.
3. Como ciudadano, solicitar el empadronamiento. **Esperado:** `503`, «Fallo de demostración después de la
   reserva».
4. Como administrador, consultar `GET {{base}}/registration-sagas` y después
   `GET {{base}}/registration-sagas/{{sagaId}}`. **Esperado:** estado `COMPENSADA`, con el lugar reservado y
   después liberado en sus pasos.
5. Repetir el paso 1. **Esperado:** la misma cantidad de lugares disponibles.
6. Repetir la solicitud del ciudadano. **Esperado:** `201`.

## 3. Evento duplicado ignorado

En la consola de RabbitMQ (`http://localhost:15672`), abrir **Exchanges → elecciones.exchange → Publish
message**:

| Campo | Valor |
|---|---|
| Routing key | `revision.resuelta` |
| Properties | `content_type` = `application/json` |

```json
{
  "eventId": "3f0c2a5e-7d41-4b8e-9a63-1c5d2e7f8099",
  "type": "RevisionResuelta",
  "version": 1,
  "occurredAt": "2027-01-20T16:05:12Z",
  "recipientUserId": 900001,
  "itemType": "PARTY",
  "itemId": 9,
  "state": "OBSERVADO",
  "reason": "Prueba de evento duplicado"
}
```

Publicarlo **dos veces sin cambiar el `eventId`**.

**Esperado:** en `GET {{base}}/notifications` aparece una sola notificación nueva, y en el log:

```powershell
docker compose logs --no-log-prefix --since 2m notificacion | Select-String "Duplicate event"
```

Esta prueba envía un correo real si SMTP está configurado. Para repetirla hay que usar otro `eventId`.

## 4. Circuito abierto y recuperación

La participación es pública y consulta el padrón, así que no hace falta iniciar sesión:

```http
GET {{base}}/elections/900001/participation
```

| Paso | Esperado |
|---|---|
| 1. Hacer la petición | `200` |
| 2. `docker compose stop empadronamiento` | — |
| 3. Repetir la petición 3 o 4 veces | `503`, y cada una tarda unos 7 s por los reintentos |
| 4. Repetir la petición | `503` inmediato (menos de 0.1 s): el circuito está abierto |
| 5. `docker compose start empadronamiento` y esperar unos 20 s | — |
| 6. Repetir la petición | `200` |

Los cambios del circuito quedan en el log:

```powershell
docker compose logs --no-log-prefix --since 5m votacion | Select-String "Circuit breaker"
```

**Esperado:** `CLOSED to OPEN`, `OPEN to HALF_OPEN` y, al final, `HALF_OPEN to CLOSED`. Si se prueba antes de que
el servicio termine de arrancar, el circuito vuelve a abrirse otros 10 s.

## 5. Peticiones directas a un servicio

Los servicios no publican su puerto. Hay dos formas de llamarlos sin pasar por el Gateway:

- **Desde la colección**, publicando los puertos solo en esta máquina con
  `docker compose -f compose.yaml -f compose.puertos.yaml up -d`.
- **Desde la red de Compose**, sin publicar nada. `$token` es el token de un ciudadano:

```powershell
# Sin credencial, endpoint de usuario -> 401
docker compose exec votacion curl -s -i http://votacion:8083/v1/elections/900001/ballot

# Sin credencial, endpoint interno -> 401
docker compose exec votacion curl -s -i http://empadronamiento:8082/internal/v1/elections/900001/registered-voters

# Ciudadano en un endpoint de administrador -> 403
docker compose exec votacion curl -s -i -H "Authorization: Bearer $token" http://empadronamiento:8082/v1/registration-sagas

# Ciudadano en un endpoint interno -> 403
docker compose exec votacion curl -s -i -H "Authorization: Bearer $token" http://empadronamiento:8082/internal/v1/elections/900001/registered-voters
docker compose exec votacion curl -s -i -H "Authorization: Bearer $token" http://monolito:8081/api/internal/v1/users/900001
```

El Gateway no expone los endpoints internos: `GET http://localhost:8080/api/internal/v1/users/900001` responde
`404` con un token válido.

## 6. Evento que no se puede procesar

Publicar en `elecciones.exchange`, con la clave `revision.resuelta` y `content_type` = `application/json`, un
mensaje que no sea un evento válido, por ejemplo `{ "eventId": "invalido" }`.

**Esperado:** el mensaje termina en `elecciones.notificaciones.dlq`.

## 7. Seguir una petición entre servicios

Cada línea de log lleva el `traceId`. Con el de cualquier petición:

```powershell
docker compose logs --no-log-prefix gateway votacion empadronamiento | Select-String "<traceId>"
```

## Capturas que pide el enunciado

| Captura | Dónde |
|---|---|
| Servicios registrados | `http://localhost:8761` |
| Colas | `http://localhost:15672`, pestaña **Queues** |
| Notificaciones con estados e intentos | `GET {{base}}/notifications` como administrador |
