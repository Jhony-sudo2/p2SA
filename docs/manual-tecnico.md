# Manual técnico: Proyecto 2

El sistema electoral del Proyecto 1 separado en microservicios. El monolito conserva los módulos restantes y
el empadronamiento, la votación y las notificaciones operan por su cuenta.

Las reglas de negocio del Proyecto 1 siguen vigentes. Este manual describe cómo se reparten y se comunican en la
arquitectura distribuida.

## 1. Arquitectura

| Componente | Responsabilidad | Puerto |
|---|---|---|
| `gateway` | Única entrada de los clientes. Valida el JWT y enruta | 8080 |
| `eureka` | Registro y descubrimiento | 8761 |
| `monolito-electora` | Usuarios, elecciones, centros, mesas, partidos, candidaturas, archivos y territorios | 8081 |
| `empadronamiento` | Padrón, validación en RENAP y SAGA | 8082 |
| `votacion` | Papeleta, voto, participación, escrutinio y resultados | 8083 |
| `notificacion` | Correos, reintentos y registro de notificaciones | 8084 |
| PostgreSQL | Una base por servicio | — |
| RabbitMQ | Eventos | 15672 (consola) |
| Silo | Archivos, solo para el monolito | 9001 (consola) |

El monolito se registra en Eureka con el nombre `elecciones`. En Docker Compose solo se publican el Gateway y
las consolas.

![Arquitectura general del sistema](diagramas/arquitectura.png)

Los demás diagramas (C4 de contexto y contenedores, secuencia de la SAGA y bases de datos) están en el
[índice de la documentación](README.md#diagramas).

### Tecnologías

| Aspecto | Elección |
|---|---|
| Lenguaje | Java 21, Maven Wrapper |
| Servicios de negocio | Spring Boot 4.2 y Spring Cloud 2026.0.0 |
| Gateway | Spring Boot 3.3.5, Spring Cloud Gateway 2023.0.1 |
| Eureka | Spring Boot 3.5.14 |
| Persistencia | PostgreSQL 16, Flyway, Spring Data JPA |
| Comunicación | OpenFeign, RabbitMQ 4.1 |
| Resiliencia | Resilience4j |
| Trazas | Micrometer Tracing con Brave |

### Integraciones externas

| Integración | Quién la usa | Interfaz |
|---|---|---|
| RENAP simulado (HTTPS, OAuth2 *client credentials*) | monolito y `empadronamiento` | `IRenap` |
| Correo por SMTP | `notificacion` | `IEmailSender` |
| Archivos en Silo, compatible con S3 | monolito | `IFileStorage` |

RENAP se consulta en cada decisión, sin caché de ciudadanos. Los departamentos y municipios se sincronizan al
arrancar el monolito y cada 24 horas.

### Organización del código

Cada servicio usa Clean Architecture, VSA y REPR:

```text
<servicio>/
├── feat/<caso-de-uso>/           (features/ en el monolito y en notificacion)
│   ├── web/                      Request, EndPoint, Response y Mapper
│   ├── events/                   evento y listener, si el caso de uso lo inicia un evento
│   └── application/              UseCase, Command, Result y puertos propios
├── application/                  modelos y puertos que comparten varios casos de uso
├── domain/                       estados y reglas
├── infrastructure/               JPA, clientes HTTP, publicación de eventos y errores
└── integrations/renap/           solo donde se consulta RENAP
```

Las dependencias van hacia adentro: los casos de uso usan puertos y la infraestructura los implementa.

## 2. Datos

Cada servicio tiene su base, su usuario y sus migraciones. Ver
[propiedad-de-datos.md](propiedad-de-datos.md).

## 3. SAGA de empadronamiento

Pasos, estados, compensación y ventana de consistencia eventual en
[saga-empadronamiento.md](saga-empadronamiento.md).

## 4. Votación y escrutinio

1. `EleccionProgramada` entrega la papeleta congelada.
2. `EleccionAbierta` habilita la recepción de papeletas.
3. Al votar se consulta el padrón, se bloquea la elección y se guardan juntas la participación y la papeleta.
4. `EleccionCerrada` cierra la recepción y hace el escrutinio en la misma transacción. Usa el mismo bloqueo que
   los votos: cada voto entra antes del conteo y se cuenta, o se rechaza.
5. El administrador publica los resultados: `SIN_PUBLICAR` → `PRELIMINAR` → `DEFINITIVO`.
6. `ResultadosDefinitivosPublicados` lleva la elección a `PUBLICADA` en el monolito.

La restricción `uq_participation_election_user` impide dos votos del mismo ciudadano, aun con solicitudes
simultáneas. Las reglas de privacidad están en [privacidad-del-voto.md](privacidad-del-voto.md).

## 5. Eventos

[catalogo-eventos.md](catalogo-eventos.md).

## 6. API

[contratos-api.md](contratos-api.md), con los endpoints internos identificados.

## 7. Seguridad

| Capa | Qué hace |
|---|---|
| Gateway | Rechaza con `401` las rutas protegidas sin un JWT válido. No tiene rutas hacia `/internal` |
| Cada servicio | Vuelve a validar el JWT, el rol (`@RequireRole`) y que el recurso sea del usuario |
| Endpoints internos | Solo aceptan tokens de servicio |

| Token | Lo emite | Duración | Contenido |
|---|---|---|---|
| Usuario | Monolito, al iniciar sesión | 1 hora | Id, CUI, correo y roles |
| Servicio | El servicio que llama | 2 minutos | Nombre del servicio y `type: SERVICE` |

Una petición directa a un servicio, sin pasar por el Gateway, responde `401` sin credencial válida y `403` sin
permiso. Los secretos se leen de variables de entorno y `.env` está ignorado por Git.

## 8. Resiliencia

| Llamada | Tiempo máximo | Reintentos | Patrón adicional |
|---|---|---|---|
| votacion → empadronamiento | 2 s conexión, 5 s lectura | 3 intentos, 300 y 600 ms | Circuit breaker |
| empadronamiento → monolito | 2 s conexión, 5 s lectura | 3 intentos, 300 y 600 ms | Bulkhead |
| notificacion → monolito | 2 s conexión, 5 s lectura | Los del evento: 5 intentos, de 2 a 16 s | Cola de fallidos |
| empadronamiento y monolito → RENAP | 3 s conexión, 8 s lectura | No, por su límite de frecuencia | — |
| notificacion → SMTP | 5 s | 5 intentos, desde 30 s | Queda `FALLIDA` |

| Situación en una llamada entre servicios | Respuesta |
|---|---|
| No responde, agota los reintentos, circuito abierto o bulkhead lleno | `503` |

| Situación con RENAP | Respuesta |
|---|---|
| Tiempo agotado | `504` |
| Sin conexión, `503` o límite de frecuencia | `503` |
| Otro error | `502` |

Todas son Problem Details y no dejan operaciones incompletas. Las decisiones están en los ADR
[0017](adr/0017-reintentos-http.md), [0018](adr/0018-circuit-breaker-votacion.md),
[0019](adr/0019-bulkhead-empadronamiento.md) y [0020](adr/0020-reintentos-de-correo.md).

## 9. Logs y salud

Todos los servicios escriben JSON. Los campos `traceId` y `service` permiten seguir una petición:

```powershell
docker compose logs --no-log-prefix gateway votacion empadronamiento | Select-String "<traceId>"
```

No se registran encabezados, parámetros, cuerpos, CUI, contraseñas, tokens ni selecciones.

`/actuator/health` incluye la base de datos y RabbitMQ en los cuatro servicios de negocio, y Compose lo usa en sus
health checks. El correo no se incluye: si el proveedor falla, el servicio sigue sano y reintenta.

## 10. Configuración

Las variables están en [`.env.example`](../.env.example). Las que ajustan reintentos, circuit breaker, bulkhead y
SAGA aparecen en su ADR y en el `application.yaml` de cada servicio. Para cambiarlas en Docker hay que
agregarlas a `compose.yaml`.

### Fechas de evaluación

Las reglas de negocio usan la fecha que envía el cliente (`registrationDate`, `evaluationDate`,
`publicationDate`), no el reloj del servidor. Así se pueden demostrar los plazos cualquier día. Las fechas
técnicas, como las de los pasos de la SAGA o los intentos de envío, sí son del servidor.

## 11. Datos ficticios

Con `SPRING_PROFILES_ACTIVE=demo`, cada servicio carga su parte de la elección `ELEC-CARGA-2027`, ya
`PUBLICADA`:

| Servicio | Datos | Cómo |
|---|---|---|
| Monolito | 51 cuentas de ciudadanos | Flyway, `db/demo` |
| Monolito | Elección, 39 centros, 39 mesas, partidos y candidaturas | `DemoElectionDataLoader`, al terminar el arranque |
| `empadronamiento` | 50 empadronados | Flyway, `db/demo` |
| `votacion` | 30 papeletas y resultados definitivos | Flyway, `db/demo` |
| `notificacion` | Registro de notificaciones | Flyway, `db/demo` |

La parte electoral del monolito no es una migración porque necesita que existan el administrador y el revisor
(`INITIAL_USERS_ENABLED=true`) y subir archivos al almacenamiento. Los ids empiezan en 900001 y son los mismos
en todos los servicios. Reiniciar no duplica los datos.

## 12. Pruebas

```powershell
# En la carpeta de cada servicio
.\mvnw.cmd test      # unitarias y reporte de cobertura
.\mvnw.cmd verify    # además, integración (*IT, requieren Docker) y cobertura mínima del 50 %
```

La cobertura se mide con JaCoCo en el monolito, `empadronamiento`, `votacion` y `notificacion`. El reporte queda en
`target/site/jacoco/index.html` y `verify` falla si las líneas cubiertas bajan del 50 %. El reporte solo incluye
la lógica de negocio: cada `pom.xml` excluye controladores, configuración, infraestructura y DTO.

| Requisito | Prueba |
|---|---|
| Compensación de la SAGA | `RegistrationSagaTest.compensatesWhenItFailsAfterTheReservation` (empadronamiento) |
| Reserva repetida y concurrente | `SeatReservationIT` (monolito, requiere Docker) |
| Votos simultáneos del mismo ciudadano | `CastVoteIT` (votacion, requiere Docker) |
| Nombre de partido repetido | `PartyNameIT` (monolito, requiere Docker) |
| 401 y 403 en Problem Details | `ApiSecurityIT` (empadronamiento, votacion y notificacion) y `ApiSecurityAndValidationIT` (monolito), requieren Docker |
| Evento duplicado | `CloseAndTallyUseCaseTest.aDuplicatedEventIsNotTalliedAgain` (votacion), `PublishElectionUseCaseTest.aDuplicatedEventHasNoSecondEffect` (monolito) |
| Problem Details ante tiempo agotado y circuito abierto | `ResilienceTest.answersProblemDetailsOnTimeoutAndStopsCallingWhenTheCircuitOpens` (votacion) |
| Recuperación del circuito | `ResilienceTest.closesTheCircuitWhenTheServiceRecovers` (votacion) |
| Límite de llamadas simultáneas | `ResilienceTest.rejectsTheCallWithoutSendingItWhenTheLimitIsReached` (empadronamiento) |
| Endpoints internos | `InternalEndpointsTest` (monolito) |
| Reintentos de correo | `NotificationTest` y `NotificationDeliveryTest` (notificacion) |

No hace falta configurar nada: las pruebas `*ApplicationTests` arrancan el servicio completo con un PostgreSQL
temporal de Testcontainers. Requieren Docker; sin él se omiten y las demás se ejecutan igual.

La colección de peticiones está en [`request/`](../request/README.md) y los pasos para mostrar los fallos, en
[demostraciones.md](demostraciones.md).

## 13. Limitaciones conocidas

| Limitación | Efecto |
|---|---|
| Sin Outbox | Un evento puede perderse si RabbitMQ no está disponible al publicarlo ([ADR-0009](adr/0009-publicar-eventos-despues-del-commit.md)) |
| Colas de fallidos sin reproceso automático | Sus mensajes se reenvían a mano |
| El padrón se consulta dentro de la transacción del voto | Una respuesta lenta retiene una conexión a la base hasta que se abre el circuito |
| `notificacion` supone una sola réplica | Con varias podrían enviarse correos repetidos |
| Las tareas programadas inician otra traza | Sus logs no comparten el `traceId` de la petición original |
| El Gateway responde `500` si un servicio no está registrado | Ocurre también en los primeros segundos del arranque |
