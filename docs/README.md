# Documentación del Proyecto 2

Evolución del monolito electoral a microservicios. El arranque está en el [README principal](../README.md).

## Manual técnico

| Documento | Contenido |
|---|---|
| [manual-tecnico.md](manual-tecnico.md) | Servicios, tecnologías, seguridad, resiliencia, configuración, datos ficticios y pruebas |
| [saga-empadronamiento.md](saga-empadronamiento.md) | Pasos, estados, compensación y consistencia eventual |
| [propiedad-de-datos.md](propiedad-de-datos.md) | Qué datos tiene cada servicio y cómo obtiene los ajenos |
| [catalogo-eventos.md](catalogo-eventos.md) | Eventos: productor, consumidores, campos y ejemplo |
| [contratos-api.md](contratos-api.md) | Endpoints de cada servicio, con los internos identificados |
| [openapi/](openapi/) | Contrato OpenAPI exportado de cada servicio |
| [privacidad-del-voto.md](privacidad-del-voto.md) | Cómo se evita relacionar a un ciudadano con sus selecciones |
| [demostraciones.md](demostraciones.md) | Pasos para mostrar la compensación, el evento duplicado, el circuito abierto y los 401/403 |

## Diagramas

| Diagrama | Contenido |
|---|---|
| [arquitectura.png](diagramas/arquitectura.png) | Vista general: gateway, Eureka, servicios, bases de datos, RabbitMQ y sistemas externos |
| [contexto.png](diagramas/contexto.png) | C4 de contexto |
| [contenedores.png](diagramas/contenedores.png) | C4 de contenedores, con las llamadas HTTP y los eventos |
| [saga.png](diagramas/saga.png) | Secuencia de la SAGA de empadronamiento |
| [saga-compensacion.png](diagramas/saga-compensacion.png) | Secuencia de la SAGA cuando se compensa |
| [db/](diagramas/db/) | Base de datos de cada servicio |

## Decisiones de arquitectura (ADR)

Cada ADR contiene una sola decisión.

### Extracción y datos
| ADR | Decisión |
|---|---|
| [0001](adr/0001-servicios-extraidos.md) | Extraer empadronamiento, votación y notificaciones como tres servicios |
| [0002](adr/0002-base-de-datos-por-servicio.md) | Una base de datos por servicio en un mismo servidor PostgreSQL |
| [0012](adr/0012-padron-por-http.md) | Consultar el padrón por HTTP desde votación |
| [0013](adr/0013-copia-local-de-la-eleccion.md) | Copia local de la elección alimentada por eventos |
| [0014](adr/0014-renap-en-cada-servicio.md) | Integrar RENAP en cada servicio que valida ciudadanos |

### SAGA de empadronamiento
| ADR | Decisión |
|---|---|
| [0003](adr/0003-saga-orquestada.md) | Orquestar la SAGA, en lugar de coreografiarla |
| [0004](adr/0004-reserva-identificada-por-saga.md) | Identificar cada reserva con el id de la SAGA |
| [0005](adr/0005-respuesta-sincrona-del-empadronamiento.md) | Responder de forma síncrona |
| [0006](adr/0006-recuperacion-de-sagas.md) | Retomar las SAGAs pendientes con una tarea programada |

### Comunicación
| ADR | Decisión |
|---|---|
| [0007](adr/0007-comunicacion-sincrona-por-http.md) | HTTP con OpenFeign y Eureka cuando se necesita respuesta |
| [0008](adr/0008-eventos-con-rabbitmq.md) | Exchange directo y una cola por consumidor |
| [0009](adr/0009-publicar-eventos-despues-del-commit.md) | Publicar después del commit, sin Outbox |
| [0010](adr/0010-consumidores-idempotentes.md) | Registrar cada evento procesado |
| [0011](adr/0011-cola-de-eventos-fallidos.md) | Apartar los eventos que fallan en una cola |
| [0023](adr/0023-correo-del-destinatario.md) | Consultar el correo del destinatario al recibir el evento |
| [0024](adr/0024-reglas-en-el-dominio.md) | Poner en el dominio las reglas con invariantes |

### Seguridad entre servicios
| ADR | Decisión |
|---|---|
| [0015](adr/0015-token-de-servicio.md) | Token de servicio firmado por quien llama |
| [0016](adr/0016-validacion-del-jwt-en-cada-servicio.md) | Validar el JWT con una biblioteca común |

### Resiliencia
| ADR | Decisión |
|---|---|
| [0017](adr/0017-reintentos-http.md) | Reintentar solo fallos transitorios |
| [0018](adr/0018-circuit-breaker-votacion.md) | Circuit breaker de votación a empadronamiento |
| [0019](adr/0019-bulkhead-empadronamiento.md) | Bulkhead de empadronamiento al monolito |
| [0020](adr/0020-reintentos-de-correo.md) | Reintentar los correos desde la tabla de notificaciones |

### Operación
| ADR | Decisión |
|---|---|
| [0021](adr/0021-propagacion-del-traceid.md) | Propagar el traceId con Micrometer Tracing |
| [0022](adr/0022-configuracion-por-variables-de-entorno.md) | Configurar con variables de entorno |
